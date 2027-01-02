package com.nstut.machinometry.mekanism;

import com.nstut.machinometry.api.History;
import com.nstut.machinometry.api.Reading;
import com.nstut.machinometry.api.NetworkSamples;
import mekanism.common.content.network.EnergyNetwork;
import mekanism.common.content.qio.QIOFrequency;
import com.nstut.machinometry.mekanism.mixin.CableTransfer;
import com.nstut.machinometry.mekanism.mixin.FactoryActivity;
import mekanism.api.security.SecurityMode;
import mekanism.common.content.boiler.BoilerMultiblockData;
import mekanism.common.content.evaporation.EvaporationMultiblockData;
import mekanism.common.content.matrix.MatrixMultiblockData;
import mekanism.common.content.qio.IQIOFrequencyHolder;
import mekanism.common.content.sps.SPSMultiblockData;
import mekanism.common.lib.multiblock.IMultiblock;
import mekanism.common.tile.base.TileEntityMekanism;
import mekanism.common.tile.factory.TileEntityFactory;
import mekanism.common.tile.machine.TileEntityAntiprotonicNucleosynthesizer;
import mekanism.common.tile.machine.TileEntityChemicalInfuser;
import mekanism.common.tile.machine.TileEntityChemicalWasher;
import mekanism.common.tile.machine.TileEntityElectrolyticSeparator;
import mekanism.common.tile.machine.TileEntityIsotopicCentrifuge;
import mekanism.common.tile.machine.TileEntityPigmentMixer;
import mekanism.common.tile.machine.TileEntityResistiveHeater;
import mekanism.common.tile.machine.TileEntityRotaryCondensentrator;
import mekanism.common.tile.machine.TileEntityDigitalMiner;
import mekanism.common.tile.transmitter.TileEntityPressurizedTube;
import mekanism.common.tile.transmitter.TileEntityUniversalCable;
import mekanism.common.util.UnitDisplayUtils.EnergyUnit;
import net.minecraft.world.level.block.entity.BlockEntity;

import static com.nstut.machinometry.api.Reading.of;
import static com.nstut.machinometry.api.Reading.unavailable;

final class Measurements {
    private Measurements() {}

    private record Cable(Reading sent, Reading buffer) {}
    private record Storage(Reading items, Reading types) {}

    private static final NetworkSamples<EnergyNetwork, Cable> CABLE = new NetworkSamples<>(1, network ->
            new Cable(of(((CableTransfer) network).machinometry$sent()),
                    of(network.energyContainer.getEnergy(), network.energyContainer.getMaxEnergy())));
    private static final NetworkSamples<QIOFrequency, Storage> QIO = new NetworkSamples<>(1, frequency ->
            new Storage(of(frequency.getTotalItemCount(), frequency.getTotalItemCountCapacity()),
                    of(frequency.getTotalItemTypes(false), frequency.getTotalItemTypeCapacity())));

    private static boolean publicFrequency(QIOFrequency frequency) {
        return frequency != null && frequency.isValid() && !frequency.isRemoved()
                && frequency.getSecurity() == SecurityMode.PUBLIC;
    }

    // Network subscriptions and rolling totals must not be started by the target preview.
    static boolean accepts(Dial dial, BlockEntity target) {
        if (target == null || target.isRemoved() || target.getLevel() == null) return false;
        if (dial == Dial.CHEMICAL_FLOW) return target instanceof TileEntityPressurizedTube;
        if (dial == Dial.CABLE_BUFFER || dial == Dial.CABLE_FLOW) return target instanceof TileEntityUniversalCable;
        if (dial == Dial.QIO_STORAGE || dial == Dial.QIO_TYPES) {
            if (!(target instanceof IQIOFrequencyHolder) || !(target instanceof TileEntityMekanism)) return false;
            TileEntityMekanism tile = (TileEntityMekanism) target;
            return Platform.canReport(tile)
                    && publicFrequency(((IQIOFrequencyHolder) target).getQIOFrequency());
        }
        if (dial == Dial.FACTORY_LANES || dial == Dial.FACTORY_CYCLES) {
            if (!(target instanceof TileEntityFactory<?>)) return false;
            TileEntityMekanism tile = (TileEntityMekanism) target;
            return Platform.canReport(tile);
        }
        if (dial == Dial.ANTIMATTER_RATE) {
            // Unformed casings also have SPS data. A formed SPS can link while its rate warms up.
            if (!(target instanceof IMultiblock<?>) || !(target instanceof TileEntityMekanism)) return false;
            var data = ((IMultiblock<?>) target).getMultiblock();
            return data instanceof SPSMultiblockData && data.isFormed() && Platform.canReport((TileEntityMekanism) target);
        }
        if (target instanceof TileEntityUniversalCable) return false;
        // Remaining machine-local views share the sampler's security and formation checks.
        return read(dial, target).available();
    }

    static Reading read(Dial dial, BlockEntity target) {
        return read(dial, target, null);
    }

