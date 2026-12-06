package com.gtl.enhancedcore.common.recipe;

import com.gregtechceu.gtceu.api.capability.recipe.EURecipeCapability;
import com.gregtechceu.gtceu.api.machine.multiblock.WorkableElectricMultiblockMachine;
import com.gregtechceu.gtceu.api.machine.trait.RecipeLogic;
import com.gregtechceu.gtceu.api.recipe.GTRecipe;
import com.gregtechceu.gtceu.api.recipe.RecipeHelper;
import com.gtl.enhancedcore.common.machine.galaxy.GalaxyLinks;
import com.gtl.enhancedcore.common.machine.galaxy.GalaxyPower;
import com.gtladd.gtladditions.api.machine.MultipleRecipesMachine;
import java.math.BigDecimal;
import java.math.BigInteger;
import org.gtlcore.gtlcore.api.recipe.IGTRecipe;
import org.gtlcore.gtlcore.api.recipe.RecipeExtensionCopier;
import org.gtlcore.gtlcore.common.machine.trait.MultipleRecipesLogic;

/** ADD 3.3 并发引擎的批次准备：只处理固定能量配方，搜索阶段不扣料。 */
public final class GalaxyNativeRecipePreparation {
    private static final int BATCH_TICKS = 20;
    static final String EXACT_ENERGY_TAG = "gtle_galaxy_native_energy";

    private GalaxyNativeRecipePreparation() {}

    /** 只有固定能耗的工作能在不改 tick IO / 研究进度的前提下压缩窗口。 */
    public static boolean energyOnly(GTRecipe recipe) {
        return !recipe.data.getBoolean("duration_is_total_cwu")
                && recipe.tickInputs.entrySet().stream().noneMatch(entry ->
                        entry.getKey() != EURecipeCapability.CAP && !entry.getValue().isEmpty())
                && recipe.tickOutputs.values().stream().noneMatch(contents -> !contents.isEmpty());
    }

    public static int minimumDuration(GTRecipe recipe) {
        return energyOnly(recipe) ? Math.min(BATCH_TICKS, recipe.duration) : recipe.duration;
    }

    /** 3.3 的并发引擎都继承 gtlcore 的 MultipleRecipesLogic。 */
    public static boolean supports(RecipeLogic logic) {
        return logic instanceof MultipleRecipesLogic;
    }

    /**
     * ADD 3.3 的多配方类型机器若未覆写 {@code multiRecipeTypes}，{@code getRecipeType()} 会取空数组的 [0] 越界。
     * 所有会读配方类型的地方都应先过这一关。
     */
    public static boolean hasRecipeTypes(Object machine) {
        return !(machine instanceof com.gtladd.gtladditions.api.machine.IMultipleRecipeTypeMachine multi)
                || multi.getMultiRecipeTypes().length > 0;
    }

    /** 保留原生判定，但不匹配、不消耗共享库存。 */
    public static boolean allowed(RecipeLogic logic, GTRecipe recipe) {
        if (!supports(logic)) return true;
        var machine = (WorkableElectricMultiblockMachine) logic.getMachine();
        if (IGTRecipe.of(recipe).getEuTier() > GalaxyPower.tier(machine, machine.getTier())
                || !recipe.checkConditions(logic).isSuccess()) return false;
        var dataCheck = ((MultipleRecipesLogic) logic).getDataCheck();
        return dataCheck == null || dataCheck.test(recipe.data, machine);
    }

    /** 只在最终准入时调用一次，绝不在候选搜索或二分模拟里调用。 */
    public static boolean beforeAdmission(RecipeLogic logic) {
        if (!supports(logic)) return true;
        var machine = (WorkableElectricMultiblockMachine) logic.getMachine();
        return machine.hasProxies() && machine.getOverclockVoltage() > 0;
    }

    /**
     * 把一个原生批次投影到原生最小时长，保留整数能量。
     * 额外 tick 能力与 total-CWU 研究保持原调度器。
     */
    public static GTRecipe prepare(RecipeLogic logic, GTRecipe origin) {
        if (!supports(logic) || origin.duration <= 0 || !energyOnly(origin)) return null;
        long baseEUt = RecipeHelper.getInputEUt(origin);
        if (baseEUt < 0) return null;
        BigInteger baseEnergy = BigInteger.valueOf(baseEUt).multiply(BigInteger.valueOf(origin.duration));
        BigDecimal exactEnergy = new BigDecimal(baseEnergy);
        BigInteger total = exactEnergy.toBigInteger();
        BigInteger ticks = BigInteger.valueOf(BATCH_TICKS);
        BigInteger eut = total.add(ticks.subtract(BigInteger.ONE)).divide(ticks);
        GTRecipe prepared = origin.copy();
        prepared.data = origin.data.copy();
        RecipeExtensionCopier.copy(origin, prepared);
        prepared.tickInputs.remove(EURecipeCapability.CAP);
        prepared.duration = BATCH_TICKS;
        prepared.data.putString(EXACT_ENERGY_TAG, exactEnergy.toPlainString());
        prepared.data.putString(GalaxyPower.EU_TAG, eut.toString());
        prepared.data.putString(GalaxyPower.LEFT_TAG, total.toString());
        IGTRecipe.of(prepared).setBatchProcessed(true);
        return prepared;
    }

    /** ADD 3.3 的机器线程已包含连接加成之外的全部基准，这里只取机器口径。 */
    public static int threads(RecipeLogic logic) {
        if (!supports(logic)) return 0;
        var machine = logic.getMachine();
        if (machine instanceof MultipleRecipesMachine multiple) return Math.max(1, multiple.getThreads());
        return GalaxyLinks.nativeMultipleRecipeThreads((WorkableElectricMultiblockMachine) machine);
    }
}
