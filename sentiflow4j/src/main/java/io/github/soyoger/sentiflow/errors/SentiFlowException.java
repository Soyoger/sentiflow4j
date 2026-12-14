package io.github.soyoger.sentiflow.errors;

/**
 * Base class for all SentiFlow exceptions.
 */
public class SentiFlowException extends RuntimeException {

    public SentiFlowException(String message) {
        super(message);
    }

    public SentiFlowException(String message, Throwable cause) {
        super(message, cause);
    }
}
