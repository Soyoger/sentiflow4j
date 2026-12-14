package io.github.soyoger.sentiflow.examples;

import com.openai.client.OpenAIClient;
import com.openai.client.okhttp.OpenAIOkHttpClient;
import com.openai.core.http.StreamResponse;
import com.openai.models.chat.completions.ChatCompletionChunk;
import com.openai.models.chat.completions.ChatCompletionCreateParams;
import io.github.soyoger.sentiflow.streams.BaseStream;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.Iterator;

/**
 * 十档策略示例共用的 DeepSeek 请求与输出部分。
 *
 * <p>DeepSeek 兼容 OpenAI 协议，客户端只配置 baseUrl 和 apiKey，模型默认 {@code deepseek-v4-flash}。
 * 三项都读环境变量，密钥不写进代码：
 *
 * <ul>
 *   <li>{@code SENTIFLOW_EXAMPLES_DEEPSEEK_API_KEY}（必需）</li>
 *   <li>{@code DEEPSEEK_BASE_URL}（默认 {@value #DEFAULT_BASE_URL}）</li>
 *   <li>{@code DEEPSEEK_MODEL}（默认 {@value #DEFAULT_MODEL}）</li>
 * </ul>
 */
public final class DeepSeekSupport {

    /** DeepSeek 的 OpenAI 兼容入口。 */
    public static final String DEFAULT_BASE_URL = "https://api.deepseek.com";

    /** 默认模型。 */
    public static final String DEFAULT_MODEL = "deepseek-v4-flash";

    private static final Logger LOG = LogManager.getLogger(DeepSeekSupport.class);

    private DeepSeekSupport() {
    }

    /**
     * 创建只配置 baseUrl 和 apiKey 的客户端。
     */
    public static OpenAIClient client() {
        String apiKey = System.getenv("SENTIFLOW_EXAMPLES_DEEPSEEK_API_KEY");
        if (apiKey == null || apiKey.isBlank()) {
            throw new IllegalStateException(
                    "missing environment variable SENTIFLOW_EXAMPLES_DEEPSEEK_API_KEY");
        }
        return OpenAIOkHttpClient.builder()
                .apiKey(apiKey)
                .baseUrl(System.getenv().getOrDefault("DEEPSEEK_BASE_URL", DEFAULT_BASE_URL))
                .build();
    }

    /**
     * 发起一次流式对话请求，返回的是 token 片段而不是句子。
     */
    public static StreamResponse<ChatCompletionChunk> request(OpenAIClient client, String prompt) {
        ChatCompletionCreateParams params = ChatCompletionCreateParams.builder()
                .model(System.getenv().getOrDefault("DEEPSEEK_MODEL", DEFAULT_MODEL))
                .addUserMessage(prompt)
                .build();
        return client.chat().completions().createStreaming(params);
    }

    /**
     * 把每个增量片段喂给流，并打印已经确认边界的输出。
     */
    public static void emit(StreamResponse<ChatCompletionChunk> response, BaseStream stream) {
        try (response) {
            Iterator<ChatCompletionChunk> chunks = response.stream().iterator();
            while (chunks.hasNext()) {
                for (ChatCompletionChunk.Choice choice : chunks.next().choices()) {
                    String token = choice.delta().content().orElse("");
                    if (token.isEmpty()) {
                        continue;
                    }
                    for (String segment : stream.feed(token)) {
                        LOG.info("{}", segment);
                    }
                }
            }
        }
    }

    /**
     * 放出末尾没有触发任何边界的残句。
     */
    public static void drain(BaseStream stream) {
        for (String segment : stream.flush()) {
            LOG.info("{}", segment);
        }
        LOG.info("done: state={}", stream.state());
    }
}
