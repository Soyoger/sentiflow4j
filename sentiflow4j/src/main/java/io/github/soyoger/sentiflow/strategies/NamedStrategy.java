package io.github.soyoger.sentiflow.strategies;

import io.github.soyoger.sentiflow.errors.InvalidStrategyException;

/**
 * A reference to a built-in strategy preset.
 *
 * @param name preset name such as {@code default} or {@code tts}
 */
public record NamedStrategy(String name) implements StrategyRef {

    public NamedStrategy {
        if (name == null || name.trim().isEmpty()) {
            throw new InvalidStrategyException("strategy name must be a non-empty string");
        }
        name = name.trim();
    }
}
