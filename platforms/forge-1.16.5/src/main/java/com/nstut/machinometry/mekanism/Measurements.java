package com.nstut.machinometry.mekanism;

import com.nstut.machinometry.api.NetworkSamples;
import com.nstut.machinometry.api.History;
import com.nstut.machinometry.api.Reading;
import mekanism.api.chemical.IChemicalTank;
import mekanism.api.chemical.gas.attribute.GasAttributes.Radiation;
import mekanism.api.chemical.merged.MergedChemicalTank;
import mekanism.common.content.boiler.BoilerMultiblockData;
import mekanism.common.content.evaporation.EvaporationMultiblockData;
import mekanism.common.content.matrix.MatrixMultiblockData;
import mekanism.common.content.network.BoxedChemicalNetwork;
import mekanism.common.content.network.EnergyNetwork;
import mekanism.common.content.qio.*;
import mekanism.common.content.sps.SPSMultiblockData;
import mekanism.common.integration.energy.EnergyCompatUtils.EnergyType;
import mekanism.common.lib.multiblock.*;
import mekanism.common.lib.security.SecurityMode;
import mekanism.common.tier.ChemicalTankTier;
import mekanism.common.tile.TileEntityChemicalTank;
import mekanism.common.tile.TileEntityBoundingBlock;
import mekanism.common.tile.machine.TileEntityDigitalMiner;
import mekanism.common.tile.base.TileEntityMekanism;
import mekanism.common.tile.factory.TileEntityFactory;
import mekanism.common.tile.machine.TileEntityAntiprotonicNucleosynthesizer;
import mekanism.common.tile.machine.TileEntityChemicalInfuser;
import mekanism.common.tile.machine.TileEntityChemicalWasher;
import mekanism.common.tile.machine.TileEntityElectrolyticSeparator;
import mekanism.common.tile.machine.TileEntityIsotopicCentrifuge;
import mekanism.common.tile.machine.TileEntityPigmentMixer;
import mekanism.common.tile.machine.TileEntityRotaryCondensentrator;
import mekanism.common.tile.transmitter.*;
import mekanism.common.util.SecurityUtils;
import net.minecraft.tileentity.TileEntity;
import net.minecraftforge.api.distmarker.Dist;
import static com.nstut.machinometry.api.Reading.*;

final class Measurements {
    private static final NetworkSamples<BoxedChemicalNetwork, Reading> FLOW =
            new NetworkSamples<>(1, n -> of(n.getPrevTransferAmount()));
    private static final NetworkSamples<EnergyNetwork, Reading> BUFFER =
            new NetworkSamples<>(1, n -> of(n.getBuffer(), n.getCapacityAsFloatingLong()));
    private static final NetworkSamples<QIOFrequency, Reading> STOCK =
            new NetworkSamples<>(1, q -> of(q.getTotalItemCount(), q.getTotalItemCountCapacity()));
    private static final NetworkSamples<QIOFrequency, Reading> TYPES =
            new NetworkSamples<>(1, q -> of(q.getTotalItemTypes(false), q.getTotalItemTypeCapacity()));

    private static final NetworkSamples<EnergyNetwork, Reading> EMISSION =
            new NetworkSamples<>(1, LegacySnapshots::emission);
    private static final NetworkSamples<TileEntityFactory<?>, Reading> LANES =
            new NetworkSamples<>(1, factory -> LegacySnapshots.factory(factory, false));
    private static final NetworkSamples<TileEntityFactory<?>, Reading> CYCLES =
            new NetworkSamples<>(1, factory -> LegacySnapshots.factory(factory, true));

    private static boolean publicFrequency(QIOFrequency frequency) {
        return frequency != null && frequency.isValid() && frequency.isPublic();
    }

    // Network subscriptions and rolling totals must not be started by the target preview.
    static boolean accepts(Dial dial, TileEntity target) {
        if (target == null || target.isRemoved() || target.getLevel() == null) return false;
        if (dial == Dial.CHEMICAL_FLOW) return target instanceof TileEntityPressurizedTube;
        if (dial == Dial.CABLE_BUFFER || dial == Dial.CABLE_FLOW) return target instanceof TileEntityUniversalCable;
        if (dial == Dial.QIO_STORAGE || dial == Dial.QIO_TYPES) {
            if (!(target instanceof IQIOFrequencyHolder) || !(target instanceof TileEntityMekanism)) return false;
            TileEntityMekanism tile = (TileEntityMekanism) target;
            return SecurityUtils.getSecurity(tile, Dist.DEDICATED_SERVER) == SecurityMode.PUBLIC
                    && publicFrequency(((IQIOFrequencyHolder) target).getQIOFrequency());
        }
        if (dial == Dial.FACTORY_LANES || dial == Dial.FACTORY_CYCLES) {
            if (!(target instanceof TileEntityFactory<?>)) return false;
            TileEntityMekanism tile = (TileEntityMekanism) target;
            return SecurityUtils.getSecurity(tile, Dist.DEDICATED_SERVER) == SecurityMode.PUBLIC;
        }
        if (dial == Dial.ANTIMATTER_RATE) {
            // Unformed casings also have SPS data. A formed SPS can link while its rate warms up.
            if (!(target instanceof IMultiblock<?>) || !(target instanceof TileEntityMekanism)) return false;
            MultiblockData data = ((IMultiblock<?>) target).getMultiblock();
            return data instanceof SPSMultiblockData && data.isFormed()
                    && SecurityUtils.getSecurity((TileEntityMekanism) target, Dist.DEDICATED_SERVER) == SecurityMode.PUBLIC;
        }
        if (target instanceof TileEntityUniversalCable) return false;
        // Remaining machine-local views share the sampler's security and formation checks.
        return read(dial, target).available();
    }

