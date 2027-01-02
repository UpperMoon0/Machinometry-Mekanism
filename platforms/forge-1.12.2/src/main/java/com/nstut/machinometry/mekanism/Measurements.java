package com.nstut.machinometry.mekanism;

import com.nstut.machinometry.api.History;
import com.nstut.machinometry.api.NetworkSamples;
import com.nstut.machinometry.api.Reading;
import mekanism.common.base.IActiveState;
import mekanism.common.content.miner.ThreadMinerSearch;
import mekanism.common.security.ISecurityTile;
import mekanism.common.tier.GasTankTier;
import mekanism.common.tile.*;
import mekanism.common.tile.transmitter.TileEntityPressurizedTube;
import mekanism.common.tile.transmitter.TileEntityTransmitter;
import mekanism.common.transmitters.grid.EnergyNetwork;
import mekanism.common.transmitters.grid.GasNetwork;
import mekanism.common.util.SecurityUtils;
import mekanism.common.util.UnitDisplayUtils.TemperatureUnit;
import net.minecraft.tileentity.TileEntity;
import net.minecraftforge.fml.relauncher.Side;
import static com.nstut.machinometry.api.Reading.*;

final class Measurements {
    private static final NetworkSamples<GasNetwork, Reading> GAS =
            new NetworkSamples<>(1, n -> of(n.prevTransferAmount));
    private static final NetworkSamples<EnergyNetwork, Reading> FLOW =
            new NetworkSamples<>(1, CableTransfer::read);
    // EnergyNetwork.getPower() reports the previous buffer times 20, not committed flow.
    private static final NetworkSamples<EnergyNetwork, Reading> BUFFER =
            new NetworkSamples<>(1, n -> of(n.getBuffer().amount, n.getCapacityAsDouble()));

    // Match the miner's GUI. Count the completed search bitsets at most once per sample window.
    private static final NetworkSamples<TileEntityDigitalMiner, Reading> MINER =
            new NetworkSamples<>(10, miner -> {
                ThreadMinerSearch search = miner.searcher;
                // FINISHED can become visible before the search thread publishes its map.
                boolean searching = search.isAlive() || search.state == ThreadMinerSearch.State.SEARCHING;
                return MinerTargets.count(searching, search.found, miner.oresToMine.values());
            });

    // Network subscriptions and rolling totals must not be started by the target preview.
    static boolean accepts(Dial dial, TileEntity target) {
        if (dial == Dial.CHEMICAL_FLOW) return target instanceof TileEntityPressurizedTube;
        if (dial == Dial.CABLE_BUFFER || dial == Dial.CABLE_FLOW) {
            if (!(target instanceof TileEntityTransmitter<?, ?, ?>)) return false;
            TileEntityTransmitter<?, ?, ?> cable = (TileEntityTransmitter<?, ?, ?>) target;
            if (!cable.getTransmitter().hasTransmitterNetwork()) return false;
            Object network = cable.getTransmitter().getTransmitterNetwork();
            return network instanceof EnergyNetwork;
        }
        if (dial == Dial.MINER_REMAINING) return publicMiner(target) != null;
        // Remaining machine-local views share the sampler's security and formation checks.
        return read(dial, target).available();
    }

    private static TileEntityDigitalMiner publicMiner(TileEntity tile) {
        if (tile == null || tile.isInvalid() || tile.getWorld() == null) return null;
        // Other machines use the same bounding block. getMainTile checks chunk residency.
        if (tile instanceof TileEntityBoundingBlock) tile = ((TileEntityBoundingBlock) tile).getMainTile();
        if (!(tile instanceof TileEntityDigitalMiner) || tile.isInvalid() || tile.getWorld() == null) return null;
        return SecurityUtils.getSecurity((ISecurityTile) tile, Side.SERVER) == ISecurityTile.SecurityMode.PUBLIC
                ? (TileEntityDigitalMiner) tile : null;
    }

    static Reading read(Dial dial, TileEntity tile) {
        return read(dial, tile, null);
    }

