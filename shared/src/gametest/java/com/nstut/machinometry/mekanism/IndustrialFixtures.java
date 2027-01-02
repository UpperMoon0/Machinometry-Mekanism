package com.nstut.machinometry.mekanism;

import com.nstut.machinometry.api.ProbeBlock;
import com.nstut.machinometry.api.ProbeBlockEntity;
import java.math.BigDecimal;
import java.util.function.Consumer;
import mekanism.api.Action;
import mekanism.api.AutomationType;
import mekanism.common.tile.multiblock.TileEntityInductionCasing;
import mekanism.common.util.UnitDisplayUtils.EnergyUnit;
import mekanism.common.block.attribute.Attribute;
import mekanism.common.block.attribute.AttributeHasBounding;
import mekanism.common.command.builders.Builders;
import mekanism.common.content.sps.SPSMultiblockData;
import mekanism.common.tile.multiblock.TileEntitySPSCasing;
import mekanism.common.tile.multiblock.TileEntitySPSPort;
import mekanism.common.content.boiler.BoilerMultiblockData;
import mekanism.common.tile.multiblock.TileEntityBoilerCasing;
import mekanism.generators.common.content.turbine.TurbineMultiblockData;
import mekanism.generators.common.tile.turbine.TileEntityTurbineCasing;
import mekanism.generators.common.tile.turbine.TileEntityTurbineRotor;
import mekanism.common.inventory.slot.FactoryInputInventorySlot;
import mekanism.common.tile.factory.TileEntityFactory;
import mekanism.generators.common.tile.TileEntityBioGenerator;
import mekanism.generators.common.content.fusion.FusionReactorMultiblockData;
import mekanism.generators.common.tile.fusion.TileEntityFusionReactorController;
import mekanism.generators.common.content.fission.FissionReactorMultiblockData;
import mekanism.generators.common.tile.fission.TileEntityFissionReactorCasing;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

final class IndustrialFixtures {
    private IndustrialFixtures() {}

    private static Block block(String id) {
        var key = ResourceLocation.tryParse(id);
        return BuiltInRegistries.BLOCK.getOptional(key).orElseThrow(() -> new IllegalStateException(id));
    }

    private static ProbeBlockEntity mount(GameTestHelper helper, BlockPos target, Direction face, Dial dial) {
        BlockPos pos = target.relative(face);
        var block = block(MekanismMeters.ID + ":" + dial.path);
        helper.setBlock(pos, block.defaultBlockState().setValue(ProbeBlock.FACING, face));
        return (ProbeBlockEntity) helper.getBlockEntity(pos);
    }

    static void serviceFaces(GameTestHelper helper) {
        var level = helper.getLevel();
        var local = new BlockPos(2, 1, 2);
        var pos = helper.absolutePos(local);
        for (String id : java.util.List.of("mekanism:qio_importer", "mekanism:qio_exporter")) {
            helper.setBlock(local, block(id));
            var tile = (mekanism.common.tile.base.TileEntityMekanism) helper.getBlockEntity(local);
            Direction back = tile.getDirection().getOpposite();
            for (Direction side : Direction.values())
                helper.assertTrue(MachineMount.reserved(level, pos, side) == (side == back),
                        "Wrong service face on " + id + " " + side);
        }
        helper.setBlock(local, block("mekanismgenerators:solar_generator"));
        for (Direction side : Direction.values())
            helper.assertTrue(MachineMount.reserved(level, pos, side) == (side.getAxis() == Direction.Axis.Y),
                    "Wrong solar service face " + side);
        helper.succeed();
    }

