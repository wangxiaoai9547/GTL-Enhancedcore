package com.gtl.enhancedcore.audit;

import com.gregtechceu.gtceu.api.blockentity.MetaMachineBlockEntity;
import com.gregtechceu.gtceu.api.registry.GTRegistries;
import com.gtl.enhancedcore.common.recipe.iv.IvBufferRegistry;
import com.gtlmodular.common.compat.IWidePatternBuffer;
import com.gtlmodular.common.machine.MoltenPatternAssemblyPartMachine;
import com.gtlmodular.common.machine.thread.IThreadHatchPart;
import com.gtlmodular.common.machine.thread.ThreadHatchPartMachine;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;

/**
 * 三方适配检查：增强版核心 × gtlmodular × ADD 3.3 的运行期接触点。
 *
 * <p>线程仓与超级样板总成都是 gtlmodular 自己的东西（ADD 3.3 没有 ADD 3.6 的
 * {@code thread_modifier_hatch} 与 {@code me_super_pattern_buffer}），所以这两处必须验的是
 * 「我们三方真的接上了」，而不是「ADD 提供了什么」。
 */
public final class GtlmodularIntegrationChecks {
    private GtlmodularIntegrationChecks() {}

    public static int run() {
        var checks = new ArrayList<String>();
        assembly(checks);
        threadHatches(checks);
        return checks.size();
    }

    /** 我们的超级样板总成必须被增强版核心认作可用 IV 缓冲。 */
    private static void assembly(List<String> checks) {
        var id = new ResourceLocation("gtlmodular", "super_me_pattern_assembly");
        require(IvBufferRegistry.contains(id),
                "gtlmodular 超级样板总成已由 EnhcoreIvBufferRegistration 登记进 IvBufferRegistry", checks);
        var definition = GTRegistries.MACHINES.get(id);
        require(definition != null, "gtlmodular 超级样板总成已注册为机器", checks);
        var holder = (MetaMachineBlockEntity) definition.getBlockEntityType()
                .create(BlockPos.ZERO, definition.defaultBlockState());
        require(holder != null && holder.getLevel() == null, "总成可在无世界环境下构造", checks);
        var machine = holder.getMetaMachine();
        require(machine instanceof MoltenPatternAssemblyPartMachine,
                "总成类型是 gtlmodular 的 MoltenPatternAssemblyPartMachine", checks);
        // 增强版核心的 IvBufferAccess 由挂在 gtlcore MEPatternBufferPartMachineBase 上的 mixin 提供，
        // 我们的总成继承 MEPatternBufferPartMachine，所以这条必须为真。
        require(IvBufferRegistry.compatible(machine), "增强版核心把总成认作可用 IV 缓冲", checks);
        require(machine instanceof IWidePatternBuffer wide && wide.wideSlotCount() > 0,
                "总成仍提供宽槽数据层（0.3.601 的本地 IWidePatternBuffer）", checks);
    }

    /** 七档线程仓都在，且实现我们自己的 IThreadHatchPart、线程数与档位一致。 */
    private static void threadHatches(List<String> checks) {
        for (String suffix : List.of("uv", "uhv", "uev", "uiv", "uxv", "opv", "max")) {
            var id = new ResourceLocation("gtlmodular", "thread_hatch_" + suffix);
            var definition = GTRegistries.MACHINES.get(id);
            require(definition != null, "线程仓已注册：" + id, checks);
            var holder = (MetaMachineBlockEntity) definition.getBlockEntityType()
                    .create(BlockPos.ZERO, definition.defaultBlockState());
            require(holder != null && holder.getLevel() == null, "线程仓可在无世界环境下构造：" + id, checks);
            var machine = holder.getMetaMachine();
            require(machine instanceof IThreadHatchPart part, "线程仓实现 IThreadHatchPart：" + id, checks);
            int threads = ((IThreadHatchPart) machine).getThreads();
            require(threads > 0 && threads == ThreadHatchPartMachine.threadsForTier(definition.getTier()),
                    "线程仓线程数与档位一致：" + id + " = " + threads, checks);
            require(((IThreadHatchPart) machine).getMaxThreads() >= threads,
                    "线程仓上限不低于当前设定：" + id + " = " + threads, checks);
        }
    }

    private static void require(boolean value, String label, List<String> checks) {
        if (!value) throw new AssertionError(label);
        checks.add(label);
    }
}
