"""Generate FlenixRoads 1.20.1 resources from the decompiled 1.7.10 jar.

Usage: python tools/gen_resources.py
Reads  ../../Sources de reference/FlenixRoads-1.7.10/jar/assets/flenixroads
Writes src/main/resources/{assets,data}/...
"""
import json
import os
import re
import shutil

HERE = os.path.dirname(os.path.abspath(__file__))
PROJ = os.path.dirname(HERE)
SRC = os.path.join(PROJ, '..', '..', 'Sources de reference', 'FlenixRoads-1.7.10', 'jar', 'assets', 'flenixroads')
RES = os.path.join(PROJ, 'src', 'main', 'resources')
ASSETS = os.path.join(RES, 'assets', 'flenixroads')
DATA = os.path.join(RES, 'data')
M = 'flenixroads'


def write(path, obj):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'w', encoding='utf-8') as f:
        if isinstance(obj, str):
            f.write(obj)
        else:
            json.dump(obj, f, indent=2, ensure_ascii=False)


ROADS = ['road_block_base1', 'road_block_concrete', 'road_block_concrete2', 'road_block_light', 'road_block_fine',
         'road_block_dark', 'road_block_pale', 'road_block_red', 'road_block_blue', 'road_block_white',
         'road_block_yellow', 'road_block_green', 'road_block_muddy', 'road_block_muddy_dried']
VANILLA_ROADS = {'road_block_stone': 'minecraft:block/stone', 'road_block_grass': 'minecraft:block/dirt',
                 'road_block_dirt': 'minecraft:block/dirt', 'road_block_gravel': 'minecraft:block/gravel',
                 'road_block_sand': 'minecraft:block/sand'}
SIDEWALKS = ['sidewalk1', 'sidewalk2', 'sidewalk3', 'sidewalk4']
LETTERS = ['2345', '6789', 'abcd', 'efgh', 'ijkl', 'mnop', 'qrst', 'uvwx', 'yz01', 'misc']
PAINTS = {'line_block1': 'lineblock1', 'line_block2': 'lineblock2', 'line_block3': 'lineblock3',
          'line_block4': 'lineblock4', 'double_line_block1': 'doublelineblock1',
          'double_line_block2': 'doublelineblock2', 'icon_block1': 'iconblock1', 'icon_block2': 'iconblock2',
          'icon_block3': 'iconblock3'}
for s in LETTERS:
    PAINTS['icon_letters_' + s] = 'iconletters' + s
TOOLS = {'pneumatic_drill': 'pneumaticDrill', 'tarmac_cutter': 'tarmacCutter', 'impact_wrench': 'impactWrench',
         'tarmac_fragments': 'tarmacFragments'}


def snake(camel):
    return re.sub(r'(?<=[a-z0-9])([A-Z])', r'_\1', camel).lower()


# ---------------------------------------------------------------- textures
tex_block = os.path.join(ASSETS, 'textures', 'block')
tex_item = os.path.join(ASSETS, 'textures', 'item')
for d in (tex_block, tex_item):
    if os.path.isdir(d):
        shutil.rmtree(d)
    os.makedirs(d)
for f in os.listdir(os.path.join(SRC, 'textures', 'blocks')):
    if f.endswith('.png'):
        shutil.copy(os.path.join(SRC, 'textures', 'blocks', f), os.path.join(tex_block, f.lower()))
for new, old in TOOLS.items():
    shutil.copy(os.path.join(SRC, 'textures', 'items', old + '.png'), os.path.join(tex_item, new + '.png'))


# ---------------------------------------------------------------- models / blockstates
def simple_state(name, model):
    write(os.path.join(ASSETS, 'blockstates', name + '.json'), {'variants': {'': {'model': model}}})


def particle_model(name, particle):
    # Placeholder: the real geometry is client.SurfaceModel (swapped in ModelEvent.ModifyBakingResult).
    write(os.path.join(ASSETS, 'models', 'block', name + '.json'), {'textures': {'particle': particle}})
    write(os.path.join(ASSETS, 'models', 'item', name + '.json'), {'parent': f'{M}:block/{name}'})
    simple_state(name, f'{M}:block/{name}')


