package io.github.soyoger.sentiflow;

import io.github.soyoger.sentiflow.engine.StreamingSplitEngine;
import io.github.soyoger.sentiflow.enums.*;
import io.github.soyoger.sentiflow.errors.SentiFlowException;
import io.github.soyoger.sentiflow.formats.*;
import io.github.soyoger.sentiflow.languages.LanguageProfile;
import io.github.soyoger.sentiflow.languages.LanguageRegistry;
import io.github.soyoger.sentiflow.languages.Languages;
import io.github.soyoger.sentiflow.strategies.*;
import io.github.soyoger.sentiflow.streams.BaseStream;
import io.github.soyoger.sentiflow.streams.MarkdownStream;
import io.github.soyoger.sentiflow.streams.SentenceStream;
import io.github.soyoger.sentiflow.streams.Sentences;

/**
 * Entry point that re-exports the public surface of the library.
 *
 * <p>Prefer the specific classes for production code; this class exists so a
 * single import reaches every documented type.
 */
public final class SentiFlows {

    /**
     * Released version, kept in sync with the Maven artifact version.
     */
    public static final String VERSION = "1.0.0";

    private SentiFlows() {
    }

    // ----- factories -------------------------------------------------------

    /**
     * Create a blocking plain-text stream.
     */
    public static SentenceStream sentenceStream() {
        return new SentenceStream();
    }

    /**
     * Create a blocking plain-text stream for a preset name.
     */
    public static SentenceStream sentenceStream(String strategy) {
        return new SentenceStream(strategy);
    }

    /**
     * Create a blocking Markdown stream.
     */
    public static MarkdownStream markdownStream() {
        return new MarkdownStream();
    }

    /**
     * Create a blocking Markdown stream for a preset name.
     */
    public static MarkdownStream markdownStream(String strategy) {
        return new MarkdownStream(strategy);
    }

    /**
     * Wrap an iterable of chunks into a lazy sentence stream.
     */
    public static java.util.stream.Stream<String> sentences(Iterable<String> chunks) {
        return Sentences.of(chunks);
    }

    /**
     * Wrap an iterable of chunks with an explicit format.
     */
    public static java.util.stream.Stream<String> sentences(
            Iterable<String> chunks, StreamFormat format) {
        return Sentences.of(chunks, format);
    }

    /**
     * Create a fully configured stream for a format.
     */
    public static BaseStream stream(
            StreamFormat format,
            StrategyRef strategy,
            StreamMode mode,
            int hardLimit) {
        return Sentences.create(format, strategy, mode, hardLimit, null);
    }

    /**
     * Create a standalone engine for embedding in an existing pipeline.
     */
    public static StreamingSplitEngine engine(StrategyRef strategy) {
        return engine(strategy, StreamFormat.PLAIN);
    }

    /**
     * Create a standalone engine for a format.
     */
    public static StreamingSplitEngine engine(StrategyRef strategy, StreamFormat format) {
        return engine(strategy, format, StreamMode.SENTENCE, 4096);
    }

    /**
     * Create a fully configured standalone engine.
     */
    public static StreamingSplitEngine engine(
            StrategyRef strategy, StreamFormat format, StreamMode mode, int hardLimit) {
        return StreamingSplitEngine
                .builder(StrategyResolver.resolve(strategy), Formats.create(format))
                .mode(mode)
                .hardLimit(hardLimit)
                .markdown(format == StreamFormat.MARKDOWN)
                .build();
    }

    // ----- presets and registries ------------------------------------------

    /**
     * Resolve a preset name or strategy object to concrete rules.
     */
    public static StrategyRules resolve(String name) {
        return StrategyResolver.resolve(name);
    }

    /**
     * Resolve a strategy reference to concrete rules.
     */
    public static StrategyRules resolve(StrategyRef strategy) {
        return StrategyResolver.resolve(strategy);
    }

    /**
     * The {@code default} preset.
     */
    public static Strategy defaultStrategy() {
        return Presets.DEFAULT;
    }

    /**
     * The {@code standard_markdown} preset.
     */
    public static Strategy standardMarkdownStrategy() {
        return Presets.STANDARD_MARKDOWN;
    }

    /**
     * The {@code tts} preset.
     */
    public static Strategy ttsStrategy() {
        return Presets.TTS;
    }

    /**
     * Built-in preset names in declaration order.
     */
    public static java.util.List<String> strategyNames() {
        return Presets.names();
    }

    /**
     * Shared language registry that already holds {@code en} and {@code zh}.
     */
    public static LanguageRegistry languages() {
        return Languages.registry();
    }

    /**
     * Shared format registry that already holds plain and Markdown parsers.
     */
    public static FormatRegistry formats() {
        return Formats.registry();
    }

    // ----- re-exported types ----------------------------------------------

    /**
     * Marker for the documented public surface.
     */
    public static java.util.List<Class<?>> publicTypes() {
        return java.util.List.of(
                AsyncStreamsType(),
                BaseStream.class,
                FormatParser.class,
                FormatRegistry.class,
                LanguageProfile.class,
                LanguageRegistry.class,
                MarkdownStream.class,
                PlainFormatParser.class,
                SentenceStream.class,
                SentiFlowException.class,
                Span.class,
                StreamFormat.class,
                StreamingSplitEngine.class,
                StreamMode.class,
                StreamState.class,
                Strategy.class,
                StrategyRef.class,
                Timing.class,
                Window.class,
                WindowCut.class,
                WindowMode.class,
                WindowStrategy.class);
    }

    private static Class<?> AsyncStreamsType() {
        return io.github.soyoger.sentiflow.streams.AsyncStreams.AsyncSentenceStream.class;
    }
}
