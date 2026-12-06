package com.gtl.enhancedcore.common.util;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.resources.ResourceLocation;

/**
 * 结构层面的能力标记。
 *
 * <p>仓室能力（加速仓 / 超频仓 / 并行控制仓 / 线程仓）由结构谓词自动推导；
 * 「附属模块」与「升级结构」无法从方块谓词可靠判断，留给后续扩展在这里登记：
 * 只有登记过的机器才会在 Tooltip 里出现对应那一行。
 */
public final class MachineCapabilityFlags {

    private static final Set<ResourceLocation> MODULE_HOSTS = ConcurrentHashMap.newKeySet();
    private static final Set<ResourceLocation> UPGRADE_STRUCTURES = ConcurrentHashMap.newKeySet();

    private MachineCapabilityFlags() {}

    public static void registerModules(ResourceLocation id) {
        if (id != null) MODULE_HOSTS.add(id);
    }

    public static void registerUpgradeStructure(ResourceLocation id) {
        if (id != null) UPGRADE_STRUCTURES.add(id);
    }

    static boolean hasModules(ResourceLocation id) {
        return id != null && MODULE_HOSTS.contains(id);
    }

    static boolean hasUpgradeStructure(ResourceLocation id) {
        return id != null && UPGRADE_STRUCTURES.contains(id);
    }
}
