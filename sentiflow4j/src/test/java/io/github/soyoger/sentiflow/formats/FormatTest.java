package io.github.soyoger.sentiflow.formats;

import io.github.soyoger.sentiflow.enums.StreamFormat;
import io.github.soyoger.sentiflow.errors.FormatNotFoundException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class FormatTest {

    @Test
    @DisplayName("built-in formats create a fresh parser each time")
    void createsFreshParsers() {
        FormatParser plain = Formats.create(StreamFormat.PLAIN);
        FormatParser markdown = Formats.create(StreamFormat.MARKDOWN);

        assertTrue(plain instanceof PlainFormatParser);
        assertTrue(markdown instanceof MarkdownFormatParser);
        assertFalse(plain == Formats.create(StreamFormat.PLAIN));
    }

    @Test
    @DisplayName("unknown formats raise a domain-specific exception")
    void unknownFormat() {
        assertThrows(FormatNotFoundException.class, () -> Formats.registry().create("html"));
    }

    @Test
    @DisplayName("duplicate format registration is rejected")
    void duplicateRegistration() {
        FormatRegistry registry = new FormatRegistry();
        registry.register(StreamFormat.PLAIN, PlainFormatParser::new);

        assertThrows(
                IllegalArgumentException.class,
                () -> registry.register(StreamFormat.PLAIN, PlainFormatParser::new));
    }

    @Test
    @DisplayName("plain parsers never report atomic blocks or spans")
    void plainParserIsStateless() {
        PlainFormatParser parser = new PlainFormatParser();
        parser.feed("```code```");

        assertFalse(parser.atomic());
        assertTrue(parser.protectedSpans().isEmpty());
    }

    @Test
    @DisplayName("an unclosed fence keeps the parser atomic")
    void unclosedFenceIsAtomic() {
        MarkdownFormatParser parser = new MarkdownFormatParser();
        parser.feed("text\n```java\ncode");

        assertTrue(parser.atomic());
        assertEquals(List.of(new Span(5, 17)), parser.protectedSpans());
    }

    @Test
    @DisplayName("a closed fence stops being atomic and yields one span")
    void closedFenceSpan() {
        MarkdownFormatParser parser = new MarkdownFormatParser();
        parser.feed("```java\ncode\n```\nafter");

        assertFalse(parser.atomic());
        assertEquals(List.of(new Span(0, 17)), parser.protectedSpans());
    }

    @Test
    @DisplayName("compaction shifts protected spans to the new origin")
    void compactionShiftsSpans() {
        MarkdownFormatParser parser = new MarkdownFormatParser();
        parser.feed("ab `xy` cd");
        assertEquals(List.of(new Span(3, 7)), parser.protectedSpans());

        parser.compact(3);

        assertEquals(List.of(new Span(0, 4)), parser.protectedSpans());
    }

    @Test
    @DisplayName("an HTML block runs until a blank line")
    void htmlBlockSpan() {
        MarkdownFormatParser parser = new MarkdownFormatParser();
        parser.feed("<div>\ncontent\n\nnext");

        assertFalse(parser.atomic());
        assertEquals(List.of(new Span(0, 14)), parser.protectedSpans());
    }

    @Test
    @DisplayName("a backtick fence with backticks in its info string is inline code")
    void backtickInfoStringIsNotAFence() {
        MarkdownFormatParser parser = new MarkdownFormatParser();
        parser.feed("```not a fence `x`\n");

        assertFalse(parser.atomic());
    }

    @Test
    @DisplayName("reset clears every piece of parser state")
    void resetClearsState() {
        MarkdownFormatParser parser = new MarkdownFormatParser();
        parser.feed("```\nopen");

        parser.reset();

        assertFalse(parser.atomic());
        assertTrue(parser.protectedSpans().isEmpty());
    }
}
