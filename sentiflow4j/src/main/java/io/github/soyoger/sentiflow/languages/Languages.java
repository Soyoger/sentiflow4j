package io.github.soyoger.sentiflow.languages;

/**
 * Built-in language profiles and the shared extension registry.
 */
public final class Languages {

    private static final LanguageRegistry REGISTRY = new LanguageRegistry();

    static {
        REGISTRY.register(EnProfile.EN);
        REGISTRY.register(ZhProfile.ZH);
    }

    /**
     * Combined Chinese and English rules.
     *
     * <p>Mixed-language streams need no language detection because set union
     * keeps the outcome independent of code order.
     */
    public static final LanguageProfile DEFAULT = REGISTRY.combine("zh", "en");

    private Languages() {
    }

    /**
     * Return the shared registry that already holds the built-in profiles.
     */
    public static LanguageRegistry registry() {
        return REGISTRY;
    }
}
