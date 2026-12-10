package com.typeomega.lib.tooltip;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;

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

    /** Calibrated 24-bit RGB palette for dark tooltip backgrounds (#100010). */
    public static final int RGB_MALUS = 0xFF5C6C;
    public static final int RGB_SCALE = 0xC084FC;
    public static final int RGB_FLUID = 0x5CAEFF;
    public static final int RGB_SPEED = 0x2DD4BF;
    public static final int RGB_STEAM = 0xF59E0B;
    public static final int RGB_EFFICIENCY = 0x4ADE80;
    public static final int RGB_COIL = 0xFB923C;
    public static final int RGB_CASING = 0xCBD5E1;
    public static final int RGB_THREAD = 0xC084FC;
    public static final int RGB_MODE = 0xFBBF24;
    public static final int RGB_LOCK = 0xFBBF24;
    public static final int RGB_STAR = 0xFDE047;
    public static final int RGB_BIO = 0x4ADE80;
    public static final int RGB_GUIDE = 0xFDE047;
    public static final int RGB_WIRELESS = 0x38BDF8;
    public static final int RGB_LASER = 0xF87171;
    public static final int RGB_MULTI_AMP = 0xFBBF24;

    private static final String[] TIER_NAMES = {
            "ULV", "LV", "MV", "HV", "EV", "IV", "LuV", "ZPM", "UV", "UHV", "UEV", "UIV", "UXV", "OpV", "MAX"
    };
    private static final int[] TIER_COLORS = {
            0x555555, 0xAAAAAA, 0x55FFFF, 0xFFAA00, 0xAA00AA,
            0x5555FF, 0xFF55FF, 0xFF5555, 0x00AAAA, 0xAA0000,
            0x55FF55, 0x00AA00, 0xFFFF55, 0xFFFFFF, 0xFF5555
    };

    /** Parallels (gold). */
    public static MutableComponent parallels(Object value) {
        return icon(TooltipIcon.PARALLELS, value, ChatFormatting.GOLD);
    }

    /** Speed or duration multiplier (calibrated teal). */
    public static MutableComponent speed(Object value) {
        return iconRgb(TooltipIcon.SPEED, value, RGB_SPEED);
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

    /** A fluid (calibrated sky blue). */
    public static MutableComponent fluid(Object value) {
        return iconRgb(TooltipIcon.FLUID, value, RGB_FLUID);
    }

    /** A bonus (green). */
    public static MutableComponent bonus(Object value) {
        return icon(TooltipIcon.BONUS, value, ChatFormatting.GREEN);
    }

    /** A drawback (calibrated coral red). */
    public static MutableComponent malus(Object value) {
        return iconRgb(TooltipIcon.MALUS, value, RGB_MALUS);
    }

    /** The machine's unique mechanic the first time it is named (pink, underlined, with mechanic icon). */
    public static MutableComponent mechanic(Object value) {
        return Component.empty().append(TooltipIcon.MECHANIC.glyph())
                .append(styled(value, ChatFormatting.LIGHT_PURPLE, ChatFormatting.UNDERLINE));
    }

    /** A Kardashev or Barrow tag, such as "Kardashev K-II" (purple-gold gradient for literal strings, RGB for Tr). */
    public static MutableComponent scale(Object value) {
        if (value instanceof String s) {
            return Component.empty().append(TooltipIcon.SCALE.glyph()).append(gradient(s, 0xC084FC, 0xF59E0B));
        }
        return iconRgb(TooltipIcon.SCALE, value, RGB_SCALE);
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
                .append(component(value).withStyle(Style.EMPTY.withColor(rgb)));
    }

    /** Steam usage or pressure (amber). */
    public static MutableComponent steam(Object value) {
        return iconRgb(TooltipIcon.STEAM, value, RGB_STEAM);
    }

    /** Efficiency, EU discount or yield (green). */
    public static MutableComponent efficiency(Object value) {
        return iconRgb(TooltipIcon.EFFICIENCY, value, RGB_EFFICIENCY);
    }

    /** Heating coil requirement or tier (orange). */
    public static MutableComponent coil(Object value) {
        return iconRgb(TooltipIcon.COIL, value, RGB_COIL);
    }

    /** Casing block or tiered casing (silver). */
    public static MutableComponent casing(Object value) {
        return iconRgb(TooltipIcon.CASING, value, RGB_CASING);
    }

    /** Execution threads or sub-tick lines (violet). */
    public static MutableComponent thread(Object value) {
        return iconRgb(TooltipIcon.THREAD, value, RGB_THREAD);
    }

    /** Mode switch label (gold). */
    public static MutableComponent mode(Object value) {
        return iconRgb(TooltipIcon.MODE, value, RGB_MODE);
    }

    /** Mandatory gate or lock condition (amber). */
    public static MutableComponent lock(Object value) {
        return iconRgb(TooltipIcon.LOCK, value, RGB_LOCK);
    }

    /** Stellar / space mechanic (starlight yellow). */
    public static MutableComponent star(Object value) {
        return iconRgb(TooltipIcon.STAR, value, RGB_STAR);
    }

    /** Bio / bees / Agronomica mechanic (leaf green). */
    public static MutableComponent bio(Object value) {
        return iconRgb(TooltipIcon.BIO, value, RGB_BIO);
    }

    /** Guide / EMI / manual tip (yellow). */
    public static MutableComponent guide(Object value) {
        return iconRgb(TooltipIcon.GUIDE, value, RGB_GUIDE);
    }

    /** Wireless energy / hatch (sky blue). */
    public static MutableComponent wireless(Object value) {
        return iconRgb(TooltipIcon.WIRELESS, value, RGB_WIRELESS);
    }

    /** Laser hatch (red). */
    public static MutableComponent laser(Object value) {
        return iconRgb(TooltipIcon.LASER, value, RGB_LASER);
    }

    /** Multi-Amp hatch (gold). */
    public static MutableComponent multiAmp(Object value) {
        return iconRgb(TooltipIcon.MULTI_AMP, value, RGB_MULTI_AMP);
    }

    /** GTCEu voltage tier name coloured with its official tier colour (ULV=0 .. MAX=14, clamped). */
    public static MutableComponent tier(int tier) {
        int clamped = Math.max(0, Math.min(TIER_NAMES.length - 1, tier));
        return tier(clamped, TIER_NAMES[clamped]);
    }

    /** Custom label coloured with the official GTCEu colour for {@code tier} (ULV=0 .. MAX=14, clamped). */
    public static MutableComponent tier(int tier, Object label) {
        int clamped = Math.max(0, Math.min(TIER_COLORS.length - 1, tier));
        Style style = Style.EMPTY.withColor(TIER_COLORS[clamped]);
        if (clamped >= 13) style = style.withBold(true);
        return component(label).withStyle(style);
    }

    /** Static horizontal linear RGB gradient across codepoints of {@code text}. */
    public static MutableComponent gradient(String text, int startRgb, int endRgb) {
        if (text == null || text.isEmpty()) return Component.empty();
        int[] cps = text.codePoints().toArray();
        if (cps.length == 1) {
            return Component.literal(text).withStyle(Style.EMPTY.withColor(startRgb));
        }
        int r0 = (startRgb >> 16) & 0xFF, g0 = (startRgb >> 8) & 0xFF, b0 = startRgb & 0xFF;
        int r1 = (endRgb >> 16) & 0xFF, g1 = (endRgb >> 8) & 0xFF, b1 = endRgb & 0xFF;
        MutableComponent out = Component.empty();
        for (int i = 0; i < cps.length; i++) {
            float t = i / (float) (cps.length - 1);
            int r = Math.round(r0 + (r1 - r0) * t);
            int g = Math.round(g0 + (g1 - g0) * t);
            int b = Math.round(b0 + (b1 - b0) * t);
            int rgb = (r << 16) | (g << 8) | b;
            out.append(Component.literal(new String(Character.toChars(cps[i]))).withStyle(Style.EMPTY.withColor(rgb)));
        }
        return out;
    }

    /** Icon in its own colours, then the value in a 24-bit {@code rgb} colour. */
    public static MutableComponent iconRgb(TooltipIcon icon, Object value, int rgb) {
        return Component.empty().append(icon.glyph()).append(component(value).withStyle(Style.EMPTY.withColor(rgb)));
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
