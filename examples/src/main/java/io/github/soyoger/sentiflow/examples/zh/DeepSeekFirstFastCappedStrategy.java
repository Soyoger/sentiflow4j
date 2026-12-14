package io.github.soyoger.sentiflow.examples.zh;

import com.openai.client.OpenAIClient;
import io.github.soyoger.sentiflow.examples.DeepSeekSupport;
import io.github.soyoger.sentiflow.streams.SentenceStream;

/**
 * 最小 DeepSeek 示例：请求大模型，用 {@code first_fast_capped} 策略按句输出。
 *
 * <p>{@code first_fast_capped} 在 {@code first_fast} 上加首段 4 字符下限和后续段 30 字符上界，
 * 长段无标点文本仍然有界，适合字幕和语音场景。
 *
 * <p>在仓库根目录运行：
 *
 * <pre>
 * $env:SENTIFLOW_EXAMPLES_DEEPSEEK_API_KEY = "sk-..."
 * mvn install -DskipTests
 * mvn -pl examples exec:java -Dexec.mainClass=io.github.soyoger.sentiflow.examples.zh.DeepSeekFirstFastCappedStrategy
 * </pre>
 */
public final class DeepSeekFirstFastCappedStrategy {

    private static final String PROMPT = "用三句话介绍杭州。";

    private DeepSeekFirstFastCappedStrategy() {
    }

    public static void main(String[] args) {
        OpenAIClient client = DeepSeekSupport.client();

        // 1. 请求大模型：流式返回的是 token 片段，不是句子。
        // 2. first_fast_capped 要求首段至少 4 字符，后续段超过 30 字符强制切分。
        SentenceStream stream = new SentenceStream("first_fast_capped");
        DeepSeekSupport.emit(DeepSeekSupport.request(client, PROMPT), stream);

        // 3. 尾句：flush() 输出末尾没有标点的残句。
        DeepSeekSupport.drain(stream);
    }
}
