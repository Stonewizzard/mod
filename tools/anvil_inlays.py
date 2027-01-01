"""Anvil upgrade faces. Run independently to regenerate textures without crafting data."""
import argparse
from PIL import Image
from functional_runestones import BLOCK, INLAYS, draw

# Each row is centred. Reuse the stone and gem cuts of the functional family.
GLYPHS = {
    "storage": ("flow", [
        "######", "########", "##....##", "##.##.##", "##.##.##",
        "##....##", "########", "######"]),
    "extraction": ("separation", [
        "##", "####", "######", "##.##.##", "##",
        "##", "##", "..........", "##########", "##......##"]),
    "input": ("frost", [
        "##......##", "##########", "..", "##", "##",
        "##", "##.##.##", "######", "####", "##"]),
    "swift_forging": ("motion", [
        "....####..", "...####...", "..####....", ".####.....", "#########.",
        ".#########", ".....####.", "....####..", "...####...", "..####...."]),
    "tempering": ("heat", [
        "########", "########", "##....##", "##.##.##", "##.##.##",
        "##.##.##", "##....##", "##..##", "####", "##"]),
    "conduit": ("flow", [
        "##", "########", "##.##.##", "#..##..#", "##..##..##",
        "##..##..##", "#..##..#", "##.##.##", "########", "##"]),
    "restoration": ("renewal", [
        "####", "#..#", "#..#", "####..####", "#........#",
        "#........#", "####..####", "#..#", "#..#", "####"]),
    "efficiency": ("motion", [
        "########", "#######.", "##......", "######..", "#####...",
        "##......", "########", "......##", ".....##.", "....##.."]),
    "expansion": ("purification", [
        "####..####", "##......##", "#.#....#.#", "#..#..#..#", "##",
        "##", "#..#..#..#", "#.#....#.#", "##......##", "####..####"]),
    "transmutation": ("renewal", [
        "##", "####", "######", "########", "##..##..##",
        "##", "##", "####", "######", "########"]),
    "nether_transmutation": ("dissolution", [
        "##......##", "##..##..##", ".##.##.##.", ".########.", "######",
        "##", "##", "####", "######", "########"]),
    "end_transmutation": ("infusion", [
        "####", "##..##", "##.##.##", "##......##", "#..#..#..#",
        "#..#..#..#", "##......##", "##.##.##", "##..##", "####"]),
    "batching": ("separation", [
        "####..####", "#..#..#..#", "#..#..#..#", "####..####", "..",
        "..", "####..####", "#..#..#..#", "#..#..#..#", "####..####"]),
    "invocation": ("insight", [
        "##", "##", "####", "##########", "########",
        "######", "##..##", "##....##", "#........#"]),
    "collection": ("convergence", [
        "##......##", ".##....##.", "..##..##..", "####", "##",
        "..", "##..##..##", "##......##", "##########"]),
    "deliberation": ("focus", [
        "##########", "##....##", ".##..##.", "####", "##",
        "##", "#..#", "#....#", "#..##..#", "##########"]),
    "specialization": ("frost", [
        "##", "####", "######", "###..###", "###....###",
        "###....###", "###..###", "######", "####", "##"]),
    "familiarity": ("attunement", [
        "########", "##....##", "##....##", "##.#####", "##.#....",
        "##.#....", "##.#####", "##....##", "##....##", "########"]),
    "alternation": ("infusion", [
        "...##.....", "..##......", ".########.", "##.##...##", "....#.....",
        ".....#....", "##...##.##", ".########.", "......##..", ".....##..."]),
    "master_craftsmanship": ("motion", [
        "##", "#...##...#", "##.####.##", "##########", "##..##..##",
        "##########", "..", "########"]),
    "grand_pattern": ("convergence", [
        "##########", "#...##...#", "#.######.#", "#.#....#.#", "###.##.###",
        "###.##.###", "#.#....#.#", "#.######.#", "#...##...#", "##########"]),
    "mutation": ("transformation", [
        "##......##", "###....###", ".###..###.", "..######..", "##..##",
        "##..##", "..######..", ".###..###.", "###....###", "##......##"]),
    "canopy_keystone": ("frost", [
        "##", "##", "##..##..##", ".##.##.##.", "####",
        "##########", "##########", "####", "##..##", "##....##"]),
}


def textures(check=False):
    stone = Image.open(BLOCK / "runestone.png").convert("RGB")
    for name, (palette, rows) in GLYPHS.items():
        stem = name if name == "canopy_keystone" else "rune_of_" + name
        path = BLOCK / f"{stem}.png"
        tile = draw(stone, INLAYS[palette][0], rows)
        # Brass corner pins distinguish anvil upgrades from ordinary functional stones.
        for x in (2, 13):
            for y in (2, 13):
                tile.putpixel((x, y), (191, 128, 58))
                tile.putpixel((x, y-1 if y == 2 else y+1), (120, 75, 42))
        if check:
            with Image.open(path) as actual:
                if actual.size != tile.size or actual.mode != tile.mode or actual.tobytes() != tile.tobytes():
                    raise SystemExit(f"Out of date: {path}")
        else:
            tile.save(path)


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--check", action="store_true")
    textures(parser.parse_args().check)
