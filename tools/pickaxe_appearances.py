"""Build and review hand-drawn pickaxe finishes. See docs/overnight/appearances.md."""
import argparse
import base64
import json
import re
from collections import Counter
from dataclasses import dataclass
from math import prod
from pathlib import Path

from PIL import Image, ImageDraw

from finish_item_assets import holes, opaque, pixels, regions
from fitting_assets import SLOTS, TOOL, fitted_model, layers, model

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


def manifest(path=None):
    """Repeated JSON keys would silently replace an entire approved slot."""
    def unique(pairs):
        result = {}
        for key, value in pairs:
            if key in result:
                raise ValueError(f'repeated manifest key {key}')
            result[key] = value
        return result

    return json.loads((path or SOURCE / 'catalog.json').read_text(), object_pairs_hook=unique)


@dataclass
class Design:
    id: str
    loose: list[Image.Image]
    fitted: list[Image.Image]
    animation: dict
    proposal: bool = False

    @property
    def path(self):
        return self.id.split(':')[1]


def read_art(path, frames):
    """Decode a palette followed by [slot x y] sections on a native 32px grid."""
    return decode_art(path.read_text(), path, frames)


def decode_art(source, path, frames):
    palette = {'.': [(0, 0, 0, 0)] * frames}
    art = {}
    name = None
    for number, row in enumerate(source.splitlines(), 1):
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


def assembly_gap_count(groups):
    """Count enclosed holes across connected assemblies without enumerating the product.

    Treat each opaque pixel as a closed square. On a doubled grid its corners
    and center have even parity, and its edge centers have odd parity. Shared
    corners/edges count once. The fixed sockets join all five parts, so Euler's
    formula gives holes = 1 - (vertices - edges + faces) for each possible tool.
    """
    stocks = []
    for choices in groups:
        hits = Counter()
        for mask in choices:
            hits.update({(2*x+i, 2*y+j) for x, y in mask for i in range(3) for j in range(3)})
        stocks.append((len(choices), hits))
    total = prod(size for size, _ in stocks)
    gaps = total
    for point in set().union(*(hits for _, hits in stocks)):
        # A feature is absent only when every slot chooses a piece that misses it.
        present = total - prod(size - hits[point] for size, hits in stocks)
        gaps += present if sum(point) % 2 else -present
    return gaps


def verify_joints(catalog, masks):
    if not assembly_gap_count(masks.values()):
        return
    # Isolate an actual failing assembly. The union of mutually exclusive
    # blades can surround empty pixels that are open on every real pickaxe.
    for slot in masks:
        while len(masks[slot]) > 1:
            choices = masks[slot]
            half = len(choices) // 2
            masks[slot] = choices[:half]
            if not assembly_gap_count(masks.values()):
                masks[slot] = choices[half:]
    tool = Image.new('RGBA', (32, 32))
    labels = []
    for slot, choices in masks.items():
        design = next(d for d in catalog[slot] if opaque(d.fitted[0]) == choices[0])
        tool.alpha_composite(design.fitted[0])
        labels.append(f'{slot}/{design.id}')
    raise ValueError(f'enclosed joint gaps {holes(tool)} with {", ".join(labels)}')


def verify(catalog, original):
    owners = {}
    masks = {slot: [] for slot in catalog}
    for slot, designs in catalog.items():
        silhouettes = {}
        for design in designs:
            for fitted, frames in enumerate((design.loose, design.fitted)):
                label = f'{slot}/{design.id}' + ('.fitted' if fitted else '')
                try:
                    # Existing artwork already passes the generic rules. Use its actual
                    # alpha for cross-design ownership and duplicate tests as well.
                    mask = opaque(frames[0])
                    if fitted or design.id != ORIGINAL:
                        for frame in frames:
                            if check_tile(frame, slot, fitted) != mask:
                                raise ValueError('animated silhouette changes collision or extrusion')
                    # Moving a loose recolor by one pixel does not give it a new profile.
                    x0, y0 = min(x for x, _ in mask), min(y for _, y in mask)
                    key = (fitted, frozenset((x-x0, y-y0) for x, y in mask))
                    if key in silhouettes:
                        raise ValueError(f'repeated silhouette of {silhouettes[key]}')
                    silhouettes[key] = design.id
                    if fitted:
                        masks[slot].append(mask)
                        for xy in mask:
                            owner = owners.setdefault(xy, slot)
                            if owner != slot:
                                raise ValueError(f'overwrites {owner} at {xy}')
                except ValueError as exc:
                    raise ValueError(f'{label}: {exc}') from exc
    verify_joints(catalog, masks)
    if assemble(ORIGINAL, catalog).tobytes() != original.tobytes():
        raise ValueError('bronze no longer reconstructs the original pickaxe')


