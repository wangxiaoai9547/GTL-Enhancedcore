package com.gtl.enhancedcore.common.machine;

import com.gregtechceu.gtceu.api.GTValues;
import com.gregtechceu.gtceu.api.machine.IMachineBlockEntity;
import com.gregtechceu.gtceu.api.machine.trait.RecipeLogic;
import com.gregtechceu.gtceu.utils.GTUtil;
import com.gtladd.gtladditions.api.machine.gui.MultiblockDisplayText;
import java.util.List;
import net.minecraft.network.chat.Component;

/** MV 通用工厂 Plus 系列；每台机器只处理自己的配方类型，调度走 ADD 3.3 复合型并发引擎。 */
public final class PlusFactoryMachine extends CompositeRecipesMachine {
    /** LV 基础并行。 */
    public static final int BASE_PARALLEL = 16;

    /** 并行上限。 */
    public static final int MAX_PARALLEL = 256;

    public static final double ENERGY_MULTIPLIER = 0.9;
    public static final double DURATION_MULTIPLIER = 0.6;

    public PlusFactoryMachine(IMachineBlockEntity holder, Object... args) {
        super(holder);
    }

    @Override
    public RecipeLogic createRecipeLogic(Object... args) {
        var logic = super.createRecipeLogic(args);
        if (logic instanceof org.gtlcore.gtlcore.common.machine.trait.MultipleRecipesLogic multiple)
            multiple.setReduction(ENERGY_MULTIPLIER, DURATION_MULTIPLIER);
        return logic;
    }

    @Override
    public boolean keepSubscribing() {
        return true;
    }

    /** LV 为 16 并行，每升一级翻倍，IV 及以上固定为 256。 */
    @Override
    public int getMaxParallel() {
        if (com.gtl.enhancedcore.common.machine.galaxy.GalaxyLinks.unlimited(this)) return Integer.MAX_VALUE;
        int tier = Math.min(GTUtil.getFloorTierByVoltage(getMaxVoltage()), GTValues.IV);
        long parallel = (long) BASE_PARALLEL << Math.max(0, tier - GTValues.LV);
        return (int) Math.min(Math.min(Integer.MAX_VALUE, parallel), MAX_PARALLEL);
    }

    @Override
    public void addDisplayText(List<Component> text) {
        super.addDisplayText(text);
        if (isFormed()) MultiblockDisplayText.builder(text, true).addParallelsLine(getMaxParallel());
    }
}
