package com.typeomega.lib.client.render;

import com.gregtechceu.gtceu.api.machine.IMachineBlockEntity;
import com.gregtechceu.gtceu.api.machine.feature.multiblock.IMultiController;

import com.lowdragmc.lowdraglib.client.scene.WorldSceneRenderer;
import com.lowdragmc.lowdraglib.utils.TrackedDummyWorld;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

import com.mojang.blaze3d.systems.RenderSystem;
import com.typeomega.lib.TypeOmegaLib;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Predicate;

/**
 * // EN: Registry and WorldSceneRenderer hook for formed 3D structure overlays in EMI/JEI and pattern previews.
 * // PT: Registro e hook do WorldSceneRenderer para overlays 3D formados no EMI/JEI e em prévias de padrão.
 * // ZH: 用于在 EMI/JEI 与结构预览中的 WorldSceneRenderer 成型 3D 特效注册与挂钩。
 */
@OnlyIn(Dist.CLIENT)
public final class StructurePreviewHook {

    @FunctionalInterface
    public interface Renderer {

        void render(IMultiController controller, Matrix4f modelView, Matrix4f projection,
                    Vector3f eyePos, float partialTicks);
    }

    private record Matcher(Predicate<IMultiController> predicate, Renderer renderer) {}

    private record Binding(@Nullable IMultiController controller, boolean fullLayer) {}

    private static final Map<ResourceLocation, Renderer> BY_ID = new ConcurrentHashMap<>();
    private static final List<Matcher> MATCHERS = new CopyOnWriteArrayList<>();
    private static final Map<Object, Binding> BINDINGS = Collections.synchronizedMap(new WeakHashMap<>());

    private StructurePreviewHook() {}

    public static void register(ResourceLocation machineId, Renderer renderer) {
        if (machineId != null && renderer != null) {
            BY_ID.put(machineId, renderer);
        }
    }

    public static void registerMatcher(Predicate<IMultiController> predicate, Renderer renderer) {
        if (predicate != null && renderer != null) {
            MATCHERS.add(new Matcher(predicate, renderer));
        }
    }

    public static boolean isEmpty() {
        return BY_ID.isEmpty() && MATCHERS.isEmpty();
    }

    public static void bind(@Nullable Object sceneRenderer, @Nullable IMultiController controller, boolean fullLayer) {
        if (sceneRenderer == null) return;
        BINDINGS.put(sceneRenderer, new Binding(controller, fullLayer));
    }

    public static boolean isFullLayer(@Nullable Object sceneRenderer) {
        if (sceneRenderer == null) return true;
        Binding binding = BINDINGS.get(sceneRenderer);
        return binding == null || binding.fullLayer();
    }

    public static List<Renderer> resolve(@Nullable IMultiController controller) {
        if (controller == null) return List.of();
        List<Renderer> matched = new ArrayList<>();
        try {
            var self = controller.self();
            if (self != null && self.getDefinition() != null) {
                ResourceLocation id = self.getDefinition().getId();
                if (id != null) {
                    Renderer byId = BY_ID.get(id);
                    if (byId != null) matched.add(byId);
                }
            }
        } catch (RuntimeException ignored) {
            // Mock or lightweight controllers in unit tests may leave self() uninitialized.
        }
        for (Matcher m : MATCHERS) {
            if (m.predicate().test(controller)) {
                matched.add(m.renderer());
            }
        }
        return matched;
    }

    public static void render(WorldSceneRenderer sceneRenderer, @Nullable Set<BlockPos> tileEntities) {
        if (sceneRenderer == null || isEmpty()) return;
        if (!(sceneRenderer.world instanceof TrackedDummyWorld dummyWorld)) return;

        Binding binding = BINDINGS.get(sceneRenderer);
        if (binding != null) {
            if (!binding.fullLayer()) return;
            if (binding.controller() != null && binding.controller().isFormed()) {
                dispatch(binding.controller(), sceneRenderer);
            }
            return;
        }

        if (tileEntities == null || tileEntities.isEmpty()) return;
        for (BlockPos pos : tileEntities) {
            BlockEntity be = dummyWorld.getBlockEntity(pos);
            if (be instanceof IMachineBlockEntity mbe && mbe.getMetaMachine() instanceof IMultiController ctrl &&
                    ctrl.isFormed()) {
                dispatch(ctrl, sceneRenderer);
            }
        }
    }

    private static void dispatch(IMultiController controller, WorldSceneRenderer sceneRenderer) {
        List<Renderer> matched = resolve(controller);
        if (matched.isEmpty()) return;

        Matrix4f mv = new Matrix4f(RenderSystem.getModelViewMatrix());
        Matrix4f proj = new Matrix4f(RenderSystem.getProjectionMatrix());
        Vector3f eye = new Vector3f(sceneRenderer.getEyePos());
        float partialTicks = Minecraft.getInstance().getFrameTime();

        try (var guard = RenderStateGuard.capture()) {
            for (Renderer r : matched) {
                try {
                    r.render(controller, mv, proj, eye, partialTicks);
                } catch (RuntimeException e) {
                    TypeOmegaLib.LOGGER.warn("StructurePreviewHook render failed for {}", controller, e);
                }
            }
        }
    }

    static void clearForTests() {
        BY_ID.clear();
        MATCHERS.clear();
        BINDINGS.clear();
    }
}
