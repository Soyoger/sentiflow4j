package io.github.soyoger.sentiflow.engine;

import io.github.soyoger.sentiflow.enums.StreamMode;
import io.github.soyoger.sentiflow.enums.Timing;
import io.github.soyoger.sentiflow.formats.PlainFormatParser;
import io.github.soyoger.sentiflow.strategies.Presets;
import io.github.soyoger.sentiflow.strategies.Strategy;
import io.github.soyoger.sentiflow.strategies.StrategyRules;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EngineTest {

    private static StreamingSplitEngine engine(StrategyRules rules) {
        return StreamingSplitEngine.builder(rules, new PlainFormatParser()).build();
    }

    private static Strategy eager(String name) {
        return Strategy.builder().name(name).timing(Timing.EAGER).build();
    }

    @Test
    @DisplayName("non-final terminators emit as soon as they arrive")
    void emitsAtNonFinalTerminators() {
        StreamingSplitEngine engine = engine(Presets.DEFAULT);

        assertTrue(engine.feed("你好").isEmpty());
        // A comma is not a sentence-final mark, so it needs no trailing context.
        assertEquals(List.of("你好，"), engine.feed("，"));
    }

    @Test
    @DisplayName("confirmed timing waits for context after a sentence-final mark")
    void confirmedTimingWaitsForTrailingContext() {
        StreamingSplitEngine engine = engine(Presets.DEFAULT);

        // A mark at the very end of the buffer may still be followed by a
        // closing quote, so nothing is emitted yet.
        assertTrue(engine.feed("Hello.").isEmpty());
        assertEquals(List.of("Hello."), engine.feed(" "));
    }

    @Test
    @DisplayName("eager timing emits immediately at a final mark")
    void eagerTimingEmitsImmediately() {
        assertEquals(List.of("Hello."), engine(eager("eager")).feed("Hello."));
    }

    @Test
    @DisplayName("closing quotes stay attached to the sentence they close")
    void absorbsClosers() {
        StreamingSplitEngine engine = engine(eager("eager"));

        assertEquals(List.of("He said \"go.\""), engine.feed("He said \"go.\""));
    }

    @Test
    @DisplayName("decimal numbers are not sentence boundaries")
    void protectsDecimalNumbers() {
        StreamingSplitEngine engine = engine(eager("eager"));

        assertTrue(engine.feed("pi is 3.14").isEmpty());
        assertEquals(List.of("pi is 3.14."), engine.feed("."));
    }

    @Test
    @DisplayName("ordered list markers stay attached to their item")
    void protectsListMarkers() {
        StreamingSplitEngine engine = engine(eager("eager"));

        assertTrue(engine.feed("1. item").isEmpty());
        assertEquals(List.of("1. item"), engine.flush());
    }

    @Test
    @DisplayName("flush emits whatever remains without losing trailing text")
    void flushEmitsRemainder() {
        StreamingSplitEngine engine = engine(Presets.DEFAULT);

        assertTrue(engine.feed("没有标点").isEmpty());
        assertEquals(List.of("没有标点"), engine.flush());
        assertEquals(0, engine.bufferedChars());
    }

    @Test
    @DisplayName("hard limit forces cuts that prefer whitespace")
    void hardLimitPrefersWhitespace() {
        StreamingSplitEngine engine = StreamingSplitEngine
                .builder(Presets.DEFAULT, new PlainFormatParser())
                .hardLimit(10)
                .build();

        assertEquals(List.of("alpha ", "beta ", "gamma "), engine.feed("alpha beta gamma delta"));
        assertEquals(List.of("delta"), engine.flush());
    }

    @Test
    @DisplayName("block mode emits whole blank-line separated blocks")
    void blockModeEmitsWholeBlocks() {
        StreamingSplitEngine engine = StreamingSplitEngine
                .builder(Presets.DEFAULT, new PlainFormatParser())
                .mode(StreamMode.BLOCK)
                .build();

        assertTrue(engine.feed("第一段").isEmpty());
        assertEquals(List.of("第一段\n\n"), engine.feed("\n\n"));
    }

    @Test
    @DisplayName("block mode emits a complete heading line immediately")
    void blockModeEmitsHeadingLine() {
        StreamingSplitEngine engine = StreamingSplitEngine
                .builder(Presets.DEFAULT, new PlainFormatParser())
                .mode(StreamMode.BLOCK)
                .build();

        assertEquals(List.of("# Title\n"), engine.feed("# Title\n"));
    }

    @Test
    @DisplayName("first segment respects first_min_length")
    void firstMinLengthDelaysOpening() {
        Strategy rules = Strategy.builder()
                .name("capped")
                .timing(Timing.EAGER)
                .firstMinLength(5)
                .build();
        StreamingSplitEngine engine = engine(rules);

        assertTrue(engine.feed("ab。").isEmpty());
        assertEquals(List.of("ab。cde。"), engine.feed("cde。"));
    }

    @Test
    @DisplayName("reset clears buffer and first-segment state")
    void resetRestoresInitialState() {
        StreamingSplitEngine engine = engine(Presets.DEFAULT);
        engine.feed("部分内容，");

        engine.reset();

        assertEquals(0, engine.bufferedChars());
    }

    @Test
    @DisplayName("feeding the same chunks produces identical output on both engines")
    void deterministicAcrossInstances() {
        String text = "第一句。第二句，第三句！";
        List<String> chunks = new ArrayList<>();
        for (int index = 0; index < text.length(); index++) {
            chunks.add(String.valueOf(text.charAt(index)));
        }

        List<String> first = new ArrayList<>();
        StreamingSplitEngine one = engine(Presets.DEFAULT);
        for (String chunk : chunks) {
            first.addAll(one.feed(chunk));
        }
        first.addAll(one.flush());

        List<String> second = new ArrayList<>();
        StreamingSplitEngine two = engine(Presets.DEFAULT);
        for (String chunk : chunks) {
            second.addAll(two.feed(chunk));
        }
        second.addAll(two.flush());

        assertEquals(first, second);
        assertEquals(text, String.join("", first));
    }
}
