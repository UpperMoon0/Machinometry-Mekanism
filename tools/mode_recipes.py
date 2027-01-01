"""Regenerate and verify the legacy instrument recovery recipes for each supported recipe tree."""
import json
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
MOD = 'machinometry_mekanism'
FAMILIES = [
    ['matrix_output', 'matrix_output_fe'],
    ['antimatter_rate', 'chemical_production'],
    ['chemical_tank', 'gas_tank', 'infusion_tank', 'pigment_tank', 'slurry_tank'],
]
TREES = [
    'platforms/forge-1.12.2/src/main/resources/assets/machinometry_mekanism/recipes',
    'platforms/forge-1.16.5/src/main/resources/data/machinometry_mekanism/recipes',
    'platforms/forge-1.20.1/src/main/resources/data/machinometry_mekanism/recipes',
    'platforms/neoforge-1.21.1/src/main/resources/data/machinometry_mekanism/recipe',
]


def recoveries(folder):
    """Only use readers present in this port. Preserve old IDs for existing worlds."""
    for family in FAMILIES:
        available = [name if ':' in name else MOD + ':' + name for name in family
                     if ':' in name or (folder / (name + '.json')).exists()]
        for old in available[1:]:
            yield old, available[0]


def apply_modes(write=False):
    for path in TREES:
        folder = ROOT / path
        field = 'id' if folder.name == 'recipe' else 'item'
        retired = dict(recoveries(folder))
        for old, primary in retired.items():
            file = folder / (old.split(':')[1] + '.json')
            recipe = {'type': 'minecraft:crafting_shapeless',
                      'ingredients': [{'item': old}], 'result': {field: primary}}
            if write:
                file.write_text(json.dumps(recipe, indent=2) + '\n', encoding='utf8')
            assert json.loads(file.read_text()) == recipe, file
        for file in folder.glob('*.json'):
            name = MOD + ':' + file.stem
            output = json.loads(file.read_text())['result'][field]
            assert output == retired.get(name, name), (file, output)
            assert output not in retired, file
