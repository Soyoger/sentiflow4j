package io.github.soyoger.sentiflow.errors;

/**
 * Thrown when a window configuration is invalid.
 */
public class InvalidWindowException extends SentiFlowException {

    public InvalidWindowException(String message) {
        super(message);
    }

    public InvalidWindowException(String message, Throwable cause) {
        super(message, cause);
    }
}
