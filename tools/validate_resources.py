#!/usr/bin/env python3
"""Static resource consistency checks; does not replace a NeoForge build or game test."""
import json
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
RESOURCES = [ROOT/'src/main/resources', ROOT/'src/generated/resources']
ASSETS = RESOURCES[0]/'assets/abracadabra'
DATA = RESOURCES[1]/'data/abracadabra'
errors = []
documents = {}


def exists(relative):
    return any((root/relative).is_file() for root in RESOURCES)


def check(condition, path, message):
    if not condition:
        errors.append(f'{path.relative_to(ROOT)}: {message}')


def values(value):
    if isinstance(value, dict):
        for item in value.values():
            yield from values(item)
    elif isinstance(value, list):
        for item in value:
            yield from values(item)
    elif isinstance(value, str):
        yield value


def keyed_values(value):
    """Recursively yield object field names and their scalar values."""
    if isinstance(value, dict):
        for key, child in value.items():
            if isinstance(child, str):
                yield key, child
            else:
                yield from keyed_values(child)
    elif isinstance(value, list):
        for child in value:
            yield from keyed_values(child)


def ref_check(path, ref, folder):
    if isinstance(ref, str) and ref.startswith('abracadabra:'):
        check(exists(f'data/abracadabra/{folder}/{ref.split(":",1)[1]}.json'), path, f'missing {folder} reference {ref}')


for root in RESOURCES:
    for path in sorted(root.rglob('*.json')):
        try:
            documents[path] = json.loads(path.read_text(encoding='utf-8'))
        except (ValueError, OSError) as exc:
            errors.append(f'{path.relative_to(ROOT)}: {exc}')

# A resource must exist in only one source root, except the two intentional biome
# stubs excluded by build.gradle.
shared = {p.relative_to(RESOURCES[0]) for p in RESOURCES[0].rglob('*') if p.is_file()} & {p.relative_to(RESOURCES[1]) for p in RESOURCES[1].rglob('*') if p.is_file()}
allowed = {Path('data/abracadabra/worldgen/biome/mining.json'), Path('data/abracadabra/worldgen/biome/other.json')}
for duplicate in shared - allowed:
    errors.append(f'Duplicate resource: {duplicate}')

blocks = {p.stem for root in RESOURCES for p in (root/'data/abracadabra/loot_table/blocks').glob('*.json')}
items = {p.stem for p in (ASSETS/'items').glob('*.json')}
# Placed by another item (soul berries), so they have no block item of their own.
ITEMLESS_BLOCKS = {'render_block', 'ancient_cave_vines', 'ancient_cave_vines_plant'}
for name in blocks:
    check((ASSETS/f'blockstates/{name}.json').exists(), ASSETS, f'no blockstate for {name}')
    check(name in items or name in ITEMLESS_BLOCKS, ASSETS, f'no block item definition for {name}')

