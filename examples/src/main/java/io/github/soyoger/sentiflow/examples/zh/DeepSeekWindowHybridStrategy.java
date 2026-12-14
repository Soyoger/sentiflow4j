package io.github.soyoger.sentiflow.examples.zh;

import com.openai.client.OpenAIClient;
import io.github.soyoger.sentiflow.examples.DeepSeekSupport;
import io.github.soyoger.sentiflow.enums.WindowMode;
import io.github.soyoger.sentiflow.strategies.Presets;
import io.github.soyoger.sentiflow.strategies.Window;
import io.github.soyoger.sentiflow.strategies.WindowStrategy;
import io.github.soyoger.sentiflow.streams.SentenceStream;

/**
 * 最小 DeepSeek 示例：请求大模型，用 {@code window_hybrid} 按阈值输出。
 *
 * <p>{@code window_hybrid} 不看标点，哪个维度先触发就按哪个切
 * （30 字符、20 个 token 或缓冲区攒满 1 秒）。第二轮从预设派生一个更紧的窗口：
 * 20 字符、10 个 token、20 毫秒。
 *
 * <p>在仓库根目录运行：
 *
 * <pre>
 * $env:SENTIFLOW_EXAMPLES_DEEPSEEK_API_KEY = "sk-..."
 * mvn install -DskipTests
 * mvn -pl examples exec:java -Dexec.mainClass=io.github.soyoger.sentiflow.examples.zh.DeepSeekWindowHybridStrategy
 * </pre>
 */
public final class DeepSeekWindowHybridStrategy {

    private static final String PROMPT = "用三句话介绍杭州。";

    private DeepSeekWindowHybridStrategy() {
    }

    public static void main(String[] args) {
        OpenAIClient client = DeepSeekSupport.client();

        // 1. 阈值输出：window_hybrid 不看标点，哪个维度先触发就按哪个切。
        SentenceStream stream = new SentenceStream("window_hybrid");
        DeepSeekSupport.emit(DeepSeekSupport.request(client, PROMPT), stream);

        // 2. 尾部输出：flush() 放出没达到阈值的剩余文本。
        DeepSeekSupport.drain(stream);

        // 3. 自定义阈值：从预设派生，改为 20 字符、10 个 token、20 毫秒。
        WindowStrategy custom = Presets.WINDOW_HYBRID.toBuilder()
                .window(new Window(20, 10, 0.02, null, WindowMode.ANY))
                .build();
        SentenceStream customStream = new SentenceStream(custom);
        DeepSeekSupport.emit(DeepSeekSupport.request(client, PROMPT), customStream);

        // 4. 尾部输出：flush() 放出没有任何维度触发的剩余文本。
        DeepSeekSupport.drain(customStream);
    }
}
