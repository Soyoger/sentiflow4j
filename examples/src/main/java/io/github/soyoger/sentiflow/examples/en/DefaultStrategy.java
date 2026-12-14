package io.github.soyoger.sentiflow.examples.en;

import io.github.soyoger.sentiflow.SentiFlows;
import io.github.soyoger.sentiflow.streams.SentenceStream;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.List;

/**
 * English demo of the {@code default} preset on an English token stream.
 *
 * <p>The example logs what every {@code feed} call returns, so the buffering is
 * visible: a sentence leaves the stream only once the following token confirms
 * the boundary. Three behaviours are worth watching in the output:
 *
 * <ul>
 *   <li>{@code "lo."} does not emit yet — the sentence is only released once the
 *       next token confirms that nothing (such as a closing quote) follows.</li>
 *   <li>{@code "3.14"} stays intact; decimal points are never treated as
 *       sentence boundaries.</li>
 *   <li>The last fragment never reaches a terminator, so it appears only after
 *       {@code flush()}.</li>
 * </ul>
 *
 * <p>The {@code default} preset ships no abbreviation table, so {@code "Dr."} is
 * a real boundary here. Pass your own {@code abbreviations} to
 * {@link io.github.soyoger.sentiflow.strategies.Strategy#builder()} when a domain
 * has its own conventions.
 *
 * <p>Run it from the repository root with:
 *
 * <pre>
 * mvn install -DskipTests   # the examples module resolves the library from the local repository
 * mvn -pl examples exec:java@en
 * </pre>
 *
 * @see io.github.soyoger.sentiflow.examples.zh.DefaultStrategy
 */
public final class DefaultStrategy {

    private static final Logger LOG = LogManager.getLogger(DefaultStrategy.class);

    /**
     * Fragments as an LLM tokenizer would emit them.
     */
    private static final List<String> TOKENS = List.of(
            "Hel", "lo.", " How", " are", " you", "? ",
            "The", " price", " is", " 3.14", " dollars", ". ",
            "See", " you", " soon");

    private DefaultStrategy() {
    }

    public static void main(String[] args) {
        LOG.info("SentiFlow4J {} | lang=en | preset=default | tokens={}",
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
