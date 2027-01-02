package com.nstut.machinometry.mekanism;

import com.nstut.machinometry.api.Instrument;
import com.nstut.machinometry.api.MeasurementProfile;
import com.nstut.machinometry.api.ProbeBlock;
import com.nstut.machinometry.api.Provider;
import java.math.BigDecimal;
import java.util.Locale;

enum Dial {
    CHEMICAL_FLOW("mB/t", 1000,
            new MeasurementProfile("clamp", "network", "rate", "output", 0, false)),
    CHEMICAL_TANK("mB", 64000,
            new MeasurementProfile("panel", "machine", "level", "none", 0, false)),
    GAS_TANK("mB", 64000,
            new MeasurementProfile("panel", "machine", "level", "none", 0, false)),
    INFUSION_TANK("mB", 64000,
            new MeasurementProfile("panel", "machine", "level", "none", 0, false)),
    PIGMENT_TANK("mB", 64000,
            new MeasurementProfile("panel", "machine", "level", "none", 0, false)),
    SLURRY_TANK("mB", 64000,
            new MeasurementProfile("panel", "machine", "level", "none", 0, false)),
    RADIOACTIVE_CONTENT("mB", 64000,
            new MeasurementProfile("panel", "machine", "level", "none", 0, false)),
    CABLE_FLOW("J/t", 100000,
            new MeasurementProfile("clamp", "network", "rate", "output", 0, false)),
    CABLE_BUFFER("J", 100000,
            new MeasurementProfile("clamp", "network", "level", "none", 0, false)),
    MATRIX_CAPACITY("J", 1000000000,
            new MeasurementProfile("panel", "multiblock", "level", "none", 0, false)),
    MATRIX_INPUT("J/t", 100000,
            new MeasurementProfile("panel", "multiblock", "rate", "input", 0, false)),
    MATRIX_OUTPUT("J/t", 100000,
            new MeasurementProfile("panel", "multiblock", "rate", "output", 0, false)),
    MATRIX_OUTPUT_FE("FE/t", 40000,
            new MeasurementProfile("panel", "multiblock", "rate", "output", 0, false)),
    GENERATOR_OUTPUT("J/t", 1000,
            new MeasurementProfile("panel", "machine", "rate", "production", 0, false)),
    FISSION_TEMPERATURE("K", 1200,
            new MeasurementProfile("panel", "multiblock", "temperature", "none", 0, false)),
    FISSION_BURN("mB/t", 10,
            new MeasurementProfile("panel", "multiblock", "rate", "consumption", 0, false)),
    FISSION_DAMAGE("%", 100,
            new MeasurementProfile("panel", "multiblock", "level", "none", 0, false)),
    COOLANT_LEVEL("mB", 100000,
            new MeasurementProfile("panel", "multiblock", "level", "none", 0, false)),
    COOLANT_HEATING("mB/t", 100000,
            new MeasurementProfile("panel", "multiblock", "rate", "production", 0, false)),
    NUCLEAR_WASTE("mB", 10000,
            new MeasurementProfile("panel", "multiblock", "level", "none", 0, false)),
    FUSION_PLASMA("K", 1000000000,
            new MeasurementProfile("panel", "multiblock", "temperature", "none", 0, false)),
    FUSION_INJECTION("set mB/t", 98,
            new MeasurementProfile("panel", "multiblock", "setpoint", "none", 0, false)),
    TURBINE_ROTATION("%", 100,
            new MeasurementProfile("panel", "multiblock", "level", "none", 0, false)),
    TURBINE_PRODUCTION("~J/t", 1000000,
            new MeasurementProfile("panel", "multiblock", "rate", "production", 0, true)),
    BOILER_TEMPERATURE("K", 1000,
            new MeasurementProfile("panel", "multiblock", "temperature", "none", 0, false)),
    BOILER_RATE("mB/t", 100000,
            new MeasurementProfile("panel", "multiblock", "rate", "production", 0, false)),
    EVAPORATION_RATE("~op/t", 10,
            new MeasurementProfile("panel", "multiblock", "rate", "none", 0, true)),
    SPS_PROCESSING("%", 100,
            new MeasurementProfile("panel", "multiblock", "level", "none", 0, false)),
    ANTIMATTER_RATE("mB/s", 20,
            new MeasurementProfile("panel", "multiblock", "rate", "production", 20, false)),
    ANTIMATTER_STOCK("mB", 1000,
            new MeasurementProfile("panel", "multiblock", "level", "none", 0, false)),
    FACTORY_POWER("J/t", 10000,
            new MeasurementProfile("panel", "machine", "rate", "consumption", 0, false)),
    FACTORY_LANES("lanes", 9,
            new MeasurementProfile("panel", "machine", "level", "none", 0, false)),
    FACTORY_CYCLES("cycles/t", 9,
            new MeasurementProfile("panel", "machine", "rate", "none", 0, false)),
    MACHINE_ACTIVITY("on", 1,
            new MeasurementProfile("panel", "machine", "binary", "none", 0, false)),
    MINER_REMAINING("blocks", 10000,
            new MeasurementProfile("panel", "machine", "count", "none", 0, false)),
    QIO_STORAGE("items", 1000000,
            new MeasurementProfile("panel", "network", "level", "none", 0, false)),
    QIO_TYPES("types", 1000,
            new MeasurementProfile("panel", "network", "level", "none", 0, false)),
    CHEMICAL_PRODUCTION("mB/t", 100,
            new MeasurementProfile("panel", "multiblock", "rate", "production", 0, false)),
    CHEMICAL_CONSUMPTION("mB/t", 100,
            new MeasurementProfile("panel", "multiblock", "rate", "consumption", 0, false));

