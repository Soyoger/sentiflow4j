package io.github.soyoger.sentiflow.engine;

import io.github.soyoger.sentiflow.formats.Span;
import io.github.soyoger.sentiflow.strategies.StrategyRules;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * Find punctuation boundaries without changing the input buffer.
 */
public final class BoundaryScanner {

    /**
     * Marks that end a sentence in the default language mix.
     */
    static final Set<Character> SENTENCE_FINALS = Set.of(
            '.', '\u3002', '\uFF01', '\uFF1F', '!', '?', '\uFF61', '\u061F', '\u06D4',
            '\u0964', '\u0965', '\u12A2', '\u0589', '\u17D4', '\u104B', '\u0F0D');

    private final StrategyRules strategy;

    public BoundaryScanner(StrategyRules strategy) {
        this.strategy = strategy;
    }

    /**
     * Return candidates in input order, excluding protected format spans.
     *
     * <p>A candidate at the very end of the buffer is not yet definitive in
     * confirmed mode because the next token may contain a closing quote or
     * additional punctuation that belongs to the same sentence.
     */
    public List<Boundary> scan(String text, boolean first, boolean last, List<Span> protectedSpans) {
        Set<Character> terminators = strategy.terminators(first);
        List<Boundary> boundaries = new ArrayList<>();
        int index = 0;
        while (index < text.length()) {
            Integer protectedEnd = protectedEnd(protectedSpans, index);
            if (protectedEnd != null) {
                index = protectedEnd;
                continue;
            }
            char current = text.charAt(index);
            if (!terminators.contains(current) || !validTerminator(text, index, current)) {
                index++;
                continue;
            }

            int end = boundaryEnd(text, index, terminators);
            boolean definitive = last
                    || strategy.timing() == io.github.soyoger.sentiflow.enums.Timing.EAGER
                    || !SENTENCE_FINALS.contains(current)
                    || end < text.length();
            boundaries.add(new Boundary(end, definitive));
            index = end;
        }
        return boundaries;
    }

    private boolean validTerminator(String text, int index, char current) {
        if (isListMarker(text, index, current)) {
            return false;
        }
        char previous = index > 0 ? text.charAt(index - 1) : '\0';
        char following = index + 1 < text.length() ? text.charAt(index + 1) : '\0';
        if (current == '.') {
            // Decimal points, domain names, and dotted abbreviations are not
            // sentence boundaries even when '.' is a configured terminator.
            if (Character.isLetterOrDigit(following)) {
                return false;
            }
            if (isAbbreviation(text, index) || insideUrl(text, index)) {
                return false;
            }
        }
        if (strategy.protectNumbers() && (current == ',' || current == '.')) {
            return !Character.isDigit(previous) || !Character.isDigit(following);
        }
        return true;
    }

    private static boolean isListMarker(String text, int index, char current) {
        // An ordered-list marker ("1." / "1)") at line start is not a sentence
        // boundary; the marker must stay attached to the item's first sentence.
        if (current != '.' && current != ')') {
            return false;
        }
        if (index + 1 >= text.length() || !Character.isWhitespace(text.charAt(index + 1))) {
            return false;
        }
        int start = index;
        while (start > 0 && Character.isDigit(text.charAt(start - 1))) {
            start--;
        }
        if (start == index) {
            return false;
        }
        int lineStart = text.lastIndexOf('\n', start - 1) + 1;
        String indent = text.substring(lineStart, start);
        return indent.isBlank() && indent.length() <= 3;
    }

    private boolean isAbbreviation(String text, int index) {
        int start = index;
        while (start > 0) {
            char previous = text.charAt(start - 1);
            if (!Character.isLetterOrDigit(previous) && previous != '.' && previous != '-') {
                break;
            }
            start--;
        }
        String word = text.substring(start, index).toLowerCase();
        return strategy.abbreviations().contains(word) || word.equals("a.m") || word.equals("p.m");
    }

    private static boolean insideUrl(String text, int index) {
        int start = index;
        while (start > 0 && !Character.isWhitespace(text.charAt(start - 1)) && index - start < 256) {
            start--;
        }
        String token = text.substring(start, index);
        return token.contains("://") || token.toLowerCase().startsWith("www.");
    }

    private int boundaryEnd(String text, int index, Set<Character> terminators) {
        int end = index + 1;
        Set<Character> closers = strategy.closers();
        // Absorption is intentionally greedy: quoted sentences often arrive as
        // separate tokens for the mark, closing quote, and following comma.
        while (end < text.length()) {
            char current = text.charAt(end);
            if (terminators.contains(current) || closers.contains(current)) {
                end++;
                continue;
            }
            break;
        }
        return end;
    }

    private static Integer protectedEnd(List<Span> spans, int index) {
        for (Span span : spans) {
            if (span.contains(index)) {
                return span.end();
            }
        }
        return null;
    }
}
