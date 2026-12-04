package com.typeomega.lib.guide;

import net.minecraft.ChatFormatting;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.client.event.RegisterClientReloadListenersEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

import com.mojang.blaze3d.platform.InputConstants;
import com.typeomega.lib.guide.latex.LatexTextureCache;
import com.typeomega.lib.guide.scene.SceneMeshCache;

import java.util.List;
import java.util.Optional;

@SuppressWarnings("removal")
final class GuideClient {

    private static final long HOVER_TIMEOUT_MS = 250L;

    private static KeyMapping openGuideKey;
    private static ItemStack lastTooltipStack = ItemStack.EMPTY;
    private static long lastTooltipTimeMs = 0L;

    private GuideClient() {}

    static void init() {
        FMLJavaModLoadingContext.get().getModEventBus().addListener(GuideClient::registerKey);
        FMLJavaModLoadingContext.get().getModEventBus().addListener(GuideClient::registerReloadListener);
        MinecraftForge.EVENT_BUS.addListener(GuideClient::onTooltip);
        MinecraftForge.EVENT_BUS.addListener(GuideClient::onKeyPressed);
        MinecraftForge.EVENT_BUS.addListener(GuideClient::onScreenClosing);
    }

    private static void registerReloadListener(RegisterClientReloadListenersEvent event) {
        event.registerReloadListener(
                (net.minecraft.server.packs.resources.ResourceManagerReloadListener) rm -> SceneMeshCache.clear());
    }

    private static void onScreenClosing(ScreenEvent.Closing event) {
        if (event.getScreen().getClass().getName().startsWith("guideme.")) {
            LatexTextureCache.clear();
            SceneMeshCache.clear();
        }
    }

    private static void registerKey(RegisterKeyMappingsEvent event) {
        openGuideKey = new KeyMapping(
                GuideTexts.KEY_OPEN_GUIDE.key(), InputConstants.KEY_G, GuideTexts.KEY_CATEGORY.key());
        event.register(openGuideKey);
    }

    private static void onTooltip(ItemTooltipEvent event) {
        if (!GuideOmega.isGuideMeLoaded()) return;
        ItemStack stack = event.getItemStack();
        if (stack.isEmpty()) return;

        Minecraft mc = Minecraft.getInstance();
        if (mc.isSameThread() && mc.screen != null) {
            lastTooltipStack = stack;
            lastTooltipTimeMs = System.currentTimeMillis();
        }

        if (getLinkedPage(stack).isEmpty()) return;

        Component keyName = openGuideKey != null ? openGuideKey.getTranslatedKeyMessage() : Component.literal("G");
        Component line = Component.translatable(GuideTexts.TOOLTIP_HOLD_G.key(), keyName)
                .withStyle(ChatFormatting.DARK_GRAY);

        List<Component> lines = event.getToolTip();
        if (lines.isEmpty()) {
            lines.add(line);
        } else {
            lines.add(1, line);
        }
    }

    private static void onKeyPressed(ScreenEvent.KeyPressed.Pre event) {
        if (openGuideKey == null || !GuideOmega.isGuideMeLoaded()) return;
        if (!openGuideKey.matches(event.getKeyCode(), event.getScanCode())) return;

        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;

        ItemStack hovered = getHoveredStack(event.getScreen());
        if (hovered.isEmpty()) return;

        Optional<ResourceLocation> pageId = getLinkedPage(hovered);
        if (pageId.isEmpty()) return;

        GuideOmega.open(mc.player, pageId.get());
        event.setCanceled(true);
    }

    private static ItemStack getHoveredStack(Screen screen) {
        if (screen instanceof AbstractContainerScreen<?> container) {
            Slot slot = container.getSlotUnderMouse();
            if (slot != null && slot.hasItem()) {
                return slot.getItem();
            }
        }
        if (!lastTooltipStack.isEmpty() && (System.currentTimeMillis() - lastTooltipTimeMs) <= HOVER_TIMEOUT_MS) {
            return lastTooltipStack;
        }
        return ItemStack.EMPTY;
    }

    private static Optional<ResourceLocation> getLinkedPage(ItemStack stack) {
        ResourceLocation itemId = BuiltInRegistries.ITEM.getKey(stack.getItem());
        return GuideOmega.getLinkedPage(itemId);
    }
}
