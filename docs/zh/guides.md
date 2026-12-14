# 使用指南

[English](../en/guides.md) | [简体中文](index.md)

## 1. 流式模型

SentiFlow4J 提供四个流门面和两个拉模式入口。

| API | 输入 | 输出方式 |
| --- | --- | --- |
| `SentenceStream` | 同步纯文本分块 | 推模式 |
| `MarkdownStream` | 同步 Markdown 分块 | 推模式 |
| `AsyncStreams.AsyncSentenceStream` | 异步纯文本分块 | 推模式 |
| `AsyncStreams.AsyncMarkdownStream` | 异步 Markdown 分块 | 推模式 |
| `Sentences.of()` | 同步 `Iterable<String>` | 拉模式 |
| `SentiFlows.sentences()` | 同步 `Iterable<String>` | 拉模式 |

### 推模式

当应用需要控制分块到达、调度或背压时，使用推模式。

```java
import io.github.soyoger.sentiflow.streams.SentenceStream;

SentenceStream stream = new SentenceStream("default");

for (String chunk : chunks) {
    for (String sentence : stream.feed(chunk)) {
        handle(sentence);
    }
}

for (String sentence : stream.flush()) {
    handle(sentence);
}

stream.close();
```

### 拉模式

当输入已经是 `Iterable` 时，用 `Sentences.of()` 直接得到惰性 `Stream<String>`。

```java
import io.github.soyoger.sentiflow.enums.StreamFormat;
import io.github.soyoger.sentiflow.streams.Sentences;

Sentences.of(chunks, StreamFormat.PLAIN)
        .forEach(this::handle);
```

包装结果在 `Stream.close()` 时关闭内部流。用 `try-with-resources` 或 `onClose` 保证释放：

```java
try (var sentences = Sentences.of(chunks, StreamFormat.PLAIN)) {
    sentences.forEach(this::handle);
}
```

### 异步推模式

异步门面把每个操作提交到 `Executor`，返回 `CompletableFuture`。

```java
import io.github.soyoger.sentiflow.streams.AsyncStreams;

import java.util.concurrent.Executors;

var executor = Executors.newVirtualThreadPerTaskExecutor();
var stream = new AsyncStreams.AsyncSentenceStream("first_fast", executor);

for (String chunk : chunks) {
    stream.feed(chunk).thenAccept(segments -> segments.forEach(this::handle));
}
stream.flush().thenAccept(segments -> segments.forEach(this::handle));
stream.close();
```

## 2. Markdown

`MarkdownStream` 和 `AsyncMarkdownStream` 默认使用 `standard_markdown`。

Markdown 解析先保护原子块，再执行句子策略：

| 结构 | 目标行为 |
| --- | --- |
| 围栏代码块 | 作为完整块输出 |
| 行内代码 | 反引号内部不切分 |
| 表格 | 按完整行或完整表输出，不吐半行 |
| 标题、引用 | 行内允许按句切，块边界也输出 |
| 列表项 | 序号与首句合并 |
| HTML 块 | 作为原子块保留，直到空行 |
| 未知 Markdown | 降级为普通文本，不丢字 |

解析器覆盖实用的 Markdown 子集，不承诺完整 CommonMark。未闭合围栏、畸形表格和未知结构必须安全降级。

### 句子模式与块模式

- `StreamMode.SENTENCE`：按句子输出，同时遵守原子块边界。
- `StreamMode.BLOCK`：按段落、标题、列表项、表格、围栏等块输出。

```java
import io.github.soyoger.sentiflow.enums.StreamMode;
import io.github.soyoger.sentiflow.strategies.StrategyRef;
import io.github.soyoger.sentiflow.streams.MarkdownStream;

MarkdownStream stream = new MarkdownStream(
        StrategyRef.named("standard_markdown"), StreamMode.BLOCK, 4096, null);
```

块模式的切分依据只有三类：整行表格、整行标题或分割线、空行分隔的段落。

围栏代码块闭合**本身不是**块终止信号：闭合围栏后仍会缓冲，直到遇到空行或调用 `flush()`。这与 Python 版一致。

## 3. 时间与窗口

两类时间语义刻意分开：

| 概念 | 起点 | 用途 |
| --- | --- | --- |
| `Window.maxWait` | 缓冲首次非空 | 限制最长等待 |
| `Window.timeout` | 最后一次 `feed()` | 刷新空闲残句 |
| `Strategy.timeout` | 最后一次 `feed()` | 常规策略的空闲超时 |

### 同步时间驱动

同步流没有后台计时器。需要由调用方在合适时机调用 `flushDue()`。

```java
import io.github.soyoger.sentiflow.streams.SentenceStream;

SentenceStream stream = new SentenceStream("window_time");

for (String chunk : chunks) {
    for (String sentence : stream.feed(chunk)) {
        handle(sentence);
    }
    for (String sentence : stream.flushDue()) {
        handle(sentence);
    }
}

for (String sentence : stream.flush()) {
    handle(sentence);
}
```

`nextTimeout()` 返回距离下一次时间驱动发射的秒数，可用于安排定时任务；没有时间维度时返回 `null`。

### token 窗口

