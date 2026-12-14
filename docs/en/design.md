# Design

[English](design.md) | [简体中文](../zh/design.md)

This page explains why SentiFlow4J is built the way it is. Exact signatures and defaults live in the [Reference](reference.md).

## 1. Goals

SentiFlow4J normalizes LLM streaming tokens into sentences or blocks for UI, TTS, translation, and similar consumers.

1. Treat plain text and Markdown separately.
2. Share one semantic model between sync and async APIs.
3. Keep splitting rules data-driven and replaceable.
4. Support Chinese and English, including mixed text.
5. Ship zero third-party runtime dependencies.
6. Preserve text (except with Markdown cleaning) and never retract emitted output.

## 2. Non-goals

- Semantic or topical chunking.
- Tokenization or part-of-speech analysis.
- Framework-specific pipelines inside the core package.
- Full CommonMark parsing.
- HTML sanitization or content moderation.
- Automatic language detection in 1.0.

## 3. Architecture

```text
chunk → FormatParser → BoundaryScanner → Strategy → Emitter
```

| Layer | Responsibility |
| --- | --- |
| Stream facade | Input validation (non-empty `String` only), scheduling, lifecycle |
| Format parser | Maintains plain/Markdown state and atomic blocks |
| Boundary scanner | Finds candidate boundaries, makes no decision |
| Strategy | Decides cut, wait, merge, or force-cut |
| Emitter | Guarantees text conservation, deduplication, buffer compaction |

### Source layout

```text
src/main/java/io/github/soyoger/sentiflow/
├── engine/          # engine, boundary scanning, cut computation
├── enums/           # public enums
├── errors/          # exception hierarchy
├── formats/         # format parsers and registry
├── languages/       # language profiles and registry
├── strategies/      # strategy model, presets, validation, resolution
├── streams/         # sync/async facades and iterable wrapper
├── support/         # CharSet and other internal helpers
└── SentiFlows.java  # facade entry point and public type summary
```

### Dependency rules

- `strategies` does not depend on `streams`.
- `formats` does not depend on concrete strategies.
- `languages` only provides immutable data and registration.
- The core package depends on no LLM framework or SDK.
- Example-only log4j2 is scoped to the `examples` profile and never enters the published jar.

## 4. Core invariants

| Invariant | Meaning |
| --- | --- |
| Text conservation | With `stripMarkdown` off, `String.join("", outputs) == String.join("", inputs)`; cleaning removes Markdown syntax by design |
| No retraction | Emitted text is never modified or withdrawn |
| Idempotent flush | Repeated `flush()` yields no duplicate output |
| Bounded plain text | Ordinary buffers respect configured caps |
| Atomic exception | Markdown atomic blocks may temporarily exceed caps |

Chunk independence is conditional:

| Configuration | Chunk independent |
| --- | --- |
| Character rules | Yes |
| Content-based `TokenCounter` without time dimensions | Yes |
| Default feed-counting token window | No |
| `maxWait` or `timeout` | No |
| Markdown atomic blocks | Constrained by block integrity |

## 5. Two-stage segmentation

The `first_fast` family optimizes first-output latency while keeping later segments semantically whole. `default` and `standard` use one rule set throughout.

- First segment: rich punctuation with an optional minimum length.
- Later segments (only the `first_fast` family): sentence-final punctuation plus a length cap.
- After `flush()` resets state, the next round re-applies the first-segment rules.

This is the main behavioral difference from splitters that use one rule set for the whole stream.

## 6. Two strategy types and built-in presets

### Regular `Strategy`

Uses punctuation, `restMaxLength`, and a top-level `timeout`. No `window`.

### `WindowStrategy`

Uses an explicit `Window` and `windowCut`. No `restMaxLength`, no top-level `timeout`.

Terminator sets default to empty and cut only on thresholds; punctuation must be enabled explicitly via `toBuilder()`.

This split keeps regular strategies from carrying a meaningless `window=null` and keeps the regular API smaller.

### Ten built-in presets

