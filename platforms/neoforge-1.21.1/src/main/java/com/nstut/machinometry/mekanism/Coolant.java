package com.nstut.machinometry.mekanism;

import com.nstut.machinometry.api.Reading;
import mekanism.generators.common.content.fission.FissionReactorMultiblockData;

final class Coolant {
    private Coolant() {}

    static Reading level(FissionReactorMultiblockData reactor) {
        var chemical = reactor.coolantTank.getChemicalTank();
        if (!chemical.isEmpty()) return Reading.of(chemical.getStored(), chemical.getCapacity());
        var water = reactor.coolantTank.getFluidTank();
        return Reading.of(water.getFluidAmount(), water.getCapacity());
    }
}
