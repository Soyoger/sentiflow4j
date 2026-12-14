package io.github.soyoger.sentiflow.examples.en;

import com.openai.client.OpenAIClient;
import io.github.soyoger.sentiflow.examples.DeepSeekSupport;
import io.github.soyoger.sentiflow.streams.SentenceStream;

/**
 * Minimal DeepSeek example: request the model, emit sentences with the {@code default} preset.
 *
 * <p>{@code default} cuts on Chinese and English punctuation only, so segment length
 * follows the text instead of a fixed cap.
 *
 * <p>Run it from the repository root with:
 *
 * <pre>
 * $env:SENTIFLOW_EXAMPLES_DEEPSEEK_API_KEY = "sk-..."
 * mvn install -DskipTests   # the examples module resolves the library from the local repository
 * mvn -pl examples exec:java -Dexec.mainClass=io.github.soyoger.sentiflow.examples.en.DeepSeekDefaultStrategy
 * </pre>
 */
public final class DeepSeekDefaultStrategy {

    private static final String PROMPT = "Describe Hangzhou in three sentences.";

    private DeepSeekDefaultStrategy() {
    }

    public static void main(String[] args) {
        OpenAIClient client = DeepSeekSupport.client();

        // 1. Streaming returns token fragments, not sentences.
        // 2. default emits once punctuation confirms a boundary.
        SentenceStream stream = new SentenceStream("default");
        DeepSeekSupport.emit(DeepSeekSupport.request(client, PROMPT), stream);

        // 3. flush() releases the fragment that never reached punctuation.
        DeepSeekSupport.drain(stream);
    }
}
