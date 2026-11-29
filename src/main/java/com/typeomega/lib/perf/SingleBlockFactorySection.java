package com.typeomega.lib.perf;

import com.gregtechceu.gtceu.api.GTValues;
import com.gregtechceu.gtceu.api.blockentity.PipeBlockEntity;
import com.gregtechceu.gtceu.api.capability.recipe.IO;
import com.gregtechceu.gtceu.api.machine.MachineDefinition;
import com.gregtechceu.gtceu.api.machine.MetaMachine;
import com.gregtechceu.gtceu.api.machine.SimpleTieredMachine;
import com.gregtechceu.gtceu.common.data.GTItems;
import com.gregtechceu.gtceu.common.data.GTMachines;
import com.gregtechceu.gtceu.common.machine.electric.BatteryBufferMachine;
import com.gregtechceu.gtceu.common.machine.electric.TransformerMachine;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.fluids.FluidStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Random;

/**
 * Places standalone single-blocks (LV-ZPM across all active families), multi-step machine chains,
 * and transformer/generator/battery/pipe bays for {@code /typeomegalib bench factory}.
 */
public final class SingleBlockFactorySection {

    private SingleBlockFactorySection() {}

    public static int placeStandaloneSector(ServerLevel level, BlockPos origin, FactoryProfile profile,
                                            RecipeCatalog catalog, Random rng, FactorySavedData data,
                                            int[] powerCounter, int[] logisticsCounter) {
        List<String> families = catalog.activeSingleBlockFamilies();
        if (families.isEmpty()) return 0;

        int target = profile.singleBlockCount();
        int placed = 0;
        int bayIdx = 0;
        int cols = 24;
        // EN: 4 machines cluster around 1 central cable block (UP, NORTH, SOUTH, EAST) so bay draw stays
        // <= 4A and IV/LuV/ZPM machines never brown out.
        // PT: 4 maquinas orbitam 1 cabo central (UP, NORTH, SOUTH, EAST) para manter o consumo <= 4A
        // e evitar falta de energia em IV/LuV/ZPM.
        // ZH: 4 台机器环绕 1 个中心线缆方块（上/北/南/东），使每组电流 <= 4A，防止 IV/LuV/ZPM 欠压。
        BlockPos[] offsets = {
                new BlockPos(0, 2, 0),
                new BlockPos(0, 1, -1),
                new BlockPos(0, 1, 1),
                new BlockPos(1, 1, 0)
        };
        Direction[][] inputDirs = {
                { Direction.UP, Direction.NORTH, Direction.SOUTH },
                { Direction.NORTH, Direction.DOWN, Direction.WEST },
                { Direction.SOUTH, Direction.DOWN, Direction.WEST },
                { Direction.EAST, Direction.DOWN, Direction.NORTH }
        };
        Direction[] frontDirs = { Direction.WEST, Direction.EAST, Direction.EAST, Direction.SOUTH };

        while (placed < target) {
            int bayCount = Math.min(4, target - placed);
            int bx = origin.getX() + (bayIdx % cols) * 8;
            int bz = origin.getZ() + (bayIdx / cols) * 8;
            BlockPos bayPos = new BlockPos(bx, origin.getY(), bz);
            forceChunks(level, bayPos, 6, 6);

            int tier = GTValues.LV + (bayIdx % 7);
            boolean useGenerators = (bayIdx % 5) < 2 && tier <= GTValues.HV &&
                    powerCounter[0] + 3 <= profile.powerCount();

            placeBayPower(level, bayPos, tier, useGenerators, catalog, powerCounter);

            Block cable = MachineSetupHelper.cableBlockForTier(tier);
            BlockPos cablePos = bayPos.offset(0, 1, 0);
            MachineSetupHelper.placePipeConnected(level, cablePos, cable,
                    Direction.UP, Direction.DOWN, Direction.NORTH, Direction.SOUTH, Direction.EAST);
            logisticsCounter[0]++;

            for (int i = 0; i < bayCount; i++) {
                MachineDefinition def = null;
                for (int offset = 0; offset < families.size(); offset++) {
                    String family = families.get((placed + offset) % families.size());
                    MachineDefinition[] defs = catalog.singleBlockFamily(family);
                    if (defs != null && defs[tier] != null &&
                            !catalog.specsForSingleBlock(defs[tier], tier).isEmpty()) {
                        def = defs[tier];
                        break;
                    }
                }
                if (def == null) {
                    int famIdx = (placed + rng.nextInt(families.size())) % families.size();
                    def = pickTieredDef(catalog.singleBlockFamily(families.get(famIdx)), tier);
                }
                if (def == null) continue;

                int actualTier = def.getTier();
                List<RecipeCatalog.Spec> specs = catalog.specsForSingleBlock(def, actualTier);
                if (specs.isEmpty()) continue;

                boolean wantOc = (placed % 10) < 3 && actualTier >= GTValues.MV;
                RecipeCatalog.Spec spec = pickRecipe(specs, actualTier, wantOc, placed);

                BlockPos mPos = bayPos.offset(offsets[i]);
                if (actualTier != tier) {
                    mPos = bayPos.offset(i * 2 - 2, 4, 0);
                    MachineSetupHelper.placeCreativeEnergy(level, mPos.below(), actualTier, 4);
                }
                MachineSetupHelper.setFreshBlock(level, mPos, def.getBlock().defaultBlockState());
                MetaMachine mm = MachineSetupHelper.getMetaMachine(level, mPos);
                if (mm != null) {
                    if (mm instanceof SimpleTieredMachine st) {
                        st.setFrontFacing(frontDirs[i]);
                    }
                    if (def.getId().getPath().contains("rock_crusher")) {
                        MachineSetupHelper.setFreshBlock(level, mPos.relative(inputDirs[i][0]),
                                Blocks.WATER.defaultBlockState());
                        MachineSetupHelper.setFreshBlock(level, mPos.relative(inputDirs[i][1]),
                                Blocks.LAVA.defaultBlockState());
                    } else {
                        attachCreativeInputs(level, mPos, spec, inputDirs[i]);
                    }
                    MachineSetupHelper.seedMachineInputs(mm, spec, true);
                    data.addMachine(mPos, "singleblock", def.getId().toString());
                    placed++;
                }
            }
            bayIdx++;
        }
        return placed;
    }

