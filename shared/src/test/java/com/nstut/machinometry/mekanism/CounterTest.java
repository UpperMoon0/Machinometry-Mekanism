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
