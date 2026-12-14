package io.github.soyoger.sentiflow.strategies;

import io.github.soyoger.sentiflow.enums.WindowMode;
import io.github.soyoger.sentiflow.errors.InvalidWindowException;

import java.util.ArrayList;
import java.util.List;

/**
 * Immutable combination of character, token, and time thresholds.
 *
 * <p>{@code maxWait} measures total buffer age, while {@code timeout} measures
 * time since the latest feed. Keeping both explicit lets callers distinguish a
 * slow continuous stream from a stalled producer.
 *
 * @param chars   minimum buffered characters, or {@code null}
 * @param tokens  minimum buffered tokens, or {@code null}
 * @param maxWait maximum buffer age in seconds, or {@code null}
 * @param timeout idle time in seconds since the latest feed, or {@code null}
 * @param mode    how the configured dimensions combine
 */
public record Window(Integer chars, Integer tokens, Double maxWait, Double timeout, WindowMode mode) {

    public Window {
        if (chars != null && chars <= 0) {
            throw new InvalidWindowException("chars must be a positive integer");
        }
        if (tokens != null && tokens <= 0) {
            throw new InvalidWindowException("tokens must be a positive integer");
        }
        if (maxWait != null && (!Double.isFinite(maxWait) || maxWait <= 0)) {
            throw new InvalidWindowException("maxWait must be a finite positive number");
        }
        if (timeout != null && (!Double.isFinite(timeout) || timeout <= 0)) {
            throw new InvalidWindowException("timeout must be a finite positive number");
        }
        if (mode == null) {
            throw new InvalidWindowException("mode must be 'any' or 'all'");
        }
        if (dimensions(chars, tokens, maxWait, timeout).isEmpty()) {
            throw new InvalidWindowException("Window requires at least one dimension");
        }
    }

    /**
     * Window that fires on a character count.
     */
    public static Window chars(int chars) {
        return new Window(chars, null, null, null, WindowMode.ANY);
    }

    /**
     * Window that fires on a token count.
     */
    public static Window tokens(int tokens) {
        return new Window(null, tokens, null, null, WindowMode.ANY);
    }

    /**
     * Window that fires on total buffer age.
     */
    public static Window maxWait(double maxWait) {
        return new Window(null, null, maxWait, null, WindowMode.ANY);
    }

    /**
     * Configured dimension names in stable evaluation order.
     */
    public List<String> dimensions() {
        return dimensions(chars, tokens, maxWait, timeout);
    }

    /**
     * Return a copy with a different combination mode.
     */
    public Window withMode(WindowMode mode) {
        return new Window(chars, tokens, maxWait, timeout, mode);
    }

    private static List<String> dimensions(
            Integer chars, Integer tokens, Double maxWait, Double timeout) {
        List<String> names = new ArrayList<>(4);
        if (chars != null) {
            names.add("chars");
        }
        if (tokens != null) {
            names.add("tokens");
        }
        if (maxWait != null) {
            names.add("max_wait");
        }
        if (timeout != null) {
            names.add("timeout");
        }
        return List.copyOf(names);
    }
}
