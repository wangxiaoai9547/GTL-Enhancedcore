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
 * <p>判断依据是结构谓词里<b>真正可作为仓室槽位</b>的 {@link PartAbility} 候选方块，
 * 不是机器定义上的能力声明，也不是 gtlmodular 在结构构建末尾自动附加到任意格子上的
 * 加速仓 / 超频仓分支。只有同时满足以下条件的格子才会被计入：
 * <ul>
 *   <li>不是控制器格；控制器格即使被附加了仓室谓词也无法替换。</li>
 *   <li>格子本身已经是一个标准仓室槽位（能匹配能源 / 物品 / 流体 / 维护 / 并行等仓室）。</li>
 *   <li>目标能力对应的谓词是<b>专属</b>该能力（候选方块全部属于该能力），且配额未被禁用
 *       （{@code maxCount != 0}、没有正的最小数量要求）。</li>
 * </ul>
 *
 * <p>这样加速仓 / 超频仓 / 线程仓来自 gtlmodular 的显式结构槽位时才会出现；
 * 只是被自动附加到外壳或控制器格时不会误报。反射读取避免编译期硬依赖。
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

    /**
     * 标准仓室能力：用来判断一个格子是否真的是「可替换的仓室槽位」。
     * gtlmodular 的自动附加会把加速仓 / 超频仓塞进结构里第一个可用格子；
     * 如果那个格子只是外壳或控制器，实机仍然放不进去，不能据此生成提示。
     */
    private static final PartAbility[] STANDARD_HATCHES = {
            PartAbility.IMPORT_ITEMS, PartAbility.EXPORT_ITEMS,
            PartAbility.IMPORT_FLUIDS, PartAbility.EXPORT_FLUIDS,
            PartAbility.INPUT_ENERGY, PartAbility.OUTPUT_ENERGY,
            PartAbility.INPUT_LASER, PartAbility.OUTPUT_LASER,
            PartAbility.MAINTENANCE, PartAbility.PARALLEL_HATCH,
            PartAbility.MUFFLER, PartAbility.PASSTHROUGH_HATCH,
            PartAbility.PUMP_FLUID_HATCH, PartAbility.TANK_VALVE,
            PartAbility.COMPUTATION_DATA_RECEPTION, PartAbility.COMPUTATION_DATA_TRANSMISSION,
            PartAbility.OPTICAL_DATA_RECEPTION, PartAbility.OPTICAL_DATA_TRANSMISSION,
            PartAbility.DATA_ACCESS, PartAbility.OBJECT_HOLDER, PartAbility.ROTOR_HOLDER,
            PartAbility.STEAM_IMPORT_ITEMS, PartAbility.STEAM_EXPORT_ITEMS,
            PartAbility.SUBSTATION_INPUT_ENERGY, PartAbility.SUBSTATION_OUTPUT_ENERGY,
            PartAbility.INPUT_KINETIC, PartAbility.OUTPUT_KINETIC
    };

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
                for (TraceabilityPredicate cell : row) {
                    // 控制器格、空气格和任意格都不是可替换仓室槽位。
                    if (cell == null || cell.isController || cell.isAir() || cell.isAny()) continue;
                    // 只有本身就能装标准仓室的格子，才算真正的仓室槽位。
                    if (!hasStandardHatch(cell)) continue;
                    if (!accelerate) accelerate = contains(cell, ACCELERATE);
                    if (!overclock) overclock = contains(cell, OVERCLOCK);
                    if (!parallel) parallel = contains(cell, PartAbility.PARALLEL_HATCH);
                    if (!thread) thread = contains(cell, THREAD);
                }
            }
        }
        return new Capabilities(accelerate, overclock, parallel, thread);
    }

    private static boolean hasStandardHatch(TraceabilityPredicate cell) {
        for (PartAbility standard : STANDARD_HATCHES) {
            if (contains(cell, standard)) return true;
        }
        return false;
    }

    /**
     * 格子里是否存在「专属」该能力且仍然可用的谓词。
     *
     * <p>必须整条谓词的候选方块都属于该能力，避免一个宽泛的混合谓词顺带包含某个仓室
     * 就被当成支持；同时排除被配额禁用（{@code maxCount == 0}）或要求最小数量的谓词，
     * 因为那些位置实际上不能自由替换成该仓室。
     */
    private static boolean contains(TraceabilityPredicate cell, PartAbility ability) {
        for (SimplePredicate simple : cell.common) {
            if (usable(simple) && dedicated(simple, ability)) return true;
        }
        for (SimplePredicate simple : cell.limited) {
            if (usable(simple) && dedicated(simple, ability)) return true;
        }
        return false;
    }

    /** 谓词是否允许至少放入一个该仓室。 */
    private static boolean usable(SimplePredicate predicate) {
        if (predicate == null) return false;
        if (predicate.maxCount == 0) return false;
        return predicate.minCount <= 0 && predicate.minLayerCount <= 0;
    }

    private static boolean dedicated(SimplePredicate predicate, PartAbility ability) {
        if (ability == null || predicate == null || predicate.candidates == null) return false;
        BlockInfo[] candidates;
        try {
            candidates = predicate.candidates.get();
        } catch (RuntimeException failure) {
            return false;
        }
        if (candidates == null || candidates.length == 0) return false;
        boolean matched = false;
        for (BlockInfo candidate : candidates) {
            if (candidate == null) continue;
            Block block = candidate.getBlockState().getBlock();
            if (!ability.isApplicable(block)) return false;
            matched = true;
        }
        return matched;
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
