"""Check a legacy release jar and optionally require a real integrated-world result."""
from argparse import ArgumentParser
import json
from pathlib import Path
from zipfile import ZipFile


def require(condition, message):
    if not condition:
        raise SystemExit(message)


def check(path, version):
    old = version == '1.12.2'
    expected = 24 if old else 39
    assets = 'assets/machinometry_mekanism/'
    recipes = assets + 'recipes/' if old else 'data/machinometry_mekanism/recipes/'
    with ZipFile(path) as jar:
        entries = set(jar.namelist())
        require(jar.testzip() is None, 'Corrupt jar')
        require('LICENSE' in entries, 'License missing')
        require(('mcmod.info' if old else 'META-INF/mods.toml') in entries, 'Mod metadata missing')
        require(not any('Smoke.class' in name or name.endswith('/Side.class') for name in entries),
                'Development classes in release')
        require('com/nstut/machinometry/mekanism/MekanismMeters.class' in entries, 'Missing entry point')

        def keys(prefix):
            return {Path(name).stem for name in entries if name.startswith(prefix) and name.endswith('.json')}

        source = Path(__file__).resolve().parents[1] / 'platforms' / ('forge-' + version) / 'src/main/resources' / recipes
        expected_files = {p.stem for p in source.glob('*.json')}
        require(keys(recipes) == expected_files, 'Packaged recipe IDs differ from source')
        for name in expected_files:
            file = name + '.json'
            require(json.loads(jar.read(recipes + file)) == json.loads((source / file).read_text()),
                    f'Packaged recipe differs from source for {name}')
        meters = {k for k in keys(recipes) if not k.startswith('cycle_')}
        require(len(meters) == expected, f'Found {len(meters)} recipes instead of {expected}')
        require(meters == keys(assets + 'blockstates/'), 'Blockstates and recipes differ')
        if old:
            manifest = jar.read('META-INF/MANIFEST.MF').replace(b'\r\n ', b'')
            require(b'FMLCorePlugin: com.nstut.machinometry.mekanism.core.LoadingPlugin' in manifest, 'Missing factory observer manifest')
            require('com/nstut/machinometry/mekanism/core/FactoryTransformer.class' in entries, 'Missing factory observer')
        if not old:
            config = 'machinometry_mekanism.mixins.json'
            require('MixinConfigs: ' + config in jar.read('META-INF/MANIFEST.MF').decode(), 'Missing SPS hook manifest')
            require(json.loads(jar.read(config))['mixins'] == ['SpsTransfer', 'FusionTransfer', 'GeneratorTransfer'], 'Missing SPS transfer hook')
            require('com/nstut/machinometry/mekanism/mixin/SpsTransfer.class' in entries, 'Missing SPS hook class')
            require('com/nstut/machinometry/mekanism/ChemicalTotals.class' in entries, 'Missing SPS ledger')
            require(meters == keys('data/machinometry_mekanism/loot_tables/blocks/'), 'Loot tables differ')
        if old:
            lines = jar.read(assets + 'lang/en_us.lang').decode().splitlines()
            language = dict(line.split('=', 1) for line in lines if '=' in line)
        else:
            language = json.loads(jar.read(assets + 'lang/en_us.json'))
        signatures = set()
        for meter in sorted(meters):
            for suffix in ('.mount', '.description'):
                key = 'tooltip.machinometry_mekanism.' + meter + suffix
                require(language.get(key), f'Missing {key}')
            recipe = json.loads(jar.read(recipes + meter + '.json'))
            signature = json.dumps(recipe.get('ingredients') or [recipe['key'][c] for c in ''.join(recipe['pattern'])], sort_keys=True)
            require(signature not in signatures, f'Duplicate recipe for {meter}')
            signatures.add(signature)
            require(recipe['result']['item'] == 'machinometry_mekanism:' + meter, f'Wrong output for {meter}')
            require(assets + 'models/item/' + meter + '.json' in entries, f'Missing item model for {meter}')
            data = json.loads(jar.read(assets + 'blockstates/' + meter + '.json'))
            if meter in ('chemical_flow', 'cable_flow', 'cable_buffer'):
                states = [part['apply'] for part in data['multipart']]
                require(len(states) == (18 if old else 24), f'Missing collar rotations for {meter}')
            else:
                states = data['variants'].values()
                require(len(states) == (6 if old else 12), f'Missing orientations for {meter}')
            for variant in states:
                model = variant['model'].split(':')[1].split('/')[-1]
                mesh = json.loads(jar.read(assets + 'models/block/' + model + '.json'))
                for texture in mesh.get('textures', {}).values():
                    if texture.startswith('machinometry_mekanism:'):
                        require(assets + 'textures/' + texture.split(':')[1] + '.png' in entries, texture)
    print(f'Checked {expected} instruments for {version}')


if __name__ == '__main__':
    parser = ArgumentParser(description=__doc__)
    parser.add_argument('version', choices=['1.12.2', '1.16.5'])
    parser.add_argument('jar', type=Path)
    parser.add_argument('--world-log', type=Path)
    args = parser.parse_args()
    check(args.jar, args.version)
    if args.world_log:
        marker = '1122_TANK' if args.version == '1.12.2' else '1165_TANK_FACTORY'
        text = args.world_log.read_text(errors='replace')
        require('MACHINOMETRY_MEKANISM_' + marker + '_PASS' in text, 'No successful world test')
        require(text.count("MACHINOMETRY_MEKANISM_BRANCHES_PASS") == 2, "Missing gas or energy branch evidence")
        if args.version == '1.12.2':
            require('MACHINOMETRY_MEKANISM_1122_FACTORY_CABLE_PASS' in text, 'Missing factory and cable evidence')
        else:
            require('MACHINOMETRY_MEKANISM_1165_SPS_PASS' in text, 'Missing SPS evidence')
            require('MACHINOMETRY_MEKANISM_1165_FUSION_PASS' in text, 'Missing fusion evidence')
        require('BUILD SUCCESSFUL' in text and 'BUILD FAILED' not in text, 'Launch did not complete cleanly')
        print('Integrated-world test passed')
