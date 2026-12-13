"""Author the Badlands station. North approach, Y=3 at the surface. No dependencies."""
import argparse
import gzip
import io
import json
from pathlib import Path
import struct

DATA = Path(__file__).resolve().parents[1] / "src/main/resources/data/examplemod"
ID = "examplemod:survey_station"
SIZE = (13, 10, 13)
CACHE = (4, 1, 8)
MARKER = (3, 6, 4)
blocks = {}


def put(x, y, z, block, **properties):
    assert all(0 <= i < n for i, n in zip((x, y, z), SIZE))
    blocks[x, y, z] = ("minecraft:" + block, tuple(sorted(properties.items())))


def stair(x, y, z, material="red_sandstone", facing="north"):
    put(x, y, z, material + "_stairs", facing=facing, half="bottom", shape="straight",
        waterlogged="false")


def slab(x, y, z, material):
    put(x, y, z, material + "_slab", type="bottom", waterlogged="false")


def stone(x, y, z):
    return ("deepslate_bricks", "cracked_deepslate_bricks", "polished_deepslate",
            "deepslate_bricks", "cobbled_deepslate")[(3*x + 2*y + z*z + z) % 5]


def station():
    # A rounded rock skirt, with the damaged edges stepped back into the slope.
    # Leave the corners out entirely. Explicit air clears the approach and interior.
    layers = ("red_sandstone", "terracotta", "orange_terracotta", "red_sandstone")
    for x in range(13):
        for z in range(13):
            d = (x-6)**2 + (z-6)**2
            if d > 43:
                continue
            top = 3 if d <= 32 or (4 <= x <= 8 and z <= 2) else 2 if d < 39 else 1
            for y in range(top+1):
                put(x, y, z, layers[y])
            if top == 3:
                for y in range(4, 10):
                    put(x, y, z, "air")

    # Buried assay room. Dark skirting, a horizontal copper seam and pale lintels.
    for x in range(3, 10):
        for z in range(5, 11):
            for y in range(5):
                put(x, y, z, stone(x, y, z))
            for y in range(1, 4):
                if 5 <= x <= 7 and 6 <= z <= 9:
                    put(x, y, z, "air")
                elif y == 2:
                    put(x, y, z, "cyan_terracotta" if z % 3 else "cut_red_sandstone")
                elif y == 3:
                    put(x, y, z, "smooth_sandstone")
            if z >= 7 and x not in (3, 9):
                put(x, 4, z, "cut_red_sandstone" if x % 2 else "orange_terracotta")
    # A sideways hammer in the floor, pointing to the only sealed container.
    for x, z in ((5, 7), (5, 8), (5, 9), (6, 8), (7, 8)):
        put(x, 0, z, "stripped_warped_stem", axis="y" if x == 5 else "x")
    put(4, 2, 8, "waxed_exposed_chiseled_copper")
    put(*CACHE, "barrel", facing="east", open="false")
    for x in (4, 8):
        put(x, 2, 7, "cut_red_sandstone")
        put(x, 2, 9, "chiseled_sandstone")
    put(8, 2, 8, "waxed_exposed_copper_bulb", lit="true", powered="false")
    put(6, 2, 10, "waxed_exposed_copper_bulb", lit="true", powered="false")
    for x in (5, 7):
        put(x, 3, 8, "stripped_dark_oak_log", axis="z")
    for z in (7, 9):
        for x in (5, 6, 7):
            put(x, 3, z, "stripped_dark_oak_log", axis="x")

    # Repeated survey stamps. The haft disappears down a flight of three steps.
    for x, z in ((5, 0), (6, 0), (7, 0), (6, 1), (6, 2)):
        put(x, 3, z, "stripped_warped_stem", axis="z" if z else "y")
    for z in range(3, 6):
        step = 6-z
        for x in (5, 6, 7):
            for y in range(step+1, 6):
                put(x, y, z, "air")
            stair(x, step, z, "warped" if x == 6 else "red_sandstone")
        for x in (4, 8):
            for y in range(step, 4):
                put(x, y, z, stone(x, y, z))
            put(x, step, z, "cut_sandstone")
    put(6, 0, 6, "stripped_warped_stem", axis="z")
    for x in (5, 6, 7):
        put(x, 3, 6, "air")  # Headroom where the last half step meets the tunnel.

    # Sectioned cliff face behind the broken timber gantry. Wind and subsidence
    # have dropped the right end, revealing a split ochre and chalk band.
    stripes = ("cut_red_sandstone", "yellow_terracotta", "white_terracotta",
               "red_terracotta", "orange_terracotta")
    for z, heights in ((6, (6, 8, 8, 7, 5, 4, 4, 5, 6, 5, 4)),
                       (7, (5, 6, 7, 6, 5, 5, 4, 4, 5, 5, 4))):
        for x, high in enumerate(heights, start=1):
            for y in range(4, high + 1):
                put(x, y, z, stripes[y - 4 + (1 if x > 7 else 0)])
    for x, z in ((1, 6), (3, 6), (4, 7), (9, 6), (10, 7)):
        y = max(y for (a, y, b), (name, _) in blocks.items()
                if a == x and b == z and name != "minecraft:air")
        slab(x, y+1, z, "red_sandstone")

    # An offset bronze datum under a chiseled glyph. The beam points east over
    # the stair, so a rotated template can also be oriented from one marker.
    put(3, 4, 4, "polished_deepslate")
    put(3, 5, 4, "waxed_oxidized_cut_copper")
    put(*MARKER, "chiseled_red_sandstone")
    for x in range(3, 7):
        put(x, 7, 4, "stripped_dark_oak_log", axis="x")
    for z in (5, 6):
        put(3, 7, z, "stripped_dark_oak_log", axis="z")
    put(3, 8, 4, "polished_deepslate_wall", up="true")
    put(5, 6, 4, "lantern", hanging="true", waterlogged="false")
    slab(6, 8, 4, "waxed_exposed_cut_copper")
    put(4, 4, 4, "cut_red_sandstone")
    stair(4, 5, 4, "deepslate_brick", "west")
    # Broken opposite jamb, a fallen beam and the exposed ends of survey pins.
    put(9, 4, 4, "deepslate_bricks")
    put(9, 5, 4, "cut_red_sandstone")
    slab(9, 6, 4, "deepslate_brick")
    for x in range(8, 11):
        put(x, 4, 3, "stripped_dark_oak_log", axis="x")
    for x, z in ((4, 1), (8, 2), (4, 3), (8, 3)):
        slab(x, 4, z, "waxed_oxidized_cut_copper")
    for x, z in ((2, 3), (3, 2), (2, 8), (9, 8), (6, 10), (8, 9)):
        slab(x, 4 if z < 8 or x < 3 else 5, z, "red_sandstone")
    put(8, 4, 5, "cracked_deepslate_bricks")
    slab(8, 5, 5, "cobbled_deepslate")

    # The teal head can sit three blocks above the hillside. Give it a worn
    # side flight so the path stays usable without digging through the stamp.
    for x in range(8, 12):
        y = 11 - x
        for z in (0, 1):
            for b in range(y):
                put(x, b, z, layers[b])
            stair(x, y, z, "smooth_red_sandstone" if (x + z) % 3 else "red_sandstone", "west")
            for b in range(y + 1, 9):
                put(x, b, z, "air")
    for x in (9, 10, 11):
        top = 11 - x
        for y in range(top + 1):
            put(x, y, 2, layers[y])
        if x != 10:
            slab(x, top + 1, 2, "red_sandstone")


