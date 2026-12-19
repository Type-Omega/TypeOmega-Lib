package com.typeomega.lib.client.render;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.LightLayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

/**
 * // EN: Low-resolution 17x17x17 local block/sky light probe packed into a 2D DynamicTexture for custom 3D meshes.
 * // PT: Sonda local de luz de bloco/céu 17x17x17 empacotada em DynamicTexture 2D para malhas 3D customizadas.
 * // ZH: 打包为二维 DynamicTexture 的 17x17x17 低分辨率局部方块/天空光照探针，用于自定义 3D 网格。
 */
@OnlyIn(Dist.CLIENT)
public final class LocalLightProbe implements AutoCloseable {

    public static final int SIDE = 17;
    public static final int STEP = 8;
    private static final int HALF = (SIDE / 2) * STEP;

    private DynamicTexture atlas;
    private long sampledAt = Long.MIN_VALUE;
    private BlockPos sampledOrigin;

    public int texture(ClientLevel level, BlockPos origin) {
        long now = level.getGameTime();
        if (atlas == null) {
            atlas = new DynamicTexture(SIDE * SIDE, SIDE, false);
        }
        if (!origin.equals(sampledOrigin) || now - sampledAt >= 12) {
            var pixels = atlas.getPixels();
            var pos = new BlockPos.MutableBlockPos();
            var engine = level.getLightEngine();
            var sky = engine.getLayerListener(LightLayer.SKY);
            var block = engine.getLayerListener(LightLayer.BLOCK);
            int openSky = level.dimensionType().hasSkyLight() ? 255 : 0;
            for (int z = 0; z < SIDE; z++) {
                for (int x = 0; x < SIDE; x++) {
                    int wx = origin.getX() - HALF + x * STEP;
                    int wz = origin.getZ() - HALF + z * STEP;
                    boolean loaded = level.hasChunk(SectionPos.blockToSectionCoord(wx),
                            SectionPos.blockToSectionCoord(wz));
                    for (int y = 0; y < SIDE; y++) {
                        pos.set(wx, origin.getY() - HALF + y * STEP, wz);
                        int r = loaded ? 17 * block.getLightValue(pos) : 0;
                        int g = loaded ? 17 * sky.getLightValue(pos) : openSky;
                        pixels.setPixelRGBA(y * SIDE + x, z, 0xff000000 | (g << 8) | r);
                    }
                }
            }
            atlas.upload();
            atlas.setFilter(true, false);
            sampledOrigin = origin.immutable();
            sampledAt = now;
        }
        return atlas.getId();
    }

    @Override
    public void close() {
        if (atlas != null) {
            atlas.close();
            atlas = null;
            sampledOrigin = null;
        }
    }
}
