package com.gtl.enhancedcore.client.renderer.scene;

import com.mojang.blaze3d.vertex.PoseStack;

/** Valid during one callback. */
public interface PartDrawContext {

    SceneFrame getFrame();

    /** Camera-relative; push/pop must balance. */
    PoseStack getPoseStack();
}
