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
    @Test public void countsActiveLanesWithoutTreatingPausedLanesAsBusy() {
        boolean[] states = {true, false, true};
        Reading sample = LegacySnapshots.lanes(states);
        states[0] = false;
        assertEquals(2, sample.value().intValueExact());
        assertEquals(3, sample.capacity().intValueExact());
        assertEquals(1, LegacySnapshots.lanes(states).value().intValueExact());
        assertTrue(LegacySnapshots.lanes(new boolean[9]).available());
        assertFalse(LegacySnapshots.lanes(null).available());
    }

    @Test public void pinnedMekanismProvidesSnapshots() throws Exception {
        assertEquals(boolean[].class, mekanism.common.tile.factory.TileEntityFactory.class
                .getDeclaredField("activeStates").getType());
        assertEquals(mekanism.api.math.FloatingLong.class, mekanism.common.content.network.EnergyNetwork.class
                .getDeclaredField("prevTransferAmount").getType());
    }

    @Test public void separatesSpsConsumptionFromAcceptedOutput() {
        ChemicalTotals totals = new ChemicalTotals();
        totals.removed(11);
        totals.inserted(false, 2, 0);
        assertEquals(0, totals.produced());
        totals.inserted(true, 2, 1);
        assertEquals(11, totals.consumed());
        assertEquals(1, totals.produced());
        totals.beginTick();
        assertEquals(0, totals.consumed());
        assertEquals(0, totals.produced());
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
