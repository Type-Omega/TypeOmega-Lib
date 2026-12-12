package com.typeomega.lib.tooltip;

/**
 * Immutable configuration for a GLSL shader-rendered text effect.
 */
public final class ShaderTextEffect {

    public static final ShaderTextEffect GRAVITY_LENS = new ShaderTextEffect(0, 1.0f, 0xFFFFFF, 0xFF9933, 0x5522FF, 4);
    public static final ShaderTextEffect MELTING = new ShaderTextEffect(1, 1.0f, 0xFFFFEE, 0xFF8811, 0x771100, 6);
    public static final ShaderTextEffect ARC_PLASMA = new ShaderTextEffect(2, 1.0f, 0xECFFFF, 0x36D0E8, 0x4C3DFF, 4);

    private final int modeId;
    private final float speed;
    private final int color1;
    private final int color2;
    private final int color3;
    private final int extraHeight;

    private ShaderTextEffect(int modeId, float speed, int color1, int color2, int color3, int extraHeight) {
        this.modeId = modeId;
        this.speed = Math.max(0.0f, speed);
        this.color1 = color1;
        this.color2 = color2;
        this.color3 = color3;
        this.extraHeight = Math.max(0, extraHeight);
    }

    public int modeId() {
        return modeId;
    }

    public float speed() {
        return speed;
    }

    public int color1() {
        return color1;
    }

    public int color2() {
        return color2;
    }

    public int color3() {
        return color3;
    }

    public int extraHeight() {
        return extraHeight;
    }

    public ShaderTextEffect withColors(int color1, int color2, int color3) {
        return new ShaderTextEffect(modeId, speed, color1, color2, color3, extraHeight);
    }

    public ShaderTextEffect withSpeed(float speed) {
        return new ShaderTextEffect(modeId, speed, color1, color2, color3, extraHeight);
    }
}
