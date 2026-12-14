# 参考手册

[English](../en/reference.md) | [简体中文](index.md)

本页定义公开 API 契约。安装方式与最小可运行示例见[快速开始](quickstart.md)。

## 1. 公开 API

### 流类

```java
public class SentenceStream extends BaseStream {
    public static final String DEFAULT_STRATEGY = "default";

    public SentenceStream();
    public SentenceStream(String strategy);
    public SentenceStream(StrategyRef strategy);
    public SentenceStream(
            StrategyRef strategy, StreamMode mode, int hardLimit, TokenCounter tokenCounter);
}
```

`MarkdownStream` 签名相同，`DEFAULT_STRATEGY = "standard_markdown"`。

`BaseStream` 提供所有门面共享的成员：

```java
public abstract class BaseStream {
    public StrategyRules strategy();
    public StreamState state();
    public StreamMode mode();
    public int hardLimit();
    public TokenCounter tokenCounter();     // 未注入时返回 null
    public StreamFormat format();
    public int bufferedChars();
    public Double nextTimeout();            // 无时间维度时返回 null

    public List<String> feed(String chunk);
    public List<String> flush();
    public List<String> flushDue();
    public void reset();
    public void close();
}
```

`feed()` 返回列表而非单个字符串：一个分块可能同时结束多个片段。

### 异步门面

```java
public final class AsyncStreams {
    public static final class AsyncSentenceStream {
        public AsyncSentenceStream(Executor executor);
        public AsyncSentenceStream(String strategy, Executor executor);
        public AsyncSentenceStream(
                StrategyRef strategy, StreamMode mode, int hardLimit,
                TokenCounter tokenCounter, Executor executor);

        public CompletableFuture<List<String>> feed(String chunk);
        public CompletableFuture<List<String>> flush();
        public CompletableFuture<List<String>> flushDue();
        public CompletableFuture<Void> reset();
        public CompletableFuture<Void> close();
        public int bufferedChars();
    }

    public static final class AsyncMarkdownStream { /* 同签名，默认 standard_markdown */ }
}
```

异步是同步门面的包装：同一个引擎、同一套判定，只把调用提交到 `Executor`。

### 迭代器包装

```java
public final class Sentences {
    public static Stream<String> of(Iterable<String> chunks);
    public static Stream<String> of(Iterable<String> chunks, StreamFormat format);
    public static Stream<String> of(
            Iterable<String> chunks,
            StreamFormat format,
            StrategyRef strategy,
            StreamMode mode,
            int hardLimit,
            TokenCounter tokenCounter);

    public static BaseStream create(
            StreamFormat format, StrategyRef strategy,
            StreamMode mode, int hardLimit, TokenCounter tokenCounter);
}
```

默认策略：

| 格式 | 默认策略 |
| --- | --- |
| `StreamFormat.PLAIN` | `default` |
| `StreamFormat.MARKDOWN` | `standard_markdown` |

返回的 `Stream<String>` 惰性求值，`close()` 时关闭底层流。

### 策略解析

```java
public interface StrategyRef {
    static StrategyRef named(String name);
}

public final class StrategyResolver {
    public static StrategyRules resolve(StrategyRef strategy);
    public static StrategyRules resolve(String name);
}
```

- `Strategy` 与 `WindowStrategy` 自身实现 `StrategyRef`，因此可以直接传给流构造函数。
- 字符串通过 `StrategyRef.named(name)` 解析为十档内置预设之一。
- 未知名称抛出 `StrategyNotFoundException`。
- `Presets.get(name)` 用于查询预设。

### 门面入口

```java
public final class SentiFlows {
    public static final String VERSION = "1.0.0";

    public static SentenceStream sentenceStream();
    public static SentenceStream sentenceStream(String strategy);
    public static MarkdownStream markdownStream();
    public static MarkdownStream markdownStream(String strategy);

    public static Stream<String> sentences(Iterable<String> chunks);
    public static Stream<String> sentences(Iterable<String> chunks, StreamFormat format);

    public static BaseStream stream(
            StreamFormat format, StrategyRef strategy, StreamMode mode, int hardLimit);

    public static StreamingSplitEngine engine(StrategyRef strategy);
    public static StreamingSplitEngine engine(StrategyRef strategy, StreamFormat format);
    public static StreamingSplitEngine engine(
            StrategyRef strategy, StreamFormat format, StreamMode mode, int hardLimit);

    public static StrategyRules resolve(StrategyRef strategy);
    public static StrategyRules resolve(String name);
    public static Strategy defaultStrategy();
    public static Strategy standardMarkdownStrategy();
    public static Strategy ttsStrategy();
    public static List<String> strategyNames();
    public static LanguageRegistry languages();
    public static FormatRegistry formats();
}
```

## 2. 策略模型

### `Window`

```java
public record Window(
        Integer chars, Integer tokens, Double maxWait, Double timeout, WindowMode mode) {

    public static Window chars(int chars);
    public static Window tokens(int tokens);
    public static Window maxWait(double maxWait);

    public List<String> dimensions();
    public Window withMode(WindowMode mode);
}
```

