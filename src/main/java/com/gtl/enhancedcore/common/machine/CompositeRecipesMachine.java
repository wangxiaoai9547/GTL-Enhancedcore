package com.gtl.enhancedcore.common.machine;

import com.gregtechceu.gtceu.api.machine.IMachineBlockEntity;
import com.gregtechceu.gtceu.api.recipe.GTRecipeType;
import com.gregtechceu.gtceu.common.data.GTRecipeTypes;
import com.gtladd.gtladditions.api.machine.MultipleRecipesTypesMachine;
import com.gtl.enhancedcore.common.recipe.iv.IvMachineScope;

/**
 * ADD 3.3 复合型机器基类（用户 2026-12-05 指定）。
 *
 * <p>复合型 = ADD 自带的并发引擎（{@code MultiModeRecipeLogic}）。机器注册的全部配方类型
 * 同时可用；均分 / 极限 / 并发三档由玩家在 ADD 的模式配置里自行切换。
 * 跨配方引擎的线程数只由结构里的线程仓提供（见 {@link ThreadHatchSupport}），
 * 没装线程仓时按 1 条计，不再使用任何机器自带的固定线程基准。
 *
 * <p>调度、并行分配、取电与出料全部走 ADD，本模组不再自带第二套引擎。
 */
public abstract class CompositeRecipesMachine extends MultipleRecipesTypesMachine {

    /** ADD 3.3 并发档把引擎线程按 2 条折算成 1 条并发。 */
    private static final int SLOT_DIVISOR = 2;

    protected CompositeRecipesMachine(IMachineBlockEntity holder) {
        super(holder);
        // 复合配方类型扩展只对这些机器生效；IV 隔离白名单机器必须保持独立，二者不允许重叠。
        var definition = holder.getDefinition();
        var id = definition == null ? null : definition.getId();
        assert id == null || !IvMachineScope.nativeTarget(id)
                : "复合互斥：机器不得同时属于 CompositeRecipesMachine 与 IV 隔离白名单：" + id;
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

    /** 与 {@link #getMultiRecipeTypes()} 同源：超级猪咪样板总成读的是这个列表。 */
    @Override
    public GTRecipeType[] getRecipeTypes() {
        return getMultiRecipeTypes();
    }

    /** 切换来源与多类型表保持一致，空表安全，越界索引按长度回绕。 */
    @Override
    public int getActiveRecipeType() {
        var types = getMultiRecipeTypes();
        return types.length == 0 ? 0 : Math.floorMod(super.getActiveRecipeType(), types.length);
    }

    @Override
    public void setActiveRecipeType(int index) {
        var types = getMultiRecipeTypes();
        super.setActiveRecipeType(types.length == 0 ? 0 : Math.floorMod(index, types.length));
    }

    /** 空类型或越界索引都退化为 dummy，绝不让引擎在加载阶段抛异常。 */
    @Override
    public GTRecipeType getRecipeType() {
        var types = getMultiRecipeTypes();
        if (types.length == 0) return GTRecipeTypes.DUMMY_RECIPES;
        return types[Math.floorMod(getActiveRecipeType(), types.length)];
    }

    /**
     * ADD 默认实现直接取 {@code multiRecipeTypes[activeRecipeType]}，空表会越界。
     * ADD 3.3 的配方查找走 {@code multiRecipeType.lookup}，所以这里也必须做同样的兜底。
     */
    @Override
    public GTRecipeType getMultiRecipeType() {
        var types = getMultiRecipeTypes();
        if (types.length == 0) return GTRecipeTypes.DUMMY_RECIPES;
        return types[Math.floorMod(getActiveRecipeType(), types.length)];
    }

    /**
     * 引擎线程口径：装了线程仓才有线程，且 {@code max(机器自身, 仓)}；
     * 没装线程仓返回 0（引擎门控关闭，退回原生逻辑）。
     */
    @Override
    public int getThread() {
        int hatch = ThreadHatchSupport.threads(this);
        if (hatch <= 0) {
            return 0;
        }
        long slots = Math.max((long) super.getThread(), (long) hatch * SLOT_DIVISOR);
        return (int) Math.min(Integer.MAX_VALUE, slots);
    }
}
