package io.github.soyoger.sentiflow.engine;

/**
 * A candidate output end offset and whether it is safe to emit now.
 *
 * @param end        exclusive end offset in the pending buffer
 * @param definitive {@code true} when no trailing context can extend the segment
 */
public record Boundary(int end, boolean definitive) {
}
