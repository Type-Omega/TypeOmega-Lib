package com.typeomega.lib.ui.terminal;

import com.lowdragmc.lowdraglib.gui.widget.Widget;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

import com.typeomega.lib.guide.GuideOmega;
import com.typeomega.lib.lang.Tr;

import java.util.List;
import java.util.function.Supplier;

/**
 * Full-screen view of an Omega Terminal (D-479: opened only from its button): the structure in 3D over the whole
 * screen, the header across the top, glass cards of live data on the right and the controls at the bottom. Hidden
 * until shown; while shown it takes every click, drag and scroll.
 */
public class FullscreenOverlay extends Widget {

    static final Tr HINT = Tr.of("typeomegalib.terminal.fullscreen_hint", "Drag to turn · scroll to zoom · ✕ closes",
            "Arraste para girar · role para aproximar · ✕ fecha", "拖动旋转 · 滚轮缩放 · ✕ 关闭");
    static final Tr STRUCTURE = Tr.of("typeomegalib.terminal.structure", "Structure", "Estrutura", "结构");

    private final TerminalEra era;
    private final ResourceLocation machine;
    private final Supplier<String> title, subtitle, status;
    private final String code;
    private final Supplier<List<Card>> cards;
    private boolean shown;
    private com.lowdragmc.lowdraglib.gui.texture.IGuiTexture centre;

    /** A texture drawn over the middle of the structure, such as the star a megastructure holds. */
    public FullscreenOverlay centre(com.lowdragmc.lowdraglib.gui.texture.IGuiTexture texture) {
        this.centre = texture;
        return this;
    }

    private SceneOverlay scene;

    /** Drawn in 3D inside the structure, such as the real render of the star a megastructure holds. */
    public FullscreenOverlay scene(SceneOverlay overlay) {
        this.scene = overlay;
        return this;
    }

    private float yaw = 30, pitch = 22, zoom = 1;
    private long lastDrag;

    /** A card on the right: a title and its lines (§ colour codes allowed). */
    public record Card(String title, List<String> lines) {}

    /** A tab of the terminal listed on the left: picking it closes the full-screen view on that tab. */
    public record Nav(TerminalIcon icon, Component name, Runnable open, java.util.function.BooleanSupplier current) {}

    private List<Nav> nav = List.of();

    void nav(List<Nav> entries) {
        this.nav = entries;
    }

    public FullscreenOverlay(TerminalEra era, ResourceLocation machine, Supplier<String> title,
                             Supplier<String> subtitle, Supplier<String> status, String code,
                             Supplier<List<Card>> cards) {
        super(0, 0, 0, 0);
        this.era = era;
        this.machine = machine;
        this.title = title;
        this.subtitle = subtitle;
        this.status = status;
        this.code = code;
        this.cards = cards;
    }

    public void show() {
        shown = true;
    }

    public boolean shown() {
        return shown;
    }

    @Override
    public boolean isMouseOverElement(double mouseX, double mouseY) {
        return shown;
    }

