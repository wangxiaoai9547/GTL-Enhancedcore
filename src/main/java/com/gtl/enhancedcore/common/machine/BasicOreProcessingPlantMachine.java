package com.gtl.enhancedcore.common.machine;

import com.gregtechceu.gtceu.api.GTValues;
import com.gregtechceu.gtceu.api.gui.fancy.ConfiguratorPanel;
import com.gregtechceu.gtceu.api.machine.IMachineBlockEntity;
import com.gregtechceu.gtceu.utils.GTUtil;

/**
 * 基础矿石处理厂：MV 阶段矿石处理枢纽，ADD 3.3 复合型机器。
 * - 常驻并发引擎，无模式开关。
 * - 并行 = 64 + 100 × (能源仓电压等级 - MV)：MV 64 / HV 164 / EV 264 / IV 364，低于 MV 钳为 64（用户指定，勿改）。
 * - 跨配方线程 = max(1, 1 + 4 × (能源仓电压等级 - MV))：MV 1 / HV 5 / EV 9 / IV 13（用户指定，勿改）。
 * - 固定处理时长 40t（2s）：EUt = totalEu / 40；EUt 超能源仓供压时按官方行为满压并把时长拉长到能跑完。
 * - 锁死固定时长：不给玩家时长/模式配置入口。
 * - 不支持并行控制仓（注册端无 PARALLEL_HATCH 能力位）。
 */
public class BasicOreProcessingPlantMachine extends CompositeRecipesMachine {

    /** 固定处理时长：40 tick = 2 秒。 */
    public static final int FIXED_DURATION = 40;

    /** MV 基础并行（默认值）。 */
    public static final int BASE_PARALLEL = 64;

    /** 电压每高于 MV 一级增加的并行（默认值）。 */
    public static final int PARALLEL_PER_TIER = 100;

    /** MV 基础跨配方线程（默认值）。 */
    public static final int BASE_THREADS = 1;

    /** 电压每高于 MV 一级增加的跨配方线程（默认值）。 */
    public static final int THREADS_PER_TIER = 4;

    public BasicOreProcessingPlantMachine(IMachineBlockEntity holder, Object... args) {
        super(holder);
        this.setLimitedDuration(FIXED_DURATION);
    }

    @Override
    public boolean keepSubscribing() {
        return true;
    }

    /** 静态并行公式（唯一实现，注册端 tooltip 与运行端逻辑共用）。 */
    public static int parallelForVoltage(long maxVoltage) {
        int tier = GTUtil.getFloorTierByVoltage(maxVoltage);
        return BASE_PARALLEL + PARALLEL_PER_TIER * Math.max(0, tier - GTValues.MV);
    }

    /** 当前电压并行：由能源仓电压决定。 */
    public int getParallelForTier() {
        return parallelForVoltage(this.getMaxVoltage());
    }

    /** 当前跨配方线程：MV 基础 1，电压每高于 MV 一级 +4。 */
    public int getThreadsForTier() {
        int tier = this.getTier();
        return Math.max(1, BASE_THREADS + THREADS_PER_TIER * Math.max(0, tier - GTValues.MV));
    }

    @Override
    public int crossRecipeThreads() {
        return getThreadsForTier();
    }

    /** 总并行 = 电压并行（不支持并行控制仓，无仓倍率）。 */
    @Override
    public int getMaxParallel() {
        if (com.gtl.enhancedcore.common.machine.galaxy.GalaxyLinks.unlimited(this)) return Integer.MAX_VALUE;
        return this.getParallelForTier();
    }

    /** 锁死固定时长：不给 ADD 的时长/模式配置器。 */
    @Override
    public void attachConfigurators(ConfiguratorPanel configuratorPanel) {
        // 固定 40t，不可配置
    }
}