`Presets` exposes exactly ten presets: six regular `Strategy` values and four `WindowStrategy` values. Every preset is an immutable instance, and `toBuilder()` derivation never mutates the preset. Names resolve through `Presets.get(name)`; unknown names throw `StrategyNotFoundException`.

| Preset | Family | Cut basis | Caps |
| --- | --- | --- | --- |
| `default` | Regular | CN/EN punctuation | `hardLimit` only |
| `standard` | Regular | CN/EN plus multilingual punctuation | `hardLimit` only |
| `standard_markdown` | Regular | Same as `standard` | `hardLimit` only |
| `first_fast` | Regular | Rich punctuation first, sentence-final only after | `hardLimit` only |
| `first_fast_capped` | Regular | Same as `first_fast` | `firstMinLength=4`, `restMaxLength=30` |
| `tts` | Regular | Same as `first_fast_capped`, eager | `firstMinLength=4`, `restMaxLength=30`, `timeout=0.5` |
| `window_chars` | Window | Threshold only | `chars=30` |
| `window_tokens` | Window | Threshold only | `tokens=20` |
| `window_time` | Window | Threshold only | `maxWait=0.1` |
| `window_hybrid` | Window | Threshold only | `chars=30`, `tokens=20`, `maxWait=1.0` |

### Shared rule sets

| Name | Characters | Source |
| --- | --- | --- |
| `Defaults.TERMINATORS` | `，。？！：；,.?!:;` | Union of the `zh` and `en` language profiles |
| `Defaults.SENTENCE_FINAL` | `。？！.!?` | Sentence-final marks from the same profiles |
| `Defaults.MULTILINGUAL_TERMINATORS` | `｡؟۔।॥።։។။།` | Sentence-final marks for scripts without built-in profiles |
| `Defaults.CLOSERS` | `”’）》」』】` and `"')]}` | Closers from the same profiles |

All presets with a terminator set share these boundary rules:

- A boundary absorbs its punctuation plus immediately following punctuation and closers.
- A `.` followed by a letter or digit is not a boundary; `.` inside abbreviations or URLs is not a boundary.
- With `protectNumbers` on, `,` or `.` between two digits is not a boundary.
- A leading ordered list marker (`1.` or `1)`) is not a boundary.
- Under `confirmed` timing, sentence-final punctuation at the buffer end is not yet a confirmed boundary; `eager` emits immediately.
- `flush()` is the only path that ignores all caps and atomic blocks, and it resets first-segment state.

### Shared defaults for the ten presets

| Field | Default | Meaning |
| --- | --- | --- |
| `protectNumbers` | `true` | `,` or `.` between digits is never split |
| `closers` | `Defaults.CLOSERS` | Closing quotes and brackets stay with their segment |
| `abbreviations` | empty set | Exception unless a preset enables it |
| `stripMarkdown` | `false` | Keep Markdown syntax |
| `mergeListMarkers` | `false` | List markers may become their own segment |
| `preserveCode` | `true` | Fenced and inline code stay atomic |
| `timing` | `Timing.CONFIRMED` | Sentence-final punctuation waits for context |

`hardLimit` (default 4096) applies to every preset, including those with no other cap. `stripMarkdown`, `mergeListMarkers`, and `preserveCode` only take effect on Markdown streams.

### Regular presets

#### `default`

```java
Strategy DEFAULT = Strategy.of("default");
```

- Uses `Defaults.TERMINATORS` for both segments: one rule set for the whole stream.
- No `firstMinLength`, `restMaxLength`, or `timeout`: only `hardLimit` can force a cut.
- Segment length is fully punctuation-driven and varies with input.
- Fits cases where one punctuation rule set is enough.

#### `standard`

```java
Strategy STANDARD = Strategy.builder()
        .name("standard")
        .firstTerminators(STANDARD_TERMINATORS)
        .restTerminators(STANDARD_TERMINATORS)
        .build();
```

- Adds 10 sentence-final marks for scripts without built-in profiles, in both stages.
- Without them, such scripts would have no candidate boundary and wait for `hardLimit` or `flush()`.
- Otherwise identical to `default`: no length or time caps.
- Fits mixed Chinese, English, and other scripts.

