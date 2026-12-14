package io.github.soyoger.sentiflow.enums;

/**
 * How multiple window dimensions are combined.
 */
public enum WindowMode {
    /**
     * Trigger when one configured dimension is satisfied.
     */
    ANY("any"),
    /**
     * Trigger only when every configured dimension is satisfied.
     */
    ALL("all");

    private final String value;

    WindowMode(String value) {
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
    public static WindowMode fromValue(String value) {
        for (WindowMode mode : values()) {
            if (mode.value.equals(value)) {
                return mode;
            }
        }
        throw new IllegalArgumentException("unknown window mode: " + value);
    }
}
