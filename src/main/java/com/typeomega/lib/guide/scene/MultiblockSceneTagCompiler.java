package com.typeomega.lib.guide.scene;

import com.gregtechceu.gtceu.api.machine.MachineDefinition;
import com.gregtechceu.gtceu.api.machine.MultiblockMachineDefinition;
import com.gregtechceu.gtceu.api.pattern.MultiblockShapeInfo;
import com.gregtechceu.gtceu.api.registry.GTRegistries;

import com.lowdragmc.lowdraglib.utils.BlockInfo;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import guideme.compiler.PageCompiler;
import guideme.compiler.TagCompiler;
import guideme.document.block.LytBlockContainer;
import guideme.document.block.LytParagraph;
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

    private static final Map<ResourceLocation, List<BlockEntry>> SHAPE_CACHE = new ConcurrentHashMap<>();

    private record BlockEntry(BlockPos pos, BlockState state) {}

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

        List<BlockEntry> entries = SHAPE_CACHE.computeIfAbsent(machineId, MultiblockSceneTagCompiler::extractShape);
        if (entries.isEmpty()) {
            parent.append(LytParagraph.of("No multiblock shape found for: " + machineId));
            return;
        }

        GuidebookLevel level = new GuidebookLevel();
        for (BlockEntry entry : entries) {
            level.setBlock(entry.pos(), entry.state(), Block.UPDATE_ALL);
        }

        CameraSettings camera = new CameraSettings();
        GuidebookScene scene = new GuidebookScene(level, camera);
        scene.centerScene();

        LytGuidebookScene lytScene = new LytGuidebookScene(compiler.getExtensions());
        lytScene.setScene(scene);
        lytScene.setInteractive(true);
        parent.append(lytScene);
    }

    private static List<BlockEntry> extractShape(ResourceLocation machineId) {
        MachineDefinition def = GTRegistries.MACHINES.get(machineId);
        if (!(def instanceof MultiblockMachineDefinition mbDef)) {
            return List.of();
        }
        List<MultiblockShapeInfo> shapes = mbDef.getMatchingShapes();
        if (shapes == null || shapes.isEmpty()) {
            return List.of();
        }
        BlockInfo[][][] blocks = shapes.get(0).getBlocks();
        if (blocks == null) {
            return List.of();
        }
        List<BlockEntry> result = new ArrayList<>();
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
                        result.add(new BlockEntry(new BlockPos(x, y, z), state));
                    }
                }
            }
        }
        return List.copyOf(result);
    }
}
