# Extending

[English](extending.md) | [简体中文](../zh/extending.md)

SentiFlow4J offers three extension points:

1. Strategy objects: punctuation, length, timing, and text-cleaning rules.
2. Language profiles: terminators, closers, and abbreviations.
3. Format parsers: format-specific atomic blocks.

## 1. Custom regular strategy

Build a `Strategy` and pass it to a stream directly. No global registration needed.

```java
import io.github.soyoger.sentiflow.enums.Timing;
import io.github.soyoger.sentiflow.strategies.Strategy;
import io.github.soyoger.sentiflow.streams.SentenceStream;

import java.util.Set;

Strategy support = Strategy.builder()
        .name("support")
        .firstTerminators(Set.of(',', '.', '?', '!', ':', ';', '，', '。', '？', '！', '：', '；'))
        .restTerminators(Set.of('.', '!', '?', '。', '！', '？'))
        .firstMinLength(4)
        .restMaxLength(80)
        .timeout(0.8)
        .timing(Timing.EAGER)
        .build();

SentenceStream stream = new SentenceStream(support);
```

Strategy objects are immutable. Derive variants with `toBuilder()`:

```java
Strategy stricter = support.toBuilder().restMaxLength(50).build();
```

## 2. Custom window strategy

Use `WindowStrategy` for character, token, buffer-age, or idle-time windows.

```java
import io.github.soyoger.sentiflow.enums.WindowCut;
import io.github.soyoger.sentiflow.enums.WindowMode;
import io.github.soyoger.sentiflow.strategies.Window;
import io.github.soyoger.sentiflow.strategies.WindowStrategy;
import io.github.soyoger.sentiflow.streams.SentenceStream;

WindowStrategy bounded = WindowStrategy
        .builder(new Window(120, 40, 1.5, null, WindowMode.ANY))
        .name("bounded")
        .windowCut(WindowCut.NEAREST)
        .build();

SentenceStream stream = new SentenceStream(bounded);
```

`WindowStrategy` defaults to no terminators and cuts only on thresholds. Pass `firstTerminators` / `restTerminators` to allow punctuation cuts; with `WindowCut.NEAREST` and no terminators, the cut degrades to whitespace and then to a hard cut.

Use `WindowMode.ALL` only when every configured dimension must be satisfied.

## 3. Derive from built-in presets

```java
import io.github.soyoger.sentiflow.strategies.Presets;
import io.github.soyoger.sentiflow.strategies.Strategy;
import io.github.soyoger.sentiflow.strategies.Window;
import io.github.soyoger.sentiflow.strategies.WindowStrategy;
import io.github.soyoger.sentiflow.streams.SentenceStream;

Strategy fast = Presets.FIRST_FAST_CAPPED.toBuilder().restMaxLength(24).build();

WindowStrategy longChunks = Presets.WINDOW_CHARS
        .toBuilder()
        .name("long_chunks")
        .window(Window.chars(160))
        .build();

SentenceStream a = new SentenceStream(fast);
SentenceStream b = new SentenceStream(longChunks);
```

Presets are shared immutable values: `Presets` fields are `static final`, and `toBuilder()` never mutates them.

## 4. Language profiles

A language profile is data only. Register it, combine it with existing languages, then feed the result into a custom strategy.

```java
import io.github.soyoger.sentiflow.languages.LanguageProfile;
import io.github.soyoger.sentiflow.languages.Languages;
import io.github.soyoger.sentiflow.strategies.Strategy;
import io.github.soyoger.sentiflow.support.CharSet;

Languages.registry().register(new LanguageProfile(
        "es",
        CharSet.of(".!?¡¿"),
        CharSet.of(".!?"),
        CharSet.of(")]}\"'"),
        java.util.Set.of()));

LanguageProfile profile = Languages.registry().combine("zh", "en", "es");

Strategy custom = Strategy.builder()
        .name("zh_en_es")
        .firstTerminators(profile.terminators())
        .restTerminators(profile.sentenceFinal())
        .closers(profile.closers())
        .abbreviations(profile.abbreviations())
        .build();
```

Constraints:

- `sentenceFinal` must be a subset of `terminators`.
- Character sets hold single characters only (`Character`).
- Duplicate language codes are rejected.
- Built-in presets combine `zh + en` once at class initialization; later registration never silently changes them.
- `Languages.registry()` is a shared singleton; tests or plugins can construct their own `LanguageRegistry`.

`CharSet` is a helper for building character sets: `of(String)`, `copy`, `union`, `words`, and more.

## 5. Format parsers

Implement `FormatParser` and register a factory with `FormatRegistry`.

```java
import io.github.soyoger.sentiflow.formats.FormatParser;
import io.github.soyoger.sentiflow.formats.Formats;

class TableFormatParser implements FormatParser {

    @Override
    public boolean atomic() {
        return false;
    }

    @Override
    public void feed(String text) {
    }

    @Override
    public void flush() {
    }

    @Override
    public void reset() {
    }
}

Formats.registry().register("table", TableFormatParser::new);
FormatParser parser = Formats.registry().create("table");
```

Stateful parsers must implement both hooks, or protected spans drift out of sync with the pending buffer:

- `protectedSpans()`: half-open ranges that must not be split.
- `compact(int consumed)`: shrink state by consumed offsets after the engine emits.

`FormatRegistry` accepts custom string format names. The high-level facade parameter `StreamFormat` currently offers only `PLAIN` and `MARKDOWN`; custom names are a parser-layer extension, injected directly via `StreamingSplitEngine.builder(rules, parser)`.

Tests or plugins can use an isolated registry:

```java
import io.github.soyoger.sentiflow.formats.FormatRegistry;

FormatRegistry registry = new FormatRegistry();
registry.register("table", TableFormatParser::new);
FormatParser parser = registry.create("table");
```

## 6. Extension boundaries

Extensions must:

- Perform no I/O, start no threads, create no global timers.
- Respect text conservation, never emitting the same text twice.
- Not disable format-layer atomic protection.
- Keep strategy and window objects immutable.
- Add table-driven tests for every new rule.
- Cover Chinese, English, and mixed text for the affected scenario.
- Update Chinese and English docs in the same change.

## 7. Choosing an extension point

| Need | Extension point |
| --- | --- |
| Different punctuation or length rules | `Strategy` |
| Character / token / time windows | `WindowStrategy` |
| New language punctuation or abbreviations | `LanguageProfile` |
| New atomic format structure | `FormatParser` |
| Framework-specific pipeline | External adapter package |
