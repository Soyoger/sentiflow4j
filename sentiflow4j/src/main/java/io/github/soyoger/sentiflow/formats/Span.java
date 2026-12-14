package io.github.soyoger.sentiflow.formats;

/**
 * A half-open input range that must not be split by the engine.
 *
 * @param start inclusive start offset
 * @param end   exclusive end offset
 */
public record Span(int start, int end) {

    public Span {
        if (start < 0) {
            throw new IllegalArgumentException("start must be non-negative");
        }
        if (end < start) {
            throw new IllegalArgumentException("end must not be smaller than start");
        }
    }

    /**
     * Whether a cut offset falls strictly inside this span.
     */
    public boolean containsInterior(int position) {
        return start < position && position < end;
    }

    /**
     * Whether an offset lies inside or on the boundary of this span.
     */
    public boolean contains(int position) {
        return start <= position && position < end;
    }

    /**
     * Length of the protected range.
     */
    public int length() {
        return end - start;
    }
}
