package com.typeomega.lib.ui.terminal;

import com.lowdragmc.lowdraglib.gui.texture.TransformTexture;
import com.lowdragmc.lowdraglib.gui.util.DrawerHelper;

import net.minecraft.client.gui.GuiGraphics;

/**
 * A rounded glass panel of the Omega Terminal: an outer line, a deep gap, an inner accent line and the glass fill,
 * with a faint light on the upper part. Sizes in GUI pixels, so the lines stay crisp at any GUI scale.
 */
public final class GlassFrame extends TransformTexture {

    private final int outer, inner, fill, radius;
    private final boolean sheen;

    public GlassFrame(int outer, int inner, int fill, int radius, boolean sheen) {
        this.outer = outer;
        this.inner = inner;
        this.fill = fill;
        this.radius = radius;
        this.sheen = sheen;
    }

    /** The terminal's window: double border with the era accent on the inner line. */
    public static GlassFrame window(TerminalEra era) {
        return new GlassFrame(TerminalEra.mix(TerminalEra.LINE, era.accent, 0.25),
                (era.accent & 0x00FFFFFF) | 0x66000000,
                TerminalEra.GLASS_DEEP, 7, true);
    }

    /** A panel inside the window. */
    public static GlassFrame panel(TerminalEra era) {
        return new GlassFrame(TerminalEra.LINE, 0, TerminalEra.GLASS, 5, false);
    }

    /** A small box (icon tile, rail button, badge) outlined with {@code line}. */
    public static GlassFrame box(int line, int fill) {
        return new GlassFrame(line, 0, fill, 4, false);
    }

    @Override
    protected void drawInternal(GuiGraphics g, int mouseX, int mouseY, float x, float y, int width, int height) {
        int ox = Math.round(x), oy = Math.round(y);
        round(g, ox, oy, width, height, radius, outer);
        if (inner != 0) {
            round(g, ox + 1, oy + 1, width - 2, height - 2, radius - 1, TerminalEra.GLASS_DEEP);
            round(g, ox + 2, oy + 2, width - 4, height - 4, radius - 2, inner);
            round(g, ox + 3, oy + 3, width - 6, height - 6, radius - 3, fill);
        } else {
            round(g, ox + 1, oy + 1, width - 2, height - 2, radius - 1, fill);
        }
        if (sheen && height > 12) {
            DrawerHelper.drawGradientRect(g, ox + 4, oy + 4, width - 8, height / 3, 0x14FFFFFF, 0x00FFFFFF);
        }
    }

    /**
     * A filled rounded rectangle from 1-pixel rows: each corner row is inset by the circle at that height, so it
     * stays crisp at any GUI scale (no shader, same coordinates as every other widget).
     */
    private static void round(GuiGraphics g, int x, int y, int w, int h, int r, int colour) {
        if (w <= 0 || h <= 0) return;
        r = Math.max(0, Math.min(r, Math.min(w, h) / 2));
        if (r > 0) DrawerHelper.drawSolidRect(g, x, y + r, w, h - 2 * r, colour);
        else DrawerHelper.drawSolidRect(g, x, y, w, h, colour);
        for (int i = 0; i < r; i++) {
            double dy = r - i - 0.5;
            int inset = (int) Math.round(r - Math.sqrt(Math.max(0, r * r - dy * dy)));
            DrawerHelper.drawSolidRect(g, x + inset, y + i, w - 2 * inset, 1, colour);
            DrawerHelper.drawSolidRect(g, x + inset, y + h - 1 - i, w - 2 * inset, 1, colour);
        }
    }
}
