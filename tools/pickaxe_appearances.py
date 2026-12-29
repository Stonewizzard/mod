"""Build and review hand-drawn pickaxe finishes. See docs/overnight/appearances.md."""
import argparse
import base64
import json
import re
from dataclasses import dataclass
from pathlib import Path

from PIL import Image, ImageDraw

from finish_item_assets import holes, opaque, pixels, regions
from fitting_assets import SLOTS, TOOL, layers, model

ROOT = Path(__file__).resolve().parents[1]
SOURCE = ROOT / 'tools/asset_sources/pickaxe-finishes'
ASSETS = ROOT / 'src/main/resources/assets/examplemod'
ITEMS = dict(zip(SLOTS.values(), (
    'pickaxe_left_tip', 'pickaxe_head_bridge', 'pickaxe_right_tip',
    'ancient_tool_connector', 'ancient_tool_handle')))
# Each fitting must cover its side of every joint even if the blade silhouette changes.
SOCKETS = {
    'left_tip': {(12, 3), (12, 4), (12, 5)},
    'bridge': {(13, 3), (13, 4), (13, 5), (20, 4), (20, 5), (16, 8), (17, 8)},
    'right_tip': {(21, 4), (21, 5)},
    'connector': {(16, 9), (17, 9), (12, 13), (13, 13), (14, 13)},
    'handle': {(12, 14), (13, 14), (14, 14)},
}
ORIGINAL = 'examplemod:bronze'


@dataclass
class Design:
    id: str
    loose: list[Image.Image]
    fitted: list[Image.Image]
    animation: dict

    @property
    def path(self):
        return self.id.split(':')[1]


