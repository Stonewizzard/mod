"""Workshop materials from native 16px art.

The forge uses palette-only native tiles. The anvil top and spidersilk have indexed sources.
Source layouts and explicit palettes are versioned; this is not a noise generator.
Run with --check in CI to catch stale material exports.
"""
from pathlib import Path
import argparse
import io
import json
from PIL import Image

ROOT = Path(__file__).resolve().parents[1]
SOURCE = ROOT / 'tools/asset_sources/workshop-materials'
OUTPUT = ROOT / 'src/main/resources/assets/examplemod/textures/block'
# Darkest to lightest, one colour per original colour. Never change the pixel layout.
MATERIALS = {
    'forge_stone': ('deepslate_bricks', ['211d1a','302820','41362a','524435','635340','76644d','89775e']),
    'forge_soot': ('polished_blackstone', ['171512','211c18','2b241e','352e26','41372d','4d4235']),
    'forge_ash': ('basalt_top', ['2a2824','39352e','4c4539','615746','756a56','8b7e65','a3967e']),
    'forge_bronze': ('cut_copper', ['493524','60462b','795a34','94703e','ad874c','c29c60']),
    'anvil_iron': ('anvil', ['342e28','3d362e','463e34','50473c','5a5144','655c4e','716855']),
    'anvil_workface_edge': ('anvil', ['41423e','4d4f49','5a5c55','676b62','767b70','878c80','9a9f91']),
}
# Keep the established steel, with the same muted bronze already used on the base.
WORKFACE_PALETTE = ['41423e','4d4f49','5a5c55','676b62','767b70','878c80','9a9f91','795a34','ad874c']
SILK_PALETTE = ['80889e','9da8ba','bbc6d3','d3dce3','e5ebed','f5f6f3','fffffd']

def indexed(source, height, palette):
    rows = [r for r in (SOURCE/source).read_text().splitlines() if r and not r.startswith('#')]
    assert len(rows) == height and all(len(r) == 16 for r in rows), source
    colours = [tuple(bytes.fromhex(c)) for c in palette]
    assert all(c in '0123456789'[:len(colours)] for row in rows for c in row), source
    result = Image.new('RGB', (16,height))
    result.putdata([colours[int(c)] for row in rows for c in row])
    return result

def exports():
    for name, (source, palette) in MATERIALS.items():
        tile = Image.open(SOURCE / (source + '.png')).convert('RGB')
        assert tile.size == (16, 16), source
        pixels = [tile.getpixel((x,y)) for y in range(16) for x in range(16)]
        colours = sorted(set(pixels), key=lambda c: (sum(c), c))
        assert len(colours) == len(palette), (source, len(colours))
        mapping = dict(zip(colours, [tuple(bytes.fromhex(c)) for c in palette]))
        result = Image.new('RGB', (16, 16))
        result.putdata([mapping[c] for c in pixels])
        yield name, result
    # Three blocks long, still 16 texels per block. This is a continuous top skin,
    # not a 16px patch stretched over the whole head or repeated at each cell seam.
    yield 'anvil_workface', indexed('anvil-workface.pixels', 48, WORKFACE_PALETTE)
    from generate_runic_anvil_assets import exports as runic_exports
    yield from runic_exports()
    from generate_smithing_assets import block_exports
    yield from block_exports()

def textures():
    for name, im in exports():
        yield OUTPUT / (name + '.png'), im
    yield OUTPUT.parent / 'workshop/spindle_wrap.png', indexed('spindle-wrap.pixels', 16, SILK_PALETTE)

def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--check', action='store_true')
    args = parser.parse_args()
    stale = []
    for path, im in textures():
        buffer = io.BytesIO(); im.save(buffer, format='PNG')
        if args.check:
            if not path.exists() or path.read_bytes() != buffer.getvalue(): stale.append(path.stem)
        else:
            path.parent.mkdir(parents=True, exist_ok=True)
            path.write_bytes(buffer.getvalue())
    from generate_runic_anvil_assets import metadata
    for name,value in metadata():
        path=OUTPUT/(name+'.png.mcmeta');data=(json.dumps(value,indent=2)+'\n').encode()
        if args.check:
            if not path.exists() or path.read_bytes()!=data:stale.append(name+' metadata')
        else:path.write_bytes(data)
    if stale: raise SystemExit('Stale workshop materials: ' + ', '.join(stale))
    print('PASS: approved workshop materials, legacy anvil skin and native-grid runic centerpiece exports.')

if __name__ == '__main__': main()
