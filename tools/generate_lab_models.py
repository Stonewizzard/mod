"""Generate the lab's single-cell block models. Minecraft's default UVs follow model pixels."""
import argparse
import json
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1] / "src/main/resources"
MATERIALS = {
    "ceramic": "quartz_block_side", "rail": "iron_block", "alloy": "cyan_terracotta",
    "seam": "gray_concrete", "optic": "black_concrete", "coil": "cut_copper",
    "cable": "oxidized_copper", "signal": "diamond_block", "lamp": "sea_lantern",
    "orange": "orange_concrete"
}
FACES = "north south east west up down".split()


class Instrument:
    def __init__(self):
        self.elements = []

    def box(self, material, x, y, z, xx, yy, zz, **overrides):
        start, end = [x, y, z], [xx, yy, zz]
        assert all(0 <= a < b <= 16 for a, b in zip(start, end))
        faces = {}
        for side in FACES:
            name = overrides.get(side, material)
            if name:
                assert name in MATERIALS
                faces[side] = {"texture": "#" + name}
        for other in self.elements:
            if all(max(a, b) < min(c, d) for a, b, c, d in zip(
                    start, other["from"], end, other["to"])):
                raise ValueError(f"Intersecting parts {start} and {other['from']}")
        self.elements.append({"from": start, "to": end, "faces": faces})

    def model(self):
        textures = {key: "minecraft:block/" + name for key, name in MATERIALS.items()}
        return {"parent": "minecraft:block/block", "textures": {"particle": "#ceramic", **textures},
                "elements": self.elements}


def imager(preview=False):
    model = Instrument()
    box = model.box
    # Inset rubber runners, porcelain foot, copper bus.
    for x in (1, 12):
        box("optic", x, 0, 1, x+3, 1, 15)
    box("ceramic", 1, 1, 1, 15, 2.5, 15, down="alloy", north="seam", up="seam")
    box("coil", 1.5, 2.5, 1.5, 14.5, 3, 14.5)
    box("seam", 1, 3, 5, 15, 11, 15, up="optic")
    # Front panel, sealed CRT surround and five selector paddles. In the world the
    # active image floats just in front of the engraved standby reticle (z=0.8).
    box("ceramic", 0, 3, 1, 16, 15, 5, north="optic", down="alloy")
    for x in (0, 15):
        box("ceramic", x, 4, 0, x+1, 14, 1, north="rail")
    for y in (3, 14):
        box("ceramic", 1, y, 0, 15, y+1, 1, north="alloy" if y == 3 else "ceramic",
            up="seam" if y == 3 else "ceramic")
    box("seam", 1, 4, .45, 1.5, 14, 1)
    box("seam", 11.5, 4, .45, 12, 14, 1)
    box("alloy", 12, 4, .5, 15, 14, 1)
    for i in range(5):
        y = 4.5 + 2*i
        box("seam", 12.5, y-.25, .25, 14.5, y+1.25, .5)
        box("cable" if i < 4 else "orange", 12.75, y, .1, 14.25, y+1, .25)
    for x in (3, 9):
        box("cable", x, 8, .85, x+1, 10, 1)
        for y in (7, 10):
            a = x+1 if x == 3 else x-1
            box("signal", a, y, .85, a+1, y+1, 1)
    for y in (6, 11):
        box("signal", 5, y, .85, 8, y+1, 1)
    box("lamp", 5.5, 8, .85, 7.5, 10, 1)
    # Side cooling ribs, split housings, keyed identification stripe.
    for x in (0, 15):
        box("ceramic", x, 4, 6, x+1, 5.5, 13)
        box("ceramic", x, 9, 6, x+1, 10, 13)
        box("ceramic", x, 5.5, 12, x+1, 9, 13)
        for z in (6, 8, 10):
            box("coil", x+.2, 5.5, z, x+.8, 9, z+1)
    # Raised optical bed. The scanning head rides the two rails, with a clear gap below.
    for x in (1, 13):
        box("alloy", x, 11, 5, x+2, 14, 15)
        box("ceramic", x, 14, 5, x+2, 15, 15)
        box("signal", x+.5, 15, 6, x+1.5, 15.25, 10)
        box("orange", x+.5, 15, 11, x+1.5, 15.25, 12)
    for z in (7, 11):
        box("rail", 3, 12, z, 13, 12.75, z+.75)
    box("cable", 3, 11, 13, 13, 13, 15, up="ceramic")
    box("seam", 4, 11.25, 15, 12, 12.75, 15.5)
    box("signal", 5, 11.5, 15.5, 11, 12.5, 15.75)
    for x in (3, 6, 9, 12):
        box("coil", x, 3.5, 15, x+1, 9.5, 15.5)
    for i in range(5):
        box("cable", 3.5+2*i, 11, 6, 4.5+2*i, 11.125, 12.5)
    if preview:
        # The held model has no block entity. Rest the carriage on the left stop.
        box("seam", 3.1, 12.75, 6.5, 5.9, 14.5, 12.5)
        box("ceramic", 3.25, 14.5, 6.75, 5.75, 15.25, 12.25)
        box("coil", 3.5, 15.25, 7.5, 5.5, 15.6, 11.5)
        box("optic", 3.75, 15.6, 8, 5.25, 15.75, 11)
        box("alloy", 3.5, 13, 12.5, 5.5, 15, 13.75)
        box("optic", 3.75, 13.25, 13.75, 5.25, 14.75, 14.25)
    return model.model()


