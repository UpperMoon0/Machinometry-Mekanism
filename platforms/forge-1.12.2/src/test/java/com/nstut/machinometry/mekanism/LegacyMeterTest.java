package com.nstut.machinometry.mekanism;

import com.nstut.machinometry.api.Instrument;
import com.nstut.machinometry.api.NetworkSamples;
import com.nstut.machinometry.api.Reading;
import java.math.BigDecimal;
import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.Test;
import static org.junit.Assert.*;

public class LegacyMeterTest {
    @Test public void convertsMatrixRateAndLimitWithoutClippingToPortWidth() {
        Reading sample = MatrixConversion.toForge(10000000000.5, 20000000000d, 0.4);
        assertEquals(0, new BigDecimal("4000000000.2").compareTo(sample.value()));
        assertEquals(8000000000L, sample.capacity().longValueExact());
        assertEquals(3, MatrixConversion.toForge(4, 8, 0.75).value().intValueExact());
        assertFalse(MatrixConversion.toForge(7, 8, 0).available());
        assertFalse(MatrixConversion.toForge(Double.NaN, 8, 1).available());
    }

    @Test public void minerSwitchesFromSearchTallyToRemainingTargets() {
        java.util.BitSet first = new java.util.BitSet();
        first.set(10);
        first.set(41);
        java.util.BitSet second = new java.util.BitSet();
        second.set(800);
        java.util.List<java.util.BitSet> chunks = java.util.Arrays.asList(first, second);
        assertEquals(17, MinerTargets.count(true, 17, chunks).value().longValueExact());
        assertEquals(3, MinerTargets.count(false, 17, chunks).value().longValueExact());
        first.clear(41);
        assertEquals(2, MinerTargets.count(false, 17, chunks).value().longValueExact());
    }

    @Test public void everyDialHasAUniqueModelAndPlacementStates() {
        Set<String> ids = new HashSet<>();
        for (Dial dial : Dial.values()) {
            assertTrue(ids.add(dial.path));
            String root = "/assets/machinometry_mekanism/";
            for (String part : new String[]{"blockstates/", "models/block/", "models/item/"}) {
                String path = root + part + dial.path + ".json";
                assertNotNull(path, getClass().getResource(path));
            }
        }
    }

    @Test public void nativeGasCapacityOverridesDefaultScale() {
        Dial gas = Dial.GAS_TANK;
        assertEquals("mB", gas.unit);
        Instrument meter = new Instrument(MekanismMeters.ID + ":" + gas.path, gas.unit, BigDecimal.valueOf(gas.scale));
        Reading half = Reading.of(64000, 128000);
        assertEquals(7, half.signal(meter));
        assertTrue(half.alarm(meter, 50));
        assertFalse(half.alarm(meter, 60));
        assertFalse(Reading.unavailable().alarm(meter, 10));
    }

    @Test public void sharedTubeReadsExpireOnTickOrNetworkReplacement() {
        AtomicInteger calls = new AtomicInteger();
        NetworkSamples<Object, Reading> flow = new NetworkSamples<>(1, network -> Reading.of(calls.incrementAndGet()));
        Object tube = new Object();
        assertSame(flow.read(tube, 10), flow.read(tube, 10));
        assertEquals(1, calls.get());
        assertEquals(2, flow.read(tube, 11).value().intValueExact());
        assertEquals(3, flow.read(new Object(), 11).value().intValueExact());
    }
}
