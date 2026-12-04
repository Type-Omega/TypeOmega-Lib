package com.typeomega.lib.guide.scene;

import com.gregtechceu.gtceu.api.machine.MachineDefinition;
import com.gregtechceu.gtceu.api.machine.MultiblockMachineDefinition;
import com.gregtechceu.gtceu.api.machine.feature.multiblock.IMultiController;
import com.gregtechceu.gtceu.api.pattern.MultiblockShapeInfo;
import com.gregtechceu.gtceu.api.registry.GTRegistries;

import com.lowdragmc.lowdraglib.utils.BlockInfo;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import com.typeomega.lib.guide.scene.MultiblockLayerControl.BlockEntry;
import com.typeomega.lib.guide.scene.MultiblockLayerControl.CachedShape;
import guideme.compiler.PageCompiler;
import guideme.compiler.TagCompiler;
import guideme.document.block.LytBlockContainer;
import guideme.document.block.LytParagraph;
import guideme.document.block.LytVBox;
import guideme.libs.mdast.mdx.model.MdxJsxFlowElement;
import guideme.scene.CameraSettings;
import guideme.scene.GuidebookScene;
import guideme.scene.LytGuidebookScene;
import guideme.scene.level.GuidebookLevel;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public final class MultiblockSceneTagCompiler implements TagCompiler {

    public static final String TAG_NAME = "MultiblockScene";

    // EN: Cache the populated GuidebookLevel per machine so ~3000-block megastructures are built only once.
    // PT: Cacheia o GuidebookLevel preenchido por máquina para que megaestruturas de ~3000 blocos sejam montadas uma
    // vez.
    // ZH: 按机器缓存已填充的 GuidebookLevel，使约 3000 方块的巨型结构只需构建一次。
    private static final Map<ResourceLocation, CachedShape> SHAPE_CACHE = new ConcurrentHashMap<>();

    @Override
    public Set<String> getTagNames() {
        return Set.of(TAG_NAME);
    }

    @Override
    public void compileBlockContext(PageCompiler compiler, LytBlockContainer parent, MdxJsxFlowElement el) {
        String machineAttr = el.getAttributeString("machine", null);
        if (machineAttr == null || machineAttr.isBlank()) {
            parent.append(LytParagraph.of("Missing 'machine' attribute on <MultiblockScene/>"));
            return;
        }

        ResourceLocation machineId = ResourceLocation.tryParse(machineAttr);
        if (machineId == null) {
            parent.append(LytParagraph.of("Invalid machine id: " + machineAttr));
            return;
        }

        CachedShape cached = SHAPE_CACHE.computeIfAbsent(machineId, MultiblockSceneTagCompiler::extractShape);
        if (cached.entries().isEmpty()) {
            parent.append(LytParagraph.of("No multiblock shape found for: " + machineId));
            return;
        }

        GuidebookScene scene = new GuidebookScene(cached.fullLevel(), new CameraSettings());
        scene.centerScene();

        LytGuidebookScene lytScene = new LytGuidebookScene(compiler.getExtensions());
        lytScene.setScene(scene);
        lytScene.setInteractive(true);

        LytVBox container = new LytVBox();
        container.append(new MultiblockLayerControl(cached, lytScene));
        container.append(lytScene);
        parent.append(container);
    }

    private static CachedShape extractShape(ResourceLocation machineId) {
        MachineDefinition def = GTRegistries.MACHINES.get(machineId);
        if (!(def instanceof MultiblockMachineDefinition mbDef)) {
            return new CachedShape(new GuidebookLevel(), List.of(), 0, -1, null);
        }
        List<MultiblockShapeInfo> shapes = mbDef.getMatchingShapes();
        if (shapes == null || shapes.isEmpty()) {
            return new CachedShape(new GuidebookLevel(), List.of(), 0, -1, null);
        }
        BlockInfo[][][] blocks = shapes.get(0).getBlocks();
        if (blocks == null) {
            return new CachedShape(new GuidebookLevel(), List.of(), 0, -1, null);
        }

        GuidebookLevel level = new GuidebookLevel();
        List<BlockEntry> entries = new ArrayList<>();
        List<BlockPos> positions = new ArrayList<>();
        int minY = Integer.MAX_VALUE;
        int maxY = Integer.MIN_VALUE;

        for (int x = 0; x < blocks.length; x++) {
            BlockInfo[][] yz = blocks[x];
            if (yz == null) continue;
            for (int y = 0; y < yz.length; y++) {
                BlockInfo[] zArr = yz[y];
                if (zArr == null) continue;
                for (int z = 0; z < zArr.length; z++) {
                    BlockInfo info = zArr[z];
                    if (info == null) continue;
                    BlockState state = info.getBlockState();
                    if (state != null && !state.isAir()) {
                        BlockPos pos = new BlockPos(x, y, z);
                        entries.add(new BlockEntry(pos, state));
                        positions.add(pos);
                        level.setBlock(pos, state, Block.UPDATE_ALL);
                        if (y < minY) minY = y;
                        if (y > maxY) maxY = y;
                    }
                }
            }
        }
        if (entries.isEmpty()) {
            return new CachedShape(level, List.of(), 0, -1, null);
        }
        IMultiController controller = MultiblockForming.formInLevel(level, positions);
        SceneMeshCache.register(level, machineId, positions);
        return new CachedShape(level, List.copyOf(entries), minY, maxY, controller);
    }
}
