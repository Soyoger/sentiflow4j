package io.github.soyoger.sentiflow.examples.en;

import com.openai.client.OpenAIClient;
import io.github.soyoger.sentiflow.examples.DeepSeekSupport;
import io.github.soyoger.sentiflow.streams.MarkdownStream;

/**
 * Minimal DeepSeek example: request the model, emit sentences with the {@code standard_markdown} preset.
 *
 * <p>{@code standard_markdown} strips Markdown syntax, merges list markers, and exempts
 * English abbreviations. Markdown stripping only applies on a Markdown stream, so this
 * example uses {@link MarkdownStream} rather than a plain sentence stream.
 *
 * <p>Run it from the repository root with:
 *
 * <pre>
 * $env:SENTIFLOW_EXAMPLES_DEEPSEEK_API_KEY = "sk-..."
 * mvn install -DskipTests
 * mvn -pl examples exec:java -Dexec.mainClass=io.github.soyoger.sentiflow.examples.en.DeepSeekStandardMarkdownStrategy
 * </pre>
 */
public final class DeepSeekStandardMarkdownStrategy {

    private static final String PROMPT = "Using Markdown, under 300 words, describe Hangzhou.";

    private DeepSeekStandardMarkdownStrategy() {
    }

    public static void main(String[] args) {
        OpenAIClient client = DeepSeekSupport.client();

        // 1. Streaming returns token fragments, not sentences.
        // 2. standard_markdown strips Markdown and exempts abbreviations.
        MarkdownStream stream = new MarkdownStream("standard_markdown");
        DeepSeekSupport.emit(DeepSeekSupport.request(client, PROMPT), stream);

        // 3. flush() releases the fragment that never reached punctuation.
        DeepSeekSupport.drain(stream);
    }
}
