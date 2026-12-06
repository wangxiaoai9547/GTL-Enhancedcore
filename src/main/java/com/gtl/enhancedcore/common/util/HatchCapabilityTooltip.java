package com.gtl.enhancedcore.common.util;

import com.gregtechceu.gtceu.api.machine.MachineDefinition;
import com.gregtechceu.gtceu.api.machine.MultiblockMachineDefinition;
import com.gregtechceu.gtceu.api.machine.multiblock.PartAbility;
import com.gregtechceu.gtceu.api.pattern.BlockPattern;
import com.gregtechceu.gtceu.api.pattern.TraceabilityPredicate;
import com.gregtechceu.gtceu.api.pattern.predicates.SimplePredicate;
import com.gtl.enhancedcore.mixin.gtceu.BlockPatternAccessor;
import com.lowdragmc.lowdraglib.utils.BlockInfo;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BiConsumer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;

/**
 * 按多方块结构实际允许的仓室自动生成能力描述行。
 *
 * <p>判断依据是结构谓词里的 {@link PartAbility} 候选方块，不是机器 tier 或机型名单；
 * 结构不允许的仓室不会出现对应行。加速仓 / 超频仓 / 线程仓来自 gtlmodular，
 * 这里只按接口与能力名反射读取，避免编译期硬依赖。
 */
public final class HatchCapabilityTooltip {

    private static final String MODULES_KEY = "tooltip.gtl_enhancedcore.hatch.modules";
    private static final String ACCELERATE_KEY = "tooltip.gtl_enhancedcore.hatch.accelerate";
    private static final String OVERCLOCK_KEY = "tooltip.gtl_enhancedcore.hatch.overclock";
    private static final String PARALLEL_KEY = "tooltip.gtl_enhancedcore.hatch.parallel";
    private static final String THREAD_KEY = "tooltip.gtl_enhancedcore.hatch.thread";
    private static final String UPGRADE_KEY = "tooltip.gtl_enhancedcore.hatch.upgrade";

    private static final Map<ResourceLocation, Capabilities> CACHE = new ConcurrentHashMap<>();

    private static final PartAbility ACCELERATE = ability(
            "com.gtlmodular.common.data.fuel.AccelerateHatches", "ACCELERATE_HATCH");
    private static final PartAbility OVERCLOCK = ability(
            "com.gtlmodular.common.data.fuel.OverclockHatches", "OVERCLOCK_HATCH");
    private static final PartAbility THREAD = ability(
            "com.gtlmodular.common.data.thread.ThreadHatchMachines", "THREAD_HATCH");

    private HatchCapabilityTooltip() {}

    public record Capabilities(boolean accelerate, boolean overclock, boolean parallel, boolean thread) {
        static final Capabilities NONE = new Capabilities(false, false, false, false);

        boolean any() {
            return accelerate || overclock || parallel || thread;
        }
    }

    /** 包装 Tooltip builder，把能力行追加在原有描述之后。 */
    public static BiConsumer<ItemStack, List<Component>> append(
            BiConsumer<ItemStack, List<Component>> upstream, MachineDefinition definition) {
        if (upstream == null || definition == null) return upstream;
        ResourceLocation id = definition.getId();
        if (id == null || !(definition instanceof MultiblockMachineDefinition multiblock)) return upstream;
        return (stack, lines) -> {
            upstream.accept(stack, lines);
            Capabilities capabilities = scan(id, multiblock);
            appendLine(lines, MODULES_KEY, MachineCapabilityFlags.hasModules(id));
            appendLine(lines, ACCELERATE_KEY, capabilities.accelerate());
            appendLine(lines, OVERCLOCK_KEY, capabilities.overclock());
            appendLine(lines, PARALLEL_KEY, capabilities.parallel());
            appendLine(lines, THREAD_KEY, capabilities.thread());
            appendLine(lines, UPGRADE_KEY, MachineCapabilityFlags.hasUpgradeStructure(id));
        };
    }

    private static void appendLine(List<Component> lines, String key, boolean present) {
        if (present) lines.add(Component.translatable(key));
    }

    private static Capabilities scan(ResourceLocation id, MultiblockMachineDefinition definition) {
        Capabilities cached = CACHE.get(id);
        if (cached != null) return cached;
        Capabilities result;
        try {
            BlockPattern pattern = definition.getPatternFactory().get();
            result = scan(pattern);
        } catch (RuntimeException | LinkageError failure) {
            // 结构还没注册好时不缓存，下一次 Tooltip 再试。
            return Capabilities.NONE;
        }
        CACHE.put(id, result);
        return result;
    }

    private static Capabilities scan(BlockPattern pattern) {
        boolean accelerate = false, overclock = false, parallel = false, thread = false;
        if (pattern == null) return Capabilities.NONE;
        TraceabilityPredicate[][][] matches = ((BlockPatternAccessor) pattern).gtlEnhancedcore$getBlockMatches();
        if (matches == null) return Capabilities.NONE;
        for (TraceabilityPredicate[][] plane : matches) {
            for (TraceabilityPredicate[] row : plane) {
                for (TraceabilityPredicate predicate : row) {
                    if (predicate == null) continue;
                    for (SimplePredicate simple : predicate.common) {
                        if (!accelerate) accelerate = matches(simple, ACCELERATE);
                        if (!overclock) overclock = matches(simple, OVERCLOCK);
                        if (!parallel) parallel = matches(simple, PartAbility.PARALLEL_HATCH);
                        if (!thread) thread = matches(simple, THREAD);
                    }
                    for (SimplePredicate simple : predicate.limited) {
                        if (!accelerate) accelerate = matches(simple, ACCELERATE);
                        if (!overclock) overclock = matches(simple, OVERCLOCK);
                        if (!parallel) parallel = matches(simple, PartAbility.PARALLEL_HATCH);
                        if (!thread) thread = matches(simple, THREAD);
                    }
                }
            }
        }
        return new Capabilities(accelerate, overclock, parallel, thread);
    }

    private static boolean matches(SimplePredicate predicate, PartAbility ability) {
        if (ability == null || predicate == null || predicate.candidates == null) return false;
        BlockInfo[] candidates;
        try {
            candidates = predicate.candidates.get();
        } catch (RuntimeException failure) {
            return false;
        }
        if (candidates == null) return false;
        for (BlockInfo candidate : candidates) {
            if (candidate == null) continue;
            Block block = candidate.getBlockState().getBlock();
            if (ability.isApplicable(block)) return true;
        }
        return false;
    }

    private static PartAbility ability(String owner, String field) {
        try {
            Class<?> type = Class.forName(owner);
            Object value = type.getField(field).get(null);
            return value instanceof PartAbility ability ? ability : null;
        } catch (ReflectiveOperationException | LinkageError ignored) {
            return null;
        }
    }
}
