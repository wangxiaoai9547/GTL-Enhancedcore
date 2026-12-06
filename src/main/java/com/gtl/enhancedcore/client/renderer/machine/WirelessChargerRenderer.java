package com.gtl.enhancedcore.client.renderer.machine;

import com.gregtechceu.gtceu.api.GTValues;
import com.gregtechceu.gtceu.api.machine.MachineDefinition;
import com.gregtechceu.gtceu.api.machine.MetaMachine;
import com.gregtechceu.gtceu.client.renderer.machine.TieredHullMachineRenderer;
import com.gtl.enhancedcore.GTLEnhancedcore;
import com.gtl.enhancedcore.common.machine.WirelessChargerMachine;
import com.lowdragmc.lowdraglib.client.renderer.impl.IModelRenderer;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.resources.model.ModelState;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import java.util.List;
import java.util.function.Consumer;

/** Hull and idle/active front overlay only; the induction field effect was removed. */
@OnlyIn(Dist.CLIENT)
public final class WirelessChargerRenderer extends TieredHullMachineRenderer {
    private final ResourceLocation idleId;
    private final ResourceLocation activeId;
    private final IModelRenderer idle;
    private final IModelRenderer active;

    public WirelessChargerRenderer(int tier) {
        super(tier, com.gregtechceu.gtceu.GTCEu.id("block/machine/hull_machine"));
        boolean mv = tier == GTValues.MV;
        String path = "block/machine/" + (mv ? "mv" : "lv") + "_wireless_charger";
        idleId = GTLEnhancedcore.id(path);
        activeId = GTLEnhancedcore.id(path + "_active");
        idle = new IModelRenderer(idleId);
        active = new IModelRenderer(activeId);
    }

    @SuppressWarnings("removal")
    @Override
    public void renderMachine(List<BakedQuad> quads, MachineDefinition definition, MetaMachine machine,
                              Direction front, Direction side, RandomSource random,
                              Direction modelFacing, ModelState rotation) {
        super.renderMachine(quads, definition, machine, front, side, random, modelFacing, rotation);
        IModelRenderer overlay = machine instanceof WirelessChargerMachine charger && charger.isActive() ? active : idle;
        // 模型未烘焙时 getRotatedModel 可能为空，直接取四边形会让渲染线程抛异常。
        var model = overlay.getRotatedModel(front);
        if (model != null) quads.addAll(model.getQuads(definition.defaultBlockState(), side, random));
    }

    @Override
    public void onAdditionalModel(Consumer<ResourceLocation> registry) {
        super.onAdditionalModel(registry);
        registry.accept(idleId);
        registry.accept(activeId);
    }
}
