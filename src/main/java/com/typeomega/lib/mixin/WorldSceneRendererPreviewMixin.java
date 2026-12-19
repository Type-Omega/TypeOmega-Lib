package com.typeomega.lib.mixin;

import com.lowdragmc.lowdraglib.client.scene.WorldSceneRenderer;

import net.minecraft.core.BlockPos;

import com.typeomega.lib.client.render.StructurePreviewHook;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Set;

/**
 * // EN: Dispatches StructurePreviewHook overlays after WorldSceneRenderer finishes drawing the preview world.
 * // PT: Dispara os overlays do StructurePreviewHook após o WorldSceneRenderer terminar de desenhar o mundo de prévia.
 * // ZH: 在 WorldSceneRenderer 完成预览世界绘制后触发 StructurePreviewHook 叠加特效。
 */
@Mixin(value = WorldSceneRenderer.class, remap = false)
public abstract class WorldSceneRendererPreviewMixin {

    @Shadow
    protected Set<BlockPos> tileEntities;

    @Inject(method = "drawWorld", at = @At("TAIL"))
    private void typeomegalib$renderStructurePreview(CallbackInfo ci) {
        StructurePreviewHook.render((WorldSceneRenderer) (Object) this, this.tileEntities);
    }
}
