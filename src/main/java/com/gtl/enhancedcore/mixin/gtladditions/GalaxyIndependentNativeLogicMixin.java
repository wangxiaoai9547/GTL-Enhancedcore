package com.gtl.enhancedcore.mixin.gtladditions;

import com.gregtechceu.gtceu.api.recipe.GTRecipe;
import com.gtl.enhancedcore.common.recipe.GalaxyIndependentRecipeAccess;
import com.gtladd.gtladditions.api.machine.logic.MultipleRecipesLogic;
import com.gtladd.gtladditions.api.machine.logic.ThreadedMultipleRecipesLogic;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * ADD 3.3 的原生并发逻辑。
 *
 * <p>3.3 里 {@code GTLAddMultipleRecipesLogic}/{@code MutableRecipesLogic} 已不存在，
 * 统一由 {@link MultipleRecipesLogic} 与 {@link ThreadedMultipleRecipesLogic} 承担。
 */
@Mixin(value = {org.gtlcore.gtlcore.common.machine.trait.MultipleRecipesLogic.class,
        MultipleRecipesLogic.class, ThreadedMultipleRecipesLogic.class}, remap = false, priority = 1350)
public abstract class GalaxyIndependentNativeLogicMixin {
    // ADD 3.3 的 ThreadedMultipleRecipesLogic 没有 findAndHandleRecipe；强制注入会让
    // 该类在 JEI 注册多方块预览时被加载并抛 InvalidInjectionException，导致预览分类 0 配方被隐藏。
    // 改为非关键：GTLCore / ADD 的基础逻辑类仍有该方法时照常拦截，缺失的版本安全跳过。
    @Inject(method = "findAndHandleRecipe", at = @At("HEAD"), cancellable = true, require = 0)
    private void galaxy$search(CallbackInfo ci) {
        if (((GalaxyIndependentRecipeAccess) this).galaxy$blockNativeSearch()) ci.cancel();
    }

    @Inject(method = {"onRecipeFinish", "handleRecipeWorking"}, at = @At("HEAD"), cancellable = true, require = 0)
    private void galaxy$keepOwnedWork(CallbackInfo ci) {
        if (((GalaxyIndependentRecipeAccess) this).galaxy$hasIndependentJobs()) ci.cancel();
    }

    @WrapOperation(method = "onRecipeFinish", at = @At(value = "INVOKE", target =
            "Lorg/gtlcore/gtlcore/common/machine/trait/MultipleRecipesLogic;getRecipe()Lcom/gregtechceu/gtceu/api/recipe/GTRecipe;"),
            require = 0)
    private GTRecipe galaxy$stopMultipleRefill(org.gtlcore.gtlcore.common.machine.trait.MultipleRecipesLogic logic,
                                               Operation<GTRecipe> original) {
        return ((GalaxyIndependentRecipeAccess) this).galaxy$blockNativeSearch() ? null : original.call(logic);
    }
}