    static void matrix(GameTestHelper helper) {
        // Two interior positions, one for the cell and one for the provider.
        for (int x = 2; x <= 5; x++) for (int y = 2; y <= 4; y++) for (int z = 2; z <= 4; z++) {
            String id = "induction_casing";
            if (y == 3 && z == 3) {
                if (x == 3) id = "basic_induction_cell";
                if (x == 4) id = "basic_induction_provider";
            }
            if (y == 3 && z == 4 && (x == 3 || x == 4)) id = "induction_port";
            helper.setBlock(new BlockPos(x, y, z), block("mekanism:" + id));
        }
        var face = new BlockPos(2, 3, 2);
        var casing = (TileEntityInductionCasing) helper.getBlockEntity(face);
        var capacity = mount(helper, face, Direction.NORTH, Dial.MATRIX_CAPACITY);
        var input = mount(helper, face.east(), Direction.NORTH, Dial.MATRIX_INPUT);
        var output = mount(helper, face.east(2), Direction.NORTH, Dial.MATRIX_OUTPUT);
        var converted = mount(helper, face.east(3), Direction.NORTH, Dial.MATRIX_OUTPUT);
        converted.selectReading(MekanismMeters.ID + ":" + Dial.MATRIX_OUTPUT_FE.path, false);
        helper.assertTrue(converted.activeProbe() == block(MekanismMeters.ID + ":" + Dial.MATRIX_OUTPUT_FE.path),
                "Reading settings did not select MATRIX_OUTPUT_FE");
        // This separate wall panel reads across the room and leaves both ports accessible.
        var distant = new BlockPos(1, 1, 1);
        boolean offsets = Boolean.getBoolean("machinometry.testOffsets");
        if (offsets) helper.setBlock(distant, block(MekanismMeters.ID + ":" + Dial.MATRIX_CAPACITY.path));
        var panel = offsets ? (ProbeBlockEntity) helper.getBlockEntity(distant) : capacity;
        BigDecimal[] totals = {BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO};
        helper.runAfterDelay(75, () -> {
            var matrix = casing.getMultiblock();
            helper.assertTrue(matrix.isFormed() && matrix.getCellCount() == 1 && matrix.getProviderCount() == 1,
                    "Induction matrix did not form");
            if (offsets) {
                // Default builds can still run the adjacent fixture against a pre-link foundation.
                try {
                    var bind = ProbeBlockEntity.class.getMethod("bind", BlockPos.class, Direction.class);
                    helper.assertTrue((boolean) bind.invoke(panel, helper.absolutePos(face), Direction.NORTH),
                            "Failed to link to formed matrix casing");
                } catch (ReflectiveOperationException failure) {
                    throw new IllegalStateException("Expected offset-capable Machinometry", failure);
                }
            }
            matrix.getEnergyContainer().insert(matrix.getTransferCap(), Action.SIMULATE, AutomationType.INTERNAL);
            matrix.getEnergyContainer().insert(matrix.getTransferCap(), Action.EXECUTE, AutomationType.INTERNAL);
        });
        helper.runAfterDelay(95, () -> {
            var matrix = casing.getMultiblock();
            helper.assertTrue(capacity.reading().available() && capacity.reading().value().signum() > 0
                    && capacity.reading().value().compareTo(new BigDecimal(String.valueOf(matrix.getEnergy()))) == 0,
                    "Stored joules differ from the charged cell");
            helper.assertTrue(panel.reading().available()
                    && panel.reading().value().compareTo(capacity.reading().value()) == 0,
                    "Offset matrix panel and adjacent panel disagree");
            matrix.getEnergyContainer().extract(matrix.getTransferCap(), Action.SIMULATE, AutomationType.INTERNAL);
            matrix.getEnergyContainer().extract(matrix.getTransferCap(), Action.EXECUTE, AutomationType.INTERNAL);
        });
        for (int tick = 76; tick < 115; tick++) {
            helper.runAfterDelay(tick, () -> {
                helper.assertTrue(input.reading().available() && output.reading().available()
                        && converted.reading().available(), "Missing matrix output");
                totals[0] = totals[0].add(input.reading().value());
                totals[1] = totals[1].add(output.reading().value());
                totals[2] = totals[2].add(converted.reading().value());
            });
        }
        helper.runAfterDelay(115, () -> {
            var cap = casing.getMultiblock().getTransferCap();
            var joules = new BigDecimal(String.valueOf(cap));
            var fe = new BigDecimal(String.valueOf(EnergyUnit.FORGE_ENERGY.convertTo(cap)));
            helper.assertTrue(totals[0].compareTo(joules) == 0 && totals[1].compareTo(joules) == 0
                    && totals[2].compareTo(fe) == 0 && capacity.reading().value().signum() == 0,
                    "Expected " + joules + " J in and out, " + fe + " FE out, got " + java.util.Arrays.toString(totals));
            helper.setBlock(face.above(), Blocks.AIR);
        });
        helper.runAfterDelay(150, () -> {
            helper.assertTrue(!capacity.reading().available() && !input.reading().available()
                    && !output.reading().available() && !converted.reading().available(), "Broken matrix retained readings");
            helper.assertTrue(!panel.reading().available(), "Offset panel kept a stale matrix reading");
            helper.setBlock(face.above(), block("mekanism:induction_casing"));
        });
        helper.runAfterDelay(245, () -> {
            var matrix = casing.getMultiblock();
            helper.assertTrue(matrix.isFormed() && panel.reading().available() && input.reading().available()
                    && output.reading().available() && converted.reading().available(),
                    "Readings did not recover after reformation");
            matrix.getEnergyContainer().insert(matrix.getTransferCap(), Action.EXECUTE, AutomationType.INTERNAL);
        });
        helper.runAfterDelay(265, () -> {
            helper.assertTrue(panel.reading().available() && capacity.reading().available()
                    && panel.reading().value().signum() > 0
                    && panel.reading().value().compareTo(capacity.reading().value()) == 0,
                    "Offset panel did not resume after charging the rebuilt matrix");
            helper.succeed();
        });
    }

