package com.typeomega.lib.gametest;

import com.lowdragmc.lowdraglib.utils.BlockInfo;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import com.typeomega.lib.TypeOmegaLib;
import com.typeomega.lib.data.BlockPosLongSet;
import com.typeomega.lib.preview.BlockInfoCache;
import com.typeomega.lib.preview.LazyShapeList;
import com.typeomega.lib.preview.PreviewCells;
import com.typeomega.lib.preview.PreviewLruCache;
import com.typeomega.lib.preview.PreviewRaycaster;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;

/** Preview helpers that need the block registry. */
@PrefixGameTestTemplate(false)
@GameTestHolder(TypeOmegaLib.MOD_ID)
public final class PreviewGameTests {

    private PreviewGameTests() {}

    private static BlockInfo[][][] shape() {
        BlockInfo air = BlockInfoCache.of(Blocks.AIR.defaultBlockState());
        BlockInfo stone = BlockInfoCache.of(Blocks.STONE.defaultBlockState());
        BlockInfo glass = BlockInfoCache.of(Blocks.GLASS.defaultBlockState());
        BlockInfo[][][] blocks = new BlockInfo[3][4][5];
        for (BlockInfo[][] aisle : blocks) for (BlockInfo[] column : aisle) Arrays.fill(column, air);
        blocks[0][0][0] = stone;
        blocks[1][2][3] = glass;
        blocks[2][2][4] = stone;
        blocks[2][3][0] = null;
        return blocks;
    }

    @GameTest(template = "qa_empty_5x5", timeoutTicks = 20)
    public static void previewCellsSkipAirAndKeepCoordinates(GameTestHelper h) {
        h.assertTrue(PreviewCells.countSolid(shape()) == 3, "solid count");
        h.assertTrue(PreviewCells.height(shape()) == 4, "height");
        List<String> seen = new ArrayList<>();
        PreviewCells.forEachSolid(shape(), -1, (x, y, z, state, info) -> seen.add(x + "," + y + "," + z + ":" +
                state.getBlock().getDescriptionId()));
        h.assertTrue(seen.equals(List.of("0,0,0:block.minecraft.stone", "1,2,3:block.minecraft.glass",
                "2,2,4:block.minecraft.stone")), "visit order " + seen);
        seen.clear();
        PreviewCells.forEachSolid(shape(), 2, (x, y, z, state, info) -> seen.add(x + "," + y + "," + z));
        h.assertTrue(seen.equals(List.of("1,2,3", "2,2,4")), "layer 2 " + seen);
        seen.clear();
        PreviewCells.forEachSolid(shape(), 1, (x, y, z, state, info) -> seen.add("x"));
        h.assertTrue(seen.isEmpty(), "layer 1 has no blocks");
        h.succeed();
    }

    @GameTest(template = "qa_empty_5x5", timeoutTicks = 20)
    public static void blockInfoCacheMatchesFromBlockState(GameTestHelper h) {
        BlockInfo a = BlockInfoCache.of(Blocks.STONE.defaultBlockState());
        BlockInfo b = BlockInfoCache.of(Blocks.STONE.defaultBlockState());
        h.assertTrue(a == b, "plain blocks share one BlockInfo");
        h.assertTrue(!a.hasBlockEntity() && a.getBlockState() == Blocks.STONE.defaultBlockState(), "plain state");
        var chest = Blocks.CHEST.defaultBlockState();
        BlockInfo c1 = BlockInfoCache.of(chest);
        BlockInfo c2 = BlockInfoCache.of(chest);
        h.assertTrue(c1 != c2, "entity blocks get an info per cell");
        h.assertTrue(c1.hasBlockEntity() == BlockInfo.fromBlockState(chest).hasBlockEntity(), "entity flag");
        h.assertTrue(c1.getBlockState() == chest, "entity state");
        for (var block : List.of(Blocks.AIR, Blocks.GLASS, Blocks.FURNACE, Blocks.BARREL, Blocks.WATER)) {
            var state = block.defaultBlockState();
            BlockInfo cached = BlockInfoCache.of(state);
            BlockInfo reference = BlockInfo.fromBlockState(state);
            h.assertTrue(cached.hasBlockEntity() == reference.hasBlockEntity() && cached.getBlockState() == state,
                    "cache differs from fromBlockState for " + block);
        }
        h.succeed();
    }

