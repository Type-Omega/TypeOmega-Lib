package com.typeomega.lib.gametest;

import com.gregtechceu.gtceu.api.machine.IMachineBlockEntity;
import com.gregtechceu.gtceu.api.machine.MultiblockMachineDefinition;
import com.gregtechceu.gtceu.api.machine.feature.multiblock.IMultiController;
import com.gregtechceu.gtceu.api.machine.feature.multiblock.IMultiPart;
import com.gregtechceu.gtceu.api.registry.GTRegistries;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import com.typeomega.lib.TypeOmegaLib;
import com.typeomega.lib.guide.GuideOmega;
import com.typeomega.lib.guide.latex.LatexTagCompiler;
import com.typeomega.lib.guide.latex.LytLatex;
import com.typeomega.lib.guide.scene.MultiblockForming;
import com.typeomega.lib.guide.scene.SceneMeshCache;
import com.typeomega.lib.test.Previews;

import java.util.List;

/** Verifies GuideOmega registration, linking, dedicated-server safety, and LaTeX fallback paths. */
@PrefixGameTestTemplate(false)
@GameTestHolder(TypeOmegaLib.MOD_ID)
public final class GuideGameTests {

    private GuideGameTests() {}

    @GameTest(template = "qa_empty_5x5", timeoutTicks = 20)
    public static void guideRegistrationAndLinkingWorkOnDedicatedServer(GameTestHelper h) {
        GuideOmega.register("typeomegalib_test");
        h.assertTrue(GuideOmega.getRegisteredMods().contains("typeomegalib_test"), "test mod guide is registered");

        ResourceLocation ebf = ResourceLocation.fromNamespaceAndPath("gtceu", "electric_blast_furnace");
        h.assertTrue(GuideOmega.getLinkedPage(ebf).isEmpty(),
                "lib does not claim gtceu:electric_blast_furnace in play");

        ResourceLocation ebfPage = ResourceLocation.fromNamespaceAndPath("typeomegalib", "electric_blast_furnace.md");
        GuideOmega.link(ebf, ebfPage);
        h.assertTrue(
                GuideOmega.getLinkedPage(ebf).map(ebfPage::equals).orElse(false),
                "linked machine resolves to its page");
        h.succeed();
    }

    @GameTest(template = "qa_empty_5x5", timeoutTicks = 20)
    public static void guideOpenHandlesNullSafely(GameTestHelper h) {
        ResourceLocation page = ResourceLocation.fromNamespaceAndPath("typeomegalib", "electric_blast_furnace.md");
        GuideOmega.open(null, page);
        GuideOmega.open(null, null);
        h.assertTrue(GuideOmega.getLinkedPage(null).isEmpty(), "null machine id returns empty");
        h.succeed();
    }

    @GameTest(template = "qa_empty_5x5", timeoutTicks = 20)
    public static void latexTagRegisteredAndInvalidExpressionDoesNotThrow(GameTestHelper h) {
        LatexTagCompiler compiler = new LatexTagCompiler();
        h.assertTrue(compiler.getTagNames().contains(LatexTagCompiler.TAG_NAME), "Latex tag name is registered");

        LytLatex broken = new LytLatex("\\invalid_latex_command_xyz", true);
        broken.layout(null, 0, 0, 200);
        h.assertTrue(broken.hasError(), "invalid LaTeX expression records error instead of throwing");

        LytLatex valid = new LytLatex("\\eta = \\frac{P_{out}}{P_{in}}", true);
        valid.layout(null, 0, 0, 200);
        h.assertTrue(!valid.hasError(), "valid LaTeX expression lays out without error");
        h.succeed();
    }

    @GameTest(template = "empty_16", timeoutTicks = 40)
    public static void multiblockFormingFormsPartsForGuidePreview(GameTestHelper h) {
        MultiblockMachineDefinition ebf = (MultiblockMachineDefinition) GTRegistries.MACHINES
                .get(ResourceLocation.fromNamespaceAndPath("gtceu", "electric_blast_furnace"));
        h.assertTrue(ebf != null, "GTCEu EBF definition exists");
        try (var placed = Previews.place(h, ebf, new BlockPos(0, 1, 0))) {
            List<BlockPos> absPositions = placed.blocks().stream().map(h::absolutePos).toList();
            IMultiController controller = MultiblockForming.formInLevel(h.getLevel(), absPositions);
            h.assertTrue(
                    controller != null && controller.isFormed(),
                    "EBF controller forms via MultiblockForming (placedCtrl=" + (placed.controller() != null) +
                            ", placedForms=" + placed.forms() + ", ctrl=" + (controller != null) + ")");
            boolean anyFormedPart = false;
            for (BlockPos pos : absPositions) {
                BlockEntity be = h.getLevel().getBlockEntity(pos);
                if (be instanceof IMachineBlockEntity machineBe &&
                        machineBe.getMetaMachine() instanceof IMultiPart part) {
                    h.assertTrue(part.isFormed(), "part at " + pos + " is formed");
                    anyFormedPart = true;
                }
            }
            h.assertTrue(anyFormedPart, "at least one formed part was checked");
        }
        h.succeed();
    }

    @GameTest(template = "qa_empty_5x5", timeoutTicks = 20)
    public static void sceneMeshCacheRegistrationAndInvalidationWork(GameTestHelper h) {
        Object levelKey = new Object();
        ResourceLocation ebf = ResourceLocation.fromNamespaceAndPath("gtceu", "electric_blast_furnace");
        SceneMeshCache.register(levelKey, ebf, List.of(BlockPos.ZERO));
        h.assertTrue(SceneMeshCache.isRegistered(levelKey), "registered scene key is tracked");

        SceneMeshCache.invalidate(levelKey);
        h.assertTrue(SceneMeshCache.cachedMeshCount() == 0, "invalidate clears built meshes");

        SceneMeshCache.clear();
        h.assertTrue(SceneMeshCache.cachedMeshCount() == 0, "clear leaves zero cached meshes");
        h.succeed();
    }
}
