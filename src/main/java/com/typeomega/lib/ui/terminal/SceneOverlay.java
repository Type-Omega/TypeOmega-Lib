package com.typeomega.lib.ui.terminal;

import com.gregtechceu.gtceu.api.machine.feature.multiblock.IMultiController;

import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;

/**
 * Something drawn in 3D inside a {@link StructureView} or {@link FullscreenOverlay}, in the structure's own block
 * coordinates and against its depth: the real render of the star or black hole a megastructure holds, instead of a
 * flat picture over it.
 */
@FunctionalInterface
public interface SceneOverlay {

    /**
     * @param modelView  block coordinates of the shown structure to view space, in blocks, with the camera at the
     *                   origin looking down -Z (as in the world)
     * @param projection the screen projection
     * @param controller the controller placed in the shown structure (its position and facing), if it formed
     */
    void render(Matrix4f modelView, Matrix4f projection, @Nullable IMultiController controller);
}