    static void smelt(GameTestHelper helper) {
        BlockPos machine = new BlockPos(1, 1, 1);
        helper.setBlock(machine, block("mekanism:basic_smelting_factory"));
        var factory = (TileEntityFactory<?>) helper.getBlockEntity(machine);
        for (Dial dial : new Dial[]{Dial.FACTORY_CYCLES, Dial.FACTORY_LANES}) {
            helper.assertTrue(Measurements.accepts(dial, factory), "Public factory rejected by " + dial);
            factory.getSecurity().setMode(mekanism.api.security.SecurityMode.PRIVATE);
            helper.assertTrue(!Measurements.accepts(dial, factory) && !Measurements.read(dial, factory).available(),
                    "Private factory exposed by " + dial);
            factory.getSecurity().setMode(mekanism.api.security.SecurityMode.PUBLIC);
        }
        var cycles = mount(helper, machine, Direction.NORTH, Dial.FACTORY_CYCLES);
        var lanes = mount(helper, machine, Direction.UP, Dial.FACTORY_LANES);
        var power = mount(helper, machine, Direction.EAST, Dial.FACTORY_POWER);
        var energy = factory.getEnergyContainer();
        energy.setEnergy(energy.getMaxEnergy());
        var slots = factory.getInventorySlots(null);
        slots.stream().filter(FactoryInputInventorySlot.class::isInstance).limit(2)
                .forEach(slot -> slot.setStack(new ItemStack(Items.COBBLESTONE)));
        helper.runAfterDelay(30, () -> {
            helper.assertTrue(lanes.reading().available() && lanes.reading().value().intValueExact() == 2
                    && lanes.reading().capacity().intValueExact() == 3, "Expected two of three lanes in use");
            helper.assertTrue(power.reading().available() && power.reading().value().signum() > 0, "No factory draw");
        });
        int[] completed = {0};
        int end = factory.getTicksRequired() + 40;
        for (int tick = 2; tick < end; tick++) {
            helper.runAfterDelay(tick, () -> {
                if (cycles.reading().available()) completed[0] += cycles.reading().value().intValueExact();
            });
        }
        helper.runAfterDelay(end, () -> {
            int stone = slots.stream().map(slot -> slot.getStack()).filter(stack -> stack.is(Items.STONE))
                    .mapToInt(ItemStack::getCount).sum();
            helper.assertTrue(stone == 2, "Expected two smelted stone, got " + stone);
            helper.assertTrue(completed[0] == stone, "Factory counted " + completed[0] + " completed cycles");
            helper.assertTrue(lanes.reading().value().signum() == 0 && power.reading().value().signum() == 0,
                    "Idle factory retained activity");
            helper.succeed();
        });
    }

