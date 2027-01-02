# Machinometry: Mekanism

Follow your factory from pressurized tubes to the Supercritical Phase Shifter with mountable gauges and animated needles. Watch cable deliveries, compare Induction Matrix input with output and monitor a public QIO frequency. Set a redstone warning on reactor damage or use a comparator to track a waste tank.

**Mod compatibility** — Install [Machinometry 0.1.2](https://github.com/UpperMoon0/Machinometry/releases/tag/v0.1.2), Mekanism and this add-on for the same Minecraft version and loader. Use CC: Tweaked to read a Matrix gauge from a computer. [Check versions](https://github.com/UpperMoon0/Machinometry-Mekanism/blob/main/README.md#installation) · [HUD, computer and display options](https://github.com/UpperMoon0/Machinometry/blob/main/docs/compatibility.md)

[![Watch the Machinometry trailer on YouTube](https://i.ytimg.com/vi/eMo6mSLYGQw/maxresdefault.jpg)](https://www.youtube.com/watch?v=eMo6mSLYGQw)

[Watch the Machinometry trailer on YouTube](https://www.youtube.com/watch?v=eMo6mSLYGQw)

## Chemical buffers

Compare three 64,000 mB tanks from the aisle. The oxygen tanks on the ends are a quarter and three quarters full. The hydrogen tank in the middle is half full.

![Chemical buffers](https://raw.githubusercontent.com/UpperMoon0/Machinometry-Mekanism/main/docs/gallery/room.png)

![Chemical Tank Gauges reading 16,000, 32,000 and 48,000 mB](https://raw.githubusercontent.com/UpperMoon0/Machinometry-Mekanism/main/docs/gallery/detail.png)

Right-click the **Chemical Tank Gauge** to open its settings. The screen shown here uses [OpenUI MC](https://github.com/UpperMoon0/OpenUI-MC).

![Chemical Tank Gauge settings in OpenUI MC](https://raw.githubusercontent.com/UpperMoon0/Machinometry-Mekanism/main/docs/gallery/ui.png)

### All 35 instrument faces

*NeoForge 1.21.1. This gallery uses Ponder example readings. The workshop and settings above show live machines.*

![All 35 instrument faces on NeoForge 1.21.1 with Ponder example readings](https://raw.githubusercontent.com/UpperMoon0/Machinometry-Mekanism/main/docs/gallery/faces.png)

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

## Using the instruments

Place the instrument against its target. Right-click to open settings and adjust the alarm.

Requires [Machinometry](https://github.com/UpperMoon0/Machinometry) and [Mekanism](https://www.curseforge.com/minecraft/mc-mods/mekanism) on the server and client. Add Mekanism Generators to monitor reactors, generators and turbines.

The catalogue follows the installed Mekanism generation. Minecraft 1.12.2 includes 24 instruments and 1.16.5 includes 39. Use the guide to check which chemical, reactor and factory readings your version supports.

## Documentation and support

- [Instrument guide](https://github.com/UpperMoon0/Machinometry-Mekanism/blob/main/docs/instruments.md)
- [Join the Discord community](https://discord.gg/4vD9WuT2As)
- [Report bugs on GitHub](https://github.com/UpperMoon0/Machinometry-Mekanism/issues)

[GNU General Public License v3.0 only](https://github.com/UpperMoon0/Machinometry-Mekanism/blob/main/LICENSE)
