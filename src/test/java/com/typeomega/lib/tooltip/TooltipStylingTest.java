package com.typeomega.lib.tooltip;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextColor;
import net.minecraft.resources.ResourceLocation;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.typeomega.lib.lang.Tr;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;

import javax.imageio.ImageIO;

import static org.junit.jupiter.api.Assertions.*;

class TooltipStylingTest {

    private static final Tr TYPE = Tr.of("test.styling.type", "Smelter", "Fornalha", "熔炉");
    private static final Tr TITLE = Tr.of("test.styling.section", "Coils & Heat", "Bobinas & Calor", "线圈与热量");
    private static final Tr WARN = Tr.of("test.styling.warn", "Heat too low", "Calor baixo", "温度过低");

    @AfterEach
    void cleanupBorders() {
        TooltipBorders.clearForTests();
    }

    @Test
    void exactBorderThenFirstMatchingResolverThenVanilla() {
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath("typeomega", "border_test");
        assertNull(TooltipBorders.resolve(id, null));
        var calls = new java.util.ArrayList<String>();
        TooltipBorders.registerResolver(stack -> {
            calls.add("miss");
            return null;
        });
        TooltipBorders.registerResolver(stack -> {
            calls.add("first");
            return TooltipTheme.STEEL;
        });
        TooltipBorders.registerResolver(stack -> {
            throw new AssertionError("must not consult later resolvers after a match");
        });
        assertEquals(TooltipTheme.STEEL, TooltipBorders.resolve(id, null));
        assertEquals(List.of("miss", "first"), calls);
        calls.clear();
        TooltipBorders.register(id, TooltipTheme.STEAM);
        assertEquals(TooltipTheme.STEAM, TooltipBorders.resolve(id, null));
        assertTrue(calls.isEmpty());
        assertNull(TooltipBorders.of((net.minecraft.world.item.ItemStack) null));
    }

    @Test
    void bitmapFontHas29GlyphsMatchingEnum() throws Exception {
        assertEquals(29, TooltipIcon.values().length);

        try (InputStream jsonIn = getClass().getResourceAsStream("/assets/typeomegalib/font/tooltip_icons.json")) {
            assertNotNull(jsonIn, "tooltip_icons.json missing");
            JsonObject root = JsonParser.parseReader(new InputStreamReader(jsonIn, StandardCharsets.UTF_8))
                    .getAsJsonObject();
            JsonArray providers = root.getAsJsonArray("providers");
            String chars = providers.get(0).getAsJsonObject().getAsJsonArray("chars").get(0).getAsString();
            assertEquals(29, chars.length());
            assertEquals('\ue000', chars.charAt(0));
            assertEquals('\ue01c', chars.charAt(28));
        }

        try (InputStream pngIn = getClass()
                .getResourceAsStream("/assets/typeomegalib/textures/font/tooltip_icons.png")) {
            assertNotNull(pngIn, "tooltip_icons.png missing");
            BufferedImage img = ImageIO.read(pngIn);
            assertEquals(29 * 32, img.getWidth());
            assertEquals(32, img.getHeight());
        }
    }

    @Test
    void tierColorsAndClamping() {
        Component ulv = TooltipArg.tier(-5);
        assertEquals("ULV", ulv.getString());
        assertEquals(TextColor.fromRgb(0x555555), ulv.getStyle().getColor());

        Component mv = TooltipArg.tier(2);
        assertEquals("MV", mv.getString());
        assertEquals(TextColor.fromRgb(0x55FFFF), mv.getStyle().getColor());
        assertFalse(mv.getStyle().isBold());

        Component max = TooltipArg.tier(99);
        assertEquals("MAX", max.getString());
        assertEquals(TextColor.fromRgb(0xFF5555), max.getStyle().getColor());
        assertTrue(max.getStyle().isBold());
    }

