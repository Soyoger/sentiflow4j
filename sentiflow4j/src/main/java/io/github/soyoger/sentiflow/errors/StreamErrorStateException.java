package io.github.soyoger.sentiflow.errors;

/**
 * Thrown when a stream must be reset or closed after an error.
 */
public class StreamErrorStateException extends SentiFlowException {

    public StreamErrorStateException(String message) {
        super(message);
    }
}
