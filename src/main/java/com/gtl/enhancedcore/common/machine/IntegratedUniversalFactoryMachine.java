package com.gtl.enhancedcore.common.machine;

import com.gregtechceu.gtceu.api.machine.IMachineBlockEntity;

/** Each installed feed/return combination opens a scheduling lane in the selected recipe family. */
public final class IntegratedUniversalFactoryMachine extends CompositeRecipesMachine {
    public static final int PARALLEL = 64;

    public IntegratedUniversalFactoryMachine(IMachineBlockEntity holder, Object... args) {
        super(holder);
    }

    @Override public int getMaxParallel() { return PARALLEL; }
    @Override public boolean keepSubscribing() { return true; }
}
