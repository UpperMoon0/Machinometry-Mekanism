"""Regenerate checked-in models, textures and recipes with Pillow and DejaVu Sans."""
import json
import math
from pathlib import Path
import re
from PIL import Image, ImageDraw, ImageFont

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


def box(a, b, material, front=None):
    faces = {d: {"texture": "#" + material} for d in DIRECTIONS}
    if front:
        faces["north"] = {"texture": "#" + front, "uv": [0, 0, 16, 16]}
    return {"from": a, "to": b, "faces": faces}


def chassis(family):
    elements = [
        box([2, 2, 2], [14, 14, 4], "trim", "face"),
        box([1, 1, 4], [15, 15, 6], "steel"),
        box([3, 3, 6], [13, 13, 14], "body"),
        box([2, 2, 14], [14, 14, 16], "steel"),
        box([6, 1, 2.5], [10, 2, 4], "lamp"),
    ]
    if family == "reactor":
        for z in (6.25, 9, 12):
            elements.append(box([1.5, 1.5, z], [14.5, 14.5, z+1], "trim"))
    if family == "thermal":
        for z in (6.25, 8, 10, 12):
            elements.append(box([2, 1, z], [14, 15, z+0.75], "steel"))
    if family == "qio":
        elements.append(box([7, 13, 6], [9, 15, 14], "accent"))
    for x in (1, 13):
        if family == "chemical":
            for y in (4, 10):
                elements.append(box([x, y, 6], [x+2, y+2, 14], "accent"))
        if family == "power":
            for z in (7, 9, 11):
                elements.append(box([x, 3, z], [x+2, 13, z+1], "accent"))
        if family == "machine":
            elements.append(box([x, 6, 6], [x+2, 10, 14], "steel"))
        if family == "sps":
            elements.append(box([x, 2, 6], [x+2, 14, 14], "accent"))
        if family == "qio":
            elements.append(box([x, 9, 6], [x+2, 11, 14], "trim"))
    return {"parent": "minecraft:block/block", "elements": elements,
            "textures": {"particle": "#steel", "body": "minecraft:block/deepslate_tiles",
                         "steel": "minecraft:block/polished_deepslate",
                         "trim": "minecraft:block/iron_block", "lamp": "minecraft:block/gray_concrete"}}


def face(path, label, unit, color):
    image = Image.new("RGB", (128, 128), "#1b292f")
    draw = ImageDraw.Draw(image)
    draw.rounded_rectangle((1, 1, 126, 126), 12, outline="#839499", width=3)
    draw.ellipse((6, 6, 121, 121), fill="#102127", outline=color, width=2)
    for x in (8, 119):
        for y in (8, 119):
            draw.ellipse((x-3, y-3, x+3, y+3), fill="#9eafb1")
            draw.line((x-2, y+2, x+2, y-2), fill="#263b40")
    for step in range(41):
        a = math.radians(step*6-120)
        def point(r):
            return (64+r*math.sin(a), 64-r*math.cos(a))
        major = step % 4 == 0
        draw.line([point(52), point(43 if major else 48)],
                  fill="#ff6649" if step >= 36 else "#ddf7f2", width=2 if major else 1)
    for y, size, text, ink in [(84, 12, label, color), (100, 13, unit, "#e1ecea")]:
        font = ImageFont.truetype("DejaVuSans-Bold.ttf", size)
        draw.text((64, y), text, font=font, fill=ink, anchor="mm")
    image.save(path)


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
        "tube": "a pressurized tube", "chemical": "a chemical tank", "cable": "a universal cable",
        "matrix": "an induction matrix", "generator": "a heat or solar generator",
        "fission": "a fission reactor", "fusion": "a fusion reactor", "turbine": "an industrial turbine",
        "boiler": "a thermoelectric boiler", "tower": "a thermal evaporation plant",
        "sps": "a supercritical phase shifter", "factory": "a factory", "machine": "an activatable machine",
        "miner": "a digital miner", "qio": "a public QIO component",
    }
    lang = {"tooltip."+NAMESPACE+"."+key: value for key, value in targets.items()}
    texture = ASSETS / "textures/block"
    texture.mkdir(parents=True, exist_ok=True)
    for family, color, _, _ in FAMILIES:
        Image.new("RGB", (16, 16), color).save(texture / (family+"_band.png"))
        write(ASSETS / "models/block" / (family+"_case.json"), chassis(family))
    dials = re.findall(r'^    ([A-Z_]+)\("([^"]+)", (\d+)\)', next(SHARED.rglob("Dial.java")).read_text(), re.M)
    assert len(dials) == 37
    labels = ("FLOW TANK GAS INFUSE DYE SLURRY RAD SEND BUFFER STORE IN OUT FE GEN TEMP BURN DAMAGE "
              "LEVEL HEAT WASTE PLASMA INJECT ROTOR POWER TEMP BOIL EVAP INPUT RATE STOCK "
              "DRAW LANES CYCLE RUN LEFT ITEMS TYPES").split()
    unlocks = {}
    for i, (name, unit, scale) in enumerate(dials):
        dial = name.lower()
        group = max(k for k, first in enumerate((0, 7, 14, 22, 27, 30, 35)) if i >= first)
        family, color, circuit, alloy = FAMILIES[group]
        index = i - (0, 7, 14, 22, 27, 30, 35)[group]
        label = name.replace("_", " ").title().replace("Qio", "QIO").replace("Sps", "SPS").replace(" Fe", " FE")
        label = {"turbine_production": "Estimated Turbine Production", "evaporation_rate": "Estimated Evaporation Rate", "fusion_injection": "Fusion Injection Setting", "turbine_rotation": "Turbine Display Rotation", "factory_lanes": "Active Factory Lanes", "miner_remaining": "Miner Target Count"}.get(dial, label)
        lang["block."+NAMESPACE+"."+dial] = label + (" Meter" if "/t" in unit else " Gauge")
        face(texture / (dial+".png"), labels[i], unit, color)
        write(ASSETS / "models/block" / (dial+".json"),
              {"parent": BLOCK+family+"_case", "textures": {"face": BLOCK+dial, "accent": BLOCK+family+"_band"}})
        write(ASSETS / "models/block" / (dial+"_alarm.json"),
              {"parent": BLOCK+dial, "textures": {"lamp": "minecraft:block/redstone_block"}})
        write(ASSETS / "models/item" / (dial+".json"), {"parent": BLOCK+dial})
        variants = {}
        for facing, rotation in DIRECTIONS.items():
            for power in ("true", "false"):
                variants[f"facing={facing},powered={power}"] = {
                    "model": BLOCK+dial+("_alarm" if power == "true" else ""), **rotation}
        write(ASSETS / "blockstates" / (dial+".json"), {"variants": variants})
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
