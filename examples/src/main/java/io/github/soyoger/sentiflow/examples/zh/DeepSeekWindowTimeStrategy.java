package io.github.soyoger.sentiflow.examples.zh;

import com.openai.client.OpenAIClient;
import io.github.soyoger.sentiflow.examples.DeepSeekSupport;
import io.github.soyoger.sentiflow.strategies.Presets;
import io.github.soyoger.sentiflow.strategies.Window;
import io.github.soyoger.sentiflow.strategies.WindowStrategy;
import io.github.soyoger.sentiflow.streams.SentenceStream;

/**
 * 最小 DeepSeek 示例：请求大模型，用 {@code window_time} 按阈值输出。
 *
 * <p>{@code window_time} 不看标点，缓冲区攒满 100 毫秒就直接切，因此每段长度跟着上游的节奏走。
 * 第二轮从预设派生一个 20 毫秒的窗口。
 *
 * <p>在仓库根目录运行：
 *
 * <pre>
 * $env:SENTIFLOW_EXAMPLES_DEEPSEEK_API_KEY = "sk-..."
 * mvn install -DskipTests
 * mvn -pl examples exec:java -Dexec.mainClass=io.github.soyoger.sentiflow.examples.zh.DeepSeekWindowTimeStrategy
 * </pre>
 */
public final class DeepSeekWindowTimeStrategy {

    private static final String PROMPT = "用三句话介绍杭州。";

    private DeepSeekWindowTimeStrategy() {
    }

    public static void main(String[] args) {
        OpenAIClient client = DeepSeekSupport.client();

        // 1. 阈值输出：window_time 不看标点，缓冲区攒满 100 毫秒就切。
        SentenceStream stream = new SentenceStream("window_time");
        DeepSeekSupport.emit(DeepSeekSupport.request(client, PROMPT), stream);

        // 2. 尾部输出：flush() 放出没达到阈值的剩余文本。
        DeepSeekSupport.drain(stream);

        // 3. 自定义窗口：从预设派生，把 maxWait 改为 20 毫秒。
        WindowStrategy custom = Presets.WINDOW_TIME.toBuilder()
                .window(Window.maxWait(0.02))
                .build();
        SentenceStream customStream = new SentenceStream(custom);
        DeepSeekSupport.emit(DeepSeekSupport.request(client, PROMPT), customStream);

        // 4. 尾部输出：flush() 放出没攒满 20 毫秒的剩余文本。
        DeepSeekSupport.drain(customStream);
    }
}
