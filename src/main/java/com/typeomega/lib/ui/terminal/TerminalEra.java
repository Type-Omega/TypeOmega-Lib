package com.typeomega.lib.ui.terminal;

import com.typeomega.lib.lang.Tr;
import com.typeomega.lib.ui.tool.ToolTheme;
import com.typeomega.lib.ui.tool.ToolTheme.ButtonColours;

/**
 * The Kardashev era of a machine, which sets the Omega Terminal accent (D-479): Type 0 amber, I cyan, II gold, III
 * violet, Ω white. The glass panels stay the same night blue in every era, so only the accent tells them apart.
 */
public enum TerminalEra {

    TYPE_0("0", 0xFFF2A33A),
    TYPE_I("I", 0xFF28C8F0),
    TYPE_II("II", 0xFFE8C14A),
    TYPE_III("III", 0xFFB07CFF),
    OMEGA("Ω", 0xFFE8F1FF);

    /** Night-blue glass shared by every era. */
    public static final int GLASS = 0xFF0E1626, GLASS_DEEP = 0xFF080D18, LINE = 0xFF22324B, TEXT = 0xFFDFE8F5;
    public static final int OK = 0xFF4FD27A, WARN = 0xFFF2A33A, ERR = 0xFFFF6B6B;

    private static final Tr TYPE = Tr.of("typeomegalib.terminal.era", "Type %s", "Tipo %s", "%s 型");

    /** Roman numeral of the era, as in engineering codes ({@code OC-II-CHM}). */
    public final String numeral;
    public final int accent;
    private ToolTheme theme;

    TerminalEra(String numeral, int accent) {
        this.numeral = numeral;
        this.accent = accent;
    }

    public Tr typeName() {
        return TYPE;
    }

    /** A flat {@link ToolTheme} for this era, so the lib's buttons, toggles and panes follow the terminal. */
    public ToolTheme theme() {
        if (theme == null) theme = build();
        return theme;
    }

    private ToolTheme build() {
        int card = mix(GLASS, LINE, 0.45), slot = GLASS_DEEP;
        int border = mix(LINE, accent, 0.35), dim = mix(TEXT, GLASS, 0.32), muted = mix(TEXT, GLASS, 0.55);
        ButtonColours normal = new ButtonColours(card, mix(card, accent, 0.18), GLASS, border, accent, TEXT);
        ButtonColours primary = new ButtonColours(mix(GLASS, accent, 0.30), mix(GLASS, accent, 0.45),
                mix(GLASS, accent, 0.20), accent, 0xFFFFFFFF, 0xFFFFFFFF);
        ButtonColours danger = new ButtonColours(0xFF3A1414, 0xFF5A1C1C, 0xFF2A0E0E, 0xFFDC4A4A, 0xFFFF8A8A,
                0xFFFFD6D6);
        ButtonColours success = new ButtonColours(0xFF123A28, 0xFF185034, 0xFF0C2A1C, OK, 0xFF9AF5B8, 0xFFE8FFF0);
        ButtonColours disabled = new ButtonColours(slot, slot, slot, LINE, LINE, muted);
        ButtonColours tab = new ButtonColours(GLASS, card, card, LINE, border, dim);
        ButtonColours tabActive = new ButtonColours(mix(GLASS, accent, 0.22), mix(GLASS, accent, 0.22),
                mix(GLASS, accent, 0.22), accent, accent, 0xFFFFFFFF);
        return new ToolTheme("terminal_" + name().toLowerCase(java.util.Locale.ROOT), true, true, 6, 30,
                TEXT, dim, muted, TEXT, accent,
                GLASS_DEEP, GLASS, card, slot,
                0xFF04070D, LINE, border, accent, mix(accent, 0xFFFFFFFF, 0.35),
                OK, WARN, ERR, 0xFFF08AE0, 0xFF5FC7EE,
                normal, primary, danger, success, disabled, tab, tabActive);
    }

    /** Mixes two ARGB colours: {@code t} = 0 gives {@code a}, 1 gives {@code b}. */
    public static int mix(int a, int b, double t) {
        int r = 0xFF000000;
        for (int s = 0; s < 24; s += 8) {
            int ca = (a >> s) & 0xFF, cb = (b >> s) & 0xFF;
            r |= ((int) Math.round(ca + (cb - ca) * t) & 0xFF) << s;
        }
        return r;
    }

    public static void init() {}
}
