# Machinometry: Mekanism

Follow your factory from pressurized tubes to the Supercritical Phase Shifter with mountable gauges and animated needles. Watch cable deliveries, compare Induction Matrix input with output and monitor a public QIO frequency. Set a redstone warning on reactor damage or use a comparator to track a waste tank.

## Chemical buffers

Compare three 64,000 mB tanks from the aisle. The oxygen tanks on the ends are a quarter and three quarters full. The hydrogen tank in the middle is half full.

![Chemical buffers](https://raw.githubusercontent.com/UpperMoon0/Machinometry-Mekanism/main/docs/gallery/room.png)

![Chemical Tank Gauges reading 16,000, 32,000 and 48,000 mB](https://raw.githubusercontent.com/UpperMoon0/Machinometry-Mekanism/main/docs/gallery/detail.png)

Right-click the **Chemical Tank Gauge** to open its settings. The screen shown here uses [OpenUI MC](https://github.com/UpperMoon0/OpenUI-MC).

![Chemical Tank Gauge settings in OpenUI MC](https://raw.githubusercontent.com/UpperMoon0/Machinometry-Mekanism/main/docs/gallery/ui.png)

### All 35 instrument faces

*NeoForge 1.21.1. This gallery uses Ponder example readings. The workshop and settings above show live machines.*

![All 35 instrument faces on NeoForge 1.21.1 with Ponder example readings](https://raw.githubusercontent.com/UpperMoon0/Machinometry-Mekanism/main/docs/gallery/faces.png)

## Switching readings at the crafting grid

Craft the first instrument in a row. Place it alone in any crafting grid to get the next one. Repeat to cycle back.

- Matrix Output Meter → Matrix Output FE Meter → Matrix Output Meter
- Antimatter Rate Meter → Chemical Production Meter → Antimatter Rate Meter on versions with both. The shared recipe uses an ultimate control circuit.
- Chemical Tank → Gas → Infusion → Pigment → Slurry → Chemical Tank on 1.16.5 and 1.20.1. On 1.12.2 cycle between Gas and Infusion. On 1.21.1 use the unified Chemical Tank Gauge.

Existing installations keep their readings and alarms. Conversions create a fresh item. Use an unconfigured spare if you want to preserve a setup.

## Using the instruments

Place the instrument against its target. Right-click to open settings and adjust the alarm.

Requires [Machinometry](https://github.com/UpperMoon0/Machinometry) and [Mekanism](https://www.curseforge.com/minecraft/mc-mods/mekanism) on the server and client. Add Mekanism Generators to monitor reactors, generators and turbines.

The catalogue follows the installed Mekanism generation. Minecraft 1.12.2 includes 24 instruments and 1.16.5 includes 39. Use the guide to check which chemical, reactor and factory readings your version supports.

[Instrument guide](https://github.com/UpperMoon0/Machinometry-Mekanism/blob/main/docs/instruments.md) · [NsTut Discord](https://discord.gg/4vD9WuT2As)

[GNU General Public License v3.0 only](https://github.com/UpperMoon0/Machinometry-Mekanism/blob/main/LICENSE)
