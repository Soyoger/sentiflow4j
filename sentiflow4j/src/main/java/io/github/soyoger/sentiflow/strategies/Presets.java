package io.github.soyoger.sentiflow.strategies;

import io.github.soyoger.sentiflow.enums.Timing;
import io.github.soyoger.sentiflow.enums.WindowCut;
import io.github.soyoger.sentiflow.enums.WindowMode;
import io.github.soyoger.sentiflow.errors.StrategyNotFoundException;
import io.github.soyoger.sentiflow.languages.EnProfile;
import io.github.soyoger.sentiflow.support.CharSet;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Read-only access to the ten built-in strategy presets.
 */
public final class Presets {

    /**
     * General-purpose preset using only the default terminator set.
     */
    public static final Strategy DEFAULT = Strategy.of("default");

    private static final Set<Character> STANDARD_TERMINATORS =
            CharSet.union(Defaults.TERMINATORS, Defaults.MULTILINGUAL_TERMINATORS);

    /**
     * Default terminators plus multilingual sentence-final marks.
     */
    public static final Strategy STANDARD = Strategy.builder()
            .name("standard")
            .firstTerminators(STANDARD_TERMINATORS)
            .restTerminators(STANDARD_TERMINATORS)
            .build();

    /**
     * Markdown-aware preset that strips syntax and merges list markers.
     */
    public static final Strategy STANDARD_MARKDOWN = STANDARD.toBuilder()
            .name("standard_markdown")
            .abbreviations(EnProfile.EN.abbreviations())
            .stripMarkdown(true)
            .mergeListMarkers(true)
            .build();

    /**
     * Lower-latency preset: aggressive first sentence, sentence-final later.
     */
    public static final Strategy FIRST_FAST = Strategy.builder()
            .name("first_fast")
            .restTerminators(Defaults.SENTENCE_FINAL)
            .build();

    /**
     * First-fast with a minimum opening length and a later-segment cap.
     */
    public static final Strategy FIRST_FAST_CAPPED = FIRST_FAST.toBuilder()
            .name("first_fast_capped")
            .firstMinLength(4)
            .restMaxLength(30)
            .build();

    /**
     * TTS preset: markdown stripped, code dropped, eager timing, idle timeout.
     */
    public static final Strategy TTS = FIRST_FAST_CAPPED.toBuilder()
            .name("tts")
            .stripMarkdown(true)
            .preserveCode(false)
            .timeout(0.5)
            .timing(Timing.EAGER)
            .build();

    /**
     * Window preset that fires after 30 characters.
     */
    public static final WindowStrategy WINDOW_CHARS = WindowStrategy.builder(Window.chars(30))
            .name("window_chars")
            .windowCut(WindowCut.DIRECT)
            .build();

    /**
     * Window preset that fires after 20 tokens.
     */
    public static final WindowStrategy WINDOW_TOKENS = WindowStrategy.builder(Window.tokens(20))
            .name("window_tokens")
            .windowCut(WindowCut.DIRECT)
            .build();

    /**
     * Window preset that fires after 100 ms of buffering.
     */
    public static final WindowStrategy WINDOW_TIME = WindowStrategy.builder(Window.maxWait(0.1))
            .name("window_time")
            .windowCut(WindowCut.DIRECT)
            .build();

    /**
     * Window preset combining characters, tokens, and buffer age.
     */
    public static final WindowStrategy WINDOW_HYBRID = WindowStrategy.builder(
                    new Window(30, 20, 1.0, null, WindowMode.ANY))
            .name("window_hybrid")
            .windowCut(WindowCut.DIRECT)
            .build();

    private static final Map<String, StrategyRules> BY_NAME = new LinkedHashMap<>();

    static {
        register(DEFAULT);
        register(STANDARD);
        register(STANDARD_MARKDOWN);
        register(FIRST_FAST);
        register(FIRST_FAST_CAPPED);
        register(TTS);
        register(WINDOW_CHARS);
        register(WINDOW_TOKENS);
        register(WINDOW_TIME);
        register(WINDOW_HYBRID);
    }

    private Presets() {
    }

    private static void register(StrategyRules rules) {
        BY_NAME.put(rules.name(), rules);
    }

    /**
     * Preset names in declaration order.
     */
    public static List<String> names() {
        return List.copyOf(BY_NAME.keySet());
    }

    /**
     * Whether a preset name is registered.
     */
    public static boolean contains(String name) {
        return BY_NAME.containsKey(name);
    }

    /**
     * Resolve a built-in preset, rejecting unknown names.
     */
    public static StrategyRules get(String name) {
        StrategyRules rules = BY_NAME.get(name);
        if (rules == null) {
            throw new StrategyNotFoundException("unknown strategy: " + name);
        }
        return rules;
    }
}