    @Test
    void calibratedRgbAndGradientHelpers() {
        assertEquals(TextColor.fromRgb(TooltipArg.RGB_MALUS),
                TooltipArg.malus("-5%").getSiblings().get(1).getStyle().getColor());
        assertEquals(TextColor.fromRgb(TooltipArg.RGB_SPEED),
                TooltipArg.speed("2x").getSiblings().get(1).getStyle().getColor());
        assertEquals(TextColor.fromRgb(TooltipArg.RGB_FLUID),
                TooltipArg.fluid("Steam").getSiblings().get(1).getStyle().getColor());
        assertEquals(TextColor.fromRgb(TooltipArg.RGB_STEAM),
                TooltipArg.steam("3x").getSiblings().get(1).getStyle().getColor());
        assertEquals(TextColor.fromRgb(TooltipArg.RGB_COIL),
                TooltipArg.coil("Kanthal").getSiblings().get(1).getStyle().getColor());
        assertEquals(TextColor.fromRgb(TooltipArg.RGB_EFFICIENCY),
                TooltipArg.efficiency("-20%").getSiblings().get(1).getStyle().getColor());

        Component grad = TooltipArg.gradient("K-II", 0xC084FC, 0xF59E0B);
        assertEquals("K-II", grad.getString());
        assertEquals(4, grad.getSiblings().size());
        assertEquals(TextColor.fromRgb(0xC084FC), grad.getSiblings().get(0).getStyle().getColor());
        assertEquals(TextColor.fromRgb(0xF59E0B), grad.getSiblings().get(3).getStyle().getColor());

        Component scale = TooltipArg.scale("Kardashev K-II");
        assertTrue(scale.getString().contains("Kardashev K-II"));
        assertEquals(TooltipIcon.FONT, scale.getSiblings().get(0).getStyle().getFont());

        Component mech = TooltipArg.mechanic("Thrust");
        assertEquals(TooltipIcon.FONT, mech.getSiblings().get(0).getStyle().getFont());
        assertTrue(mech.getSiblings().get(1).getStyle().isUnderlined());
    }

    @Test
    void builderWarningSectionHatchesAndTooltipRow() {
        List<Component> lines = MultiblockTooltip.builder()
                .machineType(TYPE)
                .section(TooltipIcon.COIL, TITLE)
                .table(TooltipRow.of("Core", ChatFormatting.GOLD, 100, TooltipArg.speed("1.5x")))
                .warning(WARN)
                .hatches(Hatch.MULTI_AMP, Hatch.WIRELESS)
                .mod("TypeOmega")
                .build();

        Component section = lines.get(1);
        assertEquals("── ", ((net.minecraft.network.chat.contents.LiteralContents) section.getContents()).text());
        assertEquals(TooltipIcon.FONT, section.getSiblings().get(0).getStyle().getFont());
        assertEquals("test.styling.section",
                ((net.minecraft.network.chat.contents.TranslatableContents) section.getSiblings().get(1).getContents())
                        .getKey());

        Component row = lines.get(2);
        List<Component> rowParts = row.getSiblings();
        assertEquals(TextColor.fromLegacyFormat(ChatFormatting.GREEN), rowParts.get(2).getStyle().getColor());
        Component styledCell = rowParts.get(4);
        assertEquals(TooltipIcon.FONT, styledCell.getSiblings().get(0).getStyle().getFont());
        assertEquals(TextColor.fromRgb(TooltipArg.RGB_SPEED), styledCell.getSiblings().get(1).getStyle().getColor());

        Component warning = lines.get(3);
        assertEquals(TooltipIcon.FONT, warning.getSiblings().get(0).getStyle().getFont());

        Component hatches = lines.get(4);
        var supports = (net.minecraft.network.chat.contents.TranslatableContents) hatches.getContents();
        assertEquals("typeomegalib.tooltip.supports", supports.getKey());
        var andList = (net.minecraft.network.chat.contents.TranslatableContents) ((Component) supports.getArgs()[0])
                .getContents();
        assertEquals("typeomegalib.tooltip.list.and", andList.getKey());
        Component firstHatch = (Component) andList.getArgs()[0];
        Component secondHatch = (Component) andList.getArgs()[1];
        assertEquals("\ue014", firstHatch.getSiblings().get(0).getString()); // MULTI_AMP
        assertEquals("\ue012", secondHatch.getSiblings().get(0).getString()); // WIRELESS
    }

    @Test
    void tooltipThemesAndBorderRegistry() {
        assertEquals(0xF0140D08, TooltipTheme.STEAM.background());
        assertEquals(0xFFD97706, TooltipTheme.STEAM.borderStart());
        assertEquals(0xFF78350F, TooltipTheme.STEAM.borderEnd());
        assertEquals(0xFF94A3B8, TooltipTheme.STEEL.borderStart());
        assertEquals(0xFF22D3EE, TooltipTheme.NEXUS_NETWORK.borderStart());
        assertEquals(TooltipTheme.TIER_ULV, TooltipTheme.forTier(-1));
        assertEquals(TooltipTheme.TIER_ULV, TooltipTheme.forTier(0));
        assertEquals(TooltipTheme.TIER_IV, TooltipTheme.forTier(5));
        assertEquals(TooltipTheme.TIER_MAX, TooltipTheme.forTier(14));
        assertEquals(TooltipTheme.TIER_MAX, TooltipTheme.forTier(99));

        ResourceLocation id = new ResourceLocation("gtna", "large_steam_crusher");
        assertNull(TooltipBorders.of(id));
        TooltipBorders.register(id, TooltipTheme.STEAM);
        assertEquals(TooltipTheme.STEAM, TooltipBorders.of(id));
    }
}