未注入自定义计数器时，一次 `feed()` 计为一个 token。它适合控制节奏，但结果受分块边界影响。

需要模型 token 语义或分块无关结果时，注入 `TokenCounter`（函数式接口，签名 `int count(String text)`）。

```java
import io.github.soyoger.sentiflow.enums.StreamMode;
import io.github.soyoger.sentiflow.strategies.StrategyRef;
import io.github.soyoger.sentiflow.streams.SentenceStream;

SentenceStream stream = new SentenceStream(
        StrategyRef.named("window_tokens"),
        StreamMode.SENTENCE,
        4096,
        text -> text.split("\\s+").length);
```

### 直接切与就近切

- `WindowCut.DIRECT`：按配置下标直接切，确定性高、成本低，但可能截断单词、数字或 URL。
- `WindowCut.NEAREST`：优先选择附近标点或空白，找不到再硬切。

```java
import io.github.soyoger.sentiflow.enums.WindowCut;
import io.github.soyoger.sentiflow.strategies.Window;
import io.github.soyoger.sentiflow.strategies.WindowStrategy;

WindowStrategy nearest = WindowStrategy
        .builder(Window.chars(30))
        .name("nearest_chars")
        .windowCut(WindowCut.NEAREST)
        .build();
```

窗口策略不带标点，标点不会触发切分，`NEAREST` 会退化为空白边界，再退化为硬切。需要语义边界时显式加回标点：

```java
import io.github.soyoger.sentiflow.strategies.Presets;

import java.util.Set;

WindowStrategy marked = Presets.WINDOW_CHARS.toBuilder()
        .name("marked")
        .firstTerminators(Set.of('。', '！', '？', '.', '!', '?'))
        .restTerminators(Set.of('。', '！', '？', '.', '!', '?'))
        .windowCut(WindowCut.NEAREST)
        .build();
```

## 4. 生命周期

| 方法 | 用途 |
| --- | --- |
| `feed(chunk)` | 追加一个字符串并返回已完成片段 |
| `flush()` | 输出剩余缓冲并复位 |
| `flushDue()` | 检查时间阈值，不关闭流 |
| `reset()` | 清空打开状态的流，用于恢复或复用 |
| `close()` | 关闭流，之后创建新实例 |

`close()` 不会隐式调用 `flush()`。需要保留剩余文本时，先调用 `flush()`。

```java
stream.state();          // EMPTY / BUFFERING / CLOSED / ERROR
stream.bufferedChars();  // 当前缓冲字符数
stream.nextTimeout();    // 下一次时间驱动发射的秒数，或 null
```

## 5. 错误与恢复

| 错误 | 含义 | 处理 |
| --- | --- | --- |
| `StrategyNotFoundException` | 未知预设名 | 使用有效名称或传入策略对象 |
| `InvalidStrategyException` | 策略字段非法 | 修正构造参数 |
| `InvalidWindowException` | 窗口配置非法 | 至少配置一个有效维度 |
| `StreamClosedException` | 关闭后继续操作 | 创建新流 |
| `StreamErrorStateException` | 错误态继续操作 | 调用 `reset()` 或 `close()` |
| `LanguageNotFoundException` | 未知语言编码 | 先注册或改用内置编码 |
| `InvalidLanguageException` | 语言配置非法或重复 | 修正字段或避免重复注册 |
| `FormatNotFoundException` | 格式没有对应解析器 | 先注册解析器工厂 |
| `EngineNotImplementedException` | 自定义引擎集成中的可选操作不可用 | 检查自定义引擎实现 |
| `IllegalArgumentException` | `feed()` 收到 `null` 或 `hardLimit` 非正 | 传入非空字符串与正数 |

`TokenCounter` 等用户组件应为纯函数。组件抛错后，应将流视为状态未知，复位后再使用。

## 6. 并发约束

- 流实例不是线程安全的。
- 不要在并发请求间共享同一个实例。
- 不要在同一个异步实例上并发调用 `feed()`：`CompletableFuture` 的顺序不保证等于提交顺序。
- 策略和窗口对象不可变，可以共享。
- 迭代器是单消费者模型。
- `LanguageRegistry` 与 `FormatRegistry` 的注册方法带同步，但注册应在启动阶段完成。

## 7. 生产接入清单

- 所有完成路径都调用 `flush()`。
- 同步时间策略要调用 `flushDue()`。
- token 窗口使用按内容计数的 `TokenCounter`。
- 每个请求或会话使用独立流实例。
- 根据内存预算设置 `hardLimit`。
- Markdown 原子块可能临时超过普通缓冲上界。
- 用完后 `close()`，拉模式用 `try-with-resources`。
- 使用真实分块源和下游组件补充集成测试。

## 8. 性能

当前实现在每次 `feed()` 和缓冲压缩后重新扫描待处理缓冲：

- 普通文本受 `hardLimit`、`restMaxLength` 或窗口维度约束，单次 `feed()` 开销在实践中有界。
- 未闭合原子块（围栏、HTML 块）缓冲直到闭合或 `flush()`；单次开销随块增长。
- 增量扫描是可能的未来优化，不是当前保证。

细节见[设计说明 §11](design.md#11-性能特征)。
