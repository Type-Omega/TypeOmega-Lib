package com.typeomega.lib.guide.scene;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;

import guideme.scene.level.GuidebookLevel;

import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

/**
 * Tracks registered multiblock scene levels and manages lifecycle/invalidation of their cached
 * GPU meshes without referencing client-only GL classes on dedicated servers.
 */
public final class SceneMeshCache {

    private record SceneMetadata(ResourceLocation machineId, List<BlockPos> positions) {}

    private static final Map<Object, SceneMetadata> REGISTERED = new IdentityHashMap<>();
    private static final Map<Object, AutoCloseable> MESHES = new IdentityHashMap<>();

    private SceneMeshCache() {}

    public static void register(Object levelKey, ResourceLocation machineId, List<BlockPos> positions) {
        REGISTERED.put(levelKey, new SceneMetadata(machineId, List.copyOf(positions)));
        invalidate(levelKey);
    }

    public static boolean isRegistered(Object levelKey) {
        return REGISTERED.containsKey(levelKey);
    }

    public static void invalidate(Object levelKey) {
        AutoCloseable old = MESHES.remove(levelKey);
        closeQuietly(old);
    }

    public static void clear() {
        for (AutoCloseable mesh : MESHES.values()) {
            closeQuietly(mesh);
        }
        MESHES.clear();
    }

    public static int cachedMeshCount() {
        return MESHES.size();
    }

    public static boolean renderIfRegistered(GuidebookLevel level) {
        SceneMetadata meta = REGISTERED.get(level);
        if (meta == null) {
            return false;
        }

        SceneMeshRenderer.BuiltMesh mesh = (SceneMeshRenderer.BuiltMesh) MESHES.get(level);
        if (mesh == null) {
            mesh = SceneMeshRenderer.build(level, meta.machineId(), meta.positions());
            MESHES.put(level, mesh);
        }
        mesh.draw();
        return true;
    }

    private static void closeQuietly(AutoCloseable closeable) {
        if (closeable == null) return;
        try {
            closeable.close();
        } catch (Exception ignored) {}
    }
}
