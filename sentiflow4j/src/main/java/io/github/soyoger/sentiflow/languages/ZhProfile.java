package io.github.soyoger.sentiflow.languages;

import io.github.soyoger.sentiflow.support.CharSet;

/**
 * Chinese language profile.
 */
public final class ZhProfile {

    /**
     * Chinese punctuation and closer rules.
     */
    public static final LanguageProfile ZH = new LanguageProfile(
            "zh",
            CharSet.of("，。？！：；"),
            CharSet.of("。？！"),
            CharSet.of("”’）》」』】"));

    private ZhProfile() {
    }
}
