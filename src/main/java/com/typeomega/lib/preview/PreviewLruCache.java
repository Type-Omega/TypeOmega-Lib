package com.typeomega.lib.preview;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.function.Function;

/**
 * Bounded access-order LRU {@link Map} with an eviction callback so static preview caches can release dummy-world
 * blocks when old entries roll out.
 */
public final class PreviewLruCache<K, V> implements Map<K, V> {

    private final int maxEntries;
    private final BiConsumer<K, V> onEvict;
    private final LinkedHashMap<K, V> backing;

    public PreviewLruCache(int maxEntries, BiConsumer<K, V> onEvict) {
        if (maxEntries < 1) throw new IllegalArgumentException("maxEntries < 1: " + maxEntries);
        this.maxEntries = maxEntries;
        this.onEvict = Objects.requireNonNull(onEvict, "onEvict");
        this.backing = new LinkedHashMap<>(Math.max(16, maxEntries * 2), 0.75f, true);
    }

    @Override
    public synchronized int size() {
        return backing.size();
    }

    @Override
    public synchronized boolean isEmpty() {
        return backing.isEmpty();
    }

    @Override
    public synchronized boolean containsKey(Object key) {
        return backing.containsKey(key);
    }

    @Override
    public synchronized boolean containsValue(Object value) {
        return backing.containsValue(value);
    }

    @Override
    public synchronized V get(Object key) {
        return backing.get(key);
    }

    @Override
    public synchronized V put(K key, V value) {
        V prev = backing.put(key, value);
        evictIfNeeded();
        return prev;
    }

    @Override
    @SuppressWarnings("unchecked")
    public synchronized V remove(Object key) {
        V removed = backing.remove(key);
        // Same cleanup as eviction, so removed previews do not leave blocks in the dummy world.
        if (removed != null) onEvict.accept((K) key, removed);
        return removed;
    }

    @Override
    public synchronized void putAll(Map<? extends K, ? extends V> m) {
        backing.putAll(m);
        evictIfNeeded();
    }

    @Override
    public synchronized void clear() {
        if (backing.isEmpty()) return;
        for (Entry<K, V> e : backing.entrySet()) {
            onEvict.accept(e.getKey(), e.getValue());
        }
        backing.clear();
    }

    @Override
    public synchronized V computeIfAbsent(K key, Function<? super K, ? extends V> mappingFunction) {
        V existing = backing.get(key);
        if (existing != null) return existing;
        // EN: Not LinkedHashMap#computeIfAbsent: a factory that reads this cache would throw a
        // ConcurrentModificationException there. The factory still runs under this object's lock (same thread, so
        // reentrant reads are fine).
        // PT: Não usa LinkedHashMap#computeIfAbsent: uma fábrica que lê este cache lançaria
        // ConcurrentModificationException lá. A fábrica ainda roda sob a trava deste objeto (mesma thread, então
        // leituras reentrantes funcionam).
        // ZH: 不使用 LinkedHashMap#computeIfAbsent：若工厂函数读取本缓存，那里会抛出 ConcurrentModificationException。
        // 工厂函数仍在本对象的锁内运行（同一线程，可重入读取没有问题）。
        V created = mappingFunction.apply(key);
        if (created != null) {
            backing.put(key, created);
            evictIfNeeded();
        }
        return created;
    }

    private void evictIfNeeded() {
        while (backing.size() > maxEntries) {
            var it = backing.entrySet().iterator();
            if (!it.hasNext()) break;
            Entry<K, V> eldest = it.next();
            it.remove();
            onEvict.accept(eldest.getKey(), eldest.getValue());
        }
    }

    @Override
    public synchronized Set<K> keySet() {
        return Collections.unmodifiableSet(Set.copyOf(backing.keySet()));
    }

    @Override
    public synchronized Collection<V> values() {
        return Collections.unmodifiableCollection(backing.values().stream().toList());
    }

    @Override
    public synchronized Set<Entry<K, V>> entrySet() {
        return Collections.unmodifiableSet(Set.copyOf(backing.entrySet()));
    }
}
