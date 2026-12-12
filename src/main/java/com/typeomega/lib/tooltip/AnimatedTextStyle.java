package com.typeomega.lib.tooltip;

import net.minecraft.Util;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;

import java.util.Objects;

/**
 * Per-character 24-bit RGB animated text styling for item names, tooltips, and HUD labels.
 */
public final class AnimatedTextStyle {

    public enum Mode {
        WAVE,
        SHIMMER,
        PULSE,
        RAINBOW
    }

    public static final AnimatedTextStyle ECHOITE = wave(0.9, 10.0, true, 0x117C9C, 0x36D0E8, 0xECFFFF, 0x7058FF,
            0x19A8C7);
    public static final AnimatedTextStyle COSMIC = wave(0.7, 12.0, true, 0x6A3DF0, 0xE040FB, 0xFFD54F, 0x40E0D0);
    public static final AnimatedTextStyle SOLAR = shimmer(0xE88B1A, 0xFFF7D6, 0.85, 3.2, true);
    public static final AnimatedTextStyle VOID = pulse(0.6, true, 0x3A245C, 0x7C4DFF, 0xC084FC);
    public static final AnimatedTextStyle PRISMATIC = rainbow(0.6, 14.0, true);

    private final Mode mode;
    private final double speed;
    private final double wavelength;
    private final boolean bold;
    private final int[] colors;

    private AnimatedTextStyle(Mode mode, double speed, double wavelength, boolean bold, int... colors) {
        this.mode = Objects.requireNonNull(mode, "mode");
        this.speed = speed;
        this.wavelength = Math.max(1.0, wavelength);
        this.bold = bold;
        this.colors = colors.clone();
    }

    public static AnimatedTextStyle wave(double speed, double wavelength, boolean bold, int... colors) {
        if (colors == null || colors.length < 2) {
            throw new IllegalArgumentException("wave requires at least 2 colors");
        }
        return new AnimatedTextStyle(Mode.WAVE, speed, wavelength, bold, colors);
    }

    public static AnimatedTextStyle shimmer(int baseRgb, int highlightRgb, double speed, double width, boolean bold) {
        return new AnimatedTextStyle(Mode.SHIMMER, speed, width, bold, baseRgb, highlightRgb);
    }

    public static AnimatedTextStyle pulse(double speed, boolean bold, int... colors) {
        if (colors == null || colors.length < 2) {
            throw new IllegalArgumentException("pulse requires at least 2 colors");
        }
        return new AnimatedTextStyle(Mode.PULSE, speed, 1.0, bold, colors);
    }

    public static AnimatedTextStyle rainbow(double speed, double wavelength, boolean bold) {
        return new AnimatedTextStyle(Mode.RAINBOW, speed, wavelength, bold);
    }

    public MutableComponent format(String text) {
        return format(text, Util.getMillis(), false, this.bold);
    }

    public MutableComponent format(String text, long timeMs) {
        return format(text, timeMs, false, this.bold);
    }

    public MutableComponent format(Component original) {
        Objects.requireNonNull(original, "original");
        Style baseStyle = original.getStyle();
        boolean useBold = this.bold || baseStyle.isBold();
        boolean useItalic = baseStyle.isItalic();
        return format(original.getString(), Util.getMillis(), useItalic, useBold);
    }

    private MutableComponent format(String text, long timeMs, boolean italic, boolean useBold) {
        Objects.requireNonNull(text, "text");
        MutableComponent out = Component.empty();
        if (text.isEmpty()) return out;

        double timeSec = (timeMs / 1000.0) * speed;
        int len = text.length();
        for (int i = 0; i < len; i++) {
            char ch = text.charAt(i);
            int rgb = colorAt(i, len, timeSec);
            Style style = Style.EMPTY
                    .withColor(TextColor.fromRgb(rgb))
                    .withBold(useBold)
                    .withItalic(italic);
            out.append(Component.literal(String.valueOf(ch)).withStyle(style));
        }
        return out;
    }

    private int colorAt(int index, int len, double timeSec) {
        return switch (mode) {
            case WAVE -> {
                double phase = positiveMod((index / wavelength) - timeSec, 1.0);
                yield sampleCyclic(colors, phase);
            }
            case SHIMMER -> {
                double period = len + wavelength * 4.0;
                double pos = positiveMod(timeSec * 12.0, period) - wavelength * 2.0;
                double dist = Math.abs(index - pos);
                double t = Math.max(0.0, 1.0 - dist / wavelength);
                double smooth = t * t * (3.0 - 2.0 * t);
                yield lerpRgb(colors[0], colors[1], smooth);
            }
            case PULSE -> {
                double phase = 0.5 - 0.5 * Math.cos(timeSec * Math.PI * 2.0);
                yield sampleLinear(colors, phase);
            }
            case RAINBOW -> {
                float hue = (float) positiveMod((index / wavelength) - timeSec, 1.0);
                yield hsvToRgb(hue, 0.85f, 1.0f);
            }
        };
    }

    private static double positiveMod(double value, double mod) {
        double r = value % mod;
        return r < 0 ? r + mod : r;
    }

    private static int sampleCyclic(int[] stops, double t) {
        double scaled = t * stops.length;
        int i0 = (int) Math.floor(scaled) % stops.length;
        int i1 = (i0 + 1) % stops.length;
        double frac = scaled - Math.floor(scaled);
        return lerpRgb(stops[i0], stops[i1], frac);
    }

    private static int sampleLinear(int[] stops, double t) {
        if (t <= 0.0) return stops[0];
        if (t >= 1.0) return stops[stops.length - 1];
        double scaled = t * (stops.length - 1);
        int i0 = (int) Math.floor(scaled);
        int i1 = Math.min(i0 + 1, stops.length - 1);
        double frac = scaled - i0;
        return lerpRgb(stops[i0], stops[i1], frac);
    }

    private static int lerpRgb(int a, int b, double t) {
        int r = (int) Math.round(((a >> 16) & 0xFF) * (1.0 - t) + ((b >> 16) & 0xFF) * t);
        int g = (int) Math.round(((a >> 8) & 0xFF) * (1.0 - t) + ((b >> 8) & 0xFF) * t);
        int bl = (int) Math.round((a & 0xFF) * (1.0 - t) + (b & 0xFF) * t);
        return (clamp255(r) << 16) | (clamp255(g) << 8) | clamp255(bl);
    }

    private static int clamp255(int v) {
        return Math.max(0, Math.min(255, v));
    }

    private static int hsvToRgb(float h, float s, float v) {
        float hh = (h - (float) Math.floor(h)) * 6.0f;
        int sector = (int) Math.floor(hh);
        float f = hh - sector;
        float p = v * (1.0f - s);
        float q = v * (1.0f - s * f);
        float t = v * (1.0f - s * (1.0f - f));
        float r, g, b;
        switch (sector % 6) {
            case 0 -> {
                r = v;
                g = t;
                b = p;
            }
            case 1 -> {
                r = q;
                g = v;
                b = p;
            }
            case 2 -> {
                r = p;
                g = v;
                b = t;
            }
            case 3 -> {
                r = p;
                g = q;
                b = v;
            }
            case 4 -> {
                r = t;
                g = p;
                b = v;
            }
            default -> {
                r = v;
                g = p;
                b = q;
            }
        }
        return (Math.round(r * 255.0f) << 16) | (Math.round(g * 255.0f) << 8) | Math.round(b * 255.0f);
    }
}
