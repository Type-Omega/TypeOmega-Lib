package com.typeomega.lib.guide;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.loading.FMLEnvironment;

import java.util.Collections;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public final class GuideOmega {

    private static final String GUIDEME_MOD_ID = "guideme";
    private static final Set<String> REGISTERED_MODS = ConcurrentHashMap.newKeySet();
    private static final Map<ResourceLocation, ResourceLocation> LINKS = new ConcurrentHashMap<>();

    private GuideOmega() {}

    public static void init() {
        GuideTexts.init();
        register("typeomegalib");
        if (FMLEnvironment.dist == Dist.CLIENT) {
            GuideClient.init();
        }
    }

    public static boolean isGuideMeLoaded() {
        ModList list = ModList.get();
        return list != null && list.isLoaded(GUIDEME_MOD_ID);
    }

    public static void register(String modId) {
        if (modId == null || modId.isBlank()) return;
        if (!REGISTERED_MODS.add(modId)) return;
        // EN: GuideME builds client screens on guide registration; never load GuideMeBridge on a dedicated server.
        // PT: O GuideME constrói telas de cliente ao registrar guias; nunca carregue GuideMeBridge no servidor
        // dedicado.
        // ZH: GuideME 在注册指南时会构建客户端界面；切勿在专用服务器上加载 GuideMeBridge。
        if (FMLEnvironment.dist == Dist.CLIENT && isGuideMeLoaded()) {
            GuideMeBridge.register(modId);
        }
    }

    public static void link(ResourceLocation machineId, ResourceLocation pageId) {
        if (machineId == null || pageId == null) return;
        LINKS.put(machineId, pageId);
    }

    public static Optional<ResourceLocation> getLinkedPage(ResourceLocation machineId) {
        if (machineId == null) return Optional.empty();
        return Optional.ofNullable(LINKS.get(machineId));
    }

    public static Set<String> getRegisteredMods() {
        return Collections.unmodifiableSet(REGISTERED_MODS);
    }

    public static void open(Player player, ResourceLocation pageId) {
        if (player == null || pageId == null) return;
        if (FMLEnvironment.dist == Dist.CLIENT && isGuideMeLoaded()) {
            GuideMeBridge.open(player, pageId);
        }
    }
}
