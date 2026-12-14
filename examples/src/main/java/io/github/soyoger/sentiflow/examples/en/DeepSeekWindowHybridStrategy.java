package io.github.soyoger.sentiflow.examples.en;

import com.openai.client.OpenAIClient;
import io.github.soyoger.sentiflow.examples.DeepSeekSupport;
import io.github.soyoger.sentiflow.enums.WindowMode;
import io.github.soyoger.sentiflow.strategies.Presets;
import io.github.soyoger.sentiflow.strategies.Window;
import io.github.soyoger.sentiflow.strategies.WindowStrategy;
import io.github.soyoger.sentiflow.streams.SentenceStream;

/**
 * Minimal DeepSeek example: request the model, emit thresholded output with {@code window_hybrid}.
 *
 * <p>{@code window_hybrid} ignores punctuation and uses the first dimension that triggers
 * (30 characters, 20 tokens, or 1 second of buffering). The second pass derives a tighter
 * window of 20 characters, 10 tokens, and 20 ms.
 *
 * <p>Run it from the repository root with:
 *
 * <pre>
 * $env:SENTIFLOW_EXAMPLES_DEEPSEEK_API_KEY = "sk-..."
 * mvn install -DskipTests
 * mvn -pl examples exec:java -Dexec.mainClass=io.github.soyoger.sentiflow.examples.en.DeepSeekWindowHybridStrategy
 * </pre>
 */
public final class DeepSeekWindowHybridStrategy {

    private static final String PROMPT = "Describe Hangzhou in three sentences.";

    private DeepSeekWindowHybridStrategy() {
    }

    public static void main(String[] args) {
        OpenAIClient client = DeepSeekSupport.client();

        // 1. Threshold output: window_hybrid ignores punctuation and uses the first trigger.
        SentenceStream stream = new SentenceStream("window_hybrid");
        DeepSeekSupport.emit(DeepSeekSupport.request(client, PROMPT), stream);

        // 2. Trailing output: flush() releases the rest that never reached the threshold.
        DeepSeekSupport.drain(stream);

        // 3. Custom thresholds: derive from the preset and set 20 chars, 10 tokens, 20 ms.
        WindowStrategy custom = Presets.WINDOW_HYBRID.toBuilder()
                .window(new Window(20, 10, 0.02, null, WindowMode.ANY))
                .build();
        SentenceStream customStream = new SentenceStream(custom);
        DeepSeekSupport.emit(DeepSeekSupport.request(client, PROMPT), customStream);

        // 4. Trailing output: flush() releases the rest that no dimension triggered.
        DeepSeekSupport.drain(customStream);
    }
}
