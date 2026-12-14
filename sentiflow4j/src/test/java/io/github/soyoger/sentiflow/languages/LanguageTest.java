package io.github.soyoger.sentiflow.languages;

import io.github.soyoger.sentiflow.errors.InvalidLanguageException;
import io.github.soyoger.sentiflow.errors.LanguageNotFoundException;
import io.github.soyoger.sentiflow.support.CharSet;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class LanguageTest {

    @Test
    @DisplayName("built-in registry holds en and zh in registration order")
    void builtInCodes() {
        assertEquals(List.of("en", "zh"), Languages.registry().codes());
    }

    @Test
    @DisplayName("unknown language codes are rejected")
    void unknownCode() {
        assertThrows(LanguageNotFoundException.class, () -> Languages.registry().get("fr"));
    }

    @Test
    @DisplayName("combining profiles unions every rule set")
    void combineUnionsRules() {
        LanguageRegistry registry = new LanguageRegistry();
        registry.register(EnProfile.EN);
        registry.register(ZhProfile.ZH);

        LanguageProfile combined = registry.combine("zh", "en");

        assertEquals("zh+en", combined.code());
        assertEquals(CharSet.union(ZhProfile.ZH.terminators(), EnProfile.EN.terminators()),
                combined.terminators());
        assertTrue(combined.sentenceFinal().contains('\u3002'));
        assertTrue(combined.sentenceFinal().contains('.'));
        assertTrue(combined.abbreviations().contains("dr"));
    }

    @Test
    @DisplayName("combining a single code returns the original profile")
    void combineSingleCode() {
        assertTrue(ZhProfile.ZH == Languages.registry().combine("zh"));
    }

    @Test
    @DisplayName("combining requires at least one code")
    void combineRequiresCode() {
        assertThrows(InvalidLanguageException.class, () -> Languages.registry().combine());
    }

    @Test
    @DisplayName("sentence-final marks must be a subset of terminators")
    void sentenceFinalMustBeSubset() {
        assertThrows(
                InvalidLanguageException.class,
                () -> new LanguageProfile(
                        "xx", CharSet.of(".,"), CharSet.of("!"), CharSet.of("\"")));
    }

    @Test
    @DisplayName("blank language codes are rejected")
    void blankCodeRejected() {
        assertThrows(
                InvalidLanguageException.class,
                () -> new LanguageProfile("  ", CharSet.of("."), CharSet.of("."), Set.of()));
    }

    @Test
    @DisplayName("registering the same code twice is rejected")
    void duplicateRegistration() {
        LanguageRegistry registry = new LanguageRegistry();
        registry.register(EnProfile.EN);

        assertThrows(InvalidLanguageException.class, () -> registry.register(EnProfile.EN));
    }

    @Test
    @DisplayName("default profile merges Chinese and English marks")
    void defaultProfileIsBilingual() {
        assertTrue(Languages.DEFAULT.terminators().contains('\u3002'));
        assertTrue(Languages.DEFAULT.terminators().contains('.'));
        assertTrue(Languages.DEFAULT.closers().contains('\u201D'));
        assertTrue(Languages.DEFAULT.closers().contains('"'));
    }
}
