package io.github.soyoger.sentiflow.strategies;

import io.github.soyoger.sentiflow.enums.Timing;

import java.util.Set;

/**
 * Punctuation, length, timing, and cleanup rules shared by every strategy.
 *
 * <p>{@code first*} members apply only until the first segment is emitted;
 * later segments use the {@code rest*} members. This enables a low-latency
 * opening without forcing the rest of the stream to use aggressive boundaries.
 */
public interface StrategyRules extends StrategyRef {

    /**
     * Human-readable strategy name.
     */
    String name();

    /**
     * Terminators considered before the first segment is emitted.
     */
    Set<Character> firstTerminators();

    /**
     * Terminators considered after the first segment is emitted.
     */
    Set<Character> restTerminators();

    /**
     * Minimum buffer length required before the first segment may emit.
     */
    int firstMinLength();

    /**
     * Abbreviations that never end a sentence.
     */
    Set<String> abbreviations();

    /**
     * Whether decimal separators and thousands separators stay intact.
     */
    boolean protectNumbers();

    /**
     * Characters absorbed after a terminator, such as closing quotes.
     */
    Set<Character> closers();

    /**
     * Whether Markdown syntax is stripped from emitted text.
     */
    boolean stripMarkdown();

    /**
     * Whether list markers are removed together with their spacing.
     */
    boolean mergeListMarkers();

    /**
     * Whether code spans survive Markdown cleanup.
     */
    boolean preserveCode();

    /**
     * Confirmation policy for sentence-final marks.
     */
    Timing timing();

    /**
     * Terminators that apply to the next segment, given the first-segment flag.
     */
    default Set<Character> terminators(boolean first) {
        return first ? firstTerminators() : restTerminators();
    }
}
