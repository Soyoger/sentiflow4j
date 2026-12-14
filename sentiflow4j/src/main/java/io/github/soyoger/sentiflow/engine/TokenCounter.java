package io.github.soyoger.sentiflow.engine;

/**
 * Counts tokens for a piece of text.
 *
 * <p>Implementations need not be tokenizer-accurate: the engine only compares
 * counts against window thresholds and maps them back to character offsets.
 */
@FunctionalInterface
public interface TokenCounter {

    /**
     * Return the number of tokens in {@code text}.
     */
    int count(String text);
}
