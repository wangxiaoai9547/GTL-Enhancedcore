package com.gtl.enhancedcore.common.machine.galaxy;

import com.gregtechceu.gtceu.api.machine.MultiblockMachineDefinition;
import com.gregtechceu.gtceu.api.pattern.BlockPattern;

/**
 * 3.6 的「Ω 天球分歧引擎」仓室在 ADD 3.3 中不存在。
 *
 * <p>保留这两个入口，让结构修补与提示逻辑无需到处判空；
 * 天球线程改由 {@link GalaxyLinks} 的连接站口径统一发放。
 */
public final class GalaxyEngineSupport {
    private GalaxyEngineSupport() {}

    public static boolean supports(MultiblockMachineDefinition definition) {
        return false;
    }

    public static BlockPattern addMageEngine(BlockPattern pattern) {
        return pattern;
    }
}
