package com.typeomega.lib.mixin;

import com.mojang.blaze3d.shaders.BlendMode;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * // EN: Exposes BlendMode's cached lastApplied so custom GL passes restore RenderSystem's cache cleanly.
 * // PT: Expõe o lastApplied em cache do BlendMode para passes GL customizados restaurarem o cache do RenderSystem.
 * // ZH: 暴露 BlendMode 的 lastApplied 缓存，使自定义 GL 通道能够干净地恢复 RenderSystem 状态。
 */
@Mixin(BlendMode.class)
public interface BlendModeAccessor {

    @Accessor("lastApplied")
    static BlendMode typeomegalib$getLastApplied() {
        throw new AssertionError();
    }

    @Accessor("lastApplied")
    static void typeomegalib$setLastApplied(BlendMode mode) {
        throw new AssertionError();
    }
}
