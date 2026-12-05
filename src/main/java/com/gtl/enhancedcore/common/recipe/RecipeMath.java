package com.gtl.enhancedcore.common.recipe;

import com.gregtechceu.gtceu.api.capability.recipe.EURecipeCapability;
import com.gregtechceu.gtceu.api.capability.recipe.FluidRecipeCapability;
import com.gregtechceu.gtceu.api.capability.recipe.ItemRecipeCapability;
import com.gregtechceu.gtceu.api.capability.recipe.RecipeCapability;
import com.gregtechceu.gtceu.api.recipe.GTRecipe;
import com.gregtechceu.gtceu.api.recipe.content.Content;
import com.gregtechceu.gtceu.api.recipe.content.ContentModifier;
import com.gregtechceu.gtceu.data.recipe.builder.GTRecipeBuilder;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.gtlcore.gtlcore.api.recipe.IGTRecipe;

/** 3.6 {@code RecipeCalculationHelper} 的最小替代：只保留本模组用到的缩放与计时构造。 */
public final class RecipeMath {

    private RecipeMath() {}

    /** 按并行数复制并缩放一份配方；返回新对象，调用方的副本原样保留。 */
    public static GTRecipe multipleRecipe(GTRecipe recipe, long parallel) {
        GTRecipe copy = recipe.copy();
        copy.data = recipe.data.copy();
        ContentModifier modifier = ContentModifier.multiplier(parallel);
        scale(copy.inputs, modifier, parallel);
        scale(copy.tickInputs, modifier, parallel);
        scale(copy.tickOutputs, modifier, parallel);
        scale(copy.outputs, modifier, parallel);
        IGTRecipe.of(copy).setRealParallels(Math.max(1L, parallel));
        return copy;
    }

    private static void scale(Map<RecipeCapability<?>, List<Content>> contents, ContentModifier modifier, long parallel) {
        contents.replaceAll((capability, list) -> {
            if (list.isEmpty() || parallel <= 1) return list;
            List<Content> scaled = new ArrayList<>(list.size());
            for (Content content : list) scaled.add(content.copy(capability, modifier));
            return scaled;
        });
    }

    /** 用总能量与机器电压折算一个最小配方，仅用于计时/取电，不参与实际扣料。 */
    public static GTRecipe buildNormalRecipe(List<Content> itemOutputs, List<Content> fluidOutputs,
                                             double totalEnergy, long voltage, int minimumDuration) {
        long v = Math.max(1L, voltage);
        int duration = (int) Math.max(minimumDuration, Math.min(Integer.MAX_VALUE, (long) (totalEnergy / v)));
        long eut = Math.max(0L, (long) Math.ceil(totalEnergy / Math.max(1, duration)));
        GTRecipeBuilder builder = GTRecipeBuilder.ofRaw().duration(duration);
        builder.tickInput.put(EURecipeCapability.CAP, List.of(new Content(eut, 10000, 10000, 0, null, null)));
        if (!itemOutputs.isEmpty()) builder.output.put(ItemRecipeCapability.CAP, itemOutputs);
        if (!fluidOutputs.isEmpty()) builder.output.put(FluidRecipeCapability.CAP, fluidOutputs);
        return builder.buildRawRecipe();
    }
}
