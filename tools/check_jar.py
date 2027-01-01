"""Validate a built addon against the actual loader-visible upstream versions."""
from argparse import ArgumentParser
import json
import re
from zipfile import ZipFile
import tomllib


def metadata(archive):
    for path in ("META-INF/mods.toml", "META-INF/neoforge.mods.toml"):
        if path in archive.namelist():
            return tomllib.loads(archive.read(path).decode())
    raise ValueError(f"Missing mod metadata in {archive.filename}")


def loader_version(archive, entry):
    if entry["version"] != "${file.jarVersion}":
        return entry["version"]
    manifest = archive.read("META-INF/MANIFEST.MF").decode()
    return re.search(r"Implementation-Version: ([^\s]+)", manifest).group(1)


def verify(addon, upstream):
    with ZipFile(addon) as jar:
        mod = metadata(jar)
        assert mod["mods"][0]["modId"] == "machinometry_mekanism"
        assert mod["license"] == "GPL-3.0-only"
        dependencies = {d["modId"]: d for d in mod["dependencies"]["machinometry_mekanism"]}
        names = jar.namelist()
        assert not any(name.endswith(("BranchSmoke.class", "ChemicalTest.class", "NetworkFixtures.class", "FactoryBenchmark.class", "bench.nbt", "factory.nbt"))
                       for name in names), "Test fixture in release"
        assert not any(name.startswith(("mekanism/", "com/nstut/machinometry/api/")) for name in names)
        root = "assets/machinometry_mekanism/"
        for meter in ("cable_flow", "cable_buffer", "chemical_flow"):
            parts = json.loads(jar.read(root + "blockstates/" + meter + ".json"))["multipart"]
            assert len(parts) == 24, meter
            for part in parts:
                model = part["apply"]["model"].split(":")[1]
                assert root + "models/" + model + ".json" in names, model
        config = json.loads(jar.read("machinometry_mekanism.mixins.json"))
        package = config["package"].replace(".", "/")
        for mixin in config["mixins"]:
            bytecode = jar.read(f"{package}/{mixin}.class")
            assert b";insert:(" not in bytecode, "Invalid Mixin insertion selector"
        for path in upstream:
            with ZipFile(path) as library:
                entry = metadata(library)["mods"][0]
                key = entry["modId"]
                version = loader_version(library, entry)
                assert dependencies[key]["versionRange"] == f"[{version},)", (key, version)
                print(f"{addon.name} accepts {key} {version}")


if __name__ == "__main__":
    from pathlib import Path
    parser = ArgumentParser(description=__doc__)
    parser.add_argument("addon", type=Path)
    parser.add_argument("upstream", nargs="+", type=Path)
    args = parser.parse_args()
    verify(args.addon, args.upstream)
