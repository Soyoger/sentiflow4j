# Reference

[English](reference.md) | [简体中文](../zh/reference.md)

This page defines the public API contract. For install and a runnable example, see [Quickstart](quickstart.md).

## 1. Public API

### Stream classes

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

`MarkdownStream` shares the signatures with `DEFAULT_STRATEGY = "standard_markdown"`.

`BaseStream` carries members shared by all facades:

```java
public abstract class BaseStream {
    public StrategyRules strategy();
    public StreamState state();
    public StreamMode mode();
    public int hardLimit();
    public TokenCounter tokenCounter();     // null when not injected
    public StreamFormat format();
    public int bufferedChars();
    public Double nextTimeout();            // null when no time dimension

    public List<String> feed(String chunk);
    public List<String> flush();
    public List<String> flushDue();
    public void reset();
    public void close();
}
```

`feed()` returns a list rather than a single string because one chunk may complete several segments.

### Async facade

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

    public static final class AsyncMarkdownStream { /* same, defaults to standard_markdown */ }
}
```

Async wraps the sync facade: one engine, one set of decisions, only the call is dispatched to an `Executor`.

### Iterable wrapper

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

Default strategies:

| Format | Default strategy |
| --- | --- |
| `StreamFormat.PLAIN` | `default` |
| `StreamFormat.MARKDOWN` | `standard_markdown` |

The returned `Stream<String>` is lazy and closes the underlying stream on `close()`.

### Strategy resolution

```java
public interface StrategyRef {
    static StrategyRef named(String name);
}

public final class StrategyResolver {
    public static StrategyRules resolve(StrategyRef strategy);
    public static StrategyRules resolve(String name);
}
```

- `Strategy` and `WindowStrategy` implement `StrategyRef`, so they can be passed directly to stream constructors.
- Strings resolve to one of the ten built-in presets via `StrategyRef.named(name)`.
- Unknown names throw `StrategyNotFoundException`.
- `Presets.get(name)` looks up a preset.

### Facade entry points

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

## 2. Strategy model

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

| Field | Type | Default | Constraint |
| --- | --- | --- | --- |
| `chars` | `Integer` | `null` | Positive when set |
| `tokens` | `Integer` | `null` | Positive when set |
| `maxWait` | `Double` | `null` | Finite positive when set |
| `timeout` | `Double` | `null` | Finite positive when set |
| `mode` | `WindowMode` | `WindowMode.ANY` | Non-null |

At least one dimension must be configured. `dimensions()` returns configured names in the stable order `chars`, `tokens`, `max_wait`, `timeout`.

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
    public Integer restMaxLength();         // null means no cap
    public Double timeout();                // null means disabled
    public Set<String> abbreviations();
    public boolean protectNumbers();
    public Set<Character> closers();
    public boolean stripMarkdown();
    public boolean mergeListMarkers();
    public boolean preserveCode();
    public Timing timing();
}
```

`Strategy` has no `window` or `windowCut`.

### `WindowStrategy`

```java
public final class WindowStrategy implements StrategyRules {
    public static Builder builder(Window window);
    public Builder toBuilder();

    public Window window();
    public WindowCut windowCut();
    // plus the 11 getters shared with Strategy (no restMaxLength / timeout)
}
```

`WindowStrategy` has no `restMaxLength` and no top-level `timeout`. Idle timing uses `Window(timeout=...)`.

**Terminator sets default to empty**: window strategies cut only on thresholds and never early-cut on punctuation. Opt back in through `toBuilder()` with explicit `firstTerminators` / `restTerminators`.

Regular `Strategy` rejects empty terminator sets, because an empty set would make punctuation segmentation meaningless.

### Text-processing switches

`stripMarkdown`, `mergeListMarkers`, and `preserveCode` only take effect on Markdown streams (`MarkdownStream` / `AsyncMarkdownStream`) when `stripMarkdown=true`. Plain-text streams ignore all three. `mergeListMarkers` and `preserveCode` are sub-options of cleaning that control list markers and code blocks. Cleaning removes syntax characters, so text conservation no longer holds once enabled.

### Immutable derivation

Both strategy classes expose `toBuilder()`:

```java
Strategy stricter = support.toBuilder().restMaxLength(50).build();
WindowStrategy wider = Presets.WINDOW_CHARS.toBuilder().window(Window.chars(160)).build();
```

`build()` re-validates and returns a new instance; the original is untouched.

## 3. Built-in strategies

### Regular strategies

