package com.nstut.machinometry.mekanism;

import com.nstut.machinometry.api.ProbeBlockEntity;
import mekanism.api.Action;
import mekanism.api.inventory.AutomationType;
import mekanism.api.chemical.gas.GasStack;
import mekanism.common.inventory.slot.FactoryInputInventorySlot;
import mekanism.common.registries.MekanismGases;
import mekanism.common.tile.TileEntityChemicalTank;
import mekanism.common.tile.factory.TileEntityFactory;
import net.minecraft.block.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.server.ServerWorld;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.server.ServerLifecycleHooks;
import net.minecraftforge.registries.ForgeRegistries;

@Mod.EventBusSubscriber(modid = MekanismMeters.ID)
public final class MeterSmoke {
    static volatile boolean passed;
    private static int age;
    private static int completed;
    private static BlockPos tank;

    private static void check(boolean valid, String message) {
        if (!valid) throw new AssertionError(message);
    }

    private static void place(ServerWorld level, BlockPos pos, String block) {
        level.setBlockAndUpdate(pos, ForgeRegistries.BLOCKS.getValue(new ResourceLocation(block)).defaultBlockState());
    }

    @SubscribeEvent public static void tick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !Boolean.getBoolean("machinometry_mekanism.smoke") || passed) return;
        ServerWorld level = ServerLifecycleHooks.getCurrentServer().overworld();
        if (level == null || level.players().isEmpty()) return;
        if (tank == null) tank = level.getSharedSpawnPos().offset(3, 4, 0);
        BlockPos machine = tank.east(2);
        BlockPos miner = machine.east(5);
        if (age > 1)
            completed += Measurements.read(Dial.FACTORY_CYCLES, level.getBlockEntity(machine)).value().intValueExact();
        if (++age == 1) {
            place(level, miner, "mekanism:digital_miner");
            ((mekanism.common.tile.machine.TileEntityDigitalMiner) level.getBlockEntity(miner)).onPlace();
            place(level, miner.north(2), "machinometry_mekanism:miner_remaining");
            place(level, tank, "mekanism:basic_chemical_tank");
            place(level, tank.north(), "machinometry_mekanism:chemical_tank");
            place(level, machine, "mekanism:basic_smelting_factory");
            place(level, machine.north(), "machinometry_mekanism:factory_power");
        } else if (age == 5) {
            TileEntityChemicalTank tile = (TileEntityChemicalTank) level.getBlockEntity(tank);
            long capacity = tile.getGasTank().getCapacity();
            GasStack offer = new GasStack(MekanismGases.HYDROGEN, capacity + 5);
            tile.getGasTank().insert(offer, Action.SIMULATE, AutomationType.EXTERNAL);
            check(tile.getGasTank().isEmpty(), "Simulation changed gas amount");
            check(tile.getGasTank().insert(offer, Action.EXECUTE, AutomationType.EXTERNAL).getAmount() == 5,
                    "Incorrect partial insertion");
            TileEntityFactory<?> factory = (TileEntityFactory<?>) level.getBlockEntity(machine);
            factory.getEnergyContainer().setEnergy(factory.getEnergyContainer().getMaxEnergy());
            factory.getInventorySlots(null).stream().filter(FactoryInputInventorySlot.class::isInstance).limit(2)
                    .forEach(slot -> slot.setStack(new ItemStack(Items.COBBLESTONE)));
        } else if (age == 30) {
            ProbeBlockEntity gauge = (ProbeBlockEntity) level.getBlockEntity(tank.north());
            ProbeBlockEntity power = (ProbeBlockEntity) level.getBlockEntity(machine.north());
            TileEntityChemicalTank tile = (TileEntityChemicalTank) level.getBlockEntity(tank);
            long expected = tile.getGasTank().getCapacity();
            check(gauge.reading().available() && gauge.reading().capacity().longValueExact() == expected &&
                    gauge.reading().value().longValueExact() == expected, "Merged tank mismatch");
            com.nstut.machinometry.api.Reading lanes = Measurements.read(Dial.FACTORY_LANES, level.getBlockEntity(machine));
            check(lanes.available() && lanes.value().intValueExact() == 2 && lanes.capacity().intValueExact() == 3,
                    "Active lane count mismatch");
            check(power.reading().available() && power.reading().value().signum() > 0, "Missing factory draw");
            ProbeBlockEntity targets = (ProbeBlockEntity) level.getBlockEntity(miner.north(2));
            check(targets.reading().available() && targets.reading().value().signum() == 0, "Idle miner target count");
            level.setBlockAndUpdate(miner, Blocks.AIR.defaultBlockState());
            level.setBlockAndUpdate(tank, Blocks.AIR.defaultBlockState());
        } else if (age == 245) {
            check(!((ProbeBlockEntity) level.getBlockEntity(miner.north(2))).reading().available(), "Stale miner targets");
            check(!((ProbeBlockEntity) level.getBlockEntity(tank.north())).reading().available(), "Stale gas amount");
            TileEntityFactory<?> factory = (TileEntityFactory<?>) level.getBlockEntity(machine);
            check(factory.getInventorySlots(null).stream().map(slot -> slot.getStack())
                    .filter(stack -> stack.getItem() == Items.STONE).mapToInt(ItemStack::getCount).sum() == 2,
                    "Factory output mismatch");
            ProbeBlockEntity power = (ProbeBlockEntity) level.getBlockEntity(machine.north());
            check(power.reading().available() && power.reading().value().signum() == 0, "Idle draw");
            com.nstut.machinometry.api.Reading lanes = Measurements.read(Dial.FACTORY_LANES, factory);
            check(lanes.available() && lanes.value().signum() == 0, "Factory lanes remained active");
            check(completed == 2, "Expected two completed cycles, measured " + completed);
            System.out.println("MACHINOMETRY_MEKANISM_1165_TANK_FACTORY_PASS");
            passed = true;
        }
    }
}