def assemble(finish, catalog):
    image = Image.new('RGBA', (32, 32))
    for designs in catalog.values():
        choice = next((d for d in designs if d.id == finish), designs[0])
        image.alpha_composite(choice.fitted[0])
    return image


def validate_entry(entry, seen):
    id = entry['id']
    if not isinstance(id, str) or not re.fullmatch('examplemod:[a-z][a-z0-9_]*', id) or id in seen:
        raise ValueError(f'invalid or repeated finish ID {id}')
    # PickaxeRefit.summary writes these markers into old and forged fittings.
    if id in ('examplemod:legacy', 'examplemod:forged_iron'):
        raise ValueError(f'{id}: reserved for existing pickaxe records')
    # The paired loose and installed sprites share one directory per role.
    if id.endswith('_fitted'):
        raise ValueError(f'{id}: suffix _fitted is reserved for installed parts')
    if unknown := set(entry) - {'id', 'description', 'frames', 'frametime'}:
        raise ValueError(f'{id}: unknown finish properties {sorted(unknown)}')
    animation = {k: entry[k] for k in ('frames', 'frametime') if k in entry}
    frames = animation.get('frames', [0])
    duration = animation.get('frametime', 1)
    if (not isinstance(frames, list) or not frames or frames[0] != 0
            or any(type(n) is not int or n < 0 for n in frames)
            or max(frames) + 1 != len(set(frames))
            or type(duration) is not int or duration < 1):
        raise ValueError(f'{id}: invalid animation sequence')
    return animation, max(frames) + 1


def read_catalog(original, *, proposals=()):
    entries = manifest()['entries']
    if not entries or entries[0]['id'] != ORIGINAL:
        raise ValueError('bronze must remain the first finish')
    base = dict(layers(original))
    catalog = {}
    for slot, name in ITEMS.items():
        icon = Image.open(ASSETS / f'textures/item/{name}.png').convert('RGBA')
        catalog[slot] = [Design(ORIGINAL, [icon], [base[slot][0]], {})]
    seen = {ORIGINAL}
    for entry in entries[1:]:
        id = entry['id']
        animation, count = validate_entry(entry, seen)
        seen.add(id)
        data = read_art(SOURCE / (id.split(':')[1] + '.pixels'), count)
        for slot in ITEMS.keys() & data.keys():
            catalog[slot].append(Design(id, data[slot], data[slot+'.fitted'], animation))
    for folder in proposals:
        entry = manifest(folder / 'entry.json')
        if (not isinstance(entry, dict) or 'id' not in entry or not isinstance(entry.get('description'), str)
                or not entry['description'].strip()):
            raise ValueError(f'{folder}: describe the material and fitting in entry.json')
        animation, count = validate_entry(entry, seen)
        name = entry['id']
        data = read_art(folder / (name.split(':')[1] + '.pixels'), count)
        roles = ITEMS.keys() & data.keys()
        if len(roles) != 1:
            raise ValueError(f'{folder}: a paired proposal must have exactly one slot')
        slot, = roles
        if name in manifest(SOURCE / 'reserved-identities.json')[ITEMS[slot]]:
            raise ValueError(f'{folder}: reserved identity {name} for {slot}')
        seen.add(name)
        catalog[slot].append(Design(name, data[slot], data[slot+'.fitted'], animation, proposal=True))
    verify(catalog, original)
    return catalog


def sprite(path, frames, animation, *, fitted):
    data = Image.new('RGBA', (32, 32 * len(frames)))
    for index, frame in enumerate(frames):
        data.paste(frame, (0, index * 32))
    name = f'textures/item/{path}.png'
    yield name, data
    if animation:
        yield name + '.mcmeta', {'animation': animation}
    yield f'models/item/{path}.json', fitted_model(path) if fitted else {
        'parent': 'minecraft:item/generated',
        'textures': {'layer0': 'examplemod:item/' + path},
    }


def select(index, fallback, cases):
    if not cases:
        return fallback
    return {'type': 'minecraft:select', 'property': 'minecraft:custom_model_data',
            'index': index, 'cases': cases, 'fallback': fallback}


