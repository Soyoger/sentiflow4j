package io.github.soyoger.sentiflow.streams;

import io.github.soyoger.sentiflow.engine.TokenCounter;
import io.github.soyoger.sentiflow.enums.StreamMode;
import io.github.soyoger.sentiflow.strategies.StrategyRef;

import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;

/**
 * Non-blocking facades that delegate to the same engine as the blocking ones.
 *
 * <p>Both flavours therefore make identical split decisions; only the calling
 * convention differs. Work runs on the supplied executor, or on the caller
 * thread when {@link CompletableFuture#completedFuture} semantics are enough.
 */
public final class AsyncStreams {

    private AsyncStreams() {
    }

    /**
     * Asynchronous plain-text stream.
     */
    public static final class AsyncSentenceStream {

        private final SentenceStream delegate;
        private final Executor executor;

        public AsyncSentenceStream(Executor executor) {
            this(DEFAULT_STRATEGY, StreamMode.SENTENCE, 4096, null, executor);
        }

        public AsyncSentenceStream(String strategy, Executor executor) {
            this(strategy, StreamMode.SENTENCE, 4096, null, executor);
        }

        public AsyncSentenceStream(
                String strategy,
                StreamMode mode,
                int hardLimit,
                TokenCounter tokenCounter,
                Executor executor) {
            this(StrategyRef.named(strategy), mode, hardLimit, tokenCounter, executor);
        }

        public AsyncSentenceStream(
                StrategyRef strategy,
                StreamMode mode,
                int hardLimit,
                TokenCounter tokenCounter,
                Executor executor) {
            this.delegate = new SentenceStream(strategy, mode, hardLimit, tokenCounter);
            this.executor = executor;
        }

        /**
         * Feed a chunk without blocking the caller thread.
         */
        public CompletableFuture<List<String>> feed(String chunk) {
            return CompletableFuture.supplyAsync(() -> delegate.feed(chunk), executor);
        }

        /**
         * Flush remaining text without blocking the caller thread.
         */
        public CompletableFuture<List<String>> flush() {
            return CompletableFuture.supplyAsync(delegate::flush, executor);
        }

        /**
         * Emit buffered text when a configured timer elapsed.
         */
        public CompletableFuture<List<String>> flushDue() {
            return CompletableFuture.supplyAsync(delegate::flushDue, executor);
        }

        /**
         * Reset buffered text and parser state.
         */
        public CompletableFuture<Void> reset() {
            return CompletableFuture.runAsync(delegate::reset, executor);
        }

        /**
         * Release the stream permanently.
         */
        public CompletableFuture<Void> close() {
            return CompletableFuture.runAsync(delegate::close, executor);
        }

        /**
         * Buffered characters visible at call time.
         */
        public int bufferedChars() {
            return delegate.bufferedChars();
        }
    }

    /**
     * Asynchronous Markdown stream.
     */
    public static final class AsyncMarkdownStream {

        private final MarkdownStream delegate;
        private final Executor executor;

        public AsyncMarkdownStream(Executor executor) {
            this(MARKDOWN_STRATEGY, StreamMode.SENTENCE, 4096, null, executor);
        }

        public AsyncMarkdownStream(String strategy, Executor executor) {
            this(strategy, StreamMode.SENTENCE, 4096, null, executor);
        }

        public AsyncMarkdownStream(
                String strategy,
                StreamMode mode,
                int hardLimit,
                TokenCounter tokenCounter,
                Executor executor) {
            this(StrategyRef.named(strategy), mode, hardLimit, tokenCounter, executor);
        }

        public AsyncMarkdownStream(
                StrategyRef strategy,
                StreamMode mode,
                int hardLimit,
                TokenCounter tokenCounter,
                Executor executor) {
            this.delegate = new MarkdownStream(strategy, mode, hardLimit, tokenCounter);
            this.executor = executor;
        }

        /**
         * Feed a chunk without blocking the caller thread.
         */
        public CompletableFuture<List<String>> feed(String chunk) {
            return CompletableFuture.supplyAsync(() -> delegate.feed(chunk), executor);
        }

        /**
         * Flush remaining text without blocking the caller thread.
         */
        public CompletableFuture<List<String>> flush() {
            return CompletableFuture.supplyAsync(delegate::flush, executor);
        }

        /**
         * Emit buffered text when a configured timer elapsed.
         */
        public CompletableFuture<List<String>> flushDue() {
            return CompletableFuture.supplyAsync(delegate::flushDue, executor);
        }

        /**
         * Reset buffered text and parser state.
         */
        public CompletableFuture<Void> reset() {
            return CompletableFuture.runAsync(delegate::reset, executor);
        }

        /**
         * Release the stream permanently.
         */
        public CompletableFuture<Void> close() {
            return CompletableFuture.runAsync(delegate::close, executor);
        }

        /**
         * Buffered characters visible at call time.
         */
        public int bufferedChars() {
            return delegate.bufferedChars();
        }
    }

    static final String DEFAULT_STRATEGY = "default";
    static final String MARKDOWN_STRATEGY = "standard_markdown";
}
