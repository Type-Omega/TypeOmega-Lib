package com.typeomega.lib.guide.scene;

import com.gregtechceu.gtceu.api.machine.feature.multiblock.IMultiController;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import com.typeomega.lib.guide.GuideTexts;
import guideme.color.SymbolicColor;
import guideme.document.LytRect;
import guideme.document.block.LytBlock;
import guideme.document.interaction.InteractiveElement;
import guideme.layout.LayoutContext;
import guideme.render.RenderContext;
import guideme.scene.CameraSettings;
import guideme.scene.GuidebookScene;
import guideme.scene.LytGuidebookScene;
import guideme.scene.level.GuidebookLevel;
import guideme.style.ResolvedTextStyle;
import guideme.style.TextAlignment;
import guideme.style.WhiteSpaceMode;
import guideme.ui.GuideUiHost;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/** Layer selector bar (- / + / All) rendered above a {@link LytGuidebookScene} to inspect multiblocks by Y-slice. */
public final class MultiblockLayerControl extends LytBlock implements InteractiveElement {

    public record BlockEntry(BlockPos pos, BlockState state) {}

    public record CachedShape(
                              GuidebookLevel fullLevel,
                              List<BlockEntry> entries,
                              int minY,
                              int maxY,
                              @Nullable IMultiController controller,
                              int visible) {}

    private static final int BAR_HEIGHT = 16;
    private static final int BTN_SIZE = 14;
    private static final int ALL_BTN_WIDTH = 34;
    private static final int GAP = 4;

    private final CachedShape shape;
    private final LytGuidebookScene targetScene;

    private Integer selectedY; // null = All layers
    private LytRect minusBounds = LytRect.empty();
    private LytRect plusBounds = LytRect.empty();
    private LytRect allBounds = LytRect.empty();

    public MultiblockLayerControl(CachedShape shape, LytGuidebookScene targetScene) {
        this.shape = shape;
        this.targetScene = targetScene;
        setMarginBottom(4);
    }

    @Override
    protected LytRect computeLayout(LayoutContext context, int x, int y, int availableWidth) {
        int cy = y + (BAR_HEIGHT - BTN_SIZE) / 2;
        minusBounds = new LytRect(x, cy, BTN_SIZE, BTN_SIZE);
        plusBounds = new LytRect(minusBounds.right() + GAP, cy, BTN_SIZE, BTN_SIZE);
        allBounds = new LytRect(plusBounds.right() + GAP, cy, ALL_BTN_WIDTH, BTN_SIZE);
        return new LytRect(x, y, Math.max(120, availableWidth), BAR_HEIGHT);
    }

    @Override
    protected void onLayoutMoved(int deltaX, int deltaY) {
        minusBounds = minusBounds.move(deltaX, deltaY);
        plusBounds = plusBounds.move(deltaX, deltaY);
        allBounds = allBounds.move(deltaX, deltaY);
    }

    @Override
    public void renderBatch(RenderContext context, MultiBufferSource buffers) {}

    @Override
    public void render(RenderContext context) {
        ResolvedTextStyle btnStyle = new ResolvedTextStyle(
                1f, false, false, false, false, false, Minecraft.DEFAULT_FONT,
                SymbolicColor.BODY_TEXT, WhiteSpaceMode.NORMAL, TextAlignment.CENTER, false);
        ResolvedTextStyle labelStyle = new ResolvedTextStyle(
                1f, false, false, false, false, false, Minecraft.DEFAULT_FONT,
                SymbolicColor.BODY_TEXT, WhiteSpaceMode.NORMAL, TextAlignment.LEFT, false);

        drawButton(context, minusBounds, "-", btnStyle);
        drawButton(context, plusBounds, "+", btnStyle);
        drawButton(context, allBounds, I18n.get(GuideTexts.LAYER_ALL.key()), btnStyle);

        String label;
        if (selectedY == null) {
            label = I18n.get(GuideTexts.LAYER_SHOW_ALL.key());
        } else {
            int current = (selectedY - shape.minY()) + 1;
            int total = (shape.maxY() - shape.minY()) + 1;
            label = I18n.get(GuideTexts.LAYER_CURRENT.key(), current, total);
        }
        context.renderText(label, labelStyle, allBounds.right() + GAP * 2, bounds.y() + 4);
    }

    private static void drawButton(RenderContext context, LytRect rect, String text, ResolvedTextStyle style) {
        context.fillRect(rect, SymbolicColor.BLOCKQUOTE_BACKGROUND);
        context.renderTextCenteredIn(text, style, rect);
    }

    @Override
    public boolean mouseClicked(GuideUiHost screen, int x, int y, int button) {
        if (button != 0) return false;
        if (minusBounds.contains(x, y)) {
            stepLayer(-1);
            return true;
        }
        if (plusBounds.contains(x, y)) {
            stepLayer(1);
            return true;
        }
        if (allBounds.contains(x, y)) {
            if (selectedY != null) {
                selectedY = null;
                applyLayer();
            }
            return true;
        }
        return false;
    }

    /** Opens on the middle layer: for shapes too big to redraw whole every frame. */
    public void startAtMiddleLayer() {
        if (shape.minY() > shape.maxY()) return;
        selectedY = (shape.minY() + shape.maxY()) / 2;
        applyLayer();
    }

    private void stepLayer(int delta) {
        if (shape.minY() > shape.maxY()) return;
        if (selectedY == null) {
            selectedY = delta > 0 ? shape.minY() : shape.maxY();
        } else {
            int next = Math.max(shape.minY(), Math.min(shape.maxY(), selectedY + delta));
            if (next == selectedY) return;
            selectedY = next;
        }
        applyLayer();
    }

    private void applyLayer() {
        GuidebookLevel level;
        if (selectedY == null) {
            level = shape.fullLevel();
        } else {
            level = new GuidebookLevel();
            int targetY = selectedY;
            List<BlockPos> layerPositions = new ArrayList<>();
            for (BlockEntry entry : shape.entries()) {
                if (entry.pos().getY() == targetY) {
                    level.setBlock(entry.pos(), entry.state(), Block.UPDATE_ALL);
                    layerPositions.add(entry.pos());
                }
            }
            MultiblockForming.attachPartsToController(level, layerPositions, shape.controller());
            SceneMeshCache.register(level,
                    new net.minecraft.resources.ResourceLocation("typeomega", "layer_" + targetY), layerPositions);
        }
        GuidebookScene scene = new GuidebookScene(level, new CameraSettings());
        scene.centerScene();
        targetScene.setScene(scene);
    }
}
