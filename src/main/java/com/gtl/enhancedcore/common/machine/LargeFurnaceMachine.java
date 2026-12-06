package com.gtl.enhancedcore.common.machine;

import com.gregtechceu.gtceu.api.GTValues;
import com.gregtechceu.gtceu.api.machine.IMachineBlockEntity;
import com.gregtechceu.gtceu.api.recipe.GTRecipeType;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import org.gtlcore.gtlcore.common.data.GTLRecipeModifiers;

/**
 * 大型电炉 —— 11×12×10 多方块，使用 GTCEu FURNACE_RECIPES，ADD 3.3 复合型机器。
 * - ADD 三档模式可切换；跨配方线程只由结构里的线程仓提供。
 * - LV 基准：基础并行 64；电压每高于 LV 一级，并行 ×2。
 * - 并行控制仓：最多 1 个，并行再乘仓倍率（GTLRecipeModifiers.getHatchParallel，只乘一次）。
 */
public class LargeFurnaceMachine extends CompositeRecipesMachine {

    /** LV 基础并行。 */
    public static final int BASE_PARALLEL = 64;

    public LargeFurnaceMachine(IMachineBlockEntity holder, Object... args) {
        super(holder);
    }

    @Override
    public boolean keepSubscribing() {
        return true;
    }

    public static int getBaseParallel() {
        return BASE_PARALLEL;
    }

    /** 电压并行：LV 基础 64，每高于 LV 一级 ×2；移位并钳制到 int 上限防溢出。 */
    public int getParallelForTier() {
        int tier = this.getTier();
        long result = (long) getBaseParallel() << Math.min(30, Math.max(0, tier - GTValues.LV));
        return (int) Math.min(Integer.MAX_VALUE, result);
    }

    /** 总并行 = 电压并行 × 并行控制仓倍率（官方 GTLRecipeModifiers.getHatchParallel，只乘一次）。 */
    @Override
    public int getMaxParallel() {
        if (com.gtl.enhancedcore.common.machine.galaxy.GalaxyLinks.unlimited(this)) return Integer.MAX_VALUE;
        long result = (long) this.getParallelForTier() * (long) GTLRecipeModifiers.getHatchParallel(this);
        return (int) Math.min(Integer.MAX_VALUE, result);
    }

    public static Component getRecipeTypeName(GTRecipeType type) {
        ResourceLocation rl = type.registryName;
        return Component.translatable("tooltip.gtl_enhancedcore.available_recipe",
                        Component.translatable(rl.getNamespace() + "." + rl.getPath()).withStyle(ChatFormatting.DARK_PURPLE))
                .withStyle(ChatFormatting.GRAY);
    }

    /** 所有机器 Tooltip 底部的双语彩虹水印；颜色码存放在语言文件。 */
    public static Component getCreditLine() {
        return Component.translatable("tooltip.gtl_enhancedcore.credit");
    }
}
