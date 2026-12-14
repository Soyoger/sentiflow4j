package io.github.soyoger.sentiflow.examples.zh;

import com.openai.client.OpenAIClient;
import io.github.soyoger.sentiflow.examples.DeepSeekSupport;
import io.github.soyoger.sentiflow.strategies.Presets;
import io.github.soyoger.sentiflow.strategies.Window;
import io.github.soyoger.sentiflow.strategies.WindowStrategy;
import io.github.soyoger.sentiflow.streams.SentenceStream;

/**
 * 最小 DeepSeek 示例：请求大模型，用 {@code window_chars} 按阈值输出。
 *
 * <p>{@code window_chars} 不看标点，满 30 字符直接切，因此单词和数字可能被切开。
 * 第二轮从预设派生一个 20 字符的窗口。
 *
 * <p>在仓库根目录运行：
 *
 * <pre>
 * $env:SENTIFLOW_EXAMPLES_DEEPSEEK_API_KEY = "sk-..."
 * mvn install -DskipTests
 * mvn -pl examples exec:java -Dexec.mainClass=io.github.soyoger.sentiflow.examples.zh.DeepSeekWindowCharsStrategy
 * </pre>
 */
public final class DeepSeekWindowCharsStrategy {

    private static final String PROMPT = "用三句话介绍杭州。";

    private DeepSeekWindowCharsStrategy() {
    }

    public static void main(String[] args) {
        OpenAIClient client = DeepSeekSupport.client();

        // 1. 阈值输出：window_chars 不看标点，满 30 字符就切。
        SentenceStream stream = new SentenceStream("window_chars");
        DeepSeekSupport.emit(DeepSeekSupport.request(client, PROMPT), stream);

        // 2. 尾部输出：flush() 放出没达到阈值的剩余文本。
        DeepSeekSupport.drain(stream);

        // 3. 自定义长度：从预设派生，改为满 20 字符切。
        WindowStrategy custom = Presets.WINDOW_CHARS.toBuilder()
                .window(Window.chars(20))
                .build();
        SentenceStream customStream = new SentenceStream(custom);
        DeepSeekSupport.emit(DeepSeekSupport.request(client, PROMPT), customStream);

        // 4. 尾部输出：flush() 放出没达到 20 字符的剩余文本。
        DeepSeekSupport.drain(customStream);
    }
}
