from pathlib import Path
from zipfile import ZipFile
import hashlib
import json
import sys
import tomllib

# Read only the distributable, never build/devlibs, the game directory or dependency jars.
path = Path(sys.argv[1])
legacy = '-1.20.1-' in path.name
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
            assert int.from_bytes(jar.read(name)[6:8], 'big') == (61 if legacy else 65), name
    recipes = [n for n in entries if n.startswith(prefix) and n.endswith('.json')]
    assert len(recipes) == 69, len(recipes)
    assert all('assets/dragonmaid/models/item/' + material + '_' + weapon + '.json' in entries
               for material in ['silver', 'dragonbone'] for weapon in ['jian', 'katana'])
    print(path.name, mod['version'], len(recipes), 'recipes,', len(mixins['mixins'] + mixins['client']), 'mixins')
    print(path.stat().st_size, hashlib.sha256(path.read_bytes()).hexdigest())
