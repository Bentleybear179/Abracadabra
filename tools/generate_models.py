#!/usr/bin/env python3
"""Generate Abracadabra's model JSON from its registered material and block inventory.

Run from the project root after adding materials or regenerating loot tables.
Uses existing textures only. Missing assets are errors, not silently ignored.
"""
from pathlib import Path
import json
import re

ROOT = Path(__file__).resolve().parents[1]
ASSETS = ROOT / 'src/main/resources/assets/abracadabra'
DATA = ROOT / 'src/generated/resources/data/abracadabra'
JAVA = ROOT / 'src/main/java/net/bentleybear/abracadabra'

def write(relative, value):
    path = ASSETS / relative
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(value, indent=2) + '\n', encoding='utf-8')

def model_id(kind, name):
    return f'abracadabra:{kind}/{name}'

def texture(kind, name):
    path = ASSETS / 'textures' / kind / f'{name}.png'
    if not path.is_file():
        raise FileNotFoundError(path)
    return model_id(kind, name)

def block_model(name, parent, textures):
    write(f'models/block/{name}.json', {'parent': f'minecraft:block/{parent}', 'textures': textures})

def item_definition(name, model):
    write(f'items/{name}.json', {'model': {'type': 'minecraft:model', 'model': model}})

def flat(name, texture_id, parent='generated'):
    write(f'models/item/{name}.json', {'parent': f'minecraft:item/{parent}', 'textures': {'layer0': texture_id}})
    item_definition(name, model_id('item', name))

def variant(name, variants):
    write(f'blockstates/{name}.json', {'variants': variants})

def apply(name, **kwargs):
    return {'model': model_id('block', name), **kwargs}

blocks = sorted(p.stem for p in (DATA / 'loot_table/blocks').glob('*.json'))
if not blocks:
    raise RuntimeError('Run server data generation first: no loot tables found')

WOOD_FAMILIES = ('ancient', 'soul', 'demonic')
DIRECTIONS = (('north', 0), ('east', 90), ('south', 180), ('west', 270))

def wood_family(name):
    return next((family for family in WOOD_FAMILIES if name.startswith(family + '_') or name.startswith('stripped_' + family + '_')), None)

