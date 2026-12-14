package io.github.soyoger.sentiflow.errors;

/**
 * Thrown when input is sent to a closed stream.
 */
public class StreamClosedException extends SentiFlowException {

    public StreamClosedException(String message) {
        super(message);
    }
}
