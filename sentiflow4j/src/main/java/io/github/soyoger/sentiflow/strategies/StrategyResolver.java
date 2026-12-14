package io.github.soyoger.sentiflow.strategies;

import io.github.soyoger.sentiflow.errors.InvalidStrategyException;

/**
 * Resolve preset names and strategy objects to concrete rules.
 */
public final class StrategyResolver {

    private StrategyResolver() {
    }

    /**
     * Resolve a preset name, a {@link Strategy}, or a {@link WindowStrategy}.
     *
     * @throws io.github.soyoger.sentiflow.errors.StrategyNotFoundException when a preset name is unknown
     * @throws InvalidStrategyException                                     when the reference type is unsupported
     */
    public static StrategyRules resolve(StrategyRef strategy) {
        if (strategy instanceof StrategyRules rules) {
            return rules;
        }
        if (strategy instanceof NamedStrategy named) {
            return Presets.get(named.name());
        }
        throw new InvalidStrategyException(
                "strategy must be a preset name, Strategy, or WindowStrategy");
    }

    /**
     * Resolve a preset name directly.
     */
    public static StrategyRules resolve(String name) {
        return Presets.get(name);
    }
}
