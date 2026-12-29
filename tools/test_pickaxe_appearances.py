"""Regression controls for native 32px appearance sources and all five assembly sockets."""
import base64
import copy
import json
import unittest
from pathlib import Path
from tempfile import TemporaryDirectory

from PIL import Image

from pickaxe_appearances import (
    ASSETS, ITEMS, SOCKETS, TOOL, check_tile, editions, read_art, read_catalog, released, socket_sheets, verify,
)


class Appearances(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.original = Image.open(ASSETS / f'textures/item/{TOOL}.png').convert('RGBA')
        cls.candidates = read_catalog(cls.original)
        cls.versions = editions(cls.candidates)
        cls.parts = released(cls.candidates, cls.versions)

    def test_catalog_and_selectors(self):
        live = json.loads((ASSETS / 'pickaxe_live_finishes.json').read_text())
        self.assertEqual(live, self.versions[-1])
        tool = json.loads((ASSETS / f'items/{TOOL}.json').read_text())['model']['on_true']
        self.assertEqual(len(tool['models']), 5)
        for i, (slot, item) in enumerate(ITEMS.items()):
            designs = self.parts[slot]
            ids = [d.id for d in designs]
            self.assertTrue(set(live[item]) <= set(ids))
            loose = json.loads((ASSETS / f'items/{item}.json').read_text())['model']
            fitted = tool['models'][i]
            self.assertEqual(fitted['index'], i)
            for selector, index in ((loose, 0), (fitted['on_false'], i)):
                if len(ids) == 1:
                    self.assertEqual(selector['type'], 'minecraft:model')
                    continue
                self.assertEqual(selector['index'], index)
                self.assertEqual([c['when'] for c in selector['cases']], ids[1:])
                self.assertTrue(selector['fallback']['model'].startswith('examplemod:item/'))
                for case in selector['cases']:
                    path = case['model']['model'].split(':')[1]
                    self.assertTrue((ASSETS / f'models/{path}.json').is_file())
                    self.assertTrue((ASSETS / f'textures/{path}.png').is_file())

    def test_tip_geometry_is_exact_first_frame(self):
        rows = json.loads((ASSETS / 'pickaxe_tip_pixels.json').read_text())
        for slot in ('left_tip', 'right_tip'):
            for design in self.parts[slot]:
                data = b''.join(base64.b64decode(line) for line in rows[slot][design.id])
                self.assertEqual(data, design.loose[0].tobytes())

    def test_review_includes_stock_controls_and_bounds_page_size(self):
        with TemporaryDirectory() as temp:
            catalog = copy.deepcopy(self.candidates)
            catalog['left_tip'].extend([catalog['left_tip'][1]] * 5)
            socket_sheets(catalog, self.original, Path(temp))
            for page in (1, 2):
                with Image.open(Path(temp) / f'left_tip-{page:03}.png') as sheet:
                    self.assertLessEqual(sheet.height, 88 + 6 * 198)
                    # Bronze rebuilt from five original layers, shown at 1:1 in every control row.
                    sample = sheet.crop((366, 135, 398, 167))
                    expected = Image.new('RGB', (32, 32), '#8b8b8b')
                    expected.paste(self.original, (0, 0), self.original)
                    self.assertEqual(sample.tobytes(), expected.tobytes())

    def test_alpha_and_alignment(self):
        loose = self.candidates['left_tip'][1].loose[0].copy()
        loose.putpixel((1, 1), (42, 32, 50, 150))
        with self.assertRaisesRegex(ValueError, 'alpha'):
            check_tile(loose, 'left_tip', False)
        fitted = self.candidates['left_tip'][1].fitted[0].copy()
        fitted.putpixel(min(SOCKETS['left_tip']), (0, 0, 0, 0))
        with self.assertRaisesRegex(ValueError, 'socket'):
            check_tile(fitted, 'left_tip', True)

    def test_recolours_and_repeated_layers(self):
        for attr in ('loose', 'fitted'):
            parts = copy.deepcopy(self.candidates)
            left = parts['left_tip']
            image = getattr(left[1], attr)[0]
            recolour = Image.new('RGBA', (32, 32), 'teal')
            recolour.putalpha(image.getchannel('A'))
            duplicate = copy.deepcopy(left[1])
            duplicate.id = 'examplemod:recolour'
            setattr(duplicate, attr, [recolour])
            left.append(duplicate)
            with self.assertRaisesRegex(ValueError, 'repeated silhouette'):
                verify(parts, self.original)

    def test_held_candidates_stay_out_of_pack(self):
        hidden = copy.deepcopy(self.candidates)
        duplicate = copy.deepcopy(hidden['left_tip'][1])
        duplicate.id = 'examplemod:study'
        hidden['left_tip'].append(duplicate)
        self.assertEqual([d.id for d in released(hidden, self.versions)['left_tip']],
                         [d.id for d in self.parts['left_tip']])
        expected = {f'{slot}/{design.path}{suffix}' for slot, rows in self.parts.items()
                    for design in rows[1:] for suffix in ('', '_fitted')}
        for folder, ext in [('models/item/finishes', 'json'), ('textures/item/finishes', 'png')]:
            root = ASSETS / folder
            self.assertEqual({p.relative_to(root).with_suffix('').as_posix()
                              for p in root.glob('*/*.' + ext)}, expected)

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
