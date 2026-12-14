package io.github.soyoger.sentiflow.formats;

/**
 * Stateless parser for plain text.
 */
public final class PlainFormatParser implements FormatParser {

    @Override
    public boolean atomic() {
        return false;
    }

    @Override
    public void feed(String text) {
        // Plain text has no atomic blocks or format state.
    }

    @Override
    public void flush() {
        // No format state needs finalization.
    }

    @Override
    public void reset() {
        // No format state needs resetting.
    }
}
