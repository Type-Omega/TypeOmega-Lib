package com.typeomega.lib.tooltip;

import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.client.event.RenderTooltipEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.eventbus.api.EventPriority;

/**
 * Client-side listener applying registered {@link TooltipTheme} borders via {@link RenderTooltipEvent.Color}.
 */
public final class TooltipBordersClient {

    private static boolean initialized;
    private static ItemStack lastStack = ItemStack.EMPTY;
    private static long lastStackMs;

    private TooltipBordersClient() {}

    public static synchronized void init() {
        if (initialized) return;
        initialized = true;
        MinecraftForge.EVENT_BUS.addListener(EventPriority.LOWEST, TooltipBordersClient::onItemTooltip);
        MinecraftForge.EVENT_BUS.addListener(EventPriority.LOW, TooltipBordersClient::onTooltipColor);
    }

    // EN: EMI and some custom screens build tooltips via getTooltipLines (firing ItemTooltipEvent) and then draw
    // EN: them with GuiGraphics.renderComponentTooltip, which fires RenderTooltipEvent.Color with ItemStack.EMPTY.
    // EN: Recording the render-thread hovered stack bridges that gap without polluting from EMI's search indexer.
    // PT: O EMI e algumas telas customizadas montam tooltips via getTooltipLines (disparando ItemTooltipEvent) e
    // PT: depois desenham com renderComponentTooltip, disparando RenderTooltipEvent.Color com ItemStack.EMPTY.
    // PT: Guardar o ItemStack da thread de render fecha essa lacuna sem interferência do indexador do EMI.
    // ZH: EMI 与部分自定义界面通过 getTooltipLines（触发 ItemTooltipEvent）构建提示，再用 renderComponentTooltip 绘制，
    // ZH: 导致 RenderTooltipEvent.Color 收到空 ItemStack。在渲染线程记录最近悬停物品即可兼容而不受后台搜索索引干扰。
    private static void onItemTooltip(ItemTooltipEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen == null || !mc.isSameThread()) return;
        lastStack = event.getItemStack();
        lastStackMs = Util.getMillis();
    }

    private static void onTooltipColor(RenderTooltipEvent.Color event) {
        ItemStack stack = event.getItemStack();
        if (stack.isEmpty() && Util.getMillis() - lastStackMs <= 50L) {
            stack = lastStack;
        }
        if (stack.isEmpty()) return;
        TooltipTheme theme = TooltipBorders.of(stack);
        if (theme == null) return;
        event.setBackground(theme.background());
        event.setBorderStart(theme.borderStart());
        event.setBorderEnd(theme.borderEnd());
    }
}
