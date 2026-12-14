package io.github.soyoger.sentiflow.examples.zh;

import com.openai.client.OpenAIClient;
import io.github.soyoger.sentiflow.examples.DeepSeekSupport;
import io.github.soyoger.sentiflow.strategies.Presets;
import io.github.soyoger.sentiflow.strategies.Window;
import io.github.soyoger.sentiflow.strategies.WindowStrategy;
import io.github.soyoger.sentiflow.streams.SentenceStream;

/**
 * 最小 DeepSeek 示例：请求大模型，用 {@code window_tokens} 按阈值输出。
 *
 * <p>{@code window_tokens} 不看标点，满 20 个 token 直接切，因此单词和数字可能被切开。
 * 第二轮从预设派生一个 10 token 的窗口。
 *
 * <p>在仓库根目录运行：
 *
 * <pre>
 * $env:SENTIFLOW_EXAMPLES_DEEPSEEK_API_KEY = "sk-..."
 * mvn install -DskipTests
 * mvn -pl examples exec:java -Dexec.mainClass=io.github.soyoger.sentiflow.examples.zh.DeepSeekWindowTokensStrategy
 * </pre>
 */
public final class DeepSeekWindowTokensStrategy {

    private static final String PROMPT = "用三句话介绍杭州。";

    private DeepSeekWindowTokensStrategy() {
    }

    public static void main(String[] args) {
        OpenAIClient client = DeepSeekSupport.client();

        // 1. 阈值输出：window_tokens 不看标点，满 20 个 token 就切。
        SentenceStream stream = new SentenceStream("window_tokens");
        DeepSeekSupport.emit(DeepSeekSupport.request(client, PROMPT), stream);

        // 2. 尾部输出：flush() 放出没达到阈值的剩余文本。
        DeepSeekSupport.drain(stream);

        // 3. 自定义阈值：从预设派生，改为满 10 个 token 切。
        WindowStrategy custom = Presets.WINDOW_TOKENS.toBuilder()
                .window(Window.tokens(10))
                .build();
        SentenceStream customStream = new SentenceStream(custom);
        DeepSeekSupport.emit(DeepSeekSupport.request(client, PROMPT), customStream);

        // 4. 尾部输出：flush() 放出没达到 10 个 token 的剩余文本。
        DeepSeekSupport.drain(customStream);
    }
}
