package com.typeomega.lib.client.render;

import net.minecraft.resources.ResourceLocation;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class StructurePreviewHookTest {

    @AfterEach
    void tearDown() {
        StructurePreviewHook.clearForTests();
    }

    @Test
    void registersMatchAndTracksLayerBinding() {
        assertTrue(StructurePreviewHook.isEmpty());

        StructurePreviewHook.register(ResourceLocation.tryBuild("typeomega", "test_reactor"),
                (c, mv, proj, eye, pt) -> {});
        assertFalse(StructurePreviewHook.isEmpty());

        StructurePreviewHook.registerMatcher(c -> true, (c, mv, proj, eye, pt) -> {});
        assertTrue(StructurePreviewHook.resolve(null).isEmpty());

        Object sceneKey = new Object();
        assertTrue(StructurePreviewHook.isFullLayer(sceneKey));

        StructurePreviewHook.bind(sceneKey, null, false);
        assertFalse(StructurePreviewHook.isFullLayer(sceneKey));

        StructurePreviewHook.bind(sceneKey, null, true);
        assertTrue(StructurePreviewHook.isFullLayer(sceneKey));

        StructurePreviewHook.clearForTests();
        assertTrue(StructurePreviewHook.isEmpty());
        assertTrue(StructurePreviewHook.isFullLayer(sceneKey));
    }
}
