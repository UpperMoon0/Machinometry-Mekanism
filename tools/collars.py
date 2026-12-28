"""Generate optional straight-line collars without altering any transmitter model or texture."""
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
NS = "machinometry_mekanism"
ART = Path("src/main/resources/assets") / NS
FACES = {"north": (0, 0, "xy"), "east": (0, 90, "zy"), "south": (0, 180, "xy"),
         "west": (0, 270, "zy"), "up": (270, 0, "xz"), "down": (90, 0, "xz")}


def generate(workshop):
    folder = ROOT / "shared" / ART
    prefix = NS + ":block/"
    for old in (False, True):
        states = ROOT / ("platforms/forge-1.12.2" if old else "shared") / ART / "blockstates"
        name = "legacy_network_clamp" if old else "network_clamp"
        model = NS + ":" if old else prefix
        for vertical in (False, True):
            elements = []
            box = workshop.box_writer(elements)

            def rail(label, a, b, tile):
                if vertical:
                    a[0], a[1] = a[1], a[0]
                    b[0], b[1] = b[1], b[0]
                box(label, a, b, tile)

            # Mekanism 10 small transmitters are 6 px across, Mekanism 9 used
            # 0.3-0.7 block bounds, rounded out here to clear the whole cable.
            start, end = (20, 28) if old else (21, 27)
            low, high = start - 16, end - 16
            rail("Pickup stem", [6, 5, 16], [10, 11, 18], "body")
            rail("Induction shoe", [5, low, 18], [11, high, start], "trim")
            rail("Return yoke", [5, low, end], [11, high, 30], "body")
            for y in (low - 2, high):
                rail("Half shell", [6, y, 18], [10, y+2, 30], "body")
                for x in (5, 10):
                    for z in (18, 28):
                        rail("Lock tab", [x, y, z], [x+1, y+2, z+2], "trim")
                rail("Signal band", [5, y, 22], [6, y+2, 26], "signal")
                rail("Signal band", [10, y, 22], [11, y+2, 26], "signal")
            filename = name + ("_vertical" if vertical else "") + ".json"
            textures = {k: prefix+"workshop/"+v for k,v in
                        dict(particle="armor", body="armor", trim="turquoise", signal="lime").items()}
            workshop.write(folder/"models/block"/filename, dict(parent="minecraft:block/block",
                          textures=textures, elements=workshop.cull_interior(elements)))
        for dial in ("chemical_flow", "cable_flow", "cable_buffer"):
            parts = []
            for face, (x, y, axes) in FACES.items():
                def part(item, **conditions):
                    parts.append(dict(when=dict(facing=face, **conditions), apply=dict(model=model+item, x=x, y=y)))
                if old:
                    part(dial)
                else:
                    part(dial, powered="false")
                    part(dial+"_alarm", powered="true")
                part(name, clamp=axes[0])
                part(name+"_vertical", clamp=axes[1])
            workshop.write(states/(dial+".json"), dict(multipart=parts))


if __name__ == "__main__":
    import sys
    sys.path.insert(0, str(ROOT.parent / "Machinometry/tools/models"))
    import housings
    generate(housings)
