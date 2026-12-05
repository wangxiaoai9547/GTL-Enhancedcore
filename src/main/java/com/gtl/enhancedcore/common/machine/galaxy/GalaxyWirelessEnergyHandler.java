package com.gtl.enhancedcore.common.machine.galaxy;

import com.gregtechceu.gtceu.api.machine.multiblock.WorkableElectricMultiblockMachine;
import com.hepdd.gtmthings.api.misc.WirelessEnergyManager;
import java.math.BigInteger;
import java.util.UUID;

/**
 * 天球连接站的无线电网桥。
 *
 * <p>ADD 3.3 没有无线网络能源接口，本类只作为本模组内部类型使用，
 * 供 {@link GalaxyPower} 与 {@code IvNativeEngine} 直接调用。
 */
public final class GalaxyWirelessEnergyHandler {
    private final WorkableElectricMultiblockMachine machine;

    private GalaxyWirelessEnergyHandler(WorkableElectricMultiblockMachine machine) {
        this.machine = machine;
    }

    public static GalaxyWirelessEnergyHandler forMachine(WorkableElectricMultiblockMachine machine) {
        return GalaxyLinks.linkedStation(machine) == null ? null : new GalaxyWirelessEnergyHandler(machine);
    }

    private UUID owner() {
        var station = GalaxyLinks.linkedStation(machine);
        return station == null ? null : station.getUserId();
    }

    public boolean consumeEnergy(int amount) {
        return consumeEnergy(BigInteger.valueOf(amount));
    }

    public boolean consumeEnergy(long amount) {
        return consumeEnergy(BigInteger.valueOf(amount));
    }

    public boolean consumeEnergy(BigInteger amount) {
        // 负数表示从全局电网扣除；正数（退款）不经过本类。
        if (amount == null || amount.signum() > 0) return false;
        UUID owner = owner();
        return owner != null && WirelessEnergyManager.addEUToGlobalEnergyMap(owner, amount, machine);
    }

    public BigInteger getMaxAvailableEnergy() {
        UUID owner = owner();
        return owner == null ? BigInteger.ZERO : WirelessEnergyManager.getUserEU(owner).max(BigInteger.ZERO);
    }

    public boolean isOnline() {
        return owner() != null;
    }
}
