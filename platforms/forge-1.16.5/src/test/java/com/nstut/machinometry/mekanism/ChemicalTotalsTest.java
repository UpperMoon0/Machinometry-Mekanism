package com.nstut.machinometry.mekanism;

import java.math.BigInteger;
import org.junit.Test;
import static org.junit.Assert.*;

public class ChemicalTotalsTest {
    @Test public void distinguishesMissingStorageFromAnEmptyTank() {
        Counters.Tanks tanks = new Counters.Tanks();
        assertFalse(tanks.reading().available());
        tanks.add(0, 64000);
        assertTrue(tanks.reading().available());
        assertEquals(0, tanks.reading().value().signum());
    }

    @Test public void multipleLargeTanksPreserveNativePrecision() {
        Counters.Tanks tanks = new Counters.Tanks();
        tanks.add(Long.MAX_VALUE, Long.MAX_VALUE);
        tanks.add(2, 4);
        BigInteger max = BigInteger.valueOf(Long.MAX_VALUE);
        assertEquals(max.add(BigInteger.valueOf(2)), tanks.reading().value().toBigIntegerExact());
        assertEquals(max.add(BigInteger.valueOf(4)), tanks.reading().capacity().toBigIntegerExact());
    }
}
