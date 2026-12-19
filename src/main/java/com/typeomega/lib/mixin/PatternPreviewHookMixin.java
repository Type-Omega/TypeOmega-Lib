package com.typeomega.lib.mixin;

import com.gregtechceu.gtceu.api.gui.widget.PatternPreviewWidget;
import com.gregtechceu.gtceu.api.machine.feature.multiblock.IMultiController;

import com.lowdragmc.lowdraglib.gui.widget.SceneWidget;

import com.typeomega.lib.client.render.StructurePreviewHook;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * // EN: Tracks the active controller and layer == -1 formed state on PatternPreviewWidget scenes.
 * // PT: Rastreia o controlador ativo e o estado formado (layer == -1) nas cenas do PatternPreviewWidget.
 * // ZH: 追踪 PatternPreviewWidget 场景中的当前控制器与完整成型状态（layer == -1）。
 */
@Mixin(value = PatternPreviewWidget.class, remap = false)
public abstract class PatternPreviewHookMixin {

    @Shadow
    private SceneWidget sceneWidget;

    @Shadow
    public int layer;

    @Shadow
    public PatternPreviewWidget.MBPattern[] patterns;

    @Shadow
    private int index;

    @Inject(method = "setupScene", at = @At("TAIL"))
    private void typeomegalib$onSetupScene(PatternPreviewWidget.MBPattern pattern, CallbackInfo ci) {
        if (this.sceneWidget == null) return;
        IMultiController ctrl = pattern == null ? null :
                ((PatternPreviewMbPatternAccessor) (Object) pattern).typeomegalib$controllerBase();
        StructurePreviewHook.bind(this.sceneWidget.getRenderer(), ctrl, this.layer == -1);
    }

    @Inject(method = "onFormedSwitch", at = @At("TAIL"))
    private void typeomegalib$onFormedSwitch(boolean isFormed, CallbackInfo ci) {
        if (this.sceneWidget == null) return;
        IMultiController ctrl = null;
        if (this.patterns != null && this.index >= 0 && this.index < this.patterns.length) {
            PatternPreviewWidget.MBPattern pattern = this.patterns[this.index];
            if (pattern != null) {
                ctrl = ((PatternPreviewMbPatternAccessor) (Object) pattern).typeomegalib$controllerBase();
            }
        }
        StructurePreviewHook.bind(this.sceneWidget.getRenderer(), ctrl, this.layer == -1);
    }
}
