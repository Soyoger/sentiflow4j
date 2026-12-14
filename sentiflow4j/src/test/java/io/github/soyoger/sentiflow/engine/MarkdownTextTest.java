package io.github.soyoger.sentiflow.engine;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class MarkdownTextTest {

    @Test
    @DisplayName("headings lose their marker but keep the text")
    void stripsHeadings() {
        assertEquals("Title\n", MarkdownText.strip("## Title\n", true, false));
    }

    @Test
    @DisplayName("emphasis markers are removed")
    void stripsEmphasis() {
        assertEquals("bold and italic", MarkdownText.strip("**bold** and *italic*", true, false));
    }

    @Test
    @DisplayName("links keep only their label")
    void stripsLinks() {
        assertEquals("docs", MarkdownText.strip("[docs](https://example.com)", true, false));
        assertEquals("img", MarkdownText.strip("![img](a.png)", true, false));
    }

    @Test
    @DisplayName("code spans survive when preserve_code is on")
    void preservesCode() {
        String output = MarkdownText.strip("use `List.of()` here", true, false);
        assertTrue(output.contains("`List.of()`"));
    }

    @Test
    @DisplayName("code spans are removed when preserve_code is off")
    void dropsCodeWhenAsked() {
        String output = MarkdownText.strip("run ```java\nint a;\n``` now", false, false);
        assertFalse(output.contains("```"));
        assertTrue(output.contains("now"));
    }

    @Test
    @DisplayName("list markers are removed only when merging lists")
    void mergesListMarkers() {
        assertEquals("- a\n- b\n", MarkdownText.strip("- a\n- b\n", true, false));
        assertEquals("a\nb\n", MarkdownText.strip("- a\n- b\n", true, true));
        assertEquals("a\n", MarkdownText.strip("1. a\n", true, true));
    }

    @Test
    @DisplayName("thematic breaks are removed")
    void stripsThematicBreaks() {
        assertEquals("\ntext", MarkdownText.strip("***\ntext", true, false));
    }

    @Test
    @DisplayName("an unclosed fence is dropped when code is not preserved")
    void dropsUnclosedFence() {
        String output = MarkdownText.strip("before\n```java\nint a;", false, false);
        assertFalse(output.contains("```"));
        assertTrue(output.contains("before"));
    }
}
