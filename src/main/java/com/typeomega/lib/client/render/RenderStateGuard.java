package com.typeomega.lib.client.render;

import net.minecraft.client.renderer.ShaderInstance;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.shaders.BlendMode;
import com.mojang.blaze3d.systems.RenderSystem;
import com.typeomega.lib.mixin.BlendModeAccessor;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL14;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;
import org.lwjgl.system.MemoryStack;

/**
 * // EN: AutoCloseable OpenGL state guard for custom 3D passes; prevents VAO/VBO/FBO/BlendMode leaks under Oculus and
 * ImmediatelyFast.
 * // PT: Guarda AutoCloseable de estado OpenGL para passes 3D customizados; evita vazamentos de VAO/VBO/FBO/BlendMode
 * sob Oculus e ImmediatelyFast.
 * // ZH: 自定义 3D 渲染通道的 AutoCloseable OpenGL 状态守卫；防止在 Oculus 与 ImmediatelyFast 下泄漏 VAO/VBO/FBO/BlendMode。
 */
@OnlyIn(Dist.CLIENT)
public final class RenderStateGuard implements AutoCloseable {

    private final ShaderInstance shader = RenderSystem.getShader();
    private final int program = GL11.glGetInteger(GL20.GL_CURRENT_PROGRAM);
    private final boolean shaderActive = shader != null && shader.getId() == program;
    private final BlendMode blendMode = BlendModeAccessor.typeomegalib$getLastApplied();
    private final boolean red, green, blue, alpha;
    private final boolean depth = GL11.glIsEnabled(GL11.GL_DEPTH_TEST);
    private final boolean depthMask = GL11.glGetBoolean(GL11.GL_DEPTH_WRITEMASK);
    private final int depthFunc = GL11.glGetInteger(GL11.GL_DEPTH_FUNC);
    private final boolean blend = GL11.glIsEnabled(GL11.GL_BLEND);
    private final int srcRgb = GL11.glGetInteger(GL14.GL_BLEND_SRC_RGB);
    private final int dstRgb = GL11.glGetInteger(GL14.GL_BLEND_DST_RGB);
    private final int srcAlpha = GL11.glGetInteger(GL14.GL_BLEND_SRC_ALPHA);
    private final int dstAlpha = GL11.glGetInteger(GL14.GL_BLEND_DST_ALPHA);
    private final boolean cull = GL11.glIsEnabled(GL11.GL_CULL_FACE);
    private final int cullFace = GL11.glGetInteger(GL11.GL_CULL_FACE_MODE);
    private final int drawFbo = GL11.glGetInteger(GL30.GL_DRAW_FRAMEBUFFER_BINDING);
    private final int readFbo = GL11.glGetInteger(GL30.GL_READ_FRAMEBUFFER_BINDING);
    private final int vao = GL11.glGetInteger(GL30.GL_VERTEX_ARRAY_BINDING);
    private final int arrayBuffer = GL11.glGetInteger(GL15.GL_ARRAY_BUFFER_BINDING);
    private final int elementBuffer = GL11.glGetInteger(GL15.GL_ELEMENT_ARRAY_BUFFER_BINDING);
    private final int activeTexture = GlStateManager._getActiveTexture();
    private final int[] boundTextures = new int[3];
    private final int[] shaderTextures = new int[3];

    private RenderStateGuard() {
        try (var stack = MemoryStack.stackPush()) {
            var mask = stack.malloc(4);
            GL11.glGetBooleanv(GL11.GL_COLOR_WRITEMASK, mask);
            red = mask.get(0) != 0;
            green = mask.get(1) != 0;
            blue = mask.get(2) != 0;
            alpha = mask.get(3) != 0;
        }
        for (int i = 0; i < boundTextures.length; i++) {
            GlStateManager._activeTexture(GL13.GL_TEXTURE0 + i);
            boundTextures[i] = GL11.glGetInteger(GL11.GL_TEXTURE_BINDING_2D);
            shaderTextures[i] = RenderSystem.getShaderTexture(i);
        }
        GlStateManager._activeTexture(activeTexture);
        if (shaderActive) {
            shader.clear();
        }
    }

    public static RenderStateGuard capture() {
        return new RenderStateGuard();
    }

    @Override
    public void close() {
        GlStateManager._glBindVertexArray(vao);
        GlStateManager._glBindBuffer(GL15.GL_ARRAY_BUFFER, arrayBuffer);
        GlStateManager._glBindBuffer(GL15.GL_ELEMENT_ARRAY_BUFFER, elementBuffer);
        com.mojang.blaze3d.vertex.BufferUploader.invalidate();
        GlStateManager._glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, drawFbo);
        GlStateManager._glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, readFbo);

        for (int i = 0; i < boundTextures.length; i++) {
            RenderSystem.setShaderTexture(i, shaderTextures[i]);
            GlStateManager._activeTexture(GL13.GL_TEXTURE0 + i);
            GlStateManager._bindTexture(boundTextures[i]);
        }
        GlStateManager._activeTexture(activeTexture);

        RenderSystem.setShader(() -> shader);
        if (shaderActive) {
            shader.apply();
        } else if (program != 0) {
            GlStateManager._glUseProgram(program);
        }

        if (depth) RenderSystem.enableDepthTest();
        else RenderSystem.disableDepthTest();
        RenderSystem.depthFunc(depthFunc);
        RenderSystem.depthMask(depthMask);

        RenderSystem.blendFuncSeparate(srcRgb, dstRgb, srcAlpha, dstAlpha);
        if (blend) RenderSystem.enableBlend();
        else RenderSystem.disableBlend();

        if (cull) RenderSystem.enableCull();
        else RenderSystem.disableCull();
        GL11.glCullFace(cullFace);

        RenderSystem.colorMask(red, green, blue, alpha);
        BlendModeAccessor.typeomegalib$setLastApplied(blendMode);
    }
}
