"""Generate recipes and language data. Use the foundation workshop for models."""
import json
from pathlib import Path
import re

ROOT = Path(__file__).resolve().parents[1]
NAMESPACE = "machinometry_mekanism"
SHARED = ROOT / "shared/src/main"
ASSETS = SHARED / "resources/assets" / NAMESPACE
BLOCK = NAMESPACE + ":block/"
SPLIT = {"gas_tank", "infusion_tank", "pigment_tank", "slurry_tank"}
DIRECTIONS = dict(north={}, east={"y": 90}, south={"y": 180}, west={"y": 270},
                  up={"x": 270}, down={"x": 90})
# Each chassis has a distinct back, side profile and progression tier.
FAMILIES = [
    ("chemical", "#40e2d3", "basic", "alloy_infused"),
    ("power", "#fbaf53", "advanced", "alloy_infused"),
    ("reactor", "#ebef58", "elite", "alloy_reinforced"),
    ("thermal", "#fc7654", "advanced", "alloy_reinforced"),
    ("sps", "#d996ff", "ultimate", "alloy_atomic"),
    ("machine", "#60ccff", "basic", "ingot_steel"),
    ("qio", "#6c90ff", "ultimate", "ingot_refined_obsidian"),
]


def write(path, data):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(data, indent=2, ensure_ascii=False) + "\n", encoding="utf8")


def recipe(dial, circuit, alloy, index, neo):
    # Unique combinations of a calibrated sensor and the chassis circuit.
    sensor = ["iron_ingot", "gold_ingot", "copper_ingot", "quartz", "lapis_lazuli",
              "redstone", "amethyst_shard", "glowstone_dust"][index]
    parts = {"I": "mekanism:ingot_osmium", "G": "minecraft:glass_pane", "S": "minecraft:"+sensor,
             "C": "mekanism:"+circuit+"_control_circuit", "A": "mekanism:"+alloy,
             "R": "minecraft:comparator"}
    return {"type": "minecraft:crafting_shaped", "pattern": ["IGI", "ACS", "IRI"],
            "key": {k: {"item": v} for k, v in parts.items()},
            "result": {"id" if neo else "item": NAMESPACE+":"+dial, "count": 1}}


def main():
    targets = {
        "mount": "Mount on %s (%s)", "missing": "Requires Mekanism Generators",
        "conversion": "an SPS or fusion reactor",
        "tube": "a pressurized tube", "chemical": "a chemical tank", "cable": "a universal cable",
        "matrix": "an induction matrix", "generator": "a heat, solar, bio, gas or wind generator",
        "draw": "a factory or supported processing machine",
        "fission": "a fission reactor", "fusion": "a fusion reactor", "turbine": "an industrial turbine",
        "boiler": "a thermoelectric boiler", "tower": "a thermal evaporation plant",
        "sps": "a supercritical phase shifter", "factory": "a factory", "machine": "an activatable machine",
        "miner": "a digital miner", "qio": "a public QIO component",
    }
    lang = {"tooltip."+NAMESPACE+"."+key: value for key, value in targets.items()}
    dials = re.findall(r'^    ([A-Z_]+)\("([^"]+)", (\d+)\)', next(SHARED.rglob("Dial.java")).read_text(), re.M)
    assert len(dials) == 39
    labels = ("FLOW TANK GAS INFUSE DYE SLURRY RAD SEND BUFFER STORE IN OUT FE GEN TEMP BURN DAMAGE "
              "LEVEL HEAT WASTE PLASMA INJECT ROTOR POWER TEMP BOIL EVAP INPUT RATE STOCK "
              "DRAW LANES CYCLE RUN LEFT ITEMS TYPES").split()
    unlocks = {}
    for i, (name, unit, scale) in enumerate(dials):
        dial = name.lower()
        group = max(k for k, first in enumerate((0, 7, 14, 22, 27, 30, 35)) if i >= first)
        family, color, circuit, alloy = FAMILIES[group]
        index = i - (0, 7, 14, 22, 27, 30, 35)[group]
        if i >= 37:
            circuit, alloy, index = "elite", "alloy_atomic", i - 37
        label = name.replace("_", " ").title().replace("Qio", "QIO").replace("Sps", "SPS").replace(" Fe", " FE")
        label = {"sps_processing": "SPS Cycle Progress", "chemical_flow": "Chemical Tube Flow", "turbine_production": "Estimated Turbine Production", "evaporation_rate": "Estimated Evaporation Rate", "fusion_injection": "Fusion Injection Setting", "turbine_rotation": "Turbine Display Rotation", "factory_lanes": "Active Factory Lanes", "miner_remaining": "Miner Target Count"}.get(dial, label)
        lang["block."+NAMESPACE+"."+dial] = label + (" Meter" if unit.endswith(("/s", "/t")) else " Gauge")
        write(ASSETS / "models/item" / (dial+".json"), {"parent": BLOCK+dial})
        for platform in ("forge-1.20.1", "neoforge-1.21.1"):
            neo = platform.startswith("neo")
            if neo and dial in SPLIT:
                continue
            unlocks.setdefault((platform, circuit), []).append(NAMESPACE+":"+dial)
            root = ROOT / "platforms" / platform / "src/main/resources/data" / NAMESPACE
            write(root / ("recipe" if neo else "recipes") / (dial+".json"),
                  recipe(dial, circuit, alloy, index, neo))
            write(root / ("loot_table" if neo else "loot_tables") / "blocks" / (dial+".json"),
                  {"type": "minecraft:block", "pools": [{"rolls": 1, "conditions": [
                      {"condition": "minecraft:survives_explosion"}],
                      "entries": [{"type": "minecraft:item", "name": NAMESPACE+":"+dial}]}]})
    for (platform, circuit), recipes in unlocks.items():
        neo = platform.startswith("neo")
        root = ROOT / "platforms" / platform / "src/main/resources/data" / NAMESPACE
        item = "mekanism:"+circuit+"_control_circuit"
        write(root / ("advancement" if neo else "advancements") / "recipes" / (circuit+".json"),
              {"criteria": {"circuit": {"trigger": "minecraft:inventory_changed", "conditions": {
                  "items": [{"items": item if neo else [item]}]}}},
               "rewards": {"recipes": recipes}})
    write(ASSETS / "lang/en_us.json", lang)


if __name__ == "__main__":
    main()
