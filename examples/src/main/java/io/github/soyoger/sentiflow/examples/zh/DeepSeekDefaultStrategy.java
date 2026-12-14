package io.github.soyoger.sentiflow.examples.zh;

import com.openai.client.OpenAIClient;
import io.github.soyoger.sentiflow.examples.DeepSeekSupport;
import io.github.soyoger.sentiflow.streams.SentenceStream;

/**
 * 最小 DeepSeek 示例：请求大模型，用 {@code default} 策略按句输出。
 *
 * <p>{@code default} 只按中英标点切分，片段长度随文本变化，没有固定上界。
 *
 * <p>在仓库根目录运行：
 *
 * <pre>
 * $env:SENTIFLOW_EXAMPLES_DEEPSEEK_API_KEY = "sk-..."
 * mvn install -DskipTests   # examples 模块从本地仓库解析库本身
 * mvn -pl examples exec:java -Dexec.mainClass=io.github.soyoger.sentiflow.examples.zh.DeepSeekDefaultStrategy
 * </pre>
 */
public final class DeepSeekDefaultStrategy {

    private static final String PROMPT = "用三句话介绍杭州。";

    private DeepSeekDefaultStrategy() {
    }

    public static void main(String[] args) {
        OpenAIClient client = DeepSeekSupport.client();

        // 1. 请求大模型：流式返回的是 token 片段，不是句子。
        // 2. default 在标点确认边界后输出完整句子。
        SentenceStream stream = new SentenceStream("default");
        DeepSeekSupport.emit(DeepSeekSupport.request(client, PROMPT), stream);

        // 3. 尾句：flush() 输出末尾没有标点的残句。
        DeepSeekSupport.drain(stream);
    }
}
