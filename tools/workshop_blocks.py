"""Runestone workshop parts. Export, or verify with --check, from the native pixel designs below."""

import argparse
import io
import json
from pathlib import Path

from PIL import Image

ROOT = Path(__file__).resolve().parents[1] / "src/main/resources"
ASSET = ROOT / "assets/examplemod"
DATA = ROOT / "data/examplemod"

# Front of the inset plate is 12 by 10 texels. The middle 10 by 8 carry the carving.
# The third colour belongs to the glint that rolls down an awakened rune.
RUNES = {
    "melting": ("Melting", "magma_block", ("b94723", "ff8b26", "fff186"), (
        ".....#....",
        "....##....",
        "..#.###...",
        ".###.##.#.",
        ".##..####.",
        ".##.#..##.",
        "..#.#..#..",
        "...####...",
    )),
    "distilling": ("Distillation", "brewing_stand", ("378460", "92ee89", "ffffc8"), (
        ".########.",
        "..#....#..",
        "...#..#...",
        "....##....",
        "..........",
        "....##....",
        ".#.####.#.",
        "..######..",
    )),
    "cleansing": ("Cleansing", "prismarine_crystals", ("2677af", "68e4ff", "e4fffc"), (
        ".......#..",
        "......###.",
        "..##...#..",
        ".#..##..#.",
        "......##..",
        "..##......",
        ".#..##..#.",
        "......##..",
    )),
    "unveiling": ("Unveiling", "spyglass", ("c47c20", "ffdb41", "fffacc"), (
        ".#..##..#.",
        "..........",
        "...####...",
        ".##....##.",
        "#...##...#",
        "#...##...#",
        ".##....##.",
        "...####...",
    )),
    "transfer": ("Transfer", "hopper", ("b43556", "ff7881", "ffe9ae"), (
        "......#...",
        ".......#..",
        ".########.",
        "......##..",
        "..##......",
        ".########.",
        "..#.......",
        "...#......",
    )),
    "influence": ("Influence", "ender_eye", ("6c46be", "cf8fff", "fff5ff"), (
        ".###..###.",
        ".##....##.",
        ".#.#..#.#.",
        "....##....",
        "....##....",
        "...#..#...",
        "...#..#...",
        "....##....",
    )),
    "binding": ("Binding", "sculk_catalyst", ("06767f", "22e5bd", "d4ffd6"), (
        "...####...",
        "..#....#..",
        ".##.##.##.",
        ".#..##..#.",
        ".#.####.#.",
        "..##..##..",
        "...#..#...",
        "....##....",
    )),
    "resonance": ("Resonance", "amethyst_shard", ("ac8e5b", "ffeabd", "fffffc"), (
        "....##....",
        ".#.#..#.#.",
        "#.#....#.#",
        "#.#.##.#.#",
        "#.#.##.#.#",
        "#.#....#.#",
        ".#.#..#.#.",
        "....##....",
    )),
}

PARTS = ("runic_intake", "runic_sluice", "runic_valve", "runic_dial")
STOCK = {
    "stone": "runestone",
    "black": "forge_soot",
    "steel": "anvil_workface_edge",
    "iron": "anvil_iron",
    "bronze": "forge_bronze",
    "trim": "workshop_brass",
    "jade": "workshop_patina",
}
# Hand-set bevels for small rims and the reclaimed copper frames.
METAL = (
    "1233332133332232",
    "2444554444545542",
    "1343444334434431",
    "1223333323432321",
    "0122223322222210",
    "2233344444433322",
    "3444455544554432",
    "1344434333334432",
    "1223332223323321",
    "0122221112222210",
    "2333344443333321",
    "3455455554445543",
    "2344334443334432",
    "1222333333223321",
    "1222221222212211",
    "0111111111111100",
)
PALETTES = {
    "workshop_brass": ["39241d", "644129", "8d5f34", "b38241", "d9aa59", "ffe39b"],
    "workshop_patina": ["142c2b", "1e423f", "2a5650", "3b7566", "639687", "9cc1a5"],
}

