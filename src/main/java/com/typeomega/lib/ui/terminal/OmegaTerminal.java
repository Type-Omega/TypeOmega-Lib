package com.typeomega.lib.ui.terminal;

import com.lowdragmc.lowdraglib.gui.texture.ColorRectTexture;
import com.lowdragmc.lowdraglib.gui.texture.GuiTextureGroup;
import com.lowdragmc.lowdraglib.gui.texture.IGuiTexture;
import com.lowdragmc.lowdraglib.gui.texture.ItemStackTexture;
import com.lowdragmc.lowdraglib.gui.texture.TextTexture;
import com.lowdragmc.lowdraglib.gui.util.ClickData;
import com.lowdragmc.lowdraglib.gui.widget.ButtonWidget;
import com.lowdragmc.lowdraglib.gui.widget.ImageWidget;
import com.lowdragmc.lowdraglib.gui.widget.TabButton;
import com.lowdragmc.lowdraglib.gui.widget.TabContainer;
import com.lowdragmc.lowdraglib.gui.widget.WidgetGroup;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

import com.typeomega.lib.lang.Tr;

import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * The Omega Terminal (D-478, D-479): the machine screen of Type Omega and GTNA megastructures. A rounded glass window,
 * a header (item tile, name, "OmegaCorp · division · era", a live status badge and the engineering code), a rail of
 * icon tabs on the left and one page per tab. The era sets the accent ({@link TerminalEra}); {@link #theme()} gives
 * a matching {@code ToolTheme} so the lib's buttons, toggles and panes fit inside the pages.
 * <p>
 * EN: everything is plain widgets and textures (no lambdas that take a GuiGraphics), so the same screen builds on a
 * dedicated server, which assembles it to sync the widgets.
 * PT: tudo é widget e textura comuns (sem lambdas que recebem GuiGraphics), então a mesma tela monta no servidor
 * dedicado, que a constrói para sincronizar os widgets.
 * ZH: 全部使用普通控件和纹理（没有接收 GuiGraphics 的 lambda），因此同一界面可在专用服务器上构建，服务器需要构建它来同步控件。
 */
public final class OmegaTerminal {

    public static final int HEADER = 34, RAIL = 26, GAP = 6, BADGE_W = 74;
    private static final Tr BRAND = Tr.of("typeomegalib.terminal.brand", "OmegaCorp", "OmegaCorp", "OmegaCorp");
    private static final Tr FULLSCREEN = Tr.of("typeomegalib.terminal.fullscreen", "Full screen", "Tela cheia",
            "全屏");

    private final int width, height;
    private final TerminalEra era;
    private final WidgetGroup root;
    private final TabContainer tabs;
    private int tabCount;
    private Supplier<String> titleText = () -> "", subText = () -> "", statusText = () -> "";
    private String codeText = "";
    private FullscreenOverlay overlay;
    private final java.util.List<FullscreenOverlay.Nav> navs = new java.util.ArrayList<>();

    public OmegaTerminal(int width, int height, TerminalEra era) {
        this.width = width;
        this.height = height;
        this.era = era;
        this.root = new WidgetGroup(0, 0, width, height);
        root.addWidget(new ImageWidget(0, 0, width, height, GlassFrame.window(era)));
        this.tabs = new TabContainer(0, 0, width, height);
        root.addWidget(tabs);
    }

    public TerminalEra era() {
        return era;
    }

    public com.typeomega.lib.ui.tool.ToolTheme theme() {
        return era.theme();
    }

    /** Left edge of a page. */
    public int pageX() {
        return GAP + 2 + RAIL + GAP;
    }

    public int pageY() {
        return HEADER + GAP;
    }

    public int pageWidth() {
        return width - pageX() - GAP - 2;
    }

    public int pageHeight() {
        return height - pageY() - GAP - 2;
    }

    /**
     * The header: the machine item, its name, "OmegaCorp · {@code division} · Type N", a status badge (text from the
     * server; colour it with § codes) and the engineering code on the right, such as {@code OC-II-CHM}.
     */
    public OmegaTerminal header(ItemStack icon, Component title, Component division, Supplier<String> status,
                                String code) {
        int tile = 22, tx = GAP + 3, ty = (HEADER - tile) / 2 + 1;
        root.addWidget(new ImageWidget(tx, ty, tile, tile, GlassFrame.box(era.accent, TerminalEra.GLASS)));
        if (!icon.isEmpty()) root.addWidget(new ImageWidget(tx + 3, ty + 3, 16, 16, new ItemStackTexture(icon)));
        int textX = tx + tile + 6, codeW = 70;
        int textW = width - textX - BADGE_W - codeW - 3 * GAP;
        root.addWidget(new ImageWidget(textX, 8, textW, 10, text(title.getString(), 0xFFFFFFFF, textW,
                TextTexture.TextType.LEFT_HIDE)));
        Component sub = Component.empty().append(BRAND.component()).append(" · ").append(division).append(" · ")
                .append(era.typeName().component(era.numeral));
        titleText = title::getString;
        subText = sub::getString;
        statusText = status;
        codeText = code;
        root.addWidget(new ImageWidget(textX, 20, textW, 9, text(sub.getString(), era.accent, textW,
                TextTexture.TextType.LEFT_HIDE)));
        int bx = width - GAP - codeW - GAP - BADGE_W;
        root.addWidget(new ImageWidget(bx, 9, BADGE_W, 16, GlassFrame.box(TerminalEra.LINE, TerminalEra.GLASS)));
        var badge = new TextTexture(status).setWidth(BADGE_W - 6).setType(TextTexture.TextType.HIDE);
        badge.setColor(TerminalEra.TEXT);
        badge.setDropShadow(true);
        root.addWidget(new ImageWidget(bx + 3, 13, BADGE_W - 6, 9, badge));
        root.addWidget(new ImageWidget(width - GAP - codeW - 2, 13, codeW, 9, text(code, era.accent, codeW,
                TextTexture.TextType.RIGHT_HIDE)));
        root.addWidget(new ImageWidget(GAP + 2, HEADER, width - 2 * GAP - 4, 1,
                new ColorRectTexture(TerminalEra.mix(TerminalEra.LINE, era.accent, 0.2))));
        return this;
    }

    /** Adds a tab: an icon button on the rail (its name shows on hover) and the page it opens. */
    public OmegaTerminal tab(TerminalIcon icon, Component name, WidgetGroup page) {
        int x = GAP + 2, y = pageY() + tabCount++ * (RAIL + 4);
        var button = new TabButton(x, y, RAIL, RAIL);
        int dim = TerminalEra.mix(TerminalEra.TEXT, TerminalEra.GLASS, 0.3);
        button.setTexture(tile(icon, TerminalEra.LINE, TerminalEra.GLASS, dim),
                tile(icon, era.accent, TerminalEra.mix(TerminalEra.GLASS, era.accent, 0.22), 0xFFFFFFFF));
        button.setHoverTexture(GlassFrame.box(TerminalEra.mix(TerminalEra.LINE, era.accent, 0.6), 0x00000000));
        button.setHoverTooltips(name);
        page.setSelfPosition(pageX(), pageY());
        page.setSize(pageWidth(), pageHeight());
        tabs.addTab(button, page);
        navs.add(new FullscreenOverlay.Nav(icon, name, () -> tabs.switchTag(page), () -> tabs.focus == page));
        return this;
    }

    /**
     * Adds the full-screen view (D-479: from its button only): a button with the full-screen icon left of the code
     * opens the structure of {@code machine} over the whole screen with {@code cards} on the right. Call after
     * {@link #header}.
     */
    public OmegaTerminal fullscreen(net.minecraft.resources.ResourceLocation machine,
                                    Supplier<java.util.List<FullscreenOverlay.Card>> cards) {
        overlay = new FullscreenOverlay(era, machine, titleText, subText, statusText, codeText, cards);
        int bx = width - GAP - 70 - GAP - BADGE_W - 22;
        var b = new ButtonWidget(bx, 9, 16, 16, GlassFrame.box(TerminalEra.LINE, TerminalEra.GLASS), c -> {
            if (c.isRemote) overlay.show();
        });
        b.setHoverTexture(GlassFrame.box(era.accent, TerminalEra.GLASS));
        b.setHoverTooltips(FULLSCREEN.component());
        root.addWidget(b);
        root.addWidget(new ImageWidget(bx + 3, 12, 10, 10, TerminalIcon.FULLSCREEN.texture(era.accent)));
        return this;
    }

    /** A page with the structure in 3D filling it, turning slowly (drag to turn, scroll to zoom). */
    public WidgetGroup structurePage(net.minecraft.resources.ResourceLocation machine,
                                     com.lowdragmc.lowdraglib.gui.texture.IGuiTexture centre) {
        return structurePage(machine, centre, null);
    }

    /** Same, with {@code scene} drawn in 3D inside the structure (the real render of a star, say). */
    public WidgetGroup structurePage(net.minecraft.resources.ResourceLocation machine,
                                     com.lowdragmc.lowdraglib.gui.texture.IGuiTexture centre, SceneOverlay scene) {
        var page = new WidgetGroup(0, 0, pageWidth(), pageHeight());
        page.addWidget(panel(0, 0, pageWidth(), pageHeight()));
        var full = overlay;
        // EN: The small view stops drawing while the full-screen one covers it: both drew the whole structure
        // every frame.
        // PT: A vista pequena para de desenhar enquanto a tela cheia a cobre: as duas desenhavam a estrutura
        // inteira a cada quadro.
        // ZH: 全屏视图覆盖时小视图停止绘制：此前两者每帧都绘制整个结构。
        page.addWidget(new StructureView(2, 2, pageWidth() - 4, pageHeight() - 4, machine).centre(centre)
                .scene(scene).hiddenWhen(() -> full != null && full.shown()));
        if (overlay != null) overlay.centre(centre).scene(scene);
        return page;
    }

    public WidgetGroup build() {
        if (overlay != null && !root.widgets.contains(overlay)) {
            overlay.nav(java.util.List.copyOf(navs));
            hideViewsUnder(root, overlay);
            root.addWidget(overlay);
        }
        return root;
    }

    // EN: Every 3D view of the pages stops while the full-screen view is open, not only the Structure tab's: a live
    // view left drawing in another tab (Star Lifter Operation) covered the full-screen view with its own pane.
    // PT: Toda vista 3D das páginas para enquanto a tela cheia está aberta, não só a da aba Estrutura: uma vista ao
    // vivo em outra aba (Operação da Star Lifter) cobria a tela cheia com o próprio painel.
    // ZH: 全屏视图打开时，所有页面的 3D 视图都停止绘制，而不仅是结构页：其他页中的实时视图（恒星提升器运行页）曾用自身面板盖住全屏视图。
    private static void hideViewsUnder(WidgetGroup group, FullscreenOverlay full) {
        for (var w : group.widgets) {
            if (w instanceof StructureView view) view.hiddenWhen(view.hiddenCondition(), full::shown);
            else if (w instanceof WidgetGroup g) hideViewsUnder(g, full);
        }
    }

    /** A glass panel to put behind a group of widgets in a page. */
    public ImageWidget panel(int x, int y, int w, int h) {
        return new ImageWidget(x, y, w, h, GlassFrame.panel(era));
    }

    /** A large button: icon on the left, label after it; the action runs on both sides (check isRemote). */
    public WidgetGroup bigButton(TerminalIcon icon, Component label, int x, int y, int w, int h,
                                 Consumer<ClickData> action) {
        var g = new WidgetGroup(x, y, w, h);
        int fill = TerminalEra.mix(TerminalEra.GLASS, era.accent, 0.10);
        var idle = GlassFrame.box(TerminalEra.mix(TerminalEra.LINE, era.accent, 0.5), fill);
        var hover = GlassFrame.box(era.accent, TerminalEra.mix(TerminalEra.GLASS, era.accent, 0.22));
        var b = new ButtonWidget(0, 0, w, h, idle, action);
        b.setHoverTexture(hover);
        g.addWidget(b);
        int s = Math.min(16, h - 6);
        g.addWidget(new ImageWidget(6, (h - s) / 2, s, s, icon.texture(era.accent)));
        g.addWidget(new ImageWidget(6 + s + 5, (h - 8) / 2, w - s - 16, 9, text(label.getString(), 0xFFFFFFFF,
                w - s - 16, TextTexture.TextType.LEFT_HIDE)));
        return g;
    }

    private static IGuiTexture tile(TerminalIcon icon, int line, int fill, int tint) {
        var inset = icon.texture(tint).copy();
        return new GuiTextureGroup(GlassFrame.box(line, fill), new InsetTexture(inset, 5));
    }

    static TextTexture text(String s, int colour, int width, TextTexture.TextType type) {
        var t = new TextTexture(s.replace("%", "%%")).setWidth(width).setType(type);
        t.setColor(colour);
        t.setDropShadow(true);
        return t;
    }

    public static void init() {}
}
