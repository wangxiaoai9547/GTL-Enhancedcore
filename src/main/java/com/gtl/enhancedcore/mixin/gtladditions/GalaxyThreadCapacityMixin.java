package com.gtl.enhancedcore.mixin.gtladditions;

import com.gregtechceu.gtceu.api.machine.multiblock.WorkableElectricMultiblockMachine;
import com.gtl.enhancedcore.common.machine.galaxy.GalaxyLinks;
import com.gtladd.gtladditions.api.machine.MultipleRecipesMachine;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import org.spongepowered.asm.mixin.Mixin;

/**
 * ADD 3.3 用 {@link MultipleRecipesMachine#getThread()} 作为并发基准。
 * 在天球连接站加成后，引擎会再按 SLOT_DIVISOR=2 折算实际并发。
 */
@Mixin(value = MultipleRecipesMachine.class, remap = false, priority = 1100)
public abstract class GalaxyThreadCapacityMixin {
    @WrapMethod(method = "getThread")
    private int galaxy$threads(Operation<Integer> original) {
        int threads = original.call();
        return (Object) this instanceof WorkableElectricMultiblockMachine machine
                ? GalaxyLinks.threads(machine, threads) : threads;
    }
}