for path, data in documents.items():
    location = path.as_posix()
    if '/recipe/' in location:
        # The Forger's recipes can have a fluid next to their items. Each of our fluids has a bucket.
        fluid = data.get('fluid', {}).get('ingredient', '')
        if fluid.startswith('abracadabra:'):
            check(fluid.split(':', 1)[1] + '_bucket' in items, path, f'unknown local recipe fluid {fluid}')
        for key, val in keyed_values({k: v for k, v in data.items() if k != 'fluid'}):
            # "type" names the recipe type (such as abracadabra:ability_upgrade), not an item.
            if key != 'type' and val.startswith('abracadabra:'):
                check(val.split(':',1)[1] in items, path, f'unknown local recipe item {val}')
            elif val.startswith('#abracadabra:'):
                ref_check(path, val[1:], 'tags/item')
        if '/recipe/compat/' in location:
            # Recipes for other mods' machines (from ATM Compat) only load when that mod is installed.
            check(any(c.get('type') == 'neoforge:mod_loaded' for c in data.get('neoforge:conditions', [])),
                  path, 'compat recipes must require the mod they are for')
        else:
            for val in values(data):
                if ':' in val:
                    namespace = val.lstrip('#').split(':', 1)[0]
                    check(namespace in ('minecraft', 'abracadabra', 'neoforge', 'c'),
                          path, f'external recipe reference {val}')
                check(val != 'neoforge:mod_loaded', path, 'standalone recipes must not require other mods')
        if path.name == 'dust_from_raw.json' and '/crafting/hammer/' in location:
            tier = path.parts[path.parts.index('hammer') + 1]
            expected = {'standard': 2, 'allthemodium': 4, 'vibranium': 6, 'unobtainium': 8}.get(tier)
            check(expected is not None and data.get('result', {}).get('count', 1) == expected,
                  path, f'incorrect raw material hammer output for {tier}: expected {expected}')
    if '/worldgen/placed_feature/' in location:
        ref_check(path, data.get('feature'), 'worldgen/feature')
    if '/worldgen/biome/' in location:
        for ref in values(data.get('features', [])):
            ref_check(path, ref, 'worldgen/placed_feature')
    if '/neoforge/biome_modifier/' in location:
        for ref in values(data.get('features', [])):
            ref_check(path, ref, 'worldgen/placed_feature')
        for ref in values(data.get('biomes', [])):
            ref_check(path, ref, 'worldgen/biome')
    if '/dimension/' in location:
        ref_check(path, data.get('type'), 'dimension_type')
        generator=data.get('generator',{})
        settings=generator.get('settings')
        if isinstance(settings, str):
            ref_check(path, settings, 'worldgen/noise_settings')
        elif isinstance(settings, dict):
            ref_check(path, settings.get('biome'), 'worldgen/biome')
            for layer in settings.get('layers', []):
                name=layer.get('block','')
                if name.startswith('abracadabra:'):
                    check(name.split(':',1)[1] in blocks,path,f'unknown terrain block {name}')
        ref_check(path,generator.get('biome_source',{}).get('biome'),'worldgen/biome')
    if '/worldgen/noise_settings/' in location or '/worldgen/density_function/' in location:
        for key, ref in keyed_values(data):
            if not ref.startswith('abracadabra:'):
                continue
            if key == 'noise':
                ref_check(path, ref, 'worldgen/noise')
            elif key in ('result_state', 'id', 'default_fluid'):
                check(ref.split(':', 1)[1] in blocks, path, f'unknown terrain state {ref}')
            elif key == 'biome_is':
                ref_check(path, ref, 'worldgen/biome')
            elif key not in ('random_name', 'type'):
                ref_check(path, ref, 'worldgen/density_function')
        if '/worldgen/noise_settings/' in location:
            settings = data.get('noise', {})
            dimension_type = path.stem
            candidate = RESOURCES[0]/f'data/abracadabra/dimension_type/{dimension_type}.json'
            if candidate in documents:
                dimension = documents[candidate]
                check(settings.get('min_y', 0) >= dimension.get('min_y', 0), path,
                      'noise settings start below the dimension type')
                check(settings.get('min_y', 0) + settings.get('height', 0)
                      <= dimension.get('min_y', 0) + dimension.get('height', 0), path,
                      'noise settings extend above the dimension type')
    if '/assets/abracadabra/models/' in location:
        for ref in values(data.get('textures', {})):
            if ref.startswith('abracadabra:'):
                check((ASSETS/f'textures/{ref.split(":",1)[1]}.png').is_file(),path,f'missing texture {ref}')
    if '/assets/abracadabra/items/' in location or '/assets/abracadabra/blockstates/' in location:
        if data.get('model', {}).get('type') == 'neoforge:fluid_container':
            data = {}
        for key, val in keyed_values(data):
            # Only "model" fields name models; "when" values are trim materials and the like.
            if key == 'model' and val.startswith('abracadabra:'):
                check((ASSETS/f'models/{val.split(":",1)[1]}.json').is_file(),path,f'missing model {val}')
    if '/tags/item/' in location or '/tags/block/' in location:
        kind = 'item' if '/tags/item/' in location else 'block'
        registry = items if kind == 'item' else blocks
        for entry in data.get('values', []):
            if isinstance(entry, dict):
                if not entry.get('required', True):
                    continue
                entry = entry.get('id', '')
            if entry.startswith('abracadabra:'):
                check(entry.split(':',1)[1] in registry, path, f'unknown local {kind} tag entry {entry}')
            elif entry.startswith('#abracadabra:'):
                ref_check(path, entry[1:], f'tags/{kind}')
    if '/loot_table/blocks/' in location:
        for value in values(data):
            # Not items: a data component the Experience Holder's item copies, and the Arcane Spawner's loot function.
            if value in ('abracadabra:stored_experience', 'abracadabra:keep_spawner'):
                continue
            if value.startswith('abracadabra:') and not value.startswith('abracadabra:blocks/'):
                check(value.split(':',1)[1] in items or value.split(':',1)[1] in blocks, path, f'unknown local loot item {value}')
    if '/data_maps/block/transformables.json' in location:
        for raw, mapped in data.get('values', {}).items():
            rules = mapped['transform_data']['block_state_provider']['rules']
            for ref in (raw, *(rule['then']['source']['id'] for rule in rules)):
                if ref.startswith('abracadabra:'):
                    check(ref.split(':',1)[1] in blocks, path, f'unknown stripping block {ref}')
    if '/worldgen/feature/trees/' in location:
        for value in values(data):
            if value.startswith('abracadabra:'):
                check(value.split(':',1)[1] in blocks, path, f'unknown local tree block {value}')
    if '/worldgen/placed_feature/trees/' in location:
        for modifier in data.get('placement', []):
            for value in values(modifier):
                if value.startswith('abracadabra:'):
                    check(value.split(':',1)[1] in blocks, path, f'unknown local placement block {value}')
    if '/worldgen/feature/' in location:
        for value in data.get('targets', []):
            state = value.get('state', '')
            state = state.get('id', '') if isinstance(state, dict) else state
            if state.startswith('abracadabra:'):
                check(state.split(':',1)[1] in blocks,path,f'unknown ore block {state}')

# Fail on a source-only checkout: the generated datapack is required at runtime.
for relative in ('data/abracadabra/tags/item/ore_hammers.json',
                 'data/abracadabra/tags/item/standard_ore_hammers.json',
                 'data/abracadabra/recipe/crafting/hammer/standard/metal/aluminum/dust_from_ingot.json',
                 'data/abracadabra/worldgen/placed_feature/mining/ore_coal_lower.json'):
    check(exists(relative), ROOT, f'missing required generated resource {relative}')
mining_biome = RESOURCES[0]/'data/abracadabra/worldgen/biome/mining.json'
if mining_biome in documents:
    features = documents[mining_biome].get('features', [])
    mining = features[6] if len(features) > 6 else []
    expected = {f'abracadabra:mining/{p.stem}' for p in (DATA/'worldgen/placed_feature/mining').glob('*.json')}
    check(len(mining) == len(expected) and set(mining) == expected and bool(expected),
          mining_biome, 'missing or duplicate mining feature references')
    check(not exists('data/abracadabra/neoforge/biome_modifier/add_mining_dimension_ores.json'),
          mining_biome, 'obsolete mining modifier risks duplicate ore placements')

print(f'Checked {len(documents)} JSON documents, {len(blocks)} blockstates, {len(items)} item definitions.')
if errors:
    print('\n'.join(errors))
    raise SystemExit(1)
print('PASS: JSON, standalone recipe references, hammer outputs, model/texture references, and worldgen links.')
