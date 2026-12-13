"""Author a manual south-facing 15 x 10 x 17 trial vault and the moving floor."""
import argparse
import gzip
import io
import json
from pathlib import Path
import struct

ROOT = Path(__file__).resolve().parents[1] / 'src/main/resources'
ASSETS = 'assets/examplemod/'
SIZE = (15, 10, 17)
cells = {}


def put(x, y, z, name, **attrs):
    assert all(0 <= i < n for i, n in zip((x, y, z), SIZE))
    cells[x, y, z] = (name if ':' in name else 'minecraft:' + name, tuple(sorted(attrs.items())))


def vault():
    # A high center span with light wells. The full front arch stays passable after a loss.
    for x in range(15):
        u = abs(x - 7)
        for z in range(17):
            rib = z in (1, 5, 9, 13, 15)
            for y in range(10):
                material = 'air'
                if y == 0:
                    material = 'deepslate_tiles' if u <= 5 else 'polished_basalt'
                    if u == 2 or z in (2, 12):
                        material = 'polished_deepslate'
                    if u < 3 and z in (2, 3, 4, 5):
                        material = 'polished_blackstone_bricks'
                    if z == 14:
                        material = 'waxed_cut_copper'
                    if z >= 15:
                        material = 'sculk' if u > 1 else 'cracked_deepslate_bricks'
                elif u == 7 or z == 0 or (z == 16 and (u >= 3 or y >= 6)):
                    material = 'deepslate_bricks' if y not in (1, 6) else 'polished_blackstone'
                    if (x + y * 17 + z * 37) % 11 == 0:
                        material = 'cracked_deepslate_bricks'
                elif y == 9:
                    material = 'deepslate_tiles'
                    if u <= 2 and not rib:
                        material = 'glass'
                if rib and (u == 6 or y == 8 or (u == 5 and y >= 6) or (u == 4 and y == 7)):
                    material = 'polished_basalt' if y < 6 else 'polished_blackstone_bricks'
                    if u == 6 and y in (1, 5):
                        material = 'waxed_cut_copper'
                    if y == 8 and u == 0:
                        material = 'ochre_froglight'
                put(x, y, z, material)
    # Cold forge, recess and suspended counterweights behind the smith.
    for x in range(1, 14):
        u = abs(x - 7)
        for y in range(1, 9):
            name = 'deepslate_tiles'
            if u in (3, 5) or y == 7:
                name = 'polished_basalt'
            if (u == 3 and y in (2, 6)) or (u == 5 and y in (1, 5)) or (u < 3 and y == 6):
                name = 'waxed_cut_copper'
            if u == 4 and 2 <= y <= 6:
                name = 'shroomlight' if y in (2, 5) else 'orange_stained_glass'
            if u == 0 and y == 6:
                name = 'chiseled_tuff'
            put(x, y, 1, name)
        if u in (3, 5):
            for y in range(1, 4):
                put(x, y, 2, 'polished_blackstone_bricks' if y < 3 else 'waxed_exposed_cut_copper')
    for x in (1, 13):
        for z in (3, 7, 11):
            put(x, 1, z, 'polished_blackstone_bricks')
            put(x, 2, z, 'shroomlight')
            put(x, 3, z, 'waxed_cut_copper_slab', type='bottom', waterlogged='false')
            for y in (4, 5, 6):
                put(x, y, z, 'waxed_oxidized_cut_copper' if y == 5 else 'polished_deepslate')
        for z in (2, 4, 6, 8, 10, 12):
            put(x, 1, z, 'chiseled_deepslate')
    for x in (3, 11):
        for z in (4, 12):
            for y in range(5, 9):
                put(x, y, z, 'iron_chain', axis='y', waterlogged='false')
            put(x, 4, z, 'lantern', hanging='true', waterlogged='false')
        put(x, 1, 8, 'examplemod:vault_vent', open='false')
        put(x, 0, 8, 'waxed_oxidized_cut_copper')
    for z in range(6, 12):
        for x in (6, 7, 8):
            put(x, 0, z, 'examplemod:vault_grate', lit='false')
        if z in (6, 11):
            for x in (5, 9):
                put(x, 0, z, 'waxed_exposed_chiseled_copper')
    put(7, 0, 14, 'examplemod:vault_pedestal')
    assert len(cells) == 15*10*17
    for x in range(5, 10):
        for z in range(3, 17):
            assert all(cells[x, y, z][0] == 'minecraft:air' for y in (1, 2))
    for name, count in (('vent', 2), ('pedestal', 1), ('grate', 18)):
        assert sum(v[0] == 'examplemod:vault_' + name for v in cells.values()) == count


def string(s):
    data = s.encode('ascii')
    return struct.pack('>H', len(data)) + data


