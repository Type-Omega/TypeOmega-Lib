package com.typeomega.lib.ui.terminal;

import com.lowdragmc.lowdraglib.gui.texture.IGuiTexture;
import com.lowdragmc.lowdraglib.gui.texture.ResourceTexture;

import net.minecraft.resources.ResourceLocation;

/**
 * Line icons of the Omega Terminal, one 32x32 white glyph each in {@code textures/gui/terminal_icons.png}
 * ({@code tools/terminal_icons.py}); tinted when drawn. The order here is the order in the atlas.
 */
public enum TerminalIcon {

    OPERATION,
    TELEMETRY,
    MANUAL,
    STAR,
    LINKS,
    FULLSCREEN,
    DOSSIER,
    POWER,
    WARNING,
    STRUCTURE,
    BUDGET,
    CHART,
    SETTINGS,
    BACK,
    ORBIT;

    public static final ResourceLocation ATLAS = new ResourceLocation("typeomegalib",
            "textures/gui/terminal_icons.png");

    /** The icon tinted with {@code argb}. */
    public IGuiTexture texture(int argb) {
        float w = 1f / values().length;
        return new ResourceTexture(ATLAS, ordinal() * w, 0, w, 1).setColor(argb);
    }
}
