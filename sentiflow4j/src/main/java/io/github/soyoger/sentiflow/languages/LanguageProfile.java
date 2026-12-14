package io.github.soyoger.sentiflow.languages;

import io.github.soyoger.sentiflow.errors.InvalidLanguageException;
import io.github.soyoger.sentiflow.support.CharSet;

import java.util.Collection;
import java.util.Set;

/**
 * Immutable punctuation and abbreviation rules for one language.
 *
 * @param code          language code such as {@code en} or {@code zh}
 * @param terminators   characters that may end a segment
 * @param sentenceFinal sentence-final marks, always a subset of {@code terminators}
 * @param closers       characters absorbed after a terminator
 * @param abbreviations dotted abbreviations that never end a sentence
 */
public record LanguageProfile(
        String code,
        Set<Character> terminators,
        Set<Character> sentenceFinal,
        Set<Character> closers,
        Set<String> abbreviations) {

    public LanguageProfile {
        code = normalizeCode(code);
        terminators = copyChars("terminators", terminators);
        sentenceFinal = copyChars("sentenceFinal", sentenceFinal);
        closers = copyChars("closers", closers);
        abbreviations = copyWords("abbreviations", abbreviations);
        if (!terminators.containsAll(sentenceFinal)) {
            // The scanner only visits configured terminators, so a final mark
            // outside that set could never participate in confirmed timing.
            throw new InvalidLanguageException("sentenceFinal must be a subset of terminators");
        }
    }

    /**
     * Build a profile without abbreviation rules.
     */
    public LanguageProfile(
            String code,
            Set<Character> terminators,
            Set<Character> sentenceFinal,
            Set<Character> closers) {
        this(code, terminators, sentenceFinal, closers, Set.of());
    }

    private static String normalizeCode(String code) {
        if (code == null || code.trim().isEmpty()) {
            throw new InvalidLanguageException("code must be a non-empty string");
        }
        return code.trim();
    }

    private static Set<Character> copyChars(String name, Collection<Character> value) {
        if (value == null) {
            throw new InvalidLanguageException(name + " must be a set of characters");
        }
        return CharSet.copy(value);
    }

    private static Set<String> copyWords(String name, Collection<String> value) {
        if (value == null) {
            throw new InvalidLanguageException(name + " must be a set of strings");
        }
        for (String item : value) {
            if (item == null || item.isEmpty()) {
                throw new InvalidLanguageException(name + " must contain non-empty strings");
            }
        }
        return CharSet.words(value);
    }
}
