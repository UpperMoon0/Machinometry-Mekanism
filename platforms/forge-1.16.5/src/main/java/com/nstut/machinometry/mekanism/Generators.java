package com.nstut.machinometry.mekanism;

import com.nstut.machinometry.api.Reading;
import net.minecraft.util.Direction;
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
        if (tile instanceof TileEntitySolarGenerator) return of(((TileEntitySolarGenerator) tile).getLastProductionAmount());
        if (tile instanceof TileEntityHeatGenerator) return of(((TileEntityHeatGenerator) tile).getProducingEnergy());
        return unavailable();
    }

    static Reading formed(Dial dial, MultiblockData data) {
        if (data instanceof FissionReactorMultiblockData) {
            FissionReactorMultiblockData reactor = (FissionReactorMultiblockData) data;
            switch (dial) {
                case FISSION_TEMPERATURE: return of(reactor.heatCapacitor.getTemperature());
                case FISSION_BURN: return of(reactor.lastBurnRate, reactor.getMaxBurnRate());
                case FISSION_DAMAGE: return of(reactor.reactorDamage, FissionReactorMultiblockData.MAX_DAMAGE);
                case COOLANT_LEVEL: return reactor.gasCoolantTank.isEmpty()
                        ? of(reactor.fluidCoolantTank.getFluidAmount(), reactor.fluidCoolantTank.getCapacity())
                        : of(reactor.gasCoolantTank.getStored(), reactor.gasCoolantTank.getCapacity());
                case COOLANT_HEATING: return of(reactor.lastBoilRate);
                case NUCLEAR_WASTE: return of(reactor.wasteTank.getStored(), reactor.wasteTank.getCapacity());
                default: return unavailable();
            }
        }
        if (data instanceof FusionReactorMultiblockData) {
            FusionReactorMultiblockData fusion = (FusionReactorMultiblockData) data;
            switch (dial) {
                case FUSION_PLASMA: return of(fusion.getPlasmaTemp());
                case CHEMICAL_PRODUCTION: return of(((ChemicalTotals.Source) fusion).machinometry$totals().produced());
                case CHEMICAL_CONSUMPTION: return of(((ChemicalTotals.Source) fusion).machinometry$totals().consumed());
                case FUSION_INJECTION: return of(fusion.getInjectionRate());
                default: return unavailable();
            }
        }
        if (data instanceof TurbineMultiblockData) {
            TurbineMultiblockData turbine = (TurbineMultiblockData) data;
            switch (dial) {
                case TURBINE_ROTATION: return of(turbine.clientRotation * 100F);
                case TURBINE_PRODUCTION: return of(turbine.getProductionRate(), turbine.getMaxProduction());
                default: return unavailable();
            }
        }
        return unavailable();
    }
}
