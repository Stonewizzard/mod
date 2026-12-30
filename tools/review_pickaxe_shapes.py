"""Compare loose and installed outlines. A reviewer decides whether a study is distinct."""
from dataclasses import dataclass
from typing import TYPE_CHECKING

from PIL import Image, ImageDraw

if TYPE_CHECKING:
    from pickaxe_appearances import Design


@dataclass
class Study:
    slot: str
    piece: 'Design'
    loose: list[tuple[str, int]]
    installed: int


def mask(image):
    """A native 32px binary cutout fits in a single 1,024-bit integer."""
    return int.from_bytes(image.getchannel('A').convert('1').tobytes(), 'big')


def outlines(image):
    """Center each loose orientation by its bounds, ignoring palette and transparent margins."""
    for mirror in (False, True):
        tile = image.transpose(Image.Transpose.FLIP_LEFT_RIGHT) if mirror else image
        for turn in range(4):
            box = tile.crop(tile.getbbox())
            centered = Image.new('RGBA', (32, 32))
            centered.paste(box, ((32-box.width)//2, (32-box.height)//2))
            label = 'Horizontal flip' if mirror else 'As drawn'
            if turn:
                label = ('Flip then ' if mirror else '') + str(90*turn) + ' degrees left'
            yield label, mask(centered)
            tile = tile.transpose(Image.Transpose.ROTATE_90)


def nearest(source, choices, *, installed=False):
    """Maximize intersection over union. No count grants or denies admission."""
    own = source.installed if installed else source.loose[0][1]
    winner, best = None, -1
    for study in choices:
        if study is source:
            continue
        variants = [('Socket position', study.installed)] if installed else study.loose
        for label, other in variants:
            shared, total = (own & other).bit_count(), (own | other).bit_count()
            if shared / total > best:
                winner = (study, label, own, other)
                best = shared / total
    return winner


def overlay(source, reference):
    result = Image.new('RGB', (32, 32), '#263342')
    for bits, color in ((source, '#efb15d'), (reference, '#58bfcb'), (source & reference, '#d9ddd8')):
        stencil = Image.frombytes('1', (32, 32), bits.to_bytes(128, 'big'))
        result.paste(color, (0, 0, 32, 32), stencil)
    return result


# The tips and bridge meet in the top five painted rows on the fixed 32px grid.
# A notch can open to the sky and therefore pass the enclosed-gap test. Look
# only between distinct parts. The forged variant has the bronze silhouette.
SHOULDERS = {'bridge': ('left_tip', 'right_tip'), 'left_tip': ('bridge',), 'right_tip': ('bridge',)}
UPPER = sum(1 << (1023 - 32*y - x) for y in range(1, 6) for x in range(1, 31))


def upper_notches(a, b):
    """Transparent pixels with a different neighbor on either side, as a bit mask."""
    between = ((a >> 1) & (b << 1)) | ((b >> 1) & (a << 1))
    return between & ~(a | b) & UPPER


def shoulders(source, studies, catalog, page):
    """One example with the most open shoulder pixels on each side. This is a warning only."""
    draw = ImageDraw.Draw(page)
    draw.line((18, 760, 1078, 760), fill='#445063')
    draw.text((18, 773), 'Upper seams    /    Check the profile in hand and against quartz', fill='#f5cf88', font_size=17)
    draw.text((18, 804), 'Single-pixel notches in rows 1 to 5. Forged iron shares the bronze outline.',
              fill='#d3dce4', font_size=15)
    chosen = {source.slot: source.piece}
    marked = 0
    for i, role in enumerate(SHOULDERS[source.slot]):
        pairs = [(s, upper_notches(source.installed, s.installed)) for s in studies if s.slot == role]
        # Use the same first alternate tip for tied profiles across bridge revisions.
        control = catalog[role][1] if role != 'bridge' and len(pairs) > 1 else catalog[role][0]
        example, bits = max(pairs, key=lambda pair: (pair[1].bit_count(), pair[0].piece is control))
        marked |= bits
        chosen[role] = example.piece
        label = role.replace('_', ' ').title()
        count = sum(bool(points) for _, points in pairs)
        text = f'{label}   {count} / {len(pairs)} with a notch. Showing {example.piece.path}'
        while draw.textlength(text, font_size=15) > 645:
            text = text[:-4] + '...'
        draw.text((18, 833+25*i), text, fill='#f5cf88' if count else '#d3dce4', font_size=15)
    tool = Image.new('RGBA', (32, 32))
    for role, pieces in catalog.items():
        tool.alpha_composite(chosen.get(role, pieces[0]).fitted[0])
    top = tool.crop((0, 0, 32, 15)).resize((192, 90), Image.Resampling.NEAREST)
    for x, bg in ((679, '#d8d5cc'), (882, '#59483b')):
        draw.rectangle((x, 779, x+191, 868), fill=bg)
        page.paste(top, (x, 779), top)
    points = [f'({x},{y})' for y in range(1, 6) for x in range(1, 31) if marked & (1 << (1023 - 32*y - x))]
    if points:
        note = 'Notches at ' + ', '.join(points[:5]) + (' ...' if len(points) > 5 else '')
        draw.text((679, 876), note, fill='#f5cf88', font_size=13)


def shape_sheets(catalog, destination):
    """Write a page per named proposal, or per non-stock design in a catalog review."""
    studies = [Study(slot, d, list(outlines(d.loose[0])), mask(d.fitted[0]))
               for slot, designs in catalog.items() for d in designs]
    proposals = any(s.piece.proposal for s in studies)
    destination.mkdir(parents=True, exist_ok=True)
    for source in studies:
        if not source.piece.proposal and (proposals or source.piece is catalog[source.slot][0]):
            continue
        same = [s for s in studies if s.slot == source.slot]
        others = [s for s in studies if s.slot != source.slot]
        cases = [('Study', (source, '', None, None)), ('Closest loose outline', nearest(source, same)),
                 ('Closest fitted outline', nearest(source, same, installed=True)),
                 ('Loose in other slots', nearest(source, others))]
        page = Image.new('RGB', (1100, 906 if source.slot in SHOULDERS else 763), '#1d2430')
        draw = ImageDraw.Draw(page)
        draw.text((18, 12), 'Compare silhouettes    /    First frame only', fill='#f5cf88', font_size=20)
        draw.text((18, 42), 'Only the overlap map aligns or turns loose outlines. '
                  'Compare material, construction and detail in the original views.', fill='#d3dce4', font_size=15)
        for x, title in [(18, 'Component'), (304, 'Loose'), (578, 'Fitted with stock'), (854, 'Overlap')]:
            draw.text((x, 75), title, fill='#ffffff', font_size=16)
        for index, (title, record) in enumerate(cases):
            if not record:
                continue
            study, orientation, own, other = record
            role, piece = study.slot, study.piece
            y = 104 + 164*index
            draw.line((18, y-3, 1078, y-3), fill='#445063')
            draw.text((18, y+12), title, fill='#f5cf88', font_size=16)
            draw.text((18, y+39), role.replace('_', ' ').title(), fill='#d2e1e9', font_size=16)
            name = piece.path
            if draw.textlength(name, font_size=16) > 270:
                keep = 15
                while draw.textlength(name[:keep] + '...' + name[-keep:], font_size=16) > 270:
                    keep -= 1
                name = name[:keep] + '...' + name[-keep:]
            draw.text((18, y+63), name, fill='#ffffff', font_size=16)
            tool = Image.new('RGBA', (32, 32))
            for slot, designs in catalog.items():
                tool.alpha_composite((piece if slot == role else designs[0]).fitted[0])
            for x, image in ((304, piece.loose[0]), (578, tool)):
                draw.rectangle((x, y+8, x+255, y+151), fill='#555c65')
                for size, dx in ((16, 8), (32, 32), (48, 70), (128, 127)):
                    tile = image.resize((size, size), Image.Resampling.NEAREST)
                    page.paste(tile, (x + dx, y + 80 - size//2), tile)
            if index:
                page.paste(overlay(own, other).resize((128, 128), Image.Resampling.NEAREST), (854, y+17))
                count = f'{(own & other).bit_count()} / {(own | other).bit_count()}'
                draw.text((997, y+46), count, fill='#ffffff', font_size=14)
                draw.text((997, y+67), 'shared', fill='#acc4d0', font_size=14)
                draw.text((18, y+105), orientation, fill='#acc4d0', font_size=15)
            else:
                key = [('Study only', '#efb15d'), ('Comparison only', '#58bfcb'), ('Shared', '#d9ddd8')]
                for j, (text, color) in enumerate(key):
                    draw.rectangle((854, y+35+j*31, 870, y+51+j*31), fill=color)
                    draw.text((882, y+34+j*31), text, fill='#d3dce4', font_size=15)
        if source.slot in SHOULDERS:
            shoulders(source, studies, catalog, page)
        page.save(destination / f'{source.slot}-{source.piece.path}.png')
