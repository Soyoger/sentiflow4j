package io.github.soyoger.sentiflow.strategies;

/**
 * Anything that can be accepted where a strategy is configured.
 *
 * <p>Implementations are {@link NamedStrategy} (a preset reference),
 * {@link Strategy}, and {@link WindowStrategy}. Use
 * {@link StrategyResolver#resolve(StrategyRef)} to obtain the concrete rules.
 */
public interface StrategyRef {

    /**
     * Reference a built-in preset by name.
     */
    static StrategyRef named(String name) {
        return new NamedStrategy(name);
    }
}
