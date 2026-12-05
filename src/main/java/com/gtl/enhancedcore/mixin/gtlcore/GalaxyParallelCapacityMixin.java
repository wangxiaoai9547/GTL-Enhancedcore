package com.gtl.enhancedcore.mixin.gtlcore;
import com.gregtechceu.gtceu.api.machine.trait.RecipeLogic;
import com.gregtechceu.gtceu.api.machine.multiblock.WorkableElectricMultiblockMachine;
import com.gregtechceu.gtceu.api.recipe.GTRecipe;
import com.gtl.enhancedcore.common.machine.galaxy.GalaxyLinks;
import org.gtlcore.gtlcore.common.machine.trait.MultipleRecipesLogic;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Dynamic;
import org.spongepowered.asm.mixin.injection.*;
@Mixin(value=MultipleRecipesLogic.class,remap=false,priority=1300)
public abstract class GalaxyParallelCapacityMixin {
    // The second long local is the remaining batch budget in both GTLCore and ADD's
    // overwrite. Set it once, rather than regranting capacity for every candidate.
    @ModifyVariable(method="getRecipe",at=@At(value="STORE",ordinal=0),ordinal=1,require=1)
    private long galaxy$capacity(long original) {
        var machine = (WorkableElectricMultiblockMachine)((RecipeLogic)(Object)this).getMachine();
        if (!GalaxyLinks.active(machine)) return original;
        return GalaxyLinks.unlimited(machine) ? (long)Integer.MAX_VALUE * Integer.MAX_VALUE
                : (long)((org.gtlcore.gtlcore.api.machine.multiblock.ParallelMachine)machine).getMaxParallel()
                        * GalaxyLinks.nativeMultipleRecipeThreads(machine);
    }
    // 这个方法是 ADD 3.6 自己的 mixin（com.gtladd.gtladditions.mixin.gtlcore.machine.trait.MultipleRecipesLogicMixin）
    // 往 gtlcore 里加的；ADD 3.3 没有它 ⇒ 目标不存在。require=0 让它在 3.3 上静默跳过，
    // 否则 enhancedcore 的 required=true 配置会把它当关键注入失败直接崩游戏（2026-12-05 15:45 实测）。
    @Dynamic("com.gtladd.gtladditions.mixin.gtlcore.machine.trait.MultipleRecipesLogicMixin")
    @ModifyVariable(method="gtladditions$getWirelessRecipe",at=@At(value="STORE",ordinal=0),ordinal=0,require=0)
    private long galaxy$wirelessCapacity(long original) { return galaxy$capacity(original); }
}
