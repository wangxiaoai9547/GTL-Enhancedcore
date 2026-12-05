package com.gtl.enhancedcore.common.machine;

import com.gregtechceu.gtceu.api.machine.IMachineBlockEntity;
import com.gregtechceu.gtceu.api.recipe.GTRecipeType;
import com.gregtechceu.gtceu.common.data.GTRecipeTypes;
import com.gtladd.gtladditions.api.machine.MultipleRecipesTypesMachine;
import com.gtladd.gtladditions.config.GTLAddMachineMode;

/**
 * ADD 3.3 复合型机器基类（用户 2026-12-05 指定）。
 *
 * <p>复合型 = ADD 自带的并发引擎（{@code MultiModeRecipeLogic}）常驻接管，机器注册的全部配方类型
 * 同时可用。本类只做两件事：
 * <ul>
 *   <li>把机器模式锁死在并发档，引擎不再回落单配方逻辑；</li>
 *   <li>把 3.6 口径的「跨配方线程数」换算成引擎口径（并发条数 = 引擎线程 / 2）。</li>
 * </ul>
 *
 * <p>调度、并行分配、取电与出料全部走 ADD，本模组不再自带第二套引擎。
 */
public abstract class CompositeRecipesMachine extends MultipleRecipesTypesMachine {

    /** 3.6 口径跨配方线程数的默认值。 */
    public static final int DEFAULT_THREADS = 128;

    protected CompositeRecipesMachine(IMachineBlockEntity holder) {
        super(holder);
    }

    /**
     * ADD 3.3 的 {@code MultipleRecipesTypesMachine} 把 {@code multiRecipeTypes} 默认为空数组，
     * 子类不给出就会在 {@code getRecipeType()} 里取 {@code [0]} 越界（实机放置即崩）。
     * 这里统一取机器定义上注册的配方类型。
     */
    @Override
    public GTRecipeType[] getMultiRecipeTypes() {
        var definition = getDefinition();
        var types = definition == null ? null : definition.getRecipeTypes();
        return types == null ? new GTRecipeType[0] : types;
    }

    /** 空类型或越界索引都退化为 dummy，绝不让引擎在加载阶段抛异常。 */
    @Override
    public GTRecipeType getRecipeType() {
        var types = getMultiRecipeTypes();
        if (types.length == 0) return GTRecipeTypes.DUMMY_RECIPES;
        return types[Math.floorMod(getActiveRecipeType(), types.length)];
    }

    /** 复合型常驻：锁定并发档，不接受玩家改档。 */
    @Override
    public GTLAddMachineMode getAddMode() {
        return GTLAddMachineMode.CONCURRENT_MODE;
    }

    @Override
    public void setAddMode(GTLAddMachineMode mode) {
        // 复合型由机器锁定
    }

    /** 3.6 口径的跨配方线程数（同时并发几条配方）；子类覆写。 */
    public int crossRecipeThreads() {
        return DEFAULT_THREADS;
    }

    /** 引擎线程口径 = 线程数 × 2，使并发条数回到 {@link #crossRecipeThreads()}。 */
    @Override
    public int getThread() {
        long doubled = (long) Math.max(1, crossRecipeThreads()) * 2L;
        return (int) Math.min(Integer.MAX_VALUE, doubled);
    }
}