| Name | First terminators | Rest terminators | `firstMinLength` | `restMaxLength` | `timeout` | `timing` | Text processing |
| --- | --- | --- | --- | --- | --- | --- | --- |
| `default` | six CN/EN marks | six CN/EN marks | 0 | `null` | `null` | `confirmed` | none |
| `standard` | six + multilingual final | six + multilingual final | 0 | `null` | `null` | `confirmed` | none |
| `standard_markdown` | same as `standard` | same as `standard` | 0 | `null` | `null` | `confirmed` | strip emphasis, merge list markers, abbreviation guard |
| `first_fast` | six CN/EN marks | `。？！.!?` | 0 | `null` | `null` | `confirmed` | none |
| `first_fast_capped` | six CN/EN marks | `。？！.!?` | 4 | 30 | `null` | `confirmed` | none |
| `tts` | six CN/EN marks | `。？！.!?` | 4 | 30 | 0.5 | `eager` | strip emphasis, drop code blocks |

The six default marks are `，` `。` `？` `！` `：` `；` and `,` `.` `?` `!` `:` `;`.

`MULTILINGUAL_TERMINATORS` is `｡؟۔।॥።։។။།`, added only by the `standard` family.

### Window strategies

| Name | Window | `windowCut` | `timing` |
| --- | --- | --- | --- |
| `window_chars` | `Window(chars=30)` | `direct` | `confirmed` |
| `window_tokens` | `Window(tokens=20)` | `direct` | `confirmed` |
| `window_time` | `Window(maxWait=0.1)` | `direct` | `confirmed` |
| `window_hybrid` | `Window(chars=30, tokens=20, maxWait=1.0, mode=ANY)` | `direct` | `confirmed` |

All four window presets carry **no terminators**; only thresholds cut. Opt back in with `toBuilder()`.

### Shared defaults

| Field | Default |
| --- | --- |
| `protectNumbers` | `true` |
| `closers` | `”’）》」』】` and `"')]}` |
| `abbreviations` | empty set |
| `stripMarkdown` | `false` |
| `mergeListMarkers` | `false` |
| `preserveCode` | `true` |
| `timing` | `Timing.CONFIRMED` |

## 4. Cut selection

### `direct`

Emits `buffer[0:limit]` without searching for punctuation, whitespace, or protected spans.

The implementation uses `Math.max(1, limit)`, so at least one character is cut and zero-length segments cannot loop forever.

Suits deterministic bounds where cost matters more than semantic integrity.

### `nearest`

Within `buffer[0:limit]`, picks a cut point in this order:

1. Nearest punctuation plus trailing closers.
2. When the limit lands inside a word or number, step back to a whitespace or token boundary.
3. Hard cut at the limit.

For numbers, URLs, and version strings, `nearest` may widen the threshold at most twice, 25% each time, never past `hardLimit`.

Without a terminator set, `nearest` degrades to whitespace boundaries, then to a hard cut.

Regular `Strategy.restMaxLength` always uses `nearest` semantics.

## 5. Enums

### `Timing`

| Constant | Wire value | Meaning |
| --- | --- | --- |
| `CONFIRMED` | `confirmed` | Confirm a boundary with following context when needed |
| `EAGER` | `eager` | Try to emit as soon as sentence-final punctuation appears |

### `WindowCut`

| Constant | Wire value | Meaning |
| --- | --- | --- |
| `DIRECT` | `direct` | Cut at the computed offset |
| `NEAREST` | `nearest` | Prefer a nearby semantic boundary |

### `WindowMode`

| Constant | Wire value | Meaning |
| --- | --- | --- |
| `ANY` | `any` | Fire when any configured dimension is satisfied |
| `ALL` | `all` | Fire only when every configured dimension is satisfied |

### `StreamFormat`

| Constant | Wire value | Meaning |
| --- | --- | --- |
| `PLAIN` | `plain` | Plain text, no atomic protection |
| `MARKDOWN` | `markdown` | Protect fences and inline code |

### `StreamMode`

| Constant | Wire value | Meaning |
| --- | --- | --- |
| `SENTENCE` | `sentence` | Emit sentence-sized segments |
| `BLOCK` | `block` | Emit blocks |

### `StreamState`

| Constant | Meaning |
| --- | --- |
| `EMPTY` | No buffer |
| `BUFFERING` | Buffering |
| `CLOSED` | Permanently closed |
| `ERROR` | Needs `reset()` or `close()` |

Every enum offers `value()` and `fromValue(String)`; the latter rejects unknown spellings.

## 6. Errors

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

| Error | Trigger |
| --- | --- |
| `StrategyNotFoundException` | Unknown built-in strategy name |
| `InvalidStrategyException` | Invalid strategy field |
| `InvalidWindowException` | Invalid window field |
| `LanguageNotFoundException` | Unknown language code |
| `InvalidLanguageException` | Invalid or duplicate language |
| `FormatNotFoundException` | No parser factory for the format |
| `StreamClosedException` | Operation after close |
| `StreamErrorStateException` | Operation in error state |
| `EngineNotImplementedException` | Optional operation unavailable in a custom engine; the built-in engine implements every public operation |
| `IllegalArgumentException` | `feed()` got `null`, `hardLimit` not positive, or an empty/duplicate registry key |

## 7. Extension API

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

See the [Extending guide](extending.md) for examples and extension boundaries.
