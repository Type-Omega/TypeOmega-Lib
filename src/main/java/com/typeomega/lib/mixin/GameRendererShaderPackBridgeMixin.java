package com.typeomega.lib.mixin;

import net.minecraft.client.renderer.GameRenderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.typeomega.lib.client.render.ShaderPackBridge;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * // EN: Flushes deferred 3D effects right after LevelRenderer.renderLevel, once Oculus has written its final
 * composite.
 * // PT: Executa efeitos 3D adiados logo após LevelRenderer.renderLevel, quando o Oculus já escreveu sua imagem final.
 * // ZH: 在 LevelRenderer.renderLevel 之后、Oculus 写入最终合成画面后刷新延迟的 3D 特效。
 */
@Mixin(GameRenderer.class)
public abstract class GameRendererShaderPackBridgeMixin {

    @Inject(method = "renderLevel",
            at = @At(value = "INVOKE",
                     target = "Lnet/minecraft/client/renderer/LevelRenderer;renderLevel(Lcom/mojang/blaze3d/vertex/PoseStack;FJZLnet/minecraft/client/Camera;Lnet/minecraft/client/renderer/GameRenderer;Lnet/minecraft/client/renderer/LightTexture;Lorg/joml/Matrix4f;)V",
                     shift = At.Shift.AFTER))
    private void typeomegalib$drawDeferredEffects(float partialTick, long finishNanos, PoseStack pose,
                                                  CallbackInfo ci) {
        ShaderPackBridge.drawDeferred();
    }
}
