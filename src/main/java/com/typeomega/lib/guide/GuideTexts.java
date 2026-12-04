package com.typeomega.lib.guide;

import com.typeomega.lib.lang.Tr;

/** Translations for GuideOmega keybindings and tooltips. */
public final class GuideTexts {

    public static final Tr KEY_CATEGORY = Tr.of("typeomegalib.key.category.guide", "Type Omega", "Type Omega",
            "Type Omega");

    public static final Tr KEY_OPEN_GUIDE = Tr.of(
            "typeomegalib.key.open_guide",
            "Hold [G] to Open Guide",
            "Segure [G] para Abrir Guia",
            "按住 [G] 打开指南");

    public static final Tr TOOLTIP_HOLD_G = Tr.of(
            "typeomegalib.guide.tooltip.hold_g",
            "Hold [%s] to open guide",
            "Segure [%s] para abrir o guia",
            "按住 [%s] 打开指南");

    public static final Tr SCENE_MISSING_MACHINE = Tr.of(
            "typeomegalib.guide.scene.missing_machine",
            "Unknown multiblock machine: %s",
            "Máquina multibloco desconhecida: %s",
            "未知的多方块机器: %s");

    public static final Tr LAYER_ALL = Tr.of("typeomegalib.guide.scene.layer_all", "All", "Todas", "全部");

    public static final Tr LAYER_CURRENT = Tr.of(
            "typeomegalib.guide.scene.layer_current",
            "Layer: %d / %d",
            "Camada: %d / %d",
            "层: %d / %d");

    public static final Tr LAYER_SHOW_ALL = Tr.of(
            "typeomegalib.guide.scene.layer_show_all",
            "Layer: All",
            "Camada: Todas",
            "层: 全部");

    private GuideTexts() {}

    /** Declares the texts so datagen sees them on every side. */
    public static void init() {}
}
