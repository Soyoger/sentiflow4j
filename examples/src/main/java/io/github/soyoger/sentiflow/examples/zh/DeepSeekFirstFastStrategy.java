package io.github.soyoger.sentiflow.examples.zh;

import com.openai.client.OpenAIClient;
import io.github.soyoger.sentiflow.examples.DeepSeekSupport;
import io.github.soyoger.sentiflow.streams.SentenceStream;

/**
 * 最小 DeepSeek 示例：请求大模型，用 {@code first_fast} 策略按句输出。
 *
 * <p>{@code first_fast} 首句保留丰富标点以便尽早出声，后续段只认句末标点，保持语义完整。
 *
 * <p>在仓库根目录运行：
 *
 * <pre>
 * $env:SENTIFLOW_EXAMPLES_DEEPSEEK_API_KEY = "sk-..."
 * mvn install -DskipTests
 * mvn -pl examples exec:java -Dexec.mainClass=io.github.soyoger.sentiflow.examples.zh.DeepSeekFirstFastStrategy
 * </pre>
 */
public final class DeepSeekFirstFastStrategy {

    private static final String PROMPT = "用三句话介绍杭州。";

    private DeepSeekFirstFastStrategy() {
    }

    public static void main(String[] args) {
        OpenAIClient client = DeepSeekSupport.client();

        // 1. 请求大模型：流式返回的是 token 片段，不是句子。
        // 2. first_fast 首句早切，后续段只认句末标点。
        SentenceStream stream = new SentenceStream("first_fast");
        DeepSeekSupport.emit(DeepSeekSupport.request(client, PROMPT), stream);

        // 3. 尾句：flush() 输出末尾没有标点的残句。
        DeepSeekSupport.drain(stream);
    }
}
