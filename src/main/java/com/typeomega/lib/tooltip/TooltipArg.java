package com.typeomega.lib.tooltip;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

import com.typeomega.lib.lang.Tr;

import java.text.NumberFormat;
import java.util.Locale;

/**
 * Coloured arguments for tooltip lines, following D-410: green for what the player configures, cyan for units
 * and derived values, white for highlighted terms, bold for emphasis such as "NOT".
 */
public final class TooltipArg {

    private TooltipArg() {}

    /** Something the player sets in the controller (green). */
    public static MutableComponent configurable(Object value) {
        return styled(value, ChatFormatting.GREEN);
    }

    /** A unit or a value derived from the balance definition (cyan). */
    public static MutableComponent value(Object value) {
        return styled(value, ChatFormatting.AQUA);
    }

    /** A term the player should notice, such as an item or a buff name (white). */
    public static MutableComponent highlight(Object value) {
        return styled(value, ChatFormatting.WHITE);
    }

    /** Bold emphasis, such as "NOT" in a warning. */
    public static MutableComponent emphasis(Object value) {
        return styled(value, ChatFormatting.BOLD);
    }

    // EN: D-474 colour code, after the new GTNH tooltips but with our own icons; change a colour here and every
    // tooltip in the pack follows.
    // PT: Código de cores da D-474, inspirado nas tooltips novas do GTNH com ícones nossos; mudar uma cor aqui muda
    // todas as tooltips do pack.
    // ZH: D-474 颜色规范，参考 GTNH 新版提示框但使用我们自己的图标；在此修改颜色即可改变整合包内所有提示框。

    /** Parallels (gold). */
    public static MutableComponent parallels(Object value) {
        return icon(TooltipIcon.PARALLELS, value, ChatFormatting.GOLD);
    }

    /** Speed or duration multiplier (dark aqua). */
    public static MutableComponent speed(Object value) {
        return icon(TooltipIcon.SPEED, value, ChatFormatting.DARK_AQUA);
    }

    /** EU, amperage or voltage (aqua). */
    public static MutableComponent eu(Object value) {
        return icon(TooltipIcon.EU, value, ChatFormatting.AQUA);
    }

    /** Heat or temperature (red). */
    public static MutableComponent heat(Object value) {
        return icon(TooltipIcon.HEAT, value, ChatFormatting.RED);
    }

    /** Time (yellow). */
    public static MutableComponent time(Object value) {
        return icon(TooltipIcon.TIME, value, ChatFormatting.YELLOW);
    }

    /** A fluid (blue). */
    public static MutableComponent fluid(Object value) {
        return icon(TooltipIcon.FLUID, value, ChatFormatting.BLUE);
    }

    /** A bonus (green). */
    public static MutableComponent bonus(Object value) {
        return icon(TooltipIcon.BONUS, value, ChatFormatting.GREEN);
    }

    /** A drawback (dark red). */
    public static MutableComponent malus(Object value) {
        return icon(TooltipIcon.MALUS, value, ChatFormatting.DARK_RED);
    }

    /** The machine's unique mechanic the first time it is named (pink, underlined). */
    public static MutableComponent mechanic(Object value) {
        return styled(value, ChatFormatting.LIGHT_PURPLE, ChatFormatting.UNDERLINE);
    }

    /** A Kardashev or Barrow tag, such as "Barrow BV-" (dark purple). */
    public static MutableComponent scale(Object value) {
        return styled(value, ChatFormatting.DARK_PURPLE);
    }

    /** Overclock (yellow star). */
    public static MutableComponent overclock(Object value) {
        return icon(TooltipIcon.OVERCLOCK, value, ChatFormatting.YELLOW);
    }

    /** Perfect overclock (green filled star). */
    public static MutableComponent perfectOverclock(Object value) {
        return icon(TooltipIcon.PERFECT_OVERCLOCK, value, ChatFormatting.GREEN);
    }

    /** An item or fluid of the process (white with a box, or the fluid's own colour with a flask). */
    public static MutableComponent item(Object value) {
        return icon(TooltipIcon.ITEM, value, ChatFormatting.WHITE);
    }

    /** A fluid tinted with its own colour (0xRRGGBB), like GTNH's coloured flasks. */
    public static MutableComponent fluid(Object value, int rgb) {
        return Component.empty().append(TooltipIcon.FLUID_TINT.tinted(rgb))
                .append(component(value).withStyle(net.minecraft.network.chat.Style.EMPTY.withColor(rgb)));
    }

    /** Icon in its own colours, then the value in {@code colour}. */
    public static MutableComponent icon(TooltipIcon icon, Object value, ChatFormatting colour) {
        return Component.empty().append(icon.glyph()).append(component(value).withStyle(colour));
    }

    public static MutableComponent styled(Object value, ChatFormatting... style) {
        return component(value).withStyle(style);
    }

    /**
     * Turns a value into a component: {@link Tr} and {@link Component} are kept translatable, whole numbers get
     * thousands separators, anything else is shown as is.
     */
    static MutableComponent component(Object value) {
        if (value instanceof Tr tr) return tr.component();
        if (value instanceof Component c) return c.copy();
        if (value instanceof Long || value instanceof Integer || value instanceof Short) {
            return Component.literal(NumberFormat.getIntegerInstance(Locale.ROOT).format(value));
        }
        return Component.literal(String.valueOf(value));
    }
}
