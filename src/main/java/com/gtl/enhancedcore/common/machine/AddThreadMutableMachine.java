package com.gtl.enhancedcore.common.machine;

import com.gregtechceu.gtceu.api.machine.IMachineBlockEntity;
import com.gtl.enhancedcore.common.machine.galaxy.GalaxyLinks;

/**
 * 「ADD 跨配方线程」接入的公共基类（用户 2026-10-12 指定，2026-12-05 改为 ADD 3.3 复合型）。
 *
 * <p>线程完全由 ADD 自带的并发引擎调度，机器只声明线程数与并行基准。
 */
public abstract class AddThreadMutableMachine extends CompositeRecipesMachine {

    public static final int DEFAULT_ADD_CROSS_RECIPE_THREADS = 128;

    /** 机器显示名，用于日志与诊断。 */
    private final String path;

    protected AddThreadMutableMachine(IMachineBlockEntity holder, String path, Object... args) {
        super(holder);
        this.path = path;
    }

    /** 供日志使用。 */
    public final String machinePath() {
        return path;
    }

    /**
     * 该机器改造前的并行基准；{@code <= 0} 表示沿用并行仓并行。
     *
     * <p>ADD 的引擎只读 {@code getMaxParallel()}，<b>不经过</b> {@code MachineDefinition.getRecipeModifier()}。
     * 因此改造前靠 recipeModifier 设定的固定并行必须在此声明，否则会掉成并行仓的值。
     */
    protected int parallelBaseline() {
        return 0;
    }

    protected int threadBaseline() {
        return DEFAULT_ADD_CROSS_RECIPE_THREADS;
    }

    /** 并行：有固定基准则用基准，否则沿用并行仓并行。 */
    @Override
    public int getMaxParallel() {
        if (GalaxyLinks.unlimited(this)) return Integer.MAX_VALUE;
        int baseline = parallelBaseline();
        return baseline > 0 ? baseline
                : Math.max(1, org.gtlcore.gtlcore.common.data.GTLRecipeModifiers.getHatchParallel(this));
    }

    @Override
    public int crossRecipeThreads() {
        return threadBaseline();
    }
}
