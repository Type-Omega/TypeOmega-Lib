package com.typeomega.lib.tooltip;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;

import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexSorting;
import org.joml.Matrix4f;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Offscreen 2x supersampled text mask cache backed by {@link TextureTarget}.
 */
final class TextMaskCache {

    static final int PAD_X = 8;
    static final int PAD_TOP = 6;
    static final int PAD_BOTTOM = 10;
    private static final int MAX_ENTRIES = 32;

    record CachedMask(TextureTarget target, int logicalW, int logicalH, int textW, int textH) {}

    private static final Map<String, CachedMask> CACHE = new LinkedHashMap<>(MAX_ENTRIES, 0.75f, true) {

        @Override
        protected boolean removeEldestEntry(Map.Entry<String, CachedMask> eldest) {
            if (size() > MAX_ENTRIES) {
                eldest.getValue().target().destroyBuffers();
                return true;
            }
            return false;
        }
    };

    private TextMaskCache() {}

    static CachedMask getOrCreate(Font font, String text) {
        int textW = Math.max(1, font.width(text));
        int textH = font.lineHeight;
        String key = textW + ":" + textH + ":" + text;
        CachedMask existing = CACHE.get(key);
        if (existing != null) {
            return existing;
        }

        int logicalW = textW + PAD_X * 2;
        int logicalH = textH + PAD_TOP + PAD_BOTTOM;
        int fboW = logicalW * 2;
        int fboH = logicalH * 2;

        TextureTarget target = new TextureTarget(fboW, fboH, false, Minecraft.ON_OSX);
        target.setClearColor(0.0f, 0.0f, 0.0f, 0.0f);
        target.clear(Minecraft.ON_OSX);
        target.bindWrite(true);

        RenderSystem.backupProjectionMatrix();
        RenderSystem.setProjectionMatrix(
                new Matrix4f().setOrtho(0.0f, logicalW, logicalH, 0.0f, 1000.0f, 3000.0f),
                VertexSorting.ORTHOGRAPHIC_Z);

        PoseStack mv = RenderSystem.getModelViewStack();
        mv.pushPose();
        mv.setIdentity();
        mv.translate(0.0f, 0.0f, -2000.0f);
        RenderSystem.applyModelViewMatrix();

        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();

        MultiBufferSource.BufferSource buf = MultiBufferSource.immediate(Tesselator.getInstance().getBuilder());
        font.drawInBatch(
                text,
                PAD_X,
                PAD_TOP,
                0xFFFFFFFF,
                false,
                new Matrix4f(),
                buf,
                Font.DisplayMode.NORMAL,
                0,
                LightTexture.FULL_BRIGHT);
        buf.endBatch();

        mv.popPose();
        RenderSystem.applyModelViewMatrix();
        RenderSystem.restoreProjectionMatrix();
        Minecraft.getInstance().getMainRenderTarget().bindWrite(true);

        CachedMask created = new CachedMask(target, logicalW, logicalH, textW, textH);
        CACHE.put(key, created);
        return created;
    }
}
