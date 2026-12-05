package com.gtl.enhancedcore.client.renderer.scene;

/** Immutable; the payload stays unchanged until the frame ends. */
public final class ScenePart<P> {

    private final PartKey key;
    private final PartRenderer<P> renderer;
    private final P payload;
    private final PartBlend blend;
    private final PartBounds bounds;
    private final Object batchKey;

    private ScenePart(PartKey key, PartRenderer<P> renderer, P payload, PartBlend blend,
                      PartBounds bounds, Object batchKey) {
        this.key = key;
        this.renderer = renderer;
        this.payload = payload;
        this.blend = blend;
        this.bounds = bounds;
        this.batchKey = batchKey;
    }

    public PartKey getKey() {
        return key;
    }

    public PartRenderer<P> getRenderer() {
        return renderer;
    }

    public P getPayload() {
        return payload;
    }

    public PartBlend getBlend() {
        return blend;
    }

    public PartBounds getBounds() {
        return bounds;
    }

    public Object getBatchKey() {
        return batchKey;
    }

    public static <P> Builder<P> builder(PartKey key, PartRenderer<P> renderer, P payload) {
        return new Builder<>(key, renderer, payload);
    }

    public static final class Builder<P> {

        private final PartKey key;
        private final PartRenderer<P> renderer;
        private final P payload;
        private PartBlend blend = PartBlend.STRAIGHT;
        private PartBounds bounds;
        private Object batchKey;

        private Builder(PartKey key, PartRenderer<P> renderer, P payload) {
            this.key = key;
            this.renderer = renderer;
            this.payload = payload;
        }

        public Builder<P> blend(PartBlend blend) {
            this.blend = blend;
            return this;
        }

        public Builder<P> bounds(PartBounds bounds) {
            this.bounds = bounds;
            return this;
        }

        /** Equal keys group adjacent parts of one renderer into a single draw call. */
        public Builder<P> batchKey(Object batchKey) {
            this.batchKey = batchKey;
            return this;
        }

        public ScenePart<P> build() {
            if (bounds == null) {
                throw new IllegalStateException("A part must declare conservative bounds");
            }
            return new ScenePart<>(key, renderer, payload, blend, bounds, batchKey);
        }
    }
}
