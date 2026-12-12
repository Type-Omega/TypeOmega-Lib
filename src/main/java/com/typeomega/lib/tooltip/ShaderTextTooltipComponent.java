package com.typeomega.lib.tooltip;

import net.minecraft.Util;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.client.renderer.ShaderInstance;

import com.mojang.blaze3d.shaders.Uniform;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import org.joml.Matrix4f;

/**
 * {@link ClientTooltipComponent} rendering a {@link ShaderTextTooltipData} with the core text-effect shader.
 */
final class ShaderTextTooltipComponent implements ClientTooltipComponent {

    private final String text;
    private final ShaderTextEffect effect;

    ShaderTextTooltipComponent(ShaderTextTooltipData data) {
        this.text = data.text();
        this.effect = data.effect();
    }

    @Override
    public int getWidth(Font font) {
        return font.width(text) + 4;
    }

    @Override
    public int getHeight() {
        return 10 + effect.extraHeight();
    }

    @Override
    public void renderImage(Font font, int x, int y, GuiGraphics guiGraphics) {
        ShaderInstance shader = ShaderTextClient.shader();
        if (shader == null) {
            guiGraphics.drawString(font, text, x, y, effect.color1(), true);
            return;
        }

        guiGraphics.flush();
        TextMaskCache.CachedMask mask = TextMaskCache.getOrCreate(font, text);

        float x0 = x - TextMaskCache.PAD_X;
        float y0 = y - TextMaskCache.PAD_TOP;
        float x1 = x0 + mask.logicalW();
        float y1 = y0 + mask.logicalH();

        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShader(() -> shader);
        RenderSystem.setShaderTexture(0, mask.target().getColorTextureId());

        float timeSec = (Util.getMillis() / 1000.0f) * effect.speed();
        setFloat(shader, "uTime", timeSec);
        setFloat2(shader, "uResolution", mask.logicalW() * 2.0f, mask.logicalH() * 2.0f);
        setFloat4(
                shader,
                "uTextBounds",
                (float) TextMaskCache.PAD_X / mask.logicalW(),
                (float) TextMaskCache.PAD_TOP / mask.logicalH(),
                (float) (TextMaskCache.PAD_X + mask.textW()) / mask.logicalW(),
                (float) (TextMaskCache.PAD_TOP + mask.textH()) / mask.logicalH());
        setInt(shader, "uMode", effect.modeId());
        setRgb(shader, "uColor1", effect.color1());
        setRgb(shader, "uColor2", effect.color2());
        setRgb(shader, "uColor3", effect.color3());

        Matrix4f mat = guiGraphics.pose().last().pose();
        BufferBuilder bb = Tesselator.getInstance().getBuilder();
        bb.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX);
        bb.vertex(mat, x0, y0, 0.0f).uv(0.0f, 0.0f).endVertex();
        bb.vertex(mat, x0, y1, 0.0f).uv(0.0f, 1.0f).endVertex();
        bb.vertex(mat, x1, y1, 0.0f).uv(1.0f, 1.0f).endVertex();
        bb.vertex(mat, x1, y0, 0.0f).uv(1.0f, 0.0f).endVertex();
        BufferUploader.drawWithShader(bb.end());

        RenderSystem.disableBlend();
    }

    private static void setFloat(ShaderInstance s, String name, float v) {
        Uniform u = s.getUniform(name);
        if (u != null) u.set(v);
    }

    private static void setFloat2(ShaderInstance s, String name, float a, float b) {
        Uniform u = s.getUniform(name);
        if (u != null) u.set(a, b);
    }

    private static void setFloat4(ShaderInstance s, String name, float a, float b, float c, float d) {
        Uniform u = s.getUniform(name);
        if (u != null) u.set(a, b, c, d);
    }

    private static void setInt(ShaderInstance s, String name, int v) {
        Uniform u = s.getUniform(name);
        if (u != null) u.set(v);
    }

    private static void setRgb(ShaderInstance s, String name, int rgb) {
        Uniform u = s.getUniform(name);
        if (u != null) {
            u.set(((rgb >> 16) & 0xFF) / 255.0f, ((rgb >> 8) & 0xFF) / 255.0f, (rgb & 0xFF) / 255.0f);
        }
    }
}