    public static int placeChainedSector(ServerLevel level, BlockPos origin, FactoryProfile profile,
                                         RecipeCatalog catalog, FactorySavedData data,
                                         int[] powerCounter, int[] logisticsCounter) {
        List<RecipeCatalog.ChainTemplate> chains = catalog.buildChainTemplates(120);
        if (chains.isEmpty()) return 0;

        int target = profile.chainedCount();
        int placed = 0;
        int chainIdx = 0;
        int cols = 12;

        while (placed < target) {
            RecipeCatalog.ChainTemplate tpl = chains.get(chainIdx % chains.size());
            int stepCount = Math.min(tpl.steps().size(), target - placed);
            int cx = origin.getX() + (chainIdx % cols) * 10;
            int cz = origin.getZ() - (chainIdx / cols) * 6;
            BlockPos base = new BlockPos(cx, origin.getY(), cz);
            forceChunks(level, base, 8, 5);

            int bayTier = Math.max(GTValues.LV, tpl.steps().get(0).machine().getTier());
            MachineSetupHelper.placeCreativeEnergy(level, base, Math.min(GTValues.ZPM, bayTier + 1), 16);
            powerCounter[0]++;

            for (int s = 0; s < stepCount; s++) {
                RecipeCatalog.ChainStep step = tpl.steps().get(s);
                int tier = step.machine().getTier();
                MachineDefinition def = step.machine();
                // EN: Overclock step 0 by +2/+1 tiers so upstream runs >= 2x faster than downstream.
                // PT: Faz overclock na etapa 0 em +2/+1 tiers para manter o buffer da etapa seguinte cheio.
                // ZH: 为第 0 级机器提高 1-2 个电压等级以保证下游持续满料运转。
                if (s == 0 && tier < GTValues.ZPM) {
                    String path = def.getId().getPath();
                    String fam = path.substring(GTValues.VN[tier].toLowerCase(Locale.ROOT).length() + 1);
                    MachineDefinition[] famDefs = catalog.singleBlockFamily(fam);
                    if (famDefs != null) {
                        int wantTier = Math.min(GTValues.ZPM, tier + 2);
                        if (famDefs[wantTier] != null) def = famDefs[wantTier];
                        else if (famDefs[Math.min(GTValues.ZPM, tier + 1)] != null)
                            def = famDefs[Math.min(GTValues.ZPM, tier + 1)];
                    }
                }
                int mTier = def.getTier();
                BlockPos mPos = base.offset(s * 2, 2, 0);
                MachineSetupHelper.placeCreativeEnergy(level, mPos.below(), mTier, 4);
                powerCounter[0]++;

                MachineSetupHelper.setFreshBlock(level, mPos, def.getBlock().defaultBlockState());
                MetaMachine mm = MachineSetupHelper.getMetaMachine(level, mPos);
                if (mm instanceof SimpleTieredMachine simple) {
                    simple.setFrontFacing(Direction.NORTH);
                    if (s == 0) {
                        attachCreativeInputs(level, mPos, step.spec(),
                                new Direction[] { Direction.UP, Direction.NORTH, Direction.SOUTH });
                    }
                    boolean isLast = (s == stepCount - 1);
                    MachineSetupHelper.seedMachineInputs(simple, step.spec(), isLast);
                    if (!isLast) {
                        simple.setOutputFacingItems(Direction.EAST);
                        simple.setAutoOutputItems(true);
                        MachineSetupHelper.attachConveyor(simple.getCoverContainer(), Direction.EAST, mTier,
                                IO.OUT, (s + chainIdx) % 2 == 1);
                        BlockPos pipePos = mPos.east();
                        MachineSetupHelper.placePipeConnected(level, pipePos,
                                MachineSetupHelper.itemPipeBlock(mTier), Direction.WEST, Direction.EAST);
                        logisticsCounter[0] += 2;
                    }
                    data.addMachine(mPos, "chained", def.getId().toString());
                    placed++;
                }
            }
            chainIdx++;
        }
        return placed;
    }

