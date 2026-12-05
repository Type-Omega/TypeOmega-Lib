package com.typeomega.lib.ui.terminal;

import com.lowdragmc.lowdraglib.gui.widget.Widget;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

import com.typeomega.lib.guide.GuideOmega;

/**
 * The machine's structure in 3D inside a screen (D-478 phase 3): the same cached meshes as the guide scene, turning
 * slowly; drag to turn it, scroll to zoom. Built on both sides (the server only keeps the id); drawn on the client.
 */
public class StructureView extends Widget {

    private final ResourceLocation machine;
    private float yaw = 30, pitch = 25, zoom = 1;
    private boolean dragged;
    private com.lowdragmc.lowdraglib.gui.texture.IGuiTexture centre;

    /** A texture drawn over the middle of the structure, such as the star a megastructure holds. */
    public StructureView centre(com.lowdragmc.lowdraglib.gui.texture.IGuiTexture texture) {
        this.centre = texture;
        return this;
    }

    private SceneOverlay scene;
    private java.util.function.BooleanSupplier hidden = () -> false;

    /** Drawn in 3D inside the structure, such as the real render of the star a megastructure holds. */
    public StructureView scene(SceneOverlay overlay) {
        this.scene = overlay;
        return this;
    }

    /** Skips drawing while this is true (the full-screen view over it draws the same structure). */
    public StructureView hiddenWhen(java.util.function.BooleanSupplier condition) {
        this.hidden = condition;
        return this;
    }

    java.util.function.BooleanSupplier hiddenCondition() {
        return hidden;
    }

    /** Hidden when either condition holds. */
    StructureView hiddenWhen(java.util.function.BooleanSupplier a, java.util.function.BooleanSupplier b) {
        this.hidden = () -> a.getAsBoolean() || b.getAsBoolean();
        return this;
    }

    private long lastDrag;

    public StructureView(int x, int y, int w, int h, ResourceLocation machine) {
        super(x, y, w, h);
        this.machine = machine;
    }

    @Override
    @OnlyIn(Dist.CLIENT)
    public void drawInBackground(GuiGraphics g, int mouseX, int mouseY, float partialTicks) {
        super.drawInBackground(g, mouseX, mouseY, partialTicks);
        if (!GuideOmega.isGuideMeLoaded() || hidden.getAsBoolean()) return;
        // EN: Turns by itself until the player drags it, and starts again five seconds after the last drag.
        // PT: Gira sozinha até o jogador arrastar, e volta a girar cinco segundos depois do último arrasto.
        // ZH: 在玩家拖动前自动旋转，最后一次拖动五秒后恢复旋转。
        if (!dragged || System.currentTimeMillis() - lastDrag > 5000) {
            dragged = false;
            yaw = (float) ((System.currentTimeMillis() % 72000L) / 200.0);
        }
        var p = getPosition();
        var s = getSize();
        StructureViewRenderer.draw(g, machine, p.x, p.y, s.width, s.height, yaw, pitch, zoom, centre, scene);
    }

    @Override
    @OnlyIn(Dist.CLIENT)
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (!isMouseOverElement(mouseX, mouseY)) return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
        dragged = true;
        lastDrag = System.currentTimeMillis();
        yaw += (float) dragX * 1.2f;
        pitch = Math.max(-80, Math.min(80, pitch + (float) dragY * 1.2f));
        return true;
    }

    @Override
    @OnlyIn(Dist.CLIENT)
    public boolean mouseWheelMove(double mouseX, double mouseY, double wheel) {
        if (!isMouseOverElement(mouseX, mouseY)) return super.mouseWheelMove(mouseX, mouseY, wheel);
        zoom = Math.max(0.4f, Math.min(4f, zoom * (wheel > 0 ? 1.12f : 1 / 1.12f)));
        return true;
    }
}
