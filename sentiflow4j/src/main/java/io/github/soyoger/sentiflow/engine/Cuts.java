package io.github.soyoger.sentiflow.engine;

import io.github.soyoger.sentiflow.formats.Span;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Atom protection and nearest-cut selection shared by the engine.
 */
public final class Cuts {

    private static final Pattern ATOM = Pattern.compile(
            "https?://\\S+|www\\.\\S+|v?\\d+(?:\\.\\d+)+(?:[-+][\\w.-]+)?|\\d+(?:[.,]\\d+)+",
            Pattern.UNICODE_CHARACTER_CLASS);

    private Cuts() {
    }

    /**
     * Prefer the closest confirmed punctuation, then whitespace, then a hard cut.
     *
     * <p>{@code limit} is inclusive for punctuation because a boundary ending
     * exactly at the configured offset is still a valid nearest cut.
     */
    public static int nearestCut(String text, int limit, List<Boundary> boundaries, int minLength) {
        int punctuation = 0;
        for (Boundary boundary : boundaries) {
            if (boundary.definitive() && minLength <= boundary.end() && boundary.end() <= limit) {
                punctuation = Math.max(punctuation, boundary.end());
            }
        }
        if (punctuation > 0) {
            return punctuation;
        }

        // A whitespace cut consumes the space itself, so the space must sit
        // strictly before the limit; otherwise whitespace + 1 exceeds the bound.
        int fromIndex = Math.min(limit - 1, text.length() - 1);
        int whitespace = Math.max(
                fromIndex >= 0 ? text.lastIndexOf(' ', fromIndex) : -1,
                fromIndex >= 0 ? text.lastIndexOf('\n', fromIndex) : -1);
        if (whitespace > 0) {
            return whitespace + 1;
        }
        return limit;
    }

    /**
     * Return numbers, version strings, and URLs protected by nearest cuts.
     */
    public static List<Span> atomSpans(String text) {
        List<Span> spans = new ArrayList<>();
        Matcher matcher = ATOM.matcher(text);
        while (matcher.find()) {
            spans.add(new Span(matcher.start(), matcher.end()));
        }
        return spans;
    }

    /**
     * Whether a cut offset falls strictly inside a protected span.
     */
    public static boolean insideSpans(List<Span> spans, int position) {
        for (Span span : spans) {
            if (span.containsInterior(position)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Whether text contains more than whitespace and punctuation.
     *
     * <p>Mirrors Python's {@code str.isalnum()} plus non-punctuation check so
     * orphan punctuation-only fragments are not emitted.
     */
    public static boolean hasContent(String text) {
        for (int index = 0; index < text.length(); index++) {
            char current = text.charAt(index);
            if (Character.isLetterOrDigit(current)) {
                return true;
            }
            if (!Character.isWhitespace(current) && !isPunctuation(current)) {
                return true;
            }
        }
        return false;
    }

    private static boolean isPunctuation(char value) {
        int type = Character.getType(value);
        return type == Character.CONNECTOR_PUNCTUATION
                || type == Character.DASH_PUNCTUATION
                || type == Character.START_PUNCTUATION
                || type == Character.END_PUNCTUATION
                || type == Character.INITIAL_QUOTE_PUNCTUATION
                || type == Character.FINAL_QUOTE_PUNCTUATION
                || type == Character.OTHER_PUNCTUATION;
    }
}
