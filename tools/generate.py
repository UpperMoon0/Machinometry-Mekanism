"""Generate recipes and language data. Use the foundation workshop for models."""
import json
from pathlib import Path
from mode_recipes import apply_cycles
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
    help_text = json.loads((ROOT / "tools/tooltips.json").read_text(encoding="utf8"))
    prefix = "tooltip." + NAMESPACE + "."
    lang = {prefix + "missing": "Requires Mekanism Generators",
            prefix + "unit": "Display unit: %s",
            prefix + "alarm": "Right-click to open alarm settings."}
    dials = re.findall(r'^    ([A-Z_]+)\("([^"]+)", (\d+)\)', next(SHARED.rglob("Dial.java")).read_text(), re.M)
    assert len(dials) == 39 and set(help_text) == {name.lower() for name, _, _ in dials}
    labels = ("FLOW TANK GAS INFUSE DYE SLURRY RAD SEND BUFFER STORE IN OUT FE GEN TEMP BURN DAMAGE "
              "LEVEL HEAT WASTE PLASMA INJECT ROTOR POWER TEMP BOIL EVAP INPUT RATE STOCK "
              "DRAW LANES CYCLE RUN LEFT ITEMS TYPES").split()
    unlocks = {}
    for i, (name, unit, scale) in enumerate(dials):
        dial = name.lower()
        lang[prefix + dial + ".mount"], lang[prefix + dial + ".description"] = help_text[dial]
        group = max(k for k, first in enumerate((0, 7, 14, 22, 27, 30, 35)) if i >= first)
        family, color, circuit, alloy = FAMILIES[group]
        index = i - (0, 7, 14, 22, 27, 30, 35)[group]
        if i >= 37:
            circuit, alloy, index = "elite", "alloy_atomic", i - 37
        label = name.replace("_", " ").title().replace("Qio", "QIO").replace("Sps", "SPS").replace(" Fe", " FE")
        label = {"sps_processing": "SPS Cycle Progress", "chemical_flow": "Chemical Network Output",
                 "cable_flow": "Energy Network Output", "cable_buffer": "Energy Network Buffer",
                 "generator_output": "Electrical Generator Output", "turbine_production": "Estimated Turbine Production", "evaporation_rate": "Estimated Evaporation Rate", "fusion_injection": "Fusion Injection Setting", "turbine_rotation": "Turbine Display Rotation", "factory_lanes": "Active Factory Lanes", "miner_remaining": "Miner Target Count"}.get(dial, label)
        lang["block."+NAMESPACE+"."+dial] = label + (" Meter" if unit.endswith(("/s", "/t")) else " Gauge")
        scene = "machinometry.ponder.machinometry_mekanism_" + dial
        lang[scene + ".header"] = lang["block."+NAMESPACE+"."+dial]
        lang[scene + ".text_1"], lang[scene + ".text_2"] = help_text[dial]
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

    # Preserve legacy block names and emit only entries supported by Mekanism 9.
    legacy = ROOT / "platforms/forge-1.12.2/src/main/resources/assets" / NAMESPACE
    locale = legacy / "lang/en_us.lang"
    entries = [line for line in locale.read_text(encoding="utf8").splitlines() if not line.startswith(prefix)]
    entries.extend(prefix + key + "=" + value for key, value in {
        "missing": lang[prefix + "missing"], "unit": lang[prefix + "unit"], "alarm": lang[prefix + "alarm"],
        "details": "Hold %s for details.", "description": "Hold %s + %s for a description."
    }.items())
    legacy_help = dict(help_text)
    legacy_help.update({
        "chemical_production": ("Use a Fusion Reactor Frame. Keep the laser path and ports clear.", "Shows D-T fuel mixed by the reactor in mB/t."),
        "chemical_consumption": ("Use a Fusion Reactor Frame. Keep the laser path and ports clear.", "Shows D-T fuel burned by the reactor in mB/t."),
        "chemical_flow": (help_text["chemical_flow"][0], "Counts gas accepted across the whole network in mB/t. Branches share one reading."),
        "evaporation_rate": ("Use a formed Thermal Evaporation Block. Leave the controller accessible.", help_text["evaporation_rate"][1])
    })
    for recipe_file in sorted((legacy / "recipes").glob("*.json")):
        dial = recipe_file.stem
        if dial.startswith("cycle_"):
            continue
        mount, description = legacy_help[dial]
        entries.extend([prefix + dial + ".mount=" + mount, prefix + dial + ".description=" + description])
    locale.write_text("\n".join(entries) + "\n", encoding="utf8")


if __name__ == "__main__":
    main()

    apply_cycles(write=True)
