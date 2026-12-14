package io.github.soyoger.sentiflow.languages;

import io.github.soyoger.sentiflow.errors.InvalidLanguageException;
import io.github.soyoger.sentiflow.errors.LanguageNotFoundException;
import io.github.soyoger.sentiflow.support.CharSet;

import java.util.*;

/**
 * Store language profiles and combine their rule sets.
 */
public final class LanguageRegistry {

    private final Map<String, LanguageProfile> profiles = new LinkedHashMap<>();

    /**
     * Register a profile without silently replacing existing rules.
     */
    public synchronized void register(LanguageProfile profile) {
        if (profile == null) {
            throw new InvalidLanguageException("profile must be a LanguageProfile");
        }
        if (profiles.containsKey(profile.code())) {
            throw new InvalidLanguageException("language already registered: " + profile.code());
        }
        profiles.put(profile.code(), profile);
    }

    /**
     * Return the profile registered under a language code.
     */
    public synchronized LanguageProfile get(String code) {
        LanguageProfile profile = profiles.get(code);
        if (profile == null) {
            throw new LanguageNotFoundException("unknown language: " + code);
        }
        return profile;
    }

    /**
     * Merge profiles while preserving deterministic registration order.
     */
    public synchronized LanguageProfile combine(String... codes) {
        if (codes == null || codes.length == 0) {
            throw new InvalidLanguageException("at least one language code is required");
        }
        List<LanguageProfile> selected = new ArrayList<>(codes.length);
        for (String code : codes) {
            selected.add(get(code));
        }
        if (selected.size() == 1) {
            return selected.getFirst();
        }

        Set<Character> terminators = Set.of();
        Set<Character> sentenceFinal = Set.of();
        Set<Character> closers = Set.of();
        Set<String> abbreviations = Set.of();
        for (LanguageProfile profile : selected) {
            terminators = CharSet.union(terminators, profile.terminators());
            sentenceFinal = CharSet.union(sentenceFinal, profile.sentenceFinal());
            closers = CharSet.union(closers, profile.closers());
            abbreviations = mergeWords(abbreviations, profile.abbreviations());
        }
        return new LanguageProfile(
                String.join("+", codes), terminators, sentenceFinal, closers, abbreviations);
    }

    /**
     * Return registered language codes in registration order.
     */
    public synchronized List<String> codes() {
        return List.copyOf(profiles.keySet());
    }

    private static Set<String> mergeWords(Set<String> left, Set<String> right) {
        List<String> merged = new ArrayList<>(left);
        for (String word : right) {
            if (!merged.contains(word)) {
                merged.add(word);
            }
        }
        return CharSet.words(merged);
    }
}
