package com.gtl.enhancedcore.client.renderer.scene;

/** One main-view frame, valid while it accepts submissions. */
public interface SceneFrame {

    double getCameraX();

    double getCameraY();

    double getCameraZ();

    /** Parts submitted after the frame closed, or with a key the frame already holds, are dropped. */
    void submit(ScenePart<?> part);
}