    static void bio(GameTestHelper helper, Consumer<TileEntityBioGenerator> fuel) {
        var pos = new BlockPos(1, 1, 1);
        helper.setBlock(pos, block("mekanismgenerators:bio_generator"));
        var generator = (TileEntityBioGenerator) helper.getBlockEntity(pos);
        Direction front = generator.getDirection();
        helper.assertTrue(MachineMount.reserved(helper.getLevel(), helper.absolutePos(pos), front),
                "Generator output must remain open");
        helper.assertTrue(!MachineMount.reserved(helper.getLevel(), helper.absolutePos(pos), front.getClockWise()),
                "Generator side should accept a panel");
        var output = mount(helper, pos, front.getClockWise(), Dial.GENERATOR_OUTPUT);
        var energy = generator.getEnergyContainer();
        fuel.accept(generator);
        helper.runAfterDelay(12, () -> {
            int consumed = 60 - generator.bioFuelTank.getFluidAmount();
            helper.assertTrue(consumed > 0 && output.reading().available()
                    && output.reading().value().multiply(java.math.BigDecimal.valueOf(consumed))
                    .compareTo(new java.math.BigDecimal(String.valueOf(energy.getEnergy()))) == 0,
                    "Generated energy differs from committed biofuel output");
            energy.setEnergy(energy.getMaxEnergy());
        });
        helper.runAfterDelay(16, () -> {
            helper.assertTrue(output.reading().available() && output.reading().value().signum() == 0,
                    "Full generator still reports production");
            helper.succeed();
        });
    }

    static void fusion(GameTestHelper helper, Consumer<FusionReactorMultiblockData> fuel) {
        var center = new BlockPos(2, 3, 3);
        for (int x = -2; x <= 2; x++) for (int y = -2; y <= 2; y++) for (int z = -2; z <= 2; z++) {
            if (Math.max(Math.max(Math.abs(x), Math.abs(y)), Math.abs(z)) != 2
                    || Math.abs(x) + Math.abs(y) + Math.abs(z) > 4) continue;
            helper.setBlock(center.offset(x, y, z), block("mekanismgenerators:fusion_reactor_frame"));
        }
        var top = center.above(2);
        helper.setBlock(top, block("mekanismgenerators:fusion_reactor_controller"));
        var controller = (TileEntityFusionReactorController) helper.getBlockEntity(top);
        var mixed = mount(helper, center.north(2), Direction.NORTH, Dial.CHEMICAL_PRODUCTION);
        var burned = mount(helper, center.north(2).above(), Direction.NORTH, Dial.CHEMICAL_CONSUMPTION);
        helper.runAfterDelay(65, () -> {
            var data = controller.getMultiblock();
            helper.assertTrue(data.isFormed(), "Fusion reactor did not form");
            data.setInjectionRate(8);
            fuel.accept(data);
            data.setPlasmaTemp(200_000_000);
            data.setLastPlasmaTemp(200_000_000);
            data.setBurning(true);
        });
        long[] sum = {0, 0};
        for (int tick = 66; tick < 75; tick++) {
            helper.runAfterDelay(tick, () -> {
                helper.assertTrue(mixed.reading().available() && burned.reading().available(), "Missing fuel readings");
                sum[0] += mixed.reading().value().longValueExact();
                sum[1] += burned.reading().value().longValueExact();
            });
        }
        helper.runAfterDelay(76, () -> {
            var data = controller.getMultiblock();
            helper.assertTrue(sum[0] == 4 && sum[1] == 7, "Expected 4 mixed and 7 burned, got " + sum[0] + "/" + sum[1]);
            helper.assertTrue(data.getInjectionRate() == 8 && data.fuelTank.isEmpty() && data.tritiumTank.isEmpty()
                    && data.deuteriumTank.getStored() == 3, "Fusion mass imbalance");
            helper.assertTrue(mixed.reading().value().signum() == 0 && burned.reading().value().signum() == 0,
                    "Starvation retained a stale fuel rate");
            helper.succeed();
        });
    }

