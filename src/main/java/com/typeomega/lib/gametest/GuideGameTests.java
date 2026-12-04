package com.typeomega.lib.gametest;

import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import com.typeomega.lib.TypeOmegaLib;
import com.typeomega.lib.guide.GuideOmega;
import com.typeomega.lib.guide.latex.LatexTagCompiler;
import com.typeomega.lib.guide.latex.LytLatex;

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
}
