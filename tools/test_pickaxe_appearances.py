"""Regression controls for native 32px appearance sources and all five assembly sockets."""
import base64
import copy
import json
import unittest
from pathlib import Path
from tempfile import TemporaryDirectory

from PIL import Image

from pickaxe_appearances import (
    ASSETS, ITEMS, SOCKETS, TOOL, check_tile, read_art, read_catalog, verify,
)


class Appearances(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.original = Image.open(ASSETS / f'textures/item/{TOOL}.png').convert('RGBA')
        cls.parts = read_catalog(cls.original)

    def test_catalog_and_selectors(self):
        ids = json.loads((ASSETS / 'pickaxe_finishes.json').read_text())
        tool = json.loads((ASSETS / f'items/{TOOL}.json').read_text())['model']['on_true']
        self.assertEqual(len(tool['models']), 5)
        for i, (slot, item) in enumerate(ITEMS.items()):
            designs = self.parts[slot]
            self.assertEqual(ids[item], [d.id for d in designs])
            loose = json.loads((ASSETS / f'items/{item}.json').read_text())['model']
            fitted = tool['models'][i]
            self.assertEqual(fitted['index'], i)
            for selector, index in ((loose, 0), (fitted['on_false'], i)):
                self.assertEqual(selector['index'], index)
                self.assertEqual([c['when'] for c in selector['cases']], ids[item][1:])
                self.assertTrue(selector['fallback']['model'].startswith('examplemod:item/'))
                for case in selector['cases']:
                    path = case['model']['model'].split(':')[1]
                    self.assertTrue((ASSETS / f'models/{path}.json').is_file())
                    self.assertTrue((ASSETS / f'textures/{path}.png').is_file())

    def test_tip_geometry_is_exact_first_frame(self):
        rows = json.loads((ASSETS / 'pickaxe_tip_pixels.json').read_text())
        for design in self.parts['left_tip']:
            data = b''.join(base64.b64decode(line) for line in rows[design.id])
            self.assertEqual(data, design.loose[0].tobytes())

    def test_alpha_and_alignment(self):
        loose = self.parts['left_tip'][1].loose[0].copy()
        loose.putpixel((1, 1), (42, 32, 50, 150))
        with self.assertRaisesRegex(ValueError, 'alpha'):
            check_tile(loose, 'left_tip', False)
        fitted = self.parts['handle'][1].fitted[0].copy()
        fitted.putpixel(min(SOCKETS['handle']), (0, 0, 0, 0))
        with self.assertRaisesRegex(ValueError, 'socket'):
            check_tile(fitted, 'handle', True)

    def test_recolours_and_repeated_layers(self):
        for attr in ('loose', 'fitted'):
            parts = copy.deepcopy(self.parts)
            left = parts['left_tip']
            image = getattr(left[1], attr)[0]
            recolour = Image.new('RGBA', (32, 32), 'teal')
            recolour.putalpha(image.getchannel('A'))
            setattr(left[2], attr, [recolour])
            with self.assertRaisesRegex(ValueError, 'repeated silhouette'):
                verify(parts, self.original)

    def test_half_authored_pair_and_bad_palette(self):
        with TemporaryDirectory() as temp:
            path = Path(temp) / 'incomplete.pixels'
            path.write_text('x ffffff\n[handle 2 3]\nxx\n')
            with self.assertRaisesRegex(ValueError, 'pair'):
                read_art(path, 1)
            path.write_text('x ffffff7f\n')
            with self.assertRaisesRegex(ValueError, 'opaque'):
                read_art(path, 1)


if __name__ == '__main__':
    unittest.main()
