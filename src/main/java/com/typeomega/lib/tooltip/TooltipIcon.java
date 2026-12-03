package com.typeomega.lib.tooltip;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceLocation;

/**
 * Pixel icons of the tooltip colour code (D-474), drawn as glyphs of the {@code typeomegalib:tooltip_icons} bitmap
 * font ({@code tools/tooltip_icons.py}): they show in any tooltip, chat line or EMI list and take the colour of the
 * text around them. The order here is the order of the glyphs in the font.
 */
public enum TooltipIcon {

    PARALLELS,
    EU,
    HEAT,
    TIME,
    SPEED,
    FLUID,
    BONUS,
    MALUS,
    OVERCLOCK,
    PERFECT_OVERCLOCK,
    MECHANIC,
    SCALE,
    ITEM,
    POLLUTION,
    GUIDE,
    WARNING;

    public static final ResourceLocation FONT = new ResourceLocation("typeomegalib", "tooltip_icons");

    /** The glyph alone, uncoloured: it takes the colour of the component it is appended to. */
    public MutableComponent glyph() {
        return Component.literal(String.valueOf((char) (0xE000 + ordinal()))).withStyle(Style.EMPTY.withFont(FONT));
    }
}
