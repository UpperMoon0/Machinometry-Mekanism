# Forge 1.16.5 candidate

Use the matching Machinometry binary and Mekanism 10.1.2.457. The matching Mekanism Generators module provides the generator, reactor and turbine targets. Both mods run on Java 8. Build with Gradle 8.14.3, ForgeGradle 6.0.43 and JDK 17. Forge 36.2.42 uses official 1.16.5 mappings. Supply a Java 8 toolchain for the client.

The 31 instruments cover the four split chemical handlers, combined chemical tank, radioactive contents, tube transfers, cable buffers, Induction Matrix, factory power, machine activity, public QIO frequencies, SPS antimatter stock, boiler, evaporation plant, generators, reactors and turbine. Separate active-lane and completion counters, cable flow, SPS input and output rates, and miner progress are absent. Those observations need independent validation against the legacy machine internals.

The [published sources](https://modmaven.dev/mekanism/Mekanism/1.16.5-10.1.2.457/Mekanism-1.16.5-10.1.2.457-sources.jar) expose the tube network's committed transfer count and the factory's last usage. The four views on a single chemical tank share one capacity. The combined gauge selects the active view. The matrix conversion uses the configured Forge energy conversion. The evaporation rate is an operating estimate. Turbine rotation uses Mekanism's display value. Private networks and creative tanks give no reading.

Run the client fixture from the repository root with `./gradlew -p platforms/forge-1.16.5 -Psmoke runClient`. It creates a fresh flat world, tests a gas insert against a real tank and smelts two cobblestone in parallel. Require the marker `MACHINOMETRY_MEKANISM_1165_TANK_FACTORY_PASS`. Build the distributable separately without the smoke property.
