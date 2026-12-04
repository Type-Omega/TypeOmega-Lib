package com.typeomega.lib.guide.latex;

import net.minecraft.client.renderer.texture.DynamicTexture;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import guideme.document.LytRect;
import guideme.render.RenderContext;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;

import java.awt.image.BufferedImage;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Client-only GPU texture cache for rendered LaTeX formulas, keyed by (expression, size, colour, displayMode). */
public final class LatexTextureCache {

    private static final Map<Key, Entry> CACHE = new ConcurrentHashMap<>();

    public record Key(String expression, int size, int colorArgb, boolean displayMode) {}

    public record Entry(DynamicTexture texture, int logicalWidth, int logicalHeight) {}

    private LatexTextureCache() {}

    public static void render(
                              RenderContext context,
                              LytRect bounds,
                              String expression,
                              int size,
                              int colorArgb,
                              boolean displayMode) {
        Entry entry = getOrCreate(expression, size, colorArgb, displayMode);
        context.fillTexturedRect(bounds, entry.texture());
    }

    public static Entry getOrCreate(String expression, int size, int colorArgb, boolean displayMode) {
        Key key = new Key(expression, size, colorArgb, displayMode);
        Entry existing = CACHE.get(key);
        if (existing != null) {
            return existing;
        }
        Entry created = uploadTexture(key);
        Entry prev = CACHE.putIfAbsent(key, created);
        if (prev != null) {
            created.texture().close();
            return prev;
        }
        return created;
    }

    public static void clear() {
        if (CACHE.isEmpty()) return;
        Runnable cleanup = () -> {
            for (Entry entry : CACHE.values()) {
                entry.texture().close();
            }
            CACHE.clear();
        };
        if (RenderSystem.isOnRenderThread()) {
            cleanup.run();
        } else {
            RenderSystem.recordRenderCall(cleanup::run);
        }
    }

    private static Entry uploadTexture(Key key) {
        BufferedImage buffered = LatexMeasurer.renderToImage(key.expression(), key.size(), key.colorArgb(),
                key.displayMode());
        int width = buffered.getWidth();
        int height = buffered.getHeight();

        NativeImage nativeImage = new NativeImage(NativeImage.Format.RGBA, width, height, false);
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int argb = buffered.getRGB(x, y);
                int a = (argb >>> 24) & 0xFF;
                int r = (argb >>> 16) & 0xFF;
                int g = (argb >>> 8) & 0xFF;
                int b = argb & 0xFF;
                int abgr = (a << 24) | (b << 16) | (g << 8) | r;
                nativeImage.setPixelRGBA(x, y, abgr);
            }
        }

        DynamicTexture texture = new DynamicTexture(nativeImage);
        texture.bind();
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_LINEAR_MIPMAP_LINEAR);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_LINEAR);
        GL30.glGenerateMipmap(GL11.GL_TEXTURE_2D);

        int logicalW = Math.max(1, Math.round((float) width / LatexMeasurer.SUPERSAMPLE));
        int logicalH = Math.max(1, Math.round((float) height / LatexMeasurer.SUPERSAMPLE));
        return new Entry(texture, logicalW, logicalH);
    }
}
