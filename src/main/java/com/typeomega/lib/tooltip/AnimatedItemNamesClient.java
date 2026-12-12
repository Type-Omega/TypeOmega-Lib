package com.typeomega.lib.tooltip;

import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.eventbus.api.EventPriority;

/**
 * Client-side listener applying registered {@link AnimatedTextStyle} to item display names in tooltips.
 */
public final class AnimatedItemNamesClient {

    private static boolean initialized;

    private AnimatedItemNamesClient() {}

    public static synchronized void init() {
        if (initialized) return;
        initialized = true;
        MinecraftForge.EVENT_BUS.addListener(EventPriority.LOWEST, AnimatedItemNamesClient::onItemTooltip);
    }

    // EN: Rewriting line 0 in ItemTooltipEvent at LOWEST applies animated RGB names across inventory, EMI, and JEI
    // without mixins.
    // PT: Reescrever a linha 0 em ItemTooltipEvent (LOWEST) aplica nomes RGB animados no inventário, EMI e JEI sem
    // precisar de mixins.
    // ZH: 在 ItemTooltipEvent 的 LOWEST 优先级改写第 0 行即可在不写 mixin 的情况下同时作用于背包、EMI 和 JEI。
    private static void onItemTooltip(ItemTooltipEvent event) {
        if (event.getToolTip().isEmpty()) return;
        AnimatedTextStyle style = AnimatedItemNames.of(event.getItemStack());
        if (style == null) return;
        event.getToolTip().set(0, style.format(event.getToolTip().get(0)));
    }
}
