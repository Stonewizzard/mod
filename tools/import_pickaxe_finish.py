"""Convert a hand-drawn loose and installed PNG pair into an isolated pickaxe art proposal."""
import argparse
import json
import string
from pathlib import Path

from PIL import Image

from pickaxe_appearances import (
    ASSETS, ITEMS, ROOT, SOURCE, TOOL, Design, check_tile, decode_art, manifest, read_catalog,
    socket_sheets, validate_entry, verify,
)

# The grid uses one printable symbol per color sequence. Keep comments, headers and air distinct.
SYMBOLS = ''.join(c for c in string.digits + string.ascii_letters + string.punctuation if c not in '.#[]')


def strip(path, slot, fitted):
    with Image.open(path) as image:
        if image.format != 'PNG' or image.n_frames != 1 or image.width != 32 or image.height % 32:
            raise ValueError(f'{path}: expected a 32px PNG or a vertical strip of 32px frames')
        source = image.convert('RGBA')
    frames = []
    previous = None
    for y in range(0, source.height, 32):
        frame = source.crop((0, y, 32, y+32))
        mask = check_tile(frame, slot, fitted)
        if previous is not None and mask != previous:
            raise ValueError(f'{path}: animated silhouette changes at frame {y//32}')
        previous = mask
        # The text grid has one value for air. Discard only RGB beneath fully transparent pixels.
        tile = Image.new('RGBA', frame.size)
        tile.paste(frame, mask=frame.getchannel('A'))
        frames.append(tile)
    metadata = path.with_name(path.name + '.mcmeta')
    animation = {}
    if metadata.exists():
        data = manifest(metadata)
        if (not isinstance(data, dict) or set(data) != {'animation'}
                or not isinstance(data['animation'], dict)
                or set(data['animation']) - {'frames', 'frametime'}):
            raise ValueError(f'{metadata}: only frames and frametime are supported')
        animation = data['animation']
    if len(frames) > 1 or animation:
        animation.setdefault('frames', list(range(len(frames))))
        animation.setdefault('frametime', 1)
        _, count = validate_entry({'id': 'examplemod:source', **animation}, set())
        if count != len(frames):
            raise ValueError(f'{metadata}: frame indices do not match the PNG')
    return frames, animation


def encode_pair(slot, loose, fitted):
    """Group pixels by their exact colors over time, including colors which only diverge later."""
    icon, timing = strip(loose, slot, False)
    part, other = strip(fitted, slot, True)
    if timing and other and timing != other:
        raise ValueError('animation timing differs between the loose and fitted pieces')
    count = max(len(icon), len(part))
    images = {slot: icon * (count // len(icon)), slot+'.fitted': part * (count // len(part))}
    palette, sections = {}, []
    for name, frames in images.items():
        x0, y0, x1, y1 = frames[0].getbbox()
        sections.append(f'[{name} {x0} {y0}]')
        for y in range(y0, y1):
            row = []
            for x in range(x0, x1):
                if frames[0].getpixel((x, y))[3] == 0:
                    row.append('.')
                    continue
                colors = tuple(bytes(frame.getpixel((x, y))[:3]).hex() for frame in frames)
                if colors not in palette:
                    if len(palette) >= len(SYMBOLS):
                        raise ValueError(f'more than {len(SYMBOLS)} color sequences, no automatic quantization')
                    palette[colors] = SYMBOLS[len(palette)]
                row.append(palette[colors])
            sections.append(''.join(row).rstrip('.'))
    lines = [symbol + ' ' + (colors[0] if len(set(colors)) == 1 else ' '.join(colors))
             for colors, symbol in palette.items()]
    text = '\n'.join([*lines, *sections, ''])
    decoded = decode_art(text, loose, count)
    for name, frames in images.items():
        for frame, actual in zip(frames, decoded[name], strict=True):
            if frame.tobytes() != actual.tobytes():
                raise ValueError(f'{name}: conversion changed the art')
    return text, decoded, timing or other


def propose(slot, identity, description, loose, fitted, output):
    entry = {'id': identity, 'description': description}
    reserved = manifest(SOURCE / 'reserved-identities.json')
    names = {row['id'] for row in manifest()['entries']}
    validate_entry(entry, names | set(reserved[ITEMS[slot]]))
    if not description.strip():
        raise ValueError('describe the material and how the part fits')
    name = identity.split(':')[1]
    folder = (output / name).resolve()
    if folder.is_relative_to(ROOT / 'src') or folder.is_relative_to(SOURCE):
        raise ValueError('keep proposals outside src and the approved art source directory')
    if folder.exists():
        raise ValueError(f'proposal directory already exists: {folder}')
    text, frames, animation = encode_pair(slot, loose, fitted)
    entry.update(animation)
    with Image.open(ASSETS / f'textures/item/{TOOL}.png') as image:
        base = image.convert('RGBA')
    catalog = read_catalog(base)
    catalog[slot].append(Design(identity, frames[slot], frames[slot+'.fitted'], animation))
    verify(catalog, base)
    folder.mkdir(parents=True)
    (folder / f'{name}.pixels').write_text(text)
    (folder / 'entry.json').write_text(json.dumps(entry, indent=2)+'\n')
    socket_sheets(catalog, base, folder, only=slot)
    return folder


if __name__ == '__main__':
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('slot', choices=ITEMS)
    parser.add_argument('identity', help='New namespaced ID, for example examplemod:river_stone')
    parser.add_argument('loose', type=Path)
    parser.add_argument('fitted', type=Path)
    parser.add_argument('--description', required=True, help='Material and fitting intent for the reviewer')
    parser.add_argument('--output', type=Path, default=ROOT / 'build/pickaxe-imports')
    args = parser.parse_args()
    try:
        result = propose(**vars(args))
    except (ValueError, OSError) as exc:
        parser.error(str(exc))
    print('Held for in-game and independent review:', result)