def special_wood_model(name, family):
    """Use the registered block's geometry and the project's existing textures."""
    if family is None:
        return False
    if name in (f'{family}_log', f'stripped_{family}_log'):
        textures = {'side': texture('block', name), 'end': texture('block', name + '_top')}
        block_model(name, 'cube_column', textures)
        block_model(name + '_horizontal', 'cube_column_horizontal', textures)
        variant(name, {'axis=y':apply(name), 'axis=x':apply(name+'_horizontal', x=90, y=90), 'axis=z':apply(name+'_horizontal', x=90)})
        item_definition(name, model_id('block', name))
        return True
    if name == family + '_leaves':
        block_model(name, 'leaves', {'all':texture('block', name)})
        # The fringe hangs in the block below, while that is air.
        write(f'models/block/{name}_bottom.json', {'parent':'abracadabra:block/leaves_fringe', 'textures':{'fringe':texture('block', name + '_bottom')}})
        write(f'blockstates/{name}.json', {'multipart':[{'apply':apply(name)}, {'when':{'hanging':'true'}, 'apply':apply(name + '_bottom')}]})
        item_definition(name, model_id('block', name))
        return True
    if name == family + '_sapling':
        block_model(name, 'cross', {'cross':texture('block', name)})
        variant(name, {'':apply(name)})
        flat(name,texture('item', name))
        return True
    if name == family + '_bookshelf':
        block_model(name,'cube_column',{'end':texture('block',name+'_top'),'side':texture('block',name)})
        variant(name,{'':apply(name)})
        item_definition(name,model_id('block',name))
        return True
    plank = family + '_planks'
    if name == family + '_fence':
        tex=texture('block',plank)
        for suffix,parent in (('_post','fence_post'),('_side','fence_side'),('_inventory','fence_inventory')):
            block_model(name+suffix,parent,{'texture':tex})
        multipart=[{'apply':apply(name+'_post')}]
        for direction,rotation in DIRECTIONS:
            args={'uvlock':True}
            if rotation:args['y']=rotation
            multipart.append({'when':{direction:'true'},'apply':apply(name+'_side',**args)})
        write(f'blockstates/{name}.json',{'multipart':multipart})
        item_definition(name,model_id('block',name+'_inventory'))
        return True
    if name == family + '_fence_gate':
        tex=texture('block',plank)
        for suffix in ('','_open','_wall','_wall_open'):
            block_model(name+suffix,'template_fence_gate'+suffix,{'texture':tex})
        variants={}
        for direction,rotation in DIRECTIONS:
            for in_wall in (False,True):
                for opened in (False,True):
                    suffix=('_wall' if in_wall else '')+('_open' if opened else '')
                    y=(rotation+180)%360
                    args={'uvlock':True}
                    if y:args['y']=y
                    variants[f'facing={direction},in_wall={str(in_wall).lower()},open={str(opened).lower()}']=apply(name+suffix,**args)
        variant(name,variants)
        item_definition(name,model_id('block',name))
        return True
    if name == family + '_door':
        textures={'bottom':texture('block',name+'_bottom'),'top':texture('block',name+'_top')}
        variants={}
        for direction,rotation in DIRECTIONS:
            for half,part in (('lower','bottom'),('upper','top')):
                for hinge in ('left','right'):
                    for opened in (False,True):
                        suffix=f'_{part}_{hinge}'+('_open' if opened else '')
                        block_model(name+suffix,'door'+suffix,textures)
                        y=(rotation+270+(90 if hinge=='left' and opened else 270 if opened else 0))%360
                        args={'y':y} if y else {}
                        variants[f'facing={direction},half={half},hinge={hinge},open={str(opened).lower()}']=apply(name+suffix,**args)
        variant(name,variants)
        flat(name,texture('item',name))
        return True
    if name == family + '_trapdoor':
        tex=texture('block',name)
        for part in ('bottom','top','open'):
            block_model(name+'_'+part,'template_orientable_trapdoor_'+part,{'texture':tex})
        variants={}
        for direction,rotation in DIRECTIONS:
            for half in ('bottom','top'):
                for opened in (False,True):
                    part='open' if opened else half
                    args={'y':rotation} if rotation else {}
                    variants[f'facing={direction},half={half},open={str(opened).lower()}']=apply(name+'_'+part,**args)
        variant(name,variants)
        item_definition(name,model_id('block',name+'_bottom'))
        return True
    return False
VINES = {'ancient_cave_vines', 'ancient_cave_vines_plant', 'suspicious_clay', 'suspicious_soul_sand'}
# Compressed blocks and AllTheTweaks' shaped blocks have committed models.
HAND_MADE_MODELS = {'blaze_rod_block', 'mini_nether', 'mini_end', 'mini_exit', 'trophy_atm'}

