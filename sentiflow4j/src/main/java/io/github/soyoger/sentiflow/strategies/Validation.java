package io.github.soyoger.sentiflow.strategies;

import io.github.soyoger.sentiflow.errors.InvalidStrategyException;

import java.util.Collection;
import java.util.Set;

/**
 * Shared validation helpers for strategy models.
 */
final class Validation {

    private Validation() {
    }

    /**
     * Validate a human-readable strategy name without changing its spelling.
     */
    static String name(String name) {
        if (name == null || name.trim().isEmpty()) {
            throw new InvalidStrategyException("name must be a non-empty string");
        }
        return name;
    }

    /**
     * Reject null or empty character sets used as terminators or closers.
     */
    static Set<Character> charSet(String name, Collection<Character> value) {
        return charSet(name, value, false);
    }

    /**
     * Validate a character set that may legitimately be empty.
     *
     * <p>{@code allowEmpty} exists for window strategies, which cut on
     * thresholds instead of punctuation and therefore need a way to opt out of
     * marks entirely.
     */
    static Set<Character> charSet(String name, Collection<Character> value, boolean allowEmpty) {
        if (value == null) {
            throw new InvalidStrategyException(name + " must be a set of characters");
        }
        if (value.isEmpty() && !allowEmpty) {
            throw new InvalidStrategyException(name + " cannot be empty");
        }
        for (Character item : value) {
            if (item == null) {
                throw new InvalidStrategyException(name + " must contain single characters");
            }
        }
        return io.github.soyoger.sentiflow.support.CharSet.copy(value);
    }

    /**
     * Reject null or empty abbreviation entries.
     */
    static Set<String> wordSet(String name, Collection<String> value) {
        if (value == null) {
            throw new InvalidStrategyException(name + " must be a set of strings");
        }
        for (String item : value) {
            if (item == null || item.isEmpty()) {
                throw new InvalidStrategyException(name + " must contain non-empty strings");
            }
        }
        return io.github.soyoger.sentiflow.support.CharSet.words(value);
    }

    /**
     * Validate integer thresholds where zero disables the constraint.
     */
    static int nonNegativeInt(String name, int value) {
        if (value < 0) {
            throw new InvalidStrategyException(name + " must be a non-negative integer");
        }
        return value;
    }

    /**
     * Validate optional integer thresholds that must be greater than zero.
     */
    static Integer positiveInt(String name, Integer value) {
        if (value == null) {
            return null;
        }
        if (value <= 0) {
            throw new InvalidStrategyException(name + " must be a positive integer");
        }
        return value;
    }

    /**
     * Validate optional finite time thresholds.
     */
    static Double positiveNumber(String name, Double value) {
        if (value == null) {
            return null;
        }
        if (!Double.isFinite(value) || value <= 0) {
            throw new InvalidStrategyException(name + " must be a finite positive number");
        }
        return value;
    }

    /**
     * Validate an enum field with a domain-specific error message.
     */
    static <E extends Enum<E>> E enumValue(String name, E value, String allowed) {
        if (value == null) {
            throw new InvalidStrategyException(name + " must be " + allowed);
        }
        return value;
    }
}
