package com.typeomega.lib.tooltip;

import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.client.event.RegisterClientTooltipComponentFactoriesEvent;
import net.minecraftforge.client.event.RegisterShadersEvent;
import net.minecraftforge.client.event.RenderTooltipEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.datafixers.util.Either;
import com.typeomega.lib.TypeOmegaLib;

import java.io.IOException;

/**
 * Client-side wiring for GLSL {@link ShaderTextEffect} item name rendering.
 */
@SuppressWarnings("removal")
public final class ShaderTextClient {

    private static boolean initialized;
    private static ShaderInstance shader;

    private ShaderTextClient() {}

    public static synchronized void init() {
        if (initialized) return;
        initialized = true;
        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
        modBus.addListener(ShaderTextClient::onRegisterShaders);
        modBus.addListener(ShaderTextClient::onRegisterTooltipComponents);
        MinecraftForge.EVENT_BUS.addListener(EventPriority.LOWEST, ShaderTextClient::onGatherComponents);
    }

    static ShaderInstance shader() {
        return shader;
    }

    private static void onRegisterShaders(RegisterShadersEvent event) {
        try {
            event.registerShader(
                    new ShaderInstance(
                            event.getResourceProvider(),
                            new ResourceLocation(TypeOmegaLib.MOD_ID, "text_effect"),
                            DefaultVertexFormat.POSITION_TEX),
                    instance -> shader = instance);
        } catch (IOException e) {
            TypeOmegaLib.LOGGER.error("Failed to load text_effect core shader", e);
        }
    }

    private static void onRegisterTooltipComponents(RegisterClientTooltipComponentFactoriesEvent event) {
        event.register(ShaderTextTooltipData.class, ShaderTextTooltipComponent::new);
    }

    // EN: Replacing element 0 in GatherComponents with a ClientTooltipComponent lets us draw FBO+GLSL effects on line 0
    // across inventory, EMI, and JEI.
    // PT: Substituir o elemento 0 em GatherComponents por um ClientTooltipComponent permite desenhar efeitos FBO+GLSL
    // na linha 0 no inventário, EMI e JEI.
    // ZH: 在 GatherComponents 中将第 0 项替换为 ClientTooltipComponent，即可在背包、EMI 与 JEI 的第 0 行绘制 FBO+GLSL 效果。
    private static void onGatherComponents(RenderTooltipEvent.GatherComponents event) {
        ShaderTextEffect effect = AnimatedItemNames.shaderOf(event.getItemStack());
        if (effect == null || event.getTooltipElements().isEmpty()) return;
        Either<FormattedText, net.minecraft.world.inventory.tooltip.TooltipComponent> first = event.getTooltipElements()
                .get(0);
        first.left().ifPresent(ft -> event.getTooltipElements().set(
                0, Either.right(new ShaderTextTooltipData(ft.getString(), effect))));
    }
}
