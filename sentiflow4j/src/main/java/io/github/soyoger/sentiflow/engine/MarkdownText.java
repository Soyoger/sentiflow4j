package io.github.soyoger.sentiflow.engine;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Optional Markdown cleanup applied only to Markdown stream output.
 */
public final class MarkdownText {

    private static final Pattern CODE = Pattern.compile(
            "(```.*?```|~~~.*?~~~|`+[^`\\n]*`+)", Pattern.DOTALL);
    private static final Pattern UNCLOSED_FENCE = Pattern.compile(
            "(?:```|~~~).*\\z", Pattern.DOTALL);
    private static final Pattern HEADING = Pattern.compile(
            "^\\s{0,3}#{1,6}\\s+", Pattern.MULTILINE);
    private static final Pattern LIST = Pattern.compile(
            "^(\\s*)(?:[-+*]|\\d+[.)])\\s+", Pattern.MULTILINE);
    private static final Pattern EMPHASIS = Pattern.compile("(\\*\\*|__|~~|\\*|_)(.*?)\\1");
    private static final Pattern LINK = Pattern.compile("!?\\[([^\\]]*)\\]\\([^)]*\\)");
    private static final Pattern THEMATIC = Pattern.compile(
            "^\\s{0,3}(?:\\*\\s*){3,}$|^\\s{0,3}(?:-\\s*){3,}$", Pattern.MULTILINE);

    private MarkdownText() {
    }

    /**
     * Remove a practical Markdown subset while optionally retaining code.
     */
    public static String strip(String text, boolean preserveCode, boolean mergeLists) {
        String working = text;
        if (!preserveCode) {
            working = CODE.matcher(working).replaceAll("");
            working = UNCLOSED_FENCE.matcher(working).replaceAll("");
        }

        List<String> parts = splitKeepingCode(working);
        for (int index = 0; index < parts.size(); index += 2) {
            String part = parts.get(index);
            part = HEADING.matcher(part).replaceAll("");
            if (mergeLists) {
                part = LIST.matcher(part).replaceAll("$1");
            }
            part = THEMATIC.matcher(part).replaceAll("");
            part = LINK.matcher(part).replaceAll("$1");
            part = EMPHASIS.matcher(part).replaceAll("$2");
            parts.set(index, part);
        }
        return String.join("", parts);
    }

    private static List<String> splitKeepingCode(String text) {
        List<String> parts = new ArrayList<>();
        int cursor = 0;
        Matcher matcher = CODE.matcher(text);
        while (matcher.find()) {
            parts.add(text.substring(cursor, matcher.start()));
            parts.add(matcher.group());
            cursor = matcher.end();
        }
        parts.add(text.substring(cursor));
        return parts;
    }
}
