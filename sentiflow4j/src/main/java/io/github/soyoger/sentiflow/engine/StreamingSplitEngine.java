package io.github.soyoger.sentiflow.engine;

import io.github.soyoger.sentiflow.enums.StreamMode;
import io.github.soyoger.sentiflow.enums.WindowCut;
import io.github.soyoger.sentiflow.enums.WindowMode;
import io.github.soyoger.sentiflow.formats.FormatParser;
import io.github.soyoger.sentiflow.formats.Span;
import io.github.soyoger.sentiflow.strategies.Strategy;
import io.github.soyoger.sentiflow.strategies.StrategyRules;
import io.github.soyoger.sentiflow.strategies.Window;
import io.github.soyoger.sentiflow.strategies.WindowStrategy;

import java.util.ArrayList;
import java.util.List;
import java.util.function.LongSupplier;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Own the pending buffer and apply strategy rules incrementally.
 *
 * <p>The engine is shared by synchronous and asynchronous facades so both APIs
 * make identical split decisions. It never rewinds emitted text;
 * {@code compact} keeps format-parser offsets aligned with the remaining
 * buffer.
 */
public final class StreamingSplitEngine {

    private static final Pattern TOKEN_PART = Pattern.compile("\\s+|\\w+|[^\\w\\s]");
    private static final Pattern BLANK_LINE = Pattern.compile("\\r?\\n[ \\t]*\\r?\\n");
    private static final Pattern TABLE_ROW = Pattern.compile("^\\s{0,3}\\|");
    private static final Pattern HEADING_LINE = Pattern.compile("^\\s{0,3}#{1,6}(?:\\s|$)");
    private static final Pattern THEMATIC_BREAK = Pattern.compile(
            "^\\s{0,3}(?:(?:\\*[ \\t]*){3,}|(?:-[ \\t]*){3,}|(?:_[ \\t]*){3,})$");

    private final StrategyRules strategy;
    private final FormatParser parser;
    private final StreamMode mode;
    private final int hardLimit;
    private final TokenCounter tokenCounter;
    private final boolean markdown;
    private final LongSupplier clock;
    private final BoundaryScanner scanner;

    private final StringBuilder buffer = new StringBuilder();
    private boolean first = true;
    private int bufferFeeds;
    private Double bufferStarted;
    private double lastFeed;
    private int relaxations;

    public StreamingSplitEngine(
            StrategyRules strategy,
            FormatParser parser,
            StreamMode mode,
            int hardLimit,
            TokenCounter tokenCounter,
            boolean markdown,
            LongSupplier clock) {
        this.strategy = strategy;
        this.parser = parser;
        this.mode = mode;
        this.hardLimit = hardLimit;
        this.tokenCounter = tokenCounter;
        this.markdown = markdown;
        this.clock = clock;
        this.scanner = new BoundaryScanner(strategy);
    }

    /**
     * Convenience factory for a plain engine with a custom hard limit.
     */
    public static Builder builder(StrategyRules strategy, FormatParser parser) {
        return new Builder(strategy, parser);
    }

    /**
     * Current number of buffered characters.
     */
    public int bufferedChars() {
        return buffer.length();
    }

    /**
     * Strategy rules currently in force.
     */
    public StrategyRules strategy() {
        return strategy;
    }

    /**
     * Seconds until the next time-driven emission, or {@code null} when no
     * timer can fire.
     */
    public Double nextTimeout() {
        if (buffer.isEmpty()) {
            return null;
        }
        if (parser.atomic()) {
            // An open atomic block suppresses every time-driven emission, so no
            // timeout can fire. Report null to wait for input instead of letting
            // pull-mode callers spin on a zero timeout.
            return null;
        }
        double now = now();
        if (strategy instanceof Strategy regular) {
            Double timeout = regular.timeout();
            if (timeout == null) {
                return null;
            }
            return Math.max(0.0, timeout - (now - lastFeed));
        }

        Window window = ((WindowStrategy) strategy).window();
        List<Double> remaining = new ArrayList<>();
        boolean nonTimeReady = true;
        for (String dimension : window.dimensions()) {
            switch (dimension) {
                case "chars" -> nonTimeReady &= buffer.length() >= window.chars();
                case "tokens" -> nonTimeReady &= tokenCount() >= window.tokens();
                case "max_wait" -> remaining.add(
                        Math.max(0.0, window.maxWait() - (now - started(now))));
                case "timeout" -> remaining.add(
                        Math.max(0.0, window.timeout() - (now - lastFeed)));
                default -> {
                }
            }
        }

        if (window.mode() == WindowMode.ALL && !nonTimeReady) {
            // A time dimension cannot unlock an ALL window before every
            // non-time dimension is also satisfied.
            return null;
        }
        if (remaining.isEmpty()) {
            return null;
        }
        // ANY fires at the first elapsed timer; ALL fires when the last
        // configured timer elapses.
        return window.mode() == WindowMode.ALL
                ? remaining.stream().mapToDouble(Double::doubleValue).max().orElse(0.0)
                : remaining.stream().mapToDouble(Double::doubleValue).min().orElse(0.0);
    }

