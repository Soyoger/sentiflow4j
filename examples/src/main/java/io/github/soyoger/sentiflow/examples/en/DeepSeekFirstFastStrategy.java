package io.github.soyoger.sentiflow.examples.en;

import com.openai.client.OpenAIClient;
import io.github.soyoger.sentiflow.examples.DeepSeekSupport;
import io.github.soyoger.sentiflow.streams.SentenceStream;

/**
 * Minimal DeepSeek example: request the model, emit sentences with the {@code first_fast} preset.
 *
 * <p>{@code first_fast} keeps rich punctuation for the first sentence so output starts
 * early, then accepts sentence-final marks only so later segments stay semantically whole.
 *
 * <p>Run it from the repository root with:
 *
 * <pre>
 * $env:SENTIFLOW_EXAMPLES_DEEPSEEK_API_KEY = "sk-..."
 * mvn install -DskipTests
 * mvn -pl examples exec:java -Dexec.mainClass=io.github.soyoger.sentiflow.examples.en.DeepSeekFirstFastStrategy
 * </pre>
 */
public final class DeepSeekFirstFastStrategy {

    private static final String PROMPT = "Describe Hangzhou in three sentences.";

    private DeepSeekFirstFastStrategy() {
    }

    public static void main(String[] args) {
        OpenAIClient client = DeepSeekSupport.client();

        // 1. Streaming returns token fragments, not sentences.
        // 2. first_fast cuts the opening early, later segments on sentence-final marks.
        SentenceStream stream = new SentenceStream("first_fast");
        DeepSeekSupport.emit(DeepSeekSupport.request(client, PROMPT), stream);

        // 3. flush() releases the fragment that never reached punctuation.
        DeepSeekSupport.drain(stream);
    }
}
