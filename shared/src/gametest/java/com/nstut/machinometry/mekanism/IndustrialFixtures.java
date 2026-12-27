package com.nstut.machinometry.mekanism;

import com.nstut.machinometry.api.ProbeBlock;
import com.nstut.machinometry.api.ProbeBlockEntity;
import java.util.function.Consumer;
import java.util.function.BiConsumer;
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

    static void smelt(GameTestHelper helper) {
        BlockPos machine = new BlockPos(1, 1, 1);
        helper.setBlock(machine, block("mekanism:basic_smelting_factory"));
        var factory = (TileEntityFactory<?>) helper.getBlockEntity(machine);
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
        var count = mount(helper, center.north(), Direction.NORTH, Dial.MINER_REMAINING);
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

    static void sps(GameTestHelper helper, int required, BiConsumer<SPSMultiblockData, TileEntitySPSPort> charge) {
        new SpsShell().place(helper);
        BlockPos portPos = new BlockPos(4, 4, 7);
        helper.setBlock(portPos, block("mekanism:sps_port"));
        helper.setBlock(portPos.north(), block("mekanism:supercharged_coil"));
        var port = (TileEntitySPSPort) helper.getBlockEntity(portPos);
        BlockPos face = new BlockPos(4, 4, 1);
        // The builder uses structural glass on flat walls. Probes require actual SPS casings.
        for (int y = -1; y <= 1; y++) helper.setBlock(face.offset(0, y, 0), block("mekanism:sps_casing"));
        var casing = (TileEntitySPSCasing) helper.getBlockEntity(face);
        var consumed = mount(helper, face, Direction.NORTH, Dial.SPS_PROCESSING);
        var made = mount(helper, face.above(), Direction.NORTH, Dial.ANTIMATTER_RATE);
        var stock = mount(helper, face.below(), Direction.NORTH, Dial.ANTIMATTER_STOCK);
        helper.runAfterDelay(80, () -> {
            var data = casing.getMultiblock();
            helper.assertTrue(data.isFormed(), "SPS did not form");
            helper.assertTrue(consumed.reading().available() && made.reading().available(), "Missing SPS hooks");
            charge.accept(data, port);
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
            helper.assertTrue(totals[0] == required && totals[1] == 1, "SPS accounted " + totals[0] + " in, " + totals[1] + " out");
            helper.assertTrue(stock.reading().value().longValueExact() == 1 && made.reading().value().signum() == 0
                    && consumed.reading().value().signum() == 0, "Idle SPS did not retain only the stock");
            helper.setBlock(portPos, Blocks.AIR);
        });
        helper.runAfterDelay(170, () -> {
            helper.assertTrue(!consumed.reading().available() && !made.reading().available()
                    && !stock.reading().available(), "Broken SPS retained readings");
            helper.succeed();
        });
    }
}
