package com.nstut.machinometry.mekanism;

import com.nstut.machinometry.api.Reading;
import java.math.BigInteger;

final class Counters {
    private Counters() {}

    // An occupied lane can be paused. Never infer completions from progress resets.
    static Reading lanes(int[] progress) {
        int occupied = 0;
        for (int ticks : progress) if (ticks > 0) occupied++;
        return progress.length == 0 ? Reading.unavailable() : Reading.of(occupied, progress.length);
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