    static void reactor(GameTestHelper helper, Consumer<FissionReactorMultiblockData> fuel) {
        for (int y = 1; y <= 4; y++) {
            for (int x = 0; x < 3; x++) {
                for (int z = 1; z <= 3; z++) {
                    if (x == 1 && z == 2 && (y == 2 || y == 3)) continue;
                    helper.setBlock(new BlockPos(x, y, z), block("mekanismgenerators:fission_reactor_casing"));
                }
            }
        }
        helper.setBlock(new BlockPos(1, 2, 2), block("mekanismgenerators:fission_fuel_assembly"));
        helper.setBlock(new BlockPos(1, 3, 2), block("mekanismgenerators:control_rod_assembly"));
        BlockPos target = new BlockPos(1, 2, 1);
        var casing = (TileEntityFissionReactorCasing) helper.getBlockEntity(target);
        var burn = mount(helper, target, Direction.NORTH, Dial.FISSION_BURN);
        var waste = mount(helper, target.above(), Direction.NORTH, Dial.NUCLEAR_WASTE);
        var temp = mount(helper, target.below(), Direction.NORTH, Dial.FISSION_TEMPERATURE);
        helper.runAfterDelay(65, () -> {
            var data = casing.getMultiblock();
            helper.assertTrue(data.isFormed(), "Reactor did not form");
            helper.assertTrue(burn.reading().available() && burn.reading().value().signum() == 0, "Missing idle burn reading");
            fuel.accept(data);
            data.setRateLimit(1);
            data.setActive(true);
        });
        helper.runAfterDelay(74, () -> {
            var data = casing.getMultiblock();
            helper.assertTrue(data.lastBurnRate == 1 && burn.reading().value().intValueExact() == 1
                    && burn.reading().capacity().longValueExact() == data.getMaxBurnRate(), "Incorrect running burn rate");
        });
        helper.runAfterDelay(105, () -> {
            var data = casing.getMultiblock();
            helper.assertTrue(data.fuelTank.isEmpty() && burn.reading().value().signum() == 0, "Burn continued after exhaustion");
            helper.assertTrue(data.wasteTank.getStored() == 20 && waste.reading().value().intValueExact() == 20,
                    "Incorrect waste inventory");
            helper.assertTrue(temp.reading().available() && temp.reading().value().signum() > 0, "Missing temperature");
            data.setActive(false);
            helper.setBlock(new BlockPos(2, 4, 3), Blocks.AIR);
        });
        helper.runAfterDelay(150, () -> {
            helper.assertTrue(!casing.getMultiblock().isFormed() && !burn.reading().available()
                    && !waste.reading().available() && !temp.reading().available(), "Broken reactor retained readings");
            helper.succeed();
        });
    }
    private static void shell(GameTestHelper helper, Block casing) {
        for (int y = 1; y <= 5; y++) {
            for (int x = 1; x <= 5; x++) {
                for (int z = 1; z <= 5; z++) {
                    if (x == 1 || y == 1 || z == 1 || x == 5 || y == 5 || z == 5)
                        helper.setBlock(new BlockPos(x, y, z), casing);
                }
            }
        }
    }

