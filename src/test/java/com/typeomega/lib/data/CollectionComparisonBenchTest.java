package com.typeomega.lib.data;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.sun.management.ThreadMXBean;
import com.typeomega.lib.data.experimental.CachedHashObjectMap;
import com.typeomega.lib.data.experimental.EnumIntTable;
import com.typeomega.lib.data.experimental.GenerationCache;
import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;
import java.lang.management.ManagementFactory;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.function.LongSupplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import org.junit.jupiter.api.Test;

final class CollectionComparisonBenchTest {

    private static final ThreadMXBean THREAD_MX =
            (ThreadMXBean) ManagementFactory.getThreadMXBean();
    private static final boolean ALLOC_SUPPORTED =
            THREAD_MX.isThreadAllocatedMemorySupported() && THREAD_MX.isThreadAllocatedMemoryEnabled();

    @Test
    void compareBlockPosMaps() {
        final int n = 10_000;
        final BlockPos[] keys = new BlockPos[n];
        final long[] longKeys = new long[n];
        for (int i = 0; i < n; i++) {
            final int x = (i % 100) - 50;
            final int y = (i / 100) - 50;
            final int z = ((i * 7) % 100) - 50;
            keys[i] = new BlockPos(x, y, z);
            longKeys[i] = keys[i].asLong();
        }

        final Map<BlockPos, Integer> jdk = new HashMap<>(n * 2);
        final Map<BlockPos, Integer> custom = BlockPosHashing.newMap();
        final Long2IntOpenHashMap prim = new Long2IntOpenHashMap(n * 2);
        prim.defaultReturnValue(-1);

        for (int i = 0; i < n; i++) {
            jdk.put(keys[i], i);
            custom.put(keys[i], i);
            prim.put(longKeys[i], i);
        }

        bench("BENCH_LIB_POS", "HashMap_lookup", () -> {
            long sum = 0;
            for (final BlockPos k : keys) sum += jdk.get(k);
            return sum;
        });
        bench("BENCH_LIB_POS", "BlockPosHashing_lookup", () -> {
            long sum = 0;
            for (final BlockPos k : keys) sum += custom.get(k);
            return sum;
        });
        bench("BENCH_LIB_POS", "Long2IntOpenHashMap_lookup", () -> {
            long sum = 0;
            for (final long k : longKeys) sum += prim.get(k);
            return sum;
        });
    }

    @Test
    void compareEnumMaps() {
        final Direction[] dirs = Direction.values();
        final EnumMap<Direction, Integer> enumMap = new EnumMap<>(Direction.class);
        final int[] dense = new int[dirs.length];
        int mask = 0;
        for (int i = 0; i < dirs.length; i++) {
            enumMap.put(dirs[i], i * 10);
            dense[i] = i * 10;
            mask |= (1 << i);
        }
        final int presentMask = mask;
        assertEquals(6, Integer.bitCount(presentMask));

        bench("BENCH_LIB_ENUM", "EnumMap_read_6keys", () -> {
            long sum = 0;
            for (int r = 0; r < 1000; r++) {
                for (final Direction d : dirs) sum += enumMap.get(d);
            }
            return sum;
        });
        bench("BENCH_LIB_ENUM", "DenseArrayMask_read_6keys", () -> {
            long sum = 0;
            for (int r = 0; r < 1000; r++) {
                for (final Direction d : dirs) {
                    final int ord = d.ordinal();
                    if ((presentMask & (1 << ord)) != 0) sum += dense[ord];
                }
            }
            return sum;
        });
    }

    @Test
    void compareCheapVsExpensiveEquals() {
        final int n = 4096;
        final String prefix = "typeomega:very_long_shared_prefix_for_expensive_equals_comparison_";
        final String[] keys = new String[n];
        final String[] lookupKeys = new String[n];
        for (int i = 0; i < n; i++) {
            keys[i] = prefix + i;
            // New String instances with same content to force equals() after hash match
            lookupKeys[i] = new String(keys[i]);
        }

        final Object2ObjectOpenHashMap<String, Integer> fastutilMap = new Object2ObjectOpenHashMap<>(n * 2);
        for (int i = 0; i < n; i++) fastutilMap.put(keys[i], i);

        bench("BENCH_LIB_EQ", "fastutil_Object2Object_lookup", () -> {
            long sum = 0;
            for (final String k : lookupKeys) sum += fastutilMap.get(k);
            return sum;
        });

        final CachedHashObjectMap<String, Integer> cachedMap = new CachedHashObjectMap<>(n);
        for (int i = 0; i < n; i++) cachedMap.put(keys[i], i);
        assertEquals(n, cachedMap.size());
        assertEquals(42, cachedMap.get(lookupKeys[42]));

        bench("BENCH_LIB_EQ", "CachedHashObjectMap_lookup", () -> {
            long sum = 0;
            for (final String k : lookupKeys) sum += cachedMap.get(k);
            return sum;
        });
    }

    @Test
    void experimentalPrototypesCorrectnessAndBench() {
        final EnumIntTable<Direction> table = new EnumIntTable<>(Direction.class, -1);
        table.put(Direction.NORTH, 0);
        assertEquals(0, table.get(Direction.NORTH));
        assertEquals(-1, table.get(Direction.SOUTH));
        assertEquals(1, table.size());
        assertEquals(5, table.addTo(Direction.NORTH, 5));
        table.remove(Direction.NORTH);
        assertEquals(0, table.size());

        final EnumMap<Direction, Integer> enumMap = new EnumMap<>(Direction.class);
        for (final Direction d : Direction.values()) {
            enumMap.put(d, 1);
            table.put(d, 1);
        }
        bench("BENCH_LIB_ENUM", "EnumMap_increment_6keys", () -> {
            long sum = 0;
            for (int r = 0; r < 1000; r++) {
                for (final Direction d : Direction.values()) {
                    int next = enumMap.get(d) + 1;
                    enumMap.put(d, next);
                    sum += next;
                }
            }
            return sum;
        });
        bench("BENCH_LIB_ENUM", "EnumIntTable_increment_6keys", () -> {
            long sum = 0;
            for (int r = 0; r < 1000; r++) {
                for (final Direction d : Direction.values()) {
                    sum += table.addTo(d, 1);
                }
            }
            return sum;
        });

        final GenerationCache<String, Integer> cache = new GenerationCache<>();
        assertEquals(3, cache.getOrCompute("abc", String::length));
        assertEquals(3, cache.getOrCompute("abc", s -> 999));
        assertEquals(1, cache.hits());
        assertEquals(1, cache.misses());
        cache.invalidate();
        assertEquals(0, cache.size());
        assertEquals(1, cache.generation());
    }

    private static void bench(final String tag, final String name, final LongSupplier op) {
        for (int i = 0; i < 15; i++) op.getAsLong();
        final int iters = 40;
        final long[] times = new long[iters];
        long alloc = 0;
        final long tid = Thread.currentThread().getId();
        for (int i = 0; i < iters; i++) {
            final long a0 = ALLOC_SUPPORTED ? THREAD_MX.getThreadAllocatedBytes(tid) : 0;
            final long t0 = System.nanoTime();
            op.getAsLong();
            times[i] = System.nanoTime() - t0;
            alloc += ALLOC_SUPPORTED ? (THREAD_MX.getThreadAllocatedBytes(tid) - a0) : 0;
        }
        Arrays.sort(times);
        System.out.printf(
                Locale.ROOT,
                "%s op=%s med_ns=%d p95_ns=%d bytes=%d%n",
                tag,
                name,
                times[iters / 2],
                times[(int) (iters * 0.95)],
                alloc / iters);
    }
}
