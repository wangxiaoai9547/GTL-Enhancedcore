package com.gtl.enhancedcore.common.recipe;

import com.gregtechceu.gtceu.api.capability.recipe.RecipeCapability;
import com.gregtechceu.gtceu.api.machine.MetaMachine;
import com.gregtechceu.gtceu.api.machine.trait.RecipeLogic;
import com.gregtechceu.gtceu.api.recipe.GTRecipe;
import com.gregtechceu.gtceu.api.recipe.content.Content;
import com.gtl.enhancedcore.common.config.MachineOverrideConfig;
import com.gtladd.gtladditions.common.machine.multiblock.controller.ArcanicAstrograph;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import net.minecraft.network.chat.Component;
import org.gtlcore.gtlcore.api.machine.trait.ILockRecipe;
import org.gtlcore.gtlcore.api.recipe.IGTRecipe;
import org.gtlcore.gtlcore.api.recipe.IAdditionalRecipeIterator;
import org.gtlcore.gtlcore.api.recipe.IParallelLogic;
import org.gtlcore.gtlcore.api.recipe.RecipeRunnerHelper;
import org.gtlcore.gtlcore.common.data.GTLRecipeTypes;
import org.gtlcore.gtlcore.common.machine.multiblock.electric.HarmonyMachine;

/** 「和谐之眼」的 ADD 3.3 合批：原生机器实体不变，只把多条宇宙模拟配方合成一次启动。 */
public final class HarmonyAddRecipes {
    public static final int THREADS = 128;
    public static final String RECIPE_COUNT = "gtleHarmonyAddRecipeCount";

    private HarmonyAddRecipes() {}

    public static boolean enabled(MetaMachine machine) {
        if (!MachineOverrideConfig.current().enhanceOriginalMachines()) return false;
        var id = machine.getDefinition().getId();
        return id.getNamespace().equals("gtceu") && id.getPath().equals("eye_of_harmony")
                || id.getNamespace().equals("gtladditions") && id.getPath().equals("arcanic_astrograph");
    }

    /** 每个被准入的配方只扣一次启动；Arcanic 保留其原生并行。 */
    public static GTRecipe cosmos(HarmonyMachine owner, RecipeLogic logic) {
        if (!owner.hasProxies()) return null;
        var candidates = new ArrayList<GTRecipe>();
        var lock = (ILockRecipe) logic;
        if (lock.isLock() && lock.getLockRecipe() != null) {
            var recipe = lock.getLockRecipe();
            if (recipe.recipeType == GTLRecipeTypes.COSMOS_SIMULATION_RECIPES) candidates.add(recipe);
        } else {
            var iterator = GTLRecipeTypes.COSMOS_SIMULATION_RECIPES.getLookup().getRecipeIterator(owner,
                    recipe -> RecipeRunnerHelper.matchRecipe(owner, recipe)
                            && recipe.checkConditions(logic).isSuccess());
            ((IAdditionalRecipeIterator) iterator).setUseDiveIngredientTreeFind(true);
            var distinct = new LinkedHashSet<GTRecipe>();
            while (iterator.hasNext()) distinct.add(iterator.next());
            candidates.addAll(distinct);
        }
        candidates.sort(Comparator.comparing(recipe -> recipe.id.toString()));
        if (lock.isLock() && lock.getLockRecipe() == null && !candidates.isEmpty()) {
            lock.setLockRecipe(candidates.getFirst());
            candidates.subList(1, candidates.size()).clear();
        }
        long maximum = maximumParallel(owner);
        var preview = new ArrayList<GTRecipe>();
        for (var recipe : candidates) {
            if (!RecipeRunnerHelper.matchRecipeInput(owner, recipe) || !recipe.checkConditions(logic).isSuccess()) continue;
            long parallel = IParallelLogic.getMaxParallel(owner, recipe, maximum);
            if (parallel <= 0) continue;
            GTRecipe scaled = RecipeMath.multipleRecipe(recipe.copy(), parallel);
            if (!RecipeRunnerHelper.matchRecipeInput(owner, scaled)) continue;
            preview.add(scaled);
            // 合并后的输出必须放得下；放不下就丢弃这一条，不消耗已准入的部分。
            if (!RecipeRunnerHelper.matchRecipeOutput(owner, merge(preview))) preview.removeLast();
        }
        if (preview.isEmpty()) return null;
        GTRecipe batch = merge(preview);
        batch.data.putInt(RECIPE_COUNT, preview.size());
        long operations = 0;
        for (GTRecipe recipe : preview) operations = Math.addExact(operations, Math.max(1, IGTRecipe.of(recipe).getRealParallels()));
        IGTRecipe.of(batch).setRealParallels(operations);
        IGTRecipe.of(batch).setBatchProcessed(true);
        return batch;
    }

    private static long maximumParallel(HarmonyMachine owner) {
        if (!(owner instanceof ArcanicAstrograph astrograph) || owner.getLevel() == null) return 1L;
        return Math.max(1, ArcanicAstrograph.Companion.getMachineParallel(owner.getLevel(), astrograph));
    }

    private static GTRecipe merge(List<GTRecipe> recipes) {
        GTRecipe result = recipes.getFirst().copy();
        result.data = result.data.copy();
        result.inputs.clear();
        result.outputs.clear();
        result.tickInputs.clear();
        result.tickOutputs.clear();
        result.conditions.clear();
        for (GTRecipe recipe : recipes) {
            append(result.outputs, recipe.outputs);
            append(result.tickInputs, recipe.tickInputs);
            append(result.tickOutputs, recipe.tickOutputs);
            result.conditions.addAll(recipe.conditions);
        }
        return result;
    }

    private static void append(Map<RecipeCapability<?>, List<Content>> target,
                               Map<RecipeCapability<?>, List<Content>> source) {
        source.forEach((capability, contents) -> target.computeIfAbsent(capability, ignored -> new ArrayList<>())
                .addAll(contents));
    }

    public static void appendDisplay(HarmonyMachine machine, List<Component> lines) {
        if (!enabled(machine) || !machine.isFormed()) return;
        lines.add(Component.translatable("gtl_enhancedcore.gui.harmony_add_threads", THREADS));
        var logic = machine.getRecipeLogic();
        var recipe = logic.getLastRecipe();
        int active = recipe != null && !logic.isIdle() && !logic.isSuspend() ? recipe.data.getInt(RECIPE_COUNT) : 0;
        lines.add(Component.translatable("gtl_enhancedcore.gui.harmony_add_active", active));
    }
}
