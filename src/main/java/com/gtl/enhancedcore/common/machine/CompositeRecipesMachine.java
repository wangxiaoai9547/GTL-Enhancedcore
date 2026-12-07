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
 * 跨配方引擎的线程数只由结构里的线程仓提供（见 {@link ThreadHatchSupport}）；
 * 没装线程仓时 {@link #engineEngaged()} 为 false，交回上游原生逻辑。
 *
 * <p>调度、并行分配、取电与出料全部走 ADD，本模组不再自带第二套引擎。
 */
public abstract class CompositeRecipesMachine extends MultipleRecipesTypesMachine {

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
     * 引擎门控：<b>装线程仓 + 玩家切到并发档</b>才接管。
     *
     * <p>{@code getThread()} 保持 ADD 上游默认值（128），不再在这里按线程仓改写 ——
     * 线程仓的倍数补偿由 gtlmodular 的 {@code AddThreadHatchMixin} 在
     * {@code MultipleRecipesMachine#getThread} 上统一完成，两边不会各算一次。
     *
     * <p>没装线程仓时直接返回 {@code false}，交回 ADD 的原生
     * {@code createEngineFallbackLogic()}（gtlcore 多配方逻辑），
     * 不会出现「1 条线程的空转引擎」。
     */
    @Override
    public boolean engineEngaged() {
        return ThreadHatchSupport.threads(this) > 0 && super.engineEngaged();
    }

    /**
     * 给 gtlmodular 的门控协议（按方法名约定，无编译期依赖）：
     * 本机<b>本身没有</b> ADD 模式，ADD 模式页应由线程仓门控提供。
     */
    public boolean threadHatchGatedAddMode() {
        return true;
    }

    /** 没装线程仓时，Jade 的「GTLAdd机器模式」行也不显示。 */
    @Override
    public boolean useModes() {
        return ThreadHatchSupport.threads(this) > 0;
    }
}
