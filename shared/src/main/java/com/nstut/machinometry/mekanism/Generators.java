package com.nstut.machinometry.mekanism;

import com.nstut.machinometry.api.Reading;
import net.minecraft.core.Direction;
import mekanism.generators.common.tile.TileEntityGenerator;
import mekanism.generators.common.tile.TileEntityAdvancedSolarGenerator;
import mekanism.common.lib.multiblock.MultiblockData;
import mekanism.common.tile.base.TileEntityMekanism;
import mekanism.generators.common.content.fission.FissionReactorMultiblockData;
import mekanism.generators.common.content.fusion.FusionReactorMultiblockData;
import mekanism.generators.common.content.turbine.TurbineMultiblockData;
import mekanism.generators.common.tile.TileEntityHeatGenerator;
import mekanism.generators.common.tile.TileEntitySolarGenerator;

import static com.nstut.machinometry.api.Reading.of;
import static com.nstut.machinometry.api.Reading.unavailable;

// Only resolved when the optional Generators module is loaded.
final class Generators {
    static boolean reserved(Object tile, Direction side) {
        if (!(tile instanceof TileEntityGenerator)) return false;
        if (tile instanceof TileEntitySolarGenerator) {
            if (side == Direction.UP || side == Direction.DOWN) return true;
            if (!(tile instanceof TileEntityAdvancedSolarGenerator)) return false;
        }
        return side == ((TileEntityGenerator) tile).getDirection();
    }

    private Generators() {}

    static Reading output(TileEntityMekanism tile) {
        if (tile instanceof GeneratedPower) return ((GeneratedPower) tile).machinometry$generated();
        if (tile instanceof TileEntitySolarGenerator solar) return of(solar.getProductionRate());
        if (tile instanceof TileEntityHeatGenerator heat) return of(heat.getProductionRate());
        return unavailable();
    }

    static Reading multiblock(Dial dial, MultiblockData data) {
        if (data instanceof FissionReactorMultiblockData reactor) {
            return switch (dial) {
                case FISSION_TEMPERATURE -> of(reactor.heatCapacitor.getTemperature());
                case FISSION_BURN -> of(reactor.lastBurnRate, reactor.getMaxBurnRate());
                case FISSION_DAMAGE -> of(reactor.reactorDamage, FissionReactorMultiblockData.MAX_DAMAGE);
                case COOLANT_LEVEL -> Coolant.level(reactor);
                case COOLANT_HEATING -> of(reactor.lastBoilRate);
                case NUCLEAR_WASTE -> of(reactor.wasteTank.getStored(), reactor.wasteTank.getCapacity());
                default -> unavailable();
            };
        }
        if (data instanceof FusionReactorMultiblockData fusion) {
            return switch (dial) {
                case FUSION_PLASMA -> of(fusion.getPlasmaTemp());
                case CHEMICAL_PRODUCTION -> of(((ChemicalTotals.Source) fusion).machinometry$totals().produced());
                case CHEMICAL_CONSUMPTION -> of(((ChemicalTotals.Source) fusion).machinometry$totals().consumed());
                case FUSION_INJECTION -> of(fusion.getInjectionRate());
                default -> unavailable();
            };
        }
        if (data instanceof TurbineMultiblockData turbine) {
            return switch (dial) {
                case TURBINE_ROTATION -> of(turbine.clientRotation * 100F);
                case TURBINE_PRODUCTION -> of(turbine.getProductionRate(), turbine.getMaxProduction());
                default -> unavailable();
            };
        }
        return unavailable();
    }
}