    static Reading read(Dial dial, TileEntity tile, History history) {
        if (tile == null || tile.isInvalid() || tile.getWorld() == null) return unavailable();
        if (dial == Dial.MINER_REMAINING) {
            TileEntityDigitalMiner miner = publicMiner(tile);
            return miner == null ? unavailable() : MINER.read(miner, tile.getWorld().getTotalWorldTime());
        }
        // Legacy towers keep a Coord4D on each wall. Never dereference it before
        // checking residency. A rebuilt controller may have dropped this member.
        if (dial == Dial.EVAPORATION_RATE && tile instanceof TileEntityThermalEvaporationBlock
                && !(tile instanceof TileEntityThermalEvaporationController)) {
            TileEntityThermalEvaporationBlock wall = (TileEntityThermalEvaporationBlock) tile;
            if (wall.master == null || wall.master.dimensionId != wall.getWorld().provider.getDimension()
                    || !wall.getWorld().isBlockLoaded(wall.master.getPos())) return unavailable();
            TileEntityThermalEvaporationController tower = wall.getController();
            if (tower == null || tower.isInvalid() || !tower.structured
                    || !tower.tankParts.contains(mekanism.api.Coord4D.get(wall))) return unavailable();
            tile = tower;
        }
        if (tile instanceof ISecurityTile && SecurityUtils.getSecurity((ISecurityTile) tile, Side.SERVER)
                != ISecurityTile.SecurityMode.PUBLIC) return unavailable();
        long tick = tile.getWorld().getTotalWorldTime();
        if (dial == Dial.CHEMICAL_FLOW && tile instanceof TileEntityPressurizedTube) {
            TileEntityPressurizedTube tube = (TileEntityPressurizedTube) tile;
            if (!tube.getTransmitter().hasTransmitterNetwork()) return unavailable();
            GasNetwork network = tube.getTransmitter().getTransmitterNetwork();
            if (history != null) history.trackNetwork(network);
            return GAS.read(network, tick);
        }
        if ((dial == Dial.CABLE_BUFFER || dial == Dial.CABLE_FLOW) && tile instanceof TileEntityTransmitter<?, ?, ?>) {
            // The concrete cable implements optional RF interfaces. Only resolve its network.
            TileEntityTransmitter<?, ?, ?> cable = (TileEntityTransmitter<?, ?, ?>) tile;
            if (!cable.getTransmitter().hasTransmitterNetwork()) return unavailable();
            Object network = cable.getTransmitter().getTransmitterNetwork();
            if (!(network instanceof EnergyNetwork)) return unavailable();
            if (history != null) history.trackNetwork(network);
            return (dial == Dial.CABLE_FLOW ? FLOW : BUFFER).read((EnergyNetwork) network, tick);
        }
        if (dial == Dial.GAS_TANK && tile instanceof TileEntityGasTank) {
            TileEntityGasTank gas = (TileEntityGasTank) tile;
            if (gas.tier == GasTankTier.CREATIVE) return unavailable();
            return of(gas.gasTank.getStored(), gas.gasTank.getMaxGas());
        }
        if (dial == Dial.INFUSION_TANK && tile instanceof TileEntityMetallurgicInfuser) {
            TileEntityMetallurgicInfuser infuser = (TileEntityMetallurgicInfuser) tile;
            return of(infuser.infuseStored.getAmount(), infuser.MAX_INFUSE);
        }
        if (dial == Dial.FACTORY_LANES || dial == Dial.FACTORY_CYCLES) {
            if (!(tile instanceof TileEntityFactory) || !(tile instanceof FactoryCounts)) return unavailable();
            FactoryCounts counts = (FactoryCounts) tile;
            int value = dial == Dial.FACTORY_LANES ? counts.machinometry$lanes() : counts.machinometry$cycles();
            return of(value, ((TileEntityFactory) tile).progress.length);
        }
        if (dial == Dial.FACTORY_POWER && tile instanceof TileEntityFactory)
            return of(((TileEntityFactory) tile).lastUsage);
        if (dial == Dial.MACHINE_ACTIVITY && tile instanceof IActiveState)
            return of(((IActiveState) tile).getActive() ? 1 : 0);
        if (tile instanceof TileEntityInductionCasing) {
            TileEntityInductionCasing matrix = (TileEntityInductionCasing) tile;
            if (matrix.structure == null) return unavailable();
            switch (dial) {
                case MATRIX_CAPACITY: return of(matrix.getEnergy(), matrix.getMaxEnergy());
                case MATRIX_INPUT: return of(matrix.getLastInput(), matrix.getTransferCap());
                case MATRIX_OUTPUT_FE:
                    if (mekanism.common.config.MekanismConfig.current().general.blacklistForge.val()) return unavailable();
                    return MatrixConversion.toForge(matrix.getLastOutput(), matrix.getTransferCap(),
                            mekanism.common.config.MekanismConfig.current().general.TO_FORGE.val());
                case MATRIX_OUTPUT: return of(matrix.getLastOutput(), matrix.getTransferCap());
                default: return unavailable();
            }
        }
        if (tile instanceof TileEntityBoilerCasing) {
            TileEntityBoilerCasing boiler = (TileEntityBoilerCasing) tile;
            if (boiler.structure == null) return unavailable();
            if (dial == Dial.BOILER_RATE) return of(boiler.getLastBoilRate());
            if (dial == Dial.BOILER_TEMPERATURE) return of(TemperatureUnit.AMBIENT.convertToK(boiler.getTemperature(), true));
        }
        if (dial == Dial.EVAPORATION_RATE && tile instanceof TileEntityThermalEvaporationController) {
            TileEntityThermalEvaporationController tower = (TileEntityThermalEvaporationController) tile;
            return tower.structured ? of(tower.lastGain) : unavailable();
        }
        switch (dial) {
            case GENERATOR_OUTPUT: case FUSION_PLASMA: case FUSION_INJECTION: case CHEMICAL_PRODUCTION: case CHEMICAL_CONSUMPTION:
            case TURBINE_ROTATION: case TURBINE_PRODUCTION:
                if (net.minecraftforge.fml.common.Loader.isModLoaded("mekanismgenerators"))
                    return Generators.read(dial, tile);
            default: return unavailable();
        }
    }
}
