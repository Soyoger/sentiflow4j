package io.github.soyoger.sentiflow.errors;

/**
 * Thrown when a language profile is invalid.
 */
public class InvalidLanguageException extends SentiFlowException {

    public InvalidLanguageException(String message) {
        super(message);
    }
}
