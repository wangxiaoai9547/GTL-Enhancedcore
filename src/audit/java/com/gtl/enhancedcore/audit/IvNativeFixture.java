package com.gtl.enhancedcore.audit;

import appeng.api.stacks.AEKey;
import com.gregtechceu.gtceu.api.machine.*;
import com.gregtechceu.gtceu.api.machine.multiblock.*;
import com.gregtechceu.gtceu.api.pattern.*;
import com.gregtechceu.gtceu.api.registry.GTRegistries;
import com.gtl.enhancedcore.common.recipe.iv.*;
import com.gtl.enhancedcore.mixin.gtceu.*;
import org.gtlcore.gtlcore.common.machine.multiblock.part.ae.MEPatternBufferPartMachine;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.registries.ForgeRegistries;
import com.gregtechceu.gtceu.api.capability.IOpticalComputationProvider;
import org.gtlcore.gtlcore.api.machine.computation.ComputationAmounts;
import org.gtlcore.gtlcore.api.machine.computation.ComputationConnections;
import org.gtlcore.gtlcore.api.machine.computation.ComputationMath;
import org.gtlcore.gtlcore.api.machine.computation.ComputationNetwork;
import org.gtlcore.gtlcore.api.machine.computation.ComputationSource;

/** Test-only compact shells retain the actual registered classes, modifiers and machine parts. */
public final class IvNativeFixture {
    private static final Set<String> UPGRADES = Set.of("atomic_energy_excitation_plant", "mage_assembler",
            "superconducting_electromagnetism");
    public static final List<WorkableElectricMultiblockMachine> MACHINES = new ArrayList<>();
    // ADD 3.3 没有 me_super_pattern_buffer，IV 机器绑定的是 gtlcore 的 ME 样板缓冲。
    public static final List<MEPatternBufferPartMachine> BUFFERS = new ArrayList<>();
    private IvNativeFixture() {}
    public static void put(Map<AEKey,Long> map, AEKey key, long amount) { map.put(key,amount); }
    public static final class Computation implements com.gregtechceu.gtceu.api.capability.recipe.IRecipeHandler<Object>,
            IOpticalComputationProvider, ComputationSource {
        public long available;
        public long paid;
        @Override public List<Object> handleRecipeInner(com.gregtechceu.gtceu.api.capability.recipe.IO io,
                com.gregtechceu.gtceu.api.recipe.GTRecipe recipe, List<Object> contents, String slot, boolean simulate) {
            var left = ComputationConnections.legacyInput(this, io, recipe, contents, simulate);
            return left == null ? null : new ArrayList<>(left);
        }
        @Override public List<Object> getContents() { return List.of(ComputationAmounts.box(available)); }
        @Override public double getTotalContentAmount() { return available; }
        @Override @SuppressWarnings({"rawtypes", "unchecked"})
        public com.gregtechceu.gtceu.api.capability.recipe.RecipeCapability<Object> getCapability() {
            return (com.gregtechceu.gtceu.api.capability.recipe.RecipeCapability)
                    com.gregtechceu.gtceu.api.capability.recipe.CWURecipeCapability.CAP;
        }
        @Override public long gtlcore$computationCapacity() { return Math.max(0, available); }
        @Override public long gtlcore$availableComputation() { return Math.max(0, available); }
        @Override public boolean gtlcore$canBridgeComputation() { return true; }
        @Override public Receipt gtlcore$withdrawComputation(long amount) {
            if (amount <= 0 || amount > available) return null;
            long nextPaid = Math.addExact(paid, amount);
            available -= amount; paid = nextPaid;
            return new Receipt(amount, () -> { available = Math.addExact(available, amount); paid -= amount; });
        }
        @Override public int requestCWUt(int amount, boolean simulate, Collection<IOpticalComputationProvider> seen) {
            seen.add(this);
            return ComputationNetwork.request(this, amount, simulate);
        }
        @Override public int getMaxCWUt(Collection<IOpticalComputationProvider> seen) {
            seen.add(this);
            return ComputationMath.toInt(gtlcore$computationCapacity());
        }
        @Override public boolean canBridge(Collection<IOpticalComputationProvider> seen) {
            seen.add(this);
            return true;
        }
    }
    public static Computation attachComputation(WorkableElectricMultiblockMachine machine) {
        var supply = new Computation();
        machine.getCapabilitiesProxy().put(com.gregtechceu.gtceu.api.capability.recipe.IO.IN,
                com.gregtechceu.gtceu.api.capability.recipe.CWURecipeCapability.CAP, List.of(supply));
        return supply;
    }
    // ADD 3.3 没有 IWirelessNetworkEnergyHandler / IWirelessElectricMultiblockMachine（无线电网是 3.6 定制内容），
    // 原 Wireless 供给与 attachWireless 一并移除；已无外部调用者。
    private static Block block(String id) {
        var key = new ResourceLocation(id);
        if (!ForgeRegistries.BLOCKS.containsKey(key)) throw new IllegalStateException("Unknown block " + id);
        return ForgeRegistries.BLOCKS.getValue(key);
    }
    public static void setup(ServerLevel world) {
        boolean fullNative = Boolean.getBoolean("gtl.enhancedcore.fullNative");
        if (fullNative)
            setupFull(world);
        setupCompact(world, fullNative ? 4096 : 0);
    }

