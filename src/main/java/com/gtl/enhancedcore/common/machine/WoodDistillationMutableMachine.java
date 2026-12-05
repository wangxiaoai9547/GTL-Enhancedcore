package com.gtl.enhancedcore.common.machine;

import com.gregtechceu.gtceu.api.machine.IMachineBlockEntity;

/** Wood distillation runs on ADD's composite engine with 15 cross-recipe threads. */
public final class WoodDistillationMutableMachine extends AddThreadMutableMachine {
    public static final int CROSS_RECIPE_THREADS = 15;

    public WoodDistillationMutableMachine(IMachineBlockEntity holder) {
        super(holder, "wood_distillation");
    }

    @Override
    protected int threadBaseline() {
        return CROSS_RECIPE_THREADS;
    }
}
