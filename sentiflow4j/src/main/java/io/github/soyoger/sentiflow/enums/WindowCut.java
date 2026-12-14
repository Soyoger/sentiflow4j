package io.github.soyoger.sentiflow.enums;

/**
 * How a split position is chosen after a window triggers.
 */
public enum WindowCut {
    /**
     * Cut at the calculated offset without adjustment.
     */
    DIRECT("direct"),
    /**
     * Prefer nearby punctuation or whitespace.
     */
    NEAREST("nearest");

    private final String value;

    WindowCut(String value) {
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
    public static WindowCut fromValue(String value) {
        for (WindowCut cut : values()) {
            if (cut.value.equals(value)) {
                return cut;
            }
        }
        throw new IllegalArgumentException("unknown window cut: " + value);
    }
}