for name in blocks:
    if name in VINES or name in HAND_MADE_MODELS or re.fullmatch(r'.+_[1-9]x', name):
        continue
    if name == 'teleport_pad':
        for model_name, top_name in ((name, 'wayfinder_pad_top'), (name+'_return', 'wayfinder_pad_return_top')):
            faces = {direction: {'uv':[0,12,16,16], 'texture':'#side'}
                     for direction in ('north','south','east','west')}
            faces['up'] = {'uv':[0,0,16,16], 'texture':'#top'}
            faces['down'] = {'uv':[0,0,16,16], 'texture':'#bottom', 'cullface':'down'}
            write(f'models/block/{model_name}.json', {
                'parent':'minecraft:block/block',
                'textures': {'particle':'#side','top':texture('block',top_name),
                             'side':texture('block','wayfinder_pad_side'),'bottom':'minecraft:block/obsidian'},
                'elements':[{'from':[0,0,0],'to':[16,4,16],'faces':faces}]
            })
        variant(name, {'return_pad=false':apply(name), 'return_pad=true':apply(name+'_return')})
        item_definition(name, model_id('block',name))
        continue
    family=wood_family(name)
    if special_wood_model(name,family):
        continue
    # Vanilla-shaped geometry: use the parent family texture, not a nonexistent
    # unique stair/slab/wall texture.
    shape = next((s for s in ('stairs', 'slab', 'wall') if name.endswith('_' + s)), None)
    if shape:
        base = name.removesuffix('_' + shape)
        if base in WOOD_FAMILIES:
            base += '_planks'
        if base.endswith('_brick'):
            base += 's'
        tex = texture('block', base)
        if shape == 'slab':
            for suffix, template in (('', 'slab'), ('_top', 'slab_top')):
                block_model(name + suffix, template, dict(bottom=tex, top=tex, side=tex))
            variant(name, {'type=bottom': apply(name), 'type=top': apply(name+'_top'), 'type=double': apply(base)})
            item_definition(name, model_id('block', name))
        elif shape == 'stairs':
            for suffix, template in (('', 'stairs'), ('_inner', 'inner_stairs'), ('_outer', 'outer_stairs')):
                block_model(name + suffix, template, dict(bottom=tex, top=tex, side=tex))
            variants = {}
            for facing, rotation in (('east',0),('south',90),('west',180),('north',270)):
                for half in ('bottom','top'):
                    for stair_shape in ('straight','inner_left','inner_right','outer_left','outer_right'):
                        suffix = '' if stair_shape == 'straight' else '_' + stair_shape.split('_')[0]
                        y = rotation + (270 if stair_shape.endswith('_left') else 0)
                        if half == 'top' and stair_shape != 'straight':
                            y += 90
                        y %= 360
                        args = {'uvlock': True}
                        if half == 'top': args['x'] = 180
                        if y: args['y'] = y
                        variants[f'facing={facing},half={half},shape={stair_shape}'] = apply(name+suffix, **args)
            variant(name, variants)
            item_definition(name, model_id('block', name))
        else:
            for suffix, template in (('_post','template_wall_post'),('_side','template_wall_side'),('_side_tall','template_wall_side_tall'),('_inventory','wall_inventory')):
                block_model(name+suffix, template, {'wall': tex})
            multipart = [{'when': {'up':'true'}, 'apply': apply(name+'_post')}]
            for direction, rotation in (('north',0),('east',90),('south',180),('west',270)):
                for value, suffix in (('low','_side'),('tall','_side_tall')):
                    args = {'uvlock':True}
                    if rotation: args['y'] = rotation
                    multipart.append({'when':{direction:value}, 'apply':apply(name+suffix, **args)})
            write(f'blockstates/{name}.json', {'multipart':multipart})
            item_definition(name, model_id('block',name+'_inventory'))
        continue
    if name in {'ancient_fern','ancient_herb','soul_herb','demonic_herb'}:
        tex = texture('block', name)
        block_model(name, 'cross', {'cross': tex})
        flat(name, tex)
    elif name in {'ancient_grass','ancient_podzol'}:
        bottom = 'ancient_dirt' if name == 'ancient_grass' else 'ancient_podzol_bottom'
        block_model(name,'cube_bottom_top',{'side':texture('block',name+'_side'),'top':texture('block',name+'_top'),'bottom':texture('block',bottom)})
        item_definition(name, model_id('block',name))
    else:
        # The Other ore has no unique PNG in the source tree. Reuse this mod's
        # existing deepslate ore texture until a new original texture is supplied.
        texname = 'deepslate_allthemodium_ore' if name == 'other_allthemodium_ore' else name
        block_model(name, 'cube_all', {'all':texture('block',texname)})
        item_definition(name, model_id('block',name))
    variant(name, {'':apply(name)})