    /**
     * Accept a chunk and return every segment that became emittable.
     */
    public List<String> feed(String chunk) {
        // Evaluate timers before accepting new input so an idle timeout can
        // emit the previous buffer instead of being postponed by fresh tokens.
        List<String> outputs = new ArrayList<>(flushDue());
        if (chunk == null || chunk.isEmpty()) {
            return outputs;
        }

        buffer.append(chunk);
        parser.feed(chunk);
        double now = now();
        lastFeed = now;
        if (bufferStarted == null) {
            bufferStarted = now;
        }
        bufferFeeds++;
        outputs.addAll(evaluate(false, false));
        return outputs;
    }

    /**
     * Emit all remaining text and reset the engine.
     */
    public List<String> flush() {
        if (buffer.isEmpty()) {
            parser.flush();
            return List.of();
        }
        parser.flush();
        List<String> outputs = evaluate(true, false);
        reset();
        return outputs;
    }

    /**
     * Emit buffered text when a configured timer has elapsed.
     */
    public List<String> flushDue() {
        if (buffer.isEmpty() || !timeDue(now())) {
            return List.of();
        }
        return evaluate(false, true);
    }

    /**
     * Reset the engine for reuse.
     */
    public void reset() {
        buffer.setLength(0);
        parser.reset();
        first = true;
        bufferFeeds = 0;
        bufferStarted = null;
        lastFeed = 0.0;
        relaxations = 0;
    }

    private List<String> evaluate(boolean last, boolean timeDue) {
        List<String> outputs = new ArrayList<>();
        while (!buffer.isEmpty()) {
            if (last) {
                // Flush is the only path allowed to ignore strategy limits and
                // atomic Markdown state, guaranteeing no trailing text is lost.
                emit(buffer.length(), outputs);
                break;
            }
            if (parser.atomic()) {
                // An open fenced block must remain intact even when a window or
                // hard limit would otherwise force a split.
                break;
            }
            if (mode == StreamMode.BLOCK) {
                // Block mode emits whole blocks, not sentence fragments, so
                // punctuation boundaries never drive emission here.
                if (emitBlock(outputs, timeDue)) {
                    continue;
                }
                break;
            }

            List<Span> protectedSpans = parser.protectedSpans();
            List<Boundary> boundaries = scanner.scan(text(), first, false, protectedSpans);
            Integer forcedLimit = forcedLimit(timeDue);
            int cap = forcedLimit == null ? hardLimit : Math.min(forcedLimit, hardLimit);
            int minLength = first ? strategy.firstMinLength() : 0;

            Boundary boundary = null;
            for (Boundary candidate : boundaries) {
                if (candidate.definitive()
                        && minLength <= candidate.end()
                        && candidate.end() <= cap
                        // A direct window can leave leading punctuation behind.
                        // Keep it for the next segment instead of emitting an
                        // orphan punctuation-only fragment.
                        && Cuts.hasContent(buffer.substring(0, candidate.end()))) {
                    boundary = candidate;
                    break;
                }
            }
            if (boundary != null) {
                // Confirmed punctuation always wins over length-based cuts.
                emit(boundary.end(), outputs);
                continue;
            }
            if (forcedLimit != null) {
                Integer protectedEnd = null;
                for (Span span : protectedSpans) {
                    if (span.start() < cap && cap < span.end()) {
                        protectedEnd = span.end();
                        break;
                    }
                }
                if (protectedEnd != null) {
                    // If a forced offset lands inside inline code, emit the
                    // complete protected span rather than tearing it apart.
                    emit(protectedEnd, outputs);
                    continue;
                }
                int cut = selectCut(cap, boundaries, minLength);
                emit(cut, outputs);
                continue;
            }
            break;
        }
        return outputs;
    }

