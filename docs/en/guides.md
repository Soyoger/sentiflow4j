# Guides

[English](guides.md) | [简体中文](../zh/guides.md)

## 1. Streaming model

SentiFlow4J exposes four stream facades and two pull-mode entry points.

| API | Input | Output style |
| --- | --- | --- |
| `SentenceStream` | Synchronous plain-text chunks | Push |
| `MarkdownStream` | Synchronous Markdown chunks | Push |
| `AsyncStreams.AsyncSentenceStream` | Asynchronous plain-text chunks | Push |
| `AsyncStreams.AsyncMarkdownStream` | Asynchronous Markdown chunks | Push |
| `Sentences.of()` | Synchronous `Iterable<String>` | Pull |
| `SentiFlows.sentences()` | Synchronous `Iterable<String>` | Pull |

### Push mode

Use push mode when the application controls arrival of chunks, scheduling, or backpressure.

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

### Pull mode

When input is already an `Iterable`, `Sentences.of()` returns a lazy `Stream<String>`.

```java
import io.github.soyoger.sentiflow.enums.StreamFormat;
import io.github.soyoger.sentiflow.streams.Sentences;

Sentences.of(chunks, StreamFormat.PLAIN)
        .forEach(this::handle);
```

The wrapper closes the underlying stream on `Stream.close()`. Use try-with-resources or `onClose`:

```java
try (var sentences = Sentences.of(chunks, StreamFormat.PLAIN)) {
    sentences.forEach(this::handle);
}
```

### Async push mode

The async facade submits each operation to an `Executor` and returns `CompletableFuture`.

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

`MarkdownStream` and `AsyncMarkdownStream` default to `standard_markdown`.

The Markdown parser protects atomic blocks first, then the sentence strategy applies:

| Structure | Target behavior |
| --- | --- |
| Fenced code block | Emitted as one complete block |
| Inline code | Never split inside backticks |
| Table | Emitted as whole rows or whole table, never a half row |
| Heading, quote | Sentence-level inside the line, block boundary also emitted |
| List item | Marker merged with the first sentence |
| HTML block | Preserved atomically until a blank line |
| Unknown Markdown | Degrades to plain text, no character loss |

The parser covers a practical Markdown subset, not full CommonMark. Unclosed fences, malformed tables, and unknown constructs must degrade safely.

### Sentence and block modes

- `StreamMode.SENTENCE`: emit sentence-sized segments while respecting atomic blocks.
- `StreamMode.BLOCK`: emit blocks such as paragraphs, headings, list items, tables, and fences.

```java
import io.github.soyoger.sentiflow.enums.StreamMode;
import io.github.soyoger.sentiflow.strategies.StrategyRef;
import io.github.soyoger.sentiflow.streams.MarkdownStream;

MarkdownStream stream = new MarkdownStream(
        StrategyRef.named("standard_markdown"), StreamMode.BLOCK, 4096, null);
```

Block mode cuts on exactly three signals: a whole table row, a whole heading or thematic break line, and a blank-line separated paragraph.

A closed fence is **not** a block terminator by itself: the block keeps buffering after the closing fence until a blank line arrives or `flush()` is called. This matches the Python reference.

## 3. Timing and windows

Two timing concepts are deliberately separate:

| Concept | Starts at | Purpose |
| --- | --- | --- |
| `Window.maxWait` | First non-empty buffer | Cap total wait |
| `Window.timeout` | Last `feed()` | Flush idle residue |
| `Strategy.timeout` | Last `feed()` | Idle timeout for regular strategies |

### Sync time driving

Sync streams run no background timer. The caller drives time-based emission via `flushDue()`.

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

`nextTimeout()` returns the seconds until the next time-driven emission, suitable for scheduling; it returns `null` when no time dimension exists.

### Token windows

Without an injected counter, each `feed()` counts as one token. That controls pacing, but results depend on chunk boundaries.

Inject a `TokenCounter` (functional interface, `int count(String text)`) for model-token semantics or chunk-independent results.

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

