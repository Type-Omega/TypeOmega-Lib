package com.typeomega.lib.data.experimental;

import java.util.Arrays;
import java.util.Objects;
import org.jetbrains.annotations.Nullable;

/**
 * Experimental open-addressing map that caches key hash codes in a parallel {@code int[]} array
 * to skip {@link Object#equals(Object)} on hash mismatches and resizes.
 */
public final class CachedHashObjectMap<K, V> {

    private Object[] keys;
    private Object[] values;
    private int[] hashes;
    private int mask;
    private int size;
    private int threshold;

    public CachedHashObjectMap(final int expectedSize) {
        int cap = 16;
        final int target = Math.max(16, (int) (expectedSize / 0.75f) + 1);
        while (cap < target) cap <<= 1;
        this.keys = new Object[cap];
        this.values = new Object[cap];
        this.hashes = new int[cap];
        this.mask = cap - 1;
        this.threshold = (int) (cap * 0.75f);
    }

    private static int smear(int h) {
        h ^= (h >>> 16);
        return h * 0x85ebca6b;
    }

    @SuppressWarnings("unchecked")
    @Nullable
    public V get(final K key) {
        final int h = smear(Objects.hashCode(key));
        int slot = h & mask;
        while (true) {
            final Object existing = keys[slot];
            if (existing == null) return null;
            if (existing == key || (hashes[slot] == h && existing.equals(key))) {
                return (V) values[slot];
            }
            slot = (slot + 1) & mask;
        }
    }

    @SuppressWarnings("unchecked")
    @Nullable
    public V put(final K key, final V value) {
        Objects.requireNonNull(key, "key");
        final int h = smear(key.hashCode());
        int slot = h & mask;
        while (true) {
            final Object existing = keys[slot];
            if (existing == null) {
                keys[slot] = key;
                values[slot] = value;
                hashes[slot] = h;
                if (++size >= threshold) rehash();
                return null;
            }
            if (existing == key || (hashes[slot] == h && existing.equals(key))) {
                final V prev = (V) values[slot];
                values[slot] = value;
                return prev;
            }
            slot = (slot + 1) & mask;
        }
    }

    public int size() {
        return size;
    }

    public void clear() {
        Arrays.fill(keys, null);
        Arrays.fill(values, null);
        size = 0;
    }

    private void rehash() {
        final Object[] oldK = keys;
        final Object[] oldV = values;
        final int[] oldH = hashes;
        final int newCap = oldK.length << 1;
        keys = new Object[newCap];
        values = new Object[newCap];
        hashes = new int[newCap];
        mask = newCap - 1;
        threshold = (int) (newCap * 0.75f);
        for (int i = 0; i < oldK.length; i++) {
            final Object k = oldK[i];
            if (k == null) continue;
            final int h = oldH[i];
            int slot = h & mask;
            while (keys[slot] != null) slot = (slot + 1) & mask;
            keys[slot] = k;
            values[slot] = oldV[i];
            hashes[slot] = h;
        }
    }
}