    public static void fillRemainingPower(ServerLevel level, BlockPos origin, int missing, RecipeCatalog catalog,
                                          int[] powerCounter) {
        if (missing <= 0) return;
        List<String> genFams = catalog.activeGeneratorFamilies();
        for (int idx = 0; idx < missing; idx++) {
            int gx = origin.getX() - (idx % 16) * 3;
            int gz = origin.getZ() + (idx / 16) * 3;
            BlockPos pos = new BlockPos(gx, origin.getY(), gz);
            forceChunks(level, pos, 3, 3);
            if (!genFams.isEmpty() && idx % 3 == 0) {
                String fam = genFams.get(idx % genFams.size());
                MachineDefinition genDef = catalog.generatorFamily(fam)[GTValues.MV];
                if (genDef != null) {
                    List<RecipeCatalog.Spec> specs = catalog.specsForSingleBlock(genDef, GTValues.MV);
                    if (!specs.isEmpty() && !specs.get(0).fluidInputs().isEmpty()) {
                        MachineSetupHelper.setFreshBlock(level, pos, genDef.getBlock().defaultBlockState());
                        MachineSetupHelper.seedMachineInputs(MachineSetupHelper.getMetaMachine(level, pos),
                                specs.get(0), false);
                        MachineSetupHelper.placeCreativeTank(level, pos.south(), Direction.NORTH,
                                specs.get(0).fluidInputs().get(0), 10_000);
                        powerCounter[0]++;
                        continue;
                    }
                }
            }
            MachineDefinition txDef = GTMachines.TRANSFORMER[GTValues.HV];
            if (txDef != null) {
                MachineSetupHelper.setFreshBlock(level, pos, txDef.getBlock().defaultBlockState());
            } else {
                MachineSetupHelper.placeCreativeEnergy(level, pos, GTValues.HV, 4);
            }
            powerCounter[0]++;
        }
    }

