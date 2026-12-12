package com.typeomega.lib.tooltip;

import net.minecraft.world.inventory.tooltip.TooltipComponent;

/**
 * Tooltip component payload carrying a line of text and its {@link ShaderTextEffect}.
 */
public record ShaderTextTooltipData(String text, ShaderTextEffect effect) implements TooltipComponent {}
