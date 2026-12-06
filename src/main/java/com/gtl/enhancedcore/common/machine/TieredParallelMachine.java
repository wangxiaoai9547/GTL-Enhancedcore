package com.gtl.enhancedcore.common.machine;

import com.gregtechceu.gtceu.api.machine.IMachineBlockEntity;
import com.gregtechceu.gtceu.api.recipe.GTRecipe;
import com.gtl.enhancedcore.common.machine.galaxy.GalaxyLinks;
import com.gtl.enhancedcore.common.recipe.IvMaintenancePolicy;
import com.gtladd.gtladditions.api.recipe.FastRecipeModify;
import org.gtlcore.gtlcore.api.machine.trait.IRecipeCapabilityMachine;
import org.gtlcore.gtlcore.common.data.GTLRecipeModifiers;

/**
 * IV 四件套（等离子机床/精炼塔/质谱阵列/融合组装器），ADD 3.3 复合型机器。
 * 保留电压与并行仓规格；跨配方线程只由结构里的线程仓提供。
 */
public class TieredParallelMachine extends CompositeRecipesMachine {

    public TieredParallelMachine(IMachineBlockEntity holder, Object... args) {
        super(holder);
    }

    /** 无并行控制仓时并行数固定为 1（单配方运行），装仓后使用仓的并行数。 */
    @Override
    public int getMaxParallel() {
        if (GalaxyLinks.unlimited(this)) return Integer.MAX_VALUE;
        return Math.max(1, GTLRecipeModifiers.getHatchParallel(this));
    }

    /** 维护仓不能缩短耗时（2.7.7 四台 IV 规则）；子类可改回原生维护倍率。 */
    public boolean ivMaintenancePenalty() {
        return true;
    }

    /** 维护倍率折成 EUt 倍率，保持「维护仓只加价不加速」的原口径。 */
    @Override
    public FastRecipeModify.ReduceResult modifyRecipe(GTRecipe recipe) {
        if (!ivMaintenancePenalty()) return super.modifyRecipe(recipe);
        var maintenance = ((IRecipeCapabilityMachine) this).getMaintenanceMachine();
        double multiplier = maintenance == null ? 1.0 : maintenance.getDurationMultiplier();
        return new FastRecipeModify.ReduceResult(IvMaintenancePolicy.durationMultiplier(multiplier), 1.0);
    }
}
