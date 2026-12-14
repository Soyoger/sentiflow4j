# Quickstart

[English](quickstart.md) | [简体中文](../zh/quickstart.md)

## Install

Java 21 or newer. Zero runtime dependencies.

```xml
<dependency>
    <groupId>io.github.soyoger</groupId>
    <artifactId>sentiflow4j</artifactId>
    <version>1.0.0</version>
</dependency>
```

Build from source:

```bash
git clone https://github.com/Soyoger/sentiflow4j.git
cd sentiflow4j
mvn package
```

The artifact lands in `target/sentiflow4j-1.0.0.jar`. Run the example:

```bash
mvn compile exec:java
```

## Pick a stream type

| Input | Synchronous | Asynchronous |
| --- | --- | --- |
| Plain text | `SentenceStream` | `AsyncStreams.AsyncSentenceStream` |
| Markdown | `MarkdownStream` | `AsyncStreams.AsyncMarkdownStream` |
| `Iterable<String>` wrapper | `Sentences.of()` / `SentiFlows.sentences()` | feed tokens into an async stream |

You never declare a language up front. The `default` preset recognizes Chinese and English punctuation.

## Synchronous plain text

```java
import io.github.soyoger.sentiflow.streams.SentenceStream;

import java.util.List;

SentenceStream stream = new SentenceStream("default");

for (String token : List.of("Nice ", "weather ", "today", ".", " Let's ", "go ", "out", "!")) {
    for (String sentence : stream.feed(token)) {
        System.out.println(sentence);
    }
}

for (String tail : stream.flush()) {
    System.out.println(tail);   // trailing text without punctuation
}
```

`feed()` returns a list because a single token can complete several sentences. Always call `flush()` at end of input, or the last segment stays buffered.

## Markdown

```java
import io.github.soyoger.sentiflow.streams.MarkdownStream;

MarkdownStream md = new MarkdownStream();   // standard_markdown, sentence mode

md.feed("```java\nint a = 1;\n");   // [] — the fence is still open
md.feed("```\nDone.\n");            // ["```java\nint a = 1;\n```\nDone."]
md.flush();                         // ["\n"]
```

The Markdown stream never cuts inside fenced code, inline code, or HTML blocks. Syntax markers are cleaned up on output; `standard_markdown` merges list markers, and `tts` drops code blocks entirely.

To keep code verbatim, use `standard_markdown` or set `preserveCode(true)` on your own strategy.

## Async streams

The async facade submits work to an `Executor` and keeps the same call shape.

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

Async and sync share one engine, so segmentation is identical; only the calling convention differs. Call `close()` when done.

## Wrapping an Iterable

When the tokens already exist as a collection, `Sentences` or the `SentiFlows` facade returns a `Stream<String>`.

```java
import io.github.soyoger.sentiflow.streams.Sentences;

import java.util.List;
import java.util.stream.Collectors;

List<String> chunks = List.of("First sentence. ", "Second one!");

String text = Sentences.of(chunks).collect(Collectors.joining());
```

The returned `Stream<String>` is lazy and closes the underlying stream on close.

```java
import io.github.soyoger.sentiflow.enums.StreamFormat;

String plain = Sentences.of(chunks, StreamFormat.MARKDOWN)
        .collect(Collectors.joining());
```

## Wiring a real model

SentiFlow4J does not depend on any model SDK. Feed each text delta your client produces.

```java
SentenceStream stream = new SentenceStream("first_fast");

for (String delta : llmClient.stream(prompt)) {      // pseudo-code: any token source
    for (String sentence : stream.feed(delta)) {
        tts.speak(sentence);                        // speak only complete sentences
    }
}
for (String tail : stream.flush()) {
    tts.speak(tail);
}
```

The SDK produces string fragments; buffering and segmentation stay in SentiFlow4J.

## Choose a strategy

Ten built-in presets: six regular strategies plus four window strategies.

```java
new SentenceStream("default");
new SentenceStream("standard");
new MarkdownStream("standard_markdown");
new SentenceStream("first_fast");
new SentenceStream("first_fast_capped");
new SentenceStream("tts");

new SentenceStream("window_chars");
new SentenceStream("window_tokens");   // needs a custom token counter
new SentenceStream("window_time");
new SentenceStream("window_hybrid");
```

| Preset | Use case |
| --- | --- |
| `default` | General punctuation segmentation |
| `standard` | Multilingual sentence-final punctuation |
| `standard_markdown` | Markdown rendering |
| `first_fast` | First-sentence latency first |
| `first_fast_capped` | Fast first segment, bounded length afterwards |
| `tts` | Speech synthesis |
| `window_chars` | Character cap (30 chars) |
| `window_tokens` | Token cap (20 tokens) |
| `window_time` | Buffer-age cap (100 ms) |
| `window_hybrid` | Combined char / token / time caps |

Window strategies carry **no terminators**: only thresholds cut. Opt back into punctuation with `restTerminators(...)`.

Exact defaults live in [Reference → Built-in strategies](reference.md#3-built-in-strategies).

## Custom strategies

```java
import io.github.soyoger.sentiflow.strategies.Strategy;
import io.github.soyoger.sentiflow.streams.SentenceStream;

import java.util.Set;

Strategy support = Strategy.builder()
        .name("support")
        .firstTerminators(Set.of(',', '.', '?', '!', '，', '。', '？', '！'))
        .restTerminators(Set.of('.', '!', '?', '。', '！', '？'))
        .firstMinLength(4)
        .restMaxLength(80)
        .timeout(0.8)
        .abbreviations(Set.of("e.g", "etc"))
        .build();

SentenceStream stream = new SentenceStream(support);
```

`Strategy` is immutable. Use `toBuilder()` to derive a variant without touching the original.

Window strategies, language packs, and format parsers are covered in the [Extending guide](extending.md).

## Next

- [Guides](guides.md): streaming modes, Markdown, timing, lifecycle, production wiring.
- [Reference](reference.md): public API, strategies, windows, enums, errors.
- [Extending](extending.md): customization and extension points.
- [Design](design.md): architecture and decision records.
