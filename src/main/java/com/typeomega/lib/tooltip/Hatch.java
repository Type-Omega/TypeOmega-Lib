package com.typeomega.lib.tooltip;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

import com.typeomega.lib.lang.Tr;

/** Special hatches a multiblock accepts, listed in the green "Supports ...!" line. */
public enum Hatch {

    MULTI_AMP(Tr.of("typeomegalib.tooltip.hatch.multi_amp", "Multi-Amp", "Multi-Amp", "多安"), TooltipIcon.MULTI_AMP),
    LASER(Tr.of("typeomegalib.tooltip.hatch.laser", "Laser Hatches", "Escotilhas Laser", "激光仓"), TooltipIcon.LASER),
    WIRELESS(Tr.of("typeomegalib.tooltip.hatch.wireless", "Wireless Hatches", "Escotilhas sem Fio", "无线仓"),
            TooltipIcon.WIRELESS);

    private final Tr name;
    private final TooltipIcon icon;

    Hatch(Tr name, TooltipIcon icon) {
        this.name = name;
        this.icon = icon;
    }

    public Tr text() {
        return name;
    }

    public TooltipIcon icon() {
        return icon;
    }

    /** Hatch name preceded by its icon glyph. */
    public MutableComponent formatted() {
        return Component.empty().append(icon.glyph()).append(name.component());
    }
}
