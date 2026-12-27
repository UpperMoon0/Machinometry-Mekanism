package com.nstut.machinometry.mekanism;

import com.nstut.machinometry.api.Reading;
import java.math.BigInteger;

final class Counters {
    private Counters() {}

    // CachedRecipe.process clears the active flag on pauses and resets.
    // Only a successful cycle ends with active=true and operatingTicks=0.
    // Single-tick recipes skip the progress callback and always finish if active.
    static Reading lanes(boolean[] active, int[] progress, int required, boolean completions) {
        if (active.length == 0 || active.length != progress.length || required <= 0) return Reading.unavailable();
        int count = 0;
        for (int i = 0; i < active.length; i++) {
            if (active[i] && (!completions || required == 1 || progress[i] == 0)) count++;
        }
        return Reading.of(count, active.length);
    }

    static final class Tanks {
        private BigInteger amount = BigInteger.ZERO;
        private BigInteger capacity = BigInteger.ZERO;

        void add(long stored, long max) {
            amount = amount.add(BigInteger.valueOf(stored));
            capacity = capacity.add(BigInteger.valueOf(max));
        }

        Reading reading() {
            return capacity.signum() == 0 ? Reading.unavailable() : Reading.of(amount, capacity);
        }
    }
}