    @Override
    @OnlyIn(Dist.CLIENT)
    public void drawInForeground(GuiGraphics g, int mouseX, int mouseY, float partialTicks) {
        if (!shown) return;
        var mc = Minecraft.getInstance();
        var font = mc.font;
        int sw = mc.getWindow().getGuiScaledWidth(), sh = mc.getWindow().getGuiScaledHeight();
        g.pose().pushPose();
        g.pose().translate(0, 0, 600);
        g.fillGradient(0, 0, sw, sh, 0xFF060B16, 0xFF0A1424);
        // A faint grid behind the structure, like a drafting table.
        for (int gx = 0; gx < sw; gx += 24) g.fill(gx, 0, gx + 1, sh, 0x0A5FC7EE);
        for (int gy = 0; gy < sh; gy += 24) g.fill(0, gy, sw, gy + 1, 0x0A5FC7EE);
        g.pose().popPose();
        if (System.currentTimeMillis() - lastDrag > 5000)
            yaw = (float) ((System.currentTimeMillis() % 90000L) / 250.0);
        int cardW = Math.min(190, sw / 4);
        if (GuideOmega.isGuideMeLoaded()) {
            g.pose().pushPose();
            g.pose().translate(0, 0, 610);
            StructureViewRenderer.draw(g, machine, nav.isEmpty() ? 8 : 136, 44, sw - cardW - (nav.isEmpty() ? 24 : 152),
                    sh - 70, yaw, pitch, zoom, centre, scene);
            g.pose().popPose();
        }
        g.pose().pushPose();
        g.pose().translate(0, 0, 900);
        GlassFrame.window(era).draw(g, mouseX, mouseY, 6, 6, sw - 12, 34);
        g.drawString(font, title.get(), 16, 12, 0xFFFFFFFF, true);
        g.drawString(font, subtitle.get(), 16, 24, era.accent, true);
        String st = status.get();
        int stw = font.width(st) + 14, closeX = sw - 30;
        int codeX = closeX - 8 - font.width(code);
        GlassFrame.box(TerminalEra.LINE, TerminalEra.GLASS).draw(g, mouseX, mouseY, codeX - 12 - stw, 13, stw, 16);
        g.drawString(font, st, codeX - 12 - stw + 7, 17, TerminalEra.TEXT, true);
        g.drawString(font, code, codeX, 17, era.accent, true);
        boolean overClose = mouseX >= closeX && mouseX < closeX + 18 && mouseY >= 12 && mouseY < 30;
        GlassFrame.box(overClose ? era.accent : TerminalEra.LINE, TerminalEra.GLASS).draw(g, mouseX, mouseY,
                closeX, 12, 18, 18);
        g.drawString(font, "✕", closeX + 6, 17, overClose ? 0xFFFFFFFF : TerminalEra.TEXT, false);
        int navW = 118, ny = 46;
        for (Nav n : nav) {
            boolean cur = n.current().getAsBoolean();
            boolean over = mouseX >= 10 && mouseX < 10 + navW && mouseY >= ny && mouseY < ny + 22;
            GlassFrame
                    .box(cur ? era.accent :
                            over ? TerminalEra.mix(TerminalEra.LINE, era.accent, 0.6) : TerminalEra.LINE,
                            cur ? TerminalEra.mix(TerminalEra.GLASS, era.accent, 0.22) : TerminalEra.GLASS)
                    .draw(g, mouseX, mouseY, 10, ny, navW, 22);
            n.icon().texture(cur ? 0xFFFFFFFF : era.accent).draw(g, mouseX, mouseY, 15, ny + 4, 14, 14);
            g.drawString(font, n.name().getString(), 34, ny + 7, cur ? 0xFFFFFFFF : TerminalEra.TEXT, true);
            ny += 26;
        }
        int cy = 46, cx = sw - cardW - 10;
        for (Card card : cards.get()) {
            int ch = 22 + card.lines().size() * 11;
            if (cy + ch > sh - 26) break;
            GlassFrame.panel(era).draw(g, mouseX, mouseY, cx, cy, cardW, ch);
            g.drawString(font, card.title(), cx + 8, cy + 7, era.accent, true);
            int ly = cy + 20;
            for (String line : card.lines()) {
                g.drawString(font, font.plainSubstrByWidth(line, cardW - 16), cx + 8, ly, TerminalEra.TEXT, true);
                ly += 11;
            }
            cy += ch + 6;
        }
        String hint = HINT.component().getString();
        g.drawString(font, STRUCTURE.component().getString(), 14, sh - 16, era.accent, true);
        g.drawString(font, hint, sw / 2 - font.width(hint) / 2, sh - 16, 0xFF8FA6C0, true);
        g.pose().popPose();
    }

    @Override
    @OnlyIn(Dist.CLIENT)
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (!shown) return false;
        int sw = Minecraft.getInstance().getWindow().getGuiScaledWidth();
        if (mouseX >= sw - 30 && mouseX < sw - 12 && mouseY >= 12 && mouseY < 30) shown = false;
        int ny = 46;
        for (Nav n : nav) {
            if (mouseX >= 10 && mouseX < 128 && mouseY >= ny && mouseY < ny + 22) {
                n.open().run();
                shown = false;
            }
            ny += 26;
        }
        return true;
    }

    @Override
    @OnlyIn(Dist.CLIENT)
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (!shown) return false;
        lastDrag = System.currentTimeMillis();
        yaw += (float) dragX * 1.0f;
        pitch = Math.max(-80, Math.min(80, pitch + (float) dragY));
        return true;
    }

    @Override
    @OnlyIn(Dist.CLIENT)
    public boolean mouseWheelMove(double mouseX, double mouseY, double wheel) {
        if (!shown) return false;
        zoom = Math.max(0.4f, Math.min(5f, zoom * (wheel > 0 ? 1.12f : 1 / 1.12f)));
        return true;
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        return shown;
    }

    public static void init() {}
}
