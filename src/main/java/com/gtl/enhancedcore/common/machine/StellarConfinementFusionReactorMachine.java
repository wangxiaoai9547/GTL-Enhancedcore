package com.gtl.enhancedcore.common.machine;

import com.gregtechceu.gtceu.api.GTValues;
import com.gregtechceu.gtceu.api.capability.IEnergyContainer;
import com.gregtechceu.gtceu.api.gui.fancy.ConfiguratorPanel;
import com.gregtechceu.gtceu.api.machine.IMachineBlockEntity;
import com.gregtechceu.gtceu.api.misc.EnergyContainerList;
import com.hepdd.gtmthings.api.misc.WirelessEnergyManager;
import com.lowdragmc.lowdraglib.syncdata.annotation.Persisted;
import com.lowdragmc.lowdraglib.syncdata.field.ManagedFieldHolder;
import com.gtladd.gtladditions.api.machine.MultipleRecipesMachine;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import org.jetbrains.annotations.Nullable;

import java.math.BigInteger;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

/**
 * 恒星约束聚变堆：ADD 3.3 复合型机器，取电模型保持「无线电网抽电」。
 * <ul>
 *   <li><b>电网抽电</b>：结构里没有能源仓，机器自带的取电容器直接从放置者所属 GTMThings 无线电网扣 EU；
 *       用数据棒可重新绑定归属。</li>
 *   <li><b>无限并行</b>：并行上限 {@code Integer.MAX_VALUE}，实际批量由原料、输出空间与电网电力决定。</li>
 *   <li><b>无限线程</b>：跨配方线程不设上限，可同时加工多个不同聚变配方。</li>
 * </ul>
 * 仓室：结构只接受输入/输出仓室。单批时长固定 20 tick，界面不提供修改入口。
 */
public class StellarConfinementFusionReactorMachine extends CompositeRecipesMachine {

    /** 单批固定时长：1 秒 = 20 tick。 */
    public static final int FIXED_DURATION_TICKS = 20;

    protected static final ManagedFieldHolder MANAGED_FIELD_HOLDER = new ManagedFieldHolder(
            StellarConfinementFusionReactorMachine.class,
            MultipleRecipesMachine.Companion.getMANAGED_FIELD_HOLDER());

    /** 旧控制器（2.9.2～3.1.0）把放置者存在 {@code userId}；保留字段名以免旧存档丢绑定。 */
    @Persisted
    @Nullable
    private UUID userId;

    private final EnergyContainerList wirelessGrid = new EnergyContainerList(List.of(new GridEnergy(this)));

    public StellarConfinementFusionReactorMachine(IMachineBlockEntity holder, Object... args) {
        super(holder);
    }

    @Override
    public int crossRecipeThreads() {
        return Integer.MAX_VALUE;
    }

    @Override
    public int getMaxParallel() {
        return Integer.MAX_VALUE;
    }

    /** 结构不含能源仓：取电容器直连放置者的无线电网。 */
    @Override
    public EnergyContainerList getEnergyContainer() {
        return wirelessGrid;
    }

    @Override
    public long getMaxVoltage() {
        return GTValues.V[GTValues.MAX];
    }

    @Override
    public long getOverclockVoltage() {
        return GTValues.V[GTValues.MAX];
    }

    @Override
    public int getTier() {
        return GTValues.MAX;
    }

    /** 固定 20 tick：不给玩家时长/模式配置入口。 */
    @Override
    public void attachConfigurators(ConfiguratorPanel configuratorPanel) {
        // 固定 1 秒，不可配置
    }

    @Override
    public ManagedFieldHolder getFieldHolder() {
        return MANAGED_FIELD_HOLDER;
    }

    @Override
    public void onLoad() {
        super.onLoad();
        if (!isRemote()) migrateLegacyOwner();
    }

    @Override
    public void onStructureFormed() {
        if (!isRemote()) {
            migrateLegacyOwner();
            setLimitedDuration(FIXED_DURATION_TICKS);
        }
        super.onStructureFormed();
    }

    @Nullable
    public UUID getUuid() {
        return userId;
    }

    public void setUuid(UUID uuid) {
        this.userId = uuid;
        markDirty();
    }

    /**
     * 旧存档兼容：仍无归属时沿用「8 格内最近玩家首次绑定」策略。
     * 只做服务器侧一次性绑定，不覆盖已有归属。
     */
    private void migrateLegacyOwner() {
        if (userId != null) return;
        if (!(getLevel() instanceof ServerLevel level)) return;
        var pos = getPos();
        double x = pos.getX() + 0.5D;
        double y = pos.getY() + 0.5D;
        double z = pos.getZ() + 0.5D;
        var nearest = level.players().stream()
                .filter(player -> player.distanceToSqr(x, y, z) <= 64.0D)
                .min(Comparator.comparingDouble(player -> player.distanceToSqr(x, y, z)));
        nearest.ifPresent(player -> setUuid(player.getUUID()));
    }

    /** 把 ADD 引擎的每 tick 扣电直接落到放置者的无线电网余额上。 */
    private static final class GridEnergy implements IEnergyContainer {

        private final StellarConfinementFusionReactorMachine machine;

        private GridEnergy(StellarConfinementFusionReactorMachine machine) {
            this.machine = machine;
        }

        private BigInteger balance() {
            UUID owner = machine.getUuid();
            return owner == null ? BigInteger.ZERO : WirelessEnergyManager.getUserEU(owner).max(BigInteger.ZERO);
        }

        @Override
        public long acceptEnergyFromNetwork(Direction side, long voltage, long amperage) {
            return 0L;
        }

        @Override
        public boolean inputsEnergy(Direction side) {
            return true;
        }

        @Override
        public long changeEnergy(long difference) {
            if (difference >= 0) return 0L;
            UUID owner = machine.getUuid();
            if (owner == null) return 0L;
            long wanted = -difference;
            long available = balance().min(BigInteger.valueOf(Long.MAX_VALUE)).longValue();
            long paid = Math.min(wanted, available);
            if (paid <= 0 || !WirelessEnergyManager.addEUToGlobalEnergyMap(owner, -paid, machine)) return 0L;
            return -paid;
        }

        @Override
        public long getEnergyStored() {
            return balance().min(BigInteger.valueOf(Long.MAX_VALUE)).longValue();
        }

        @Override
        public long getEnergyCapacity() {
            return Long.MAX_VALUE;
        }

        @Override
        public long getInputAmperage() {
            return Long.MAX_VALUE;
        }

        @Override
        public long getInputVoltage() {
            return GTValues.V[GTValues.MAX];
        }
    }
}
