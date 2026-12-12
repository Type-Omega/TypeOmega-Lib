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
 * Thread-safe registry mapping items or dynamic resolvers to an {@link AnimatedTextStyle}.
 */
public final class AnimatedItemNames {

    private static final Map<ResourceLocation, AnimatedTextStyle> BY_ID = new ConcurrentHashMap<>();
    private static final List<Function<ItemStack, AnimatedTextStyle>> RESOLVERS = new CopyOnWriteArrayList<>();
    private static final Map<ResourceLocation, ShaderTextEffect> SHADER_BY_ID = new ConcurrentHashMap<>();
    private static final List<Function<ItemStack, ShaderTextEffect>> SHADER_RESOLVERS = new CopyOnWriteArrayList<>();

    private AnimatedItemNames() {}

    public static void register(ResourceLocation itemId, AnimatedTextStyle style) {
        Objects.requireNonNull(itemId, "itemId");
        Objects.requireNonNull(style, "style");
        BY_ID.put(itemId, style);
    }

    public static void register(ItemLike item, AnimatedTextStyle style) {
        Objects.requireNonNull(item, "item");
        Objects.requireNonNull(style, "style");
        ResourceLocation id = ForgeRegistries.ITEMS.getKey(item.asItem());
        if (id != null) BY_ID.put(id, style);
    }

    public static void registerResolver(Function<ItemStack, AnimatedTextStyle> resolver) {
        RESOLVERS.add(Objects.requireNonNull(resolver, "resolver"));
    }

    public static AnimatedTextStyle of(ResourceLocation itemId) {
        return itemId == null ? null : BY_ID.get(itemId);
    }

    public static AnimatedTextStyle of(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return null;
        ResourceLocation id = ForgeRegistries.ITEMS.getKey(stack.getItem());
        if (id != null) {
            AnimatedTextStyle exact = BY_ID.get(id);
            if (exact != null) return exact;
        }
        for (Function<ItemStack, AnimatedTextStyle> resolver : RESOLVERS) {
            AnimatedTextStyle style = resolver.apply(stack);
            if (style != null) return style;
        }
        return null;
    }

    public static void registerShader(ResourceLocation itemId, ShaderTextEffect effect) {
        Objects.requireNonNull(itemId, "itemId");
        Objects.requireNonNull(effect, "effect");
        SHADER_BY_ID.put(itemId, effect);
    }

    public static void registerShader(ItemLike item, ShaderTextEffect effect) {
        Objects.requireNonNull(item, "item");
        Objects.requireNonNull(effect, "effect");
        ResourceLocation id = ForgeRegistries.ITEMS.getKey(item.asItem());
        if (id != null) SHADER_BY_ID.put(id, effect);
    }

    public static ShaderTextEffect shaderOf(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return null;
        ResourceLocation id = ForgeRegistries.ITEMS.getKey(stack.getItem());
        if (id != null) {
            ShaderTextEffect exact = SHADER_BY_ID.get(id);
            if (exact != null) return exact;
        }
        for (Function<ItemStack, ShaderTextEffect> resolver : SHADER_RESOLVERS) {
            ShaderTextEffect effect = resolver.apply(stack);
            if (effect != null) return effect;
        }
        return null;
    }

    static void clearForTests() {
        BY_ID.clear();
        RESOLVERS.clear();
        SHADER_BY_ID.clear();
        SHADER_RESOLVERS.clear();
    }
}
