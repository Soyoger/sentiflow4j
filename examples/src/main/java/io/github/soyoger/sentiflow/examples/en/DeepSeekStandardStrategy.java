package io.github.soyoger.sentiflow.examples.en;

import com.openai.client.OpenAIClient;
import io.github.soyoger.sentiflow.examples.DeepSeekSupport;
import io.github.soyoger.sentiflow.streams.SentenceStream;

/**
 * Minimal DeepSeek example: request the model, emit sentences with the {@code standard} preset.
 *
 * <p>{@code standard} adds multilingual sentence marks on top of {@code default}, so
 * scripts without a built-in language profile can still reach a boundary.
 *
 * <p>Run it from the repository root with:
 *
 * <pre>
 * $env:SENTIFLOW_EXAMPLES_DEEPSEEK_API_KEY = "sk-..."
 * mvn install -DskipTests
 * mvn -pl examples exec:java -Dexec.mainClass=io.github.soyoger.sentiflow.examples.en.DeepSeekStandardStrategy
 * </pre>
 */
public final class DeepSeekStandardStrategy {

    private static final String PROMPT = "Describe Hangzhou in three sentences.";

    private DeepSeekStandardStrategy() {
    }

    public static void main(String[] args) {
        OpenAIClient client = DeepSeekSupport.client();

        // 1. Streaming returns token fragments, not sentences.
        // 2. standard adds multilingual sentence marks to the default set.
        SentenceStream stream = new SentenceStream("standard");
        DeepSeekSupport.emit(DeepSeekSupport.request(client, PROMPT), stream);

        // 3. flush() releases the fragment that never reached punctuation.
        DeepSeekSupport.drain(stream);
    }
}
