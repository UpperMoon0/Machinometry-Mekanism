package com.nstut.machinometry.mekanism;

import com.nstut.machinometry.api.Reading;
import java.lang.reflect.Field;
import mekanism.api.math.FloatingLong;
import mekanism.common.content.network.EnergyNetwork;
import mekanism.common.tile.factory.TileEntityFactory;

/** Read only the two completed-tick snapshots without public getters in Mekanism 10.1.2.457. */
final class LegacySnapshots {
    // EnergyNetwork.onUpdate stores the tickEmit result before extracting that amount from its buffer.
    private static final Field EMITTED = field(EnergyNetwork.class, "prevTransferAmount", FloatingLong.class);
    // The factory sets these during recipe processing and clears lanes without a matching recipe.
    private static final Field ACTIVE = field(TileEntityFactory.class, "activeStates", boolean[].class);

    private LegacySnapshots() {}

    private static Field field(Class<?> owner, String name, Class<?> expected) {
        try {
            Field result = owner.getDeclaredField(name);
            if (result.getType() != expected) return null;
            result.setAccessible(true);
            return result;
        } catch (NoSuchFieldException | SecurityException changed) {
            return null;
        }
    }

    static Reading emission(EnergyNetwork network) {
        if (EMITTED == null) return Reading.unavailable();
        try {
            FloatingLong amount = (FloatingLong) EMITTED.get(network);
            return amount == null ? Reading.unavailable() : Reading.of(amount);
        } catch (IllegalAccessException denied) {
            return Reading.unavailable();
        }
    }

    static Reading factory(TileEntityFactory<?> factory, boolean completions) {
        if (ACTIVE == null) return Reading.unavailable();
        try {
            boolean[] states = (boolean[]) ACTIVE.get(factory);
            if (!completions) return lanes(states);
            if (states == null || states.length == 0 || factory.getTicksRequired() <= 0) return Reading.unavailable();
            // CachedRecipe.process only resets progress on an active lane when finishProcessing runs.
            int completed = 0;
            for (int i = 0; i < states.length; i++) {
                if (states[i] && (factory.getTicksRequired() == 1 || factory.getProgress(i) == 0)) completed++;
            }
            return Reading.of(completed, states.length);
        } catch (IllegalAccessException denied) {
            return Reading.unavailable();
        }
    }

    static Reading lanes(boolean[] states) {
        if (states == null || states.length == 0) return Reading.unavailable();
        int active = 0;
        for (boolean processing : states) if (processing) active++;
        return Reading.of(active, states.length);
    }
}
