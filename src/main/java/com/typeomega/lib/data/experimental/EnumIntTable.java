package com.typeomega.lib.data.experimental;

/**
 * Experimental fixed-capacity int table keyed by {@link Enum} ordinal (up to 64 constants).
 * Distinguishes {@code 0} from absent via a 64-bit presence mask, with zero boxing.
 */
public final class EnumIntTable<E extends Enum<E>> {

    private final int[] values;
    private final int defaultValue;
    private long presentMask;
    private int size;

    public EnumIntTable(final Class<E> enumType, final int defaultValue) {
        final E[] constants = enumType.getEnumConstants();
        if (constants == null || constants.length > 64) {
            throw new IllegalArgumentException("Enum must have <= 64 constants");
        }
        this.values = new int[constants.length];
        this.defaultValue = defaultValue;
    }

    public boolean containsKey(final E key) {
        return (presentMask & (1L << key.ordinal())) != 0L;
    }

    public int getOrDefault(final E key, final int fallback) {
        final int ord = key.ordinal();
        return (presentMask & (1L << ord)) != 0L ? values[ord] : fallback;
    }

    public int get(final E key) {
        return getOrDefault(key, defaultValue);
    }

    public void put(final E key, final int value) {
        final int ord = key.ordinal();
        final long bit = 1L << ord;
        if ((presentMask & bit) == 0L) {
            presentMask |= bit;
            size++;
        }
        values[ord] = value;
    }

    public int addTo(final E key, final int delta) {
        final int ord = key.ordinal();
        final long bit = 1L << ord;
        final int next;
        if ((presentMask & bit) == 0L) {
            presentMask |= bit;
            size++;
            next = delta;
        } else {
            next = values[ord] + delta;
        }
        values[ord] = next;
        return next;
    }

    public boolean remove(final E key) {
        final int ord = key.ordinal();
        final long bit = 1L << ord;
        if ((presentMask & bit) == 0L) return false;
        presentMask &= ~bit;
        values[ord] = 0;
        size--;
        return true;
    }

    public int size() {
        return size;
    }
}
