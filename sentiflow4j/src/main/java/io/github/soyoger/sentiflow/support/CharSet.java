package io.github.soyoger.sentiflow.support;

import java.util.*;

/**
 * Small helpers for building immutable character and word sets.
 */
public final class CharSet {

    private CharSet() {
    }

    /**
     * Build an ordered, immutable set of single characters from a literal.
     */
    public static Set<Character> of(String chars) {
        Set<Character> set = new LinkedHashSet<>();
        for (int index = 0; index < chars.length(); index++) {
            set.add(chars.charAt(index));
        }
        return Collections.unmodifiableSet(set);
    }

    /**
     * Build an ordered, immutable copy of a character collection.
     */
    public static Set<Character> copy(Collection<Character> chars) {
        return Collections.unmodifiableSet(new LinkedHashSet<>(chars));
    }

    /**
     * Return the ordered union of several character sets.
     */
    @SafeVarargs
    public static Set<Character> union(Set<Character>... sets) {
        Set<Character> merged = new LinkedHashSet<>();
        for (Set<Character> set : sets) {
            merged.addAll(set);
        }
        return Collections.unmodifiableSet(merged);
    }

    /**
     * Build an ordered, immutable set of words.
     */
    public static Set<String> words(String... words) {
        return words(Arrays.asList(words));
    }

    /**
     * Build an ordered, immutable copy of a word collection.
     */
    public static Set<String> words(Collection<String> words) {
        return Collections.unmodifiableSet(new LinkedHashSet<>(words));
    }

    /**
     * Join a character set into a literal for diagnostics and tests.
     */
    public static String join(Set<Character> chars) {
        List<Character> ordered = List.copyOf(chars);
        StringBuilder builder = new StringBuilder(ordered.size());
        for (Character item : ordered) {
            builder.append(item);
        }
        return builder.toString();
    }
}
