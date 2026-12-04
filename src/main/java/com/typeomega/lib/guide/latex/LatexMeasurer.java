package com.typeomega.lib.guide.latex;

import org.scilab.forge.jlatexmath.TeXConstants;
import org.scilab.forge.jlatexmath.TeXFormula;
import org.scilab.forge.jlatexmath.TeXIcon;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;

/** Pure JLaTeXMath measurement and CPU rasterization, safe on any dist. */
public final class LatexMeasurer {

    public static final int SUPERSAMPLE = 3;

    public record Dimensions(int logicalWidth, int logicalHeight) {}

    private LatexMeasurer() {}

    public static Dimensions measure(String expression, int size, boolean displayMode) {
        TeXFormula formula = new TeXFormula(expression);
        int style = displayMode ? TeXConstants.STYLE_DISPLAY : TeXConstants.STYLE_TEXT;
        TeXIcon icon = formula.createTeXIcon(style, (float) (size * SUPERSAMPLE));
        int logicalW = Math.max(1, Math.round((float) icon.getIconWidth() / SUPERSAMPLE));
        int logicalH = Math.max(1, Math.round((float) icon.getIconHeight() / SUPERSAMPLE));
        return new Dimensions(logicalW, logicalH);
    }

    public static BufferedImage renderToImage(String expression, int size, int colorArgb, boolean displayMode) {
        TeXFormula formula = new TeXFormula(expression);
        int style = displayMode ? TeXConstants.STYLE_DISPLAY : TeXConstants.STYLE_TEXT;
        TeXIcon icon = formula.createTeXIcon(style, (float) (size * SUPERSAMPLE));
        icon.setForeground(new Color(colorArgb, true));

        int width = Math.max(1, icon.getIconWidth());
        int height = Math.max(1, icon.getIconHeight());

        BufferedImage buffered = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = buffered.createGraphics();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        icon.paintIcon(null, g2, 0, 0);
        g2.dispose();
        return buffered;
    }
}
