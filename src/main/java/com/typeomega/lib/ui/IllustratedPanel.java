package com.typeomega.lib.ui;

import com.gregtechceu.gtceu.api.gui.GuiTextures;

import com.lowdragmc.lowdraglib.gui.texture.IGuiTexture;
import com.lowdragmc.lowdraglib.gui.texture.ResourceTexture;
import com.lowdragmc.lowdraglib.gui.widget.Widget;
import com.lowdragmc.lowdraglib.gui.widget.WidgetGroup;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

import org.jetbrains.annotations.Nullable;

import java.util.function.DoubleSupplier;
import java.util.function.Function;

/**
 * An illustrated panel (D-435): the GTCEu bevelled grey background, the picture of the process, the slots and
 * tanks placed inside it and the text lines under it. The same widget serves the EMI recipe page and the machine GUI;
 * only the slot widgets differ, so they come from a factory.
 */
public class IllustratedPanel extends WidgetGroup {

    private final PanelLayout layout;
    private final @Nullable IGuiTexture art;

    public IllustratedPanel(PanelLayout layout, int lines) {
        super(0, 0, layout.panelWidth(), layout.panelHeight(lines));
        this.layout = layout;
        if (layout.art() == null) {
            this.art = null;
        } else {
            var tex = new ResourceTexture(layout.art());
            this.art = layout.animatedArt() ? tex.getSubTexture(0, 0, 1, 0.5) : tex;
        }
    }

    public PanelLayout layout() {
        return layout;
    }

    /** Adds one widget per layout slot; the factory gets the slot and returns a widget, or null to leave it empty. */
    public IllustratedPanel slots(Function<PanelLayout.Slot, @Nullable Widget> factory) {
        for (var slot : layout.slots()) {
            Widget widget = factory.apply(slot);
            if (widget == null) continue;
            widget.setSelfPosition(PanelLayout.PAD + slot.x(), PanelLayout.PAD + slot.y());
            addWidget(widget);
        }
        return this;
    }

    /** Adds a widget at a mark of the layout, sized to it. */
    public IllustratedPanel atMark(String id, Function<PanelLayout.Mark, Widget> factory) {
        for (var mark : layout.marks()) {
            if (!mark.id().equals(id)) continue;
            Widget widget = factory.apply(mark);
            widget.setSelfPosition(PanelLayout.PAD + mark.x(), PanelLayout.PAD + mark.y());
            widget.setSize(mark.width(), mark.height());
            addWidget(widget);
        }
        return this;
    }

    /** Animates every stage (2-half sprites) or legacy {@code flow_} mark using the default 2s EMI loop. */
    public IllustratedPanel flows() {
        return flows(SchematicProgressWidget.EMI_PROGRESS);
    }

    /** Animates every stage (2-half sprites) using {@code progress}, or falls back to legacy {@code flow_} marks. */
    public IllustratedPanel flows(DoubleSupplier progress) {
        if (layout.art() == null) return this;
        if (layout.animatedArt()) {
            for (var stage : layout.stages()) {
                var widget = new SchematicProgressWidget(layout.art(), layout.width(), layout.height(), stage,
                        progress);
                widget.setSelfPosition(PanelLayout.PAD + stage.x(), PanelLayout.PAD + stage.y());
                addWidget(widget);
            }
            return this;
        }
        for (var mark : layout.marks()) {
            if (!mark.id().startsWith(FlowArrowWidget.MARK_PREFIX)) continue;
            var widget = new FlowArrowWidget(layout.art(), mark);
            widget.setSelfPosition(PanelLayout.PAD + mark.x(), PanelLayout.PAD + mark.y());
            addWidget(widget);
        }
        return this;
    }

    /** Puts the text lines under the picture. */
    public IllustratedPanel lines(InfoLinesWidget lines) {
        lines.setSelfPosition(PanelLayout.PAD + 1, layout.linesTop());
        lines.setSize(layout.width() - 2, getSizeHeight() - layout.linesTop() - PanelLayout.PAD);
        addWidget(lines);
        return this;
    }

    @Override
    @OnlyIn(Dist.CLIENT)
    public void drawInBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTicks) {
        int x = getPositionX(), y = getPositionY();
        GuiTextures.BACKGROUND.draw(graphics, mouseX, mouseY, x, y, getSizeWidth(), getSizeHeight());
        if (art != null) {
            art.draw(graphics, mouseX, mouseY, x + PanelLayout.PAD, y + PanelLayout.PAD, layout.width(),
                    layout.height());
        }
        drawWidgetsBackground(graphics, mouseX, mouseY, partialTicks);
    }
}
