package com.typeomega.lib.tooltip;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceLocation;

/**
 * Icons of the tooltip colour code (D-474), drawn as 32x32 coloured glyphs of the {@code typeomegalib:tooltip_icons}
 * bitmap font ({@code tools/tooltip_icons.py}) shown 8 pixels tall: they show in any tooltip, chat line or EMI list.
 * The order here is the order of the glyphs in the font.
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
    WARNING,
    /** Flask with a white liquid, tinted with a fluid's own colour. */
    FLUID_TINT,
    STEAM,
    WIRELESS,
    LASER,
    MULTI_AMP,
    COIL,
    CASING,
    THREAD,
    MODE,
    EFFICIENCY,
    LOCK,
    STAR,
    BIO;

    public static final ResourceLocation FONT = new ResourceLocation("typeomegalib", "tooltip_icons");

    /** The glyph in white, so it keeps its own colours whatever the text around it. */
    public MutableComponent glyph() {
        return tinted(0xFFFFFF);
    }

    /** The glyph multiplied by {@code rgb} (for {@link #FLUID_TINT}: the fluid's colour). */
    public MutableComponent tinted(int rgb) {
        return Component.literal(String.valueOf((char) (0xE000 + ordinal())))
                .withStyle(Style.EMPTY.withFont(FONT).withColor(rgb));
    }
}
