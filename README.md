# SentiFlow4J

[![Java 21+](https://img.shields.io/badge/Java-21+-16181d?style=flat-square)](https://openjdk.org/)
[![Version](https://img.shields.io/badge/version-1.0.0-2ea44f?style=flat-square)](./pom.xml)
[![License: MIT](https://img.shields.io/badge/License-MIT-yellow.svg?style=flat-square)](./LICENSE)
[![Python reference](https://img.shields.io/badge/Python%20reference-SentiFlow-3776AB?style=flat-square&logo=python&logoColor=white)](https://github.com/Soyoger/sentiflow)

English | [简体中文](./README.zh-CN.md)

**Docs:** <https://soyoger.github.io/sentiflow4j/>

> A Java library that normalizes streaming LLM token output into natural-language sentences.

LLM streaming responses arrive as tokenizer fragments, not sentences:

```
"Hel" "lo." " How" " are" " you?"
```

Piping those fragments straight into a UI, a TTS engine, or a translation pipeline produces half-sentences, punctuation
split across chunks, and Markdown torn apart mid-render. SentiFlow4J inserts a buffering layer and only emits at
**semantically complete sentence boundaries**, so downstream consumers receive text they can read, speak, or translate
directly.

![Token-by-token delivery versus sentence-by-sentence delivery](images/the-problem.png)

## Why not just split on `.`?

Because three things break immediately:

| Input                 | Naive split                | SentiFlow4J           |
|:----------------------|:---------------------------|:----------------------|
| `Dr. Smith arrived.`  | `Dr.` / `Smith arrived.`   | `Dr. Smith arrived.`  |
| `Pi is 3.14 exactly.` | `Pi is 3.` / `14 exactly.` | `Pi is 3.14 exactly.` |
| `Ask 1. Say yes.`     | `Ask 1.` / `Say yes.`      | `Ask 1. Say yes.`     |

It also absorbs closing quotes and brackets (`"go."`, `「走吧。」`), honours ordered-list markers, and refuses to cut
inside fenced code, inline code, or HTML blocks.

## Install

Java 21 or newer. Zero runtime dependencies.

```xml
<dependency>
    <groupId>io.github.soyoger</groupId>
    <artifactId>sentiflow4j</artifactId>
    <version>1.0.0</version>
</dependency>
```

Only the bundled example uses log4j, and it is declared `optional`, so it never reaches your classpath transitively.

## Quick start

```java
import io.github.soyoger.sentiflow.streams.SentenceStream;

SentenceStream stream = new SentenceStream();

for (String token : tokens) {
    for (String sentence : stream.feed(token)) {
        speak(sentence);          // emit downstream here
    }
}

for (String tail : stream.flush()) {
    speak(tail);                  // never lose trailing text
}
```

`feed()` returns a list, not a single value: one chunk can complete more than one sentence.

### Markdown

```java
import io.github.soyoger.sentiflow.streams.MarkdownStream;

MarkdownStream md = new MarkdownStream();

md.feed("```java\nint a = 1;\n");   // [] — the fence is still open
md.feed("```\nDone.\n");            // ["```java\nint a = 1;\n```\nDone."]
```

Markdown streams strip syntax (`#`, `**`, links) on output and never cut inside a fence, inline span, or HTML block.

### Lazy streams

```java
import io.github.soyoger.sentiflow.enums.StreamFormat;
import io.github.soyoger.sentiflow.streams.Sentences;

import java.util.List;
import java.util.stream.Collectors;

List<String> chunks = List.of("First one. ", "Second one!");

String joined = Sentences.of(chunks)                              // plain text
        .collect(Collectors.joining());

String plain = Sentences.of(chunks, StreamFormat.MARKDOWN)
        .collect(Collectors.joining());
```

The returned `Stream<String>` closes the underlying stream when it closes.

### Async

```java
import io.github.soyoger.sentiflow.streams.AsyncStreams;

import java.util.concurrent.Executor;
import java.util.concurrent.Executors;

Executor executor = Executors.newVirtualThreadPerTaskExecutor();

AsyncStreams.AsyncSentenceStream stream =
        new AsyncStreams.AsyncSentenceStream("tts", executor);

stream.feed(token).thenAccept(segments -> segments.forEach(this::speak));
```

Both flavours call the same engine, so split decisions are identical.

## Presets

<p align="center"><img src="images/presets.png" alt="Ten built-in strategies: six regular and four window presets"></p>

Ten built-in strategies. Pass the name as a string, or build your own.

| Name                | Behaviour                                                         |
|:--------------------|:------------------------------------------------------------------|
| `default`           | Chinese and English punctuation, confirmed timing                 |
| `standard`          | `default` plus multilingual sentence marks (`｡ ؟ ۔ । ።`)          |
| `standard_markdown` | `standard` with Markdown stripped and list markers merged         |
| `first_fast`        | Aggressive first sentence: commas emit immediately                |
| `first_fast_capped` | `first_fast` with a 4-char opening floor and 30-char later cap    |
| `tts`               | Eager timing, Markdown stripped, code dropped, 0.5 s idle timeout |
| `window_chars`      | Cut after 30 characters                                           |
| `window_tokens`     | Cut after 20 tokens                                               |
| `window_time`       | Cut after 100 ms of buffering                                     |
| `window_hybrid`     | Cut at 30 chars, 20 tokens, or 1 s, whichever comes first         |

### Custom strategy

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

### Window strategy

A window strategy replaces length limits with explicit thresholds.

```java
import io.github.soyoger.sentiflow.strategies.Window;
import io.github.soyoger.sentiflow.strategies.WindowStrategy;

WindowStrategy windowed = WindowStrategy.builder(Window.chars(40))
        .name("screen")
        .build();   // DIRECT is the default: cut exactly at the threshold
```

Window strategies carry **no terminators** by default, so only thresholds cut. Opt back into punctuation when
boundaries matter:

```java
import io.github.soyoger.sentiflow.enums.WindowCut;

import java.util.Set;

WindowStrategy snapped = WindowStrategy.builder(Window.chars(40))
        .name("screen")
        .restTerminators(Set.of('。', '！', '？'))
        .windowCut(WindowCut.NEAREST)   // snap to a nearby boundary
        .build();
```

`Window` accepts `chars`, `tokens`, `maxWait` (buffer age), and `timeout` (idle time). `WindowMode.ANY` fires on the
first satisfied dimension; `WindowMode.ALL` fires only when every dimension is satisfied.

## How it works

<p align="center"><img src="images/pipeline.png" alt="The five-stage streaming pipeline"></p>

1. **Buffer.** Received text stays in the pending buffer; nothing is emitted unrecoverably.
2. **Scan.** Every configured terminator is checked against abbreviation lists, decimal and thousand separators,
   ordered-list markers, and URL context.
3. **Confirm.** A sentence-final mark at the end of the buffer is *not* definitive — the next token may be a closing
   quote. `Timing.CONFIRMED` waits; `Timing.EAGER` does not.
4. **Protect.** The Markdown parser reports half-open spans the engine must not split. Emitting compacts the buffer and
   the spans by the same offset.
5. **Emit.** Confirmed punctuation wins over every length-based cut. Without one, the nearest safe cut is used:
   punctuation, then whitespace, then a hard offset.

`StreamingSplitEngine` is the whole algorithm. The stream classes only add lifecycle and error state.

## API surface

| Type                          | Purpose                                             |
|:------------------------------|:----------------------------------------------------|
| `SentenceStream`              | Blocking plain-text stream                          |
| `MarkdownStream`              | Blocking Markdown stream                            |
| `AsyncStreams`                | `CompletableFuture` facades                         |
| `Sentences`                   | Wrap an `Iterable<String>` into `Stream<String>`    |
| `StreamingSplitEngine`        | Engine without stream lifecycle                     |
| `Strategy` / `WindowStrategy` | Immutable rule sets, builder + `toBuilder()`        |
| `Presets`                     | The ten built-in strategies                         |
| `Languages` / `Formats`       | Extensible registries, `en` and `zh` pre-registered |
| `SentiFlowException`          | Base of the nine domain exceptions                  |

Streams expose `feed`, `flush`, `flushDue`, `reset`, `close`, `state`, `bufferedChars`, and `nextTimeout`.

### Lifecycle

`EMPTY` → `BUFFERING` → `EMPTY`. `close()` is terminal. If user code throws, the stream enters `ERROR` and refuses input
until `reset()` or `close()` — buffered text may be half-processed, so reusing it silently would be worse than failing
loudly.

### Extending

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

Registering an existing code or format throws instead of replacing it.

## Development

```bash
mvn test                  # 74 tests
mvn package               # jar in sentiflow4j/target/
mvn install -DskipTests   # install the library so the examples module can resolve it
mvn -pl examples exec:java                          # run the default demo (en.DefaultStrategy)
mvn -pl examples exec:java@zh                       # run the Chinese demo
mvn -pl examples exec:java -Dexec.mainClass=<FQCN>  # run any demo
```

The repository is a three-module reactor: the library lives in `sentiflow4j/src/main/java`, and the runnable demos live in a
separate `examples` module (`sentiflow4j-examples`) that never ships in the library jar, log4j2 console config included.
The DeepSeek demos need the `SENTIFLOW_EXAMPLES_DEEPSEEK_API_KEY` environment variable.

## Background

<p align="center"><img src="images/tool-positioning.png" alt="Where SentiFlow sits among sentence-splitting tools"></p>

This is a Java port of [SentiFlow](https://github.com/Soyoger/sentiflow). The Python original proved the rule set; this
version exists because the same splitting logic was needed in JVM services that cannot host a Python runtime. The
algorithm is a line-by-line port, so the two implementations make the same decisions for the same input and chunking.

## Implementations in other languages

| Language | Repository | Status |
|:---|:---|:---|
| Python | [Soyoger/sentiflow](https://github.com/Soyoger/sentiflow) | Released |

If you maintain a port, or would like support for another language, open an issue.

## License

[MIT](LICENSE)