# The two shared plates have different recesses. A twelve-texel central dial leaves
# room for a projecting three-dimensional indicator, and a finial at twelve o'clock.
PLATES = {
    "workshop_dial": (
        "................",
        "....++++++++....",
        "...bB###GG#Bb...",
        "..b#o..#GG#o#b..",
        ".+Bo..#....#oB+.",
        ".+#.........##+.",
        ".+#.o......o.#+.",
        ".+G.........gG+.",
        ".+Gg.........G+.",
        ".+#.o......o.#+.",
        ".+##.........#+.",
        ".+Bo#......#oB+.",
        "..b#o..oo..o#b..",
        "...bB##GG##Bb...",
        "....++++++++....",
        "................",
    ),
    "workshop_tray": (
        "..bbbbbbbbbbbb..",
        ".bBBBBBBBBBBBBb.",
        "bB..#....&..#.Bb",
        "bB.#...&&....#Bb",
        "bB..&.gGGg&...Bb",
        "bB...gG##Gg...Bb",
        "bB..gG#..#Gg..Bb",
        "bB.&G#....#G&.Bb",
        "bB.&G#....#G&.Bb",
        "bB..gG#..#Gg..Bb",
        "bB...gG##Gg...Bb",
        "bB...&gGGg.&..Bb",
        "bB#....&&...#.Bb",
        "bB.#..&....#..Bb",
        ".bBBBBBBBBBBBBb.",
        "..bbbbbbbbbbbb..",
    ),
}
PIGMENT = dict(zip(".+bB#ogG&", [
    "302b29", "494039", "6d492f", "cd9a5b", "211e1e", "b58447", "407467", "86b8a4", "616257",
]))


def indexed(rows, palette):
    assert len(rows) == 16 and all(len(row) == 16 for row in rows)
    result = Image.new("RGB", (16, 16))
    result.putdata([tuple(bytes.fromhex(palette[key])) for row in rows for key in row])
    return result


