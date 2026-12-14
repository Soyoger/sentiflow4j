package io.github.soyoger.sentiflow.formats;

import java.util.List;

/**
 * Track format state without deciding final split positions.
 */
public interface FormatParser {

    /**
     * Whether the parser is currently inside an unsplittable block.
     */
    boolean atomic();

    /**
     * Consume incremental text.
     */
    void feed(String text);

    /**
     * Finalize parser state at end of stream.
     */
    void flush();

    /**
     * Reset parser state for reuse.
     */
    void reset();

    /**
     * Discard consumed input when the engine emits a segment.
     *
     * <p>Stateless parsers need no bookkeeping. Stateful parsers must override
     * this hook so protected offsets stay relative to the pending buffer.
     */
    default void compact(int consumed) {
    }

    /**
     * Return input offsets that must not be split by the engine.
     *
     * <p>Spans are half-open ranges relative to the current pending buffer. The
     * default empty list keeps plain-text parsers free of special cases.
     */
    default List<Span> protectedSpans() {
        return List.of();
    }
}
