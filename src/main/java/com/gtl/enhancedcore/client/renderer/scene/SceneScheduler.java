package com.gtl.enhancedcore.client.renderer.scene;

import com.gtl.enhancedcore.GTLEnhancedcore;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Collects world effects submitted from block entity renderers and draws them once, before weather.
 *
 * <p>ADD 3.3 has no scene compositor, so this is Enhancedcore's own minimal replacement: the frame
 * opens after the sky and closes before weather, so effects land on the main target after translucent
 * terrain. Parts of one renderer with equal batch keys are drawn in a single call, in submission order.
 */
@OnlyIn(Dist.CLIENT)
@Mod.EventBusSubscriber(modid = GTLEnhancedcore.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class SceneScheduler {

    private static final Map<ResourceLocation, ProviderHandle> PROVIDERS = new HashMap<>();

    private static Frame open;

    private SceneScheduler() {}

    static ProviderHandle register(ResourceLocation id) {
        return PROVIDERS.computeIfAbsent(id, ProviderHandle::new);
    }

    static SceneFrame openFrame() {
        return open;
    }

    @SubscribeEvent
    public static void onRenderStage(RenderLevelStageEvent event) {
        RenderLevelStageEvent.Stage stage = event.getStage();
        if (stage == RenderLevelStageEvent.Stage.AFTER_SKY) {
            open = new Frame(event.getCamera().getPosition(), event.getFrustum());
        } else if (stage == RenderLevelStageEvent.Stage.AFTER_PARTICLES) {
            Frame frame = open;
            open = null;
            if (frame != null) {
                frame.flush(event.getPoseStack());
            }
        } else if (stage == RenderLevelStageEvent.Stage.AFTER_LEVEL) {
            open = null;
        }
    }

    private static final class Frame implements SceneFrame, PartDrawContext {

        private final Vec3 camera;
        private final Frustum frustum;
        private final List<ScenePart<?>> parts = new ArrayList<>();
        private final Set<PartKey> keys = new HashSet<>();
        private PoseStack poseStack;

        private Frame(Vec3 camera, Frustum frustum) {
            this.camera = camera;
            this.frustum = frustum;
        }

        @Override
        public double getCameraX() {
            return camera.x;
        }

        @Override
        public double getCameraY() {
            return camera.y;
        }

        @Override
        public double getCameraZ() {
            return camera.z;
        }

        @Override
        public void submit(ScenePart<?> part) {
            if (!keys.add(part.getKey())) {
                return;
            }
            PartBounds bounds = part.getBounds();
            if (!bounds.valid() || !frustum.isVisible(bounds.enclosing())) {
                return;
            }
            parts.add(part);
        }

        @Override
        public SceneFrame getFrame() {
            return this;
        }

        @Override
        public PoseStack getPoseStack() {
            return poseStack;
        }

        private void flush(PoseStack pose) {
            if (parts.isEmpty()) {
                return;
            }
            this.poseStack = pose;
            int index = 0;
            while (index < parts.size()) {
                ScenePart<?> first = parts.get(index);
                List<ScenePart<Object>> group = new ArrayList<>();
                while (index < parts.size()) {
                    ScenePart<?> candidate = parts.get(index);
                    if (candidate.getRenderer() != first.getRenderer()
                            || !java.util.Objects.equals(candidate.getBatchKey(), first.getBatchKey())) {
                        break;
                    }
                    group.add(cast(candidate));
                    index++;
                }
                draw(first, group);
            }
            parts.clear();
            keys.clear();
            this.poseStack = null;
        }

        @SuppressWarnings("unchecked")
        private static ScenePart<Object> cast(ScenePart<?> part) {
            return (ScenePart<Object>) part;
        }

        @SuppressWarnings("unchecked")
        private void draw(ScenePart<?> first, List<ScenePart<Object>> group) {
            PartRenderer<Object> renderer = (PartRenderer<Object>) first.getRenderer();
            poseStack.pushPose();
            try {
                renderer.draw(this, group);
            } finally {
                poseStack.popPose();
            }
        }
    }
}
