package io.github.soyoger.sentiflow.streams;

import io.github.soyoger.sentiflow.engine.TokenCounter;
import io.github.soyoger.sentiflow.enums.StreamFormat;
import io.github.soyoger.sentiflow.enums.StreamMode;
import io.github.soyoger.sentiflow.strategies.StrategyRef;

/**
 * Blocking stream facade for plain text.
 */
public class SentenceStream extends BaseStream {

    public static final String DEFAULT_STRATEGY = "default";

    /**
     * Create a plain-text stream using the {@code default} preset.
     */
    public SentenceStream() {
        this(DEFAULT_STRATEGY);
    }

    /**
     * Create a plain-text stream from a preset name.
     */
    public SentenceStream(String strategy) {
        this(StrategyRef.named(strategy));
    }

    /**
     * Create a plain-text stream from any strategy reference.
     */
    public SentenceStream(StrategyRef strategy) {
        this(strategy, StreamMode.SENTENCE, 4096, null);
    }

    /**
     * Create a fully configured plain-text stream.
     */
    public SentenceStream(
            StrategyRef strategy, StreamMode mode, int hardLimit, TokenCounter tokenCounter) {
        super(strategy, mode, hardLimit, tokenCounter, StreamFormat.PLAIN);
    }
}
