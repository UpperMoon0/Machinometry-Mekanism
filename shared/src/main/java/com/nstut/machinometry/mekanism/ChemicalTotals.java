package com.nstut.machinometry.mekanism;

/** SPS and fusion each perform at most one synthesis and one consumption per tick. */
public final class ChemicalTotals {
    private long consumed;
    private long produced;

    public void beginTick() {
        consumed = produced = 0;
    }

    public void removed(long actual) {
        consumed = actual;
    }

    public void inserted(boolean executed, long offered, long remainder) {
        if (executed) produced = offered - remainder;
    }

    public long consumed() { return consumed; }
    public long produced() { return produced; }

    public interface Source {
        ChemicalTotals machinometry$totals();
    }
}
