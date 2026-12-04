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
    // EN: Scenes draw from cached meshes (SceneMeshCache): the whole Star Lifter (~24,600 blocks) draws in ~9 ms
    // even on a software renderer, so shapes open whole; the layer start stays as a safety valve
    // (-Dtypeomegalib.guide.wholeLimit=<visible blocks>).
    // PT: As cenas desenham de malhas em cache (SceneMeshCache): a Star Lifter inteira (~24.600 blocos) desenha em
    // ~9 ms até em renderizador por software, então as formas abrem inteiras; abrir numa camada fica como válvula
    // de segurança (-Dtypeomegalib.guide.wholeLimit=<blocos visíveis>).
    // ZH: 场景从缓存网格（SceneMeshCache）绘制：整座 Star Lifter（约 24600 方块）即使在软件渲染下也只需约 9 毫秒，
    // 因此结构默认完整显示；按层打开保留为安全阀（-Dtypeomegalib.guide.wholeLimit=<可见方块数>）。
    static final int WHOLE_SCENE_LIMIT = Integer.getInteger("typeomegalib.guide.wholeLimit", 100_000);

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
        fitZoom(scene, el.getAttributeString("zoom", null));

        LytGuidebookScene lytScene = new LytGuidebookScene(compiler.getExtensions());
        lytScene.setScene(scene);
        lytScene.setInteractive(true);

        LytVBox container = new LytVBox();
        var layers = new MultiblockLayerControl(cached, lytScene);
        if (cached.visible() > WHOLE_SCENE_LIMIT) layers.startAtMiddleLayer();
        container.append(layers);
        container.append(lytScene);
        parent.append(container);
    }

    // EN: Largest size (GUI pixels) a scene opens at; GuideME opens at zoom 1, which made megastructures far wider
    // than the page.
    // PT: Maior tamanho (pixels de GUI) com que uma cena abre; o GuideME abre no zoom 1, o que deixava as
    // megaestruturas muito mais largas que a página.
    // ZH: 场景打开时的最大尺寸（GUI 像素）；GuideME 默认以缩放 1 打开，使巨型结构远宽于页面。
    private static final float FIT_WIDTH = 260, FIT_HEIGHT = 200;

    /** Opens the scene small enough to fit the page; a {@code zoom} attribute overrides it. */
    private static void fitZoom(GuidebookScene scene, String attr) {
        var camera = scene.getCameraSettings();
        if (attr != null) {
            try {
                camera.setZoom(Float.parseFloat(attr));
                scene.centerScene();
                return;
            } catch (NumberFormatException ignored) {}
        }
        var b = scene.getScreenBounds();
        float w = b.z() - b.x(), h = b.w() - b.y();
        if (!(w > 0 && h > 0)) return;
        float fit = Math.min(FIT_WIDTH / w, FIT_HEIGHT / h);
        if (fit < 1) {
            camera.setZoom(camera.getZoom() * fit);
            scene.centerScene();
        }
    }

    /** The cached shape of a multiblock (built once, shared with the guide), or an empty one. Client only. */
    public static CachedShape shape(ResourceLocation machineId) {
        return SHAPE_CACHE.computeIfAbsent(machineId, MultiblockSceneTagCompiler::extractShape);
    }

    private static CachedShape extractShape(ResourceLocation machineId) {
        MachineDefinition def = GTRegistries.MACHINES.get(machineId);
        if (!(def instanceof MultiblockMachineDefinition mbDef)) {
            return new CachedShape(new GuidebookLevel(), List.of(), 0, -1, null, 0);
        }
        List<MultiblockShapeInfo> shapes = mbDef.getMatchingShapes();
        if (shapes == null || shapes.isEmpty()) {
            return new CachedShape(new GuidebookLevel(), List.of(), 0, -1, null, 0);
        }
        BlockInfo[][][] blocks = shapes.get(0).getBlocks();
        if (blocks == null) {
            return new CachedShape(new GuidebookLevel(), List.of(), 0, -1, null, 0);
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
            return new CachedShape(level, List.of(), 0, -1, null, 0);
        }
        IMultiController controller = MultiblockForming.formInLevel(level, positions);
        int visible = hideEnclosed(level, entries);
        List<BlockPos> shown = new ArrayList<>();
        for (BlockPos pos : positions) if (!level.getBlockState(pos).isAir()) shown.add(pos);
        SceneMeshCache.register(level, machineId, shown);
        return new CachedShape(level, List.copyOf(entries), minY, maxY, controller, visible);
    }

    /**
     * Removes from the whole view the blocks hidden on all six sides by blocks that occlude (after forming, so the
     * pattern saw them); the layer views still show them. Returns how many blocks stay.
     */
    private static int hideEnclosed(GuidebookLevel level, List<BlockEntry> entries) {
        java.util.Set<BlockPos> solid = new java.util.HashSet<>();
        for (BlockEntry e : entries) if (e.state().canOcclude()) solid.add(e.pos());
        List<BlockPos> hidden = new ArrayList<>();
        for (BlockEntry e : entries) {
            boolean enclosed = true;
            for (net.minecraft.core.Direction d : net.minecraft.core.Direction.values()) {
                if (!solid.contains(e.pos().relative(d))) {
                    enclosed = false;
                    break;
                }
            }
            if (enclosed) hidden.add(e.pos());
        }
        for (BlockPos pos : hidden)
            level.setBlock(pos, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 0);
        return entries.size() - hidden.size();
    }
}
