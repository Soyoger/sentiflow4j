package io.github.soyoger.sentiflow.enums;

/**
 * Confirmation policy for sentence-final boundaries.
 */
public enum Timing {
    /**
     * Wait for trailing context after a final mark.
     */
    CONFIRMED("confirmed"),
    /**
     * Emit immediately when a configured terminator is seen.
     */
    EAGER("eager");

    private final String value;

    Timing(String value) {
        this.value = value;
    }

    /**
     * Wire value used in configuration and logs.
     */
    public String value() {
        return value;
    }

    /**
     * Parse a wire value, rejecting unknown spellings.
     */
    public static Timing fromValue(String value) {
        for (Timing timing : values()) {
            if (timing.value.equals(value)) {
                return timing;
            }
        }
        throw new IllegalArgumentException("unknown timing: " + value);
    }
}
