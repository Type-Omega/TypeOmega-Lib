package com.typeomega.lib.tooltip;

/**
 * Category-coloured tooltip border and background presets for {@code RenderTooltipEvent.Color}.
 * All values are ARGB ({@code 0xAARRGGBB}).
 */
public enum TooltipTheme {

    STEAM(0xF0140D08, 0xFFD97706, 0xFF78350F),
    STEEL(0xF00E1116, 0xFF94A3B8, 0xFF475569),
    ELECTRIC(0xF00B1018, 0xFF38BDF8, 0xFF1E3A8A),
    THERMAL(0xF0160B0A, 0xFFF97316, 0xFF991B1B),
    BIO(0xF00A140E, 0xFF4ADE80, 0xFF166534),
    MEGA(0xF013091A, 0xFFC084FC, 0xFFF59E0B),
    NEXUS_NETWORK(0xF0070D1A, 0xFF22D3EE, 0xFFA855F7),
    TIER_ULV(0xF0101012, 0xFF6E6E6E, 0xFF303030),
    TIER_LV(0xF0101216, 0xFFCBD5E1, 0xFF475569),
    TIER_MV(0xF0091318, 0xFF55FFFF, 0xFF0E7490),
    TIER_HV(0xF0161007, 0xFFFFAA00, 0xFF7C4A03),
    TIER_EV(0xF0130B18, 0xFFC084FC, 0xFF581C87),
    TIER_IV(0xF00A0D1A, 0xFF5555FF, 0xFF1E2880),
    TIER_LUV(0xF0160918, 0xFFFF55FF, 0xFF7A1C7A),
    TIER_ZPM(0xF0180A0B, 0xFFFF5555, 0xFF7F1D1D),
    TIER_UV(0xF0081316, 0xFF00AAAA, 0xFF004D55),
    TIER_UHV(0xF0160809, 0xFFDC2626, 0xFF450A0A),
    TIER_UEV(0xF009140C, 0xFF55FF55, 0xFF14532D),
    TIER_UIV(0xF007120B, 0xFF16A34A, 0xFF052E16),
    TIER_UXV(0xF0161408, 0xFFFFFF55, 0xFF854D0E),
    TIER_OPV(0xF0111318, 0xFFFFFFFF, 0xFF64748B),
    TIER_MAX(0xF0180B0C, 0xFFFF5555, 0xFFF59E0B);

    private static final TooltipTheme[] TIERS = {
            TIER_ULV, TIER_LV, TIER_MV, TIER_HV, TIER_EV,
            TIER_IV, TIER_LUV, TIER_ZPM, TIER_UV, TIER_UHV,
            TIER_UEV, TIER_UIV, TIER_UXV, TIER_OPV, TIER_MAX
    };

    private final int background;
    private final int borderStart;
    private final int borderEnd;

    TooltipTheme(int background, int borderStart, int borderEnd) {
        this.background = background;
        this.borderStart = borderStart;
        this.borderEnd = borderEnd;
    }

    /** Returns the GTCEu tier border theme for {@code tier} (ULV=0 .. MAX=14, clamped). */
    public static TooltipTheme forTier(int tier) {
        int clamped = Math.max(0, Math.min(TIERS.length - 1, tier));
        return TIERS[clamped];
    }

    public int background() {
        return background;
    }

    public int borderStart() {
        return borderStart;
    }

    public int borderEnd() {
        return borderEnd;
    }
}
