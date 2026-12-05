package com.gtl.enhancedcore.client.renderer.scene;

import net.minecraft.core.BlockPos;

/** One part slot of one block; a frame holds at most one part per key. */
public record PartKey(ProviderHandle provider, long instance, int part) {

    public static PartKey block(ProviderHandle provider, BlockPos pos, int part) {
        return new PartKey(provider, pos.asLong(), part);
    }
}
