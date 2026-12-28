package com.nstut.machinometry.mekanism;

import java.math.BigInteger;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class CounterTest {
    @Test void noTanksIsDifferentFromEmpty() {
        var tanks = new Counters.Tanks();
        assertFalse(tanks.reading().available());
        tanks.add(0, 5);
        assertTrue(tanks.reading().available());
        assertEquals(0, tanks.reading().value().signum());
    }

    @Test void nativeAmountsSurviveLongOverflow() {
        var tanks = new Counters.Tanks();
        tanks.add(Long.MAX_VALUE, Long.MAX_VALUE);
        tanks.add(42, 43);
        var max = BigInteger.valueOf(Long.MAX_VALUE);
        assertEquals(max.add(BigInteger.valueOf(42)), tanks.reading().value().toBigIntegerExact());
        assertEquals(max.add(BigInteger.valueOf(43)), tanks.reading().capacity().toBigIntegerExact());
    }

    @Test void pausedAndResetLanesNeverCountAsCompletions() {
        boolean[] active = {true, false, false, true};
        int[] progress = {20, 0, 80, 0};
        var utilization = Counters.lanes(active, progress, 100, false);
        assertEquals(2, utilization.value().intValueExact());
        assertEquals(4, utilization.capacity().intValueExact());
        assertEquals(1, Counters.lanes(active, progress, 100, true).value().intValueExact());
        assertEquals(2, Counters.lanes(active, progress, 1, true).value().intValueExact());
        assertFalse(Counters.lanes(active, new int[0], 1, true).available());
    }

    @Test void outputWindowCountsOnlyCompletedAcceptedTicks() {
        var sps = new ChemicalTotals();
        for (int tick = 0; tick < 20; tick++) {
            sps.beginSpsTick(tick);
            assertFalse(sps.outputPerSecond(tick).available());
            if (tick == 0) sps.inserted(true, 10, 8);
            if (tick == 1) sps.inserted(false, 1, 0);
            if (tick == 2) sps.inserted(true, 1, 1);
        }
        sps.beginSpsTick(20);
        var rate = sps.outputPerSecond(20);
        assertEquals(2, rate.value().intValueExact());
        sps.inserted(true, 3, 0);
        assertSame(rate, sps.outputPerSecond(20));
        sps.beginSpsTick(21);
        assertEquals(3, sps.outputPerSecond(21).value().intValueExact());
        assertFalse(sps.outputPerSecond(23).available());
        sps.beginSpsTick(23);
        assertFalse(sps.outputPerSecond(23).available());
        for (int tick = 24; tick <= 43; tick++) sps.beginSpsTick(tick);
        assertTrue(sps.outputPerSecond(43).available());
        assertEquals(0, sps.outputPerSecond(43).value().signum());
    }

    @Test void outputWindowDoesNotWrapLongSums() {
        var sps = new ChemicalTotals();
        for (int tick = 0; tick < 20; tick++) {
            sps.beginSpsTick(tick);
            sps.inserted(true, Long.MAX_VALUE, 0);
        }
        sps.beginSpsTick(20);
        assertEquals(BigInteger.valueOf(Long.MAX_VALUE).multiply(BigInteger.valueOf(20)),
                sps.outputPerSecond(20).value().toBigIntegerExact());
    }

    @Test void spsUsesActualRemovalAndInsertion() {
        var sps = new ChemicalTotals();
        sps.inserted(false, 10, 0);
        assertEquals(0, sps.produced());
        sps.inserted(true, 10, 10);
        assertEquals(0, sps.produced());
        sps.removed(234);
        sps.inserted(true, 3, 1);
        assertEquals(2, sps.produced());
        assertEquals(234, sps.consumed());
        sps.beginTick();
        assertEquals(0, sps.produced());
        assertEquals(0, sps.consumed());
    }
}