    static Reading read(Dial dial, BlockEntity target, History history) {
        if (target == null || target.isRemoved() || target.getLevel() == null) return unavailable();
        // The miner occupies 3 x 2 x 3 blocks. Resolve a casing before checking controller security.
        if (dial == Dial.MINER_REMAINING && target instanceof mekanism.common.tile.TileEntityBoundingBlock shell) {
            target = Platform.controller(shell);
            if (!(target instanceof TileEntityDigitalMiner) || target.isRemoved()) return unavailable();
        }
        long tick = target.getLevel().getGameTime();
        if (target instanceof TileEntityPressurizedTube tube && dial == Dial.CHEMICAL_FLOW) {
            var transmitter = tube.getTransmitter();
            if (!transmitter.hasTransmitterNetwork()) return unavailable();
            var network = transmitter.getTransmitterNetwork();
            if (history != null) history.trackNetwork(network);
            return Platform.FLOW.read(network, tick);
        }
        if (target instanceof TileEntityUniversalCable cable) {
            var transmitter = cable.getTransmitter();
            if (!transmitter.hasTransmitterNetwork()) return unavailable();
            var network = transmitter.getTransmitterNetwork();
            if (history != null) history.trackNetwork(network);
            var cableState = CABLE.read(network, tick);
            return switch (dial) {
                case CABLE_FLOW -> cableState.sent();
                case CABLE_BUFFER -> cableState.buffer();
                default -> unavailable();
            };
        }
        if (!(target instanceof TileEntityMekanism tile) || !Platform.canReport(tile)) return unavailable();
        if (dial == Dial.FACTORY_POWER) {
            if (tile instanceof TileEntityAntiprotonicNucleosynthesizer) return of(((TileEntityAntiprotonicNucleosynthesizer) tile).getEnergyUsed());
            if (tile instanceof TileEntityChemicalInfuser) return of(((TileEntityChemicalInfuser) tile).getEnergyUsed());
            if (tile instanceof TileEntityChemicalWasher) return of(((TileEntityChemicalWasher) tile).getEnergyUsed());
            if (tile instanceof TileEntityElectrolyticSeparator) return of(((TileEntityElectrolyticSeparator) tile).getEnergyUsed());
            if (tile instanceof TileEntityIsotopicCentrifuge) return of(((TileEntityIsotopicCentrifuge) tile).getEnergyUsed());
            if (tile instanceof TileEntityPigmentMixer) return of(((TileEntityPigmentMixer) tile).getEnergyUsed());
            if (tile instanceof TileEntityResistiveHeater) return of(((TileEntityResistiveHeater) tile).getEnergyUsed());
            if (tile instanceof TileEntityRotaryCondensentrator) return of(((TileEntityRotaryCondensentrator) tile).getEnergyUsed());
        }
        if (dial == Dial.MACHINE_ACTIVITY && tile.isActivatable()) return of(tile.getActive() ? 1 : 0);
        if (dial == Dial.GENERATOR_OUTPUT && MekanismMeters.generators) return Generators.output(tile);
        if (tile instanceof IMultiblock<?> casing) {
            var multiblock = casing.getMultiblock();
            if (!multiblock.isFormed()) return unavailable();
            if (multiblock instanceof MatrixMultiblockData matrix) {
                return switch (dial) {
                    case MATRIX_CAPACITY -> of(matrix.getEnergy(), matrix.getStorageCap());
                    case MATRIX_INPUT -> of(matrix.getLastInput(), matrix.getTransferCap());
                    case MATRIX_OUTPUT -> of(matrix.getLastOutput(), matrix.getTransferCap());
                    case MATRIX_OUTPUT_FE -> EnergyUnit.FORGE_ENERGY.isEnabled()
                            ? of(EnergyUnit.FORGE_ENERGY.convertTo(matrix.getLastOutput()),
                                 EnergyUnit.FORGE_ENERGY.convertTo(matrix.getTransferCap())) : unavailable();
                    default -> unavailable();
                };
            }
            if (multiblock instanceof BoilerMultiblockData boiler) {
                return switch (dial) {
                    case BOILER_TEMPERATURE -> of(boiler.heatCapacitor.getTemperature());
                    case BOILER_RATE -> of(boiler.lastBoilRate);
                    default -> unavailable();
                };
            }
            if (multiblock instanceof SPSMultiblockData sps) {
                return switch (dial) {
                    case SPS_PROCESSING -> of(sps.getScaledProgress() * 100);
                    case ANTIMATTER_RATE -> ((ChemicalTotals.Source) sps).machinometry$totals().outputPerSecond(tick);
                    case CHEMICAL_CONSUMPTION -> of(((ChemicalTotals.Source) sps).machinometry$totals().consumed());
                    case CHEMICAL_PRODUCTION -> of(((ChemicalTotals.Source) sps).machinometry$totals().produced());
                    case ANTIMATTER_STOCK -> of(sps.outputTank.getStored(), sps.outputTank.getCapacity());
                    default -> unavailable();
                };
            }
            if (multiblock instanceof EvaporationMultiblockData tower && dial == Dial.EVAPORATION_RATE) {
                return of(tower.lastGain);
            }
            return MekanismMeters.generators ? Generators.multiblock(dial, multiblock) : unavailable();
        }
        if (tile instanceof IQIOFrequencyHolder holder) {
            var frequency = holder.getQIOFrequency();
            if (!publicFrequency(frequency)) return unavailable();
            // The same holder can change networks between samples without changing capacity.
            if (history != null) history.trackNetwork(frequency);
            return switch (dial) {
                case QIO_STORAGE -> QIO.read(frequency, tick).items();
                case QIO_TYPES -> QIO.read(frequency, tick).types();
                default -> unavailable();
            };
        }
        if (tile instanceof TileEntityDigitalMiner miner && dial == Dial.MINER_REMAINING) {
            return of(miner.getToMine());
        }
        if (tile instanceof TileEntityFactory<?> factory) {
            if (dial == Dial.FACTORY_POWER) return of(factory.getLastUsage());
            if (dial == Dial.FACTORY_LANES || dial == Dial.FACTORY_CYCLES) {
                return Counters.lanes(((FactoryActivity) factory).machinometry$activeLanes(),
                        factory.progress, factory.getTicksRequired(), dial == Dial.FACTORY_CYCLES);
            }
        }
        return Platform.chemicals(dial, tile);
    }
}
