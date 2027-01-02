# Build a Mekanism control panel

Start with a tank and a warning lamp. The [instrument guide](instruments.md) lists compatible machines and units.

![The green scale shows a Chemical Tank Gauge reading 32,000 mB, half the capacity of this tank.](workshop.png)

*The green scale shows a Chemical Tank Gauge reading 32,000 mB, half the capacity of this tank.*

## 1. Light a lamp at half capacity

Bring a public tank, a matching gauge and a redstone lamp. A creative tank has no useful fill percentage.

| Minecraft | Tank | Gauge |
| --- | --- | --- |
| 1.12.2 | Gas Tank | Gas Tank Gauge |
| 1.16.5 and 1.20.1 | Chemical Tank holding hydrogen | Chemical Tank Gauge, optionally switched to Gas in **Readings** |
| 1.21.1 | Chemical Tank holding hydrogen | Chemical Tank Gauge |

1. Place the first gauge on the tank. An empty, connected tank should show the needle at zero. If the needle is hidden, check the tank’s access settings and the block immediately behind the dial.
2. Right-click the gauge to open settings. Set the threshold to **50%** and select **Apply** if shown. Place the lamp beside it.
3. Feed hydrogen into the tank. The lamp should turn on at half capacity. Drain some hydrogen and watch it turn off.

For a tank that holds 64,000 mB, the lamp comes on at 32,000 mB. A comparator reading the same dial gives **7** at exactly half and **15** at full capacity. The alarm uses the exact fraction before the comparator rounds down.

With Machinometry: Create and Create 6 on Minecraft 1.20.1 or 1.21.1, you can show a reading from any Machinometry instrument on a Display Board.

1. Mount the gauge on its machine and check that the needle is visible.
2. Assemble a Display Board and drive it with a spinning cogwheel.
3. Hold a Display Link and right-click the board to select the destination.
4. Without sneaking, place the link on a free face of the gauge. Open the link, choose **Instrument Reading**, select a row and confirm.

The link refreshes once per second. Two dashes mean the reading is unavailable. Keep the gauge, machine and display loaded and within Create’s link range. For a warning lamp, use the alarm output at the gauge.

## 2. Trace a slow factory

Run a smelting factory with cobblestone in two lanes and room for the stone. Mount the following instruments on free sides. Disconnect alarm wiring during diagnosis so the readings cannot switch the machine off.

| Mount | Instrument | What to look for |
| --- | --- | --- |
| Universal Cable supplying the factory | Energy Network Output Meter | Energy delivered across the entire cable network, in J/t |
| Factory | Factory Power Meter | Energy this machine used during the tick |
| Factory | Active Factory Lanes Gauge | Lanes actually working out of all installed lanes |
| Factory | Factory Cycles Meter | Lanes that finished a cycle in the last tick |

On 1.12.2, look for **Factory Lane Gauge** and **Factory Cycle Meter**.

A factory can draw power for many ticks before a cycle finishes. To catch a short pulse, open the cycles meter settings, select latch mode and set the alarm to trigger above zero. If cable flow stays high while the factory draws nothing, check its inputs, output space and redstone mode. Other machines on that cable can account for the flow.

## 3. Compare fuel mixing and burn

On an existing, formed fusion reactor from Mekanism Generators, place **Chemical Consumption Meter** on one casing block. On 1.16.5 and newer, place **Antimatter Rate Meter** on another and open **Readings** to select **Chemical Production**. On 1.12.2 place the **Chemical Production Meter** directly. Production shows D-T fuel mixed in the reactor. Consumption shows fuel burned, including premixed fuel.

With an injection setting of 8 mB/t and just 2 mB of tritium available, the reactor can mix at most 4 mB that tick. A burn reading of 7 mB is possible if the fuel tank also supplied premixed fuel. Check the tank before diagnosing an incorrect reading.

For fuel delivered through a tube network, put **Chemical Network Output Meter** on a pressurized tube. Each dial on that network sees the same emissions. Counting those readings twice would overstate delivery.


## Check the scope of a network meter

Attach an Energy Network Output Meter to a straight Universal Cable before a branch. Put another on a straight segment after the branch. Power two consumers from the same cable network. Both meters report the total delivered to the consumers. Stop one consumer and compare both readings again. Adding the readings would count the same deliveries twice.

The collar wraps around a straight transmitter without breaking the line. A bend or junction leaves the pickup flat. Adjacent probes on one segment share a collar. The Chemical Network Output Meter works the same way on Pressurized Tubes. On Minecraft 1.12.2 look for the Gas Network Output Meter.