    private static void dispersers(GameTestHelper helper, boolean turbine) {
        for (int x = 2; x <= 4; x++) {
            for (int z = 2; z <= 4; z++) {
                helper.setBlock(new BlockPos(x, 3, z), block(turbine && x == 3 && z == 3
                        ? "mekanismgenerators:rotational_complex" : "mekanism:pressure_disperser"));
            }
        }
    }

    static void boiler(GameTestHelper helper, Consumer<BoilerMultiblockData> fill) {
        shell(helper, block("mekanism:boiler_casing"));
        dispersers(helper, false);
        helper.setBlock(new BlockPos(3, 2, 3), block("mekanism:superheating_element"));
        BlockPos face = new BlockPos(3, 2, 1);
        var casing = (TileEntityBoilerCasing) helper.getBlockEntity(face);
        var rate = mount(helper, face, Direction.NORTH, Dial.BOILER_RATE);
        var temp = mount(helper, face.above(), Direction.NORTH, Dial.BOILER_TEMPERATURE);
        helper.runAfterDelay(65, () -> {
            var data = casing.getMultiblock();
            helper.assertTrue(data.isFormed(), "Boiler did not form");
            helper.assertTrue(rate.reading().available() && rate.reading().value().signum() == 0, "Missing idle rate");
            fill.accept(data);
            data.heatCapacitor.setHeat(1000 * data.heatCapacitor.getHeatCapacity());
        });
        long[] total = {0};
        for (int tick = 66; tick < 105; tick++) {
            helper.runAfterDelay(tick, () -> total[0] += rate.reading().value().longValueExact());
        }
        helper.runAfterDelay(105, () -> {
            var data = casing.getMultiblock();
            helper.assertTrue(data.steamTank.getStored() == 2000 && data.waterTank.isEmpty(), "Incorrect steam yield");
            helper.assertTrue(total[0] == 2000, "Gauge measured " + total[0] + " mB of steam");
            helper.assertTrue(temp.reading().available() && temp.reading().value().doubleValue() > 373, "Cold boiler");
            helper.assertTrue(rate.reading().value().signum() == 0, "Dry boiler reported steam production");
            helper.setBlock(new BlockPos(3, 3, 3), Blocks.AIR);
        });
        helper.runAfterDelay(155, () -> {
            helper.assertTrue(!casing.getMultiblock().isFormed() && !rate.reading().available()
                    && !temp.reading().available(), "Broken boiler retained a reading");
            helper.succeed();
        });
    }

    static void turbine(GameTestHelper helper, Consumer<TurbineMultiblockData> fill, Consumer<TurbineMultiblockData> drain) {
        shell(helper, block("mekanismgenerators:turbine_casing"));
        dispersers(helper, true);
        BlockPos shaft = new BlockPos(3, 2, 3);
        helper.setBlock(shaft, block("mekanismgenerators:turbine_rotor"));
        ((TileEntityTurbineRotor) helper.getBlockEntity(shaft)).blades = 2;
        helper.setBlock(shaft.above(2), block("mekanismgenerators:electromagnetic_coil"));
        helper.setBlock(shaft.above(3), block("mekanismgenerators:turbine_vent"));
        BlockPos face = new BlockPos(3, 2, 1);
        var casing = (TileEntityTurbineCasing) helper.getBlockEntity(face);
        var output = mount(helper, face, Direction.NORTH, Dial.TURBINE_PRODUCTION);
        var rotation = mount(helper, face.above(), Direction.NORTH, Dial.TURBINE_ROTATION);
        helper.runAfterDelay(65, () -> {
            var data = casing.getMultiblock();
            helper.assertTrue(data.isFormed(), "Industrial Turbine did not form");
            helper.assertTrue(output.reading().available() && output.reading().value().signum() == 0, "Missing idle output");
            fill.accept(data);
        });
        helper.runAfterDelay(83, () -> {
            var data = casing.getMultiblock();
            helper.assertTrue(data.clientFlow > 0 && output.reading().value().signum() > 0, "Steam did not generate power");
            helper.assertTrue(rotation.reading().available() && rotation.reading().value().signum() > 0,
                    "Turbine did not rotate");
            drain.accept(data);
        });
        helper.runAfterDelay(110, () -> {
            helper.assertTrue(output.reading().available() && output.reading().value().signum() == 0
                    && rotation.reading().value().signum() == 0, "Drained turbine retained running readings");
            helper.setBlock(shaft.above(), Blocks.AIR);
        });
        helper.runAfterDelay(160, () -> {
            helper.assertTrue(!casing.getMultiblock().isFormed() && !output.reading().available()
                    && !rotation.reading().available(), "Broken turbine retained readings");
            helper.succeed();
        });
    }

