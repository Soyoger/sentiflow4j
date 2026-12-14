# SentiFlow4J

[![Java 21+](https://img.shields.io/badge/Java-21+-16181d?style=flat-square)](https://openjdk.org/)
[![Version](https://img.shields.io/badge/version-1.0.0-2ea44f?style=flat-square)](./pom.xml)
[![License: MIT](https://img.shields.io/badge/License-MIT-yellow.svg?style=flat-square)](./LICENSE)
[![Python reference](https://img.shields.io/badge/Python%20reference-SentiFlow-3776AB?style=flat-square&logo=python&logoColor=white)](https://github.com/Soyoger/sentiflow)

[English](./README.md) | 简体中文

**文档：** <https://soyoger.github.io/sentiflow4j/>

> 按自然语言句子逻辑，规整流式 Token 输出的 Java 库。

大模型流式返回的 token 是按模型分词的切碎片段，不是按句子切的：

```
"你" "好" "。" "今天" "天气" "很好" "，"
```

直接把这些片段吐到 UI、TTS 或翻译管道里，会出现半句话、断在标点中间、Markdown 语法被截断等问题。SentiFlow4J 在中间加一层缓冲，只在
**语义完整的句子边界**处向外输出，让下游拿到的是能直接读、直接播、直接翻译的完整句子。

![逐 token 输出与按句输出的对比](images/the-problem.png)

## 为什么不直接按句号切

因为下面三种输入会立刻切错：

| 输入                   | 硬切结果                     | SentiFlow4J          |
|:---------------------|:-------------------------|:---------------------|
| `Dr. Smith arrived.` | `Dr.` / `Smith arrived.` | `Dr. Smith arrived.` |
| `圆周率是 3.14。`         | `圆周率是 3.` / `14。`        | `圆周率是 3.14。`         |
| `1. 先做这个。`           | `1.` / `先做这个。`           | `1. 先做这个。`           |

它还会把右引号和右括号并入前一句（`"go."`、`「走吧。」`），识别有序列表标记，并且拒绝在围栏代码、行内代码和 HTML 块内部切开。

## 安装

需要 Java 21 或更高版本。运行时零依赖。

```xml
<dependency>
    <groupId>io.github.soyoger</groupId>
    <artifactId>sentiflow4j</artifactId>
    <version>1.0.0</version>
</dependency>
```

只有仓库内附带的示例用到 log4j，且声明为 `optional`，不会传递到你的 classpath。

## 快速开始

```java
import io.github.soyoger.sentiflow.streams.SentenceStream;

SentenceStream stream = new SentenceStream();

for (String token : tokens) {
    for (String sentence : stream.feed(token)) {
        speak(sentence);          // 在这里下发给下游
    }
}

for (String tail : stream.flush()) {
    speak(tail);                  // 结尾残句不会丢
}
```

`feed()` 返回列表而不是单个值：一个碎片可能同时结束多个句子。

### Markdown

```java
import io.github.soyoger.sentiflow.streams.MarkdownStream;

MarkdownStream md = new MarkdownStream();

md.feed("```java\nint a = 1;\n");   // [] —— 围栏还没闭合
md.feed("```\nDone.\n");            // ["```java\nint a = 1;\n```\nDone."]
```

Markdown 流在输出时清理语法（`#`、`**`、链接），并且不会切在围栏代码、行内代码或 HTML 块内部。

### 惰性流

```java
import io.github.soyoger.sentiflow.enums.StreamFormat;
import io.github.soyoger.sentiflow.streams.Sentences;

import java.util.List;
import java.util.stream.Collectors;

List<String> chunks = List.of("第一句。", "第二句！");

String joined = Sentences.of(chunks)                              // 纯文本
        .collect(Collectors.joining());

String plain = Sentences.of(chunks, StreamFormat.MARKDOWN)
        .collect(Collectors.joining());
```

返回的 `Stream<String>` 关闭时会一并关闭底层流。

### 异步

```java
import io.github.soyoger.sentiflow.streams.AsyncStreams;

import java.util.concurrent.Executor;
import java.util.concurrent.Executors;

Executor executor = Executors.newVirtualThreadPerTaskExecutor();

AsyncStreams.AsyncSentenceStream stream =
        new AsyncStreams.AsyncSentenceStream("tts", executor);

stream.feed(token).thenAccept(segments -> segments.forEach(this::speak));
```

同步与异步门面调用同一个引擎，切分结果完全一致。

## 预设

<p align="center"><img src="images/presets.png" alt="十档内置策略：六档常规策略与四档窗口策略"></p>

内置十套策略。传名字即可，也可以自己构造。

| 名称                  | 行为                               |
|:--------------------|:---------------------------------|
| `default`           | 中英标点，确认式时机                       |
| `standard`          | `default` 加上其他语种句末符（`｡ ؟ ۔ । ።`） |
| `standard_markdown` | `standard` 加 Markdown 清理与列表标记合并  |
| `first_fast`        | 首句优先：逗号也立即出                      |
| `first_fast_capped` | `first_fast` 加首句至少 4 字、后续 30 字上限 |
| `tts`               | 立即式时机、清 Markdown、丢代码、0.5 秒空闲超时   |
| `window_chars`      | 满 30 字符切                         |
| `window_tokens`     | 满 20 token 切                     |
| `window_time`       | 缓冲满 100 ms 切                     |
| `window_hybrid`     | 30 字符、20 token、1 秒，先到先切          |

### 自定义策略

```java
import io.github.soyoger.sentiflow.strategies.Strategy;
import io.github.soyoger.sentiflow.streams.SentenceStream;

import java.util.Set;

Strategy mine = Strategy.builder()
        .name("mine")
        .firstTerminators(Set.of('。', '！', '，'))
        .restTerminators(Set.of('。', '！'))
        .firstMinLength(4)
        .restMaxLength(40)
        .abbreviations(Set.of("e.g", "etc"))
        .protectNumbers(true)
        .build();

SentenceStream stream = new SentenceStream(mine);
```

### 窗口策略

窗口策略用显式阈值替代长度上限。

```java
import io.github.soyoger.sentiflow.strategies.Window;
import io.github.soyoger.sentiflow.strategies.WindowStrategy;

WindowStrategy windowed = WindowStrategy.builder(Window.chars(40))
        .name("screen")
        .build();   // 默认 DIRECT：严格在阈值处切
```

窗口策略默认**不带终止符**，只有阈值能触发切分。需要标点参与时显式补回：

```java
import io.github.soyoger.sentiflow.enums.WindowCut;

import java.util.Set;

WindowStrategy snapped = WindowStrategy.builder(Window.chars(40))
        .name("screen")
        .restTerminators(Set.of('。', '！', '？'))
        .windowCut(WindowCut.NEAREST)   // 就近对齐到边界
        .build();
```

`Window` 支持 `chars`、`tokens`、`maxWait`（缓冲年龄）和 `timeout`（空闲时长）。`WindowMode.ANY` 任一维度满足即触发，
`WindowMode.ALL` 需要全部满足。

## 工作原理

<p align="center"><img src="images/pipeline.png" alt="五段流式流水线"></p>

1. **缓冲。** 收到的文本留在待处理缓冲区，不会发出无法回退的内容。
2. **扫描。** 每个终止符都要通过缩写表、小数与千分位、有序列表标记、URL 上下文的检查。
3. **确认。** 位于缓冲区末尾的句末符还不算定局——下一个碎片可能是右引号。`Timing.CONFIRMED` 会等，`Timing.EAGER` 不等。
4. **保护。** Markdown 解析器给出不允许切开的半开区间。发射时缓冲区与区间按同一偏移量同时收缩。
5. **发射。** 已确认的标点优先于任何长度切分。没有标点时选最近的安全位置：标点、空白，最后才是硬偏移。

`StreamingSplitEngine` 就是全部算法。流类只负责生命周期和错误状态。

## API 一览

| 类型                            | 用途                                       |
|:------------------------------|:-----------------------------------------|
| `SentenceStream`              | 阻塞式纯文本流                                  |
| `MarkdownStream`              | 阻塞式 Markdown 流                           |
| `AsyncStreams`                | `CompletableFuture` 门面                   |
| `Sentences`                   | 把 `Iterable<String>` 包成 `Stream<String>` |
| `StreamingSplitEngine`        | 不带流生命周期的引擎                               |
| `Strategy` / `WindowStrategy` | 不可变规则集，builder + `toBuilder()`           |
| `Presets`                     | 十套内置策略                                   |
| `Languages` / `Formats`       | 可扩展注册表，已注册 `en` 与 `zh`                   |
| `SentiFlowException`          | 九个领域异常的基类                                |

流对象提供 `feed`、`flush`、`flushDue`、`reset`、`close`、`state`、`bufferedChars`、`nextTimeout`。

### 生命周期

`EMPTY` → `BUFFERING` → `EMPTY`。`close()` 是终态。如果调用方代码抛异常，流进入 `ERROR` 状态并拒绝输入，直到 `reset()` 或
`close()`——此时缓冲区可能已被处理了一半，静默复用比重建更危险。

### 扩展

```java
import io.github.soyoger.sentiflow.enums.StreamFormat;
import io.github.soyoger.sentiflow.formats.Formats;
import io.github.soyoger.sentiflow.languages.LanguageProfile;
import io.github.soyoger.sentiflow.languages.Languages;

import java.util.Set;

Languages.registry().register(new LanguageProfile(
        "ja",
        Set.of('。', '！', '？', '、'),
        Set.of('。', '！', '？'),
        Set.of('」', '』'),
        Set.of()));

Formats.registry().register(StreamFormat.PLAIN, MyParser::new);
```

重复注册同一个语言码或格式会抛异常，而不是静默覆盖。

## 开发

```bash
mvn test                  # 74 个测试
mvn package               # 生成 sentiflow4j/target/ 下的 jar
mvn install -DskipTests   # 把库装进本地仓库，示例模块才能引用
mvn -pl examples exec:java                          # 运行默认示例（en.DefaultStrategy）
mvn -pl examples exec:java@zh                       # 运行中文示例
mvn -pl examples exec:java -Dexec.mainClass=<完整类名>  # 运行任意示例
```

仓库是三模块 reactor：库代码在 `sentiflow4j/src/main/java`，可运行示例在独立的 `examples` 模块（`sentiflow4j-examples`），
不参与发布，示例用的 log4j2 控制台配置也只在这个模块里。DeepSeek 示例需要环境变量 `SENTIFLOW_EXAMPLES_DEEPSEEK_API_KEY`。

## 背景

<p align="center"><img src="images/tool-positioning.png" alt="SentiFlow 在断句工具中的定位"></p>

这是 [SentiFlow](https://github.com/Soyoger/sentiflow) 的 Java 移植。Python 版验证了规则集；这个版本是因为同样的切分逻辑要用在无法承载
Python 运行时的 JVM 服务里。算法是逐行对照移植的，所以相同输入、相同分块下，两个实现给出相同结果。

## 其他语言实现

| 语言 | 仓库 | 状态 |
|:---|:---|:---|
| Python | [Soyoger/sentiflow](https://github.com/Soyoger/sentiflow) | 已经发布 |

如果你维护了某个移植版，或希望支持其他语言，欢迎提 issue。

## 许可

[MIT](LICENSE)
