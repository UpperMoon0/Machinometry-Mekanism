package com.nstut.machinometry.mekanism;

import com.nstut.machinometry.api.ProbeBlock;
import com.nstut.machinometry.api.ProbeBlockEntity;
import mekanism.api.Action;
import mekanism.api.AutomationType;
import mekanism.common.registries.MekanismGases;
import mekanism.common.tile.TileEntityChemicalTank;
import mekanism.common.tile.transmitter.TileEntityPressurizedTube;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(MekanismMeters.ID)
@PrefixGameTestTemplate(false)
public final class ChemicalTest {
    @GameTest(template = "bench", timeoutTicks = 100)
    public static void committedHydrogen(GameTestHelper helper) {
        BlockPos gauge = new BlockPos(1, 1, 1);
        BlockPos target = gauge.south();
        helper.setBlock(target, BuiltInRegistries.BLOCK.get(new ResourceLocation("mekanism:basic_chemical_tank")));
        helper.setBlock(gauge, BuiltInRegistries.BLOCK.get(new ResourceLocation("machinometry_mekanism:chemical_tank")));
        var tank = ((TileEntityChemicalTank) helper.getBlockEntity(target)).getGasTank();
        var probe = (ProbeBlockEntity) helper.getBlockEntity(gauge);
        long capacity = tank.getCapacity();
        var offer = MekanismGases.HYDROGEN.getStack(capacity + 5);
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

    @GameTest(template = "bench", timeoutTicks = 100)
    public static void tubeAcceptsOnlyFreeSpace(GameTestHelper helper) {
        BlockPos gauge = new BlockPos(1, 1, 1);
        BlockPos tube = gauge.south();
        BlockPos sink = tube.east();
        helper.setBlock(sink, BuiltInRegistries.BLOCK.get(new ResourceLocation("mekanism:basic_chemical_tank")));
        helper.setBlock(tube, BuiltInRegistries.BLOCK.get(new ResourceLocation("mekanism:basic_pressurized_tube")));
        helper.setBlock(gauge, BuiltInRegistries.BLOCK.get(new ResourceLocation("machinometry_mekanism:chemical_flow")));
        var tank = ((TileEntityChemicalTank) helper.getBlockEntity(sink)).getGasTank();
        var probe = (ProbeBlockEntity) helper.getBlockEntity(gauge);
        tank.insert(MekanismGases.HYDROGEN.getStack(tank.getCapacity() - 3), Action.EXECUTE, AutomationType.EXTERNAL);
        helper.runAfterDelay(15, () -> {
            var pipe = ((TileEntityPressurizedTube) helper.getBlockEntity(tube)).getTransmitter();
            helper.assertTrue(pipe.hasTransmitterNetwork(), "Missing chemical network");
            pipe.getTransmitterNetwork().getGasTank().insert(MekanismGases.HYDROGEN.getStack(20), Action.EXECUTE, AutomationType.INTERNAL);
        });
        long[] emitted = {0};
        for (int tick = 16; tick <= 30; tick++) {
            helper.runAfterDelay(tick, () -> {
                helper.assertTrue(probe.reading().available(), "Disconnected flow probe");
                emitted[0] += probe.reading().value().longValueExact();
            });
        }
        helper.runAfterDelay(31, () -> {
            helper.assertTrue(tank.getStored() == tank.getCapacity(), "Target did not receive hydrogen");
            helper.assertTrue(emitted[0] == 3, "Retries or partial transfers counted incorrectly");
            helper.succeed();
        });
    }

    @GameTest(template = "bench", timeoutTicks = 400)
    public static void simultaneousSmelting(GameTestHelper helper) {
        IndustrialFixtures.smelt(helper);
    }

    @GameTest(template = "bench", timeoutTicks = 200)
    public static void fissionLifecycle(GameTestHelper helper) {
        IndustrialFixtures.reactor(helper, data -> data.fuelTank.setStack(MekanismGases.FISSILE_FUEL.getStack(20)));
    }
}
