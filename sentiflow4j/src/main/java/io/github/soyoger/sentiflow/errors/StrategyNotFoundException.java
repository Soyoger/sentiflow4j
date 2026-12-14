package io.github.soyoger.sentiflow.errors;

/**
 * Thrown when a strategy name is not registered.
 */
public class StrategyNotFoundException extends SentiFlowException {

    public StrategyNotFoundException(String message) {
        super(message);
    }
}