def encode(t, v):
    if t == 3:
        return struct.pack('>i', v)
    if t == 6:
        return struct.pack('>d', v)
    if t == 8:
        return string(v)
    if t == 9:
        kind, rows = v
        return struct.pack('>Bi', kind, len(rows)) + b''.join(encode(kind, row) for row in rows)
    if t == 10:
        return b''.join(bytes([kind]) + string(k) + encode(kind, val)
                        for k, (kind, val) in v.items()) + b'\0'
    raise ValueError(t)


def template():
    vault()
    palette, entries, indices = [], [], {}
    for pos, state in sorted(cells.items(), key=lambda item: item[0][::-1]):
        if state not in indices:
            indices[state] = len(palette)
            name, props = state
            record = {'id': (8, name)}
            if props:
                record['properties'] = (10, {k: (8, v) for k, v in props})
            palette.append(record)
        entries.append({'pos': (9, (3, pos)), 'state': (3, indices[state])})
    smith = {'pos': (9, (6, (7.5, 1., 4.5))), 'blockPos': (9, (3, (7, 1, 4))),
             'nbt': (10, {'id': (8, 'examplemod:vault_smith')})}
    root = {'DataVersion': (3, 5023), 'size': (9, (3, SIZE)), 'palette': (9, (10, palette)),
            'blocks': (9, (10, entries)), 'entities': (9, (10, [smith]))}
    out = io.BytesIO()
    with gzip.GzipFile(fileobj=out, mode='wb', mtime=0) as stream:
        stream.write(b'\x0a\0\0' + encode(10, root))
    return out.getvalue()


def part(start, end, material):
    return {'from': start, 'to': end, 'faces': {
        face: {'texture': '#' + material} for face in ('down', 'up', 'west', 'east', 'north', 'south')}}


def parts(name, on):
    if name == 'pedestal':
        yield part([0, 0, 0], [16, 15, 16], 'bronze')
        yield part([1, 15, 1], [15, 15.8, 15], 'iron')
        yield part([2, 15, 4], [14, 16, 7], 'light')
        yield part([7, 15, 7], [9, 16, 13], 'light')
        return
    if name == 'grate':
        yield part([0, 0, 0], [16, 11, 16], 'iron')
        yield part([1, 11, 0], [15, 12, 16], 'light' if on else 'soot')
        for x in (0, 14):
            yield part([x, 11, 0], [x+2, 16, 16], 'bronze' if on else 'iron')
        for z in (0, 4, 8, 12):
            yield part([2, 12, z], [14, 16 if on else 14, z+2], 'gold' if on else 'iron')
        return
    yield part([0, 0, 0], [16, 3, 16], 'iron')
    yield part([1, 3, 1], [15, 8, 15], 'bronze')
    yield part([2, 8, 2], [14, 9, 14], 'teal' if on else 'iron')
    yield part([6, 9, 6], [10, 14, 10], 'gold')
    # Offset handle turns a quarter revolution when the vent opens.
    for a in (1, 12):
        yield part([a, 13, 4], [a+3, 15, 12], 'teal' if on else 'bronze')
    for z in (2, 11):
        yield part([2, 13, z], [14, 15, z+3], 'teal' if on else 'bronze')
    yield part([7, 12, 5], [9, 14, 13], 'gold')
    yield part([11, 14, 6], [13, 16, 9], 'iron')


def generate():
    yield 'data/examplemod/structure/smith_vault.nbt', template()
    tex = dict(particle='examplemod:block/anvil_iron', iron='examplemod:block/anvil_iron',
               bronze='examplemod:block/forge_bronze', soot='examplemod:block/forge_soot',
               gold='minecraft:block/copper_block', light='minecraft:block/shroomlight',
               teal='minecraft:block/oxidized_copper')
    for name, key in [('vent', 'open'), ('grate', 'lit'), ('pedestal', '')]:
        variants = {}
        for on in range(2 if key else 1):
            path = 'block/vault_' + name + ('_on' if on else '')
            model = dict(textures=tex, elements=list(parts(name, on)))
            yield ASSETS + 'models/' + path + '.json', json.dumps(model, separators=(',', ':')).encode() + b'\n'
            choice = {'model': 'examplemod:' + path}
            if name == 'vent' and on:
                choice['y'] = 90
            variants[key + '=' + str(bool(on)).lower() if key else ''] = choice
        yield ASSETS + 'blockstates/vault_' + name + '.json', json.dumps(
            {'variants': variants}, indent=2).encode() + b'\n'


if __name__ == '__main__':
    parser = argparse.ArgumentParser()
    parser.add_argument('--check', action='store_true')
    args = parser.parse_args()
    for path, data in generate():
        out = ROOT / path
        if args.check:
            if out.read_bytes() != data:
                raise SystemExit('Regenerate ' + str(out))
        else:
            out.parent.mkdir(parents=True, exist_ok=True)
            out.write_bytes(data)
    print('Smith vault, one giant, 18 grates, two vents and an open threshold')