    private static void setupCompact(ServerLevel world, int baseX) {
        int index = 0;
        for (String name : IvMachineScope.NATIVE_IDS.stream().sorted().toList()) {
            if (UPGRADES.contains(name)) continue;
            var definition = (MultiblockMachineDefinition)GTRegistries.MACHINES.get(new ResourceLocation("gtceu",name));
            // The large production geometry is audited separately. Verify its IO predicates before replacing it.
            var production = definition.getPatternFactory().get();
            var grid = ((BlockPatternAccessor)production).gtlEnhancedcore$getBlockMatches();
            Set<com.gregtechceu.gtceu.api.pattern.predicates.SimplePredicate> predicates = Collections.newSetFromMap(new IdentityHashMap<>());
            for (var aisle : grid) for (var row : aisle) for (var p : row) {
                predicates.addAll(p.common); predicates.addAll(p.limited);
            }
            boolean superBuffer = false, materialIo = false;
            for (var p : predicates) if (p.candidates != null && p.candidates.get() != null) for (var info : p.candidates.get()) {
                if (info == null) continue;
                var b = info.getBlockState().getBlock();
                if (b == block("gtlcore:me_pattern_buffer")) superBuffer = true;
                else if (IvNativeHatches.materials(b)) materialIo = true;
            }
            if (!superBuffer || !materialIo) throw new IllegalStateException(name + " missing optional super buffer or ordinary material IO");
            var pattern = FactoryBlockPattern.start()
                    .aisle("CCC","CSC","CBC")
                    .aisle("CCC","CKC","CMC")
                    .aisle("CCC","CEC","CPC")
                    .where('S', Predicates.controller(Predicates.blocks(definition.get())))
                    .where('C', Predicates.blocks(block("gtceu:solid_machine_casing")))
                    .where('B', Predicates.blocks(block("gtlcore:me_pattern_buffer")))
                    .where('E', Predicates.blocks(block("gtceu:zpm_energy_input_hatch")))
                    .where('P', Predicates.blocks(block("gtceu:luv_parallel_hatch")))
                    .where('M', Predicates.blocks(block("gtceu:auto_maintenance_hatch")))
                    .where('K', Predicates.heatingCoils()).build();
            ((MultiblockMachineDefinitionAccessor)definition).gtlEnhancedcore$setPatternFactory(() -> pattern);
            var shape = definition.getMatchingShapes().getFirst().getBlocks();
            WorkableElectricMultiblockMachine controller = null; MEPatternBufferPartMachine buffer = null;
            for (int x=0; x<shape.length; x++) for (int y=0; y<shape[x].length; y++) for (int z=0; z<shape[x][y].length; z++) {
                var pos = new BlockPos(baseX + index*16+x, 100+y, z);
                world.setChunkForced(pos.getX()>>4, pos.getZ()>>4, true);
                world.setBlock(pos, shape[x][y][z].getBlockState(), 3);
                var machine = MetaMachine.getMachine(world,pos);
                if (machine instanceof WorkableElectricMultiblockMachine electric) controller = electric;
                if (machine instanceof MEPatternBufferPartMachine superPart) buffer = superPart;
            }
            if (controller == null || buffer == null) throw new IllegalStateException("Missing compact fixture " + name);
            MACHINES.add(controller); BUFFERS.add(buffer); index++;
            com.gtl.enhancedcore.GTLEnhancedcore.LOGGER.info("[NATIVE_IV] placed {} class={} logic={}",
                    name, controller.getClass().getName(), controller.getRecipeLogic().getClass().getName());
        }
    }