def microscope(preview=False):
    model = Instrument()
    box = model.box
    # Two instrument feet, base, matched glass slides and paired gauge windows.
    for x in (1, 12):
        box("optic", x, 0, 1, x+3, 1, 15)
    box("alloy", 1, 1, 1, 15, 2, 15)
    box("ceramic", 0, 2, .5, 16, 4, 16, down="seam")
    for x, channel in ((4, "orange"), (12, "signal")):
        box("optic", x-3.25, 2.25, .2, x+3.25, 3.75, .5)
        box("seam", x-3.5, 4, 1, x+3.5, 4.5, 9)
        box("alloy", x-3, 4.5, 2, x+3, 4.75, 8)
        box(channel, x-1.5, 4.5, 1, x+1.5, 4.75, 2)
        for side in (x-3.5, x+3):
            box("rail", side, 4.5, 3, side+.5, 5, 7)
    # Cast spine and rack, with opposed copper focus wheels.
    box("seam", 5, 4, 10, 11, 5, 15)
    box("ceramic", 6, 5, 10, 10, 11, 15, north="alloy")
    box("rail", 7, 5, 9.5, 9, 11, 10)
    for x in (4.5, 10):
        box("coil", x, 6, 10.5, x+1.5, 10, 14.5)
    for x in (4, 11.5):
        box("seam", x, 7, 11.5, x+.5, 9, 13.5)
    # Fixed optical bridge and two illuminated identification rings.
    box("ceramic", 6, 11, 9.5, 10, 14, 15)
    box("ceramic", 1.5, 11.5, 4, 14.5, 14, 9.5, down="alloy")
    for x, channel in ((4, "orange"), (12, "signal")):
        box("seam", x-2, 11, 4, x+2, 11.5, 8)
        box(channel, x-1.5, 12, 3.75, x+1.5, 13, 4)
    # Binocular head. Both eyecups face the person operating the instrument.
    box("alloy", 4.5, 14, 5, 11.5, 15.5, 10)
    for x in (6.5, 9.5):
        box("optic", x-1.25, 14, 2, x+1.25, 16, 5)
        box("cable", x-1, 14.25, 1.75, x+1, 15.75, 2)
        box("signal", x-.5, 14.5, 1.5, x+.5, 15.5, 1.75)
    if preview:
        # Both objectives retract until the first slide arrives.
        for x in (4, 12):
            box("rail", x-1.5, 9.9, 4.5, x+1.5, 11, 7.5)
            box("optic", x-1.75, 9.25, 4.25, x+1.75, 9.9, 7.75)
    return model.model()