#### `standard_markdown`

```java
Strategy STANDARD_MARKDOWN = STANDARD.toBuilder()
        .name("standard_markdown")
        .abbreviations(EnProfile.EN.abbreviations())
        .stripMarkdown(true)
        .mergeListMarkers(true)
        .build();
```

- Same terminator set as `standard`, plus English abbreviations, so `dr.`, `e.g.`, and `u.s.` do not trigger a cut.
- `stripMarkdown=true` removes Markdown syntax from output: the sanctioned exception to text conservation.
- `mergeListMarkers=true` drops list markers but keeps indentation, so a marker never becomes its own segment.
- `preserveCode=true` keeps fenced and inline code while cleaning other syntax.
- Fits Markdown model output rendered as plain text.

#### `first_fast`

```java
Strategy FIRST_FAST = Strategy.builder()
        .name("first_fast")
        .restTerminators(Defaults.SENTENCE_FINAL)
        .build();
```

- First segment uses `Defaults.TERMINATORS`, so the first comma or colon releases the opening text.
- Later segments use only `。？！.!?` to stay semantically whole.
- No length or time caps; after `flush()` the next round re-applies first-segment rules.
- Fits cases where time-to-first-token matters more than early granularity.

#### `first_fast_capped`

```java
Strategy FIRST_FAST_CAPPED = FIRST_FAST.toBuilder()
        .name("first_fast_capped")
        .firstMinLength(4)
        .restMaxLength(30)
        .build();
```

- `firstMinLength=4` requires the first boundary at offset 4 or later, avoiding one- or two-character openings.
- `restMaxLength=30` force-cuts when later buffers exceed 30 characters; the first segment is unaffected.
- Force cuts always use `nearest`: punctuation, then whitespace, then a hard cut. Numbers, versions, and URLs may push the offset out at most twice, 25% each.
- Fits subtitles and speech, where long unpunctuated text still needs a bound.

#### `tts`

```java
Strategy TTS = FIRST_FAST_CAPPED.toBuilder()
        .name("tts")
        .stripMarkdown(true)
        .preserveCode(false)
        .timeout(0.5)
        .timing(Timing.EAGER)
        .build();
```

- Inherits `firstMinLength=4`, `restMaxLength=30`, and two-stage punctuation.
- `timing=EAGER` emits on configured punctuation without waiting for context; a closer arriving in the next token falls into the following segment.
- `timeout=0.5` releases pending text after half a second without input, still preferring punctuation via `nearest`.
- `stripMarkdown=true` with `preserveCode=false` removes both Markdown syntax and code content, because speech should read neither markers nor code.
- Fits real-time speech synthesis.

### Window presets

All four are `WindowStrategy` with `windowCut=WindowCut.DIRECT`, empty terminator sets, and no `restMaxLength` or top-level `timeout`. Only thresholds cut: direct takes `max(1, limit)`, deliberately bypassing punctuation, whitespace, and atomic protection. `flush()` still releases the trailing residue.

#### `window_chars`

```java
WindowStrategy WINDOW_CHARS = WindowStrategy.builder(Window.chars(30))
        .name("window_chars")
        .windowCut(WindowCut.DIRECT)
        .build();
```

- Emits once the buffer reaches 30 characters, exactly at offset 30.
- Chunk independent: the same text produces the same segments however it is chunked.
- May split words, numbers, or URLs in half.
- Fits cases where a fixed character budget beats word integrity.

#### `window_tokens`

```java
WindowStrategy WINDOW_TOKENS = WindowStrategy.builder(Window.tokens(20))
        .name("window_tokens")
        .windowCut(WindowCut.DIRECT)
        .build();
```

- Fires at 20 tokens. Without an injected `TokenCounter`, counting is non-empty `feed()` calls since the last emit and the cut is the whole buffer, so segment length depends on chunking.
- With an injected `TokenCounter`, the threshold maps back to a character offset through a small lexer, keeping the cut deterministic and chunk independent.
- Fits downstream billing or rate limits measured in tokens.

