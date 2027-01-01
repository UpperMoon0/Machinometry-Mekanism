"""Check both published resource trees without needing a Minecraft installation."""
import json
from pathlib import Path
from mode_recipes import apply_cycles

root = Path(__file__).resolve().parents[1]
assets = root / "shared/src/main/resources/assets/machinometry_mekanism"


def load(path):
    return json.loads(path.read_text(encoding="utf8"))


def model_family(ref):
    assert ref.startswith("machinometry_mekanism:block/"), ref
    path = assets / "models" / (ref.split(":")[1] + ".json")
    return load(path)


lang = load(assets / "lang/en_us.json")
for platform, count in (("forge-1.20.1", 39), ("neoforge-1.21.1", 35)):
    data = root / "platforms" / platform / "src/main/resources/data/machinometry_mekanism"
    neo = platform.startswith("neo")
    recipes = data / ("recipe" if neo else "recipes")
    drops = data / ("loot_table" if neo else "loot_tables") / "blocks"
    instruments = [p for p in recipes.glob("*.json") if not p.stem.startswith("cycle_")]
    assert len(instruments) == count
    unlocks = data / ("advancement" if neo else "advancements") / "recipes"
    rewards = {recipe for unlock in unlocks.glob("*.json") for recipe in load(unlock)["rewards"]["recipes"]}
    assert rewards == {"machinometry_mekanism:" + recipe.stem for recipe in recipes.glob("*.json")}
    distinct = set()
    shapes = {}
    for recipe in instruments:
        name = recipe.stem
        full = "machinometry_mekanism:" + name
        assert "block." + full.replace(":", ".") in lang
        tip = "tooltip.machinometry_mekanism." + name
        scene = "machinometry.ponder.machinometry_mekanism_" + name
        assert lang[scene + ".header"] == lang["block." + full.replace(":", ".")]
        assert lang[scene + ".text_1"] == lang[tip + ".mount"] != ""
        assert lang[scene + ".text_2"] == lang[tip + ".description"] != ""
        crafting = load(recipe)
        assert crafting["result"]["id" if neo else "item"] == full
        distinct.add((crafting["ingredients"][0]["item"],) if "ingredients" in crafting else tuple(crafting["key"][key]["item"] for key in "".join(crafting["pattern"])))
        assert load(drops / recipe.name)["pools"][0]["entries"][0]["name"] == full
        state = load(assets / "blockstates" / recipe.name)
        model = model_family("machinometry_mekanism:block/" + name)
        geometry = tuple(sorted(tuple(e["from"] + e["to"]) for e in model["elements"]))
        assert geometry not in shapes, (name, shapes.get(geometry))
        shapes[geometry] = name
        if name in ("chemical_flow", "cable_flow", "cable_buffer"):
            assert "Network" in lang["block." + full.replace(":", ".")]
            parts = state["multipart"]
            variants = {tuple(p["when"].items()): p["apply"] for p in parts if "powered" in p["when"]}
            for face, axes in (("north", "xy"), ("south", "xy"), ("west", "zy"), ("east", "zy"), ("up", "xz"), ("down", "xz")):
                clamps = [p for p in parts if p["when"]["facing"] == face and "clamp" in p["when"]]
                assert [p["when"]["clamp"] for p in clamps] == list(axes)
                for i, part in enumerate(clamps):
                    shape = model_family(part["apply"]["model"])
                    for piece in shape["elements"]:
                        a, b = piece["from"], piece["to"]
                        assert 16 <= a[2] < b[2] <= 32
                        assert b[2] <= 21 or a[2] >= 27 or b[1-i] <= 5 or a[1-i] >= 11
        else:
            variants = state["variants"]
        assert len(variants) == 12
        for variant in variants.values():
            model = model_family(variant["model"])
            if "elements" not in model:
                model = model_family(model["parent"])
            for ref in model["textures"].values():
                assert (assets / "textures" / (ref.split(":")[1] + ".png")).exists()
            for element in model["elements"]:
                for i, (start, end) in enumerate(zip(element["from"], element["to"])):
                    assert (2 if i == 2 else 1) <= start <= end <= (16 if i == 2 else 15)
    assert len(distinct) == count
    print(f"{platform} passed checks for {count} instruments")

apply_cycles()
