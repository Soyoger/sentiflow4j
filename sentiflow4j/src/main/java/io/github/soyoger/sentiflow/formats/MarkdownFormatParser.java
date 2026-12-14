package io.github.soyoger.sentiflow.formats;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Incremental parser for Markdown atomic blocks and protected spans.
 *
 * <p>The parser re-analyses the pending buffer after each feed or compaction.
 * This keeps offsets correct across arbitrary token boundaries while the
 * engine remains the only component that chooses emission points.
 */
public final class MarkdownFormatParser implements FormatParser {

    private static final String HTML_BLOCK_TAGS =
            "address|article|aside|base|basefont|blockquote|body|caption|center|col|colgroup|"
                    + "dd|details|dialog|dir|div|dl|dt|fieldset|figcaption|figure|footer|form|frame|"
                    + "frameset|h[1-6]|head|header|hr|html|iframe|legend|li|link|main|menu|menuitem|"
                    + "nav|noframes|ol|optgroup|option|p|param|section|source|summary|table|tbody|td|"
                    + "tfoot|th|thead|title|tr|track|ul";

    private static final Pattern FENCE_OPEN = Pattern.compile("^\\s{0,3}(`{3,}|~{3,})");

    private static final Pattern INLINE_CODE = Pattern.compile("(`+)(.*?)\\1", Pattern.DOTALL);

    private static final Pattern HTML_BLOCK_OPEN = Pattern.compile(
            "^\\s{0,3}<(?:" + HTML_BLOCK_TAGS + ")(?:\\s|/?>|$)|^\\s{0,3}<!--",
            Pattern.CASE_INSENSITIVE);

    private final StringBuilder text = new StringBuilder();
    private boolean atomic;
    private List<Span> spans = List.of();
    private boolean startsMidLine;

    @Override
    public boolean atomic() {
        return atomic;
    }

    @Override
    public void feed(String chunk) {
        text.append(chunk);
        analyse();
    }

    @Override
    public void flush() {
        // Keep an unclosed fence protected until the engine flushes it.
    }

    @Override
    public void reset() {
        text.setLength(0);
        atomic = false;
        spans = List.of();
        startsMidLine = false;
    }

    @Override
    public void compact(int consumed) {
        if (consumed <= 0) {
            return;
        }
        String prefix = text.substring(0, Math.min(consumed, text.length()));
        text.delete(0, Math.min(consumed, text.length()));
        // After compaction the buffer may begin mid-line. A fence can only open
        // at a true line start, so remember whether the fragment is a continuation.
        startsMidLine = !text.isEmpty() && !prefix.endsWith("\n");
        analyse();
    }

    @Override
    public List<Span> protectedSpans() {
        return spans;
    }

    private void analyse() {
        String content = text.toString();
        char fenceChar = 0;
        int fenceLength = 0;
        int fenceStart = 0;
        int htmlStart = -1;
        int offset = 0;
        List<Span> found = new ArrayList<>();
        String[] lines = content.split("(?<=\n)", -1);

        for (int lineIndex = 0; lineIndex < lines.length; lineIndex++) {
            String line = lines[lineIndex];
            if (lineIndex == lines.length - 1 && line.isEmpty()) {
                break;
            }
            String stripped = stripLineEnding(line);
            boolean midLineFragment = lineIndex == 0 && startsMidLine;

            if (fenceChar != 0) {
                // A closing fence must use the same marker and be at least as
                // long as the opening fence.
                String closing = "\\s{0,3}" + Pattern.quote(String.valueOf(fenceChar))
                        + "{" + fenceLength + ",}\\s*";
                if (stripped.matches(closing)) {
                    found.add(new Span(fenceStart, offset + line.length()));
                    fenceChar = 0;
                }
            } else if (htmlStart >= 0) {
                // An HTML block runs until a blank line; the blank line itself
                // is not part of the block.
                if (stripped.isBlank()) {
                    found.add(new Span(htmlStart, offset));
                    htmlStart = -1;
                }
            } else if (!midLineFragment) {
                // Skip fence/HTML detection on a mid-line fragment left by
                // compaction, since neither can open mid-line.
                Matcher fence = FENCE_OPEN.matcher(stripped);
                if (fence.find()) {
                    String marker = fence.group(1);
                    String info = stripped.substring(fence.end());
                    // CommonMark forbids backticks in a backtick fence's info
                    // string; such a run is inline code, not an open fence.
                    if (!(marker.charAt(0) == '`' && info.indexOf('`') >= 0)) {
                        fenceChar = marker.charAt(0);
                        fenceLength = marker.length();
                        fenceStart = offset;
                    }
                } else if (HTML_BLOCK_OPEN.matcher(stripped).find()) {
                    htmlStart = offset;
                }
            }
            offset += line.length();
        }

        atomic = fenceChar != 0 || htmlStart >= 0;
        if (fenceChar != 0) {
            // The engine may wait indefinitely for a closing fence; flush()
            // remains the explicit escape hatch for incomplete input.
            found.add(new Span(fenceStart, content.length()));
        }
        if (htmlStart >= 0) {
            found.add(new Span(htmlStart, content.length()));
        }

        Matcher inline = INLINE_CODE.matcher(content);
        while (inline.find()) {
            int start = inline.start();
            // Fenced code and HTML blocks are already protected as one span; do
            // not add redundant inline spans inside them.
            if (!insideAny(found, start)) {
                found.add(new Span(start, inline.end()));
            }
        }

        found.sort(Comparator.comparingInt(Span::start).thenComparingInt(Span::end));
        spans = List.copyOf(found);
    }

    private static boolean insideAny(List<Span> spans, int position) {
        for (Span span : spans) {
            if (span.contains(position)) {
                return true;
            }
        }
        return false;
    }

    private static String stripLineEnding(String line) {
        int end = line.length();
        while (end > 0 && (line.charAt(end - 1) == '\n' || line.charAt(end - 1) == '\r')) {
            end--;
        }
        return line.substring(0, end);
    }
}
