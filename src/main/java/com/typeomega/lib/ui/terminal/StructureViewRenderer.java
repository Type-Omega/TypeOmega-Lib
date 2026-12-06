package com.typeomega.lib.ui.terminal;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.resources.ResourceLocation;

import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexSorting;
import com.mojang.math.Axis;
import com.typeomega.lib.guide.scene.MultiblockLayerControl;
import com.typeomega.lib.guide.scene.MultiblockSceneTagCompiler;
import com.typeomega.lib.guide.scene.SceneMeshCache;
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;

/**
 * Client side of {@link StructureView}; touches GuideME classes, so it loads only when GuideME is present.
 */
public final class StructureViewRenderer {

    private static TextureTarget target;
    /** Blocks between the scene's camera and the structure centre (orthographic, so only the direction matters). */
    private static final float CAMERA_DISTANCE = 512f;

    private StructureViewRenderer() {}

    /** Pastes the 3D view's target over (x, y, w, h); the target's rows run bottom-up. */
    private static void blit(GuiGraphics g, int x, int y, int w, int h) {
        RenderSystem.setShader(GameRenderer::getPositionTexShader);
        RenderSystem.setShaderTexture(0, target.getColorTextureId());
        RenderSystem.enableBlend();
        RenderSystem.blendFunc(GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA);
        RenderSystem.disableDepthTest();
        var m = g.pose().last().pose();
        var buf = Tesselator.getInstance().getBuilder();
        buf.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX);
        buf.vertex(m, x, y + h, 0).uv(0, 0).endVertex();
        buf.vertex(m, x + w, y + h, 0).uv(1, 0).endVertex();
        buf.vertex(m, x + w, y, 0).uv(1, 1).endVertex();
        buf.vertex(m, x, y, 0).uv(0, 1).endVertex();
        BufferUploader.drawWithShader(buf.end());
        RenderSystem.enableDepthTest();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableBlend();
    }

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
        int gs = (int) Math.max(1, Math.round(Minecraft.getInstance().getWindow().getGuiScale()));
        if (!renderTarget(machine, w, h, gs, yaw, pitch, zoom, scene)) return;
        blit(g, x, y, w, h);
        if (centre != null) {
            int size = (int) (Math.min(w, h) * 0.22f * zoom);
            g.pose().pushPose();
            g.pose().translate(0, 0, 450);
            centre.draw(g, 0, 0, x + w / 2f - size / 2f, y + h / 2f - size / 2f, size, size);
            g.pose().popPose();
        }
    }

    /** Renders the structure into {@link #target} ({@code w}x{@code h} units, {@code gs} pixels each). */
    private static boolean renderTarget(ResourceLocation machine, int w, int h, int gs, float yaw, float pitch,
                                        float zoom, SceneOverlay scene) {
        MultiblockLayerControl.CachedShape shape = MultiblockSceneTagCompiler.shape(machine);
        if (shape.entries().isEmpty()) return false;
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
        var mc = Minecraft.getInstance();
        int tw = Math.max(1, w * gs), th = Math.max(1, h * gs);
        // EN: The 3D view is drawn into its own target with a depth buffer, then pasted into the screen. Screens can
        // be drawn into a buffer without depth (Modern UI, LDLib foreground), where blocks and effects were drawn in
        // call order: the star came out over its hull and back blocks over front ones in the full-screen view.
        // PT: A vista 3D é desenhada num alvo próprio com profundidade e depois colada na tela. Telas podem ser
        // desenhadas num buffer sem profundidade (Modern UI, foreground do LDLib), onde blocos e efeitos saíam na
        // ordem das chamadas: a estrela por cima do casco e blocos de trás por cima dos da frente na tela cheia.
        // ZH: 3D 视图先绘制到带深度缓冲的独立渲染目标，再贴到界面上。界面可能绘制在无深度的缓冲中（Modern UI、LDLib 前景层），导致方块与特效按调用顺序叠加：恒星盖在外壳上方，全屏时后方方块覆盖前方方块。
        if (target == null || target.width != tw || target.height != th) {
            if (target != null) target.destroyBuffers();
            target = new TextureTarget(tw, th, true, Minecraft.ON_OSX);
            target.setClearColor(0, 0, 0, 0);
        }
        int prevFbo = GL11.glGetInteger(GL30.GL_FRAMEBUFFER_BINDING);
        int[] vp = new int[4];
        GL11.glGetIntegerv(GL11.GL_VIEWPORT, vp);
        var oldProj = new Matrix4f(RenderSystem.getProjectionMatrix());
        var oldSort = RenderSystem.getVertexSorting();
        // EN: glClear honours the depth write mask: screens can arrive with it off, and the view's depth then kept
        // the last frame's values, so only a thin slice of a turning structure (and no star) passed the depth test.
        // PT: O glClear respeita a máscara de escrita de profundidade: telas podem chegar com ela desligada, e a
        // profundidade da vista guardava a do quadro anterior, então só uma fatia da estrutura girando (e nenhuma
        // estrela) passava no teste de profundidade.
        // ZH: glClear 遵循深度写入掩码：界面可能在其关闭时进入，视图深度因此保留上一帧的值，旋转中的结构只剩一薄片（且没有恒星）通过深度测试。
        RenderSystem.depthMask(true);
        target.clear(Minecraft.ON_OSX);
        target.bindWrite(true);
        RenderSystem.setProjectionMatrix(new Matrix4f().setOrtho(0, w, h, 0, -20000, 20000),
                VertexSorting.ORTHOGRAPHIC_Z);
        var stack = RenderSystem.getModelViewStack();
        stack.pushPose();
        stack.setIdentity();
        stack.translate(w / 2f, h / 2f, 0);
        stack.scale(scale, -scale, scale);
        stack.mulPose(Axis.XP.rotationDegrees(pitch));
        stack.mulPose(Axis.YP.rotationDegrees(yaw));
        stack.translate(-cx, -cy, -cz);
        RenderSystem.applyModelViewMatrix();
        RenderSystem.enableDepthTest();
        RenderSystem.depthFunc(GL11.GL_LEQUAL);
        Lighting.setupFor3DItems();
        try {
            if (scene == null || !scene.drawsStructure()) SceneMeshCache.renderIfRegistered(shape.fullLevel());
            if (scene != null) {
                // EN: Effects add light but write no alpha: the glow over the empty background stays see-through
                // and is added onto the screen when pasted (premultiplied), instead of a dark disc.
                // PT: Efeitos somam luz mas não escrevem alfa: o brilho sobre o fundo vazio continua transparente e
                // é somado à tela ao colar (pré-multiplicado), em vez de um disco escuro.
                // ZH: 特效只叠加光照、不写入 alpha：空背景上的辉光保持透明，粘贴时以预乘方式叠加到界面上，而不是形成暗色圆盘。
                // A scene that draws the structure itself writes alpha like the blocks do.
                if (!scene.drawsStructure()) RenderSystem.colorMask(true, true, true, false);
                // EN: The scene gets a view space in blocks with the camera at its origin, as in the world, looking at
                // the structure from CAMERA_DISTANCE away; the screen placement goes into the projection. Effect
                // shaders aim glows and shade spheres towards the view origin, which here was the panel's corner.
                // PT: A cena recebe um espaço de visão em blocos com a câmera na origem, como no mundo, olhando a
                // estrutura de CAMERA_DISTANCE; o posicionamento na tela vai para a projeção. Os shaders dos
                // efeitos apontam brilhos e sombreiam esferas para a origem da visão, que aqui era o canto do painel.
                // ZH: 场景获得以方块为单位、相机位于原点的视图空间（与世界中一致），从 CAMERA_DISTANCE
                // 处观察结构；屏幕定位放入投影矩阵。特效着色器会把辉光和球体明暗朝向视图原点，而此处原点曾是面板角落。
                var sceneView = new Matrix4f().translate(0, 0, -CAMERA_DISTANCE).rotateX((float) Math.toRadians(pitch))
                        .rotateY((float) Math.toRadians(yaw)).translate(-cx, -cy, -cz);
                var sceneProj = new Matrix4f(RenderSystem.getProjectionMatrix()).translate(w / 2f, h / 2f, 0)
                        .scale(scale, -scale, scale).translate(0, 0, CAMERA_DISTANCE);
                try {
                    scene.render(sceneView, sceneProj, shape.controller());
                } finally {
                    RenderSystem.colorMask(true, true, true, true);
                }
            }
        } finally {
            stack.popPose();
            RenderSystem.applyModelViewMatrix();
            RenderSystem.setProjectionMatrix(oldProj, oldSort);
            GlStateManager._glBindFramebuffer(GL30.GL_FRAMEBUFFER, prevFbo);
            GlStateManager._viewport(vp[0], vp[1], vp[2], vp[3]);
        }
        return true;
    }

    /**
     * The structure of {@code machine} as a picture with a transparent background, {@code size} pixels square, seen
     * from yaw/pitch (degrees): for the website's static structure views (D-482). Call on the render thread.
     */
    public static com.mojang.blaze3d.platform.NativeImage capture(ResourceLocation machine, int size, float yaw,
                                                                  float pitch) {
        if (!renderTarget(machine, size, size, 1, yaw, pitch, 0.74f, null)) return null;
        // Screenshot.takeScreenshot forces alpha to 255; read the colour texture with its alpha instead.
        var img = new com.mojang.blaze3d.platform.NativeImage(target.width, target.height, false);
        RenderSystem.bindTexture(target.getColorTextureId());
        img.downloadTexture(0, false);
        img.flipY();
        return img;
    }
}
