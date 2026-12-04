package com.typeomega.lib.guide.scene;

import com.gregtechceu.gtceu.api.machine.IMachineBlockEntity;
import com.gregtechceu.gtceu.api.machine.feature.multiblock.IMultiController;
import com.gregtechceu.gtceu.api.machine.feature.multiblock.IMultiPart;
import com.gregtechceu.gtceu.api.machine.multiblock.MultiblockControllerMachine;
import com.gregtechceu.gtceu.api.pattern.BlockPattern;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;

import org.jetbrains.annotations.Nullable;

/** Forms GTCEu multiblocks in preview/guide levels so parts receive their formed casing and overlay state. */
public final class MultiblockForming {

    private MultiblockForming() {}

    // EN: GuideME's GuidebookLevel holds real BlockEntities; forming the controller there lets GTCEu's
    // EN: IMultiPart#addedToController update ModelData so hatches render with the controller's casing.
    // PT: O GuidebookLevel do GuideME guarda BlockEntities reais; formar o controlador nele permite que
    // PT: IMultiPart#addedToController atualize o ModelData para as escotilhas usarem a carcaça do controlador.
    // ZH: GuideME 的 GuidebookLevel 持有真实的 BlockEntity；在其中成型控制器可让 IMultiPart#addedToController 更新 ModelData，使仓室显示控制器外壳。
    public static @Nullable IMultiController formInLevel(Level level, Iterable<BlockPos> positions) {
        IMultiController controller = findController(level, positions);
        if (controller == null) return null;
        boolean matched = controller instanceof MultiblockControllerMachine mc && mc.checkPatternWithLock();
        if (!matched) {
            BlockPattern pattern = controller.getPattern();
            matched = pattern != null && pattern.checkPatternAt(controller.getMultiblockState(), true);
        }
        if (matched && !controller.isFormed()) {
            controller.onStructureFormed();
        }
        return controller.isFormed() ? controller : null;
    }

    public static void attachPartsToController(
                                               Level level, Iterable<BlockPos> positions,
                                               @Nullable IMultiController controller) {
        if (controller == null) return;
        for (BlockPos pos : positions) {
            BlockEntity be = level.getBlockEntity(pos);
            if (be instanceof IMachineBlockEntity machineBe && machineBe.getMetaMachine() instanceof IMultiPart part) {
                part.addedToController(controller);
            }
        }
    }

    private static @Nullable IMultiController findController(Level level, Iterable<BlockPos> positions) {
        for (BlockPos pos : positions) {
            BlockEntity be = level.getBlockEntity(pos);
            if (be instanceof IMachineBlockEntity machineBe &&
                    machineBe.getMetaMachine() instanceof IMultiController controller) {
                return controller;
            }
        }
        return null;
    }
}
