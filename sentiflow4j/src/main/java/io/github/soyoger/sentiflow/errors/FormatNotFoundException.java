package io.github.soyoger.sentiflow.errors;

/**
 * Thrown when a stream format has no registered parser factory.
 */
public class FormatNotFoundException extends SentiFlowException {

    public FormatNotFoundException(String message) {
        super(message);
    }
}
