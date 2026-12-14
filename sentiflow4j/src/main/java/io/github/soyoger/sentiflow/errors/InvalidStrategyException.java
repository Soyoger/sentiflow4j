package io.github.soyoger.sentiflow.errors;

/**
 * Thrown when a strategy configuration is invalid.
 */
public class InvalidStrategyException extends SentiFlowException {

    public InvalidStrategyException(String message) {
        super(message);
    }

    public InvalidStrategyException(String message, Throwable cause) {
        super(message, cause);
    }
}