    static void miner(GameTestHelper helper) {
        BlockPos center = new BlockPos(3, 2, 3);
        helper.setBlock(center, block("mekanism:digital_miner"));
        var state = helper.getBlockState(center);
        Attribute.get(state, AttributeHasBounding.class).placeBoundingBlocks(helper.getLevel(), helper.absolutePos(center), state);
        var level = helper.getLevel();
        var base = helper.absolutePos(center);
        var front = ((mekanism.common.tile.machine.TileEntityDigitalMiner) helper.getBlockEntity(center)).getDirection();
        var back = front.getOpposite();
        helper.assertTrue(MachineMount.reserved(level, base.above(), Direction.UP), "Replacement feed exposed");
        helper.assertTrue(MachineMount.reserved(level, base.above().relative(back), back), "Ejector exposed");
        for (Direction power : java.util.List.of(front.getClockWise(), front.getCounterClockWise()))
            helper.assertTrue(MachineMount.reserved(level, base.relative(power), power), "Power input exposed");
        helper.assertTrue(MachineMount.reserved(level, base, Direction.DOWN), "Bottom socket exposed");
        var corner = center.relative(front).relative(front.getClockWise());
        helper.assertTrue(!MachineMount.reserved(level, helper.absolutePos(corner), front), "Free corner rejected");
        var count = mount(helper, corner, front, Dial.MINER_REMAINING);
        helper.runAfterDelay(30, () -> {
            helper.assertTrue(count.reading().available() && count.reading().value().signum() == 0,
                    "Empty miner should be readable through the outer casing");
            helper.setBlock(center, Blocks.AIR);
        });
        helper.runAfterDelay(65, () -> {
            helper.assertTrue(!count.reading().available(), "Miner casing retained stale reading");
            helper.succeed();
        });
    }

    // Use Mekanism's own command builder to get the rounded SPS shell on both releases.
    private static final class SpsShell extends Builders.SPSBuilder {
        void place(GameTestHelper helper) {
            build(helper.getLevel(), helper.absolutePos(new BlockPos(1, 1, 1)), false);
        }
    }

    interface ChargeSps {
        void supply(SPSMultiblockData data, TileEntitySPSPort port, int amount);
    }

