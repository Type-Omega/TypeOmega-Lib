package com.typeomega.lib.gametest;

import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import com.typeomega.lib.TypeOmegaLib;
import com.typeomega.lib.guide.GuideOmega;

/** Verifies GuideOmega registration, linking, and safe fallback paths. */
@PrefixGameTestTemplate(false)
@GameTestHolder(TypeOmegaLib.MOD_ID)
public final class GuideGameTests {

    private GuideGameTests() {}

    @GameTest(template = "qa_empty_5x5", timeoutTicks = 20)
    public static void guideRegistrationAndLinkingWork(GameTestHelper h) {
        GuideOmega.register("typeomegalib_test");
        h.assertTrue(GuideOmega.getRegisteredMods().contains("typeomegalib_test"), "test mod guide is registered");

        ResourceLocation machine = ResourceLocation.fromNamespaceAndPath("gtceu", "electric_blast_furnace");
        ResourceLocation expectedPage = ResourceLocation.fromNamespaceAndPath("typeomegalib",
                "electric_blast_furnace.md");
        h.assertTrue(
                GuideOmega.getLinkedPage(machine).map(expectedPage::equals).orElse(false),
                "EBF is linked to its guide page");

        ResourceLocation customMachine = ResourceLocation.fromNamespaceAndPath("typeomegalib_test", "test_machine");
        ResourceLocation customPage = ResourceLocation.fromNamespaceAndPath("typeomegalib_test", "test_page.md");
        GuideOmega.link(customMachine, customPage);
        h.assertTrue(
                GuideOmega.getLinkedPage(customMachine).map(customPage::equals).orElse(false),
                "custom machine link is stored");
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
}