    final String path = name().toLowerCase(Locale.ROOT);
    final String unit;
    final int scale;
    private final MeasurementProfile profile;

    Dial(String unit, int scale, MeasurementProfile profile) {
        this.profile = profile;
        this.unit = unit;
        this.scale = scale;
    }

    boolean splitChemical() {
        return this == GAS_TANK || this == INFUSION_TANK || this == PIGMENT_TANK || this == SLURRY_TANK;
    }

    ProbeBlock create() {
        var instrument = new Instrument(MekanismMeters.ID + ":" + path, unit, BigDecimal.valueOf(scale));
        profile.register(instrument);
        com.nstut.machinometry.api.Housing.register(instrument, HousingModels.boxes(instrument.id()));
        Provider provider = (level, pos, side) -> Measurements.read(this, level.getBlockEntity(pos));
        if (this == CHEMICAL_FLOW || this == CABLE_FLOW || this == CABLE_BUFFER) {
            return new NetworkMount(this, instrument, provider, this == CHEMICAL_FLOW, this == CABLE_BUFFER ? 10 : 1);
        }
        return new MachineMount(this, instrument, provider, unit.endsWith("/t") || this == ANTIMATTER_RATE || this == SPS_PROCESSING ? 1 : 10);
    }

    static {
        com.nstut.machinometry.api.ProbeModes.define("machinometry_mekanism",
                "matrix_output", "matrix_output_fe");
        com.nstut.machinometry.api.ProbeModes.define("machinometry_mekanism",
                "antimatter_rate", "chemical_production");
        com.nstut.machinometry.api.ProbeModes.define("machinometry_mekanism",
                "chemical_tank", "gas_tank", "infusion_tank", "pigment_tank", "slurry_tank");
    }

    static {
        com.nstut.machinometry.api.History.Metric.IDLE.register("machinometry_mekanism",
                "chemical_flow", "cable_flow", "matrix_input", "matrix_output", "generator_output", "turbine_production", "boiler_rate", "evaporation_rate", "coolant_heating");
        com.nstut.machinometry.api.History.Metric.FILL.register("machinometry_mekanism",
                "chemical_tank", "nuclear_waste", "qio_types");
        com.nstut.machinometry.api.History.Metric.DRAIN.register("machinometry_mekanism",
                "cable_buffer", "matrix_capacity", "coolant_level", "miner_remaining");
        com.nstut.machinometry.api.History.Metric.VELOCITY.register("machinometry_mekanism",
                "fission_temperature", "fission_damage", "fusion_plasma", "boiler_temperature", "antimatter_stock", "qio_storage");
        com.nstut.machinometry.api.History.Metric.LOSS.register("machinometry_mekanism",
                "fission_burn", "turbine_rotation");
        com.nstut.machinometry.api.History.Metric.CHANGES.register("machinometry_mekanism",
                "fusion_injection");
        com.nstut.machinometry.api.History.Metric.STABLE.register("machinometry_mekanism",
                "sps_processing");
        com.nstut.machinometry.api.History.Metric.PEAK.register("machinometry_mekanism",
                "factory_power");
        com.nstut.machinometry.api.History.Metric.DUTY.register("machinometry_mekanism",
                "machine_activity");
    }
}
