package com.nstut.machinometry.mekanism;

import com.nstut.machinometry.api.ProbeBlockEntity;
import com.nstut.machinometry.api.Reading;
import mekanism.api.energy.IStrictEnergyStorage;
import mekanism.common.transmitters.grid.GasNetwork;
import mekanism.api.gas.GasStack;
import mekanism.common.MekanismBlocks;
import mekanism.common.MekanismFluids;
import mekanism.common.tile.TileEntityGasTank;
import mekanism.common.tile.TileEntityFactory;
import mekanism.common.tile.transmitter.TileEntityTransmitter;
import mekanism.common.transmitters.grid.EnergyNetwork;
import net.minecraft.init.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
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
    private static int completed, transferred;

    private static void evaporationWall(WorldServer level) {
        BlockPos origin = tank.south(10);
        BlockPos controller = origin.up().east();
        BlockPos wall = controller.east();
        if (age == 1) {
            for (int y = 0; y < 3; y++) for (int x = 0; x < 4; x++) for (int z = 0; z < 4; z++) {
                BlockPos part = origin.add(x, y, z);
                if (part.equals(controller)) continue;
                if (y == 0 || x == 0 || x == 3 || z == 0 || z == 3)
                    level.setBlockState(part, MekanismBlocks.BasicBlock2.getStateFromMeta(0));
                else level.setBlockToAir(part);
            }
            level.setBlockState(controller, MekanismBlocks.BasicBlock.getStateFromMeta(14));
            level.setBlockState(wall.north(), ForgeRegistries.BLOCKS.getValue(
                    new ResourceLocation(MekanismMeters.ID, "evaporation_rate")).getDefaultState());
        } else if (age == 35 || age == 70 || age == 110) {
            Reading meter = ((ProbeBlockEntity) level.getTileEntity(wall.north())).reading();
            Reading direct = Measurements.read(Dial.EVAPORATION_RATE, level.getTileEntity(controller));
            if (meter.available() != (age != 70) || direct.available() != meter.available()
                    || !level.isAirBlock(controller.north()))
                throw new AssertionError("Evaporation wall did not follow formation at tick " + age);
            if (age == 35) level.setBlockToAir(controller.west());
            if (age == 70) level.setBlockState(controller.west(), MekanismBlocks.BasicBlock2.getStateFromMeta(0));
        }
    }

    private static void machineCases(WorldServer level) {
        BlockPos machine = tank.west(3);
        BlockPos cable = tank.south(4);
        BlockPos receiver = cable.east();
        BlockPos generator = tank.north(5);
        boolean generators = net.minecraftforge.fml.common.Loader.isModLoaded("mekanismgenerators");
        if (generators) GeneratorSmoke.tick(level, tank, age);
        if (age == 1) {
            if (generators) {
                level.setBlockState(generator, ForgeRegistries.BLOCKS.getValue(
                        new ResourceLocation("mekanismgenerators", "generator")).getStateFromMeta(0));
                for (net.minecraft.util.EnumFacing side : net.minecraft.util.EnumFacing.values())
                    if (side != net.minecraft.util.EnumFacing.UP)
                        level.setBlockState(generator.down().offset(side), Blocks.STONE.getDefaultState());
                level.setBlockState(generator.down(), Blocks.LAVA.getDefaultState());
            }
            level.setBlockState(machine, MekanismBlocks.MachineBlock.getStateFromMeta(5));
            level.setBlockState(machine.north(), ForgeRegistries.BLOCKS.getValue(
                    new ResourceLocation(MekanismMeters.ID, "factory_cycles")).getDefaultState());
            level.setBlockState(receiver, MekanismBlocks.MachineBlock.getStateFromMeta(5));
            level.setBlockState(cable, MekanismBlocks.Transmitter.getStateFromMeta(0));
            return;
        }
        TileEntityFactory factory = (TileEntityFactory) level.getTileEntity(machine);
        // TileEntityFactory reserves five slots before its parallel input and output lanes.
        mekanism.common.tile.prefab.TileEntityContainerBlock slots =
                (mekanism.common.tile.prefab.TileEntityContainerBlock) level.getTileEntity(machine);
        TileEntityFactory sink = (TileEntityFactory) level.getTileEntity(receiver);
        if (age == 5) {
            for (int lane = 0; lane < 2; lane++)
                slots.inventory.set(5 + lane, new ItemStack(Blocks.COBBLESTONE));
        }
        if (age >= 5) factory.electricityStored = factory.maxEnergy;
        if (age >= 10) {
            ProbeBlockEntity meter = (ProbeBlockEntity) level.getTileEntity(machine.north());
            if (!meter.reading().available()) throw new AssertionError("Factory observer unavailable");
            completed += meter.reading().value().intValueExact();
        }
        if (age == 20 && Measurements.read(Dial.FACTORY_LANES, factory).value().intValueExact() != 2)
            throw new AssertionError("Expected two working lanes");
        if (age >= 20 && age < 55) {
            TileEntityTransmitter<?, ?, ?> tile = (TileEntityTransmitter<?, ?, ?>) level.getTileEntity(cable);
            EnergyNetwork network = (EnergyNetwork) tile.getTransmitter().getTransmitterNetwork();
            if (age == 20) network.emit(64, false);
            if (age == 25) {
                if (sink.electricityStored != 0 || transferred != 0) throw new AssertionError("Simulation transferred energy");
                if (network.emit(64, true) != 0) throw new AssertionError("Cable did not accept energy");
            }
            com.nstut.machinometry.api.Reading flow = Measurements.read(Dial.CABLE_FLOW, tile);
            if (!flow.available()) throw new AssertionError("Cable transfer unavailable");
            transferred += flow.value().intValueExact();
        }
        if (age == 55) {
            if (generators) {
                com.nstut.machinometry.api.Reading output = Measurements.read(Dial.GENERATOR_OUTPUT, level.getTileEntity(generator));
                if (!output.available() || output.value().signum() <= 0)
                    throw new AssertionError("Lava-heated generator did not produce");
                System.out.println("MACHINOMETRY_MEKANISM_1122_GENERATOR_PASS");
            } else if (Measurements.read(Dial.GENERATOR_OUTPUT, factory).available()) {
                throw new AssertionError("Unexpected generator reading");
            }
            if (transferred != 64 || sink.electricityStored != transferred)
                throw new AssertionError("Expected 64 J, received " + sink.electricityStored + ", measured " + transferred);
            level.setBlockToAir(cable);
        }
        if (age == 240) {
            int produced = 0;
            for (int lane = 0; lane < 2; lane++) {
                ItemStack result = slots.inventory.get(5 + factory.tier.processes + lane);
                if (result.getItem() == Item.getItemFromBlock(Blocks.STONE)) produced += result.getCount();
            }
            if (produced != 2 || completed != produced || Measurements.read(Dial.FACTORY_LANES, factory).value().signum() != 0)
                throw new AssertionError("Wrong smelting totals, produced " + produced + ", measured " + completed);
            System.out.println("MACHINOMETRY_MEKANISM_1122_FACTORY_CABLE_PASS");
        }
    }

    private static Branches gas, power;

    private static final class Branches extends BranchSmoke<BlockPos> {
        private final WorldServer level;
        private final BlockPos origin;
        private final boolean electrical;

        Branches(WorldServer level, BlockPos origin, boolean electrical) {
            this.electrical = electrical;
            this.level = level;
            this.origin = origin;
        }

        @Override BlockPos at(int x, int y, int z) { return origin.add(x, y, z); }
        @Override Reading reading(BlockPos pos) { return ((ProbeBlockEntity) level.getTileEntity(pos)).reading(); }
        @Override Object network(BlockPos pos) {
            return ((TileEntityTransmitter<?, ?, ?>) level.getTileEntity(pos)).getTransmitter().getTransmitterNetwork();
        }

        @Override void transmitter(BlockPos pos) {
            level.setBlockState(pos, MekanismBlocks.Transmitter.getStateFromMeta(electrical ? 0 : 2));
        }
        @Override void receiver(BlockPos pos) {
            level.setBlockState(pos, (electrical ? MekanismBlocks.EnergyCube : MekanismBlocks.GasTank).getDefaultState());
        }
        @Override void remove(BlockPos pos) { level.setBlockToAir(pos); }
        @Override void meter(BlockPos pos) {
            level.setBlockState(pos, ForgeRegistries.BLOCKS.getValue(
                    new ResourceLocation(MekanismMeters.ID, electrical ? "cable_flow" : "chemical_flow")).getDefaultState());
        }
        @Override NetworkMount.Clamp clamp(BlockPos pos) {
            return level.getBlockState(pos).getActualState(level, pos).getValue(NetworkMount.CLAMP);
        }
        @Override long stored(BlockPos pos) {
            if (electrical) return java.math.BigDecimal.valueOf(((IStrictEnergyStorage) level.getTileEntity(pos)).getEnergy())
                    .longValueExact();
            return ((TileEntityGasTank) level.getTileEntity(pos)).gasTank.getStored();
        }
        @Override void supply(BlockPos pos, int amount) {
            if (electrical) {
                require(((EnergyNetwork) network(pos)).emit(amount, true) == 0, "Cable rejected input");
            } else {
                require(((GasNetwork) network(pos)).emit(new GasStack(MekanismFluids.Hydrogen, amount), true) == amount,
                        "Gas network rejected input");
            }
        }
    }

    @SubscribeEvent public static void tick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !Boolean.getBoolean("machinometry_mekanism.smoke") || passed) return;
        WorldServer level = FMLCommonHandler.instance().getMinecraftServerInstance().getWorld(0);
        if (level == null || level.playerEntities.isEmpty()) return;
        if (tank == null) tank = level.getSpawnPoint().add(3, 4, 0);
        BlockPos miner = tank.east(4);
        ++age;
        machineCases(level);
        evaporationWall(level);
        if (age == 1) {
            gas = new Branches(level, tank.north(9), false);
            power = new Branches(level, tank.north(13), true);
        }
        gas.tick(age);
        power.tick(age);
        if (age == 1) {
            // BlockStateMachine.MachineType.DIGITAL_MINER is machine block 1, metadata 4.
            level.setBlockState(miner, MekanismBlocks.MachineBlock.getStateFromMeta(4));
            ((mekanism.common.base.IBoundingBlock) level.getTileEntity(miner)).onPlace();
            level.setBlockState(miner.north(2), ForgeRegistries.BLOCKS.getValue(
                    new ResourceLocation(MekanismMeters.ID, "miner_remaining")).getDefaultState());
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
            ProbeBlockEntity targets = (ProbeBlockEntity) level.getTileEntity(miner.north(2));
            if (!targets.reading().available() || targets.reading().value().signum() != 0)
                throw new AssertionError("Idle miner should have zero targets");
            // Other multiblocks use the same shell class as the miner.
            mekanism.common.tile.TileEntityBoundingBlock other = new mekanism.common.tile.TileEntityBoundingBlock() {
                @Override public net.minecraft.tileentity.TileEntity getMainTile() { return tile; }
            };
            other.setWorld(level);
            if (Measurements.accepts(Dial.MINER_REMAINING, other))
                throw new AssertionError("Unrelated casing accepted as a miner");
            net.minecraft.tileentity.TileEntity casing = level.getTileEntity(miner.north());
            if (!Measurements.accepts(Dial.MINER_REMAINING, casing))
                throw new AssertionError("Miner casing rejected");
            ((mekanism.common.security.ISecurityTile) level.getTileEntity(miner)).getSecurity()
                    .setMode(mekanism.common.security.ISecurityTile.SecurityMode.PRIVATE);
            if (Measurements.accepts(Dial.MINER_REMAINING, casing)
                    || Measurements.read(Dial.MINER_REMAINING, casing).available())
                throw new AssertionError("Private miner exposed through its casing");
            level.setBlockToAir(miner);
            level.setBlockToAir(tank);
        } else if (age == 55) {
            if (((ProbeBlockEntity) level.getTileEntity(tank.north())).reading().available())
                throw new AssertionError("Stale gas amount");
            if (((ProbeBlockEntity) level.getTileEntity(miner.north(2))).reading().available())
                throw new AssertionError("Stale miner target count");
        } else if (age == 240) {
            System.out.println("MACHINOMETRY_MEKANISM_1122_TANK_PASS");
            passed = true;
        }
    }
}
