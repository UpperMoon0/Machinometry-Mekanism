package com.nstut.machinometry.mekanism;

import com.nstut.machinometry.api.NetworkSamples;
import com.nstut.machinometry.api.Reading;
import mekanism.common.content.network.BoxedChemicalNetwork;
import mekanism.api.chemical.IChemicalTank;
import mekanism.api.chemical.gas.attribute.GasAttributes.Radiation;
import mekanism.api.security.ISecurityUtils;
import mekanism.api.security.SecurityMode;
import mekanism.api.chemical.merged.MergedChemicalTank.Current;
import mekanism.common.tier.ChemicalTankTier;
import mekanism.common.tile.TileEntityChemicalTank;
import mekanism.common.tile.base.TileEntityMekanism;

final class Platform {
    private Platform() {}

    static net.minecraft.world.level.block.entity.BlockEntity controller(mekanism.common.tile.TileEntityBoundingBlock shell) {
        return shell.getMainTile();
    }

    static final NetworkSamples<BoxedChemicalNetwork, Reading> FLOW =
            new NetworkSamples<>(1, network -> Reading.of(network.getPrevTransferAmount()));

    static boolean canReport(TileEntityMekanism tile) {
        return !tile.hasSecurity() || ISecurityUtils.INSTANCE.getSecurityMode(tile, false) == SecurityMode.PUBLIC;
    }

    static Reading chemicals(Dial dial, TileEntityMekanism tile) {
        if (tile instanceof TileEntityChemicalTank tank) {
            if (tank.getTier() == ChemicalTankTier.CREATIVE) return Reading.unavailable();
            // Four API views share one physical tank. Never sum their capacities.
            if (dial == Dial.CHEMICAL_TANK) {
                var merged = tank.getChemicalTank();
                var current = merged.getCurrent();
                var active = current == Current.EMPTY ? tank.getGasTank() : merged.getTankFromCurrent(current);
                return Reading.of(active.getStored(), active.getCapacity());
            }
        }
        if (dial == Dial.RADIOACTIVE_CONTENT) {
            var total = new Counters.Tanks();
            for (var tank : tile.getGasTanks(null)) {
                total.add(tank.getStack().has(Radiation.class) ? tank.getStored() : 0, tank.getCapacity());
            }
            return total.reading();
        }
        Iterable<? extends IChemicalTank<?, ?>> tanks = switch (dial) {
            case GAS_TANK -> tile.getGasTanks(null);
            case INFUSION_TANK -> tile.getInfusionTanks(null);
            case PIGMENT_TANK -> tile.getPigmentTanks(null);
            case SLURRY_TANK -> tile.getSlurryTanks(null);
            default -> null;
        };
        if (tanks == null) return Reading.unavailable();
        var total = new Counters.Tanks();
        for (var tank : tanks) total.add(tank.getStored(), tank.getCapacity());
        return total.reading();
    }
}
