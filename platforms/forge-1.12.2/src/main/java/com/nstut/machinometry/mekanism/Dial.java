package com.nstut.machinometry.mekanism;

import com.nstut.machinometry.api.Instrument;
import com.nstut.machinometry.api.ProbeBlock;
import java.math.BigDecimal;
import java.util.Locale;

enum Dial {
    CHEMICAL_FLOW("mB/t", 1000),
    MINER_REMAINING("blocks", 10000),
    MATRIX_OUTPUT_FE("FE/t", 40000),
    GAS_TANK("mB", 64000),
    INFUSION_TANK("mB", 64000),
    CABLE_BUFFER("J", 100000),
    MATRIX_CAPACITY("J", 1000000000),
    MATRIX_INPUT("J/t", 100000),
    MATRIX_OUTPUT("J/t", 100000),
    BOILER_TEMPERATURE("K", 1000),
    BOILER_RATE("mB/t", 100000),
    EVAPORATION_RATE("~op/t", 10),
    FACTORY_POWER("J/t", 10000),
    MACHINE_ACTIVITY("on", 1);

    final String path = name().toLowerCase(Locale.ROOT);
    final String unit;
    final int scale;

    Dial(String unit, int scale) {
        this.unit = unit;
        this.scale = scale;
    }

    ProbeBlock create() {
        Instrument instrument = new Instrument(MekanismMeters.ID + ":" + path, unit, BigDecimal.valueOf(scale));
        return new ProbeBlock(instrument, (level, pos, side) ->
                Measurements.read(this, level.getTileEntity(pos)), unit.endsWith("/t") ? 1 : 10);
    }
}
