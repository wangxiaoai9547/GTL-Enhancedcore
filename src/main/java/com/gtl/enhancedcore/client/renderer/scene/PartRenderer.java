package com.gtl.enhancedcore.client.renderer.scene;

import java.util.List;

/** Called on the render thread; the scheduler catches no exception. */
@FunctionalInterface
public interface PartRenderer<P> {

    /** Adjacent parts of this renderer with equal batch keys, in submission order. */
    void draw(PartDrawContext context, List<ScenePart<P>> parts);
}
