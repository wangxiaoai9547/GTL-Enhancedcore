package com.gtl.enhancedcore.common.machine;

import com.gregtechceu.gtceu.api.machine.IMachineBlockEntity;

/** Wood distillation runs on ADD's composite engine; thread count comes from thread hatches. */
public final class WoodDistillationMutableMachine extends AddThreadMutableMachine {

    public WoodDistillationMutableMachine(IMachineBlockEntity holder) {
        super(holder, "wood_distillation");
    }
}
