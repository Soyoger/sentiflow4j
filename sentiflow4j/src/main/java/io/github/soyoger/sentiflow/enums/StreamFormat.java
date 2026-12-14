package io.github.soyoger.sentiflow.enums;

/**
 * Supported input formats.
 */
public enum StreamFormat {
    /**
     * No format-specific atomic blocks.
     */
    PLAIN("plain"),
    /**
     * Protect fenced and inline code spans.
     */
    MARKDOWN("markdown");

    private final String value;

    StreamFormat(String value) {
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
    public static StreamFormat fromValue(String value) {
        for (StreamFormat format : values()) {
            if (format.value.equals(value)) {
                return format;
            }
        }
        throw new IllegalArgumentException("unknown stream format: " + value);
    }
}
