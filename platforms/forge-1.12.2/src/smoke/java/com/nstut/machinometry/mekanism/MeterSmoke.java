package com.nstut.machinometry.mekanism;

import com.nstut.machinometry.api.ProbeBlockEntity;
import mekanism.api.gas.GasStack;
import mekanism.common.MekanismBlocks;
import mekanism.common.MekanismFluids;
import mekanism.common.tile.TileEntityGasTank;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.WorldServer;
import net.minecraftforge.fml.common.FMLCommonHandler;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.common.registry.ForgeRegistries;

@Mod.EventBusSubscriber(modid = MekanismMeters.ID)
public final class MeterSmoke {
    static volatile boolean passed;
    private static int age;
    private static BlockPos tank;

    @SubscribeEvent public static void tick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !Boolean.getBoolean("machinometry_mekanism.smoke") || passed) return;
        WorldServer level = FMLCommonHandler.instance().getMinecraftServerInstance().getWorld(0);
        if (level == null || level.playerEntities.isEmpty()) return;
        if (tank == null) tank = level.getSpawnPoint().add(3, 4, 0);
        if (++age == 1) {
            level.setBlockState(tank, MekanismBlocks.GasTank.getDefaultState());
            level.setBlockState(tank.north(), ForgeRegistries.BLOCKS.getValue(
                    new ResourceLocation(MekanismMeters.ID, "gas_tank")).getDefaultState());
        } else if (age == 5) {
            TileEntityGasTank tile = (TileEntityGasTank) level.getTileEntity(tank);
            int capacity = tile.gasTank.getMaxGas();
            GasStack offer = new GasStack(MekanismFluids.Hydrogen, capacity + 5);
            if (tile.gasTank.receive(offer, false) != capacity || tile.gasTank.getStored() != 0)
                throw new AssertionError("Simulated insert mismatch");
            if (tile.gasTank.receive(offer, true) != capacity) throw new AssertionError("Partial insert mismatch");
        } else if (age == 30) {
            ProbeBlockEntity gauge = (ProbeBlockEntity) level.getTileEntity(tank.north());
            TileEntityGasTank tile = (TileEntityGasTank) level.getTileEntity(tank);
            int expected = tile.gasTank.getMaxGas();
            if (!gauge.reading().available() || gauge.reading().capacity().intValueExact() != expected
                    || gauge.reading().value().intValueExact() != expected) throw new AssertionError("Gas tank mismatch");
            level.setBlockToAir(tank);
        } else if (age == 55) {
            if (((ProbeBlockEntity) level.getTileEntity(tank.north())).reading().available())
                throw new AssertionError("Stale gas amount");
            System.out.println("MACHINOMETRY_MEKANISM_1122_TANK_PASS");
            passed = true;
        }
    }
}
