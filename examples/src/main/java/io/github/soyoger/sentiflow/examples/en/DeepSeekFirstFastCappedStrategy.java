package io.github.soyoger.sentiflow.examples.en;

import com.openai.client.OpenAIClient;
import io.github.soyoger.sentiflow.examples.DeepSeekSupport;
import io.github.soyoger.sentiflow.streams.SentenceStream;

/**
 * Minimal DeepSeek example: request the model, emit sentences with the {@code first_fast_capped} preset.
 *
 * <p>{@code first_fast_capped} adds a 4-character opening floor and a 30-character cap on
 * later segments, so long unpunctuated text stays bounded for subtitles and speech.
 *
 * <p>Run it from the repository root with:
 *
 * <pre>
 * $env:SENTIFLOW_EXAMPLES_DEEPSEEK_API_KEY = "sk-..."
 * mvn install -DskipTests
 * mvn -pl examples exec:java -Dexec.mainClass=io.github.soyoger.sentiflow.examples.en.DeepSeekFirstFastCappedStrategy
 * </pre>
 */
public final class DeepSeekFirstFastCappedStrategy {

    private static final String PROMPT = "Describe Hangzhou in three sentences.";

    private DeepSeekFirstFastCappedStrategy() {
    }

    public static void main(String[] args) {
        OpenAIClient client = DeepSeekSupport.client();

        // 1. Streaming returns token fragments, not sentences.
        // 2. first_fast_capped needs 4 chars before the first cut and caps later segments at 30.
        SentenceStream stream = new SentenceStream("first_fast_capped");
        DeepSeekSupport.emit(DeepSeekSupport.request(client, PROMPT), stream);

        // 3. flush() releases the fragment that never reached punctuation.
        DeepSeekSupport.drain(stream);
    }
}
