package com.gtl.enhancedcore.common.machine;

import com.gregtechceu.gtceu.api.machine.IMachineBlockEntity;
import com.gregtechceu.gtceu.api.machine.trait.RecipeLogic;

/** UHV fragment collector using ADD's composite engine and the upstream collection rates. */
public final class StarCoreStripperMachine extends CompositeRecipesMachine {
    /** 跨配方线程。 */
    public static final int CROSS_RECIPE_THREADS = 128;
    /** 能耗倍率。 */
    public static final double ENERGY_MULTIPLIER = 256.0;
    /** 时长倍率。 */
    public static final double DURATION_MULTIPLIER = 0.25;

    public StarCoreStripperMachine(IMachineBlockEntity holder, Object... args) {
        super(holder);
    }

    @Override
    public int crossRecipeThreads() {
        return CROSS_RECIPE_THREADS;
    }

    @Override
    public RecipeLogic createRecipeLogic(Object... args) {
        var logic = super.createRecipeLogic(args);
        if (logic instanceof org.gtlcore.gtlcore.common.machine.trait.MultipleRecipesLogic multiple)
            multiple.setReduction(ENERGY_MULTIPLIER, DURATION_MULTIPLIER);
        return logic;
    }
}
