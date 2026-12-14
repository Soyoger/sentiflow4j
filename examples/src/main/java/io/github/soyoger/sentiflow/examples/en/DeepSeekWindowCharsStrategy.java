package io.github.soyoger.sentiflow.examples.en;

import com.openai.client.OpenAIClient;
import io.github.soyoger.sentiflow.examples.DeepSeekSupport;
import io.github.soyoger.sentiflow.strategies.Presets;
import io.github.soyoger.sentiflow.strategies.Window;
import io.github.soyoger.sentiflow.strategies.WindowStrategy;
import io.github.soyoger.sentiflow.streams.SentenceStream;

/**
 * Minimal DeepSeek example: request the model, emit thresholded output with {@code window_chars}.
 *
 * <p>{@code window_chars} ignores punctuation and cuts directly at 30 characters, so words
 * and numbers may be split. The second pass derives a 20-character window from the preset.
 *
 * <p>Run it from the repository root with:
 *
 * <pre>
 * $env:SENTIFLOW_EXAMPLES_DEEPSEEK_API_KEY = "sk-..."
 * mvn install -DskipTests
 * mvn -pl examples exec:java -Dexec.mainClass=io.github.soyoger.sentiflow.examples.en.DeepSeekWindowCharsStrategy
 * </pre>
 */
public final class DeepSeekWindowCharsStrategy {

    private static final String PROMPT = "Describe Hangzhou in three sentences.";

    private DeepSeekWindowCharsStrategy() {
    }

    public static void main(String[] args) {
        OpenAIClient client = DeepSeekSupport.client();

        // 1. Threshold output: window_chars ignores punctuation and emits at 30 characters.
        SentenceStream stream = new SentenceStream("window_chars");
        DeepSeekSupport.emit(DeepSeekSupport.request(client, PROMPT), stream);

        // 2. Trailing output: flush() releases the rest that never reached the threshold.
        DeepSeekSupport.drain(stream);

        // 3. Custom length: derive from the preset and cut at 20 characters.
        WindowStrategy custom = Presets.WINDOW_CHARS.toBuilder()
                .window(Window.chars(20))
                .build();
        SentenceStream customStream = new SentenceStream(custom);
        DeepSeekSupport.emit(DeepSeekSupport.request(client, PROMPT), customStream);

        // 4. Trailing output: flush() releases the rest that never reached 20 characters.
        DeepSeekSupport.drain(customStream);
    }
}
