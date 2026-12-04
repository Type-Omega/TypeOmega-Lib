package com.typeomega.lib.guide.latex;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;

import guideme.color.SymbolicColor;
import guideme.document.LytRect;
import guideme.document.block.LytBlock;
import guideme.layout.LayoutContext;
import guideme.render.RenderContext;
import guideme.style.ResolvedTextStyle;
import guideme.style.TextAlignment;
import guideme.style.WhiteSpaceMode;

/** GuideME layout block that renders a LaTeX expression or falls back to red source text on syntax errors. */
public final class LytLatex extends LytBlock {

    private static final int DEFAULT_BLOCK_SIZE = 16;
    private static final int DEFAULT_INLINE_SIZE = 11;

    private final String expression;
    private final boolean displayMode;
    private final int fontSize;
    private String errorMessage;

    public LytLatex(String expression, boolean displayMode) {
        this.expression = expression == null ? "" : expression.trim();
        this.displayMode = displayMode;
        this.fontSize = displayMode ? DEFAULT_BLOCK_SIZE : DEFAULT_INLINE_SIZE;
        if (displayMode) {
            setMarginTop(4);
            setMarginBottom(4);
        }
    }

    public String getExpression() {
        return expression;
    }

    public boolean hasError() {
        return errorMessage != null;
    }

    @Override
    protected LytRect computeLayout(LayoutContext context, int x, int y, int availableWidth) {
        if (expression.isEmpty()) {
            return new LytRect(x, y, 0, 0);
        }
        try {
            LatexMeasurer.Dimensions dims = LatexMeasurer.measure(expression, fontSize, displayMode);
            int w = Math.min(dims.logicalWidth(), Math.max(1, availableWidth));
            int h = dims.logicalHeight();
            int drawX = displayMode && availableWidth > w ? x + (availableWidth - w) / 2 : x;
            return new LytRect(drawX, y, w, h);
        } catch (RuntimeException ex) {
            errorMessage = ex.getMessage() != null ? ex.getMessage() : ex.getClass().getSimpleName();
            return new LytRect(x, y, Math.max(40, availableWidth), 12);
        }
    }

    @Override
    protected void onLayoutMoved(int deltaX, int deltaY) {}

    @Override
    public void renderBatch(RenderContext context, MultiBufferSource buffers) {}

    @Override
    public void render(RenderContext context) {
        if (expression.isEmpty()) return;

        if (errorMessage != null) {
            ResolvedTextStyle errorStyle = new ResolvedTextStyle(
                    1f, false, false, false, false, false, Minecraft.DEFAULT_FONT,
                    SymbolicColor.ERROR_TEXT, WhiteSpaceMode.NORMAL,
                    displayMode ? TextAlignment.CENTER : TextAlignment.LEFT, false);
            context.renderText(expression, errorStyle, bounds.x(), bounds.y());
            return;
        }

        int color = SymbolicColor.BODY_TEXT.resolve(context.lightDarkMode());
        try {
            LatexTextureCache.render(context, bounds, expression, fontSize, color, displayMode);
        } catch (RuntimeException ex) {
            errorMessage = ex.getMessage() != null ? ex.getMessage() : ex.getClass().getSimpleName();
        }
    }
}