def validate():
    assert [p for p, (name, _) in blocks.items() if name == "minecraft:barrel"] == [CACHE]
    assert [p for p, (name, _) in blocks.items() if name == "minecraft:chiseled_red_sandstone"] == [MARKER]
    solid = {p for p, (name, _) in blocks.items() if name != "minecraft:air"}
    # Every mass must be attached to the foundation, even over a ravine.
    reached = {p for p in solid if p[1] == 0}
    todo = list(reached)
    while todo:
        x, y, z = todo.pop()
        for p in ((x-1,y,z),(x+1,y,z),(x,y-1,z),(x,y+1,z),(x,y,z-1),(x,y,z+1)):
            if p in solid and p not in reached:
                todo.append(p)
                reached.add(p)
    assert reached == solid, solid-reached
    for p in solid:
        x, y, z = p
        if blocks[p][0].endswith("_slab"):
            assert (x, y-1, z) in solid, p
    for x in range(8, 12):
        for z in (0, 1):
            y = 11-x
            assert dict(blocks[x, y, z][1]).get("facing") == "west"
            assert all(blocks[x, y+dy, z][0] == "minecraft:air" for dy in (1, 2, 3))
    for z in range(10):
        y = min(3, max(0, 6-z))
        for x in (5, 6, 7):
            assert (x, y, z) in solid
            for dy in range(1, 3):
                assert blocks[x, y+dy, z][0] == "minecraft:air", (x, y+dy, z)