### Direct and nearest cuts

- `WindowCut.DIRECT`: cut at the configured offset. Deterministic and cheap, but may split words, numbers, or URLs.
- `WindowCut.NEAREST`: prefer nearby punctuation or whitespace, fall back to a hard cut.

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

Window strategies carry no terminators, so punctuation never triggers a cut; `NEAREST` degrades to whitespace and then to a hard cut. Opt back into punctuation for semantic boundaries:

```java
import io.github.soyoger.sentiflow.strategies.Presets;

import java.util.Set;

WindowStrategy marked = Presets.WINDOW_CHARS.toBuilder()
        .name("marked")
        .firstTerminators(Set.of('.', '!', '?', '。', '！', '？'))
        .restTerminators(Set.of('.', '!', '?', '。', '！', '？'))
        .windowCut(WindowCut.NEAREST)
        .build();
```

## 4. Lifecycle

| Method | Purpose |
| --- | --- |
| `feed(chunk)` | Append one string, return completed segments |
| `flush()` | Emit the remaining buffer and reset |
| `flushDue()` | Check time thresholds without closing |
| `reset()` | Discard open state, for recovery or reuse |
| `close()` | Close the stream; create a new instance afterwards |

`close()` does not call `flush()` implicitly. Call `flush()` first to keep the remaining text.

```java
stream.state();          // EMPTY / BUFFERING / CLOSED / ERROR
stream.bufferedChars();  // buffered characters right now
stream.nextTimeout();    // seconds to next time-driven emission, or null
```

## 5. Errors and recovery

| Error | Meaning | Handling |
| --- | --- | --- |
| `StrategyNotFoundException` | Unknown preset name | Use a valid name or pass a strategy object |
| `InvalidStrategyException` | Invalid strategy field | Fix the constructor arguments |
| `InvalidWindowException` | Invalid window configuration | Configure at least one valid dimension |
| `StreamClosedException` | Operation after close | Create a new stream |
| `StreamErrorStateException` | Operation in error state | Call `reset()` or `close()` |
| `LanguageNotFoundException` | Unknown language code | Register it first or use a built-in code |
| `InvalidLanguageException` | Invalid or duplicate language | Fix fields or avoid duplicate registration |
| `FormatNotFoundException` | No parser for the format | Register a parser factory first |
| `EngineNotImplementedException` | Optional operation unavailable in a custom engine | Check the custom engine |
| `IllegalArgumentException` | `feed()` got `null`, or `hardLimit` is not positive | Pass a non-empty string and a positive limit |

User components such as `TokenCounter` should be pure. After they throw, treat the stream as unknown state and reset before reuse.

## 6. Concurrency constraints

- Stream instances are not thread-safe.
- Do not share one instance across concurrent requests.
- Do not call `feed()` concurrently on the same async instance: `CompletableFuture` order does not guarantee submission order.
- Strategy and window objects are immutable and shareable.
- Iterators are single-consumer.
- `LanguageRegistry` and `FormatRegistry` registration methods are synchronized, but registration belongs at startup.

## 7. Production checklist

- Call `flush()` on every completion path.
- Call `flushDue()` for sync time-based strategies.
- Use a content-based `TokenCounter` for token windows.
- Use one stream instance per request or session.
- Set `hardLimit` for your memory budget.
- Markdown atomic blocks may temporarily exceed ordinary bounds.
- Call `close()` when done; use try-with-resources in pull mode.
- Add integration tests with real chunk sources and downstream components.

## 8. Performance

The current implementation rescans the pending buffer on every `feed()` and after compaction:

- Plain text is bounded by `hardLimit`, `restMaxLength`, or window dimensions, so per-`feed()` cost is bounded in practice.
- Unclosed atomic blocks (fences, HTML blocks) buffer until closed or `flush()`; per-call cost grows with block size.
- Incremental scanning is a possible future optimization, not a current guarantee.

See [Design §11](design.md#11-performance-characteristics).
