package com.nstut.machinometry.mekanism;

import com.nstut.machinometry.api.ProbeBlock;
import com.nstut.machinometry.api.ProbeBlockEntity;
import java.util.function.Consumer;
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
}
