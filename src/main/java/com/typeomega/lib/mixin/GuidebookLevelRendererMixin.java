package com.typeomega.lib.mixin;

import net.minecraft.client.renderer.MultiBufferSource;

import com.typeomega.lib.guide.scene.SceneMeshCache;
import guideme.scene.GuidebookLevelRenderer;
import guideme.scene.level.GuidebookLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Intercepts {@link GuidebookLevelRenderer#renderContent} for registered multiblock scenes
 * so they draw from cached {@link com.mojang.blaze3d.vertex.VertexBuffer}s instead of
 * re-tessellating every block and running block entity renderers each frame.
 */
@Mixin(value = GuidebookLevelRenderer.class, remap = false)
public abstract class GuidebookLevelRendererMixin {

    @Inject(method = "renderContent", at = @At("HEAD"), cancellable = true)
    private void typeomega$renderCachedContent(
                                               GuidebookLevel level, MultiBufferSource.BufferSource buffers,
                                               CallbackInfo ci) {
        if (SceneMeshCache.renderIfRegistered(level)) {
            ci.cancel();
        }
    }
}
