package com.typeomega.lib.mixin;

import com.gregtechceu.gtceu.api.gui.widget.PatternPreviewWidget;
import com.gregtechceu.gtceu.api.machine.feature.multiblock.IMultiController;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * // EN: Reads the preview pattern's controller instance for StructurePreviewHook.
 * // PT: Lê a instância do controlador da prévia de padrão para o StructurePreviewHook.
 * // ZH: 读取预览模板的控制器实例以供 StructurePreviewHook 使用。
 */
@Mixin(value = PatternPreviewWidget.MBPattern.class, remap = false)
public interface PatternPreviewMbPatternAccessor {

    @Accessor("controllerBase")
    IMultiController typeomegalib$controllerBase();
}
