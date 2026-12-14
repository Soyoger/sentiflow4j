package io.github.soyoger.sentiflow.strategies;

import io.github.soyoger.sentiflow.languages.Languages;
import io.github.soyoger.sentiflow.support.CharSet;

import java.util.Set;

/**
 * Default rule sets derived from the registered language profiles.
 */
public final class Defaults {

    /**
     * Characters that may end a segment for the default language mix.
     */
    public static final Set<Character> TERMINATORS = Languages.DEFAULT.terminators();

    /**
     * Marks that end a sentence in the default language mix.
     */
    public static final Set<Character> SENTENCE_FINAL = Languages.DEFAULT.sentenceFinal();

    /**
     * Characters absorbed after a terminator.
     */
    public static final Set<Character> CLOSERS = Languages.DEFAULT.closers();

    /**
     * Sentence-final marks from languages without a dedicated built-in profile.
     *
     * <p>The {@code standard} preset adds these without changing the default
     * policy.
     */
    public static final Set<Character> MULTILINGUAL_TERMINATORS = CharSet.of("｡؟۔।॥።։។။།");

    private Defaults() {
    }
}
