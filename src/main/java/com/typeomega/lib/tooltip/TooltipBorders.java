package com.typeomega.lib.tooltip;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Function;

/**
 * Thread-safe registry mapping items or dynamic resolvers to a {@link TooltipTheme} border preset.
 */
public final class TooltipBorders {

    private static final Map<ResourceLocation, TooltipTheme> BY_ID = new ConcurrentHashMap<>();
    private static final List<Function<ItemStack, TooltipTheme>> RESOLVERS = new CopyOnWriteArrayList<>();

    private TooltipBorders() {}

    /** Registers a category border for a specific item/block registry ID. */
    public static void register(ResourceLocation itemId, TooltipTheme theme) {
        Objects.requireNonNull(itemId, "itemId");
        Objects.requireNonNull(theme, "theme");
        BY_ID.put(itemId, theme);
    }

    /** Registers a category border for a registered {@link ItemLike}. */
    public static void register(ItemLike item, TooltipTheme theme) {
        Objects.requireNonNull(item, "item");
        Objects.requireNonNull(theme, "theme");
        ResourceLocation id = ForgeRegistries.ITEMS.getKey(item.asItem());
        if (id != null) BY_ID.put(id, theme);
    }

    /** Registers a fallback resolver inspected when no exact ID match is found. */
    public static void registerResolver(Function<ItemStack, TooltipTheme> resolver) {
        RESOLVERS.add(Objects.requireNonNull(resolver, "resolver"));
    }

    /** Looks up a registered theme by item registry ID, or {@code null} if none. */
    public static TooltipTheme of(ResourceLocation itemId) {
        return itemId == null ? null : BY_ID.get(itemId);
    }

    /** Resolves the tooltip border theme for {@code stack}, or {@code null} for vanilla's default border. */
    public static TooltipTheme of(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return null;
        return resolve(ForgeRegistries.ITEMS.getKey(stack.getItem()), stack);
    }

    static TooltipTheme resolve(ResourceLocation id, ItemStack stack) {
        if (id != null) {
            TooltipTheme exact = BY_ID.get(id);
            if (exact != null) return exact;
        }
        for (Function<ItemStack, TooltipTheme> resolver : RESOLVERS) {
            TooltipTheme theme = resolver.apply(stack);
            if (theme != null) return theme;
        }
        return null;
    }

    static void clearForTests() {
        BY_ID.clear();
        RESOLVERS.clear();
    }
}