    static Reading read(Dial dial, TileEntity target) {
        return read(dial, target, null);
    }

    static Reading read(Dial dial, TileEntity target, History history) {
        if (target == null || target.isRemoved() || target.getLevel() == null) return unavailable();
        // Resolve the outer miner casing before checking the controller's security.
        if (dial == Dial.MINER_REMAINING && target instanceof TileEntityBoundingBlock) {
            target = ((TileEntityBoundingBlock) target).getMainTile();
            if (!(target instanceof TileEntityDigitalMiner) || target.isRemoved()) return unavailable();
        }
        long tick = target.getLevel().getGameTime();
        if (dial == Dial.CHEMICAL_FLOW && target instanceof TileEntityPressurizedTube) {
            TileEntityPressurizedTube tube = (TileEntityPressurizedTube) target;
            if (!tube.getTransmitter().hasTransmitterNetwork()) return unavailable();
            BoxedChemicalNetwork network = tube.getTransmitter().getTransmitterNetwork();
            if (history != null) history.trackNetwork(network);
            return FLOW.read(network, tick);
        }
        if ((dial == Dial.CABLE_BUFFER || dial == Dial.CABLE_FLOW) && target instanceof TileEntityUniversalCable) {
            TileEntityUniversalCable cable = (TileEntityUniversalCable) target;
            if (!cable.getTransmitter().hasTransmitterNetwork()) return unavailable();
            EnergyNetwork network = cable.getTransmitter().getTransmitterNetwork();
            if (history != null) history.trackNetwork(network);
            return (dial == Dial.CABLE_FLOW ? EMISSION : BUFFER).read(network, tick);
        }
        if (!(target instanceof TileEntityMekanism)) return unavailable();
        TileEntityMekanism tile = (TileEntityMekanism) target;
        if (SecurityUtils.getSecurity(tile, Dist.DEDICATED_SERVER) != SecurityMode.PUBLIC) return unavailable();
        if (dial == Dial.FACTORY_POWER) {
            if (tile instanceof TileEntityAntiprotonicNucleosynthesizer) return of(((TileEntityAntiprotonicNucleosynthesizer) tile).getEnergyUsed());
            if (tile instanceof TileEntityChemicalInfuser) return of(((TileEntityChemicalInfuser) tile).getEnergyUsed());
            if (tile instanceof TileEntityChemicalWasher) return of(((TileEntityChemicalWasher) tile).getEnergyUsed());
            if (tile instanceof TileEntityElectrolyticSeparator) return of(((TileEntityElectrolyticSeparator) tile).getEnergyUsed());
            if (tile instanceof TileEntityIsotopicCentrifuge) return of(((TileEntityIsotopicCentrifuge) tile).getEnergyUsed());
            if (tile instanceof TileEntityPigmentMixer) return of(((TileEntityPigmentMixer) tile).getEnergyUsed());
            if (tile instanceof TileEntityRotaryCondensentrator) return of(((TileEntityRotaryCondensentrator) tile).getEnergyUsed());
        }
        if (dial == Dial.MACHINE_ACTIVITY && tile.isActivatable()) return of(tile.getActive() ? 1 : 0);
        if (dial == Dial.GENERATOR_OUTPUT && MekanismMeters.generators) return Generators.output(tile);
        if (tile instanceof IMultiblock<?>) {
            MultiblockData data = ((IMultiblock<?>) tile).getMultiblock();
            return data.isFormed() ? formed(dial, data, tick) : unavailable();
        }
        if (dial == Dial.MINER_REMAINING && tile instanceof TileEntityDigitalMiner)
            return of(((TileEntityDigitalMiner) tile).getToMine());
        if (dial == Dial.FACTORY_CYCLES && tile instanceof TileEntityFactory<?>)
            return CYCLES.read((TileEntityFactory<?>) tile, tick);
        if (dial == Dial.FACTORY_LANES && tile instanceof TileEntityFactory<?>)
            return LANES.read((TileEntityFactory<?>) tile, tick);
        if (tile instanceof TileEntityFactory<?> && dial == Dial.FACTORY_POWER)
            return of(((TileEntityFactory<?>) tile).getLastUsage());
        if (tile instanceof IQIOFrequencyHolder) {
            QIOFrequency qio = ((IQIOFrequencyHolder) tile).getQIOFrequency();
            if (!publicFrequency(qio)) return unavailable();
            // The same holder can change networks between samples without changing capacity.
            if (history != null) history.trackNetwork(qio);
            if (dial == Dial.QIO_STORAGE) return STOCK.read(qio, tick);
            if (dial == Dial.QIO_TYPES) return TYPES.read(qio, tick);
        }
        if (tile instanceof TileEntityChemicalTank) {
            TileEntityChemicalTank tank = (TileEntityChemicalTank) tile;
            if (tank.getTier() == ChemicalTankTier.CREATIVE) return unavailable();
            if (dial == Dial.CHEMICAL_TANK) {
                MergedChemicalTank merged = tank.getChemicalTank();
                MergedChemicalTank.Current current = merged.getCurrent();
                IChemicalTank<?, ?> active = current == MergedChemicalTank.Current.EMPTY
                        ? tank.getGasTank() : merged.getTankFromCurrent(current);
                return of(active.getStored(), active.getCapacity());
            }
        }
        Iterable<? extends IChemicalTank<?, ?>> tanks;
        switch (dial) {
            case GAS_TANK:
            case RADIOACTIVE_CONTENT: tanks = tile.getGasTanks(null); break;
            case INFUSION_TANK: tanks = tile.getInfusionTanks(null); break;
            case PIGMENT_TANK: tanks = tile.getPigmentTanks(null); break;
            case SLURRY_TANK: tanks = tile.getSlurryTanks(null); break;
            default: return unavailable();
        }
        Counters.Tanks total = new Counters.Tanks();
        for (IChemicalTank<?, ?> tank : tanks) {
            boolean include = dial != Dial.RADIOACTIVE_CONTENT || tank.getStack().has(Radiation.class);
            total.add(include ? tank.getStored() : 0, tank.getCapacity());
        }
        return total.reading();
    }