    public static void fillRemainingLogistics(ServerLevel level, BlockPos origin, int missing,
                                              int[] logisticsCounter) {
        if (missing <= 0) return;
        Block itemPipe = MachineSetupHelper.itemPipeBlock(GTValues.HV);
        Block fluidPipe = MachineSetupHelper.fluidPipeBlock(GTValues.HV);
        for (int i = 0; i < missing; i++) {
            int lx = origin.getX() - (i % 32) * 2;
            int lz = origin.getZ() - (i / 32) * 2;
            BlockPos pos = new BlockPos(lx, origin.getY(), lz);
            forceChunks(level, pos, 2, 2);
            Block pipe = (i % 2 == 0) ? itemPipe : fluidPipe;
            MachineSetupHelper.placePipeConnected(level, pos, pipe, Direction.NORTH, Direction.SOUTH);
            logisticsCounter[0]++;
        }
    }

    private static void placeBayPower(ServerLevel level, BlockPos bayPos, int tier, boolean useGenerators,
                                      RecipeCatalog catalog, int[] powerCounter) {
        int hvTier = Math.min(GTValues.UV, tier + 1);
        MachineDefinition txDef = GTMachines.TRANSFORMER[tier];
        BlockPos txPos = bayPos;
        BlockPos srcPos = bayPos.below();
        if (useGenerators && txDef != null && tier < GTValues.ZPM) {
            for (String fam : catalog.activeGeneratorFamilies()) {
                MachineDefinition[] defs = catalog.generatorFamily(fam);
                MachineDefinition genDef = defs != null ? defs[hvTier] : null;
                if (genDef == null) continue;
                List<RecipeCatalog.Spec> specs = catalog.specsForSingleBlock(genDef, hvTier);
                if (specs.isEmpty() || specs.get(0).fluidInputs().isEmpty()) continue;
                RecipeCatalog.Spec fuelSpec = specs.get(0);

                MachineSetupHelper.setFreshBlock(level, txPos, txDef.getBlock().defaultBlockState());
                if (MachineSetupHelper.getMetaMachine(level, txPos) instanceof TransformerMachine tx) {
                    tx.setFrontFacing(Direction.DOWN);
                    tx.setTransformUp(false);
                }
                MachineSetupHelper.setFreshBlock(level, srcPos, genDef.getBlock().defaultBlockState());
                MetaMachine gm = MachineSetupHelper.getMetaMachine(level, srcPos);
                if (gm != null) {
                    MachineSetupHelper.seedMachineInputs(gm, fuelSpec, false);
                    MachineSetupHelper.placeCreativeTank(level, srcPos.south(), Direction.NORTH,
                            fuelSpec.fluidInputs().get(0), 20_000);
                }
                MachineDefinition bufDef = GTMachines.BATTERY_BUFFER_4[tier];
                if (bufDef != null) {
                    BlockPos bufPos = bayPos.offset(-1, 0, 0);
                    MachineSetupHelper.setFreshBlock(level, bufPos, bufDef.getBlock().defaultBlockState());
                    if (MachineSetupHelper.getMetaMachine(level, bufPos) instanceof BatteryBufferMachine buf) {
                        ItemStack bat = batteryForTier(tier);
                        for (int s = 0; s < 4; s++) buf.getBatteryInventory().setStackInSlot(s, bat.copy());
                        buf.setFrontFacing(Direction.EAST);
                    }
                    powerCounter[0] += 3;
                } else {
                    powerCounter[0] += 2;
                }
                return;
            }
        }
        if (txDef != null) {
            MachineSetupHelper.setFreshBlock(level, txPos, txDef.getBlock().defaultBlockState());
            if (MachineSetupHelper.getMetaMachine(level, txPos) instanceof TransformerMachine tx) {
                tx.setFrontFacing(Direction.DOWN);
                tx.setTransformUp(false);
            }
            MachineSetupHelper.placeCreativeEnergy(level, srcPos, hvTier, 4);
            powerCounter[0] += 2;
        } else {
            MachineSetupHelper.placeCreativeEnergy(level, txPos, tier, 4);
            powerCounter[0]++;
        }
    }

