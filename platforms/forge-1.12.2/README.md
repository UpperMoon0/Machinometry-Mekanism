# Forge 1.12.2 candidate

Run the local Gradle 5.6.4 wrapper with Java 8. The build uses ForgeGradle 3.0.197, Forge 14.23.5.2864, MCP stable 39, the matching Machinometry binary and Mekanism [9.8.3.390](https://modrinth.com/mod/mekanism/version/KIzASRO5). The pinned Modrinth artifact has SHA-256 `17573e0c3b2ff9d071a719a06a84c8cd89ca26d1ea3bd7f6e9f3842c4df88ea1`.

The [legacy source](https://github.com/mekanism/Mekanism/tree/9.8.3.390) uses gas tanks and separate infuser storage. Install the gas gauge against a Gas Tank, the infusion gauge against a Metallurgic Infuser and the Chemical Flow Meter against a Pressurized Tube. The latter reads the gas network's last committed output. Factory draw comes from the machine's own last usage. The activity indicator reads the machine's active flag. A Universal Cable shows buffered joules. The legacy network's power getter scales the prior buffer and cannot establish transferred energy.

Other gauges read Induction Matrix capacity, input and output, boiler temperature and boiling rate, and thermal evaporation activity. Boiler heat is relative to ambient and is converted to kelvin through the upstream temperature unit. These twelve instruments form a subset of the modern catalogue.

Use `./gradlew -Psmoke runClient` in this directory to exercise simulated and partial gas transfers and target removal in a disposable flat world. Check for `MACHINOMETRY_MEKANISM_1122_TANK_PASS`. Build the distributable separately without the smoke property. Development launches use the official Forge Side enum to match the two network channels initialized by the pinned loader. This class stays outside the mod jar.
