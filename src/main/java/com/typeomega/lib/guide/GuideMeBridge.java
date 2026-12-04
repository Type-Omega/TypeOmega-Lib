package com.typeomega.lib.guide;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;

import com.typeomega.lib.guide.latex.LatexTagCompiler;
import com.typeomega.lib.guide.scene.MultiblockSceneTagCompiler;
import guideme.Guide;
import guideme.GuidesCommon;
import guideme.PageAnchor;
import guideme.compiler.TagCompiler;

// EN: Isolated bridge to GuideME classes; only loaded after ModList.isLoaded("guideme") is true.
// PT: Ponte isolada para as classes do GuideME; só carregada após ModList.isLoaded("guideme") ser verdadeiro.
// ZH: 隔离的 GuideME 类桥接；仅在 ModList.isLoaded("guideme") 为 true 时加载。
final class GuideMeBridge {

    private GuideMeBridge() {}

    static void register(String modId) {
        ResourceLocation guideId = ResourceLocation.fromNamespaceAndPath(modId, modId);
        Guide.builder(guideId)
                .defaultNamespace(modId)
                .folder("guides/" + modId)
                .extension(TagCompiler.EXTENSION_POINT, new MultiblockSceneTagCompiler())
                .extension(TagCompiler.EXTENSION_POINT, new LatexTagCompiler())
                .build();
    }

    static void open(Player player, ResourceLocation pageId) {
        String modId = pageId.getNamespace();
        ResourceLocation guideId = ResourceLocation.fromNamespaceAndPath(modId, modId);
        GuidesCommon.openGuide(player, guideId, PageAnchor.page(pageId));
    }
}