| 字段 | 类型 | 默认值 | 约束 |
| --- | --- | --- | --- |
| `chars` | `Integer` | `null` | 设置时为正整数 |
| `tokens` | `Integer` | `null` | 设置时为正整数 |
| `maxWait` | `Double` | `null` | 设置时为有限正数 |
| `timeout` | `Double` | `null` | 设置时为有限正数 |
| `mode` | `WindowMode` | `WindowMode.ANY` | 非空 |

至少配置一个维度。`dimensions()` 按 `chars`、`tokens`、`max_wait`、`timeout` 的稳定顺序返回已配置维度名。

### `Strategy`

```java
public final class Strategy implements StrategyRules {
    public static Builder builder();
    public static Strategy of(String name);
    public Builder toBuilder();

    public String name();
    public Set<Character> firstTerminators();
    public Set<Character> restTerminators();
    public int firstMinLength();
    public Integer restMaxLength();         // null 表示无上界
    public Double timeout();                // null 表示禁用
    public Set<String> abbreviations();
    public boolean protectNumbers();
    public Set<Character> closers();
    public boolean stripMarkdown();
    public boolean mergeListMarkers();
    public boolean preserveCode();
    public Timing timing();
}
```

`Strategy` 不包含 `window` 或 `windowCut`。

### `WindowStrategy`

```java
public final class WindowStrategy implements StrategyRules {
    public static Builder builder(Window window);
    public Builder toBuilder();

    public Window window();
    public WindowCut windowCut();
    // 其余 getter 与 Strategy 相同的 11 项（不含 restMaxLength / timeout）
}
```

`WindowStrategy` 不包含 `restMaxLength` 或顶层 `timeout`。空闲时间使用 `Window(timeout=...)`。

**标点集默认为空集**：窗口策略只按阈值切分，不会因标点提前切。需要标点提前切分时，用 `toBuilder()` 显式传入 `firstTerminators` / `restTerminators`。

普通 `Strategy` 的标点集则不允许为空：空集会让切分失去意义，因此构造时直接拒绝。

### 文本处理开关

`stripMarkdown`、`mergeListMarkers`、`preserveCode` 只在 Markdown 流（`MarkdownStream` / `AsyncMarkdownStream`）且 `stripMarkdown=true` 时生效，纯文本流忽略这三个开关。`mergeListMarkers` 与 `preserveCode` 是清理的子选项，控制去除 Markdown 语法时列表标记与代码块的处理方式。清理会去除语法字符，因此启用后文本守恒不再成立。

### 不可变派生

两个策略类都提供 `toBuilder()`：

```java
Strategy stricter = support.toBuilder().restMaxLength(50).build();
WindowStrategy wider = Presets.WINDOW_CHARS.toBuilder().window(Window.chars(160)).build();
```

`build()` 会重新校验并返回新实例，原对象不受影响。

## 3. 内置策略

### 常规策略

| 名称 | 首句标点 | 后续标点 | `firstMinLength` | `restMaxLength` | `timeout` | `timing` | 文本处理 |
| --- | --- | --- | --- | --- | --- | --- | --- |
| `default` | 中英六类标点 | 中英六类标点 | 0 | `null` | `null` | `confirmed` | 无 |
| `standard` | 六类 + 多语言句末 | 六类 + 多语言句末 | 0 | `null` | `null` | `confirmed` | 无 |
| `standard_markdown` | 同 `standard` | 同 `standard` | 0 | `null` | `null` | `confirmed` | 剥离强调、合并列表、缩写豁免 |
| `first_fast` | 六类标点 | `。？！.!?` | 0 | `null` | `null` | `confirmed` | 无 |
| `first_fast_capped` | 六类标点 | `。？！.!?` | 4 | 30 | `null` | `confirmed` | 无 |
| `tts` | 六类标点 | `。？！.!?` | 4 | 30 | 0.5 | `eager` | 剥离强调、不保留代码块 |

六类默认标点为 `，` `。` `？` `！` `：` `；` 和 `,` `.` `?` `!` `:` `;`。

`MULTILINGUAL_TERMINATORS` 为 `｡؟۔।॥።։។။།`，仅 `standard` 家族加入。

### 窗口策略

| 名称 | Window | `windowCut` | `timing` |
| --- | --- | --- | --- |
| `window_chars` | `Window(chars=30)` | `direct` | `confirmed` |
| `window_tokens` | `Window(tokens=20)` | `direct` | `confirmed` |
| `window_time` | `Window(maxWait=0.1)` | `direct` | `confirmed` |
| `window_hybrid` | `Window(chars=30, tokens=20, maxWait=1.0, mode=ANY)` | `direct` | `confirmed` |

四档窗口预设**都不带标点**，只有阈值触发切分。需要标点提前切分时，用 `toBuilder()` 显式传入。

### 共用默认值

