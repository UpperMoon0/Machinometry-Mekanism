# Build a Mekanism control panel

Start with one tank and a warning lamp. Then add a second dial where you can see it from the factory floor. The [instrument guide](instruments.md) lists compatible machines and the units on each dial.

![The green scale shows a Chemical Tank Gauge reading 32,000 mB, half the capacity of this tank.](workshop.png)

*The green scale shows a Chemical Tank Gauge reading 32,000 mB, half the capacity of this tank.*

## 1. Light a lamp at half capacity

Bring a normal, public tank, two matching gauges, a compass and a redstone lamp. A creative tank has no useful fill percentage.

| Minecraft | Tank | Gauge |
| --- | --- | --- |
| 1.12.2 | Gas Tank | Gas Tank Gauge |
| 1.16.5 and 1.20.1 | Chemical Tank holding hydrogen | Chemical Tank Gauge or Gas Tank Gauge |
| 1.21.1 | Chemical Tank holding hydrogen | Chemical Tank Gauge |

1. Place the first gauge on the tank. Face the display and right-click with an empty hand. An empty, connected tank should show zero and a capacity. If the needle is hidden, check the tank’s access settings and the block immediately behind the dial.
2. Put the other gauge on a wall within 64 blocks. Hold the compass in your main hand. Use it on the tank gauge, then on the wall gauge within 1,200 game ticks, about a minute. Inspect the wall gauge with an empty hand to check the source coordinates.
3. Sneak and right-click the wall gauge with an empty hand until its alarm reads **50%**. The first click from the default 100% disables the alarm. Keep clicking through 10%, 20% and so on. Place the lamp next to the wall gauge.
4. Feed hydrogen into the tank. The wall lamp should turn on when the amount reaches half the capacity. The local alarm still has its original setting. Drain some hydrogen and watch the wall lamp turn off.

For a tank that holds 64,000 mB, the lamp comes on at 32,000 mB. A comparator reading the same dial gives **7** at exactly half and **15** at full capacity. The alarm uses the exact fraction before the comparator rounds down.

Keep both chunks ticking. A hidden needle at the wall means the reading is unavailable, even if the lamp is off. Use the compass on the wall gauge to unlink it. If you replace the source gauge, unlink the receiver and repeat step 2.

## 2. Trace a slow factory

Run a smelting factory with cobblestone in two lanes and room for the stone. Mount the following instruments on free sides. Disconnect alarm wiring during diagnosis so the readings cannot switch the machine off.

| Mount | Instrument | What to look for |
| --- | --- | --- |
| Universal Cable supplying the factory | Cable Flow Meter | Energy delivered across the entire cable network, in J/t |
| Factory | Factory Power Meter | Energy this machine used during the tick |
| Factory | Active Factory Lanes Gauge | Lanes actually working out of all installed lanes |
| Factory | Factory Cycles Meter | Lanes that finished a cycle in the last tick |

On 1.12.2, look for **Factory Lane Gauge** and **Factory Cycle Meter**.

A factory can draw power for many ticks before a cycle finishes. Right-click the cycles meter and check the recent maximum in brackets to catch a short pulse. If cable flow stays high while the factory draws nothing, check its inputs, output space and redstone mode. Other machines on that cable can account for the flow.

## 3. Compare fuel mixing and burn

On an existing, formed fusion reactor from Mekanism Generators, place **Chemical Production Meter** and **Chemical Consumption Meter** on separate casing blocks. The first shows D-T fuel mixed in the reactor. The second shows fuel burned, including premixed fuel.

With an injection setting of 8 mB/t and just 2 mB of tritium available, the reactor can mix at most 4 mB that tick. A burn reading of 7 mB is possible if the fuel tank also supplied premixed fuel. Check the tank before diagnosing an incorrect reading.

For fuel delivered through a tube network, put **Chemical Tube Flow Meter** on a pressurized tube. Each dial on that network sees the same emissions. Counting those readings twice would overstate delivery.
