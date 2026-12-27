package com.nstut.machinometry.mekanism;

import com.nstut.machinometry.api.Reading;
import java.util.BitSet;

final class MinerTargets {
    private MinerTargets() {}

    static Reading count(boolean searching, int found, Iterable<BitSet> chunks) {
        if (searching) return Reading.of(found);
        // Match TileEntityDigitalMiner.getSize() without narrowing the total to an int.
        long remaining = 0;
        for (BitSet targets : chunks) remaining += targets.cardinality();
        return Reading.of(remaining);
    }
}
