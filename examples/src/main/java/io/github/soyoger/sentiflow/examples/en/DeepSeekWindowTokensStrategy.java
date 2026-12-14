package io.github.soyoger.sentiflow.examples.en;

import com.openai.client.OpenAIClient;
import io.github.soyoger.sentiflow.examples.DeepSeekSupport;
import io.github.soyoger.sentiflow.strategies.Presets;
import io.github.soyoger.sentiflow.strategies.Window;
import io.github.soyoger.sentiflow.strategies.WindowStrategy;
import io.github.soyoger.sentiflow.streams.SentenceStream;

/**
 * Minimal DeepSeek example: request the model, emit thresholded output with {@code window_tokens}.
 *
 * <p>{@code window_tokens} ignores punctuation and cuts directly at 20 tokens, so words
 * and numbers may be split. The second pass derives a 10-token window from the preset.
 *
 * <p>Run it from the repository root with:
 *
 * <pre>
 * $env:SENTIFLOW_EXAMPLES_DEEPSEEK_API_KEY = "sk-..."
 * mvn install -DskipTests
 * mvn -pl examples exec:java -Dexec.mainClass=io.github.soyoger.sentiflow.examples.en.DeepSeekWindowTokensStrategy
 * </pre>
 */
public final class DeepSeekWindowTokensStrategy {

    private static final String PROMPT = "Describe Hangzhou in three sentences.";

    private DeepSeekWindowTokensStrategy() {
    }

    public static void main(String[] args) {
        OpenAIClient client = DeepSeekSupport.client();

        // 1. Threshold output: window_tokens ignores punctuation and emits at 20 tokens.
        SentenceStream stream = new SentenceStream("window_tokens");
        DeepSeekSupport.emit(DeepSeekSupport.request(client, PROMPT), stream);

        // 2. Trailing output: flush() releases the rest that never reached the threshold.
        DeepSeekSupport.drain(stream);

        // 3. Custom threshold: derive from the preset and set the window to 10 tokens.
        WindowStrategy custom = Presets.WINDOW_TOKENS.toBuilder()
                .window(Window.tokens(10))
                .build();
        SentenceStream customStream = new SentenceStream(custom);
        DeepSeekSupport.emit(DeepSeekSupport.request(client, PROMPT), customStream);

        // 4. Trailing output: flush() releases the rest that never reached 10 tokens.
        DeepSeekSupport.drain(customStream);
    }
}