def read_art(path, frames):
    """Decode a palette followed by [slot x y] sections on a native 32px grid."""
    palette = {'.': [(0, 0, 0, 0)] * frames}
    art = {}
    name = None
    for number, row in enumerate(path.read_text().splitlines(), 1):
        if not row or row.startswith('#'):
            continue
        if row.startswith('[') and row.endswith(']'):
            name, x, y = row[1:-1].split()
            x, y = int(x), int(y)
            if name in art or name.removesuffix('.fitted') not in ITEMS or min(x, y) < 0:
                raise ValueError(f'{path}:{number}: invalid or duplicate section {name}')
            art[name] = [Image.new('RGBA', (32, 32)) for _ in range(frames)]
        elif name is None:
            key, *colors = row.split()
            if key in palette or len(key) != 1 or len(colors) not in (1, frames):
                raise ValueError(f'{path}:{number}: invalid palette entry {key}')
            if any(not re.fullmatch('[a-fA-F0-9]{6}', c) for c in colors):
                raise ValueError(f'{path}:{number}: supply opaque RGB or use . for transparent')
            palette[key] = [(*bytes.fromhex(c), 255) for c in colors] * (frames // len(colors))
        else:
            if y >= 32 or x + len(row) > 32 or not set(row) <= palette.keys():
                raise ValueError(f'{path}:{number}: out of bounds or unknown symbol in {row}')
            for column, key in enumerate(row, x):
                for frame, color in zip(art[name], palette[key]):
                    frame.putpixel((column, y), color)
            y += 1
    if not art or any(k.removesuffix('.fitted') not in art or
                      k.removesuffix('.fitted') + '.fitted' not in art for k in art):
        raise ValueError(f'{path} must pair each loose part with a .fitted layer')
    return art


def check_tile(image, slot, fitted):
    if image.size != (32, 32) or any(c[3] not in (0, 255) for c in pixels(image)):
        raise ValueError('expected a 32×32 cutout with binary alpha')
    points = opaque(image)
    if not points or len(regions(points)) != 1:
        raise ValueError('empty or disconnected silhouette')
    if holes(image):
        raise ValueError('transparent pinhole or gap')
    l, t, r, b = image.getbbox()
    if min(l, t, 32-r, 32-b) < 1:
        raise ValueError('missing transparent margin')
    if fitted:
        if missing := SOCKETS[slot] - points:
            raise ValueError(f'uncovered socket {sorted(missing)}')
    elif not (25 <= max(r-l, b-t) <= 30 and abs(l+r-32) <= 3 and abs(t+b-32) <= 3):
        raise ValueError(f'loose piece must be centred and 25–30px long, got {(l, t, r, b)}')
    return points


def verify(catalog, original):
    owners = {}
    for slot, designs in catalog.items():
        silhouettes = {}
        for design in designs:
            for fitted, frames in enumerate((design.loose, design.fitted)):
                label = f'{slot}/{design.id}' + ('.fitted' if fitted else '')
                try:
                    # Existing artwork already passes the generic rules. Use its actual
                    # alpha for cross-design ownership and duplicate tests as well.
                    mask = opaque(frames[0])
                    if design.id != ORIGINAL:
                        for frame in frames:
                            if check_tile(frame, slot, fitted) != mask:
                                raise ValueError('animated silhouette changes collision or extrusion')
                    key = (fitted, frozenset(mask))
                    if key in silhouettes:
                        raise ValueError(f'repeated silhouette of {silhouettes[key]}')
                    silhouettes[key] = design.id
                    if fitted:
                        for xy in mask:
                            owner = owners.setdefault(xy, slot)
                            if owner != slot:
                                raise ValueError(f'overwrites {owner} at {xy}')
                except ValueError as exc:
                    raise ValueError(f'{label}: {exc}') from exc
    # Fill every other socket's entire envelope, the worst case for trapping air.
    # Every transparent texel must still have a path to the border independent of
    # those choices. This proves gap-free joints in linear rather than N^5 work.
    for slot, designs in catalog.items():
        other = Image.new('RGBA', (32, 32))
        for point, owner in owners.items():
            if owner != slot:
                other.putpixel(point, (0, 0, 0, 255))
        for design in designs:
            if gaps := holes(Image.alpha_composite(other, design.fitted[0])):
                raise ValueError(f'{slot}/{design.id}: enclosed joint gaps {gaps}')
    if assemble(ORIGINAL, catalog).tobytes() != original.tobytes():
        raise ValueError('bronze no longer reconstructs the original pickaxe')


def assemble(finish, catalog):
    image = Image.new('RGBA', (32, 32))
    for designs in catalog.values():
        choice = next((d for d in designs if d.id == finish), designs[0])
        image.alpha_composite(choice.fitted[0])
    return image


def read_catalog(original):
    entries = json.loads((SOURCE / 'catalog.json').read_text())['entries']
    if entries[0]['id'] != ORIGINAL:
        raise ValueError('bronze must remain the first finish')
    base = dict(layers(original))
    catalog = {}
    for slot, name in ITEMS.items():
        icon = Image.open(ASSETS / f'textures/item/{name}.png').convert('RGBA')
        catalog[slot] = [Design(ORIGINAL, [icon], [base[slot][0]], {})]
    seen = {ORIGINAL}
    for entry in entries[1:]:
        id = entry['id']
        if not re.fullmatch('examplemod:[a-z][a-z0-9_]*', id) or id in seen:
            raise ValueError(f'invalid or repeated finish ID {id}')
        seen.add(id)
        animation = {k: entry[k] for k in ('frames', 'frametime') if k in entry}
        frames = animation.get('frames', [0])
        if (not frames or frames[0] or sorted(set(frames)) != list(range(max(frames)+1))
                or animation.get('frametime', 1) < 1):
            raise ValueError(f'{id}: invalid animation sequence')
        data = read_art(SOURCE / (id.split(':')[1] + '.pixels'), max(frames)+1)
        for slot in ITEMS.keys() & data.keys():
            catalog[slot].append(Design(id, data[slot], data[slot+'.fitted'], animation))
    verify(catalog, original)
    return catalog


def sprite(path, frames, animation, parent):
    data = Image.new('RGBA', (32, 32 * len(frames)))
    for index, frame in enumerate(frames):
        data.paste(frame, (0, index * 32))
    name = f'textures/item/{path}.png'
    yield name, data
    if animation:
        yield name + '.mcmeta', {'animation': animation}
    yield f'models/item/{path}.json', {
        'parent': 'minecraft:item/' + parent,
        'textures': {'layer0': 'examplemod:item/' + path},
    }


def select(index, fallback, cases):
    if not cases:
        return fallback
    return {'type': 'minecraft:select', 'property': 'minecraft:custom_model_data',
            'index': index, 'cases': cases, 'fallback': fallback}


def exports(original, choices):
    catalog = read_catalog(original)
    ids = {}
    for i, (slot, designs) in enumerate(catalog.items()):
        item = ITEMS[slot]
        ids[item] = [d.id for d in designs]
        loose, fitted = [], []
        for design in designs[1:]:
            path = f'finishes/{slot}/{design.path}'
            yield from sprite(path, design.loose, design.animation, 'generated')
            yield from sprite(path + '_fitted', design.fitted, design.animation, 'handheld')
            loose.append({'when': design.id, 'model': model(path)})
            fitted.append({'when': design.id, 'model': model(path + '_fitted')})
        yield f'items/{item}.json', {'model': select(0, model(item), loose)}
        # Keep the existing forged mask authoritative over any stale finish string.
        choices[i]['on_false'] = select(i, choices[i]['on_false'], fitted)
    # A sealed edition stores the number of available choices when the find was made.
    # Appending is safe. Moving or reassigning a published slot would change old seals.
    index = ASSETS / 'pickaxe_finishes.json'
    if index.exists():
        for item, previous in json.loads(index.read_text()).items():
            if ids.get(item, [])[:len(previous)] != previous:
                raise ValueError(f'{item}: finish IDs are append-only')
    yield index.name, ids
    # Keep first-frame geometry and colour on the common side even if a resource
    # pack changes the item sprite. Each row is 32 big-endian RGBA integers.
    yield 'pickaxe_tip_pixels.json', {
        d.id: [base64.b64encode(d.loose[0].crop((0, y, 32, y+1)).tobytes()).decode()
               for y in range(32)] for d in catalog['left_tip']
    }
    yield f'items/{TOOL}.json', {'model': {
        'type': 'minecraft:condition', 'property': 'minecraft:has_component',
        'component': 'minecraft:custom_model_data',
        'on_true': {'type': 'minecraft:composite', 'models': choices},
        'on_false': model(TOOL)
    }}


def sheet(catalog, path):
    entries = json.loads((SOURCE / 'catalog.json').read_text())['entries']
    output = Image.new('RGB', (1272, 50 + len(entries)*205), '#19232f')
    text = ImageDraw.Draw(output)
    for x, slot in enumerate((*ITEMS, 'assembled')):
        text.text((17 + x*210, 14), slot.replace('_', ' ').title(), fill='#daf1fb', font_size=18)
    for i, entry in enumerate(entries):
        y = 50 + i*205
        text.text((17, y), entry['id'].split(':')[1].replace('_', ' ').title(),
                  fill='#ffce87', font_size=16)
        for j, choices in enumerate((*catalog.values(), None)):
            if choices:
                tile = next((d.loose[0] for d in choices if d.id == entry['id']), None)
                if tile is None:
                    continue
            else:
                tile = assemble(entry['id'], catalog)
            x = 12 + j*210
            for size, dx in ((160, 0), (32, 166)):
                enlarged = tile.resize((size, size), Image.Resampling.NEAREST)
                text.rectangle((x+dx, y+28, x+dx+size-1, y+27+size), fill='#77808d')
                output.paste(enlarged, (x+dx, y+28), enlarged)
    path.parent.mkdir(parents=True, exist_ok=True)
    output.save(path)


if __name__ == '__main__':
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--sheet', type=Path, default=ROOT/'build/pickaxe-finishes.png')
    args = parser.parse_args()
    base = Image.open(ASSETS / f'textures/item/{TOOL}.png').convert('RGBA')
    catalog = read_catalog(base)
    sheet(catalog, args.sheet)
    for slot, designs in catalog.items():
        print(f'{slot}: {len(designs)} including original bronze')
    print('Review:', args.sheet)
