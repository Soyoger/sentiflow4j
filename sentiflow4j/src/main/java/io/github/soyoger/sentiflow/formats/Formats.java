package io.github.soyoger.sentiflow.formats;

import io.github.soyoger.sentiflow.enums.StreamFormat;

/**
 * Shared registry that already holds the built-in format parsers.
 */
public final class Formats {

    private static final FormatRegistry REGISTRY = new FormatRegistry();

    static {
        REGISTRY.register(StreamFormat.PLAIN, PlainFormatParser::new);
        REGISTRY.register(StreamFormat.MARKDOWN, MarkdownFormatParser::new);
    }

    private Formats() {
    }

    /**
     * Create a parser for a built-in or user-registered format.
     */
    public static FormatParser create(StreamFormat format) {
        return REGISTRY.create(format);
    }

    /**
     * Return the shared registry that already holds the built-in parsers.
     */
    public static FormatRegistry registry() {
        return REGISTRY;
    }
}