# Registration categories are defined in Materials.java; vanilla entries only
# register DUST, and special metals share the normal component list.
material_source = (JAVA / 'material/Materials.java').read_text(encoding='utf-8')
ids = set()
for category, name in re.findall(r'\b(metal|alloy|gem|mineral|vanilla|specialMetal)\("([a-z_]+)"',material_source):
    if category in ('metal','specialMetal'):
        ids.update([f'raw_{name}', *(f'{name}_{part}' for part in ('ingot','nugget','dust','gear','plate','rod'))])
    elif category == 'alloy':
        ids.update(f'{name}_{part}' for part in ('ingot','nugget','dust','gear','plate','rod'))
    elif category == 'gem':
        ids.update((name,name+'_dust'))
    elif category == 'vanilla':
        ids.update(f'{name}_{part}' for part in ('dust', 'gear', 'plate', 'rod'))
    else:
        ids.add(name+'_dust')
item_source = (JAVA/'registry/ModItems.java').read_text(encoding='utf-8')
for name in sorted(ids):
    flat(name,texture('item',name))
for name in re.findall(r'registerDust\("([a-z_]+)"\)', item_source):
    flat(name,texture('item','dusts/'+name))
    ids.add(name)
for name in re.findall(r'registerUpgradeTemplate\("([a-z_]+)"\)', item_source):
    flat(name,texture('item','smithing_templates/'+name))
    ids.add(name)
for name in re.findall(r'registerHammer\("([a-z_]+)"', item_source):
    flat(name,texture('item',name),'handheld')
    ids.add(name)

# Equipment, foods and alloy items. Their icons already live in textures/item;
# equipment is registered in ModEquipment.java.
for metal in ('allthemodium', 'vibranium', 'unobtainium'):
    for tool in ('sword', 'pickaxe', 'axe', 'shovel', 'hoe'):
        name = f'{metal}_{tool}'
        flat(name, texture('item', name), 'handheld')
        ids.add(name)
    name = f'{metal}_mace'
    flat(name, texture('item', name), 'handheld_mace')
    ids.add(name)
    for piece in ('helmet', 'chestplate', 'leggings', 'boots'):
        name = f'{metal}_{piece}'
        # The item definition is committed by hand: it picks a trimmed model per trim material.
        write(f'models/item/{name}.json', {'parent': 'minecraft:item/generated', 'textures': {'layer0': texture('item', name)}})
        ids.add(name)
for tool, parent in (('sword', 'handheld'), ('pickaxe', 'handheld'), ('axe', 'handheld'),
                     ('shovel', 'handheld'), ('paxel', 'handheld'), ('mace', 'handheld_mace')):
    name = f'alloy_{tool}'
    flat(name, texture('item', name), parent)
    ids.add(name)
for metal in ('allthemodium', 'vibranium', 'unobtainium'):
    flat(f'{metal}_brush', texture('item', f'{metal}_brush'), 'handheld')
    ids.add(f'{metal}_brush')
flat('piglich_heart', texture('item', 'piglich_heart'))
ids.add('piglich_heart')
flat('piglich_spawn_egg', texture('item', 'piglich_spawn_egg'))
ids.add('piglich_spawn_egg')
flat('soul_berries', texture('item', 'soul_berries'))
ids.add('soul_berries')
for name in re.findall(r'registerFood\("([a-z_]+)"', item_source):
    flat(name, texture('item', name))
    ids.add(name)
for alloy in re.findall(r'registerAlloyItems\("([a-z_]+)"\)', item_source):
    for part in ('ingot', 'dust'):
        name = f'{alloy}_{part}'
        flat(name, texture('item', name))
        ids.add(name)

# Add missing local names without replacing custom naming choices.
lang_path=ASSETS/'lang/en_us.json'
lang=json.loads(lang_path.read_text(encoding='utf-8'))
for kind,names in [('block',blocks),('item',ids)]:
    for name in names:
        lang.setdefault(f'{kind}.abracadabra.{name}',name.replace('_',' ').title())
lang.setdefault('itemGroup.abracadabra.equipment', 'Abracadabra: Equipment')
write('lang/en_us.json',dict(sorted(lang.items())))
print(f'Registered models: {len(blocks)} blocks and {len(ids)} standalone items')
