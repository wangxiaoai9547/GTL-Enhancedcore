package com.gtl.enhancedcore.client.renderer.scene;

/** A program's own blend state must equal the declaration. */
public enum PartBlend {
    OPAQUE,

    /** ONE, ONE_MINUS_SRC_ALPHA. */
    PREMULTIPLIED,

    /** SRC_ALPHA, ONE_MINUS_SRC_ALPHA. */
    STRAIGHT,

    /** ONE, ONE. */
    ADDITIVE,

    /** ONE, ONE_MINUS_SRC_COLOR. */
    SCREEN
}
