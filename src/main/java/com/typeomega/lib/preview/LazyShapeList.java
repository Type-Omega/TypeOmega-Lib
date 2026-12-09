package com.typeomega.lib.preview;

import java.lang.ref.SoftReference;
import java.util.AbstractList;
import java.util.Objects;
import java.util.RandomAccess;
import java.util.concurrent.atomic.AtomicReferenceArray;
import java.util.function.IntFunction;

/**
 * Read-only list that computes each element on first access and retains it through a {@link SoftReference} so large
 * multiblock shape lists (for example {@code aisleRepetitions} variations) do not allocate all pages up front.
 */
public final class LazyShapeList<T> extends AbstractList<T> implements RandomAccess {

    private final int size;
    private final IntFunction<T> factory;
    private final AtomicReferenceArray<SoftReference<T>> cache;

    public LazyShapeList(int size, IntFunction<T> factory) {
        if (size < 0) throw new IllegalArgumentException("size < 0: " + size);
        this.size = size;
        this.factory = Objects.requireNonNull(factory, "factory");
        this.cache = new AtomicReferenceArray<>(size);
    }

    @Override
    public int size() {
        return size;
    }

    @Override
    public T get(int index) {
        if (index < 0 || index >= size) throw new IndexOutOfBoundsException(index);
        SoftReference<T> ref = cache.get(index);
        T value = ref == null ? null : ref.get();
        if (value != null) return value;

        // EN: Compute outside the array slot and publish via SoftReference; benign races are safe for pure shapes.
        // PT: Computa fora do slot e publica via SoftReference; corridas benignas são seguras para formas puras.
        // ZH: 在数组槽位外计算并通过软引用发布；对于纯形状数据，良性竞态是安全的。
        T built = factory.apply(index);
        cache.set(index, new SoftReference<>(built));
        return built;
    }

    /** Returns {@code true} if element {@code index} is currently materialized and still alive in cache. */
    public boolean isLoaded(int index) {
        if (index < 0 || index >= size) return false;
        SoftReference<T> ref = cache.get(index);
        return ref != null && ref.get() != null;
    }
}
