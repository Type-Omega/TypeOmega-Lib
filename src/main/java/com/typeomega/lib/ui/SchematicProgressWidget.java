package com.typeomega.lib.ui;

import com.lowdragmc.lowdraglib.gui.widget.Widget;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

import java.util.function.DoubleSupplier;

/**
 * Draws one clipped progress stage from the bottom half of a GTNH-style 2-half {@code W x 2H} sprite, without
 * scanning pixels via {@code NativeImage}. Supports sequential multi-stage animations via {@code [start, end]}.
 */
public class SchematicProgressWidget extends Widget {

    /** Default 2-second loop used on EMI / JEI recipe pages. */
    public static final DoubleSupplier EMI_PROGRESS = () -> (System.currentTimeMillis() % 2000L) / 2000.0;

    private final ResourceLocation art;
    private final int texWidth;
    private final int texHeight;
    private final PanelLayout.Stage stage;
    private final DoubleSupplier progress;

    public SchematicProgressWidget(ResourceLocation art, int panelWidth, int panelHeight, PanelLayout.Stage stage,
                                   DoubleSupplier progress) {
        super(0, 0, stage.width(), stage.height());
        this.art = art;
        this.texWidth = panelWidth;
        // EN: 2-half vertical sprite: top half (0..H) is static base, bottom half (H..2H) is the animated mask.
        // PT: Sprite vertical de 2 metades: metade superior (0..H) é a base estática, inferior (H..2H) é a máscara.
        // ZH: 上下双半部分精灵图：上半部分（0..H）为静态底图，下半部分（H..2H）为动画遮罩。
        this.texHeight = panelHeight * 2;
        this.stage = stage;
        this.progress = progress;
        setClientSideWidget();
    }

    /** Maps an overall {@code [0, 1]} progress value onto this stage's {@code [start, end]} window. */
    static double stageProgress(double overall, double start, double end) {
        if (overall <= start || end <= start) return 0.0;
        if (overall >= end) return 1.0;
        return (overall - start) / (end - start);
    }

    @Override
    @OnlyIn(Dist.CLIENT)
    public void drawInBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTicks) {
        double local = stageProgress(progress.getAsDouble(), stage.start(), stage.end());
        if (local <= 0.0) return;

        int w = stage.width();
        int h = stage.height();
        int halfH = texHeight / 2;
        int x0 = getPositionX();
        int y0 = getPositionY();

        int drawX = x0, drawY = y0, clipW = w, clipH = h;
        int srcX = stage.x(), srcY = halfH + stage.y();

        switch (stage.direction()) {
            case RIGHT -> clipW = (int) Math.round(w * local);
            case LEFT -> {
                clipW = (int) Math.round(w * local);
                drawX = x0 + w - clipW;
                srcX = stage.x() + w - clipW;
            }
            case DOWN -> clipH = (int) Math.round(h * local);
            case UP -> {
                clipH = (int) Math.round(h * local);
                drawY = y0 + h - clipH;
                srcY = halfH + stage.y() + h - clipH;
            }
        }
        if (clipW <= 0 || clipH <= 0) return;

        graphics.blit(art, drawX, drawY, clipW, clipH, (float) srcX, (float) srcY, clipW, clipH, texWidth,
                texHeight);
    }
}
