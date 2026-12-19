package com.typeomega.lib.client.render;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.typeomega.lib.TypeOmegaLib;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;

/**
 * // EN: Shared Oculus (Iris) shader-pack bridge: detects active packs/shadow passes, defers world effects past the
 * // pack's final composite, and blits pre-translucent depth into the main target before drawing.
 * // PT: Ponte compartilhada para shader packs Oculus (Iris): detecta packs/passadas de sombra, adia efeitos de mundo
 * // para depois do composite final do pack e copia o depth pré-translúcido para o alvo principal antes de desenhar.
 * // ZH: 共享的 Oculus (Iris) 光影包桥接：检测激活的光影包与阴影通道，将世界特效延迟到最终合成之后，并在绘制前拷贝半透明前深度。
 */
@OnlyIn(Dist.CLIENT)
public final class ShaderPackBridge {

    private static final List<Runnable> DEFERRED = new ArrayList<>();
    private static final List<Runnable> POST = new ArrayList<>();

    private static boolean apiLooked;
    private static Method getInstance;
    private static Method isShaderPackInUse;
    private static Method isRenderingShadowPass;

    private static boolean depthLooked;
    private static Method pipelineManager;
    private static Method getPipelineNullable;
    private static Field renderTargets;
    private static Method getDepthNoTranslucents;
    private static Method getTextureId;
    private static int readFbo;

    private ShaderPackBridge() {}

    public static boolean inUse() {
        ensureApi();
        if (isShaderPackInUse == null) return false;
        try {
            return (boolean) isShaderPackInUse.invoke(getInstance.invoke(null));
        } catch (ReflectiveOperationException | LinkageError e) {
            isShaderPackInUse = null;
            return false;
        }
    }

    public static boolean shadowPass() {
        ensureApi();
        if (isRenderingShadowPass == null) return false;
        try {
            return (boolean) isRenderingShadowPass.invoke(getInstance.invoke(null));
        } catch (ReflectiveOperationException | LinkageError e) {
            isRenderingShadowPass = null;
            return false;
        }
    }

    public static void defer(Runnable draw) {
        DEFERRED.add(draw);
    }

    public static void deferPost(Runnable postDraw) {
        POST.add(postDraw);
    }

    /**
     * // EN: Compensates Oculus post-tonemap daylight/nighttime exposure for opaque custom meshes.
     * // PT: Compensa a exposição pós-tonemap do Oculus entre dia e noite para malhas opacas customizadas.
     * // ZH: 补偿 Oculus 色调映射后的昼夜曝光，使自定义不透明网格自然响应光照。
     */
    public static float skyExposure(ClientLevel level, float partialTick) {
        if (!inUse() || !level.dimensionType().hasSkyLight() || level.getSkyFlashTime() > 0) return 1.0f;
        float sky = level.getSkyDarken(partialTick);
        float t = Math.max(0.0f, Math.min(1.0f, (sky - 0.20f) / 0.80f));
        float smooth = t * t * (3.0f - 2.0f * t);
        return 0.31f + (1.0f - 0.31f) * smooth;
    }

    public static void drawDeferred() {
        if (DEFERRED.isEmpty() && POST.isEmpty()) return;
        try (var guard = RenderStateGuard.capture()) {
            var main = Minecraft.getInstance().getMainRenderTarget();
            copyPackDepth(main);
            main.bindWrite(false);
            for (var draw : DEFERRED) draw.run();
            for (var post : POST) post.run();
        } catch (RuntimeException e) {
            TypeOmegaLib.LOGGER.warn("Deferred 3D effects failed under shader pack", e);
        } finally {
            DEFERRED.clear();
            POST.clear();
        }
    }

    private static void ensureApi() {
        if (apiLooked) return;
        apiLooked = true;
        try {
            Class<?> api = Class.forName("net.irisshaders.iris.api.v0.IrisApi");
            getInstance = api.getMethod("getInstance");
            isShaderPackInUse = api.getMethod("isShaderPackInUse");
            isRenderingShadowPass = api.getMethod("isRenderingShadowPass");
        } catch (ReflectiveOperationException | LinkageError e) {
            isShaderPackInUse = null;
            isRenderingShadowPass = null;
        }
    }

    private static void copyPackDepth(RenderTarget main) {
        try {
            if (!depthLooked) {
                depthLooked = true;
                pipelineManager = Class.forName("net.irisshaders.iris.Iris").getMethod("getPipelineManager");
                getPipelineNullable = Class.forName("net.irisshaders.iris.pipeline.PipelineManager")
                        .getMethod("getPipelineNullable");
                renderTargets = Class.forName("net.irisshaders.iris.pipeline.IrisRenderingPipeline")
                        .getDeclaredField("renderTargets");
                renderTargets.setAccessible(true);
                getDepthNoTranslucents = Class.forName("net.irisshaders.iris.targets.RenderTargets")
                        .getMethod("getDepthTextureNoTranslucents");
                getTextureId = Class.forName("net.irisshaders.iris.targets.DepthTexture").getMethod("getTextureId");
            }
            if (getTextureId == null) return;
            Object pipeline = getPipelineNullable.invoke(pipelineManager.invoke(null));
            if (pipeline == null || !renderTargets.getDeclaringClass().isInstance(pipeline)) return;
            int depthTex = (int) getTextureId.invoke(getDepthNoTranslucents.invoke(renderTargets.get(pipeline)));
            if (readFbo == 0) readFbo = GL30.glGenFramebuffers();
            GL30.glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, readFbo);
            GL30.glFramebufferTexture2D(GL30.GL_READ_FRAMEBUFFER, GL30.GL_DEPTH_ATTACHMENT, GL11.GL_TEXTURE_2D,
                    depthTex, 0);
            GL30.glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, main.frameBufferId);
            GL30.glBlitFramebuffer(0, 0, main.width, main.height, 0, 0, main.width, main.height,
                    GL11.GL_DEPTH_BUFFER_BIT, GL11.GL_NEAREST);
            GL30.glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, 0);
        } catch (ReflectiveOperationException | LinkageError | ClassCastException e) {
            getTextureId = null;
        }
    }
}
