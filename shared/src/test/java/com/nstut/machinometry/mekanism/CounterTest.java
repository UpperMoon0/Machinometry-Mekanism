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

    @Test void progressMeasuresOccupancyOnly() {
        var result = Counters.lanes(new int[]{20, 0, 0, 80});
        assertEquals(2, result.value().intValueExact());
        assertEquals(4, result.capacity().intValueExact());
        assertFalse(Counters.lanes(new int[0]).available());
    }

    @Test void spsUsesActualRemovalAndInsertion() {
        var sps = new SpsTotals();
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