    private boolean emitBlock(List<String> outputs, boolean timeDue) {
        Integer blockEnd = blockEnd();
        if (blockEnd != null) {
            emit(blockEnd, outputs);
            return true;
        }
        // No complete block is available yet; only a safety bound may force a
        // cut, and it must not tear an atomic or protected span.
        Integer forcedLimit = forcedLimit(timeDue);
        if (forcedLimit != null) {
            int cut = selectCut(forcedLimit, List.of(), 0);
            emit(cut, outputs);
            return true;
        }
        return false;
    }

    private Integer forcedLimit(boolean timeDue) {
        // hardLimit is the final safety bound; strategy limits may only make
        // the current buffer shorter, never larger.
        List<Integer> limits = new ArrayList<>(3);
        if (buffer.length() >= hardLimit) {
            limits.add(hardLimit);
        }
        if (strategy instanceof Strategy regular) {
            Integer maximum = regular.restMaxLength();
            if (!first && maximum != null && buffer.length() > maximum) {
                limits.add(Math.min(maximum, hardLimit));
            }
        } else {
            Integer windowLimit = windowLimit();
            if (windowLimit != null) {
                limits.add(Math.min(windowLimit, hardLimit));
            }
        }
        if (timeDue) {
            limits.add(buffer.length());
        }
        return limits.stream().min(Integer::compareTo).orElse(null);
    }

    private Integer windowLimit() {
        if (!(strategy instanceof WindowStrategy windowed)) {
            return null;
        }
        Window window = windowed.window();
        List<Integer> triggered = new ArrayList<>(4);
        List<String> triggeredDimensions = new ArrayList<>(4);
        double now = now();
        for (String dimension : window.dimensions()) {
            switch (dimension) {
                case "chars" -> {
                    if (buffer.length() >= window.chars()) {
                        triggeredDimensions.add(dimension);
                        triggered.add(window.chars());
                    }
                }
                case "tokens" -> {
                    if (tokenCount() >= window.tokens()) {
                        triggeredDimensions.add(dimension);
                        triggered.add(tokenOffset(window.tokens()));
                    }
                }
                case "max_wait" -> {
                    if (now - started(now) >= window.maxWait()) {
                        triggeredDimensions.add(dimension);
                        triggered.add(buffer.length());
                    }
                }
                case "timeout" -> {
                    if (now - lastFeed >= window.timeout()) {
                        triggeredDimensions.add(dimension);
                        triggered.add(buffer.length());
                    }
                }
                default -> {
                }
            }
        }

        if (triggered.isEmpty()) {
            return null;
        }
        if (window.mode() == WindowMode.ALL && triggeredDimensions.size() != window.dimensions().size()) {
            return null;
        }
        // Dimension order is stable, so ANY and ALL select deterministic
        // offsets even when several thresholds are reached together.
        return window.mode() == WindowMode.ALL
                ? triggered.getLast()
                : triggered.getFirst();
    }

    private boolean timeDue(double now) {
        if (strategy instanceof Strategy regular) {
            Double timeout = regular.timeout();
            return timeout != null && now - lastFeed >= timeout;
        }
        if (!(strategy instanceof WindowStrategy windowed)) {
            return false;
        }
        Window window = windowed.window();
        List<String> dimensions = window.dimensions();
        boolean hasTimer = dimensions.contains("max_wait") || dimensions.contains("timeout");
        if (!hasTimer) {
            return false;
        }
        List<Boolean> states = new ArrayList<>(dimensions.size());
        for (String dimension : dimensions) {
            switch (dimension) {
                case "chars" -> states.add(buffer.length() >= window.chars());
                case "tokens" -> states.add(tokenCount() >= window.tokens());
                case "max_wait" -> states.add(now - started(now) >= window.maxWait());
                case "timeout" -> states.add(now - lastFeed >= window.timeout());
                default -> {
                }
            }
        }
        return window.mode() == WindowMode.ANY
                ? states.stream().anyMatch(Boolean::booleanValue)
                : states.stream().allMatch(Boolean::booleanValue);
    }