    private static void setupFull(ServerLevel world) {
        int index = 0;
        for (String name : UPGRADES.stream().sorted().toList()) {
            var definition = (MultiblockMachineDefinition)GTRegistries.MACHINES.get(new ResourceLocation("gtceu", name));
            var shape = definition.getMatchingShapes().getFirst().getBlocks();
            var extras = fullFixtureParts(name, shape);
            WorkableElectricMultiblockMachine controller = null;
            MEPatternBufferPartMachine buffer = null;
            int solids = 0;
            for (int x = 0; x < shape.length; x++) for (int y = 0; y < shape[x].length; y++)
                for (int z = 0; z < shape[x][y].length; z++) {
                    var info = shape[x][y][z];
                    if (info == null || info.getBlockState().isAir()) continue;
                    var state = extras.getOrDefault(new BlockPos(x, y, z), info.getBlockState());
                    if (IvNativeHatches.materials(state.getBlock()))
                        state = block("gtlcore:me_pattern_buffer").defaultBlockState();
                    if (PartAbility.INPUT_ENERGY.isApplicable(state.getBlock()))
                        state = block("gtceu:zpm_energy_input_hatch").defaultBlockState();
                    if (PartAbility.INPUT_LASER.isApplicable(state.getBlock()))
                        state = block("gtceu:zpm_256a_laser_target_hatch").defaultBlockState();
                    if (PartAbility.MAINTENANCE.isApplicable(state.getBlock()))
                        state = block("gtceu:auto_maintenance_hatch").defaultBlockState();
                    if (PartAbility.PARALLEL_HATCH.isApplicable(state.getBlock()))
                        state = block("gtceu:luv_parallel_hatch").defaultBlockState();
                    var pos = new BlockPos(index * 256 + x, 80 + y, z);
                    world.setChunkForced(pos.getX() >> 4, pos.getZ() >> 4, true);
                    world.setBlock(pos, state, 2 | 16);
                    solids++;
                    var part = MetaMachine.getMachine(world, pos);
                    // ADD 3.3 没有 ThreadPartMachine（线程仓）与 GTLAddItems.ASTRAL_ARRAY，原星阵填充分支已移除。
                    if (part instanceof WorkableElectricMultiblockMachine electric) controller = electric;
                    if (part instanceof MEPatternBufferPartMachine superPart) buffer = superPart;
                }
            if (controller == null || buffer == null) throw new IllegalStateException("Missing full fixture " + name);
            // ADD 3.3 没有 MutableRecipesLogic.setUseMultipleRecipes，多配方模式由原生逻辑与 IvMachineScope 决定。
            MACHINES.add(controller);
            BUFFERS.add(buffer);
            index++;
            com.gtl.enhancedcore.GTLEnhancedcore.LOGGER.info("[NATIVE_IV] FULL {} blocks={} class={} logic={}",
                    name, solids, controller.getClass().getName(), controller.getRecipeLogic().getClass().getName());
        }
    }

    private static Map<BlockPos, net.minecraft.world.level.block.state.BlockState> fullFixtureParts(
            String name, com.lowdragmc.lowdraglib.utils.BlockInfo[][][] shape) {
        var slots = new ArrayList<BlockPos>();
        var aisles = new ArrayList<String[]>();
        try {
            com.gtl.enhancedcore.common.structure.StructureData.read(
                    com.gtl.enhancedcore.common.structure.GtlMegastructurePatterns.class.getResourceAsStream(
                    "/data/gtl_enhancedcore/structures/gtl/" + name + ".pattern.gz")).forEachAisle(aisles::add);
        } catch (java.io.IOException error) { throw new IllegalStateException(error); }
        boolean energy = false, parallel = false;
        var extras = new HashMap<BlockPos, net.minecraft.world.level.block.state.BlockState>();
        for (int x = 0; x < shape.length; x++) for (int y = 0; y < shape[x].length; y++)
            for (int z = 0; z < shape[x][y].length; z++) {
                if (shape[x][y][z] == null) continue;
                var block = shape[x][y][z].getBlockState().getBlock();
                energy |= PartAbility.INPUT_ENERGY.isApplicable(block) || PartAbility.INPUT_LASER.isApplicable(block);
                parallel |= PartAbility.PARALLEL_HATCH.isApplicable(block);
                char symbol = aisles.get(aisles.size() - 1 - z)[y].charAt(shape.length - 1 - x);
                if (symbol == '#')
                    slots.add(new BlockPos(x, y, z));
            }
        var needed = new ArrayList<String>();
        if (!energy) needed.add("gtceu:zpm_energy_input_hatch");
        if (!parallel) needed.add("gtceu:luv_parallel_hatch");
        // ADD 3.3 没有 thread_modifier_hatch（线程仓），原按需补线程仓的分支已移除。
        com.gtl.enhancedcore.GTLEnhancedcore.LOGGER.info("[NATIVE_IV] PARTS {} added={}", name, needed);
        if (slots.size() < needed.size()) throw new IllegalStateException("Not enough fixture ports " + name);
        for (int i = 0; i < needed.size(); i++)
            extras.put(slots.get(i), block(needed.get(i)).defaultBlockState());
        return extras;
    }

    public static String formationDetails(WorkableElectricMultiblockMachine machine) {
        var state = new MultiblockState(machine.getLevel(), machine.getPos());
        boolean matched = machine.getPattern().checkPatternAt(state, machine.getPos(),
                machine.getFrontFacing(), machine.getUpwardsFacing(), false, false);
        return "direct=" + matched + " at=" + state.getPos() + " block=" + state.getBlockState()
                + " reason=" + (state.error == null ? "none" : state.error.getErrorInfo().getString());
    }

    // networkPosition / thermalRules / batchTiming 已随 ADD 3.6 的无线电网、IvNativeMutableAccessor
    // 与 RecipeCalculationHelper 一起移除；5.4.9 起没有外部调用者。
}
