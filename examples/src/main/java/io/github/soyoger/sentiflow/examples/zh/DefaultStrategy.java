package io.github.soyoger.sentiflow.examples.zh;

import io.github.soyoger.sentiflow.SentiFlows;
import io.github.soyoger.sentiflow.streams.SentenceStream;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.List;

/**
 * {@code default} 策略的中文示例，输入是中文 token 流。
 *
 * <p>示例会把每次 {@code feed} 的返回值都打出来，因此缓冲行为是可见的：
 * 只有当下一个片段确认了边界，句子才会真正离开流。中文场景同样有坑，
 * 下面的 token 流故意包含逗号断句、中文数字小数点，以及一句始终没有终止符的残句：
 *
 * <ul>
 *   <li>{@code "，"} 在中文里也是终止符，会直接切出一句。</li>
 *   <li>{@code "3.14"} 是一个数字，不会被当成两个句子。</li>
 *   <li>最后的残句只在 {@code flush()} 之后才出现。</li>
 * </ul>
 *
 * <p>在仓库根目录运行：
 *
 * <pre>
 * mvn install -DskipTests   # examples 模块从本地仓库解析库本身
 * mvn -pl examples exec:java@zh
 * </pre>
 *
 * @see io.github.soyoger.sentiflow.examples.en.DefaultStrategy
 */
public final class DefaultStrategy {

    private static final Logger LOG = LogManager.getLogger(DefaultStrategy.class);

    /**
     * 模拟大模型分词器吐出的片段。
     */
    private static final List<String> TOKENS = List.of(
            "你", "好", "。", "今天", "天气", "很好", "，", "我们", "出去", "走走", "吧", "。",
            "圆周率", "是", "3.14", "。",
            "这句", "还没", "说完");

    private DefaultStrategy() {
    }

    public static void main(String[] args) {
        LOG.info("SentiFlow4J {} | lang=zh | preset=default | tokens={}",
                SentiFlows.VERSION, TOKENS.size());

        SentenceStream stream = SentiFlows.sentenceStream();
        int emitted = 0;

        for (String token : TOKENS) {
            List<String> sentences = stream.feed(token);
            if (sentences.isEmpty()) {
                LOG.info("feed({}) -> [] buffered={}", quote(token), stream.bufferedChars());
            } else {
                emitted += sentences.size();
                LOG.info("feed({}) -> {}", quote(token), quoteAll(sentences));
            }
        }

        List<String> tail = stream.flush();
        if (!tail.isEmpty()) {
            emitted += tail.size();
            LOG.info("flush() -> {}", quoteAll(tail));
        }

        LOG.info("done: {} sentences emitted, state={}", emitted, stream.state());
    }

    private static String quote(String token) {
        return '"' + token + '"';
    }

    private static List<String> quoteAll(List<String> sentences) {
        return sentences.stream().map(DefaultStrategy::quote).toList();
    }
}