    static void sps(GameTestHelper helper, int required, ChargeSps charge) {
        new SpsShell().place(helper);
        BlockPos portPos = new BlockPos(4, 4, 7);
        helper.setBlock(portPos, block("mekanism:sps_port"));
        helper.setBlock(portPos.north(), block("mekanism:supercharged_coil"));
        var port = (TileEntitySPSPort) helper.getBlockEntity(portPos);
        BlockPos face = new BlockPos(4, 4, 1);
        // The builder uses structural glass on flat walls. Probes require actual SPS casings.
        for (int y = -1; y <= 1; y++) helper.setBlock(face.offset(0, y, 0), block("mekanism:sps_casing"));
        var casing = (TileEntitySPSCasing) helper.getBlockEntity(face);
        helper.setBlock(face.east(), block("mekanism:sps_casing"));
        helper.setBlock(face.west(), block("mekanism:sps_casing"));
        var progress = mount(helper, face.east(), Direction.NORTH, Dial.SPS_PROCESSING);
        var rate = mount(helper, face.west(), Direction.NORTH, Dial.ANTIMATTER_RATE);
        var consumed = mount(helper, face, Direction.NORTH, Dial.CHEMICAL_CONSUMPTION);
        var made = mount(helper, face.above(), Direction.NORTH, Dial.ANTIMATTER_RATE);
        made.selectReading(MekanismMeters.ID + ":" + Dial.CHEMICAL_PRODUCTION.path, false);
        helper.assertTrue(made.activeProbe() == block(MekanismMeters.ID + ":" + Dial.CHEMICAL_PRODUCTION.path),
                "Reading settings did not select CHEMICAL_PRODUCTION");
        var stock = mount(helper, face.below(), Direction.NORTH, Dial.ANTIMATTER_STOCK);
        helper.runAfterDelay(80, () -> {
            var data = casing.getMultiblock();
            helper.assertTrue(data.isFormed(), "SPS did not form");
            helper.assertTrue(Measurements.accepts(Dial.ANTIMATTER_RATE, casing),
                    "Antimatter meter rejected a formed SPS");
            helper.assertTrue(consumed.reading().available() && made.reading().available(), "Missing SPS hooks");
            charge.supply(data, port, Math.max(1, required / 2));
        });
        helper.runAfterDelay(90, () -> {
            var data = casing.getMultiblock();
            helper.assertTrue(progress.reading().available() && progress.reading().value().doubleValue()
                    == data.getScaledProgress() * 100, "Wrong cycle progress");
            if (required > 1) {
                helper.assertTrue(progress.reading().value().signum() > 0 && rate.reading().available()
                        && rate.reading().value().signum() == 0, "Partial cycle counted as production");
                charge.supply(data, port, required - required / 2);
            }
        });
        helper.runAfterDelay(97, () -> {
            helper.assertTrue(rate.reading().available() && rate.reading().value().longValueExact() == 1,
                    "Did not retain the completed antimatter delivery");
            helper.assertTrue(progress.reading().value().signum() == 0, "Cycle progress did not wrap");
        });
        long[] totals = {0, 0};
        for (int tick = 81; tick < 120; tick++) {
            helper.runAfterDelay(tick, () -> {
                totals[0] += consumed.reading().value().longValueExact();
                totals[1] += made.reading().value().longValueExact();
            });
        }
        helper.runAfterDelay(120, () -> {
            var data = casing.getMultiblock();
            helper.assertTrue(data.inputTank.isEmpty() && data.outputTank.getStored() == 1, "Wrong SPS yield");
            helper.assertTrue(rate.reading().available() && rate.reading().value().signum() == 0, "Stale antimatter rate");
            helper.assertTrue(totals[0] == required && totals[1] == 1, "SPS accounted " + totals[0] + " in, " + totals[1] + " out");
            helper.assertTrue(stock.reading().value().longValueExact() == 1 && made.reading().value().signum() == 0
                    && consumed.reading().value().signum() == 0, "Idle SPS did not retain only the stock");
            helper.setBlock(portPos, Blocks.AIR);
        });
        helper.runAfterDelay(170, () -> {
            helper.assertTrue(helper.getBlockEntity(face) == casing && !Measurements.accepts(Dial.ANTIMATTER_RATE, casing),
                    "Antimatter meter accepted an unformed SPS");
            helper.assertTrue(!consumed.reading().available() && !made.reading().available()
                    && !stock.reading().available() && !progress.reading().available() && !rate.reading().available(),
                    "Broken SPS retained readings");
            helper.succeed();
        });
    }
}
