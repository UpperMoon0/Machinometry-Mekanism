# Machinometry: Mekanism

Mount a gauge on a factory, cable or reactor and see how it is behaving from the factory floor. Compare what an Induction Matrix takes in and sends out, catch a full waste tank or watch a Digital Miner work through its targets.

[Instrument guide](docs/instruments.md) · [Changelog](CHANGELOG.md) · [NsTut Discord](https://discord.gg/4vD9WuT2As)

![Six working gauges for shaft speed, ME cell occupancy, bytes, crafting CPUs, chemical volume and storage network activity](docs/workshop.png)

*Create, Applied Energistics 2, Mekanism and Refined Storage instruments running together on NeoForge 1.21.1.*

## Installation

This project is in development. No combination has completed gameplay acceptance yet. The table lists the dependency versions selected for testing.

| Minecraft | Loader | Java | Machinometry | Mekanism |
| --- | --- | --- | --- | --- |
| 1.20.1 | Forge 47.3.12 | 17 | 0.1.0 | 10.4.16.80 |
| 1.21.1 | NeoForge 21.1.240 | 21 | 0.1.0 | 10.7.20.86 |

Install matching builds of [Machinometry](https://github.com/UpperMoon0/Machinometry), [Mekanism](https://modrinth.com/mod/mekanism) and this addon on both server and client. For reactors, turbines and generators, include the matching Mekanism Generators module. The other Machinometry addons are independent.

## First reading

1. Craft a Chemical Tank Gauge with osmium, glass, a comparator, a basic circuit, infused alloy and gold. The recipe book or a recipe viewer shows the arrangement.
2. Place the gauge against the side of a public basic chemical tank. The dial faces away from the tank. Fill it with hydrogen.
3. Use the gauge to inspect the exact amount, recent mean and alarm threshold. Sneak and use it to change the threshold in ten percentage point steps. Zero disables the alarm.
4. Connect a comparator for a signal from 0 to 15. The warning lamp and direct redstone signal activate at the threshold, which starts at 100%.

On a matrix, put an input meter on one port and an output meter on another. Simultaneous charging and discharge can produce a steady stored amount while both meters show activity.

## Troubleshooting

- **Missing needle** — Check that the target is directly behind the gauge, loaded, public and formed. A disconnected target has no available reading. A stationary needle at the start of the scale is a valid zero.
- **Same reading on multiple cables** — All cables in a network report its total. Never add these readings together.
- **No gas or pigment gauge** — Mekanism 10.7 uses a shared chemical system. Use the Chemical Tank Gauge.
- **Unexpected feedback** — A direct redstone alarm can affect an adjacent machine configured for redstone control. Disable the alarm or change the machine's control mode.

Distributed under the [MIT license](LICENSE).