    private static void attachCreativeInputs(ServerLevel level, BlockPos mPos, RecipeCatalog.Spec spec,
                                             Direction[] faces) {
        int faceIdx = 0;
        for (int i = 0; i < spec.itemInputs().size(); i++) {
            ItemStack in = spec.itemInputs().get(i);
            if (faceIdx < faces.length - 1 || (faceIdx == faces.length - 1 &&
                    spec.itemInputs().size() - i + spec.fluidInputs().size() <= 1)) {
                Direction d = faces[faceIdx++];
                MachineSetupHelper.placeCreativeChest(level, mPos.relative(d), d.getOpposite(), in, 64);
            } else if (faceIdx < faces.length) {
                Direction d = faces[faceIdx++];
                BlockPos pipePos = mPos.relative(d);
                MachineSetupHelper.placePipeConnected(level, pipePos,
                        MachineSetupHelper.itemPipeBlock(GTValues.HV), d.getOpposite());
                PipeBlockEntity<?, ?> pipeBe = level.getBlockEntity(pipePos) instanceof PipeBlockEntity<?, ?> p ? p :
                        null;
                int placedOnPipe = 0;
                for (Direction side : Direction.values()) {
                    if (side == d.getOpposite() || placedOnPipe + i >= spec.itemInputs().size()) continue;
                    BlockPos np = pipePos.relative(side);
                    if (level.isEmptyBlock(np)) {
                        MachineSetupHelper.placeCreativeChest(level, np, side.getOpposite(),
                                spec.itemInputs().get(i + placedOnPipe), 64);
                        if (pipeBe != null) pipeBe.setConnection(side, true, false);
                        placedOnPipe++;
                    }
                }
                break;
            }
        }
        for (FluidStack fl : spec.fluidInputs()) {
            if (faceIdx >= faces.length) break;
            Direction d = faces[faceIdx++];
            MachineSetupHelper.placeCreativeTank(level, mPos.relative(d), d.getOpposite(), fl, 16_000);
        }
    }

    private static MachineDefinition pickTieredDef(MachineDefinition[] defs, int preferredTier) {
        if (defs == null) return null;
        if (defs[preferredTier] != null) return defs[preferredTier];
        for (int t = GTValues.LV; t <= GTValues.ZPM; t++) {
            if (defs[t] != null) return defs[t];
        }
        return null;
    }

    private static RecipeCatalog.Spec pickRecipe(List<RecipeCatalog.Spec> specs, int machineTier, boolean wantOc,
                                                 int seedIdx) {
        List<RecipeCatalog.Spec> safe = new ArrayList<>();
        List<RecipeCatalog.Spec> singleItem = new ArrayList<>();
        for (RecipeCatalog.Spec s : specs) {
            if (s.itemInputs().size() <= 1) {
                singleItem.add(s);
                if (s.nonConsumedItems().isEmpty()) safe.add(s);
            }
        }
        List<RecipeCatalog.Spec> pool = !safe.isEmpty() ? safe : (!singleItem.isEmpty() ? singleItem : specs);
        if (wantOc) {
            List<RecipeCatalog.Spec> oc = new ArrayList<>();
            for (RecipeCatalog.Spec s : pool) {
                int diff = machineTier - s.baseTier();
                if (diff >= 1 && diff <= 2) oc.add(s);
            }
            if (!oc.isEmpty()) return oc.get(seedIdx % oc.size());
        }
        return pool.get(seedIdx % pool.size());
    }

    private static ItemStack batteryForTier(int tier) {
        return switch (tier) {
            case GTValues.LV -> GTItems.BATTERY_LV_LITHIUM.asStack();
            case GTValues.MV -> GTItems.BATTERY_MV_LITHIUM.asStack();
            case GTValues.HV -> GTItems.BATTERY_HV_LITHIUM.asStack();
            case GTValues.EV -> GTItems.BATTERY_EV_VANADIUM.asStack();
            case GTValues.IV -> GTItems.BATTERY_IV_VANADIUM.asStack();
            case GTValues.LuV -> GTItems.BATTERY_LuV_VANADIUM.asStack();
            default -> GTItems.BATTERY_ZPM_NAQUADRIA.asStack();
        };
    }

    private static void forceChunks(ServerLevel level, BlockPos origin, int sizeX, int sizeZ) {
        int minCx = origin.getX() >> 4;
        int maxCx = (origin.getX() + sizeX) >> 4;
        int minCz = origin.getZ() >> 4;
        int maxCz = (origin.getZ() + sizeZ) >> 4;
        for (int cx = minCx; cx <= maxCx; cx++) {
            for (int cz = minCz; cz <= maxCz; cz++) {
                level.setChunkForced(cx, cz, true);
            }
        }
    }
}
