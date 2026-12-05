package com.gtl.enhancedcore.common.machine;

import com.gregtechceu.gtceu.api.machine.IMachineBlockEntity;

/**
 * 虚空约束采矿场：同时注册大型虚空采矿与随机矿石两类配方，
 * 按用户要求统一走 ADD 3.3 复合型机器模式（并发调度由引擎接管）。
 */
public final class VoidConstrainedMiningFieldMachine extends CompositeRecipesMachine {
    public VoidConstrainedMiningFieldMachine(IMachineBlockEntity holder, Object... args) {
        super(holder);
    }
}
