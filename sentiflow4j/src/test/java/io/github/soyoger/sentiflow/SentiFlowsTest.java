package io.github.soyoger.sentiflow;

import io.github.soyoger.sentiflow.engine.StreamingSplitEngine;
import io.github.soyoger.sentiflow.enums.*;
import io.github.soyoger.sentiflow.errors.SentiFlowException;
import io.github.soyoger.sentiflow.formats.FormatParser;
import io.github.soyoger.sentiflow.languages.LanguageProfile;
import io.github.soyoger.sentiflow.strategies.Presets;
import io.github.soyoger.sentiflow.strategies.Strategy;
import io.github.soyoger.sentiflow.strategies.Window;
import io.github.soyoger.sentiflow.strategies.WindowStrategy;
import io.github.soyoger.sentiflow.streams.SentenceStream;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;

class SentiFlowsTest {

    private static List<String> run(StreamingSplitEngine engine, String text, int chunkSize) {
        List<String> outputs = new ArrayList<>();
        for (int start = 0; start < text.length(); start += chunkSize) {
            outputs.addAll(engine.feed(text.substring(start, Math.min(text.length(), start + chunkSize))));
        }
        outputs.addAll(engine.flush());
        return outputs;
    }

    @Test
    @DisplayName("version matches the artifact version")
    void version() {
        assertEquals("1.0.0", SentiFlows.VERSION);
    }

    @Test
    @DisplayName("sentences() helper joins back to the original text")
    void sentencesHelperRoundTrips() {
        String text = "第一句。第二句！Third one? Done.";
        List<String> chunks = new ArrayList<>();
        for (int index = 0; index < text.length(); index++) {
            chunks.add(String.valueOf(text.charAt(index)));
        }

        String joined = SentiFlows.sentences(chunks).collect(Collectors.joining());
        assertEquals(text, joined);
    }

    @Test
    @DisplayName("sentences() helper supports markdown input")
    void sentencesHelperMarkdown() {
        List<String> chunks = List.of("# Title\n\n", "Some **bold** text.\n\n", "More.\n");

        String joined = SentiFlows.sentences(chunks, StreamFormat.MARKDOWN).collect(Collectors.joining());

        assertFalse(joined.contains("#"));
        assertFalse(joined.contains("**"));
        assertTrue(joined.contains("bold"));
    }

    @Test
    @DisplayName("chunk size never changes the joined output")
    void chunkingIsStable() {
        String text = "流式输出的每个 token 都是碎片。切分必须与分块方式无关！"
                + "Streaming tokens are fragments; splits must not depend on chunking? Yes.";

        for (int chunkSize : new int[]{1, 2, 3, 7, 64}) {
            StreamingSplitEngine engine = SentiFlows.engine(SentiFlows.resolve("default"));
            assertEquals(text, String.join("", run(engine, text, chunkSize)));
        }
    }

    @Test
    @DisplayName("window strategy cuts at the configured character offset and keeps firing")
    void windowCharsCuts() {
        WindowStrategy rules = WindowStrategy.builder(Window.chars(5))
                .name("w5")
                .windowCut(WindowCut.NEAREST)
                .build();
        StreamingSplitEngine engine = SentiFlows.engine(rules);
        String text = "alpha beta gamma";

        List<String> outputs = new ArrayList<>(engine.feed(text));
        assertEquals("alpha", outputs.get(0));
        outputs.addAll(engine.flush());
        assertEquals(text, String.join("", outputs));
    }

    @Test
    @DisplayName("window ALL mode needs every dimension before it fires")
    void windowAllMode() {
        Window window = new Window(100, null, null, null, WindowMode.ALL).withMode(WindowMode.ALL);
        WindowStrategy rules = WindowStrategy.builder(window).name("all").build();
        StreamingSplitEngine engine = SentiFlows.engine(rules);

        assertTrue(engine.feed("short").isEmpty());
    }

    @Test
    @DisplayName("eager preset emits a bare sentence without waiting")
    void eagerPresetEmitsBareSentence() {
        Strategy rules = Strategy.builder().name("e").timing(Timing.EAGER).build();

        assertEquals(List.of("Done."), SentiFlows.engine(rules).feed("Done."));
    }

    @Test
    @DisplayName("block mode keeps fenced code intact until a blank line or flush")
    void blockModeKeepsFencedCodeIntact() {
        StreamingSplitEngine engine = SentiFlows.engine(
                Presets.STANDARD_MARKDOWN, StreamFormat.MARKDOWN, StreamMode.BLOCK, 4096);

        assertTrue(engine.feed("```java\nint a = 1;\n").isEmpty());
        // A closed fence is not a block terminator by itself; matching the
        // Python reference, the block ends on a blank line or on flush().
        assertTrue(engine.feed("```\n").isEmpty());
        assertEquals(List.of("```java\nint a = 1;\n```\n"), engine.flush());
    }

    @Test
    @DisplayName("factory methods expose the documented types")
    void publicSurface() {
        assertTrue(SentiFlows.sentenceStream() instanceof SentenceStream);
        assertTrue(SentiFlows.stream(StreamFormat.PLAIN, null, StreamMode.SENTENCE, 4096) != null);
        assertTrue(SentiFlowException.class.isAssignableFrom(
                io.github.soyoger.sentiflow.errors.InvalidStrategyException.class));
        assertTrue(FormatParser.class.isAssignableFrom(
                io.github.soyoger.sentiflow.formats.PlainFormatParser.class));
        assertTrue(LanguageProfile.class.isAssignableFrom(
                io.github.soyoger.sentiflow.languages.LanguageProfile.class));
    }
}
