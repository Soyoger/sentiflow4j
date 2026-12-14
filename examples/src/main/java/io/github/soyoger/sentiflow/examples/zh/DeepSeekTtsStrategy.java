package io.github.soyoger.sentiflow.examples.zh;

import com.openai.client.OpenAIClient;
import io.github.soyoger.sentiflow.examples.DeepSeekSupport;
import io.github.soyoger.sentiflow.streams.SentenceStream;

/**
 * 最小 DeepSeek 示例：请求大模型，用 {@code tts} 策略按句输出。
 *
 * <p>{@code tts} 在 {@code first_fast_capped} 上启用 eager 时序和 0.5 秒空闲超时，
 * 语音不必等待确认即可出声，停滞的文本也不会一直挂着。
 *
 * <p>在仓库根目录运行：
 *
 * <pre>
 * $env:SENTIFLOW_EXAMPLES_DEEPSEEK_API_KEY = "sk-..."
 * mvn install -DskipTests
 * mvn -pl examples exec:java -Dexec.mainClass=io.github.soyoger.sentiflow.examples.zh.DeepSeekTtsStrategy
 * </pre>
 */
public final class DeepSeekTtsStrategy {

    private static final String PROMPT = "用三句话介绍杭州。";

    private DeepSeekTtsStrategy() {
    }

    public static void main(String[] args) {
        OpenAIClient client = DeepSeekSupport.client();

        // 1. 请求大模型：流式返回的是 token 片段，不是句子。
        // 2. tts 立即输出，半秒没有新输入时放出待处理文本。
        SentenceStream stream = new SentenceStream("tts");
        DeepSeekSupport.emit(DeepSeekSupport.request(client, PROMPT), stream);

        // 3. 尾句：flush() 输出末尾没有标点的残句。
        DeepSeekSupport.drain(stream);
    }
}
