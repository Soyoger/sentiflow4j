package io.github.soyoger.sentiflow.enums;

/**
 * Supported output modes.
 */
public enum StreamMode {
    /**
     * Emit at strategy boundaries.
     */
    SENTENCE("sentence"),
    /**
     * Prefer blank-line-separated blocks.
     */
    BLOCK("block");

    private final String value;

    StreamMode(String value) {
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
    public static StreamMode fromValue(String value) {
        for (StreamMode mode : values()) {
            if (mode.value.equals(value)) {
                return mode;
            }
        }
        throw new IllegalArgumentException("unknown stream mode: " + value);
    }
}
