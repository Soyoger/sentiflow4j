# 快速开始

[English](../en/quickstart.md) | [简体中文](index.md)

## 安装

要求 Java 21 或更高版本，运行时零依赖。

```xml
<dependency>
    <groupId>io.github.soyoger</groupId>
    <artifactId>sentiflow4j</artifactId>
    <version>1.0.0</version>
</dependency>
```

从源码构建：

```bash
git clone https://github.com/Soyoger/sentiflow4j.git
cd sentiflow4j
mvn package
```

产物在 `target/sentiflow4j-1.0.0.jar`。运行示例：

```bash
mvn compile exec:java
```

## 选择流类型

| 输入 | 同步 | 异步 |
| --- | --- | --- |
| 纯文本 | `SentenceStream` | `AsyncStreams.AsyncSentenceStream` |
| Markdown | `MarkdownStream` | `AsyncStreams.AsyncMarkdownStream` |
| `Iterable<String>` 包装 | `Sentences.of()` / `SentiFlows.sentences()` | 用异步流逐 token `feed()` |

输入输出不需要事先判断语种。`default` 预设同时认中英文标点。

## 同步纯文本

```java
import io.github.soyoger.sentiflow.streams.SentenceStream;

import java.util.List;

SentenceStream stream = new SentenceStream("default");

for (String token : List.of("今天", "天气", "很好", "，", "我们", "出去", "走", "走吧", "。")) {
    for (String sentence : stream.feed(token)) {
        System.out.println(sentence);
    }
}

for (String tail : stream.flush()) {
    System.out.println(tail);   // 末尾没有标点的残句
}
```

`feed()` 返回的是**列表**：一个 token 可能同时结束多个句子。输入结束时必须调用 `flush()`，否则最后一段留在缓冲区里。

## Markdown

```java
import io.github.soyoger.sentiflow.streams.MarkdownStream;

MarkdownStream md = new MarkdownStream();   // 默认 standard_markdown，句子模式

md.feed("```java\nint a = 1;\n");   // [] —— 围栏还没闭合
md.feed("```\nDone.\n");            // ["```java\nint a = 1;\n```\nDone."]
md.flush();                         // ["\n"]
```

Markdown 流不会切在围栏代码、行内代码或 HTML 块内部。语法标记在输出时清理；`standard_markdown` 会合并列表标记，`tts` 预设会进一步丢掉代码块。

要保留原样代码，用 `standard_markdown` 或自定义策略的 `preserveCode(true)`。

## 异步流

异步门面把工作交给 `Executor`，调用方式与同步版一致。

```java
import io.github.soyoger.sentiflow.streams.AsyncStreams;

import java.util.concurrent.Executors;

var executor = Executors.newVirtualThreadPerTaskExecutor();
var stream = new AsyncStreams.AsyncSentenceStream("tts", executor);

for (String token : tokens) {
    stream.feed(token).thenAccept(segments -> segments.forEach(this::speak));
}
stream.flush().thenAccept(segments -> segments.forEach(this::speak));
```

异步与同步共用同一个引擎，切分结果完全相同；差异只在调用约定。用完后调用 `close()`。

## 包装 Iterable

已有 token 集合时，用 `Sentences` 或门面 `SentiFlows` 直接得到 `Stream<String>`。

```java
import io.github.soyoger.sentiflow.streams.Sentences;

import java.util.List;
import java.util.stream.Collectors;

List<String> chunks = List.of("第一句。", "第二句！");

String text = Sentences.of(chunks).collect(Collectors.joining());
```

返回一个惰性 `Stream<String>`，关闭时自动释放底层流。Markdown 输入：

```java
import io.github.soyoger.sentiflow.enums.StreamFormat;

String plain = Sentences.of(chunks, StreamFormat.MARKDOWN)
        .collect(Collectors.joining());
```

## 接入真实大模型

SentiFlow4J 不依赖任何大模型 SDK。把模型返回的每个文本 delta 喂给 `feed()` 即可，来源可以是任意流式客户端。

```java
SentenceStream stream = new SentenceStream("first_fast");

for (String delta : llmClient.stream(prompt)) {      // 伪代码：任意 token 来源
    for (String sentence : stream.feed(delta)) {
        tts.speak(sentence);                        // 直接播完整句
    }
}
for (String tail : stream.flush()) {
    tts.speak(tail);
}
```

模型 SDK 只负责产出字符串片段，切分和缓冲完全由 SentiFlow4J 处理。

## 选择策略

内置 10 档预设：6 档常规策略 + 4 档窗口策略。

```java
new SentenceStream("default");
new SentenceStream("standard");
new MarkdownStream("standard_markdown");
new SentenceStream("first_fast");
new SentenceStream("first_fast_capped");
new SentenceStream("tts");

new SentenceStream("window_chars");
new SentenceStream("window_tokens");   // 需要自定义 token counter
new SentenceStream("window_time");
new SentenceStream("window_hybrid");
```

| 策略 | 使用场景 |
| --- | --- |
| `default` | 通用标点切分 |
| `standard` | 多语言句末标点 |
| `standard_markdown` | Markdown 渲染 |
| `first_fast` | 首句延迟优先 |
| `first_fast_capped` | 首句快，后续长度有界 |
| `tts` | 语音合成 |
| `window_chars` | 字符上界（30 字符） |
| `window_tokens` | token 上界（20 token） |
| `window_time` | 缓冲累计时间上界（100 ms） |
| `window_hybrid` | 字符 / token / 时间组合上界 |

窗口策略**不带标点终止符**：它只看阈值，不看标点。需要标点也参与切分时，显式传入 `restTerminators(...)`。

准确默认值见[参考手册 → 内置策略](reference.md#3-内置策略)。

## 自定义策略

```java
import io.github.soyoger.sentiflow.strategies.Strategy;
import io.github.soyoger.sentiflow.streams.SentenceStream;

import java.util.Set;

Strategy support = Strategy.builder()
        .name("support")
        .firstTerminators(Set.of('，', '。', '？', '！', ',', '.', '?', '!'))
        .restTerminators(Set.of('。', '！', '？', '.', '!', '?'))
        .firstMinLength(4)
        .restMaxLength(80)
        .timeout(0.8)
        .abbreviations(Set.of("e.g", "etc"))
        .build();

SentenceStream stream = new SentenceStream(support);
```

`Strategy` 不可变。用 `toBuilder()` 从已有策略派生副本，不会改动原对象。

窗口策略、语言包和格式解析器扩展见[扩展指南](extending.md)。

## 下一步

- [使用指南](guides.md)：流式模式、Markdown、时间、生命周期和生产接入。
- [参考手册](reference.md)：公开 API、策略、窗口、枚举和异常。
- [扩展指南](extending.md)：自定义与扩展点。
- [设计说明](design.md)：架构和决策记录。
