package com.gtl.enhancedcore.client.renderer.scene;

import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

/** Client-only entry point to the world effect compositor; call it on the render thread. */
@OnlyIn(Dist.CLIENT)
public final class SceneRendering {

    private SceneRendering() {}

    /** Registers a provider once for the client's lifetime. */
    public static ProviderHandle register(ResourceLocation id) {
        return SceneScheduler.register(id);
    }

    /** The main-view frame while it accepts submissions, else null. */
    public static SceneFrame frame() {
        return SceneScheduler.openFrame();
    }
}
