# Machinometry: Mekanism

<img src="shared/src/main/resources/assets/machinometry_mekanism/logo.png" alt="Machinometry Mekanism gauge" width="96" align="right">

Mount a gauge on a factory, cable or reactor and see how it is behaving from the factory floor. Compare what an Induction Matrix takes in and sends out, catch a full waste tank or watch a Digital Miner work through its targets.

**Mod compatibility** — Install [Machinometry 0.1.2](https://github.com/UpperMoon0/Machinometry/releases/tag/v0.1.2), Mekanism and this add-on for the same Minecraft version and loader. Use CC: Tweaked to read a Matrix gauge from a computer. [Check versions](README.md#installation) · [HUD, computer and display options](https://github.com/UpperMoon0/Machinometry/blob/main/docs/compatibility.md)

[Build a control panel](docs/tutorial.md) · [Instrument guide](docs/instruments.md) · [Changelog](CHANGELOG.md) · [NsTut Discord](https://discord.gg/4vD9WuT2As)

## Chemical buffers

Compare three 64,000 mB tanks from the aisle. The oxygen tanks on the ends are a quarter and three quarters full. The hydrogen tank in the middle is half full.

![Chemical buffers](docs/gallery/room.png)

![Chemical Tank Gauges reading 16,000, 32,000 and 48,000 mB](docs/gallery/detail.png)

Right-click the **Chemical Tank Gauge** to open its settings. The screen shown here uses [OpenUI MC](https://github.com/UpperMoon0/OpenUI-MC).

![Chemical Tank Gauge settings in OpenUI MC](docs/gallery/ui.png)

### All 35 instrument faces

*NeoForge 1.21.1. This gallery uses Ponder example readings. The workshop and settings above show live machines.*

![All 35 instrument faces on NeoForge 1.21.1 with Ponder example readings](docs/gallery/faces.png)

## Selecting a reading

Craft the first gauge in each row. Right-click it with an empty hand, open **Readings**, choose a **Measurement** and press **Apply reading**. Choose a mode before linking an offset panel. Alarm settings are saved separately. A new alternate mode starts with its alarm off.

- Matrix Output → Matrix Output in FE
- Antimatter Rate → Chemical Production where both are available. Craft the ultimate circuit version.
- Chemical Tank → Gas → Infusion → Pigment → Slurry on 1.16.5 and 1.20.1. Use Gas → Infusion on 1.12.2. Use Chemical Tank on 1.21.1.

Old installations keep their reading and alarm. Craft a spare legacy variant alone to recover the primary gauge. This produces a fresh item.

Requires **Machinometry 0.1.2** or newer. Open **Readings** in the gauge settings to inspect recent samples. Under **Display**, choose **Diagnostic** or **Live value**, then press **Apply reading**. The Gauge Configurator copies the measurement, display and active alarm to compatible gauges. The needle and alarm keep using the live reading.

| Recent measurement | Instrument |
| --- | --- |
| Consecutive ticks at zero | Chemical Network Output Meter, Energy Network Output Meter, Matrix Input Meter, Matrix Output Meter, Electrical Generator Output Meter, Estimated Turbine Production Meter, Boiler Rate Meter, Estimated Evaporation Rate Meter, Coolant Heating Meter |
| Estimated seconds to full at net gain | Chemical Tank Gauge, Nuclear Waste Gauge, QIO Types Gauge |
| Estimated seconds to zero at net drain | Energy Network Buffer Gauge, Matrix Capacity Gauge, Coolant Level Gauge, Miner Target Count Gauge |
| Net change per game second | Fission Temperature Gauge, Fission Damage Gauge, Fusion Plasma Gauge, Boiler Temperature Gauge, Antimatter Stock Gauge, QIO Storage Gauge |
| Drop from the sampled peak | Fission Burn Meter, Turbine Display Rotation Gauge |
| Changes between consecutive readings | Fusion Injection Setting Meter |
| Ticks unchanged | SPS Cycle Progress Gauge |
| Highest sampled value | Factory Power Meter |
| Percentage of nonzero samples | Machine Activity Gauge |

Only supported instruments appear on each version. Durations cover the current sample window. Forecasts assume the observed net rate continues.

## Installation

This project is in development. The table lists the candidate builds and matching dependencies. Gameplay testing is still in progress.

| Minecraft | Loader | Java | Machinometry | Mekanism |
| --- | --- | --- | --- | --- |
| 1.12.2 | Forge 14.23.5.2864 | 8 | 0.1.2 | 9.8.3.390 |
| 1.16.5 | Forge 36.2.42 | 8 | 0.1.2 | 10.1.2.457 |
| 1.20.1 | Forge 47.3.12 | 17 | 0.1.2 | 10.4.16.80 |
| 1.21.1 | NeoForge 21.1.240 | 21 | 0.1.2 | 10.7.20.86 |

Install matching builds of [Machinometry](https://github.com/UpperMoon0/Machinometry), [Mekanism](https://modrinth.com/mod/mekanism) and this addon on both server and client. For reactors, turbines and generators, include the matching Mekanism Generators module. The other Machinometry addons are independent.

Earlier versions offer smaller catalogues. [Forge 1.12.2](platforms/forge-1.12.2) has 24 instruments for gas, infusion, factory operations, activity, cables, matrices, miners, boilers, evaporation, generators, fusion and turbines. [Forge 1.16.5](platforms/forge-1.16.5) has 39, including separate chemical types, reactor instruments and public QIO storage. The [instrument guide](docs/instruments.md) lists the differences.

## Inventory help

![Chemical Tank Gauge tooltip before and after holding Left Shift and Shift + N](docs/tooltip-keys.png)

Hover over any meter or gauge. Hold **Left Shift** for the mounting point, unit and alarm control. Hold **Shift + N** to see what the reading means. The prompts follow your Mekanism key bindings, even if you change them. On Minecraft 1.12.2 use **Sneak** for details and **Sneak + Mode Switch** for the description (normally **Shift + M**).

Hover over the instrument and hold **W** for a Ponder placement lesson or **G** for a GuideME page with its recipe. Both viewers are optional. The dial reads the attached machine or network without moving resources. Check the [guide availability table](https://github.com/UpperMoon0/Machinometry#in-game-help) for your loader.

![GuideME shows placement and the crafting recipe for the Chemical Tank Gauge](docs/workshop-guide.png)

## First reading

1. Craft a Chemical Tank Gauge or, on 1.12.2, a Gas Tank Gauge. The recipe book or a recipe viewer shows the arrangement.
2. Place the gauge against the side of a public basic chemical tank or a 1.12.2 gas tank. The dial faces away from the tank. Fill it with hydrogen.
3. Right-click the gauge to open settings. Choose the alarm threshold and which faces send power. Turn the alarm off to keep only the comparator output.
4. Connect a comparator for a signal from 0 to 15. The direct redstone signal activates at the threshold, which starts at 100%.

### Keep service faces open

Choose a free casing away from ports and controllers. On a Thermal Evaporation Plant, use a plain wall block, including on Forge 1.12.2. On a Digital Miner, choose a front corner to keep the top feed, upper rear ejection and power inputs accessible. Leave QIO importer and exporter inventories directly behind the device.

Leave generator sockets and the sky above solar panels open. A heat generator can lose production if a panel replaces a lava source. Right-click air with the Gauge Configurator and choose **Link machine**. Crouch-use the machine with the tool, then use it normally on a separate panel within eight blocks and 30 seconds. This keeps every adjacent cell available.

On a matrix, place both meters on ordinary Induction Casing. Each reads the entire formed matrix, so you can keep the ports free. Simultaneous charging and discharge can produce a steady stored amount while both meters show activity.

On a fusion reactor, compare the Fusion Injection Setting with Chemical Production and Chemical Consumption. If the limit is 8 mB/t and only 2 mB of tritium is available, the reactor can mix at most 4 mB of D-T fuel that tick. Extra premixed fuel can raise consumption above 4 mB. For delivery through tubes, use Chemical Network Output.

## Monitoring a branch

Fit a Chemical Network Output Meter to a straight Pressurized Tube, or an Energy Network Output Meter to a Universal Cable. Keep the original transmitter in place. The collar reads the entire connected network, including other branches. Use the [two-consumer example](docs/tutorial.md#check-the-scope-of-a-network-meter) to check your setup.

## Troubleshooting

- **Missing needle** — Check that the target is directly behind the gauge, loaded, public and formed. A disconnected target has no available reading. A stationary needle at the start of the scale is a valid zero.
- **Same reading on multiple cables** — All cables in a network report its total. Never add these readings together.
- **No gas or pigment gauge** — Mekanism 10.7 uses a shared chemical system. Use the Chemical Tank Gauge.
- **Unexpected feedback** — A direct redstone alarm can affect an adjacent machine configured for redstone control. Disable the alarm or change the machine's control mode.

![Induction Matrix with a Matrix Output FE Meter on its front casing](docs/workshop-lesson.png)

## Computers

Read these instruments from Lua with the optional [Machinometry computer interface](https://github.com/UpperMoon0/Machinometry/blob/main/docs/computers.md). The computer reads the same server sample as the dial.

## License

[GNU General Public License v3.0 only](LICENSE) (GPL-3.0-only).
