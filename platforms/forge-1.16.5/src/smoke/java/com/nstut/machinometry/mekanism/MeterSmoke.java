package com.nstut.machinometry.mekanism;

import com.nstut.machinometry.api.ProbeBlockEntity;
import com.nstut.machinometry.api.Reading;
import mekanism.common.tile.TileEntityEnergyCube;
import mekanism.common.tile.transmitter.TileEntityTransmitter;
import mekanism.common.content.network.EnergyNetwork;
import mekanism.api.math.FloatingLong;
import mekanism.common.content.network.BoxedChemicalNetwork;
import mekanism.api.Action;
import mekanism.api.inventory.AutomationType;
import mekanism.api.chemical.gas.GasStack;
import mekanism.common.command.builders.Builders;
import mekanism.common.config.MekanismConfig;
import mekanism.common.content.sps.SPSMultiblockData;
import mekanism.generators.common.registries.GeneratorsBuilders;
import mekanism.generators.common.registries.GeneratorsGases;
import mekanism.generators.common.content.fusion.FusionReactorMultiblockData;
import mekanism.generators.common.tile.fusion.TileEntityFusionReactorController;
import mekanism.common.inventory.slot.FactoryInputInventorySlot;
import mekanism.common.registries.MekanismGases;
import mekanism.common.tile.TileEntityChemicalTank;
import mekanism.common.tile.factory.TileEntityFactory;
import mekanism.common.tile.multiblock.TileEntitySPSCasing;
import mekanism.common.tile.multiblock.TileEntitySPSPort;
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

    private static final class SpsShell extends Builders.SPSBuilder {
        private long consumed;
        private long produced;

        void observe(ServerWorld level, BlockPos origin, int tick) {
            BlockPos port = origin.offset(3, 3, 6);
            BlockPos face = origin.offset(3, 3, 0);
            if (tick == 1) {
                build(level, origin);
                place(level, port, "mekanism:sps_port");
                place(level, port.north(), "mekanism:supercharged_coil");
                // Mekanism's builder uses structural glass in the middle of the wall.
                for (int y = -1; y <= 1; y++) place(level, face.offset(0, y, 0), "mekanism:sps_casing");
                place(level, face.east(), "mekanism:sps_casing");
                place(level, face.west(), "mekanism:sps_casing");
                place(level, face.east().north(), "machinometry_mekanism:sps_processing");
                place(level, face.west().north(), "machinometry_mekanism:antimatter_rate");
                place(level, face.north(), "machinometry_mekanism:chemical_consumption");
                place(level, face.above().north(), "machinometry_mekanism:chemical_production");
                place(level, face.below().north(), "machinometry_mekanism:antimatter_stock");
            }
            if (tick < 80 || (tick > 120 && tick != 170)) return;
            ProbeBlockEntity progress = (ProbeBlockEntity) level.getBlockEntity(face.east().north());
            ProbeBlockEntity perSecond = (ProbeBlockEntity) level.getBlockEntity(face.west().north());
            ProbeBlockEntity feed = (ProbeBlockEntity) level.getBlockEntity(face.north());
            ProbeBlockEntity rate = (ProbeBlockEntity) level.getBlockEntity(face.above().north());
            ProbeBlockEntity stock = (ProbeBlockEntity) level.getBlockEntity(face.below().north());
            if (tick == 170) {
                check(level.getBlockEntity(face) instanceof TileEntitySPSCasing
                        && !Measurements.accepts(Dial.ANTIMATTER_RATE, level.getBlockEntity(face)),
                        "Antimatter meter accepted an unformed SPS");
                check(!feed.reading().available() && !rate.reading().available() && !stock.reading().available()
                        && !progress.reading().available() && !perSecond.reading().available(),
                        "Broken SPS retained readings");
                System.out.println("MACHINOMETRY_MEKANISM_1165_SPS_PASS");
                return;
            }
            SPSMultiblockData data = ((TileEntitySPSCasing) level.getBlockEntity(face)).getMultiblock();
            check(data.isFormed(), "SPS did not form");
            check(feed.reading().available() && rate.reading().available() && stock.reading().available(),
                    "Missing SPS reading");
            int required = MekanismConfig.general.spsInputPerAntimatter.get();
            if (tick == 80) {
                check(Measurements.accepts(Dial.ANTIMATTER_RATE, level.getBlockEntity(face)),
                        "Antimatter meter rejected a formed SPS");
                TileEntitySPSPort coil = (TileEntitySPSPort) level.getBlockEntity(port);
                check(data.inputTank.insert(new GasStack(MekanismGases.POLONIUM, required), Action.EXECUTE,
                        AutomationType.EXTERNAL).isEmpty(), "SPS rejected polonium");
                check(data.canSupplyCoilEnergy(coil), "SPS coil is disconnected");
                data.supplyCoilEnergy(coil, MekanismConfig.general.spsEnergyPerInput.get().multiply(required));
                return;
            }
            if (tick == 90) {
                check(progress.reading().available() && progress.reading().value().signum() == 0, "Progress did not reset");
                check(perSecond.reading().available() && perSecond.reading().value().longValueExact() == 1, "Wrong antimatter rate");
            }
            consumed += feed.reading().value().longValueExact();
            produced += rate.reading().value().longValueExact();
            if (tick == 120) {
                check(perSecond.reading().available() && perSecond.reading().value().signum() == 0, "Stale antimatter rate");
                check(data.inputTank.isEmpty() && data.outputTank.getStored() == 1, "Incorrect SPS yield");
                check(consumed == required && produced == 1, "SPS recorded " + consumed + " in, " + produced + " out");
                check(feed.reading().value().signum() == 0 && rate.reading().value().signum() == 0
                        && stock.reading().value().longValueExact() == 1, "Idle SPS should retain only stock");
                level.setBlockAndUpdate(port, Blocks.AIR.defaultBlockState());
            }
        }
    }

    private static final class FusionShell extends GeneratorsBuilders.FusionReactorBuilder {
        private long produced;
        private long consumed;

        void observe(ServerWorld level, BlockPos start, int tick) {
            BlockPos face = start.offset(2, 2, 0);
            if (tick == 1) {
                build(level, start);
                place(level, face.north(), "machinometry_mekanism:chemical_production");
                place(level, face.above().north(), "machinometry_mekanism:chemical_consumption");
            }
            if (tick < 80 || tick > 100) return;
            TileEntityFusionReactorController controller = (TileEntityFusionReactorController)
                    level.getBlockEntity(start.offset(2, 4, 2));
            FusionReactorMultiblockData data = controller.getMultiblock();
            check(data.isFormed(), "Fusion reactor did not form");
            if (tick == 80) {
                data.setInjectionRate(8);
                data.deuteriumTank.setStack(GeneratorsGases.DEUTERIUM.getStack(5));
                data.tritiumTank.setStack(GeneratorsGases.TRITIUM.getStack(2));
                data.fuelTank.setStack(GeneratorsGases.FUSION_FUEL.getStack(3));
                data.setPlasmaTemp(200_000_000);
                data.setLastPlasmaTemp(200_000_000);
                data.setBurning(true);
            }
            ProbeBlockEntity feed = (ProbeBlockEntity) level.getBlockEntity(face.north());
            ProbeBlockEntity burn = (ProbeBlockEntity) level.getBlockEntity(face.above().north());
            check(feed.reading().available() && burn.reading().available(), "Missing D-T meters");
            produced += feed.reading().value().longValueExact();
            consumed += burn.reading().value().longValueExact();
            if (tick == 100) {
                check(produced == 4 && consumed == 7 && data.deuteriumTank.getStored() == 3
                        && data.tritiumTank.isEmpty() && data.fuelTank.isEmpty(), "Wrong fusion mass balance");
                check(feed.reading().value().signum() == 0 && burn.reading().value().signum() == 0,
                        "Starved fusion reactor retained a stale rate");
                System.out.println("MACHINOMETRY_MEKANISM_1165_FUSION_PASS");
            }
        }
    }

    private static final FusionShell FUSION = new FusionShell();
    private static final SpsShell SPS = new SpsShell();

    private static Branches gas, power;

    private static final class Branches extends BranchSmoke<BlockPos> {
        private final ServerWorld level;
        private final BlockPos origin;
        private final boolean electrical;

        Branches(ServerWorld level, BlockPos origin, boolean electrical) {
            this.electrical = electrical;
            this.level = level;
            this.origin = origin;
        }

        @Override BlockPos at(int x, int y, int z) { return origin.offset(x, y, z); }
        @Override Reading reading(BlockPos pos) { return ((ProbeBlockEntity) level.getBlockEntity(pos)).reading(); }
        @Override Object network(BlockPos pos) {
            return ((TileEntityTransmitter) level.getBlockEntity(pos)).getTransmitter().getTransmitterNetwork();
        }

        @Override void transmitter(BlockPos pos) {
            place(level, pos, electrical ? "mekanism:basic_universal_cable" : "mekanism:basic_pressurized_tube");
        }
        @Override void receiver(BlockPos pos) {
            place(level, pos, electrical ? "mekanism:basic_energy_cube" : "mekanism:basic_chemical_tank");
        }
        @Override void remove(BlockPos pos) { level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState()); }
        @Override void meter(BlockPos pos) {
            place(level, pos, electrical ? "machinometry_mekanism:cable_flow" : "machinometry_mekanism:chemical_flow");
        }
        @Override NetworkMount.Clamp clamp(BlockPos pos) { return level.getBlockState(pos).getValue(NetworkMount.CLAMP); }
        @Override long stored(BlockPos pos) {
            if (electrical) {
                TileEntityEnergyCube cube = (TileEntityEnergyCube) level.getBlockEntity(pos);
                return new java.math.BigDecimal(cube.getEnergyContainer().getEnergy().toString()).longValueExact();
            }
            return ((TileEntityChemicalTank) level.getBlockEntity(pos)).getGasTank().getStored();
        }
        @Override void supply(BlockPos pos, int amount) {
            if (electrical) {
                require(((EnergyNetwork) network(pos)).energyContainer.insert(FloatingLong.create(amount),
                        Action.EXECUTE, AutomationType.INTERNAL).isZero(), "Cable rejected input");
            } else {
                require(((BoxedChemicalNetwork) network(pos)).getGasTank().insert(new GasStack(MekanismGases.HYDROGEN, amount),
                        Action.EXECUTE, AutomationType.INTERNAL).isEmpty(), "Gas network rejected input");
            }
        }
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
        SPS.observe(level, tank.offset(-7, 0, 5), ++age);
        FUSION.observe(level, tank.offset(2, 0, 5), age);
        if (age == 1) {
            gas = new Branches(level, tank.north(9), false);
            power = new Branches(level, tank.north(13), true);
        }
        gas.tick(age);
        power.tick(age);
        if (age == 1) {
            place(level, miner, "mekanism:digital_miner");
            ((mekanism.common.tile.machine.TileEntityDigitalMiner) level.getBlockEntity(miner)).onPlace();
            place(level, miner.north(2), "machinometry_mekanism:miner_remaining");
            place(level, tank, "mekanism:basic_chemical_tank");
            place(level, tank.north(), "machinometry_mekanism:chemical_tank");
            BlockPos port = machine.north(3);
            place(level, port, "mekanism:qio_importer");
            mekanism.common.tile.base.TileEntityMekanism holder =
                    (mekanism.common.tile.base.TileEntityMekanism) level.getBlockEntity(port);
            mekanism.common.content.qio.QIOFrequency frequency = new mekanism.common.content.qio.QIOFrequency(
                    "reload", level.players().get(0).getUUID());
            frequency.setPublic(true);
            holder.getFrequencyComponent().setFrequency(mekanism.common.lib.frequency.FrequencyType.QIO, frequency);
            // A freshly deserialized frequency is a placeholder until the holder ticks.
            frequency.setValid(false);
            for (Dial dial : new Dial[]{Dial.QIO_STORAGE, Dial.QIO_TYPES}) {
                check(!Measurements.accepts(dial, holder) && !Measurements.read(dial, holder).available(),
                        "Unvalidated QIO frequency exposed by " + dial);
            }
            frequency.setValid(true);
            check(Measurements.accepts(Dial.QIO_STORAGE, holder), "Valid public QIO rejected");
            frequency.setPublic(false);
            check(!Measurements.accepts(Dial.QIO_STORAGE, holder), "Private QIO accepted");
            frequency.setPublic(true);
            holder.getFrequencyComponent().unsetFrequency(mekanism.common.lib.frequency.FrequencyType.QIO);
            level.setBlockAndUpdate(port, Blocks.AIR.defaultBlockState());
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
            factory.getSecurity().setMode(mekanism.common.lib.security.SecurityMode.PRIVATE);
            check(!Measurements.accepts(Dial.FACTORY_CYCLES, factory)
                    && !Measurements.accepts(Dial.FACTORY_LANES, factory), "Private factory accepted");
            factory.getSecurity().setMode(mekanism.common.lib.security.SecurityMode.PUBLIC);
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
