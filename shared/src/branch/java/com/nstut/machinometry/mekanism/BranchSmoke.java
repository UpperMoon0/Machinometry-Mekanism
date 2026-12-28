package com.nstut.machinometry.mekanism;

import com.nstut.machinometry.api.Reading;

/** Same native three-arm junction and two receivers on every Mekanism generation. */
abstract class BranchSmoke<P> {
    static final int END = 145;
    private long delivered;
    abstract P at(int x, int y, int z);
    abstract void transmitter(P pos);
    abstract void receiver(P pos);
    abstract void meter(P pos);
    abstract void remove(P pos);
    abstract Object network(P pos);
    abstract void supply(P pos, int amount);
    abstract long stored(P pos);
    abstract Reading reading(P pos);
    abstract NetworkMount.Clamp clamp(P pos);

    static void require(boolean ok, String message) {
        if (!ok) throw new AssertionError(message);
    }

    final void tick(int tick) {
        if (tick > END) return;
        P hub = at(0, 0, 0), left = at(-1, 0, 0), right = at(1, 0, 0), feed = at(0, 1, 0);
        P a = at(-2, 0, 0), b = at(2, 0, 0);
        P first = at(-1, 0, -1), second = at(1, 0, -1), third = at(0, 1, -1);
        if (tick == 1) {
            receiver(a);
            receiver(b);
            transmitter(hub);
            transmitter(left);
            transmitter(right);
            transmitter(feed);
            transmitter(at(0, 2, 0));
        } else if (tick == 20 || tick == 50 || tick == 125) {
            Object shared = network(feed);
            require(shared != null && network(left) == shared && network(right) == shared, "Arms disconnected");
            if (tick == 20) {
                supply(feed, 12);
            } else {
                require(clamp(first) == NetworkMount.Clamp.X && clamp(second) == NetworkMount.Clamp.X
                        && clamp(third) == NetworkMount.Clamp.Y, "Expected horizontal and vertical collars");
                require(reading(first).available() && reading(first).value().signum() == 0,
                        "Idle network should report zero");
                supply(feed, 12);
            }
        } else if (tick == 30) {
            require(stored(a) == 6 && stored(b) == 6, "Uninstrumented network did not divide supply");
            meter(first);
            meter(second);
            meter(third);
        } else if ((tick > 50 && tick <= 70) || tick > 125) {
            Reading one = reading(first), two = reading(second), three = reading(third);
            require(one.available() && two.available() && three.available(), "Missing branch sample");
            long amount = one.value().longValueExact();
            require(amount == two.value().longValueExact() && amount == three.value().longValueExact(),
                    "Branch readings disagree");
            delivered += amount;
            if (tick == 70 || tick == END) {
                long expected = tick == 70 ? 12 : 24;
                require(delivered == expected && stored(a) == 6 + expected / 2 && stored(b) == stored(a),
                        "Expected " + expected + " units of network output, read " + delivered
                                + " with receiver levels " + stored(a) + " and " + stored(b));
                if (tick == 70) remove(hub);
                else System.out.println("MACHINOMETRY_MEKANISM_BRANCHES_PASS");
            }
        } else if (tick == 88) {
            require(network(left) != network(right) && network(left) != network(feed)
                    && network(right) != network(feed), "Gauge bridged separated networks");
            require(clamp(first) == NetworkMount.Clamp.NONE, "Collar retained on disconnected end");
            remove(left);
        } else if (tick == 105) {
            require(!reading(first).available(), "Removed transmitter retained a reading");
            transmitter(left);
            transmitter(hub);
        }
    }
}