#### `window_time`

```java
WindowStrategy WINDOW_TIME = WindowStrategy.builder(Window.maxWait(0.1))
        .name("window_time")
        .windowCut(WindowCut.DIRECT)
        .build();
```

- Emits the whole buffer once it has been non-empty for 100 ms.
- `maxWait` measures buffer age, not idleness, so a steadily fed stream also emits roughly every 100 ms.
- Timers are evaluated in `feed()` and `flushDue()`; when the producer stops, `flushDue()` or `flush()` must release the text.
- Fits latency-sensitive UIs with variable segment length.

#### `window_hybrid`

```java
WindowStrategy WINDOW_HYBRID = WindowStrategy.builder(
                new Window(30, 20, 1.0, null, WindowMode.ANY))
        .name("window_hybrid")
        .windowCut(WindowCut.DIRECT)
        .build();
```

- Default `WindowMode.ANY`: whichever arrives first wins among 30 characters, 20 tokens, and 1 second.
- The cut uses the first triggered dimension in the stable order `chars`, `tokens`, `max_wait`, `timeout`.
- `toBuilder().window(new Window(30, 20, 1.0, null, WindowMode.ALL))` requires every dimension and takes the last triggered offset.
- A good general cap: short segments under load, with a time backstop when the stream stalls.

### Derived variants

```java
WindowStrategy short20 = Presets.WINDOW_CHARS.toBuilder()
        .window(Window.chars(20))
        .build();

WindowStrategy marked = Presets.WINDOW_CHARS.toBuilder()
        .firstTerminators(Set.of('。', '！', '？', '.', '!', '?'))
        .restTerminators(Set.of('。', '！', '？', '.', '!', '?'))
        .windowCut(WindowCut.NEAREST)
        .build();
```

- `toBuilder()...build()` re-validates and returns a new immutable instance; the preset is untouched.
- Adding terminators back to a window strategy re-enables punctuation cuts; `nearest` then degrades through punctuation, whitespace, and hard cut.
- The families do not mix: `Strategy` has no `window`, and `WindowStrategy` has no `restMaxLength` or top-level `timeout`.

## 7. Window dimensions

| Dimension | Measures | Starts at |
| --- | --- | --- |
| `chars` | Buffered characters | Buffer start |
| `tokens` | Feed count or injected counter | Buffer start |
| `maxWait` | Elapsed time | First non-empty buffer |
| `timeout` | Idle time | Last `feed()` |

`WindowMode.ANY` is the default to keep latency bounds. `ALL` is only for cases where every condition must hold.

## 8. Cut selection

`direct` favors deterministic offsets and low cost, at the risk of splitting words, numbers, or URLs.

`nearest` protects semantic boundaries:

1. Nearest punctuation and closers.
2. Whitespace or token boundaries.
3. Hard cut.

Without a terminator set, `nearest` degrades to whitespace, then to a hard cut.

Regular `restMaxLength` always uses `nearest`.

## 9. Markdown coverage

The parser covers a practical subset:

- ATX headings.
- Backtick or tilde fenced code blocks.
- Single- and multi-backtick inline code.
- Block HTML tags and comments, protected until a blank line.
- Emphasis, lists, quotes, links, images, tables, thematic breaks.
- Hard line breaks.

Block mode (`StreamMode.BLOCK`) emits by block structure rather than sentence punctuation: whole table rows, whole heading and thematic-break lines, blank-line separated paragraphs, and atomic fenced or HTML blocks. List markers stay with the first sentence.

A closed fence is not a block terminator by itself, matching the Python reference: after the closing fence the block still needs a blank line or `flush()`.

Not covered: full CommonMark, footnotes, entity decoding, math rendering, or faithful nested-block semantics.

Degradation rules:

- Unclosed fence: emitted as a complete code block at end of input.
- Unclosed inline code: backticks treated as ordinary characters.
- Malformed table: degrades to a paragraph without losing text.
- Unknown Markdown: degrades to plain text.

Priority:

