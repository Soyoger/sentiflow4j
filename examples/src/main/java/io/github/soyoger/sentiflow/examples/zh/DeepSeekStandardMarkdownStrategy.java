package io.github.soyoger.sentiflow.examples.zh;

import com.openai.client.OpenAIClient;
import io.github.soyoger.sentiflow.examples.DeepSeekSupport;
import io.github.soyoger.sentiflow.streams.MarkdownStream;

/**
 * 最小 DeepSeek 示例：请求大模型，用 {@code standard_markdown} 策略按句输出。
 *
 * <p>{@code standard_markdown} 会剥离 Markdown 语法、合并列表标记并豁免英文缩写。
 * Markdown 剥离只在 Markdown 流上生效，所以这里用 {@link MarkdownStream} 而不是普通句子流。
 *
 * <p>在仓库根目录运行：
 *
 * <pre>
 * $env:SENTIFLOW_EXAMPLES_DEEPSEEK_API_KEY = "sk-..."
 * mvn install -DskipTests
 * mvn -pl examples exec:java -Dexec.mainClass=io.github.soyoger.sentiflow.examples.zh.DeepSeekStandardMarkdownStrategy
 * </pre>
 */
public final class DeepSeekStandardMarkdownStrategy {

    private static final String PROMPT = "使用MarkDown格式，300字以内，介绍杭州。";

    private DeepSeekStandardMarkdownStrategy() {
    }

    public static void main(String[] args) {
        OpenAIClient client = DeepSeekSupport.client();

        // 1. 请求大模型：流式返回的是 token 片段，不是句子。
        // 2. standard_markdown 剥离 Markdown 并豁免缩写。
        MarkdownStream stream = new MarkdownStream("standard_markdown");
        DeepSeekSupport.emit(DeepSeekSupport.request(client, PROMPT), stream);

        // 3. 尾句：flush() 输出末尾没有标点的残句。
        DeepSeekSupport.drain(stream);
    }
}
