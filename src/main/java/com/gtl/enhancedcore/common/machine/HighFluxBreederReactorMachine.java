package com.gtl.enhancedcore.common.machine;

import com.gregtechceu.gtceu.api.machine.IMachineBlockEntity;

/**
 * 临界增殖反应堆（UHV）：ADD 3.3 复合型机器。
 * - 并行由<b>并行控制仓</b>提供（{@code getMaxParallel()} 取并行仓当前并行）。
 * - 跨配方线程固定 {@value #CROSS_RECIPE_THREADS} 条（用户指定，勿改）。
 * - 配方类型为 GTLCore 的裂变反应堆（{@code GTLRecipeTypes.FISSION_REACTOR_RECIPES}），在注册端声明。
 */
public final class HighFluxBreederReactorMachine extends CompositeRecipesMachine {

    /** 跨配方线程（用户指定，勿改）。 */
    public static final int CROSS_RECIPE_THREADS = 512;

    public HighFluxBreederReactorMachine(IMachineBlockEntity holder, Object... args) {
        super(holder);
    }

    @Override
    public int crossRecipeThreads() {
        return CROSS_RECIPE_THREADS;
    }
}