| 字段 | 默认值 |
| --- | --- |
| `protectNumbers` | `true` |
| `closers` | `”’）》」』】` 与 `"')]}` |
| `abbreviations` | 空集 |
| `stripMarkdown` | `false` |
| `mergeListMarkers` | `false` |
| `preserveCode` | `true` |
| `timing` | `Timing.CONFIRMED` |

## 4. 切点选择

### `direct`

直接输出 `buffer[0:limit]`，不搜索标点、空白或受保护原子文本。

实现上是 `Math.max(1, limit)`，即至少切 1 个字符，避免零长度片段导致死循环。

适合确定性上界和处理成本优先于语义完整性的场景。

### `nearest`

在 `buffer[0:limit]` 内按以下顺序选择切点：

1. 最近标点及右收尾符。
2. 当限制点落在单词或数字内部时，退到空白或 token 边界。
3. 在限制点硬切。

对于数字、URL 和版本号，`nearest` 最多将阈值放宽两次，每次 25%，且不超过 `hardLimit`。

没有标点集时，`nearest` 退化为空白边界，再退化为硬切。

常规 `Strategy.restMaxLength` 固定使用 `nearest` 语义。

## 5. 枚举

### `Timing`

| 常量 | 线值 | 含义 |
| --- | --- | --- |
| `CONFIRMED` | `confirmed` | 必要时结合后续上下文确认边界 |
| `EAGER` | `eager` | 句末标点出现后立即尝试输出 |

### `WindowCut`

| 常量 | 线值 | 含义 |
| --- | --- | --- |
| `DIRECT` | `direct` | 按计算下标直接切 |
| `NEAREST` | `nearest` | 优先选择附近语义边界 |

### `WindowMode`

| 常量 | 线值 | 含义 |
| --- | --- | --- |
| `ANY` | `any` | 任一已配置维度满足即触发 |
| `ALL` | `all` | 所有已配置维度均满足才触发 |

### `StreamFormat`

| 常量 | 线值 | 含义 |
| --- | --- | --- |
| `PLAIN` | `plain` | 纯文本，无原子块保护 |
| `MARKDOWN` | `markdown` | 保护围栏与行内代码 |

### `StreamMode`

| 常量 | 线值 | 含义 |
| --- | --- | --- |
| `SENTENCE` | `sentence` | 按句子片段输出 |
| `BLOCK` | `block` | 按块输出 |

### `StreamState`

| 常量 | 含义 |
| --- | --- |
| `EMPTY` | 无缓冲 |
| `BUFFERING` | 正在缓冲 |
| `CLOSED` | 已永久关闭 |
| `ERROR` | 需要 `reset()` 或 `close()` 恢复 |

所有枚举都提供 `value()` 与 `fromValue(String)`，后者拒绝未知拼写。

## 6. 异常

```text
SentiFlowException (RuntimeException)
├── StrategyNotFoundException
├── InvalidStrategyException
├── InvalidWindowException
├── LanguageNotFoundException
├── InvalidLanguageException
├── FormatNotFoundException
├── StreamClosedException
├── StreamErrorStateException
└── EngineNotImplementedException
```

| 异常 | 触发条件 |
| --- | --- |
| `StrategyNotFoundException` | 未知内置策略名 |
| `InvalidStrategyException` | 策略字段非法 |
| `InvalidWindowException` | 窗口字段非法 |
| `LanguageNotFoundException` | 未知语言编码 |
| `InvalidLanguageException` | 语言配置非法或重复 |
| `FormatNotFoundException` | 格式没有对应解析器工厂 |
| `StreamClosedException` | 关闭后继续操作 |
| `StreamErrorStateException` | 错误态继续操作 |
| `EngineNotImplementedException` | 自定义引擎集成中的可选操作不可用；内置引擎已实现全部公开操作 |
| `IllegalArgumentException` | `feed()` 收到 `null`、`hardLimit` 非正、注册表键为空或重复 |

## 7. 扩展 API

```java
public record LanguageProfile(
        String code,
        Set<Character> terminators,
        Set<Character> sentenceFinal,
        Set<Character> closers,
        Set<String> abbreviations) { }

public final class LanguageRegistry {
    public void register(LanguageProfile profile);
    public LanguageProfile get(String code);
    public LanguageProfile combine(String... codes);
    public List<String> codes();
}

public interface FormatParser {
    boolean atomic();
    void feed(String text);
    void flush();
    void reset();
    default void compact(int consumed) { }
    default List<Span> protectedSpans() { return List.of(); }
}

public final class FormatRegistry {
    public void register(StreamFormat format, Supplier<FormatParser> factory);
    public void register(String format, Supplier<FormatParser> factory);
    public FormatParser create(StreamFormat format);
    public FormatParser create(String format);
    public List<String> keys();
}

public record Span(int start, int end) {
    public boolean containsInterior(int position);
    public boolean contains(int position);
    public int length();
}
```

示例与扩展边界见[扩展指南](extending.md)。