    private int selectCut(int limit, List<Boundary> boundaries, int minLength) {
        if (strategy instanceof WindowStrategy windowed
                && windowed.windowCut() == WindowCut.DIRECT) {
            // DIRECT is an explicit offset contract and intentionally bypasses
            // punctuation, whitespace, and atom protection.
            return Math.max(1, limit);
        }

        List<Span> atoms = Cuts.atomSpans(text());
        int cut = Math.max(1, limit);
        // Nearest cuts may move past an atom by at most two bounded relaxations;
        // this keeps numbers and URLs intact without defeating hardLimit.
        while (Cuts.insideSpans(atoms, cut) && relaxations < 2 && cut < hardLimit) {
            cut = Math.min(hardLimit, Math.max(cut + 1, (int) (cut * 1.25)));
            relaxations++;
        }
        if (!Cuts.insideSpans(atoms, cut)) {
            return Cuts.nearestCut(text(), cut, boundaries, minLength);
        }
        return cut;
    }

    private void emit(int cut, List<String> outputs) {
        if (cut <= 0) {
            return;
        }
        int effective = Math.min(cut, buffer.length());
        String text = buffer.substring(0, effective);
        buffer.delete(0, effective);
        // Parser spans are relative to the pending buffer, so they must be
        // compacted by exactly the same offset after every emission.
        parser.compact(effective);
        if (markdown && strategy.stripMarkdown()) {
            text = MarkdownText.strip(text, strategy.preserveCode(), strategy.mergeListMarkers());
        }
        if (!text.isEmpty()) {
            outputs.add(text);
        }
        first = false;
        bufferFeeds = 0;
        relaxations = 0;
        bufferStarted = !buffer.isEmpty() ? now() : null;
    }

    private int tokenCount() {
        if (tokenCounter == null) {
            return bufferFeeds;
        }
        return Math.max(0, tokenCounter.count(text()));
    }

    private int tokenOffset(int threshold) {
        if (tokenCounter == null) {
            return buffer.length();
        }
        // Custom counters need not be tokenizer-aware, so map their counts back
        // to a deterministic character offset using a small lexical partition.
        int count = 0;
        int offset = 0;
        Matcher matcher = TOKEN_PART.matcher(text());
        while (matcher.find()) {
            count += Math.max(0, tokenCounter.count(matcher.group()));
            offset = matcher.end();
            if (count >= threshold) {
                return offset;
            }
        }
        return buffer.length();
    }

    private Integer blockEnd() {
        int newline = buffer.indexOf("\n");
        if (newline != -1) {
            String firstLine = buffer.substring(0, newline);
            if (firstLine.endsWith("\r")) {
                firstLine = firstLine.substring(0, firstLine.length() - 1);
            }
            // Tables emit complete rows only; headings and thematic breaks are
            // standalone blocks. Emitting the whole line avoids half a row.
            if (TABLE_ROW.matcher(firstLine).find()
                    || HEADING_LINE.matcher(firstLine).find()
                    || THEMATIC_BREAK.matcher(firstLine).find()) {
                return newline + 1;
            }
        }
        Matcher blank = BLANK_LINE.matcher(buffer);
        if (blank.find()) {
            return blank.end();
        }
        return null;
    }

    private double started(double now) {
        return bufferStarted == null ? now : bufferStarted;
    }

    private double now() {
        return clock.getAsLong() / 1_000_000_000.0;
    }

    private String text() {
        return buffer.toString();
    }

    /**
     * Builder for engines with non-default safety settings.
     */
    public static final class Builder {

        private final StrategyRules strategy;
        private final FormatParser parser;
        private StreamMode mode = StreamMode.SENTENCE;
        private int hardLimit = 4096;
        private TokenCounter tokenCounter;
        private boolean markdown;
        private LongSupplier clock = System::nanoTime;

        private Builder(StrategyRules strategy, FormatParser parser) {
            this.strategy = strategy;
            this.parser = parser;
        }

        public Builder mode(StreamMode mode) {
            this.mode = mode;
            return this;
        }

        public Builder hardLimit(int hardLimit) {
            if (hardLimit <= 0) {
                throw new IllegalArgumentException("hardLimit must be a positive integer");
            }
            this.hardLimit = hardLimit;
            return this;
        }

        public Builder tokenCounter(TokenCounter tokenCounter) {
            this.tokenCounter = tokenCounter;
            return this;
        }

        public Builder markdown(boolean markdown) {
            this.markdown = markdown;
            return this;
        }

        public Builder clock(LongSupplier clock) {
            this.clock = clock;
            return this;
        }

        public StreamingSplitEngine build() {
            return new StreamingSplitEngine(
                    strategy, parser, mode, hardLimit, tokenCounter, markdown, clock);
        }
    }
}
