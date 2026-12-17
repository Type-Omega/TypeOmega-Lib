package com.typeomega.lib.data.experimental;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Function;

/**
 * Experimental strong cache bounded by explicit generation invalidation (no WeakReference daemon).
 */
public final class GenerationCache<K, V> {

    private final Map<K, V> entries = new HashMap<>();
    private long generation;
    private long hits;
    private long misses;

    public V getOrCompute(final K key, final Function<? super K, ? extends V> factory) {
        final V existing = entries.get(key);
        if (existing != null) {
            hits++;
            return existing;
        }
        misses++;
        final V computed = factory.apply(key);
        if (computed != null) {
            entries.put(key, computed);
        }
        return computed;
    }

    public void invalidate() {
        entries.clear();
        generation++;
    }

    public long generation() {
        return generation;
    }

    public long hits() {
        return hits;
    }

    public long misses() {
        return misses;
    }

    public int size() {
        return entries.size();
    }
}
