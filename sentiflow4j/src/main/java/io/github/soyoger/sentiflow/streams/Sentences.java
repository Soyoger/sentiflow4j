package io.github.soyoger.sentiflow.streams;

import io.github.soyoger.sentiflow.engine.TokenCounter;
import io.github.soyoger.sentiflow.enums.StreamFormat;
import io.github.soyoger.sentiflow.enums.StreamMode;
import io.github.soyoger.sentiflow.strategies.StrategyRef;

import java.util.*;
import java.util.stream.Stream;
import java.util.stream.StreamSupport;

/**
 * Pull-mode helpers that turn chunk iterators into sentence streams.
 */
public final class Sentences {

    private Sentences() {
    }

    /**
     * Wrap a chunk iterator, emitting complete segments and always closing the
     * underlying stream.
     */
    public static Stream<String> of(Iterable<String> chunks) {
        return of(chunks, StreamFormat.PLAIN, null, StreamMode.SENTENCE, 4096, null);
    }

    /**
     * Wrap a chunk iterator with an explicit format.
     */
    public static Stream<String> of(Iterable<String> chunks, StreamFormat format) {
        return of(chunks, format, null, StreamMode.SENTENCE, 4096, null);
    }

    /**
     * Wrap a chunk iterator with full configuration.
     */
    public static Stream<String> of(
            Iterable<String> chunks,
            StreamFormat format,
            StrategyRef strategy,
            StreamMode mode,
            int hardLimit,
            TokenCounter tokenCounter) {
        BaseStream stream = create(format, strategy, mode, hardLimit, tokenCounter);
        Iterator<String> upstream = chunks.iterator();
        Iterator<String> sentences = new Iterator<>() {

            private Iterator<String> pending = Collections.emptyIterator();
            private boolean finished;

            @Override
            public boolean hasNext() {
                while (!pending.hasNext() && !finished) {
                    if (upstream.hasNext()) {
                        pending = stream.feed(upstream.next()).iterator();
                    } else {
                        pending = stream.flush().iterator();
                        finished = true;
                    }
                }
                return pending.hasNext();
            }

            @Override
            public String next() {
                if (!hasNext()) {
                    throw new NoSuchElementException();
                }
                return pending.next();
            }
        };

        Spliterator<String> spliterator = Spliterators.spliteratorUnknownSize(
                sentences, Spliterator.ORDERED | Spliterator.NONNULL);
        return StreamSupport.stream(spliterator, false).onClose(stream::close);
    }

    /**
     * Create the right facade for a format.
     */
    public static BaseStream create(
            StreamFormat format,
            StrategyRef strategy,
            StreamMode mode,
            int hardLimit,
            TokenCounter tokenCounter) {
        StreamFormat resolvedFormat = format == null ? StreamFormat.PLAIN : format;
        StrategyRef resolvedStrategy = strategy != null
                ? strategy
                : StrategyRef.named(defaultStrategy(resolvedFormat));
        if (resolvedFormat == StreamFormat.MARKDOWN) {
            return new MarkdownStream(resolvedStrategy, mode, hardLimit, tokenCounter);
        }
        return new SentenceStream(resolvedStrategy, mode, hardLimit, tokenCounter);
    }

    private static String defaultStrategy(StreamFormat format) {
        return format == StreamFormat.MARKDOWN
                ? MarkdownStream.DEFAULT_STRATEGY
                : SentenceStream.DEFAULT_STRATEGY;
    }
}
