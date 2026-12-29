<img src="shared/src/main/resources/assets/machinometry_mekanism/logo.png" alt="Machinometry Mekanism gauge" width="96" align="right">

# Machinometry: Mekanism

Mount a gauge on a factory, cable or reactor and see how it is behaving from the factory floor. Compare what an Induction Matrix takes in and sends out, catch a full waste tank or watch a Digital Miner work through its targets.

[Build a control panel](docs/tutorial.md) · [Instrument guide](docs/instruments.md) · [Changelog](CHANGELOG.md) · [NsTut Discord](https://discord.gg/4vD9WuT2As)

![Six working gauges for shaft speed, ME cell occupancy, bytes, crafting CPUs, chemical volume and storage network activity](docs/workshop.png)

*Create, Applied Energistics 2, Mekanism and Refined Storage instruments running together on NeoForge 1.21.1.*

## Installation

This project is in development. The table lists the candidate builds and matching dependencies. Gameplay testing is still in progress.

| Minecraft | Loader | Java | Machinometry | Mekanism |
| --- | --- | --- | --- | --- |
| 1.12.2 | Forge 14.23.5.2864 | 8 | 0.1.0 | 9.8.3.390 |
| 1.16.5 | Forge 36.2.42 | 8 | 0.1.0 | 10.1.2.457 |
| 1.20.1 | Forge 47.3.12 | 17 | 0.1.0 | 10.4.16.80 |
| 1.21.1 | NeoForge 21.1.240 | 21 | 0.1.0 | 10.7.20.86 |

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
3. Right-click the gauge with an empty hand to open settings. Choose the alarm threshold and which faces send power. Turn the alarm off to keep only the comparator output.
4. Connect a comparator for a signal from 0 to 15. The direct redstone signal activates at the threshold, which starts at 100%.

### Keep service faces open

Choose a free casing away from ports and controllers. On a Thermal Evaporation Plant, use a plain wall block, including on Forge 1.12.2. On a Digital Miner, choose a front corner to keep the top feed, upper rear ejection and power inputs accessible. Leave QIO importer and exporter inventories directly behind the device.

Leave generator sockets and the sky above solar panels open. A heat generator can lose production if a panel replaces a lava source. With a foundation that supports offset mounting, crouch-use the Gauge Configurator on the machine, then use it normally on a separate panel within eight blocks and 30 seconds. This keeps every adjacent cell available.

On a matrix, place both meters on ordinary Induction Casing. Each reads the entire formed matrix, so you can keep the ports free. Simultaneous charging and discharge can produce a steady stored amount while both meters show activity.

On a fusion reactor, compare the Fusion Injection Setting with Chemical Production and Chemical Consumption. If the limit is 8 mB/t and only 2 mB of tritium is available, the reactor can mix at most 4 mB of D-T fuel that tick. Extra premixed fuel can raise consumption above 4 mB. For delivery through tubes, use Chemical Network Output.

## Monitoring a branch

Fit a Chemical Network Output Meter to a straight Pressurized Tube, or an Energy Network Output Meter to a Universal Cable. Keep the original transmitter in place. The collar reads the entire connected network, including other branches. Use the [two-consumer example](docs/tutorial.md#check-the-scope-of-a-network-meter) to check your setup.

## Troubleshooting

- **Missing needle** — Check that the target is directly behind the gauge, loaded, public and formed. A disconnected target has no available reading. A stationary needle at the start of the scale is a valid zero.
- **Same reading on multiple cables** — All cables in a network report its total. Never add these readings together.
- **No gas or pigment gauge** — Mekanism 10.7 uses a shared chemical system. Use the Chemical Tank Gauge.
- **Unexpected feedback** — A direct redstone alarm can affect an adjacent machine configured for redstone control. Disable the alarm or change the machine's control mode.

Distributed under the [MIT license](LICENSE).

![Induction Matrix with a Matrix Output FE Meter on its front casing](docs/workshop-lesson.png)

## Computers

Read these instruments from Lua with the optional [Machinometry computer interface](https://github.com/UpperMoon0/Machinometry/blob/feat/integration-api/docs/computers.md). The computer reads the same server sample as the dial.
