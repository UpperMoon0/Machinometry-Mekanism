# Instrument guide

## Choosing a version

The full catalogue below describes Minecraft 1.20.1 and 1.21.1. Earlier versions have these differences.

- **1.16.5** uses the split gas, infusion, pigment and slurry system. Its 39 instruments include factory lane and cycle counters, cable emissions, SPS input and antimatter production.
- **1.12.2** provides the Gas Tank Gauge, Gas Network Output Meter for gas tubes, Infusion Tank Gauge for the Metallurgic Infuser, Energy Network Buffer and Output, Matrix Capacity, Matrix Input and Output, Matrix Output FE, Miner Target Count, Factory Power, Active Factory Lanes, Factory Cycles, Machine Activity, Boiler Temperature, Boiler Rate and Evaporation Rate. With Mekanism Generators it also offers Electrical Generator Output, Chemical Production and Consumption, Fusion Plasma Temperature, Fusion Injection Setting, Turbine Rotation and Estimated Turbine Production. The FE reading retains fractional values using the configured conversion ratio.

Mount the Miner Target Count gauge on the **outside** of the Digital Miner’s three-by-three footprint. It reads the controller through the casing. An unloaded controller or restricted machine gives no reading.

Attach the back of the gauge to the target. Use a formed casing or port for multiblocks. A meter marked per tick samples every game tick. Other displays sample every ten ticks. The average covers up to 60 available samples. Exact readings can exceed the scale of the needle.

## Chemical handling

| Instrument | What it shows |
| --- | --- |
| Chemical Production | On a fusion reactor, actual D-T fuel mixed from deuterium and tritium, in mB/t. On an SPS, antimatter accepted in the output tank. |
| Chemical Consumption | D-T fuel burned, including premixed fuel, or polonium consumed by an SPS, in mB/t. |
| Chemical Network Output | The pressurized tube network's most recent accepted emissions, in mB/t. Covers gas, infusion, pigment and slurry on 10.4. |
| Chemical Tank | The occupied amount and capacity of a chemical tank. On 10.7 it also totals chemical tanks inside a machine. Creative chemical tanks are excluded. |
| Gas Tank, Infusion Tank, Pigment Tank, Slurry Tank | Stored mB across machine tanks of the selected type in 10.4. Each view of a shared tank represents the same physical space. |
| Radioactive Content | Stored mB of material with the radiation attribute relative to total gas capacity in 10.4 or chemical capacity in 10.7. This measures volume only. It cannot indicate ambient exposure. |

## Electrical systems

| Instrument | What it shows |
| --- | --- |
| Energy Network Output | Joules sent by the universal cable network to acceptors during its last emission cycle. |
| Energy Network Buffer | Energy in the universal cable network as a fraction of buffer capacity. |
| Matrix Capacity | Stored joules relative to installed storage. |
| Matrix Input, Matrix Output | Independent last-tick input and output in J/t relative to the matrix transfer limit. |
| Matrix Output FE | The same outbound power and transfer limit as Matrix Output, converted using Mekanism’s Forge Energy settings when enabled. |
| Electrical Generator Output | J/t from solar, advanced solar and heat generators, or energy accepted into the internal buffer of a wind, bio or gas-burning generator. A full buffer can limit production. |

Choose **Matrix Output** for a Mekanism panel or **Matrix Output FE** to compare with an FE machine. Both observe one transfer. Adding their values would count it twice.

Flow values refer to the whole attached network. They do not measure an individual connection. A split or merge changes which network the instrument observes.

## Reactors and steam

The reactor, turbine and generator meters require Mekanism Generators.

| Instrument | What it shows |
| --- | --- |
| Fission Temperature | Reactor heat capacitor temperature, full scale 1,200 K. |
| Fission Burn | Fuel burned in mB/t relative to maximum burn rate. |
| Fission Damage | Reactor damage percentage, including damage above 100%. |
| Coolant Level | Stored water or chemical coolant relative to capacity. |
| Coolant Heating | The reactor's last boil rate in mB/t. This describes coolant heated inside the reactor. |
| Nuclear Waste | Waste retained in the reactor in mB. |
| Fusion Plasma | Plasma temperature in kelvin. |
| Fusion Injection Setting | Configured injection limit, in mB/t. Compare with Chemical Production to spot missing reactants or a full D-T tank. |
| Turbine Display Rotation | The turbine's animation speed as a percentage. The display follows Mekanism's update tolerance. |
| Turbine Production | Estimated J/t relative to maximum production. Mekanism truncates flow for its display, so this estimate can differ from energy added to the buffer. |
| Boiler Temperature, Boiler Rate | Thermoelectric boiler temperature in kelvin and the last boil rate in mB/t. |

## Processing and logistics

| Instrument | What it shows |
| --- | --- |
| Estimated Evaporation Rate | The tower's operating estimate in operations per tick. Recipe output size and integer rounding can change actual production. |
| SPS Cycle Progress | Mekanism’s own progress toward the next mB of antimatter, including partial work. The percentage wraps at completion. |
| Antimatter Rate | Antimatter accepted into the output tank over the last 20 complete SPS ticks, in mB/s. The gauge needs a full second of loaded ticks after a gap. |
| Antimatter Stock | Amount remaining in the SPS output tank and its capacity. |
| Factory Power | Native J/t draw on factories, chemical washers, isotopic centrifuges, rotary condensentrators, pigment mixers, antiprotonic nucleosynthesizers, electrolytic separators and chemical infusers. On 1.20.1 and 1.21.1 the resistive heater also reports its draw. |
| Active Factory Lanes | Lanes actively processing divided by installed lanes. Paused lanes are excluded. |
| Factory Cycles | Number of lanes that completed a cycle in the last tick. A cycle can process multiple recipe operations. |
| Machine Activity | Mekanism's active flag on machines that support it. |
| Miner Target Count | Targets found so far during a search, then the remaining block count. |
| QIO Storage, QIO Types | Item count and distinct type count against drive limits for a valid public frequency. |

A partially charged SPS can show 50% cycle progress and zero production. When the next mB of antimatter enters the output tank, **Chemical Production** shows that delivery for one tick. **Antimatter Rate** keeps it in the rolling total for one game second. **Antimatter Stock** can still be zero if another machine immediately removes the product. Use **Chemical Consumption** to measure the polonium spent in each tick.
