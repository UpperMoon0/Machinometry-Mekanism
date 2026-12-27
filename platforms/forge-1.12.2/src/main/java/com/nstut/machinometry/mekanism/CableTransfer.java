package com.nstut.machinometry.mekanism;

import com.nstut.machinometry.api.Reading;
import java.lang.reflect.Field;
import mekanism.common.transmitters.grid.EnergyNetwork;

/** Same numeric field used by EnergyNetwork.getFlowInfo before display rounding. */
final class CableTransfer {
    private static final Field TRANSMITTED = transmitted();

    private static Field transmitted() {
        try {
            Field field = EnergyNetwork.class.getDeclaredField("joulesTransmitted");
            if (field.getType() != double.class) return null;
            field.setAccessible(true);
            return field;
        } catch (NoSuchFieldException | SecurityException unsupported) {
            return null;
        }
    }

    static Reading read(EnergyNetwork network) {
        if (TRANSMITTED != null) {
            try {
                double value = TRANSMITTED.getDouble(network);
                if (Double.isFinite(value) && value >= 0) return Reading.of(value);
            } catch (IllegalAccessException ignored) {
                // Leave unavailable if a security manager revokes access.
            }
        }
        return Reading.unavailable();
    }
}
