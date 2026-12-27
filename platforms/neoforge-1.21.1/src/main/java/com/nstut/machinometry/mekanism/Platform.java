package com.nstut.machinometry.mekanism;

import com.nstut.machinometry.api.NetworkSamples;
import com.nstut.machinometry.api.Reading;
import mekanism.common.content.network.ChemicalNetwork;
import mekanism.api.security.IBlockSecurityUtils;
import mekanism.api.security.SecurityMode;
import mekanism.common.tier.ChemicalTankTier;
import mekanism.common.tile.TileEntityChemicalTank;
import mekanism.common.tile.base.TileEntityMekanism;

final class Platform {
    private Platform() {}

    static net.minecraft.world.level.block.entity.BlockEntity controller(mekanism.common.tile.TileEntityBoundingBlock shell) {
        return shell.getMainTile(shell.getBlockPos());
    }

    static final NetworkSamples<ChemicalNetwork, Reading> FLOW =
            new NetworkSamples<>(1, network -> Reading.of(network.getPrevTransferAmount()));

    static boolean canReport(TileEntityMekanism tile) {
        return !tile.hasSecurity() || IBlockSecurityUtils.INSTANCE.getSecurityMode(
                tile.getLevel(), tile.getBlockPos(), tile) == SecurityMode.PUBLIC;
    }

    static Reading chemicals(Dial dial, TileEntityMekanism tile) {
        if (dial != Dial.CHEMICAL_TANK && dial != Dial.RADIOACTIVE_CONTENT) return Reading.unavailable();
        if (tile instanceof TileEntityChemicalTank tank && tank.getTier() == ChemicalTankTier.CREATIVE) {
            return Reading.unavailable();
        }
        var total = new Counters.Tanks();
        for (var tank : tile.getChemicalTanks(null)) {
            boolean count = dial == Dial.CHEMICAL_TANK || tank.getStack().isRadioactive();
            total.add(count ? tank.getStored() : 0, tank.getCapacity());
        }
        return total.reading();
    }
}
