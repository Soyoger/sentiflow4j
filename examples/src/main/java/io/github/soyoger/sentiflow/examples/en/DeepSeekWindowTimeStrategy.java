package io.github.soyoger.sentiflow.examples.en;

import com.openai.client.OpenAIClient;
import io.github.soyoger.sentiflow.examples.DeepSeekSupport;
import io.github.soyoger.sentiflow.strategies.Presets;
import io.github.soyoger.sentiflow.strategies.Window;
import io.github.soyoger.sentiflow.strategies.WindowStrategy;
import io.github.soyoger.sentiflow.streams.SentenceStream;

/**
 * Minimal DeepSeek example: request the model, emit thresholded output with {@code window_time}.
 *
 * <p>{@code window_time} ignores punctuation and cuts once the buffer is 100 ms old, so the
 * segment length follows the producer's pace. The second pass derives a 20 ms window.
 *
 * <p>Run it from the repository root with:
 *
 * <pre>
 * $env:SENTIFLOW_EXAMPLES_DEEPSEEK_API_KEY = "sk-..."
 * mvn install -DskipTests
 * mvn -pl examples exec:java -Dexec.mainClass=io.github.soyoger.sentiflow.examples.en.DeepSeekWindowTimeStrategy
 * </pre>
 */
public final class DeepSeekWindowTimeStrategy {

    private static final String PROMPT = "Describe Hangzhou in three sentences.";

    private DeepSeekWindowTimeStrategy() {
    }

    public static void main(String[] args) {
        OpenAIClient client = DeepSeekSupport.client();

        // 1. Threshold output: window_time ignores punctuation and emits after 100 ms.
        SentenceStream stream = new SentenceStream("window_time");
        DeepSeekSupport.emit(DeepSeekSupport.request(client, PROMPT), stream);

        // 2. Trailing output: flush() releases the rest that never reached the threshold.
        DeepSeekSupport.drain(stream);

        // 3. Custom window: derive from the preset and set maxWait to 20 ms.
        WindowStrategy custom = Presets.WINDOW_TIME.toBuilder()
                .window(Window.maxWait(0.02))
                .build();
        SentenceStream customStream = new SentenceStream(custom);
        DeepSeekSupport.emit(DeepSeekSupport.request(client, PROMPT), customStream);

        // 4. Trailing output: flush() releases the rest that never reached 20 ms.
        DeepSeekSupport.drain(customStream);
    }
}
