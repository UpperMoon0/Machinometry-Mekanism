package com.nstut.machinometry.mekanism;

import com.nstut.machinometry.api.Reading;
import java.math.BigInteger;

/** SPS and fusion each perform at most one synthesis and one consumption per tick. */
public final class ChemicalTotals {
    private long consumed;
    private long produced;
    private long[] completed;
    private long lastTick;
    private int samples, cursor;
    private BigInteger sum = BigInteger.ZERO;
    private Reading rate = Reading.unavailable();

    /** At SPS tick start, publish only fully completed server ticks. */
    public void beginSpsTick(long now) {
        if (completed == null || now != lastTick + 1) {
            if (completed == null) completed = new long[20];
            samples = cursor = 0;
            sum = BigInteger.ZERO;
            rate = Reading.unavailable();
        } else {
            long expired = samples == completed.length ? completed[cursor] : 0;
            completed[cursor] = produced;
            cursor = (cursor + 1) % completed.length;
            if (samples < completed.length) samples++;
            if (produced != expired) {
                sum = sum.subtract(BigInteger.valueOf(expired)).add(BigInteger.valueOf(produced));
            }
            if (samples == completed.length && (!rate.available() || produced != expired)) rate = Reading.of(sum);
        }
        lastTick = now;
        beginTick();
    }

    public Reading outputPerSecond(long now) {
        // Depending on block entity order the SPS may still be due this tick.
        return now == lastTick || now == lastTick + 1 ? rate : Reading.unavailable();
    }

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