    @GameTest(template = "qa_empty_5x5", timeoutTicks = 20)
    public static void previewRaycasterHitsSolidAndSlabAndSkipsAir(GameTestHelper h) {
        Map<BlockPos, BlockState> blocks = new HashMap<>();
        BlockPos solidPos = new BlockPos(10, 2, 10);
        BlockPos slabPos = new BlockPos(12, 2, 10);
        blocks.put(solidPos, Blocks.STONE.defaultBlockState());
        blocks.put(slabPos, Blocks.STONE_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.BOTTOM));

        Set<BlockPos> core = new BlockPosLongSet();
        core.addAll(blocks.keySet());
        AABB bounds = PreviewRaycaster.boundsOf(core);
        h.assertTrue(bounds != null, "bounds computed");

        BlockGetter world = new BlockGetter() {

            @Override
            public BlockEntity getBlockEntity(BlockPos pos) {
                return null;
            }

            @Override
            public BlockState getBlockState(BlockPos pos) {
                return blocks.getOrDefault(pos, Blocks.AIR.defaultBlockState());
            }

            @Override
            public FluidState getFluidState(BlockPos pos) {
                return getBlockState(pos).getFluidState();
            }

            @Override
            public int getHeight() {
                return 256;
            }

            @Override
            public int getMinBuildHeight() {
                return 0;
            }
        };

        BlockHitResult hitSolid = PreviewRaycaster.trace(world, core, bounds,
                new Vec3(8.5, 2.5, 10.5), new Vec3(15.0, 2.5, 10.5));
        h.assertTrue(hitSolid != null && solidPos.equals(hitSolid.getBlockPos()), "ray hits solid block first");

        BlockHitResult hitSlab = PreviewRaycaster.trace(world, core, bounds,
                new Vec3(12.5, 5.0, 10.5), new Vec3(12.5, 0.0, 10.5));
        h.assertTrue(hitSlab != null && slabPos.equals(hitSlab.getBlockPos()), "ray hits bottom slab");

        BlockHitResult missTopSlab = PreviewRaycaster.trace(world, core, bounds,
                new Vec3(12.5, 2.8, 8.0), new Vec3(12.5, 2.8, 12.0));
        h.assertTrue(missTopSlab == null, "ray through empty upper half of bottom slab misses");

        BlockHitResult missOutside = PreviewRaycaster.trace(world, core, bounds,
                new Vec3(0.0, 0.0, 0.0), new Vec3(5.0, 5.0, 5.0));
        h.assertTrue(missOutside == null, "ray outside AABB exits early as miss");
        h.succeed();
    }

    @GameTest(template = "qa_empty_5x5", timeoutTicks = 20)
    public static void lazyShapeListAndPreviewLruCacheBehaveCorrectly(GameTestHelper h) {
        AtomicInteger calls = new AtomicInteger();
        LazyShapeList<String> list = new LazyShapeList<>(5, i -> {
            calls.incrementAndGet();
            return "page-" + i;
        });
        h.assertTrue(list.size() == 5, "lazy list size");
        h.assertTrue(!list.isLoaded(0) && !list.isLoaded(3), "nothing materialized before get");
        h.assertTrue("page-0".equals(list.get(0)), "page 0 value");
        h.assertTrue(list.isLoaded(0) && !list.isLoaded(1) && calls.get() == 1, "only page 0 built");
        h.assertTrue("page-0".equals(list.get(0)) && calls.get() == 1, "page 0 cached");

        List<String> evicted = new ArrayList<>();
        PreviewLruCache<String, Integer> cache = new PreviewLruCache<>(2, (k, v) -> evicted.add(k + "=" + v));
        cache.computeIfAbsent("a", k -> 1);
        cache.computeIfAbsent("b", k -> 2);
        cache.get("a"); // refresh "a", so "b" is now eldest
        cache.computeIfAbsent("c", k -> 3);
        h.assertTrue(cache.size() == 2 && cache.containsKey("a") && cache.containsKey("c"), "LRU kept a and c");
        h.assertTrue(evicted.equals(List.of("b=2")), "evicted eldest b=2, got " + evicted);
        h.succeed();
    }
}
