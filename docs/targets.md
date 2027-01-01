# Target and source audit

The [official version history](https://modrinth.com/mod/mekanism/versions) and [Maven catalogue](https://modmaven.dev/mekanism/Mekanism/maven-metadata.xml) establish upstream availability. This is separate from acceptance of the addon.

| Minecraft | Upstream release | Addon status |
| --- | --- | --- |
| Forge 1.12.2 | [9.8.3.390](https://github.com/mekanism/Mekanism/tree/9.8.3.390) | Legacy candidate with 24 instruments. Uses gas network emissions, infuser storage and native joules. |
| Forge 1.16.5 | [10.1.2.457](https://modmaven.dev/mekanism/Mekanism/1.16.5-10.1.2.457/Mekanism-1.16.5-10.1.2.457-sources.jar) | Legacy candidate with 39 instruments. Uses split chemical handlers and FloatingLong. |
| Forge 1.20.1 | [10.4.16.80](https://github.com/mekanism/Mekanism/tree/95b03e838aa94128596db42154a1527048372999) | Candidate. Targets the split chemical API and decimal joules. |
| NeoForge 1.21.1 | [10.7.20.86](https://github.com/mekanism/Mekanism/tree/bc6b1f0458500a696efffc1cee165329140b7038) | Candidate. Targets unified chemicals and integer joules. |
| Fabric 1.20.1 | No official release | The [unofficial port](https://modrinth.com/mod/mekanism-for-fabric) has beta versions only. The maintainer warns about instability and duplication. The transaction-based transfer path needs a separate adapter. |
| Fabric 1.21.1 | No official release | No compatible stable port identified. |
| Fabric or NeoForge 26.1.2 and 26.2 | No official release | No matching Mekanism artifact. A later 26.4.1 alpha cannot establish compatibility. |

All candidates depend on the specified Machinometry binary. Use the matching Java toolchain and Gradle wrapper. A local Maven build defaults to version 0.1.2. For a candidate repository, supply `-PmachinometryRepository` and `-PmachinometryVersion` to the platform build.

```sh
./gradlew -p platforms/neoforge-1.21.1 build
./gradlew -p platforms/neoforge-1.21.1 -PgameTests runGameTestServer
./gradlew -p platforms/forge-1.20.1 build
./gradlew -p platforms/forge-1.20.1 -PgameTests runGameTestServer
```

The GameTests exercise simulated insertion, partial acceptance, the full alarm and removal on a real basic chemical tank. A second fixture offers twenty mB through a pressurized tube to a tank with only three mB free and checks every sampled tick for retries. A basic smelting factory processes two cobblestone in parallel and checks active lanes, energy draw, completed cycles against the actual stone output, and idle readings. A Mekanism Generators reactor forms in the test world, consumes its fuel, accumulates waste and loses its structure when one casing is removed. The gauges must distinguish stopped operation from an unavailable target.

All four versions share three-arm tube and cable tests. An uninstrumented network first divides 12 mB of hydrogen between two empty tanks. After a probe is fitted to each arm, each must report the same 12 mB of network output for a second delivery. The two tanks must still receive 6 mB each. Removing the junction must separate the three networks. Removing an observed tube must make its reading unavailable. The fixture replaces both blocks and repeats the delivery. Repeat with 12 J and two energy cubes. This also checks straight horizontal and vertical collars, a disconnected end and an idle zero.

The modern suites also form a two-port Induction Matrix with one cell and one provider. They simulate and execute a charge and discharge at the native transfer limit, compare committed input and output with stored joules and Mekanism's configured FE conversion, then break a casing and check all four readings. The fixture repairs the casing and charges the rebuilt matrix. On Forge 1.20.1 and NeoForge 1.21.1, add `-PoffsetTests` with an offset-capable foundation to compare a wall panel against the adjacent capacity gauge across the entire cycle. Both ports remain accessible.

A working boiler turns 2,000 mB of water into steam. The test compares its tank with the sum of the measured production ticks. A two-blade industrial turbine must spin under steam, generate power, stop when drained and go unavailable when dismantled. A Digital Miner fixture checks access through the outer casing. The SPS fixture uses a real port and coil and supplies the configured energy and polonium for one mB of antimatter. The fixture splits the charge when the configured recipe permits, checks the native progress fraction, compares both transfer totals with the recipe and checks the one-second rate before and after expiry.

The fusion test forms a reactor and sets its plasma and burn state to isolate fuel accounting from laser ignition. The 8 mB/t setting is constrained by 2 mB of tritium. Verify 4 mB of fresh D-T synthesis and 7 mB of burn including 3 mB supplied premixed. Both rates must return to zero on starvation. The bio generator test checks the total joules per mB of bioethanol used and then fills its energy buffer to verify a zero reading.

Regenerate recipes with `python tools/generate.py`. The foundation workshop in `tools/models` generates native-resolution housings. Run `python tools/check_assets.py` to validate them.

## Legacy tests

Use the version-specific instructions for [1.12.2](../platforms/forge-1.12.2) and [1.16.5](../platforms/forge-1.16.5). Both have opt-in integrated-world fixtures. The dedicated GameTests and tank benchmark above apply to the 1.20.1 and 1.21.1 projects.

## Hook boundaries for 1.20.1 and 1.21.1

- Both versions of EnergyNetwork keep the result of tickEmit in a private prevTransferAmount field. Public getFlowInfo returns localized, rounded text. A read-only accessor retains native precision. Tube networks expose getPrevTransferAmount directly.
- FusionReactorMultiblockData.injectFuel synthesizes D-T fuel once per burning tick. Count its accepted insertion separately from the amount actually removed by burnFuel. These hooks exclude hohlraum contents and premixed imports from production.
- Wind, bio and gas generators each make one executed internal energy insertion per producing tick. Observe accepted joules after the call, ignoring preflight simulations. On 9.8 the corresponding writes use a clamped setEnergy call. The legacy transformer instruments only this direct write in each generator, including solar.
- SPSMultiblockData.tick may report fractional work without consuming a whole mB. Its private process method returns the actual input removed. The adapter records that return value and observes the single outputTank.insert call, preserving its original arguments, remainder and execution mode. The caller can immediately eject the output, which is why the storage reading cannot establish production. The SPS Cycle Progress Gauge uses getScaledProgress(), matching the native GUI. The rate window records the preceding completed tick once at the start of each SPS tick and resets on a time gap.
- A formed IMultiblock exposes matrix, boiler, evaporation, reactor, turbine and SPS data. No discovery scan or controller lookup through unloaded chunks is necessary. Optional Generators classes are isolated behind loader checks.
- QIO and transmitter displays share snapshots by object identity for one tick. QIO aggregate getters are used only for public frequencies. Security checks precede access to machine data.

For a headless benchmark add `-PfactoryBenchmark` to the server command. The test places upward-facing probes on 10, 100 and 1,000 chemical tanks in one growing layout. Each stage checks that every reading is available and records the built-in 100-tick server sample window after 50 warmup ticks. The reported heap includes the whole game process, and server tick cost includes tank simulation. The smaller stages can overlap the factory and reactor GameTests. Use an idle host and the same fixture set for comparisons. These figures do not measure client rendering or multiplayer traffic.

Maven dependency versions include the Mekanism build number. The loader reads three-component versions from the upstream manifests, so the minimum runtime versions are 10.4.16 and 10.7.20 respectively.

Save the server output to a fresh log and run `python tools/accept.py server.log`. Add `--benchmark` when the tank farm is enabled. The check requires a positive report of completed tests. Some loader failures leave the process exit code unchanged.

Use `python tools/check_jar.py ADDON.jar MEKANISM.jar GENERATORS.jar` on a release candidate to verify the loader's actual minimum versions, the required Mixin classes and the absence of test fixtures.

## Checking a legacy release archive

Use `python tools/check_legacy.py 1.12.2 <jar>` or `python tools/check_legacy.py 1.16.5 <jar>` to check the release archive. Supply the path to the reobfuscated binary. Recipes must match the source, including legacy recovery recipes that return the primary meter. The checker verifies matching blockstates, item models, block models, custom textures, mod metadata, license and test class exclusion. The 1.16.5 check also requires loot tables.

Add `--world-log <path>` to require the corresponding integrated-world success marker and a clean Gradle shutdown. Keep each launch in its own fresh log.