for r in ROADS:
    particle_model(r, f'{M}:block/' + r.replace('_', ''))
for r, t in VANILLA_ROADS.items():
    particle_model(r, t)
for s in SIDEWALKS:
    particle_model(s, f'{M}:block/{s}')
particle_model('sidewalk_grass', 'minecraft:block/dirt')
for p, t in PAINTS.items():
    particle_model(p, f'{M}:block/{t}_0')
for i in range(16):
    n = f'street_block_{i}'
    write(os.path.join(ASSETS, 'models', 'block', n + '.json'),
          {'parent': 'minecraft:block/cube_all', 'textures': {'all': f'{M}:block/streetblocks{i}'}})
    write(os.path.join(ASSETS, 'models', 'item', n + '.json'), {'parent': f'{M}:block/{n}'})
    simple_state(n, f'{M}:block/{n}')
for t in TOOLS:
    write(os.path.join(ASSETS, 'models', 'item', t + '.json'),
          {'parent': 'minecraft:item/generated', 'textures': {'layer0': f'{M}:item/{t}'}})

# sanity: every road texture exists
for r in ROADS:
    assert os.path.exists(os.path.join(tex_block, r.replace('_', '') + '.png')), r

# ---------------------------------------------------------------- tags (tools that mine them)
pickaxe = [f'{M}:{n}' for n in ROADS + ['road_block_stone'] + SIDEWALKS] + \
          [f'{M}:street_block_{i}' for i in range(16)]
shovel = [f'{M}:{n}' for n in ['road_block_grass', 'road_block_dirt', 'road_block_gravel', 'road_block_sand',
                                'sidewalk_grass']]
write(os.path.join(DATA, 'minecraft', 'tags', 'blocks', 'mineable', 'pickaxe.json'), {'replace': False, 'values': pickaxe})
write(os.path.join(DATA, 'minecraft', 'tags', 'blocks', 'mineable', 'shovel.json'), {'replace': False, 'values': shovel})

# ---------------------------------------------------------------- lang
en = {}
for line in open(os.path.join(SRC, 'lang', 'en_US.lang'), encoding='utf-8'):
    line = line.strip()
    if '=' not in line or line.startswith('#'):
        continue
    k, v = line.split('=', 1)
    m = re.match(r'tile\.(\w+?)(?:\.(\d+))?\.name$', k)
    if m:
        old, meta = m.group(1), m.group(2)
        if old == 'streetBlocks':
            en[f'block.{M}.street_block_{meta}'] = v
            continue
        name = snake(old)
        name = re.sub(r'icon_letters(\w+)', lambda mm: 'icon_letters_' + mm.group(1).lower().lstrip('_'), name)
        if meta is None:
            en[f'block.{M}.{name}'] = v
        else:
            en[f'block.{M}.{name}.{meta}'] = v
            en.setdefault(f'block.{M}.{name}', v)
        continue
    m = re.match(r'item\.(\w+)\.name$', k)
    if m:
        en[f'item.{M}.{snake(m.group(1))}'] = v
for tab, old in [('roads', 'tabRoads'), ('paints', 'tabPaints'), ('sidewalks', 'tabSidewalks'), ('tools', 'tabTools')]:
    en[f'itemGroup.{M}.{tab}'] = {'roads': '[FlenixRoads] Roads', 'paints': '[FlenixRoads] Paints',
                                  'sidewalks': '[FlenixRoads] Sidewalks', 'tools': '[FlenixRoads] Tools'}[tab]
en[f'tooltip.{M}.height'] = 'Height: %s / 16'

# every registered block / paint meta must have a name
expected = ROADS + list(VANILLA_ROADS) + SIDEWALKS + ['sidewalk_grass'] + list(PAINTS) + \
           [f'street_block_{i}' for i in range(16)]
missing = [n for n in expected if f'block.{M}.{n}' not in en]
for p in PAINTS:
    for meta in (range(4) if p.startswith(('line', 'double')) else range(16)):
        if f'block.{M}.{p}.{meta}' not in en:
            missing.append(f'{p}.{meta}')
