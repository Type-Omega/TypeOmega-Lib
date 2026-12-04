package com.typeomega.lib.ui.terminal;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;

import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.math.Axis;
import com.typeomega.lib.guide.scene.MultiblockLayerControl;
import com.typeomega.lib.guide.scene.MultiblockSceneTagCompiler;
import com.typeomega.lib.guide.scene.SceneMeshCache;
import org.lwjgl.opengl.GL11;

/**
 * Client side of {@link StructureView}; touches GuideME classes, so it loads only when GuideME is present.
 */
final class StructureViewRenderer {

    private StructureViewRenderer() {}

    static void draw(GuiGraphics g, ResourceLocation machine, int x, int y, int w, int h, float yaw, float pitch,
                     float zoom) {
        draw(g, machine, x, y, w, h, yaw, pitch, zoom, null, null);
    }

    /**
     * Same, then {@code scene} drawn in 3D inside the structure (against its depth), then {@code centre} drawn flat
     * over the middle, sized by the zoom.
     */
    static void draw(GuiGraphics g, ResourceLocation machine, int x, int y, int w, int h, float yaw, float pitch,
                     float zoom, com.lowdragmc.lowdraglib.gui.texture.IGuiTexture centre, SceneOverlay scene) {
        MultiblockLayerControl.CachedShape shape = MultiblockSceneTagCompiler.shape(machine);
        if (shape.entries().isEmpty()) return;
        int minX = Integer.MAX_VALUE, minY = Integer.MAX_VALUE, minZ = Integer.MAX_VALUE;
        int maxX = Integer.MIN_VALUE, maxY = Integer.MIN_VALUE, maxZ = Integer.MIN_VALUE;
        for (var e : shape.entries()) {
            var b = e.pos();
            minX = Math.min(minX, b.getX());
            minY = Math.min(minY, b.getY());
            minZ = Math.min(minZ, b.getZ());
            maxX = Math.max(maxX, b.getX());
            maxY = Math.max(maxY, b.getY());
            maxZ = Math.max(maxZ, b.getZ());
        }
        float cx = (minX + maxX + 1) / 2f, cy = (minY + maxY + 1) / 2f, cz = (minZ + maxZ + 1) / 2f;
        float dx = maxX - minX + 1, dy = maxY - minY + 1, dz = maxZ - minZ + 1;
        // EN: Fit by the largest side (the bounding sphere left the shape small); 0.62 keeps corners inside while
        // it turns.
        // PT: Enquadra pelo maior lado (a esfera envolvente deixava a forma pequena); 0,62 mantém os cantos dentro
        // enquanto gira.
        // ZH: 按最长边适配（包围球会使结构显得过小）；0.62 保证旋转时角落仍在视野内。
        float radius = Math.max(dx, Math.max(dy, dz)) * 0.62f;
        float scale = Math.min(w, h) / (2f * radius) * zoom;

        var pose = g.pose();
        pose.pushPose();
        pose.translate(x + w / 2f, y + h / 2f, 400);
        pose.scale(scale, -scale, scale);
        pose.mulPose(Axis.XP.rotationDegrees(pitch));
        pose.mulPose(Axis.YP.rotationDegrees(yaw));
        pose.translate(-cx, -cy, -cz);
        g.enableScissor(x, y, x + w, y + h);
        // EN: Depth is cleared so the structure sorts itself; the GUI drawn after it does not test against it.
        // PT: A profundidade é limpa para a estrutura se ordenar sozinha; a GUI desenhada depois não testa contra ela.
        // ZH: 清除深度以便结构自身正确排序；之后绘制的 GUI 不与其做深度测试。
        RenderSystem.clear(GL11.GL_DEPTH_BUFFER_BIT, Minecraft.ON_OSX);
        RenderSystem.enableDepthTest();
        var stack = RenderSystem.getModelViewStack();
        stack.pushPose();
        stack.mulPoseMatrix(pose.last().pose());
        RenderSystem.applyModelViewMatrix();
        Lighting.setupFor3DItems();
        try {
            SceneMeshCache.renderIfRegistered(shape.fullLevel());
            if (scene != null) {
                scene.render(new org.joml.Matrix4f(RenderSystem.getModelViewMatrix()),
                        new org.joml.Matrix4f(RenderSystem.getProjectionMatrix()), shape.controller());
            }
        } finally {
            stack.popPose();
            RenderSystem.applyModelViewMatrix();
            RenderSystem.clear(GL11.GL_DEPTH_BUFFER_BIT, Minecraft.ON_OSX);
            pose.popPose();
            if (centre != null) {
                int size = (int) (Math.min(w, h) * 0.22f * zoom);
                g.pose().pushPose();
                g.pose().translate(0, 0, 450);
                centre.draw(g, 0, 0, x + w / 2f - size / 2f, y + h / 2f - size / 2f, size, size);
                g.pose().popPose();
            }
            g.disableScissor();
        }
    }
}