def editions(catalog, *, preview=False):
    """The ordered eligible set is part of the seal. Older editions remain immutable."""
    data = manifest()
    result = []
    if preview:
        # Imported folders start from the actual release. Never pull unrelated
        # draft artwork from the text-grid review list into a named trial.
        additions = {slot: [d.id for d in designs if d.proposal] for slot, designs in catalog.items()}
        if any(additions.values()):
            current = data['editions'][-1]
            data['editions'].append({slot: current.get(slot, []) + extras for slot, extras in additions.items()})
        elif data.get('review'):
            data['editions'].append(data['review'])
    for release in data['editions']:
        if not isinstance(release, dict) or set(release) - ITEMS.keys():
            raise ValueError('unknown slot in release')
        row = {}
        for slot, item in ITEMS.items():
            choices = release.get(slot, [])
            if not isinstance(choices, list) or not all(isinstance(name, str) for name in choices):
                raise ValueError(f'{slot}: expected an ordered list of eligible IDs')
            ids = [ORIGINAL, *choices]
            if len(ids) != len(set(ids)) or set(ids) - {d.id for d in catalog[slot]}:
                raise ValueError(f'{slot}: repeated or missing eligible design')
            row[item] = ids
        result.append(row)
    if not result or data['editions'][0] != {}:
        raise ValueError('the first edition must retain the original art')
    index = ASSETS / 'pickaxe_finish_editions.json'
    if index.exists():
        previous = json.loads(index.read_text())
        if result[:len(previous)] != previous:
            raise ValueError('published finish editions are append-only')
    return result


def released(catalog, versions):
    """A held study cannot enter the pack. Withdrawn releases remain visible on old saves."""
    result = {}
    for slot, designs in catalog.items():
        known = {id for release in versions for id in release[ITEMS[slot]]}
        result[slot] = [d for d in designs if d.id in known]
    return result


def exports(original, choices, *, preview=False, review_catalog=None):
    if review_catalog is not None and not preview:
        raise ValueError('external proposals are for an isolated preview only')
    catalog = read_catalog(original) if review_catalog is None else review_catalog
    versions = editions(catalog, preview=preview)
    catalog = released(catalog, versions)
    for i, (slot, designs) in enumerate(catalog.items()):
        item = ITEMS[slot]
        loose, fitted = [], []
        for design in designs[1:]:
            path = f'finishes/{slot}/{design.path}'
            yield from sprite(path, design.loose, design.animation, fitted=False)
            yield from sprite(path + '_fitted', design.fitted, design.animation, fitted=True)
            loose.append({'when': design.id, 'model': model(path)})
            fitted.append({'when': design.id, 'model': model(path + '_fitted')})
        yield f'items/{item}.json', {'model': select(0, model(item), loose)}
        # Keep the existing forged mask authoritative over any stale finish string.
        choices[i]['on_false'] = select(i, choices[i]['on_false'], fitted)
    yield 'pickaxe_finish_editions.json', versions
    yield 'pickaxe_live_finishes.json', versions[-1]
    # Keep first-frame geometry and colour on the common side even if a resource
    # pack changes the item sprite. Each row is 32 big-endian RGBA integers.
    yield 'pickaxe_tip_pixels.json', {
        slot: {d.id: [base64.b64encode(d.loose[0].crop((0, y, 32, y+1)).tobytes()).decode()
                      for y in range(32)] for d in catalog[slot]}
        for slot in ('left_tip', 'right_tip')
    }
    yield f'items/{TOOL}.json', {'model': {
        'type': 'minecraft:condition', 'property': 'minecraft:has_component',
        'component': 'minecraft:custom_model_data',
        'on_true': {'type': 'minecraft:composite', 'models': choices},
        'on_false': model(TOOL)
    }}


