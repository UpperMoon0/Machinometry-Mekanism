# Changelog

## 0.0.3 — Unreleased

Added reversible crafting conversions. Placed instruments keep their existing IDs and alarm settings.

- Matrix Output Meter → Matrix Output FE Meter → Matrix Output Meter
- Antimatter Rate Meter → Chemical Production Meter → Antimatter Rate Meter on versions with both. The shared recipe uses an ultimate control circuit.
- Chemical Tank → Gas → Infusion → Pigment → Slurry → Chemical Tank on 1.16.5 and 1.20.1. On 1.12.2 cycle between Gas and Infusion. On 1.21.1 use the unified Chemical Tank Gauge.

## 0.0.2

- Require Machinometry 0.1.1 for the matching Minecraft version and loader.
- Distribute this version under GPL-3.0-only.

## 0.0.1

- Added housing-specific collision shapes, measurement scope for computer readings and support for rotating alarm outputs when pasting with the Gauge Configurator.
- Added split collars for tubes and cables. Renamed network meters to clarify that all branches share a reading. Existing blocks and settings keep their IDs.
- Distinguished electrical output from kinetic output and redesigned six instrument housings.

- Ponder builds seven multiblock assemblies layer by layer and shows connected chemical tubes and energy cables.
- Added read-only Lua access through the optional Machinometry computer interface.
- Replaced cropped mechanism symbols with full-size markings on the mounting plates. Added optional Ponder placement lessons and GuideME recipe pages on compatible versions.
- Added inventory help for every instrument using Mekanism’s own details and description keys.

- Differentiated relay, vessel, cooling and production meters with distinct front plates and rear fittings.
- Separated SPS cycle progress, one-second antimatter rate and per-tick chemical counters. Existing SPS processing and antimatter rate blocks keep their IDs. Check alarm settings after upgrading because the scales have changed.
- Added armored dials, cooling ribs and a control panel tutorial.
- Added mountable instruments for chemical storage, tube and cable emissions, induction matrices, factory processing, Digital Miners and QIO storage.
- Added reactor, generator, turbine, boiler, evaporation tower and SPS instruments.
- Added separate chemical type gauges for Mekanism 10.4 and unified chemical handling for 10.7.
- Added Forge candidates for 1.12.2 with 24 instruments and 1.16.5 with 39 instruments.
- Added Chemical Production and Consumption for D-T fuel and SPS conversions. The Fusion Injection Setting continues to display the configured limit.
- Extended Generator Output to wind, gas and bio generators and Factory Power to additional processing machines on Mekanism 10.
