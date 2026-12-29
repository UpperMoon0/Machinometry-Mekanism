package com.nstut.machinometry.mekanism;

import com.nstut.machinometry.api.ProbeBlock;
import com.nstut.machinometry.api.ProbeBlockEntity;
import mekanism.api.Action;
import mekanism.api.AutomationType;
import mekanism.api.RelativeSide;
import mekanism.common.lib.transmitter.TransmissionType;
import mekanism.common.tile.component.config.DataType;
import net.minecraft.core.Direction;
import mekanism.common.registries.MekanismChemicals;
import mekanism.common.tile.TileEntityChemicalTank;
import mekanism.common.tile.transmitter.TileEntityPressurizedTube;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(MekanismMeters.ID)
@PrefixGameTestTemplate(false)
public final class ChemicalTest {
    @GameTest(template = "bench", timeoutTicks = 40)
    public static void serviceFaces(GameTestHelper helper) {
        IndustrialFixtures.serviceFaces(helper);
    }

    @GameTest(template = "bench", timeoutTicks = 130)
    public static void tubeMount(GameTestHelper helper) {
        NetworkFixtures.check(helper,
                BuiltInRegistries.BLOCK.get(ResourceLocation.parse("mekanism:basic_pressurized_tube")),
                BuiltInRegistries.BLOCK.get(ResourceLocation.parse("machinometry_mekanism:chemical_flow")));
    }

    @GameTest(template = "bench", timeoutTicks = 130)
    public static void cableMount(GameTestHelper helper) {
        NetworkFixtures.check(helper,
                BuiltInRegistries.BLOCK.get(ResourceLocation.parse("mekanism:basic_universal_cable")),
                BuiltInRegistries.BLOCK.get(ResourceLocation.parse("machinometry_mekanism:cable_buffer")));
    }

    @GameTest(template = "bench", timeoutTicks = 100)
    public static void committedHydrogen(GameTestHelper helper) {
        BlockPos gauge = new BlockPos(1, 1, 1);
        BlockPos target = gauge.south();
        helper.setBlock(target, BuiltInRegistries.BLOCK.get(ResourceLocation.parse("mekanism:basic_chemical_tank")));
        helper.setBlock(gauge, BuiltInRegistries.BLOCK.get(ResourceLocation.parse("machinometry_mekanism:chemical_tank")));
        var tank = ((TileEntityChemicalTank) helper.getBlockEntity(target)).getChemicalTank();
        var probe = (ProbeBlockEntity) helper.getBlockEntity(gauge);
        long capacity = tank.getCapacity();
        var offer = MekanismChemicals.HYDROGEN.asStack(capacity + 5);
        tank.insert(offer, Action.SIMULATE, AutomationType.EXTERNAL);
        helper.runAfterDelay(12, () -> {
            helper.assertTrue(probe.reading().available() && probe.reading().value().signum() == 0,
                    "A simulated insert must leave an available, empty tank");
            var remainder = tank.insert(offer, Action.EXECUTE, AutomationType.EXTERNAL);
            helper.assertTrue(remainder.getAmount() == 5, "Expected a partial insert");
        });
        helper.runAfterDelay(25, () -> {
            helper.assertTrue(probe.reading().value().longValueExact() == capacity, "Incorrect amount");
            helper.assertTrue(probe.reading().capacity().longValueExact() == capacity, "Duplicated tank capacity");
            helper.assertTrue(helper.getBlockState(gauge).getValue(ProbeBlock.POWERED), "No alarm at full capacity");
            helper.setBlock(target, Blocks.AIR);
        });
        helper.runAfterDelay(38, () -> {
            helper.assertTrue(!probe.reading().available(), "Removal retained a stale reading");
            helper.assertTrue(!helper.getBlockState(gauge).getValue(ProbeBlock.POWERED), "Stale alarm");
            helper.succeed();
        });
    }

    @GameTest(template = "bench", timeoutTicks = 180)
    public static void branchedCable(GameTestHelper helper) {
        NetworkFixtures.cable(helper);
    }

