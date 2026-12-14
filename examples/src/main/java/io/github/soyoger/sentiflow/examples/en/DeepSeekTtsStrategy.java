package io.github.soyoger.sentiflow.examples.en;

import com.openai.client.OpenAIClient;
import io.github.soyoger.sentiflow.examples.DeepSeekSupport;
import io.github.soyoger.sentiflow.streams.SentenceStream;

/**
 * Minimal DeepSeek example: request the model, emit sentences with the {@code tts} preset.
 *
 * <p>{@code tts} is {@code first_fast_capped} with eager timing and a 0.5-second idle
 * timeout, so speech starts without waiting for confirmation and stalled text still lands.
 *
 * <p>Run it from the repository root with:
 *
 * <pre>
 * $env:SENTIFLOW_EXAMPLES_DEEPSEEK_API_KEY = "sk-..."
 * mvn install -DskipTests
 * mvn -pl examples exec:java -Dexec.mainClass=io.github.soyoger.sentiflow.examples.en.DeepSeekTtsStrategy
 * </pre>
 */
public final class DeepSeekTtsStrategy {

    private static final String PROMPT = "Describe Hangzhou in three sentences.";

    private DeepSeekTtsStrategy() {
    }

    public static void main(String[] args) {
        OpenAIClient client = DeepSeekSupport.client();

        // 1. Streaming returns token fragments, not sentences.
        // 2. tts emits eagerly and releases text after 0.5 s without input.
        SentenceStream stream = new SentenceStream("tts");
        DeepSeekSupport.emit(DeepSeekSupport.request(client, PROMPT), stream);

        // 3. flush() releases the fragment that never reached punctuation.
        DeepSeekSupport.drain(stream);
    }
}