1. Text conservation.
2. Atomic block integrity.
3. Window, `restMaxLength`, and `hardLimit`.
4. Sentence punctuation.

Window presets configure no punctuation, so rule 4 does not apply to them.

## 10. Lifecycle and concurrency

```text
EMPTY → BUFFERING → EMPTY
  │          │
  │          └── flush() → EMPTY
  └── close() → CLOSED
```

- Stream instances are not thread-safe.
- Async instances reject concurrent `feed()`; `CompletableFuture` does not guarantee submission order equals completion order.
- Strategy and window objects are immutable and shareable.
- Cancellation exceptions propagate unchanged.
- `close()` never calls `flush()` implicitly.

## 11. Performance characteristics

The current implementation re-analyzes the pending buffer on every `feed()` and after compaction. This keeps offsets correct under any chunk boundary at the cost of rescanning buffered text.

- Plain text is bounded by `hardLimit`, `restMaxLength`, or window dimensions, so the pending buffer and per-`feed()` cost stay bounded in practice.
- Atomic blocks (unclosed fences, unclosed HTML blocks) are the exception: they buffer until closed or until an explicit `flush()`, and per-call cost grows with block size.
- Output compacts the buffer by consumed offset; candidate boundaries are not cached across `feed()`.
- Incremental scanning is a possible future optimization, not a current guarantee.

When accepting untrusted or very long atomic content, cap input size and use `flush()` as a backstop.

## 12. Design patterns

| Pattern | Where |
| --- | --- |
| Strategy | Rules separate from stream orchestration |
| State | Lifecycle and Markdown state machines |
| Chain of Responsibility | Parser → Scanner → Strategy → Emitter |
| Adapter | Four format/sync facades share semantics |
| Factory Method | Wrapper entries create streams per format |
| Immutable Value Object | `Window`, `Strategy`, `WindowStrategy`, `LanguageProfile`, `Span` |
| Template Method | Sync/async share the `BaseStream` lifecycle template |
| Registry | Language and format extension points |

## 13. Decision records

| Decision | Reason |
| --- | --- |
| Wrap with `Sentences.of()` / `SentiFlows.sentences()` | Output units are sentences or blocks, so no `split` alias |
| Four stream facades | Plain and Markdown state machines differ; sync and async scheduling differ |
| Two strategy types | Regular strategies should not carry a useless `window=null` |
| Ten presets | Six regular cover common behavior, four window cover explicit caps |
| Two-stage segmentation in `first_fast` | First-sentence latency and later integrity need different rules; other presets keep one rule set |
| Separate `maxWait` and `timeout` | Total wait and idle residue are different problems |
| `firstMinLength=4` | Avoids overly short openings while releasing common first sentences quickly |
| `restMaxLength=30` | Fits speech and subtitle segments |
| Window defaults to `direct` | Deterministic cap, low cost |
| Window presets carry no punctuation | Window semantics are pure cap-based truncation; punctuation would make segment length unpredictable |
| No global mutable strategy registry | Avoids shared state and cross-request surprises |
| Python is the behavioral baseline | The same input should produce the same output, easing cross-language migration |

## 14. Testing strategy

| Level | Coverage |
| --- | --- |
| Facade | Version, factory methods, public types |
| Model | Enums, defaults, immutability, validation, presets |
| Languages | Built-ins, combination, registration, validation |
| Formats | Plain parser, Markdown contract, registry |
| Streams | Construction, lifecycle, sync/async, errors |
| Engine | Cut selection, window dimensions, atomic blocks, boundary rules |

Timing tests should use an injectable clock (`StreamingSplitEngine.Builder.clock(LongSupplier)`) instead of real sleeps.

## 15. Open-source and release engineering

Required repository files:

- `LICENSE`
- `README.md` and `README.zh-CN.md`
- `pom.xml`
- CI workflows

Packaging constraints:

- Standard Maven layout, sources under `src/main/java`.
- Examples under `src/examples/java`, compiled only in the `examples` profile.
- No runtime dependencies in the current version.
- Java 21 baseline.
- Example logging configuration never enters the published jar.
