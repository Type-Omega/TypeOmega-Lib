package com.typeomega.lib.ui.terminal;

import com.lowdragmc.lowdraglib.gui.texture.IGuiTexture;
import com.lowdragmc.lowdraglib.gui.texture.TransformTexture;

import net.minecraft.client.gui.GuiGraphics;

/** Draws another texture shrunk by {@code inset} pixels on every side (an icon inside a tile). */
final class InsetTexture extends TransformTexture {

    private final IGuiTexture inner;
    private final int inset;

    InsetTexture(IGuiTexture inner, int inset) {
        this.inner = inner;
        this.inset = inset;
    }

    @Override
    protected void drawInternal(GuiGraphics g, int mouseX, int mouseY, float x, float y, int width, int height) {
        inner.draw(g, mouseX, mouseY, x + inset, y + inset, width - 2 * inset, height - 2 * inset);
    }
}
