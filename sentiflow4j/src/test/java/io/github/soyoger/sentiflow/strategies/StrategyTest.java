package io.github.soyoger.sentiflow.strategies;

import io.github.soyoger.sentiflow.enums.Timing;
import io.github.soyoger.sentiflow.enums.WindowCut;
import io.github.soyoger.sentiflow.enums.WindowMode;
import io.github.soyoger.sentiflow.errors.InvalidStrategyException;
import io.github.soyoger.sentiflow.errors.InvalidWindowException;
import io.github.soyoger.sentiflow.errors.StrategyNotFoundException;
import io.github.soyoger.sentiflow.support.CharSet;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class StrategyTest {

    @Test
    @DisplayName("ten presets are registered in declaration order")
    void presetInventory() {
        assertEquals(
                java.util.List.of(
                        "default", "standard", "standard_markdown", "first_fast",
                        "first_fast_capped", "tts", "window_chars", "window_tokens",
                        "window_time", "window_hybrid"),
                Presets.names());
    }

    @Test
    @DisplayName("unknown preset names are rejected")
    void unknownPreset() {
        assertThrows(StrategyNotFoundException.class, () -> Presets.get("nope"));
    }

    @Test
    @DisplayName("tts preset is eager, markdown-free, and timed")
    void ttsPreset() {
        assertEquals(Timing.EAGER, Presets.TTS.timing());
        assertTrue(Presets.TTS.stripMarkdown());
        assertFalse(Presets.TTS.preserveCode());
        assertEquals(0.5, Presets.TTS.timeout());
        assertEquals(4, Presets.TTS.firstMinLength());
        assertEquals(30, Presets.TTS.restMaxLength());
    }

    @Test
    @DisplayName("standard preset adds multilingual sentence-final marks")
    void standardPresetAddsMultilingualMarks() {
        assertTrue(Presets.STANDARD.restTerminators().containsAll(Defaults.MULTILINGUAL_TERMINATORS));
        assertFalse(Presets.DEFAULT.restTerminators().contains('\u061F'));
    }

    @Test
    @DisplayName("window presets expose the configured dimensions")
    void windowPresetDimensions() {
        assertEquals(java.util.List.of("chars"), Presets.WINDOW_CHARS.window().dimensions());
        assertEquals(java.util.List.of("tokens"), Presets.WINDOW_TOKENS.window().dimensions());
        assertEquals(java.util.List.of("max_wait"), Presets.WINDOW_TIME.window().dimensions());
        assertEquals(
                java.util.List.of("chars", "tokens", "max_wait"),
                Presets.WINDOW_HYBRID.window().dimensions());
        assertEquals(WindowCut.DIRECT, Presets.WINDOW_CHARS.windowCut());
    }

    @Test
    @DisplayName("window presets carry no terminators so only thresholds cut")
    void windowPresetsHaveNoTerminators() {
        assertTrue(Presets.WINDOW_CHARS.firstTerminators().isEmpty());
        assertTrue(Presets.WINDOW_CHARS.restTerminators().isEmpty());
        assertTrue(Presets.WINDOW_TIME.restTerminators().isEmpty());
        assertTrue(Presets.WINDOW_HYBRID.restTerminators().isEmpty());
    }

    @Test
    @DisplayName("window_time fires after 100 ms of buffering")
    void windowTimePresetUsesShortWait() {
        assertEquals(0.1, Presets.WINDOW_TIME.window().maxWait());
    }

    @Test
    @DisplayName("empty strategy names are rejected")
    void emptyNameRejected() {
        assertThrows(InvalidStrategyException.class, () -> Strategy.of("  "));
    }

    @Test
    @DisplayName("empty terminator sets are rejected")
    void emptyTerminatorsRejected() {
        assertThrows(
                InvalidStrategyException.class,
                () -> Strategy.builder().firstTerminators(Set.of()).build());
    }

    @Test
    @DisplayName("negative length bounds are rejected")
    void negativeLengthRejected() {
        assertThrows(
                InvalidStrategyException.class,
                () -> Strategy.builder().firstMinLength(-1).build());
        assertThrows(
                InvalidStrategyException.class,
                () -> Strategy.builder().restMaxLength(0).build());
    }

    @Test
    @DisplayName("non-finite timeouts are rejected")
    void nonFiniteTimeoutRejected() {
        assertThrows(
                InvalidStrategyException.class,
                () -> Strategy.builder().timeout(Double.NaN).build());
        assertThrows(
                InvalidStrategyException.class,
                () -> Strategy.builder().timeout(0.0).build());
    }

    @Test
    @DisplayName("windows require at least one dimension")
    void windowRequiresDimension() {
        assertThrows(InvalidWindowException.class, () -> new Window(null, null, null, null, WindowMode.ANY));
    }

    @Test
    @DisplayName("windows reject non-positive thresholds")
    void windowRejectsBadThresholds() {
        assertThrows(InvalidWindowException.class, () -> Window.chars(0));
        assertThrows(InvalidWindowException.class, () -> Window.tokens(-3));
        assertThrows(InvalidWindowException.class, () -> Window.maxWait(0.0));
    }

    @Test
    @DisplayName("resolver accepts names, strategies, and window strategies")
    void resolverAcceptsAllForms() {
        assertEquals(Presets.DEFAULT, StrategyResolver.resolve("default"));
        Strategy custom = Strategy.of("mine");
        assertEquals(custom, StrategyResolver.resolve(custom));
        WindowStrategy windowed = WindowStrategy.builder(Window.chars(10)).name("mine_window").build();
        assertEquals(windowed, StrategyResolver.resolve(windowed));
    }

    @Test
    @DisplayName("default terminators merge Chinese and English marks")
    void defaultTerminatorsMergeLanguages() {
        Set<Character> expected = CharSet.union(
                CharSet.of("，。？！：；"), CharSet.of(",.?!:;"));
        assertEquals(expected, Presets.DEFAULT.restTerminators());
        assertThrows(
                UnsupportedOperationException.class,
                () -> Presets.DEFAULT.restTerminators().add('x'));
    }

    @Test
    @DisplayName("strategies can be derived without mutating the original")
    void derivedStrategiesAreIndependent() {
        Strategy derived = Presets.DEFAULT.toBuilder().name("derived").firstMinLength(3).build();

        assertEquals("default", Presets.DEFAULT.name());
        assertEquals(0, Presets.DEFAULT.firstMinLength());
        assertEquals(3, derived.firstMinLength());
    }
}
