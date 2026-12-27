package com.nstut.machinometry.mekanism;

import com.nstut.machinometry.api.ProbeBlock;
import com.nstut.machinometry.api.ProbeBlockEntity;
import mekanism.api.Action;
import mekanism.api.AutomationType;
import mekanism.common.registries.MekanismChemicals;
import mekanism.common.tile.TileEntityChemicalTank;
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
        tank.insert(offer, Action.SIMULATE, AutomationType.INTERNAL);
        helper.runAfterDelay(12, () -> {
            helper.assertTrue(probe.reading().available() && probe.reading().value().signum() == 0,
                    "A simulated insert must leave an available, empty tank");
            var remainder = tank.insert(offer, Action.EXECUTE, AutomationType.INTERNAL);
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
}
