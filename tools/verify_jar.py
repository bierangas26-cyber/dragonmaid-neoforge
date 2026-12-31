from pathlib import Path
from zipfile import ZipFile
import hashlib
import json
import re
import sys
import tomllib

# Read only the distributable, never build/devlibs, the game directory or dependency jars.
path = Path(sys.argv[1])
legacy = '-1.20.1-' in path.name
modern = '-26.1.2-' in path.name
prefix = 'data/dragonmaid/' + ('recipes/' if legacy else 'recipe/')
with ZipFile(path) as jar:
    entries = set(jar.namelist())
    assert len(entries) == len(jar.namelist()), "duplicate jar entry"
    assert jar.testzip() is None
    metadata = 'META-INF/' + ('mods.toml' if legacy else 'neoforge.mods.toml')
    mod = tomllib.loads(jar.read(metadata).decode())['mods'][0]
    assert mod['modId'] == 'dragonmaid'
    assert mod['version'] in path.name and 'smoke' not in mod['version']
    assert not any(n.endswith('.jar') or '/smoke/' in n for n in entries)
    assert ('dragonmaid.refmap.json' in entries) == legacy
    mixins = json.loads(jar.read('dragonmaid.mixins.json'))
    for name in mixins['mixins'] + mixins['client']:
        assert (mixins['package'] + '.' + name).replace('.', '/') + '.class' in entries, name
    for name in entries:
        if name.endswith('.json'):
            json.loads(jar.read(name))
        if name.endswith('.class'):
            assert int.from_bytes(jar.read(name)[6:8], 'big') == (61 if legacy else 69 if modern else 65), name
    recipes = [n for n in entries if n.startswith(prefix) and n.endswith('.json')]
    assert len(recipes) == (87 if modern else 83), len(recipes)
    for item in ('living_bone_seal', 'ancestral_bone_seal', 'dragon_mirror', 'wild_dragon_trial_bait'):
        assert f'assets/dragonmaid/models/item/{item}.json' in entries, item
    for blade in ['dragonsteel_' + element + '_' + kind
                  for element in ('fire', 'ice', 'lightning') for kind in ('katana', 'jian')]:
        assert 'assets/dragonmaid/models/item/' + blade + '.json' in entries, blade
        assert prefix + blade + '.json' in entries, blade
    if not legacy:
        assert 'data/dragonmaid/enchantment/quick_draw.json' in entries
    wardrobe = 'data/dragonmaid/wardrobe/'
    catalog = json.loads(jar.read(wardrobe + 'catalog.json'))
    assert len(catalog['targets']) == 72 and len(catalog['styles']) == 20
    for resource in ('catalog.json', 'parts.json'):
        for ref in re.findall(r'"dragonmaid:([^"]+\.(?:png|jpg|json))"', jar.read(wardrobe + resource).decode()):
            assert 'assets/dragonmaid/' + ref in entries, ref
    for name in entries:
        if name.startswith('assets/dragonmaid/wing_membranes/') and name.endswith('.json'):
            mesh = json.loads(jar.read(name))
            model = 'assets/' + mesh['model'].replace(':', '/')
            assert hashlib.sha256(jar.read(model)).hexdigest() == mesh['model_sha256'], name
    armor = 'assets/dragonmaid/armor/female_chestplate_male_base_front'
    spec = json.loads(jar.read(armor + '_contract.json'))
    geometry = 'assets/' + spec['geometry'].replace(':', '/')
    assert hashlib.sha256(jar.read(geometry)).hexdigest() == spec['geometry_sha256']
    assert hashlib.sha256(jar.read(armor + '_uv.json')).hexdigest() == spec['uv_sha256']
    if modern:
        for armor in ('head', 'neck', 'body', 'tail'):
            assert f'{prefix}service_dragon_armor_{armor}_dyed.json' in entries, armor
        for item in ('ancestral_bone_seal', 'living_bone_seal', 'old_world_ender_seal',
                     'reinforced_dragon_horn', 'trinity_dragon_gem'):
            model = json.loads(jar.read(f'assets/dragonmaid/items/{item}.json'))['model']
            assert model['type'] == 'minecraft:range_dispatch' and model['entries'], item
        for folder in ('models', 'animations'):
            assert any(n.startswith(f'assets/dragonmaid/geckolib/{folder}/') and n.endswith('.json')
                       for n in entries), folder
    assert all('assets/dragonmaid/models/item/' + material + '_' + weapon + '.json' in entries
               for material in ['silver', 'dragonbone'] for weapon in ['jian', 'katana'])
    print(path.name, mod['version'], len(recipes), 'recipes,', len(mixins['mixins'] + mixins['client']), 'mixins')
    print(path.stat().st_size, hashlib.sha256(path.read_bytes()).hexdigest())
