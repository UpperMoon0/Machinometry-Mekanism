package com.nstut.machinometry.mekanism;

import com.nstut.machinometry.api.Instrument;
import com.nstut.machinometry.api.ProbeBlock;
import com.nstut.machinometry.api.Provider;
import java.math.BigDecimal;
import java.util.Locale;

enum Dial {
    CHEMICAL_FLOW("mB/t", 1000),
    CHEMICAL_TANK("mB", 64000),
    GAS_TANK("mB", 64000),
    INFUSION_TANK("mB", 64000),
    PIGMENT_TANK("mB", 64000),
    SLURRY_TANK("mB", 64000),
    RADIOACTIVE_CONTENT("mB", 64000),
    CABLE_FLOW("J/t", 100000),
    CABLE_BUFFER("J", 100000),
    MATRIX_CAPACITY("J", 1000000000),
    MATRIX_INPUT("J/t", 100000),
    MATRIX_OUTPUT("J/t", 100000),
    MATRIX_OUTPUT_FE("FE/t", 40000),
    GENERATOR_OUTPUT("J/t", 1000),
    FISSION_TEMPERATURE("K", 1200),
    FISSION_BURN("mB/t", 10),
    FISSION_DAMAGE("%", 100),
    COOLANT_LEVEL("mB", 100000),
    COOLANT_HEATING("mB/t", 100000),
    NUCLEAR_WASTE("mB", 10000),
    FUSION_PLASMA("K", 1000000000),
    FUSION_INJECTION("set mB/t", 98),
    TURBINE_ROTATION("%", 100),
    TURBINE_PRODUCTION("~J/t", 1000000),
    BOILER_TEMPERATURE("K", 1000),
    BOILER_RATE("mB/t", 100000),
    EVAPORATION_RATE("~op/t", 10),
    SPS_PROCESSING("%", 100),
    ANTIMATTER_RATE("mB/s", 20),
    ANTIMATTER_STOCK("mB", 1000),
    FACTORY_POWER("J/t", 10000),
    FACTORY_LANES("lanes", 9),
    FACTORY_CYCLES("cycles/t", 9),
    MACHINE_ACTIVITY("on", 1),
    MINER_REMAINING("blocks", 10000),
    QIO_STORAGE("items", 1000000),
    QIO_TYPES("types", 1000),
    CHEMICAL_PRODUCTION("mB/t", 100),
    CHEMICAL_CONSUMPTION("mB/t", 100);

    final String path = name().toLowerCase(Locale.ROOT);
    final String unit;
    final int scale;

    Dial(String unit, int scale) {
        this.unit = unit;
        this.scale = scale;
    }

    boolean splitChemical() {
        return this == GAS_TANK || this == INFUSION_TANK || this == PIGMENT_TANK || this == SLURRY_TANK;
    }

    ProbeBlock create() {
        var instrument = new Instrument(MekanismMeters.ID + ":" + path, unit, BigDecimal.valueOf(scale));
        Provider provider = (level, pos, side) -> Measurements.read(this, level.getBlockEntity(pos));
        if (this == CHEMICAL_FLOW || this == CABLE_FLOW || this == CABLE_BUFFER) {
            return new NetworkMount(instrument, provider, this == CHEMICAL_FLOW, this == CABLE_BUFFER ? 10 : 1);
        }
        return new ProbeBlock(instrument, provider, unit.endsWith("/t") || this == ANTIMATTER_RATE || this == SPS_PROCESSING ? 1 : 10);
    }
}
