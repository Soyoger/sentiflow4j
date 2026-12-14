package io.github.soyoger.sentiflow.enums;

/**
 * Lifecycle state of a stream instance.
 */
public enum StreamState {
    /**
     * Ready for input with no pending text.
     */
    EMPTY("empty"),
    /**
     * Holding text for a future boundary.
     */
    BUFFERING("buffering"),
    /**
     * Terminal state; create a new stream.
     */
    CLOSED("closed"),
    /**
     * Recovery requires {@code reset()} or {@code close()}.
     */
    ERROR("error");

    private final String value;

    StreamState(String value) {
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
    public static StreamState fromValue(String value) {
        for (StreamState state : values()) {
            if (state.value.equals(value)) {
                return state;
            }
        }
        throw new IllegalArgumentException("unknown stream state: " + value);
    }
}
