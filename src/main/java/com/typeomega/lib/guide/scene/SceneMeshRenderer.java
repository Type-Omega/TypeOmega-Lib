package com.typeomega.lib.guide.scene;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.client.ChunkRenderTypeSet;
import net.minecraftforge.client.model.data.ModelData;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexBuffer;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.typeomega.lib.TypeOmegaLib;
import guideme.scene.level.GuidebookLevel;

import java.util.ArrayList;
import java.util.List;

/** Client-only VBO builder and renderer for {@link SceneMeshCache}. */
final class SceneMeshRenderer {

    private static final boolean DEV_TIMING_ENABLED = Boolean.getBoolean("typeomegalib.guide.sceneTiming");
    private static final int BUFFER_SIZE_BYTES = 262144;
    private static final long DRAW_LOG_INTERVAL_FRAMES = 120L;

    private record LayerBuffer(RenderType renderType, VertexBuffer vbo) {}

    static final class BuiltMesh implements AutoCloseable {

        private final ResourceLocation machineId;
        private final int blockCount;
        private final List<LayerBuffer> buffers;
        private long frameCount;

        BuiltMesh(ResourceLocation machineId, int blockCount, List<LayerBuffer> buffers) {
            this.machineId = machineId;
            this.blockCount = blockCount;
            this.buffers = buffers;
        }

        void draw() {
            long drawStartNs = DEV_TIMING_ENABLED ? System.nanoTime() : 0L;
            try {
                for (LayerBuffer layer : buffers) {
                    layer.renderType().setupRenderState();
                    ShaderInstance shader = RenderSystem.getShader();
                    if (shader != null) {
                        // EN: Chunk shaders add ChunkOffset to every vertex, and it still holds the last world section
                        // drawn: the blocks came out shifted from the effects drawn in the same view.
                        // PT: Shaders de chunk somam ChunkOffset a cada vértice, e ele guarda a última seção do mundo
                        // desenhada: os blocos saíam deslocados dos efeitos desenhados na mesma vista.
                        // ZH: 区块着色器会给每个顶点加上 ChunkOffset，而它仍保留着上一个绘制的世界区段：方块因此与同一视图中的特效错位。
                        if (shader.CHUNK_OFFSET != null) shader.CHUNK_OFFSET.set(0f, 0f, 0f);
                        layer.vbo().bind();
                        layer.vbo().drawWithShader(
                                RenderSystem.getModelViewMatrix(),
                                RenderSystem.getProjectionMatrix(),
                                shader);
                        VertexBuffer.unbind();
                    }
                    layer.renderType().clearRenderState();
                }
            } finally {
                // EN: Restore GL state so GuideME's subsequent 2D/UI rendering is not corrupted.
                // PT: Restaura o estado GL para não corromper a renderização 2D/UI seguinte do GuideME.
                // ZH: 恢复 GL 状态，避免影响 GuideME 后续的 2D/UI 渲染。
                VertexBuffer.unbind();
                RenderSystem.depthMask(true);
                RenderSystem.disableBlend();
                RenderSystem.enableCull();
                RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
            }

            if (DEV_TIMING_ENABLED) {
                frameCount++;
                if (frameCount == 1 || frameCount % DRAW_LOG_INTERVAL_FRAMES == 0) {
                    double drawMs = (System.nanoTime() - drawStartNs) / 1_000_000.0;
                    TypeOmegaLib.LOGGER.info(
                            "[GuideSceneCache] draw {} ({} blocks, {} layers): {} ms",
                            machineId, blockCount, buffers.size(), String.format("%.3f", drawMs));
                }
            }
        }

        @Override
        public void close() {
            for (LayerBuffer layer : buffers) {
                layer.vbo().close();
            }
            buffers.clear();
        }
    }

    private SceneMeshRenderer() {}

    static BuiltMesh build(GuidebookLevel level, ResourceLocation machineId, List<BlockPos> positions) {
        long startNs = DEV_TIMING_ENABLED ? System.nanoTime() : 0L;

        BlockRenderDispatcher blockRenderer = Minecraft.getInstance().getBlockRenderer();
        RandomSource random = RandomSource.create(42L);
        PoseStack poseStack = new PoseStack();
        List<LayerBuffer> built = new ArrayList<>();

        // EN: Tessellate once per chunk render layer into static VBOs; ModelData is captured at build time.
        // PT: Tesselar uma vez por camada de renderização em VBOs estáticos; ModelData é capturado na construção.
        // ZH: 按区块渲染层一次性细分到静态 VBO 中；ModelData 在构建时捕获。
        for (RenderType renderType : RenderType.chunkBufferLayers()) {
            BufferBuilder builder = new BufferBuilder(BUFFER_SIZE_BYTES);
            builder.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.BLOCK);
            boolean hasVertices = false;

            for (BlockPos pos : positions) {
                BlockState state = level.getBlockState(pos);
                if (state.isAir()) continue;

                var manager = level.getModelDataManager();
                ModelData modelData = manager != null ? manager.getAt(pos) : ModelData.EMPTY;
                BakedModel model = blockRenderer.getBlockModel(state);
                ChunkRenderTypeSet renderTypes = model.getRenderTypes(state, random, modelData);
                if (!renderTypes.contains(renderType)) continue;

                poseStack.pushPose();
                poseStack.translate(pos.getX(), pos.getY(), pos.getZ());
                blockRenderer.renderBatched(
                        state, pos, level, poseStack, builder, true, random, modelData, renderType);
                poseStack.popPose();
                hasVertices = true;
            }

            BufferBuilder.RenderedBuffer rendered = builder.endOrDiscardIfEmpty();
            if (hasVertices && rendered != null) {
                VertexBuffer vbo = new VertexBuffer(VertexBuffer.Usage.STATIC);
                vbo.bind();
                vbo.upload(rendered);
                VertexBuffer.unbind();
                built.add(new LayerBuffer(renderType, vbo));
            }
        }

        if (DEV_TIMING_ENABLED) {
            double buildMs = (System.nanoTime() - startNs) / 1_000_000.0;
            TypeOmegaLib.LOGGER.info(
                    "[GuideSceneCache] build {} ({} blocks, {} layers): {} ms",
                    machineId, positions.size(), built.size(), String.format("%.3f", buildMs));
        }

        return new BuiltMesh(machineId, positions.size(), built);
    }
}