    static void supplyCable(mekanism.common.content.network.EnergyNetwork network, int amount) {
        network.energyContainer.insert(amount, Action.EXECUTE, AutomationType.INTERNAL);
    }

    @GameTest(template = "bench", timeoutTicks = 180)
    public static void branchedTube(GameTestHelper helper) {
        new NetworkFixtures.Branches(helper,
                BuiltInRegistries.BLOCK.get(ResourceLocation.parse("mekanism:basic_pressurized_tube")),
                BuiltInRegistries.BLOCK.get(ResourceLocation.parse("machinometry_mekanism:chemical_flow"))) {
            @Override void receiver(BlockPos pos) {
                helper.setBlock(pos, BuiltInRegistries.BLOCK.get(ResourceLocation.parse("mekanism:basic_chemical_tank")));
                var receiver = (TileEntityChemicalTank) helper.getBlockEntity(pos);
                var side = pos.getX() < at(0, 0, 0).getX() ? Direction.EAST : Direction.WEST;
                var input = RelativeSide.fromDirections(receiver.getDirection(), side);
                receiver.getConfig().getConfig(TransmissionType.CHEMICAL).setDataType(DataType.INPUT, input);
                receiver.getConfig().sideChanged(TransmissionType.CHEMICAL, input);
            }

            @Override long stored(BlockPos pos) {
                return ((TileEntityChemicalTank) helper.getBlockEntity(pos)).getChemicalTank().getStored();
            }

            @Override void supply(BlockPos pos, int amount) {
                var source = ((TileEntityPressurizedTube) helper.getBlockEntity(pos)).getTransmitter();
                require(source.getTransmitterNetwork().getChemicalTank().insert(
                        MekanismChemicals.HYDROGEN.asStack(amount), Action.EXECUTE, AutomationType.INTERNAL).isEmpty(),
                        "Supply rejected");
            }
        }.run();
    }

    @GameTest(template = "bench", timeoutTicks = 100)
    public static void tubeAcceptsOnlyFreeSpace(GameTestHelper helper) {
        BlockPos gauge = new BlockPos(1, 1, 1);
        BlockPos tube = gauge.south();
        BlockPos sink = tube.east();
        helper.setBlock(sink, BuiltInRegistries.BLOCK.get(ResourceLocation.parse("mekanism:basic_chemical_tank")));
        // Direct GameTest placement bypasses the item's default side configuration.
        // Configure only the face connected to the tube, before it caches acceptors.
        var receiver = (TileEntityChemicalTank) helper.getBlockEntity(sink);
        var input = RelativeSide.fromDirections(receiver.getDirection(), Direction.WEST);
        receiver.getConfig().getConfig(TransmissionType.CHEMICAL).setDataType(DataType.INPUT, input);
        receiver.getConfig().sideChanged(TransmissionType.CHEMICAL, input);
        helper.setBlock(tube, BuiltInRegistries.BLOCK.get(ResourceLocation.parse("mekanism:basic_pressurized_tube")));
        helper.setBlock(gauge, BuiltInRegistries.BLOCK.get(ResourceLocation.parse("machinometry_mekanism:chemical_flow")));
        var tank = receiver.getChemicalTank();
        var probe = (ProbeBlockEntity) helper.getBlockEntity(gauge);
        tank.setStack(MekanismChemicals.HYDROGEN.asStack(tank.getCapacity() - 3));
        helper.assertTrue(tank.getStored() == tank.getCapacity() - 3, "Fixture needs three free units");
        helper.runAfterDelay(15, () -> {
            var pipe = ((TileEntityPressurizedTube) helper.getBlockEntity(tube)).getTransmitter();
            helper.assertTrue(pipe.hasTransmitterNetwork(), "Missing chemical network");
            var network = pipe.getTransmitterNetwork();
            helper.assertTrue(network.getAcceptorCount() == 1, "Expected one connected chemical receiver");
            var rejected = network.getChemicalTank().insert(MekanismChemicals.HYDROGEN.asStack(20),
                    Action.EXECUTE, AutomationType.INTERNAL);
            helper.assertTrue(rejected.isEmpty(), "Unable to supply tube network");
        });
        long[] emitted = {0};
        for (int tick = 16; tick <= 30; tick++) {
            helper.runAfterDelay(tick, () -> {
                helper.assertTrue(probe.reading().available(), "Disconnected flow probe");
                emitted[0] += probe.reading().value().longValueExact();
            });
        }
        helper.runAfterDelay(31, () -> {
            helper.assertTrue(tank.getStored() == tank.getCapacity(), "Target still needs " + tank.getNeeded() + " mB");
            helper.assertTrue(emitted[0] == 3, "Expected 3 mB emitted, got " + emitted[0]);
            helper.succeed();
        });
    }

