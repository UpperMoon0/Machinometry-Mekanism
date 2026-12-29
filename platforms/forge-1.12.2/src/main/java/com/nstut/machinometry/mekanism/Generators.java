package com.nstut.machinometry.mekanism;

import com.nstut.machinometry.api.Reading;
import net.minecraft.util.EnumFacing;
import mekanism.generators.common.tile.TileEntityGenerator;
import mekanism.generators.common.tile.TileEntityAdvancedSolarGenerator;
import mekanism.generators.common.tile.TileEntitySolarGenerator;
import mekanism.common.config.MekanismConfig;
import mekanism.common.util.UnitDisplayUtils.TemperatureUnit;
import mekanism.generators.common.FusionReactor;
import mekanism.generators.common.content.turbine.SynchronizedTurbineData;
import mekanism.generators.common.content.turbine.TurbineUpdateProtocol;
import mekanism.generators.common.tile.TileEntityHeatGenerator;
import mekanism.generators.common.tile.reactor.TileEntityReactorBlock;
import mekanism.generators.common.tile.turbine.TileEntityTurbineCasing;
import net.minecraft.tileentity.TileEntity;
import static com.nstut.machinometry.api.Reading.*;

/** Loaded only with the optional Mekanism Generators module. */
final class Generators {
    static boolean reserved(Object tile, EnumFacing side) {
        if (!(tile instanceof TileEntityGenerator)) return false;
        // Mekanism 9 exports from the front except on the basic solar panel.
        // Read the common tile so optional IC2 / RF interfaces need not resolve.
        if (tile instanceof TileEntitySolarGenerator) {
            if (side == EnumFacing.UP) return true;
            if (!(tile instanceof TileEntityAdvancedSolarGenerator)) return side == EnumFacing.DOWN;
        }
        return side == ((mekanism.common.tile.prefab.TileEntityBasicBlock) tile).facing;
    }

    static Reading read(Dial dial, TileEntity tile) {
        if (dial == Dial.GENERATOR_OUTPUT && tile instanceof GenerationCount)
            return of(((GenerationCount) tile).machinometry$generation());
        if (dial == Dial.GENERATOR_OUTPUT && tile instanceof TileEntityHeatGenerator)
            return of(((TileEntityHeatGenerator) tile).producingEnergy);
        if (tile instanceof TileEntityReactorBlock) {
            FusionReactor fusion = ((TileEntityReactorBlock) tile).fusionReactor;
            if (fusion == null || !fusion.isFormed()) return unavailable();
            if (fusion instanceof FusionCounts) {
                FusionCounts counts = (FusionCounts) fusion;
                if (dial == Dial.CHEMICAL_PRODUCTION) return of(counts.machinometry$mixed());
                if (dial == Dial.CHEMICAL_CONSUMPTION) return of(counts.machinometry$burned());
            }
            if (dial == Dial.FUSION_PLASMA)
                return of(TemperatureUnit.AMBIENT.convertToK(fusion.getPlasmaTemp(), true));
            if (dial == Dial.FUSION_INJECTION) return of(fusion.getInjectionRate(), FusionReactor.MAX_INJECTION);
        }
        if (tile instanceof TileEntityTurbineCasing) {
            SynchronizedTurbineData turbine = ((TileEntityTurbineCasing) tile).structure;
            if (turbine == null) return unavailable();
            if (dial == Dial.TURBINE_ROTATION) return of(100D * turbine.clientRotation, 100);
            if (dial == Dial.TURBINE_PRODUCTION) {
                // Reproduce the server's integer steam rate and effective blade limit.
                double perBlade = MekanismConfig.current().general.maxEnergyPerSteam.val() / TurbineUpdateProtocol.MAX_BLADES;
                int blades = Math.min(turbine.blades,
                        turbine.coils * MekanismConfig.current().generators.turbineBladesPerCoil.val());
                return of(turbine.clientFlow * (perBlade * blades));
            }
        }
        return unavailable();
    }
}