for n in missing:
    print('missing lang:', n)
    if '.' in n:
        base, meta = n.rsplit('.', 1)
        en[f'block.{M}.{base}.{meta}'] = en.get(f'block.{M}.{base}', base)
write(os.path.join(ASSETS, 'lang', 'en_us.json'), dict(sorted(en.items())))

# French
WORDS = [
    ('Mud Road (Dry)', 'Route de boue (sèche)'), ('Mud Road', 'Route de boue'),
    ('Dark Grey Sidewalk', 'Trottoir gris foncé'),
    ('Light Grey Sidewalk (Small Tile)', 'Trottoir gris clair (petits pavés)'),
    ('Light Grey Sidewalk (Large Tile)', 'Trottoir gris clair (grands pavés)'),
    ('Light Grey Sidewalk', 'Trottoir gris clair'), ('Grass Sidewalk', 'Bordure herbeuse'),
    ('Street Block', 'Bloc de rue'), ('Tarmac Cutter', 'Découpeuse à bitume'),
    ('Tarmac Fragments', 'Fragments de bitume'), ('Impact Wrench', 'Clé à chocs'),
    ('Pneumatic Drill', 'Marteau-piqueur'),
]
TARMAC = {'Tarmac Road': 'Route en bitume', 'Concrete Road': 'Route en béton', 'Light Tarmac Road': 'Route en bitume clair',
          'Fine Tarmac Road': 'Route en bitume fin', 'Dark Tarmac Road': 'Route en bitume foncé',
          'Pale Tarmac Road': 'Route en bitume pâle', 'Red Tarmac Road': 'Route en bitume rouge',
          'Blue Tarmac Road': 'Route en bitume bleu', 'White Tarmac Road': 'Route en bitume blanc',
          'Yellow Tarmac Road': 'Route en bitume jaune', 'Green Tarmac Road': 'Route en bitume vert',
          'Stone Road': 'Route en pierre', 'Grass Road': "Route d'herbe", 'Dirt Road': 'Route de terre',
          'Gravel Road': 'Route de gravier', 'Sand Road': 'Route de sable'}


def fr_paint(v):
    colour = ''
    if v.startswith('White '):
        colour, v = ' blanche', v[6:]
    elif v.startswith('Yellow '):
        colour, v = ' jaune', v[7:]
    v = v[:-len(' Paint')] if v.endswith(' Paint') else v
    table = {'Single Line': 'Ligne simple', 'Single Line Diagonal': 'Ligne simple diagonale',
             'Thick Single Line': 'Ligne épaisse', 'Thick Single Line Diagonal': 'Ligne épaisse diagonale',
             'Double Line': 'Ligne double', 'Double Line Diagonal': 'Ligne double diagonale',
             'Arrow': 'Flèche', 'Left Arrow': 'Flèche gauche', 'Right Arrow': 'Flèche droite',
             'Handicapped': 'Handicapé', 'Bike Lane': 'Piste cyclable'}
    if v in table:
        return 'Peinture : ' + table[v] + colour
    m = re.match(r'(Letter|Number|Icon) (.+)$', v)
    if m:
        kind = {'Letter': 'Lettre', 'Number': 'Chiffre', 'Icon': 'Symbole'}[m.group(1)]
        return f'Peinture : {kind} {m.group(2)}{colour}'
    return 'Peinture : ' + v + colour


fr = {}
for k, v in en.items():
    if k.startswith('itemGroup'):
        fr[k] = v.replace('Roads', 'Routes').replace('Paints', 'Peintures').replace('Sidewalks', 'Trottoirs') \
            .replace('Tools', 'Outils')
    elif k == f'tooltip.{M}.height':
        fr[k] = 'Hauteur : %s / 16'
    elif v in TARMAC:
        fr[k] = TARMAC[v]
    elif v.endswith('Paint'):
        fr[k] = fr_paint(v)
    else:
        out = v
        for a, b in WORDS:
            if out == a:
                out = b
                break
        fr[k] = out
write(os.path.join(ASSETS, 'lang', 'fr_fr.json'), dict(sorted(fr.items())))
print('ok,', len(en), 'lang keys')