    private static Reading formed(Dial dial, MultiblockData data, long tick) {
        if (data instanceof MatrixMultiblockData) {
            MatrixMultiblockData matrix = (MatrixMultiblockData) data;
            switch (dial) {
                case MATRIX_CAPACITY: return of(matrix.getEnergy(), matrix.getStorageCap());
                case MATRIX_INPUT: return of(matrix.getLastInput(), matrix.getTransferCap());
                case MATRIX_OUTPUT: return of(matrix.getLastOutput(), matrix.getTransferCap());
                case MATRIX_OUTPUT_FE:
                    if (mekanism.common.config.MekanismConfig.general.blacklistForge.get()) return unavailable();
                    return of(EnergyType.FORGE.convertToAsFloatingLong(matrix.getLastOutput()),
                        EnergyType.FORGE.convertToAsFloatingLong(matrix.getTransferCap()));
                default: return unavailable();
            }
        }
        if (data instanceof BoilerMultiblockData) {
            BoilerMultiblockData boiler = (BoilerMultiblockData) data;
            if (dial == Dial.BOILER_TEMPERATURE) return of(boiler.heatCapacitor.getTemperature());
            if (dial == Dial.BOILER_RATE) return of(boiler.lastBoilRate);
        }
        if (data instanceof EvaporationMultiblockData && dial == Dial.EVAPORATION_RATE)
            return of(((EvaporationMultiblockData) data).lastGain);
        if (data instanceof SPSMultiblockData) {
            SPSMultiblockData sps = (SPSMultiblockData) data;
            if (dial == Dial.SPS_PROCESSING) return of(sps.getScaledProgress() * 100);
            if (dial == Dial.ANTIMATTER_STOCK) return of(sps.outputTank.getStored(), sps.outputTank.getCapacity());
            if (!(sps instanceof ChemicalTotals.Source)) return unavailable();
            ChemicalTotals totals = ((ChemicalTotals.Source) sps).machinometry$totals();
            if (dial == Dial.ANTIMATTER_RATE) return totals.outputPerSecond(tick);
            if (dial == Dial.CHEMICAL_CONSUMPTION) return of(totals.consumed());
            if (dial == Dial.CHEMICAL_PRODUCTION) return of(totals.produced());
        }
        return MekanismMeters.generators ? Generators.formed(dial, data) : unavailable();
    }
}