def glyph(name, awake):
    _, _, colors, rows = RUNES[name]
    assert len(rows) == 8 and all(len(row) == 10 for row in rows)
    marks = {(x + 3, y + 4) for y, row in enumerate(rows) for x, c in enumerate(row) if c == "#"}
    stone = Image.open(ASSET / "textures/block/runestone.png").convert("RGB")
    frames = 6 if awake else 1
    result = Image.new("RGB", (16, 16 * frames))
    for i in range(frames):
        face = stone.copy()
        for x, y in marks:
            for dx, dy in ((-1, 0), (0, 1), (1, 0), (0, -1)):
                if (x + dx, y + dy) not in marks:
                    face.putpixel((x + dx, y + dy), (18, 19, 23))
        for x, y in marks:
            if awake:
                glint = (y + x // 4 - 2 * i) % 12 <= 1
                rgb = bytes.fromhex(colors[2 if glint else 1])
            else:
                rgb = bytes.fromhex(colors[0])
                if (x, y - 1) not in marks:
                    rgb = [(c * 2 + d) // 3 for c, d in zip(rgb, bytes.fromhex(colors[1]))]
            face.putpixel((x, y), tuple(rgb))
        result.paste(face, (0, 16 * i))
    return result


def box(a, b, material, *, emission=0, **sides):
    """One native texel per model unit, including little rivets and the inside of a trough."""
    x, y, z = a
    X, Y, Z = b
    assert all(0 <= lo < hi <= 16 for lo, hi in zip(a, b))
    uv = {
        "north": [16-X, 16-Y, 16-x, 16-y], "south": [x, 16-Y, X, 16-y],
        "east": [16-Z, 16-Y, 16-z, 16-y], "west": [z, 16-Y, Z, 16-y],
        "up": [x, z, X, Z], "down": [x, 16-Z, X, 16-z],
    }
    faces = {s: {"texture": "#" + sides.get(s, material), "uv": coords}
             for s, coords in uv.items() if sides.get(s, material)}
    block = {"from": a, "to": b, "faces": faces}
    if emission:
        block["light_emission"] = emission
    return block


def body(elements, **tiles):
    tiles = {**STOCK, **tiles, "particle": "runestone"}
    keys = {f["texture"][1:] for e in elements for f in e["faces"].values()}
    return {"parent": "minecraft:block/block",
            "textures": {k: "examplemod:block/" + tiles[k] for k in sorted(keys | {"particle"})},
            "elements": elements}


def controller(name):
    # Side rails stop short of the front so the placed component is readable from ground level.
    e = [
        box((0, 0, 0), (16, 2, 16), "stone", up="steel"),
        box((1, 2, 1), (15, 12, 15), "stone", east="black", west="black"),
        box((2, 2, 0.5), (14, 12, 1), "iron", north="glyph"),
        box((2, 2, 15), (14, 12, 15.5), "iron", south="glyph"),
        box((0, 12, 0), (16, 13, 16), "bronze", up="tray"),
        box((2, 13, 14), (14, 15, 16), "iron", up="trim"),
    ]
    for x in (0, 14):
        e += [
            box((x, 2, 0), (x+2, 12, 1), "bronze", north="trim"),
            box((x, 2, 15), (x+2, 12, 16), "bronze", south="trim"),
            box((x, 13, 4), (x+2, 15, 16), "iron", up="trim"),
        ]
    # Each kiln has its own profile around the tray and in the side recesses.
    for x in (0, 15):
        def strip(y, z, height, depth, tile):
            e.append(box((x, y, z), (x+1, y+height, z+depth), tile))
        if name == "melting":
            for z in (2, 5, 8, 11):
                strip(2, z, 9, 2, "iron")
                strip(11, z, 1, 2, "trim")
        elif name == "distilling":
            for y in (3, 6, 9):
                strip(y, 1, 1, 14, "jade")
                strip(y+1, 3, 1, 10, "trim")
        elif name == "cleansing":
            for i, y in enumerate((2, 3, 5, 6, 5, 3, 2)):
                strip(y, 1+i*2, 4, 2, "jade")
        elif name == "unveiling":
            for y, z, width in ((3, 4, 8), (4, 2, 2), (4, 12, 2), (5, 6, 4), (9, 2, 2), (9, 12, 2), (10, 4, 8)):
                strip(y, z, 4 if y == 5 else 1, width, "trim")
        elif name == "transfer":
            for y, z in ((3, 1), (7, 5)):
                strip(y, z, 2, 10, "trim")
                strip(y+2, z+3, 1, 4, "steel")
        elif name == "influence":
            for j in range(5):
                strip(2+2*j, 2+2*j, 2, 2, "trim")
                strip(2+2*j, 12-2*j, 2, 2, "jade")
        elif name == "binding":
            for z in (2, 11):
                strip(2, z, 10, 3, "jade")
            for y in (4, 8):
                strip(y, 5, 2, 6, "steel")
        elif name == "resonance":
            for j, height in enumerate((4, 6, 10, 6, 4)):
                strip(7-height//2, 1+3*j, height, 2, "trim" if j == 2 else "jade")
    return body(e, glyph=name+"_rune", tray="workshop_tray")


def intake():
    e = [
        box((1, 0, 1), (15, 2, 15), "stone", up="jade"),
        box((3, 2, 3), (13, 4, 13), "bronze"),
        box((4, 4, 4), (12, 7, 12), "stone"),
        box((2, 7, 2), (14, 9, 14), "iron", up="trim"),
        box((1, 9, 1), (15, 11, 15), "jade", up="black"),
    ]
    for i in (1, 13):
        e += [
            box((1, 11, i), (15, 14, i+2), "bronze", up="trim"),
            box((i, 11, 3), (i+2, 14, 13), "bronze", up="trim"),
        ]
    for x in (3, 11):
        e.append(box((x, 3, 2), (x+2, 7, 3), "trim"))
    return body(e)


def sluice():
    # Open ends. The liquid renderer runs in z=5..11 above this bed, through any number of tiles.
    e = [box((0, 4, 3), (16, 6, 13), "iron", up="black")]
    for z in (3, 11):
        e.append(box((0, 6, z), (16, 9, z+2), "jade", up="bronze"))
    for x in (1, 12):
        e.append(box((x, 3, 3), (x+3, 4, 13), "steel"))
        for z in (3, 11):
            e.append(box((x, 9, z), (x+3, 10, z+2), "trim"))
    return body(e)


def valve():
    # The cast cap anchors an alternating edge-on and face-on chain, ending in a pull ring.
    e = [
        box((3, 14, 4), (13, 16, 12), "stone", down="bronze"),
        box((5, 13, 5), (11, 14, 11), "trim"),
        box((7, 11, 7), (9, 13, 9), "iron"),
        box((6, 8, 7), (10, 9, 9), "steel"),
        box((7, 6, 7), (9, 8, 9), "iron"),
        box((4, 5, 7), (12, 6, 9), "trim"),
        box((4, 2, 7), (5, 5, 9), "trim"),
        box((11, 2, 7), (12, 5, 9), "trim"),
        box((4, 1, 7), (12, 2, 9), "trim"),
    ]
    for x in (6, 9):
        e.append(box((x, 9, 7), (x+1, 12, 9), "steel"))
    return body(e)


def dial():
    e = [
        box((1, 1, 13), (15, 15, 16), "stone", north="jade"),
        box((4, 4, 5), (12, 12, 13), "iron"),
        box((1, 3, 3), (15, 13, 5), "bronze"),
        box((3, 1, 3), (13, 3, 5), "trim"),
        box((3, 13, 3), (13, 15, 5), "trim"),
        box((2, 2, 2), (14, 14, 3), "steel", north="scale"),
        box((6, 6, 0), (10, 10, 2), "trim"),
        box((7, 10, 1), (9, 13, 2), "jade"),
    ]
    return body(e, scale="workshop_dial")


def materials():
    for key, colors in PALETTES.items():
        yield key, indexed(METAL, dict(zip("012345", colors)))
    for key, rows in PLATES.items():
        yield key, indexed(rows, PIGMENT)
    for name in RUNES:
        yield name+"_rune", glyph(name, False)
        yield name+"_rune_formed", glyph(name, True)


def recipe(name):
    if name in PARTS:
        design, ingredient, count = {
            "runic_sluice": (["C C", "RRR"], "copper_ingot", 6),
            "runic_intake": (["C C", " C ", " R "], "copper_ingot", 1),
            "runic_valve": ([" R ", " C ", " I "], "iron_chain", 1),
            "runic_dial": ([" I ", "CRC", " C "], "copper_ingot", 1),
        }[name]
        items = {"C": "minecraft:"+ingredient, "R": "examplemod:runestone"}
        if " I " in design:
            items["I"] = "minecraft:gold_ingot" if name == "runic_valve" else "minecraft:comparator"
    else:
        design, count = [" G ", "CKC", "RAR"], 1
        items = {"G": "#examplemod:runeglass", "K": "minecraft:"+RUNES[name.removesuffix("_rune")][1],
                 "A": "examplemod:ancient_ingot", "C": "minecraft:copper_ingot", "R": "examplemod:runestone"}
    assert set("".join(design)) - {" "} == items.keys()
    return {"type": "minecraft:crafting_shaped", "category": "misc", "pattern": design,
            "key": items, "result": {"id": "examplemod:"+name, "count": count}}


def states(name):
    normal = "examplemod:block/" + name
    if name == "runic_sluice":
        return {"variants": {"axis=x": {"model": normal}, "axis=z": {"model": normal, "y": 90}}}
    variants = {}
    for index, facing in enumerate(("north", "east", "south", "west")):
        rotation = {"y": index*90} if index else {}
        if name in PARTS:
            variants["facing="+facing] = {"model": normal, **rotation}
        else:
            for formed in (False, True):
                key = f"facing={facing},formed={str(formed).lower()}"
                variants[key] = {"model": normal + ("_formed" if formed else ""), **rotation}
    return {"variants": variants}


def hammered_plate():
    # Small facets, drawn grain and scuffs. Vertex tint selects each alloy.
    import random
    rng = random.Random(1731)
    surface = Image.new("RGB", (64, 64))
    for y in range(64):
        x = 0
        while x < 64:
            width = rng.choice((1, 1, 2, 2, 3, 4))
            shade = rng.choice((191, 212, 218, 221, 227, 234, 238, 246, 254))
            for j in range(x, min(x + width, 64)):
                surface.putpixel((j, y), (shade, shade, shade))
            x += width
    for _ in range(55):
        x, y = rng.randrange(64), rng.randrange(63)
        surface.putpixel((x, y), (168, 167, 161))
        surface.putpixel((x, y+1), (255, 252, 244))
    out = io.BytesIO()
    surface.save(out, format="PNG")
    return out.getvalue()


def exports():
    yield ASSET / "textures/effect/hammered_metal.png", hammered_plate()
    yield ASSET / "blockstates/formed_workshop_frame.json", {
        "variants": {"": {"model": "examplemod:block/formed_workshop_frame"}}}
    yield ASSET / "models/block/formed_workshop_frame.json", {
        "textures": {"particle": "examplemod:block/runestone"}}
    for name, material in materials():
        path = ASSET / "textures/block" / (name+".png")
        out = io.BytesIO()
        material.save(out, format="PNG")
        yield path, out.getvalue()
        if name.endswith("_formed"):
            yield path.with_suffix(".png.mcmeta"), {"animation": {"frametime": 6, "interpolate": True}}
    for name, factory in zip(PARTS, (intake, sluice, valve, dial)):
        yield ASSET / "models/block" / (name+".json"), factory()
    labels = {key+"_rune": "Rune of "+data[0] for key, data in RUNES.items()}
    labels.update({key: key.replace("_", " ").title() for key in PARTS})
    for rune in RUNES:
        name = rune+"_rune"
        model = controller(rune)
        yield ASSET / "models/block" / (name+".json"), model
        yield ASSET / "models/block" / (name+"_formed.json"), {
            "parent": "examplemod:block/"+name, "textures": {"glyph": "examplemod:block/"+name+"_formed"}}
    for name in labels:
        yield ASSET / "blockstates" / (name+".json"), states(name)
        yield ASSET / "items" / (name+".json"), {
            "model": {"type": "minecraft:model", "model": "examplemod:block/"+name}}
        yield DATA / "recipe" / (name+".json"), recipe(name)
        yield DATA / "loot_table/blocks" / (name+".json"), {"type": "minecraft:block", "pools": [{
            "rolls": 1, "entries": [{"type": "minecraft:item", "name": "examplemod:"+name}],
            "conditions": [{"condition": "minecraft:survives_explosion"}]}]}
    picks = ROOT / "data/minecraft/tags/block/mineable/pickaxe.json"
    mineable = json.loads(picks.read_text())
    names = ["examplemod:"+key for key in labels]
    values = [v for v in mineable["values"] if v not in names]
    i = values.index("examplemod:casting_bench") + 1
    mineable["values"] = values[:i] + names + values[i:]
    yield picks, mineable
    lang = ASSET / "lang/en_us.json"
    names = {kind+".examplemod."+key: label for kind in ("block", "item") for key, label in labels.items()}
    result = {}
    for k, v in json.loads(lang.read_text()).items():
        if k not in names:
            result[k] = v
        if k == "block.examplemod.casting_bench":
            result.update(names)
    yield lang, result


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--check", action="store_true")
    args = parser.parse_args()
    stale = []
    for path, content in exports():
        if isinstance(content, bytes):
            output = content
        elif "elements" in content:
            # One line per box keeps the exported block models small and diffable.
            elements = content.pop("elements")
            head = json.dumps(content, indent=2)[:-2]
            rows = ",\n    ".join(json.dumps(e, separators=(",", ":")) for e in elements)
            output = (head + ',\n  "elements": [\n    ' + rows + '\n  ]\n}\n').encode()
        else:
            output = (json.dumps(content, indent=2)+"\n").encode()
        if args.check:
            if not path.exists() or path.read_bytes() != output:
                stale.append(path.name)
        else:
            path.parent.mkdir(parents=True, exist_ok=True)
            path.write_bytes(output)
    if stale:
        raise SystemExit("Stale workshop blocks: " + ", ".join(stale))
    print("Checked 8 formed and unformed runes and 4 workstation parts.")


if __name__ == "__main__":
    main()
