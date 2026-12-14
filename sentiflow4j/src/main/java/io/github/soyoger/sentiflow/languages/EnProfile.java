package io.github.soyoger.sentiflow.languages;

import io.github.soyoger.sentiflow.support.CharSet;

/**
 * English language profile.
 */
public final class EnProfile {

    /**
     * English punctuation, closer, and abbreviation rules.
     */
    public static final LanguageProfile EN = new LanguageProfile(
            "en",
            CharSet.of(",.?!:;"),
            CharSet.of(".!?"),
            CharSet.of("\"')]}"),
            CharSet.words(
                    "a.m", "approx", "corp", "dr", "e.g", "etc", "mr", "mrs",
                    "ms", "no", "p.m", "prof", "sr", "st", "u.s", "vs"));

    private EnProfile() {
    }
}
