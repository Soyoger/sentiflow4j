package io.github.soyoger.sentiflow.streams;

import io.github.soyoger.sentiflow.engine.TokenCounter;
import io.github.soyoger.sentiflow.enums.StreamFormat;
import io.github.soyoger.sentiflow.enums.StreamMode;
import io.github.soyoger.sentiflow.strategies.StrategyRef;

/**
 * Blocking stream facade for Markdown text.
 */
public class MarkdownStream extends BaseStream {

    public static final String DEFAULT_STRATEGY = "standard_markdown";

    /**
     * Create a Markdown stream using the {@code standard_markdown} preset.
     */
    public MarkdownStream() {
        this(DEFAULT_STRATEGY);
    }

    public MarkdownStream(String strategy) {
        this(StrategyRef.named(strategy));
    }

    public MarkdownStream(StrategyRef strategy) {
        this(strategy, StreamMode.SENTENCE, 4096, null);
    }

    public MarkdownStream(
            StrategyRef strategy, StreamMode mode, int hardLimit, TokenCounter tokenCounter) {
        super(strategy, mode, hardLimit, tokenCounter, StreamFormat.MARKDOWN);
    }
}