def socket_sheets(catalog, original, destination, *, only=None):
    """Compare one design with three physical build choices before a native trial."""
    versions = editions(catalog)
    proposed = editions(catalog, preview=True)[-1]
    iron = dict(layers(original))
    tips = {}
    for slot in ('left_tip', 'right_tip'):
        ids = proposed[ITEMS[slot]]
        tips[slot] = next(d for d in catalog[slot] if d.id == ids[min(1, len(ids) - 1)])
    destination.mkdir(parents=True, exist_ok=True)

    def assembled(changed, piece, mode):
        result = Image.new('RGBA', (32, 32))
        for slot, designs in catalog.items():
            if slot == changed:
                frame = piece.fitted[0]
            elif mode == 'iron':
                frame = iron[slot][1]
            elif mode == 'mixed' and slot in tips:
                frame = tips[slot].fitted[0]
            else:
                frame = designs[0].fitted[0]
            result.alpha_composite(frame)
        return result

    def swatches(image, tile, x, y):
        for r, background in enumerate(('#8b8b8b', '#36333e')):
            top = y + r*76
            ImageDraw.Draw(image).rectangle((x, top, x+131, top+71), fill=background)
            for size, dx in ((16, 9), (32, 34), (48, 75)):
                sample = tile.resize((size, size), Image.Resampling.NEAREST)
                image.paste(sample, (x+dx, top+(72-size)//2), sample)
        large = tile.resize((160, 160), Image.Resampling.NEAREST)
        image.paste(large, (x+140, y-6), large)

    # Keep a stock control on every page. Output stays bounded as more studies arrive.
    for slot, designs in catalog.items():
        if only and slot != only:
            continue
        for start in range(1, max(2, len(designs)), 5):
            group = [designs[0], *designs[start:start+5]]
            image = Image.new('RGB', (1280, 88+198*len(group)), '#1d2430')
            text = ImageDraw.Draw(image)
            text.text((16, 9), f'{slot.replace("_", " ").title()}   /   Source study   /   First frame only',
                      fill='#f4ce83', font_size=20)
            reference = ' + '.join(d.path.replace('_', ' ') for d in tips.values())
            text.text((16, 37), f'16, 32, 48 and 160 px   /   Mixed tips use {reference} '
                      'where the candidate leaves the socket free', fill='#b8c8d4', font_size=14)
            for i, label in enumerate(('Loose component', 'Other parts in bronze', 'Mixed tips', 'Other parts in iron')):
                text.text((16+i*316, 61), label, fill='#eff2f5', font_size=16)
            for row, design in enumerate(group):
                y = 88+198*row
                status = 'held'
                if design.id in versions[-1][ITEMS[slot]]:
                    status = 'live'
                elif any(design.id in row[ITEMS[slot]] for row in versions[:-1]):
                    status = 'archive'
                text.text((16, y), f'{design.id}   /   {status}', fill='#f4ce83', font_size=14)
                tiles = [design.loose[0], *(assembled(slot, design, mode) for mode in ('bronze', 'mixed', 'iron'))]
                for column, tile in enumerate(tiles):
                    swatches(image, tile, 16+316*column, y+27)
            image.save(destination / f'{slot}-{1+(start-1)//5:03}.png')


def sheet(catalog, path):
    entries = list(manifest()['entries'])
    entries.extend({'id': d.id} for designs in catalog.values() for d in designs if d.proposal)
    for index in range(0, len(entries), 8):
        part = path if not index else path.with_name(f'{path.stem}-{index//8+1:03}{path.suffix}')
        sheet_page(catalog, part, entries[index:index+8])


def sheet_page(catalog, path, entries):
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
    parser.add_argument('--sockets-dir', type=Path,
                        help='Write per-component sheets comparing bronze, mixed and forged joints at four sizes.')
    parser.add_argument('--compare-dir', type=Path,
                        help='Compare outlines and inspect upper seams on each proposal or non-stock design.')
    parser.add_argument('--preview-dir', type=Path,
                        help='Write a separate review overlay for a disposable client, including held studies.')
    parser.add_argument('--proposal', type=Path, action='append', default=[],
                        help='With --preview-dir, add a held importer folder. Repeat for multiple designs.')
    args = parser.parse_args()
    if args.proposal and not args.preview_dir:
        parser.error('--proposal requires --preview-dir outside src')
    for path in (args.sheet, args.sockets_dir, args.compare_dir):
        if path and (path.resolve().is_relative_to(ROOT / 'src') or path.resolve().is_relative_to(SOURCE)):
            parser.error('write review sheets outside src and the approved source folder')
    if args.preview_dir:
        output = args.preview_dir.resolve()
        if output.is_relative_to(ROOT / 'src') or output.is_relative_to(SOURCE) or output.exists():
            parser.error('use a new review directory outside src and the approved source folder')
    base = Image.open(ASSETS / f'textures/item/{TOOL}.png').convert('RGBA')
    try:
        catalog = read_catalog(base, proposals=args.proposal)
    except (ValueError, OSError) as exc:
        parser.error(str(exc))
    sheet(catalog, args.sheet)
    if args.sockets_dir:
        socket_sheets(catalog, base, args.sockets_dir)
    if args.compare_dir:
        from review_pickaxe_shapes import shape_sheets
        shape_sheets(catalog, args.compare_dir)
    if args.preview_dir:
        from fitting_assets import exports as fitting_exports
        for name, asset in fitting_exports(base, preview=True, review_catalog=catalog):
            if not (name.startswith('pickaxe_') or name.startswith('items/') or '/finishes/' in name):
                continue
            if name.startswith('items/forged_'):
                continue
            target = output / name
            target.parent.mkdir(parents=True, exist_ok=True)
            if isinstance(asset, Image.Image):
                asset.save(target)
            else:
                target.write_text(json.dumps(asset, indent=2)+'\n')
        print('Disposable QA overlay only:', output)
    live = editions(catalog)[-1]
    for slot, designs in catalog.items():
        print(f'{slot}: {len(live[ITEMS[slot]])} live including original bronze, {len(designs)} authored')
    print('Review:', args.sheet)
