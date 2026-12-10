package com.typeomega.lib.tooltip;

import net.minecraft.world.item.ItemStack;
import net.minecraftforge.client.event.RenderTooltipEvent;
import net.minecraftforge.common.MinecraftForge;

/**
 * Client-side listener applying registered {@link TooltipTheme} borders via {@link RenderTooltipEvent.Color}.
 */
public final class TooltipBordersClient {

    private static boolean initialized;

    private TooltipBordersClient() {}

    public static synchronized void init() {
        if (initialized) return;
        initialized = true;
        MinecraftForge.EVENT_BUS.addListener(TooltipBordersClient::onTooltipColor);
    }

    private static void onTooltipColor(RenderTooltipEvent.Color event) {
        ItemStack stack = event.getItemStack();
        if (stack.isEmpty()) return;
        TooltipTheme theme = TooltipBorders.of(stack);
        if (theme == null) return;
        event.setBackground(theme.background());
        event.setBorderStart(theme.borderStart());
        event.setBorderEnd(theme.borderEnd());
    }
}
