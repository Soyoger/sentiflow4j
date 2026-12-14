# 扩展指南

[English](../en/extending.md) | [简体中文](index.md)

SentiFlow4J 提供三个扩展点：

1. 策略对象：标点、长度、时间和文本清理规则。
2. 语言配置：标点、收尾符和缩写。
3. 格式解析器：格式相关的原子块。

## 1. 自定义常规策略

构造 `Strategy` 后直接传给流，无需全局注册。

```java
import io.github.soyoger.sentiflow.enums.Timing;
import io.github.soyoger.sentiflow.strategies.Strategy;
import io.github.soyoger.sentiflow.streams.SentenceStream;

import java.util.Set;

Strategy support = Strategy.builder()
        .name("support")
        .firstTerminators(Set.of('，', '。', '？', '！', '：', '；', ',', '.', '?', '!', ':', ';'))
        .restTerminators(Set.of('。', '！', '？', '.', '!', '?'))
        .firstMinLength(4)
        .restMaxLength(80)
        .timeout(0.8)
        .timing(Timing.EAGER)
        .build();

SentenceStream stream = new SentenceStream(support);
```

策略对象不可变。使用 `toBuilder()` 派生变体：

```java
Strategy stricter = support.toBuilder().restMaxLength(50).build();
```

## 2. 自定义窗口策略

需要字符、token、累计时间或空闲时间窗口时，使用 `WindowStrategy`。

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

`WindowStrategy` 默认不带标点，只按阈值切分。需要标点提前切分时传入 `firstTerminators` / `restTerminators`；使用 `WindowCut.NEAREST` 且没有标点集时，切点退化为空白边界，再退化为硬切。

只有需要所有配置维度都满足时才使用 `WindowMode.ALL`。

## 3. 基于内置预设派生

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

内置预设是共享的不可变值，`Presets` 的字段都是 `static final`，`toBuilder()` 不会改动预设本身。

## 4. 语言配置

语言配置只包含数据。注册后与现有语言组合，再把规则用于自定义策略。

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

约束：

- `sentenceFinal` 必须是 `terminators` 的子集。
- 字符集合只包含单字符（`Character`）。
- 重复语言编码会被拒绝。
- 内置预设只在类初始化时组合一次 `zh + en`，后续注册不会静默改变内置预设。
- `Languages.registry()` 是共享单例；测试或插件可自行 `new LanguageRegistry()` 隔离。

`CharSet` 是构造字符集合的辅助类，提供 `of(String)`、`copy`、`union`、`words` 等方法。

## 5. 格式解析器

实现 `FormatParser`，并把工厂注册到 `FormatRegistry`。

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

有状态的解析器必须同时实现两个钩子，否则受保护区间会与待处理缓冲错位：

- `protectedSpans()`：返回当前缓冲内不允许切开的半开区间。
- `compact(int consumed)`：引擎发射片段后按已消费偏移收缩状态。

`FormatRegistry` 支持自定义字符串格式名。高层门面参数 `StreamFormat` 当前只有 `PLAIN` 和 `MARKDOWN`；自定义注册名是解析器层扩展点，通过 `StreamingSplitEngine.builder(rules, parser)` 直接注入。

测试或插件可使用独立注册表：

```java
import io.github.soyoger.sentiflow.formats.FormatRegistry;

FormatRegistry registry = new FormatRegistry();
registry.register("table", TableFormatParser::new);
FormatParser parser = registry.create("table");
```

## 6. 扩展边界

扩展必须遵守：

- 不执行 I/O、不启动线程、不创建全局计时器。
- 不绕过文本守恒，不重复输出已发射文本。
- 不关闭格式层的原子保护。
- 策略和窗口对象保持不可变。
- 每条新规则添加表驱动测试。
- 相关场景同时覆盖中文、英文和混排。
- 中英文文档在同一次变更中更新。

## 7. 扩展点选择

| 需求 | 扩展点 |
| --- | --- |
| 不同标点或长度策略 | `Strategy` |
| 字符/token/时间窗口 | `WindowStrategy` |
| 新语言标点或缩写 | `LanguageProfile` |
| 新原子格式结构 | `FormatParser` |
| 框架专用管道 | 外部适配器包 |