    @GameTest(template = "bench", timeoutTicks = 180)
    public static void matrixUnits(GameTestHelper helper) {
        IndustrialFixtures.matrix(helper);
    }

    @GameTest(template = "bench", timeoutTicks = 400)
    public static void simultaneousSmelting(GameTestHelper helper) {
        IndustrialFixtures.smelt(helper);
    }

    @GameTest(template = "bench", timeoutTicks = 200)
    public static void bioGeneration(GameTestHelper helper) {
        IndustrialFixtures.bio(helper, tile -> tile.bioFuelTank.setStack(
                mekanism.generators.common.registries.GeneratorsFluids.BIOETHANOL.asStack(60)));
    }

    @GameTest(template = "bench", timeoutTicks = 200)
    public static void fusionFuelAccounting(GameTestHelper helper) {
        IndustrialFixtures.fusion(helper, data -> {
            data.deuteriumTank.setStack(mekanism.generators.common.registries.GeneratorsChemicals.DEUTERIUM.asStack(5));
            data.tritiumTank.setStack(mekanism.generators.common.registries.GeneratorsChemicals.TRITIUM.asStack(2));
            data.fuelTank.setStack(mekanism.generators.common.registries.GeneratorsChemicals.FUSION_FUEL.asStack(3));
        });
    }

    @GameTest(template = "bench", timeoutTicks = 200)
    public static void fissionLifecycle(GameTestHelper helper) {
        IndustrialFixtures.reactor(helper, data -> data.fuelTank.setStack(MekanismChemicals.FISSILE_FUEL.asStack(20)));
    }

    @GameTest(template = "bench", timeoutTicks = 200)
    public static void steamProduction(GameTestHelper helper) {
        IndustrialFixtures.boiler(helper, data -> data.waterTank.setStack(
                new net.neoforged.neoforge.fluids.FluidStack(net.minecraft.world.level.material.Fluids.WATER, 2000)));
    }

    @GameTest(template = "bench", timeoutTicks = 200)
    public static void turbineLifecycle(GameTestHelper helper) {
        IndustrialFixtures.turbine(helper, data -> {
            var steam = data.chemicalTank;
            steam.setStack(MekanismChemicals.STEAM.asStack(steam.getCapacity()));
        }, data -> data.chemicalTank.setEmpty());
    }

    @GameTest(template = "bench", timeoutTicks = 120)
    public static void minerCasing(GameTestHelper helper) {
        IndustrialFixtures.miner(helper);
    }

    @GameTest(template = "bench", timeoutTicks = 210)
    public static void antimatterProduction(GameTestHelper helper) {
        int input = mekanism.common.config.MekanismConfig.general.spsInputPerAntimatter.get();
        var cost = mekanism.common.config.MekanismConfig.general.spsEnergyPerInput.get();
        IndustrialFixtures.sps(helper, input, (data, port, amount) -> {
            if (data.inputTank.isEmpty()) data.inputTank.setStack(MekanismChemicals.POLONIUM.asStack(input));
            helper.assertTrue(data.canSupplyCoilEnergy(port), "SPS coil is not connected");
            data.supplyCoilEnergy(port, Math.multiplyExact(cost, amount));
        });
    }
}
