package io.github.soyoger.sentiflow.strategies;

import io.github.soyoger.sentiflow.enums.Timing;
import io.github.soyoger.sentiflow.enums.WindowCut;
import io.github.soyoger.sentiflow.errors.InvalidStrategyException;

import java.util.Set;

/**
 * Strategy that explicitly owns a {@link Window} configuration.
 *
 * <p>Window strategies intentionally omit {@code restMaxLength} and top-level
 * {@code timeout}; every triggering dimension lives in {@link #window()} so the
 * two strategy families cannot express ambiguous configurations.
 *
 * <p>Terminator sets default to empty: a window strategy cuts on thresholds
 * only, never on punctuation. Pass explicit marks to the builder when
 * punctuation should still be able to cut before a threshold.
 */
public final class WindowStrategy implements StrategyRules {

    private final Window window;
    private final String name;
    private final Set<Character> firstTerminators;
    private final Set<Character> restTerminators;
    private final int firstMinLength;
    private final Set<String> abbreviations;
    private final boolean protectNumbers;
    private final Set<Character> closers;
    private final boolean stripMarkdown;
    private final boolean mergeListMarkers;
    private final boolean preserveCode;
    private final Timing timing;
    private final WindowCut windowCut;

    private WindowStrategy(Builder builder) {
        if (builder.window == null) {
            throw new InvalidStrategyException("window must be a Window instance");
        }
        this.window = builder.window;
        this.name = Validation.name(builder.name);
        this.firstTerminators = Validation.charSet(
                "firstTerminators", builder.firstTerminators, true);
        this.restTerminators = Validation.charSet(
                "restTerminators", builder.restTerminators, true);
        this.firstMinLength = Validation.nonNegativeInt("firstMinLength", builder.firstMinLength);
        this.abbreviations = Validation.wordSet("abbreviations", builder.abbreviations);
        this.protectNumbers = builder.protectNumbers;
        this.closers = Validation.charSet("closers", builder.closers);
        this.stripMarkdown = builder.stripMarkdown;
        this.mergeListMarkers = builder.mergeListMarkers;
        this.preserveCode = builder.preserveCode;
        this.timing = Validation.enumValue("timing", builder.timing, "'confirmed' or 'eager'");
        this.windowCut = Validation.enumValue(
                "windowCut", builder.windowCut, "'direct' or 'nearest'");
    }

    /**
     * Start a builder for a window strategy.
     */
    public static Builder builder(Window window) {
        return new Builder().window(window);
    }

    /**
     * Window thresholds that trigger emission.
     */
    public Window window() {
        return window;
    }

    /**
     * How the split offset is chosen once the window triggers.
     */
    public WindowCut windowCut() {
        return windowCut;
    }

    @Override
    public String name() {
        return name;
    }

    @Override
    public Set<Character> firstTerminators() {
        return firstTerminators;
    }

    @Override
    public Set<Character> restTerminators() {
        return restTerminators;
    }

    @Override
    public int firstMinLength() {
        return firstMinLength;
    }

    @Override
    public Set<String> abbreviations() {
        return abbreviations;
    }

    @Override
    public boolean protectNumbers() {
        return protectNumbers;
    }

    @Override
    public Set<Character> closers() {
        return closers;
    }

    @Override
    public boolean stripMarkdown() {
        return stripMarkdown;
    }

    @Override
    public boolean mergeListMarkers() {
        return mergeListMarkers;
    }

    @Override
    public boolean preserveCode() {
        return preserveCode;
    }

    @Override
    public Timing timing() {
        return timing;
    }

    /**
     * Return a builder seeded with this strategy's values.
     */
    public Builder toBuilder() {
        return new Builder()
                .window(window)
                .name(name)
                .firstTerminators(firstTerminators)
                .restTerminators(restTerminators)
                .firstMinLength(firstMinLength)
                .abbreviations(abbreviations)
                .protectNumbers(protectNumbers)
                .closers(closers)
                .stripMarkdown(stripMarkdown)
                .mergeListMarkers(mergeListMarkers)
                .preserveCode(preserveCode)
                .timing(timing)
                .windowCut(windowCut);
    }

    @Override
    public String toString() {
        return "WindowStrategy[name=" + name + ", dimensions=" + window.dimensions() + "]";
    }

    /**
     * Mutable builder that applies the same validation as the value class.
     */
    public static final class Builder {

        private Window window;
        private String name = "custom_window";
        private Set<Character> firstTerminators = Set.of();
        private Set<Character> restTerminators = Set.of();
        private int firstMinLength = 0;
        private Set<String> abbreviations = Set.of();
        private boolean protectNumbers = true;
        private Set<Character> closers = Defaults.CLOSERS;
        private boolean stripMarkdown;
        private boolean mergeListMarkers;
        private boolean preserveCode = true;
        private Timing timing = Timing.CONFIRMED;
        private WindowCut windowCut = WindowCut.DIRECT;

        private Builder() {
        }

        public Builder window(Window window) {
            this.window = window;
            return this;
        }

        public Builder name(String name) {
            this.name = name;
            return this;
        }

        public Builder firstTerminators(Set<Character> firstTerminators) {
            this.firstTerminators = firstTerminators;
            return this;
        }

        public Builder restTerminators(Set<Character> restTerminators) {
            this.restTerminators = restTerminators;
            return this;
        }

        public Builder firstMinLength(int firstMinLength) {
            this.firstMinLength = firstMinLength;
            return this;
        }

        public Builder abbreviations(Set<String> abbreviations) {
            this.abbreviations = abbreviations;
            return this;
        }

        public Builder protectNumbers(boolean protectNumbers) {
            this.protectNumbers = protectNumbers;
            return this;
        }

        public Builder closers(Set<Character> closers) {
            this.closers = closers;
            return this;
        }

        public Builder stripMarkdown(boolean stripMarkdown) {
            this.stripMarkdown = stripMarkdown;
            return this;
        }

        public Builder mergeListMarkers(boolean mergeListMarkers) {
            this.mergeListMarkers = mergeListMarkers;
            return this;
        }

        public Builder preserveCode(boolean preserveCode) {
            this.preserveCode = preserveCode;
            return this;
        }

        public Builder timing(Timing timing) {
            this.timing = timing;
            return this;
        }

        public Builder windowCut(WindowCut windowCut) {
            this.windowCut = windowCut;
            return this;
        }

        public WindowStrategy build() {
            return new WindowStrategy(this);
        }
    }
}