# The template needs only four NBT tag types. Keep the binary reproducible.
def string(value):
    raw = value.encode("ascii")
    return struct.pack(">H", len(raw)) + raw


def encode(kind, value):
    if kind == 3:
        return struct.pack(">i", value)
    if kind == 8:
        return string(value)
    if kind == 9:
        child, entries = value
        return struct.pack(">Bi", child, len(entries)) + b"".join(encode(child, e) for e in entries)
    if kind == 10:
        return b"".join(bytes([t]) + string(k) + encode(t, v) for k, (t, v) in value.items()) + b"\0"
    raise ValueError(kind)


def template():
    palette, entries, indices = [], [], {}
    for pos, state in sorted(blocks.items(), key=lambda pair: pair[0][::-1]):
        if state not in indices:
            indices[state] = len(palette)
            name, props = state
            # Data version 5023 stores block states as id/properties. A modern
            # template with legacy Name/Properties keys would load entirely as air.
            record = {"id": (8, name)}
            if props:
                record["properties"] = (10, {k: (8, v) for k, v in props})
            palette.append(record)
        entry = {"pos": (9, (3, pos)), "state": (3, indices[state])}
        if pos == CACHE:
            entry["nbt"] = (10, {"id": (8, "minecraft:barrel"),
                                 "LootTable": (8, "examplemod:chests/quarry_cache")})
        entries.append(entry)
    root = {"DataVersion": (3, 5023), "size": (9, (3, SIZE)), "palette": (9, (10, palette)),
            "blocks": (9, (10, entries)), "entities": (9, (10, []))}
    out = io.BytesIO()
    with gzip.GzipFile(fileobj=out, mode="wb", mtime=0) as stream:
        stream.write(b"\x0a\0\0" + encode(10, root))
    return out.getvalue()


def generate():
    station()
    validate()
    yield "structure/survey_station.nbt", template()
    files = {
        "tags/worldgen/biome/has_structure": {"replace": False, "values": [
            "minecraft:badlands", "minecraft:eroded_badlands", "minecraft:wooded_badlands"]},
        "tags/worldgen/structure": {"replace": False, "values": [ID]},
        "worldgen/structure": {
            "type": "minecraft:jigsaw", "biomes": "#examplemod:has_structure/survey_station",
            "step": "surface_structures", "spawn_overrides": {}, "terrain_adaptation": "beard_thin",
            "start_pool": ID, "size": 1, "start_height": {"absolute": -3},
            "project_start_to_heightmap": "WORLD_SURFACE_WG", "max_distance_from_center": 32,
            "use_expansion_hack": False},
        "worldgen/structure_set": {
            "structures": [{"structure": ID, "weight": 1}],
            "placement": {"type": "minecraft:random_spread", "salt": 8729561,
                          "spacing": 56, "separation": 28}},
        "worldgen/template_pool": {
            "name": ID, "fallback": "minecraft:empty", "elements": [{"weight": 1, "element": {
                "element_type": "minecraft:single_pool_element", "location": ID,
                "processors": "minecraft:empty", "projection": "rigid"}}]},
    }
    for folder, obj in files.items():
        yield folder + "/survey_station.json", (json.dumps(obj, indent=2) + "\n").encode()


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--check", action="store_true")
    args = parser.parse_args()
    for name, contents in generate():
        path = DATA / name
        if args.check:
            if not path.exists() or path.read_bytes() != contents:
                raise SystemExit(f"Out of date: {path}")
        else:
            path.parent.mkdir(parents=True, exist_ok=True)
            path.write_bytes(contents)
    print(f"Survey station: {len(blocks)} cells, one cache, valid walkway")
