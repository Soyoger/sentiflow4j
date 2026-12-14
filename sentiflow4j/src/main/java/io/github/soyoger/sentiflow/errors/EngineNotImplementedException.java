package io.github.soyoger.sentiflow.errors;

/**
 * Thrown when an optional operation is unavailable in a custom engine.
 *
 * <p>The built-in engine implements every public operation; this exception is
 * retained for compatibility with earlier integrations and custom backends.
 */
public class EngineNotImplementedException extends SentiFlowException {

    public EngineNotImplementedException(String message) {
        super(message);
    }
}
