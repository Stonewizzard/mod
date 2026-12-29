"""Forge fittings. Rebuild with finish_item_assets.py or verify with --check."""
from itertools import product
from pathlib import Path
from PIL import Image

SOURCE = Path(__file__).resolve().parent / 'asset_sources' / 'fittings'
# Key order is the server's custom_model_data flag order.
SLOTS = dict(L='left_tip', B='bridge', R='right_tip', C='connector', H='handle')
TOOL = 'restored_ancient_pickaxe'
PALETTE = {
    '0': '211b20', '1': '343941', '2': '566271', '3': '8796a4', '4': 'bccbd0', '5': 'fff5de',
    'a': '6c3425', 'b': 'a75330', 'c': 'da8147', 'd': 'ffc67a',
    'w': '40262a', 'x': '64402d', 'y': '935734', 'z': 'be8853',
}
COLORS = {symbol: (*bytes.fromhex(rgb), 255) for symbol, rgb in PALETTE.items()}
COLORS['.'] = (0, 0, 0, 0)


def read_rows(filename):
    return [s for s in (SOURCE / filename).read_text().splitlines() if s and not s.startswith(';')]


def icons():
    """The loose parts have hand-drawn enlarged profiles for inventory readability."""
    rows = read_rows('forged.pixels')
    for slot in SLOTS.values():
        start = rows.index(f'[{slot}]') + 1
        art = rows[start:start+16]
        if len(art) != 16 or any(len(row) != 16 for row in art):
            raise ValueError(f'Expected 16x16 icon for {slot}')
        tile = Image.new('RGBA', (16, 16))
        tile.putdata([COLORS[p] for row in art for p in row])
        yield 'forged_' + slot, tile.resize((32, 32), Image.Resampling.NEAREST)


def layers(original):
    """Partition untouched legacy art. Every visible texel has exactly one owner."""
    rows = [s.split() for s in read_rows('assembled.pixels')]
    if len(rows) != 32 or any(len(a) != 32 or len(b) != 32 for a, b in rows):
        raise ValueError('Expected 32x32 mask and inlay')
    for mask, paint in rows:
        for owner, color in zip(mask, paint):
            if (owner not in SLOTS and owner != '.') or (owner == '.') != (color == '.'):
                raise ValueError('Unassigned paint or missing inlay')
    for key, slot in SLOTS.items():
        ancient = Image.new('RGBA', original.size)
        forged = Image.new('RGBA', original.size)
        for y, (mask, paint) in enumerate(rows):
            for x, owner in enumerate(mask):
                if owner == key:
                    ancient.putpixel((x, y), original.getpixel((x, y)))
                    forged.putpixel((x, y), COLORS[paint[x]])
        if ancient.getbbox() is None or ancient.tobytes() == forged.tobytes():
            raise ValueError(f'Missing contrast for {slot}')
        yield slot, (ancient, forged)


def verify(layers_by_slot, original):
    for flags in product((False, True), repeat=len(SLOTS)):
        tool = Image.new('RGBA', original.size)
        for slot, forged in zip(SLOTS.values(), flags):
            layer = layers_by_slot[slot][forged]
            combined = Image.alpha_composite(tool, layer)
            if combined.getchannel('A').histogram()[255] != (
                tool.getchannel('A').histogram()[255] + layer.getchannel('A').histogram()[255]
            ):
                raise ValueError(f'Overlap at {slot} for {flags}')
            tool = combined
        if tool.getchannel('A').tobytes() != original.getchannel('A').tobytes():
            raise ValueError(f'Gap or silhouette change for {flags}')
        if not any(flags) and tool.tobytes() != original.tobytes():
            raise ValueError('All-ancient appearance changed')


def model(name):
    return {'type': 'minecraft:model', 'model': 'examplemod:item/' + name}


def fitted_model(name):
    # At GUI scale 3 a 32px layer spans 48px. Some display pixels land exactly
    # on a texel boundary, where two atlas regions can both round to air.
    # Move every fitted layer by the same hundredth of a model unit. This
    # resolves ties without changing the native 32px or smallest 16px samples.
    return {
        'parent': 'minecraft:item/handheld',
        'textures': {'layer0': 'examplemod:item/' + name},
        'display': {'gui': {'translation': [-0.01, 0.01, 0]}},
    }


def exports(original, *, preview=False, review_catalog=None):
    """Yield game paths relative to assets/examplemod and their JSON or texture data."""
    parts = dict(layers(original))
    verify(parts, original)
    choices = []
    for index, (slot, pair) in enumerate(parts.items()):
        names = []
        for finish, tile in zip(('ancient', 'forged'), pair):
            name = f'fittings/{finish}_{slot}'
            yield f'textures/item/{name}.png', tile
            yield f'models/item/{name}.json', fitted_model(name)
            names.append(model(name))
        choices.append({'type': 'minecraft:condition', 'property': 'minecraft:custom_model_data',
                        'index': index, 'on_true': names[1], 'on_false': names[0]})
        item = 'forged_' + slot
        yield f'items/{item}.json', {'model': model(item)}
        yield f'models/item/{item}.json', {
            'parent': 'minecraft:item/generated', 'textures': {'layer0': 'examplemod:item/' + item}
        }
    from pickaxe_appearances import exports as finishes
    yield from finishes(original, choices, preview=preview, review_catalog=review_catalog)
