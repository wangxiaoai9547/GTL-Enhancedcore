package com.gtl.enhancedcore.client.renderer.scene;

import net.minecraft.resources.ResourceLocation;

/** Identifies one registered effect provider for the client's lifetime. */
public final class ProviderHandle {

    private final ResourceLocation id;

    ProviderHandle(ResourceLocation id) {
        this.id = id;
    }

    public ResourceLocation getId() {
        return id;
    }

    @Override
    public String toString() {
        return id.toString();
    }
}