def locator(preview=False):
    model = Instrument()
    box = model.box
    # Levelling pads, four registration marks and a dark rotating bearing.
    for x in (1, 11):
        for z in (1, 11):
            box("optic", x, 0, z, x+4, 1, z+4)
            box("rail", x+.5, 1, z+.5, x+3.5, 1.5, z+3.5)
    box("ceramic", 1, 1.5, 1, 15, 3, 15, down="alloy")
    box("seam", 2, 3, 2, 14, 3.5, 14)
    box("alloy", 3, 3.5, 3, 13, 4, 13)
    for x in (2, 10):
        box("coil", x, 2, .75, x+4, 2.5, 1)
    box("optic", 6.5, 1.75, .75, 9.5, 2.75, 1)
    box("signal", 7, 2, .5, 9, 2.5, .75)
    for x in (2, 13):
        for z in (3, 11):
            box("rail", x, 3.5, z, x+1, 3.75, z+2)
    box("orange", 7, 3.5, 13, 9, 3.75, 14)
    if preview:
        # Parked version for the inventory only. The in-world yoke and sight turn independently.
        box("seam", 4, 4, 5, 12, 5, 11)
        for x in (3.5, 11):
            box("ceramic", x, 5, 6.25, x+1.5, 11.75, 9.75)
        for x in (3, 12.5):
            box("coil", x, 8.5, 6.5, x+.5, 11.5, 9.5)
        for x in (2.65, 13):
            box("alloy", x, 9.25, 7.25, x+.35, 10.75, 8.75)
        for x in (5, 10.5):
            box("rail", x, 9.25, 7.25, x+.5, 10.75, 8.75)
        box("seam", 5.5, 8, 5.5, 10.5, 12, 10.5)
        for y in (7.5, 12):
            box("ceramic", 5.5, y, 5.5, 10.5, y+.5, 10.5)
        box("coil", 6, 8, 5, 10, 12, 5.5)
        box("alloy", 6.25, 8.25, 4, 9.75, 11.75, 5)
        box("optic", 6.5, 8.5, 3.75, 9.5, 11.5, 4)
        box("signal", 7, 9, 3.5, 9, 11, 3.75)
        box("cable", 7.25, 9.25, 3.4, 8.75, 10.75, 3.5)
        box("rail", 6.25, 8.25, 10.5, 9.75, 11.75, 11)
        box("seam", 6.5, 9.25, 11, 9.5, 10.75, 11.25)
    return model.model()


def render(name, design):
    model = design()
    target = "examplemod:block/" + name
    path = Path("assets/examplemod")
    yield path / "models/block" / (name + ".json"), model
    yield path / "blockstates" / (name + ".json"), {"variants": {
        "facing=" + side: {"model": target, "y": i*90}
        for i, side in enumerate(("north", "east", "south", "west"))}}
    # Keep vanilla block scale. Face the controls towards the viewer and lift the
    # instrument above the bottom edge of the first-person camera in either hand.
    held = {"rotation": [-6, 175, 0], "translation": [.5, 4, -2.6], "scale": [.4, .4, .4]}
    yield path / "models/block" / (name + "_parked.json"), {
        "parent": target,
        "display": {"firstperson_righthand": held, "firstperson_lefthand": held},
        "elements": design(preview=True)["elements"]}
    yield path / "items" / (name + ".json"), {
        "model": {"type": "minecraft:model", "model": target + "_parked"}}
    yield Path("data/examplemod/loot_table/blocks") / (name + ".json"), {
        "type": "minecraft:block", "pools": [{"rolls": 1,
        "entries": [{"type": "minecraft:item", "name": "examplemod:" + name}],
        "conditions": [{"condition": "minecraft:survives_explosion"}]}]}


if __name__ == "__main__":
    parser = argparse.ArgumentParser()
    parser.add_argument("--check", action="store_true")
    args = parser.parse_args()
    for name, design in [("strata_imager", imager), ("comparison_microscope", microscope),
                         ("surface_locator", locator)]:
        for path, data in render(name, design):
            target = ROOT / path
            if args.check:
                if json.loads(target.read_text()) != data:
                    raise SystemExit("Stale lab model: " + str(path))
            elif "elements" in data:
                config = json.dumps({k: v for k, v in data.items() if k != "elements"}, indent=2)
                elements = ",\n".join("    " + json.dumps(box) for box in data["elements"])
                target.write_text(config[:-2] + ',\n  "elements": [\n' + elements + '\n  ]\n}\n')
            else:
                target.write_text(json.dumps(data, indent=2) + "\n")
        print(name, len(design()["elements"]), "placed and",
              len(design(preview=True)["elements"]), "held cuboids within one cell")
