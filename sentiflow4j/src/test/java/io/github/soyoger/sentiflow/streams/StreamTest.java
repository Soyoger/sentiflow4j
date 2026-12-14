package io.github.soyoger.sentiflow.streams;

import io.github.soyoger.sentiflow.enums.StreamFormat;
import io.github.soyoger.sentiflow.enums.StreamMode;
import io.github.soyoger.sentiflow.enums.StreamState;
import io.github.soyoger.sentiflow.errors.StreamClosedException;
import io.github.soyoger.sentiflow.errors.StreamErrorStateException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class StreamTest {

    @Test
    @DisplayName("a new stream starts empty with the configured mode")
    void initialState() {
        SentenceStream stream = new SentenceStream();

        assertEquals(StreamState.EMPTY, stream.state());
        assertEquals(StreamMode.SENTENCE, stream.mode());
        assertEquals(4096, stream.hardLimit());
        assertEquals(StreamFormat.PLAIN, stream.format());
    }

    @Test
    @DisplayName("unterminated text keeps the stream buffering")
    void bufferingState() {
        SentenceStream stream = new SentenceStream();

        stream.feed("未完成");

        assertEquals(StreamState.BUFFERING, stream.state());
        assertEquals(3, stream.bufferedChars());
    }

    @Test
    @DisplayName("flush returns the remainder and returns to empty")
    void flushClearsState() {
        SentenceStream stream = new SentenceStream();
        stream.feed("tail");

        assertEquals(List.of("tail"), stream.flush());
        assertEquals(StreamState.EMPTY, stream.state());
    }

    @Test
    @DisplayName("closed streams reject further input")
    void closedStreamRejectsInput() {
        SentenceStream stream = new SentenceStream();
        stream.close();

        assertEquals(StreamState.CLOSED, stream.state());
        assertThrows(StreamClosedException.class, () -> stream.feed("x"));
    }

    @Test
    @DisplayName("a closed stream cannot be reset")
    void closedStreamCannotReset() {
        SentenceStream stream = new SentenceStream();
        stream.close();

        assertThrows(StreamClosedException.class, stream::reset);
    }

    @Test
    @DisplayName("reset clears buffered text but keeps the instance usable")
    void resetKeepsStreamUsable() {
        SentenceStream stream = new SentenceStream();
        stream.feed("pending");

        stream.reset();

        assertEquals(StreamState.EMPTY, stream.state());
        assertTrue(stream.feed("again").isEmpty());
        assertEquals(List.of("again"), stream.flush());
    }

    @Test
    @DisplayName("null chunks are rejected before touching the engine")
    void rejectsNullChunk() {
        SentenceStream stream = new SentenceStream();

        assertThrows(IllegalArgumentException.class, () -> stream.feed(null));
    }

    @Test
    @DisplayName("a failing token counter puts the stream into the error state")
    void tokenCounterFailureMarksError() {
        SentenceStream stream = new SentenceStream(
                io.github.soyoger.sentiflow.strategies.Presets.WINDOW_TOKENS,
                StreamMode.SENTENCE,
                4096,
                text -> {
                    throw new IllegalStateException("boom");
                });

        assertThrows(IllegalStateException.class, () -> stream.feed("a b c d e f g h i j"));
        assertEquals(StreamState.ERROR, stream.state());
        assertThrows(StreamErrorStateException.class, () -> stream.feed("more"));
    }

    @Test
    @DisplayName("markdown streams strip syntax using the default preset")
    void markdownStreamStripsSyntax() {
        MarkdownStream stream = new MarkdownStream();

        List<String> outputs = stream.feed("# Title\n\n**bold** text, ");
        outputs.forEach(segment -> assertTrue(!segment.contains("#")));
        assertTrue(outputs.stream().anyMatch(segment -> segment.contains("bold text")));
    }
}
