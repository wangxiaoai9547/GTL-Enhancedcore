package com.gtl.enhancedcore.common.machine;

import com.gregtechceu.gtceu.api.machine.IMachineBlockEntity;

/**
 * QFT（量子力场推进器）的 ADD 3.3 复合型接入（用户 2026-12-05 指定）。
 *
 * <p>并行沿用并行仓当前并行；跨配方线程固定 {@value #CROSS_RECIPE_THREADS}（用户指定）。
 * 常驻并发引擎，全部配方类型同时可用。
 */
public class QftMutableMachine extends CompositeRecipesMachine {

    /** 跨配方线程数。 */
    public static final int CROSS_RECIPE_THREADS = 512;

    public QftMutableMachine(IMachineBlockEntity holder, Object... args) {
        super(holder);
    }

    @Override
    public int crossRecipeThreads() {
        return CROSS_RECIPE_THREADS;
    }
}
