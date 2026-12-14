package io.github.soyoger.sentiflow.strategies;

import io.github.soyoger.sentiflow.enums.Timing;

import java.util.Set;

/**
 * Immutable rules for punctuation, length, timing, and text cleanup.
 *
 * <p>Use {@link #builder()} for construction and the {@code with*} methods for
 * derived copies.
 */
public final class Strategy implements StrategyRules {

    private final String name;
    private final Set<Character> firstTerminators;
    private final Set<Character> restTerminators;
    private final int firstMinLength;
    private final Integer restMaxLength;
    private final Double timeout;
    private final Set<String> abbreviations;
    private final boolean protectNumbers;
    private final Set<Character> closers;
    private final boolean stripMarkdown;
    private final boolean mergeListMarkers;
    private final boolean preserveCode;
    private final Timing timing;

    private Strategy(Builder builder) {
        this.name = Validation.name(builder.name);
        this.firstTerminators = Validation.charSet("firstTerminators", builder.firstTerminators);
        this.restTerminators = Validation.charSet("restTerminators", builder.restTerminators);
        this.firstMinLength = Validation.nonNegativeInt("firstMinLength", builder.firstMinLength);
        this.restMaxLength = Validation.positiveInt("restMaxLength", builder.restMaxLength);
        this.timeout = Validation.positiveNumber("timeout", builder.timeout);
        this.abbreviations = Validation.wordSet("abbreviations", builder.abbreviations);
        this.protectNumbers = builder.protectNumbers;
        this.closers = Validation.charSet("closers", builder.closers);
        this.stripMarkdown = builder.stripMarkdown;
        this.mergeListMarkers = builder.mergeListMarkers;
        this.preserveCode = builder.preserveCode;
        this.timing = Validation.enumValue("timing", builder.timing, "'confirmed' or 'eager'");
    }

    /**
     * Start a builder seeded with the default rule set.
     */
    public static Builder builder() {
        return new Builder();
    }

    /**
     * Create a strategy with the default rule set under a custom name.
     */
    public static Strategy of(String name) {
        return builder().name(name).build();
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

    /**
     * Upper bound for later segments, or {@code null} when unbounded.
     */
    public Integer restMaxLength() {
        return restMaxLength;
    }

    /**
     * Idle timeout in seconds, or {@code null} when disabled.
     */
    public Double timeout() {
        return timeout;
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
                .name(name)
                .firstTerminators(firstTerminators)
                .restTerminators(restTerminators)
                .firstMinLength(firstMinLength)
                .restMaxLength(restMaxLength)
                .timeout(timeout)
                .abbreviations(abbreviations)
                .protectNumbers(protectNumbers)
                .closers(closers)
                .stripMarkdown(stripMarkdown)
                .mergeListMarkers(mergeListMarkers)
                .preserveCode(preserveCode)
                .timing(timing);
    }

    @Override
    public String toString() {
        return "Strategy[name=" + name + ", timing=" + timing.value() + "]";
    }

    /**
     * Mutable builder that applies the same validation as the value class.
     */
    public static final class Builder {

        private String name = "custom";
        private Set<Character> firstTerminators = Defaults.TERMINATORS;
        private Set<Character> restTerminators = Defaults.TERMINATORS;
        private int firstMinLength = 0;
        private Integer restMaxLength;
        private Double timeout;
        private Set<String> abbreviations = Set.of();
        private boolean protectNumbers = true;
        private Set<Character> closers = Defaults.CLOSERS;
        private boolean stripMarkdown;
        private boolean mergeListMarkers;
        private boolean preserveCode = true;
        private Timing timing = Timing.CONFIRMED;

        private Builder() {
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

        public Builder restMaxLength(Integer restMaxLength) {
            this.restMaxLength = restMaxLength;
            return this;
        }

        public Builder timeout(Double timeout) {
            this.timeout = timeout;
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

        public Strategy build() {
            return new Strategy(this);
        }
    }
}
