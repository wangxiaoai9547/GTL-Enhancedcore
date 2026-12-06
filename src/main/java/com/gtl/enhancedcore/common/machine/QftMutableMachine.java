package com.gtl.enhancedcore.common.machine;

import com.gregtechceu.gtceu.api.machine.IMachineBlockEntity;

/**
 * QFT（量子力场推进器）的 ADD 3.3 复合型接入（用户 2026-12-05 指定）。
 *
 * <p>并行沿用并行仓当前并行；跨配方线程只由结构里的线程仓提供。
 * 全部配方类型同时可用，ADD 三档模式可切换。
 */
public class QftMutableMachine extends CompositeRecipesMachine {

    public QftMutableMachine(IMachineBlockEntity holder, Object... args) {
        super(holder);
    }
}
