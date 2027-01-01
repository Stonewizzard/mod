"""Draw the functional stone family from hand-pixelled inlays. Run with --check in QA."""
import argparse
import json
from pathlib import Path

from PIL import Image

ROOT = Path(__file__).resolve().parents[1]
BLOCK = ROOT / "src/main/resources/assets/examplemod/textures/block"
# Leave three pixels around each glyph for the bevel. Each nonempty row is
# centred on the seam between columns 7 and 8. Dots mark uncarved stone.
INLAYS = {
    "heat": ("bd361d ff7225 ffcc60", [
        "....#.....", "....##....", "...####...", ".#.####.#.", ".######.#.",
        "####.#####", "###..#####", "###...####", ".##....##.", "..##..##.."]),
    "frost": ("4789bf 83dbfc dbffff", [
        "##", "#.##.#", "####", "##..##..##", ".########.",
        ".########.", "##..##..##", "####", "#.##.#", "##"]),
    "flow": ("2447b8 387ff2 78ceff", [
        "..##....##", ".####..###", "##..####..", "..##....##", ".####..###",
        "##..####..", "..##....##", ".####..###", "##..####.."]),
    "motion": ("bf741e ffc128 fff18a", [
        "##...##...", "###..###..", ".###..###.", "..###..###", "...##...##",
        "...##...##", "..###..###", ".###..###.", "###..###..", "##...##..."]),
    "separation": ("95452e dc8450 ffc69a", [
        "####..####", "##......##", "###....###", "#.##..##.#", "...####...",
        "##", "##", "##", "####", "####"]),
    "infusion": ("6833b7 ab6cf4 e6c1ff", [
        "##......##", ".##....##.", "..##..##..", "####", "##..##",
        "##....##", "##..##", "####", "##"]),
    "transformation": ("a52f82 f155be ffabea", [
        ".......#..", "..#######.", ".#########", "##.....##.", "##.....#..",
        "..#.....##", ".##.....##", "#########.", ".#######..", "..#......."]),
    "dissolution": ("8f162d ec3348 ff8991", [
        "....##....", "...##..#..", "..##..###.", ".##....###", "##..##..##",
        "##.##...#.", ".###...##.", "..#...##..", ".#...##...", "....##...#"]),
    "containment": ("697687 b0bccc f1ffff", [
        "##########", "##......##", "#........#", "#..####..#", "#..#..#..#",
        "#..#..#..#", "#..####..#", "#........#", "##......##", "##########"]),
    "focus": ("b68e48 f3d478 fff7ca", [
        "####..####", "##......##", "#........#", "#........#", "##",
        "##", "#........#", "#........#", "##......##", "####..####"]),
    "amplification": ("ce5715 ff9426 ffea70", [
        "#...##...#", ".#..##..#.", "..#....#..", "##", "##.####.##",
        "##.####.##", "##", "..#....#..", ".#..##..#.", "#...##...#"]),
    "convergence": ("087e86 20d3ce a2fff4", [
        "##......##", ".#.#..#.#.", "..##..##..", ".###..###.", "....##....",
        "....##....", ".###..###.", "..##..##..", ".#.#..#.#.", "##......##"]),
    "attunement": ("4831a2 796af6 b7bbff", [
        "......##..", ".....####.", "....##..##", "....#...##", "..####.##.",
        ".##.####..", "##...#....", "##..##....", ".####.....", "..##......"]),
    "renewal": ("138546 43ce66 b7fb80", [
        "......####", ".....#####", "####.##...", ".###.#....", "...###....",
        "##", "#...##...#", "##..##..##", ".##.##.##.", "..######.."]),
    "purification": ("48b699 87f4ce e9fff8", [
        "##", "##", "#..##..#", "####", "########", "####", "##", "..",
        "##......##", "########"]),
    "insight": ("928bb1 e3ddfa ffffee", [
        "##", ".#..##..#.", "..######..", ".##....##.", "##..##..##",
        "##..##..##", ".##....##.", "..######.."]),
}


def draw(stone, colors, rows):
    tile = Image.new("RGB", (16, 16))
    shades = [bytes.fromhex(c) for c in colors.split()]
    pixels = {(x + (16 - len(row)) // 2, y + (16 - len(rows)) // 2)
              for y, row in enumerate(rows) for x, mark in enumerate(row) if mark == "#"}
    if len(rows) > 10 or any(len(row) > 10 or len(row) % 2 for row in rows):
        raise ValueError(f"Inlay must fit the centred 10×10 panel: {rows}")
    for y in range(16):
        for x in range(16):
            edge = min(x, y, 15-x, 15-y)
            delta = 0
            if edge == 0:
                delta = -10
            elif edge == 1:
                delta = 32 if x == 1 or y == 1 else 10
                # Chisel the corners and leave a light-catching notch at each end.
                along = min(x, 15-x) if y in (1, 14) else min(y, 15-y)
                if along == 1:
                    delta = -6
                elif along == 2:
                    delta += 22
                elif along == 3:
                    delta -= 14
            elif edge == 2:
                delta = -12 if x == 2 or y == 2 else 13
                if x in (2, 13) and y in (2, 13):
                    delta = 38
            if (x, y) in pixels:
                light = int((x, y-1) not in pixels) - int((x, y+1) not in pixels)
                if light == 0 and (x-1, y) not in pixels and y < 8:
                    light = 1
                tile.putpixel((x, y), tuple(shades[1 + light]))
            else:
                if (x, y+1) in pixels or (x+1, y) in pixels:
                    delta = -21
                elif (x, y-1) in pixels:
                    delta = 17
                tile.putpixel((x, y), tuple(max(0, v + delta) for v in stone.getpixel((x, y))))
    return tile


def check_resources():
    assets = BLOCK.parents[1]
    data = assets.parents[1] / "data"
    language = json.loads((assets / "lang/en_us.json").read_text())
    for name in INLAYS:
        key = f"runestone_of_{name}"
        assert language[f"block.examplemod.{key}"] == f"Runestone of {name.title()}"
        for folder in (assets / "blockstates", assets / "items", assets / "models/block",
                       data / "examplemod/loot_table/blocks"):
            template = (folder / "runestone.json").read_text()
            actual = folder / f"{key}.json"
            assert json.loads(actual.read_text()) == json.loads(template.replace("runestone", key)), actual
    for tag in ("mineable/pickaxe", "needs_stone_tool"):
        path = data / f"minecraft/tags/block/{tag}.json"
        entries = json.loads(path.read_text())["values"]
        for name in INLAYS:
            assert entries.count(f"examplemod:runestone_of_{name}") == 1, (path, name)


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--check", action="store_true")
    args = parser.parse_args()
    if args.check:
        check_resources()
    stone = Image.open(BLOCK / "runestone.png").convert("RGB")
    for name, (colors, rows) in INLAYS.items():
        path = BLOCK / f"runestone_of_{name}.png"
        tile = draw(stone, colors, rows)
        if args.check:
            actual = Image.open(path)
            if actual.size != tile.size or actual.mode != tile.mode or actual.tobytes() != tile.tobytes():
                raise SystemExit(f"Out of date: {path}")
        else:
            tile.save(path)
