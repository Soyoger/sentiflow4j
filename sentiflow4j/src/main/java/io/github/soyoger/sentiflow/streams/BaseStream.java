package io.github.soyoger.sentiflow.streams;

import io.github.soyoger.sentiflow.engine.StreamingSplitEngine;
import io.github.soyoger.sentiflow.engine.TokenCounter;
import io.github.soyoger.sentiflow.enums.StreamFormat;
import io.github.soyoger.sentiflow.enums.StreamMode;
import io.github.soyoger.sentiflow.enums.StreamState;
import io.github.soyoger.sentiflow.errors.StreamClosedException;
import io.github.soyoger.sentiflow.errors.StreamErrorStateException;
import io.github.soyoger.sentiflow.formats.Formats;
import io.github.soyoger.sentiflow.strategies.StrategyRef;
import io.github.soyoger.sentiflow.strategies.StrategyResolver;
import io.github.soyoger.sentiflow.strategies.StrategyRules;

import java.util.List;

/**
 * Own configuration and lifecycle shared by all stream facades.
 *
 * <p>Subclasses only adapt blocking or asynchronous call syntax. Validation,
 * error state, reset semantics, and engine ownership stay here so every facade
 * behaves consistently.
 */
public abstract class BaseStream {

    private final StrategyRules strategy;
    private final StreamMode mode;
    private final int hardLimit;
    private final TokenCounter tokenCounter;
    private final StreamFormat format;
    private final StreamingSplitEngine engine;

    private StreamState state = StreamState.EMPTY;

    protected BaseStream(
            StrategyRef strategy,
            StreamMode mode,
            int hardLimit,
            TokenCounter tokenCounter,
            StreamFormat format) {
        this.strategy = StrategyResolver.resolve(strategy);
        this.mode = mode;
        this.hardLimit = validateHardLimit(hardLimit);
        this.tokenCounter = tokenCounter;
        this.format = format;
        this.engine = StreamingSplitEngine.builder(this.strategy, Formats.create(format))
                .mode(this.mode)
                .hardLimit(this.hardLimit)
                .tokenCounter(this.tokenCounter)
                .markdown(this.format == StreamFormat.MARKDOWN)
                .build();
    }

    /**
     * Resolved strategy rules.
     */
    public StrategyRules strategy() {
        return strategy;
    }

    /**
     * Current lifecycle state.
     */
    public StreamState state() {
        return state;
    }

    /**
     * Configured output mode.
     */
    public StreamMode mode() {
        return mode;
    }

    /**
     * Configured safety bound in characters.
     */
    public int hardLimit() {
        return hardLimit;
    }

    /**
     * Configured token counter, or {@code null} when using feed counts.
     */
    public TokenCounter tokenCounter() {
        return tokenCounter;
    }

    /**
     * Configured input format.
     */
    public StreamFormat format() {
        return format;
    }

    /**
     * Current number of buffered characters.
     */
    public int bufferedChars() {
        return engine.bufferedChars();
    }

    /**
     * Seconds until the next time-driven emission, or {@code null}.
     */
    public Double nextTimeout() {
        return engine.nextTimeout();
    }

    /**
     * Reset buffered text and parser state.
     */
    public void reset() {
        if (state == StreamState.CLOSED) {
            throw new StreamClosedException("a closed stream cannot be reset");
        }
        engine.reset();
        state = StreamState.EMPTY;
    }

    /**
     * Release the stream permanently.
     *
     * <p>Closing is deliberately not flushing; callers that need trailing text
     * must call {@code flush()} while the stream is still usable.
     */
    public void close() {
        engine.reset();
        state = StreamState.CLOSED;
    }

    /**
     * Feed a chunk and return the segments that became emittable.
     */
    public List<String> feed(String chunk) {
        return doFeed(chunk);
    }

    /**
     * Flush remaining text and return the trailing segments.
     */
    public List<String> flush() {
        return doFlush();
    }

    /**
     * Emit buffered text when a configured timer elapsed.
     */
    public List<String> flushDue() {
        return doFlushDue();
    }

    /**
     * Feed a chunk and return the segments that became emittable.
     */
    private List<String> doFeed(String chunk) {
        validateChunk(chunk);
        ensureUsable();
        try {
            List<String> outputs = engine.feed(chunk);
            syncState();
            return outputs;
        } catch (RuntimeException error) {
            markError();
            throw error;
        }
    }

    /**
     * Flush remaining text.
     */
    protected List<String> doFlush() {
        ensureUsable();
        try {
            List<String> outputs = engine.flush();
            syncState();
            return outputs;
        } catch (RuntimeException error) {
            markError();
            throw error;
        }
    }

    /**
     * Emit buffered text when a configured timer elapsed.
     */
    protected List<String> doFlushDue() {
        ensureUsable();
        try {
            List<String> outputs = engine.flushDue();
            syncState();
            return outputs;
        } catch (RuntimeException error) {
            markError();
            throw error;
        }
    }

    private void ensureUsable() {
        if (state == StreamState.CLOSED) {
            throw new StreamClosedException("stream is closed; create a new instance");
        }
        if (state == StreamState.ERROR) {
            throw new StreamErrorStateException(
                    "stream is in an error state; call reset() or close()");
        }
    }

    private static void validateChunk(String chunk) {
        if (chunk == null) {
            throw new IllegalArgumentException("feed() only accepts non-null strings");
        }
    }

    private void syncState() {
        state = engine.bufferedChars() > 0 ? StreamState.BUFFERING : StreamState.EMPTY;
    }

    private void markError() {
        // Once user code raises, buffered text may be partially processed and
        // must not be reused without an explicit reset.
        state = StreamState.ERROR;
    }

    private static int validateHardLimit(int hardLimit) {
        if (hardLimit <= 0) {
            throw new IllegalArgumentException("hardLimit must be a positive integer");
        }
        return hardLimit;
    }
}
