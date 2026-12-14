package io.github.soyoger.sentiflow.formats;

import io.github.soyoger.sentiflow.enums.StreamFormat;
import io.github.soyoger.sentiflow.errors.FormatNotFoundException;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Supplier;

/**
 * Keep format parsing open for extension without changing stream classes.
 */
public final class FormatRegistry {

    private final Map<String, Supplier<FormatParser>> factories = new LinkedHashMap<>();

    /**
     * Register a parser factory without silently replacing existing formats.
     */
    public synchronized void register(StreamFormat format, Supplier<FormatParser> factory) {
        register(format.value(), factory);
    }

    /**
     * Register a parser factory under a string key.
     */
    public synchronized void register(String format, Supplier<FormatParser> factory) {
        if (format == null || format.trim().isEmpty()) {
            throw new IllegalArgumentException("format must be a non-empty string");
        }
        if (factory == null) {
            throw new IllegalArgumentException("factory must be non-null");
        }
        String key = format.trim();
        if (factories.containsKey(key)) {
            throw new IllegalArgumentException("format already registered: " + key);
        }
        factories.put(key, factory);
    }

    /**
     * Create a fresh parser for the requested format.
     */
    public synchronized FormatParser create(StreamFormat format) {
        return create(format.value());
    }

    /**
     * Create a fresh parser for the requested string key.
     */
    public synchronized FormatParser create(String format) {
        if (format == null || format.trim().isEmpty()) {
            throw new IllegalArgumentException("format must be a non-empty string");
        }
        String key = format.trim();
        Supplier<FormatParser> factory = factories.get(key);
        if (factory == null) {
            throw new FormatNotFoundException("no parser registered for format: " + key);
        }
        return factory.get();
    }

    /**
     * Registered format keys in registration order.
     */
    public synchronized java.util.List<String> keys() {
        return java.util.List.copyOf(factories.keySet());
    }
}
