"""Make a standalone, optional Creative test pack from the actual workshop plans."""
from collections import Counter
from io import BytesIO
import json
from pathlib import Path
import re
from zipfile import ZipFile, ZipInfo, ZIP_DEFLATED

ROOT = Path(__file__).resolve().parents[1]
JAVA = ROOT / "src/main/java/com/example/examplemod"
PACK = ROOT / "docs/playtest/workshops.zip"

# Command, X at the center of the build, distance north to the front row in /function ad:all.
COURT = {
    ("FOUNDRY", 1): ("foundry", -6, 3),
    ("STILL", 1): ("still", 6, 3),
    ("BATH", 1): ("bath", -11, 9),
    ("UNVEILER", 1): ("unveil", -11, 15),
    ("TRANSFER", 1): ("transfer", 11, 7),
    ("INFLUENCE", 0): ("influence", -11, 19),
    ("SCULK", 1): ("temple", 0, 10),
    ("ARRAY", 2): ("willow", -11, 26),
    ("ARRAY", 11): ("spindle", 11, 26),
}
BLOCKS = {
    "#": "runestone", "g": "runeglass", "r": "red_runeglass", "b": "blue_runeglass",
    "v": "purple_runeglass", "t": "tinted_runeglass", "a": "cyan_runeglass",
    "s": "minecraft:sculk", "w": "minecraft:water",
    "=": "runic_sluice[axis=x]", "e": "runic_sluice[axis=x]",
}
for codes, fitting in (("hHcCoO", "intake"), ("lLqRpP", "valve"), ("dD", "dial")):
    for code in codes:
        BLOCKS[code] = "runic_" + fitting + "[facing=south]"


def plans():
    kinds = dict(re.findall(r'([A-Z]+)\("([a-z_]+)",', (JAVA / "WorkshopKind.java").read_text()))
    source = (JAVA / "WorkshopPattern.java").read_text().split("ALL = List.of(")[1].split("));")[0]
    result = {}
    for kind, args in re.findall(r'(?:plan|new WorkshopPattern)\(WorkshopKind\.(\w+),([^)]*)', source):
        if kind in ("BELL", "GRAFTING"):  # Outside the nine-workshop Creative yard.
            continue
        numbers = [int(n) for n in re.findall(r'\d+', args.split('"')[0])]
        layout, left, front = ([0] + numbers if len(numbers) == 2 else numbers)
        layers = [s.split("/") for s in re.findall(r'"([^"]+)"', args)]
        # The temple controller sits five blocks above the foot of its staircase.
        # Keep the pack anchored at ground level even when the rune is elevated.
        assert any(rows[front][left] == "@" for rows in layers)
        assert len({len(rows) for rows in layers}) == len({len(row) for rows in layers for row in rows}) == 1
        assert sum(row.count("@") for rows in layers for row in rows) == 1
        # The retired plans only serve previously saved controllers.
        if (layout == 0 and kind in ("FOUNDRY", "STILL", "BATH", "UNVEILER", "TRANSFER", "SCULK")
                or kind == "ARRAY" and layout not in (2, 11)):
            continue
        result[kind, layout] = (layers, kinds[kind])
    assert result.keys() == COURT.keys()
    return result


def pos(x, y, z):
    return " ".join("~" + (str(n) if n else "") for n in (x, y, z))


def generate(entries):
    checks = ['execute unless entity @s[gamemode=creative] run return run tellraw @s "Use Creative mode to place workshops."']
    blocks, water, runes, verify = [], [], [], []
    claimed = set()
    for (layers, rune), (name, center, distance) in entries:
        width = len(layers[0][0])
        for y, rows in enumerate(layers):
            for z, row in enumerate(rows):
                for x, code in enumerate(row):
                    at = pos(center + x - width // 2, y, -distance - z)
                    assert at not in claimed
                    claimed.add(at)
                    # Preflight the whole volume, including moving parts and spaces between supports.
                    fail = f'run return run tellraw @s "No room for {name} at {at}. Find clear space north of you."'
                    checks.append(f"execute unless loaded {at} {fail}")
                    checks.append(f"execute unless block {at} minecraft:air {fail}")
                    if code in "._":
                        continue
                    state = rune + "[facing=south]" if code == "@" else BLOCKS[code]
                    if ":" not in state:
                        path = ROOT / "src/main/resources/assets/examplemod/blockstates"
                        assert (path / (state.split("[")[0] + ".json")).exists(), state
                        state = "examplemod:" + state
                    target = runes if code == "@" else water if code == "w" else blocks
                    target.append(f"setblock {at} {state} keep")
                    if code == "@":
                        verify.append(f'execute unless block {at} examplemod:{rune}[formed=true] run return run tellraw @s "Check {name} at {at}."')
    # Place basin walls before water, then let the real rune discover each complete frame.
    lines = checks + blocks + water + runes + ['tellraw @s "Placed north of you. Allow a moment for the runes to form."']
    return lines, verify


def build():
    designs = plans()
    files = {"pack.mcmeta": json.dumps({"pack": {
        "description": "Ancient Discoveries | Creative workshops | Minecraft 26.3",
        "min_format": 88, "max_format": 200}})}
    def function(name, lines):
        files[f"data/ad/function/{name}.mcfunction"] = "\n".join(lines) + "\n"
    for key, (name, _, _) in COURT.items():
        lines, _ = generate([(designs[key], (name, 0, 3))])
        function(name, lines)
    all_lines, verify = generate([(designs[key], place) for key, place in COURT.items()])
    assert len(verify) == len(COURT)
    assert Counter(s.split(" ")[4] for s in all_lines if s.startswith("setblock ")) == Counter(
        s.split(" ")[4] for name, content in files.items() if name.endswith(".mcfunction")
        for s in content.splitlines() if s.startswith("setblock "))
    function("all", all_lines)
    function("check", verify + [f'tellraw @s "All {len(COURT)} workshops formed."'])
    # Old shortcut names still place the supported frames.
    function("guardian", ["function ad:foundry"])
    function("press", ["function ad:still"])
    function("sculk", ["function ad:temple"])
    function("circle", ["function ad:willow"])
    function("cross", ["function ad:spindle"])
    data = BytesIO()
    with ZipFile(data, "w") as z:
        for name, content in files.items():
            z.writestr(ZipInfo(name), content, compress_type=ZIP_DEFLATED)
    return data.getvalue()


if __name__ == "__main__":
    PACK.parent.mkdir(parents=True, exist_ok=True)
    PACK.write_bytes(build())
    print(PACK)
