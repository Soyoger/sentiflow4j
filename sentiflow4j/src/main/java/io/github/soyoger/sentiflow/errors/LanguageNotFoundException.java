package io.github.soyoger.sentiflow.errors;

/**
 * Thrown when a language code is not registered.
 */
public class LanguageNotFoundException extends SentiFlowException {

    public LanguageNotFoundException(String message) {
        super(message);
    }
}
