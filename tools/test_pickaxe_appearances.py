"""Regression controls for native 32px appearance sources and all five assembly sockets."""
import base64
import copy
import json
import unittest
from itertools import product
from pathlib import Path
from tempfile import TemporaryDirectory
from unittest.mock import patch

from PIL import Image

from finish_item_assets import holes, regions
from fitting_assets import exports as fitting_exports
from import_pickaxe_finish import encode_pair, propose
from pickaxe_appearances import (
    ASSETS, ITEMS, SOCKETS, TOOL, assembly_gap_count, check_tile, editions, manifest, read_art,
    read_catalog, released, socket_sheets, verify,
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

    def test_gui_offset_matches_across_layers_and_excludes_loose_items(self):
        resources = dict(fitting_exports(self.original))
        gui_only = {'gui': {'translation': [-0.01, 0.01, 0]}}
        for slot, designs in self.parts.items():
            layers = [f'fittings/{material}_{slot}' for material in ('ancient', 'forged')]
            for design in designs[1:]:
                loose = f'finishes/{slot}/{design.path}'
                self.assertNotIn('display', resources[f'models/item/{loose}.json'])
                layers.append(loose + '_fitted')
            for layer in layers:
                model = resources[f'models/item/{layer}.json']
                self.assertEqual(model['parent'], 'minecraft:item/handheld')
                self.assertEqual(model['textures'], {'layer0': 'examplemod:item/' + layer})
                self.assertEqual(model.get('display'), gui_only, layer)

    def test_bounded_gallery_reports_every_unseen_design(self):
        from client_qa.appearances import BRONZE, PARTS, gallery_plan

        # Repeated IDs across slots are legal. The selection must use qualified
        # names wherever two roles could claim the same requested finish.
        data = {item: [BRONZE, *(f'examplemod:study_{i}' for i in range(8))]
                for _, item, _ in PARTS}
        first, pending = gallery_plan(data, set(), set())
        self.assertEqual(len(first), 4)
        self.assertEqual(len({socket for _, _, socket in first}), 4)
        self.assertEqual(len(pending), 36)
        seen = set(first)
        for page in range(0, len(pending), 4):
            selected, deferred = gallery_plan(data, set(), set(pending[page:page + 4]))
            self.assertFalse(deferred)
            seen.update(selected)
        expected = {(name, design, socket) for name, item, socket in PARTS
                    for design in data[item] if design != BRONZE}
        self.assertEqual(seen, expected)
        with self.assertRaisesRegex(ValueError, 'missing'):
            gallery_plan(data, set(), {'examplemod:unknown'})
        with self.assertRaisesRegex(ValueError, 'at most four'):
            gallery_plan(data, set(), {'examplemod:study_7'})

    def test_default_gallery_does_not_repeat_controls(self):
        from client_qa.appearances import BRONZE, FIRE, ICE, LEFT, PARTS, RIGHT, gallery_plan

        data = {item: [BRONZE] for _, item, _ in PARTS}
        data['pickaxe_left_tip'].extend([FIRE, 'examplemod:extra'])
        data['pickaxe_right_tip'].append(ICE)
        selected, deferred = gallery_plan(data, {(LEFT, FIRE), (RIGHT, ICE)}, set())
        self.assertEqual(selected, [(LEFT, 'examplemod:extra', 'west_inner')])
        self.assertFalse(deferred)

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

    def test_nearest_shape_ignores_loose_orientation_but_preserves_socket_positions(self):
        from review_pickaxe_shapes import Study, mask, nearest, outlines
        # A different palette, horizontal mirror and shifted outline should be compared.
        original = self.candidates['left_tip'][1]
        shape = original.loose[0].getchannel('A')
        mirrored = Image.new('RGBA', (32, 32), '#ba7930')
        mirrored.putalpha(shape.transpose(Image.Transpose.FLIP_LEFT_RIGHT))
        shifted = Image.new('RGBA', (32, 32))
        shifted.paste(mirrored, (1, 0))
        source = Study('left_tip', original, list(outlines(original.loose[0])), mask(original.fitted[0]))
        turned = Study('left_tip', original, list(outlines(shifted)), mask(original.fitted[0]) << 1)
        same_joint = Study('left_tip', original, list(outlines(original.fitted[0])), source.installed)
        choices = [source, same_joint, turned]
        study, view, own, other = nearest(source, choices)
        self.assertIs(study, turned)
        self.assertEqual(view, 'Horizontal flip')
        self.assertEqual(own, other)
        self.assertIs(nearest(source, choices, installed=True)[0], same_joint)
        self.assertIsNone(nearest(source, [source]))

    def test_shape_sheet_comparison_keeps_color_and_does_not_release_proposals(self):
        from review_pickaxe_shapes import overlay, shape_sheets
        delta = overlay(0b110, 0b011)
        self.assertEqual(delta.getpixel((29, 31)), (239, 177, 93))
        self.assertEqual(delta.getpixel((30, 31)), (217, 221, 216))
        self.assertEqual(delta.getpixel((31, 31)), (88, 191, 203))
        catalog = copy.deepcopy(self.candidates)
        target = catalog['left_tip'][1]
        target.proposal = True
        prior = editions(catalog)
        with TemporaryDirectory() as temp:
            path = Path(temp)
            shape_sheets(catalog, path)
            files = list(path.iterdir())
            self.assertEqual(files, [path / f'left_tip-{target.path}.png'])
            expected = Image.new('RGB', (32, 32), '#555c65')
            expected.paste(target.loose[0], (0, 0), target.loose[0])
            with Image.open(files[0]) as page:
                self.assertEqual(page.crop((336, 168, 368, 200)).tobytes(), expected.tobytes())
        self.assertTrue(target.proposal)
        self.assertEqual(editions(catalog), prior)

    def test_shoulder_notches_are_separate_from_enclosed_joint_gaps(self):
        from review_pickaxe_shapes import mask, upper_notches

        def grid(points):
            tile = Image.new('RGBA', (32, 32))
            for point in points:
                tile.putpixel(point, (50, 100, 150, 255))
            return mask(tile)

        # A closed lower edge seats the tool. The open upper slots still expose a
        # sliver of the background. Ignore contours internal to a single part.
        left = grid([(12, 2), (12, 3), (12, 4)])
        right = grid([(14, 2), (14, 3), (14, 4), (13, 4)])
        gap = grid([(13, 2), (13, 3)])
        self.assertEqual(upper_notches(left, right), gap)
        self.assertEqual(upper_notches(right, left), gap)
        self.assertEqual(upper_notches(left, right | gap), 0)
        self.assertEqual(upper_notches(left | right, 0), 0)
        self.assertEqual(upper_notches(grid([(10, 6)]), grid([(12, 6)])), 0)
        self.assertEqual(upper_notches(grid([(31, 2)]), grid([(1, 3)])), 0)

    def test_shoulder_warnings_match_direct_inspection(self):
        from fitting_assets import layers
        from review_pickaxe_shapes import mask, upper_notches
        for _, (bronze, iron) in layers(self.original):
            self.assertEqual(mask(bronze), mask(iron))
        for slot in ('left_tip', 'right_tip'):
            for tip, bridge in product(self.candidates[slot], self.candidates['bridge']):
                a = tip.fitted[0].getchannel('A')
                b = bridge.fitted[0].getchannel('A')
                seen = Image.new('RGBA', (32, 32))
                for x in range(1, 31):
                    for y in range(1, 6):
                        left, right = (x-1, y), (x+1, y)
                        if a.getpixel((x, y)) or b.getpixel((x, y)):
                            continue
                        if ((a.getpixel(left) and b.getpixel(right)) or
                                (b.getpixel(left) and a.getpixel(right))):
                            seen.putpixel((x, y), (0, 0, 0, 255))
                self.assertEqual(upper_notches(mask(tip.fitted[0]), mask(bridge.fitted[0])), mask(seen))

    def test_alpha_and_alignment(self):
        loose = self.candidates['left_tip'][1].loose[0].copy()
        loose.putpixel((1, 1), (42, 32, 50, 150))
        with self.assertRaisesRegex(ValueError, 'alpha'):
            check_tile(loose, 'left_tip', False)
        fitted = self.candidates['left_tip'][1].fitted[0].copy()
        fitted.putpixel(min(SOCKETS['left_tip']), (0, 0, 0, 0))
        with self.assertRaisesRegex(ValueError, 'socket'):
            check_tile(fitted, 'left_tip', True)

    def test_exclusive_blades_cannot_trap_air_together(self):
        upper = {(1, 3), (1, 2), (1, 1), (2, 1), (3, 1)}
        lower = {(1, 3), (2, 3), (3, 3), (3, 2), (3, 1)}
        sockets = [{(4, 1)}, {(4, 1), (5, 1)}]
        self.assertEqual(assembly_gap_count([[upper, lower], sockets]), 0)
        # A real return lip from the socket closes only the upper blade.
        lip = {(4, 1), (4, 2), (4, 3), (3, 3), (2, 3)}
        self.assertEqual(assembly_gap_count([[upper], sockets + [lip]]), 1)

    def test_joint_error_names_the_responsible_design(self):
        catalog = copy.deepcopy(self.candidates)
        left = catalog['left_tip']
        faulty = left[0].fitted[0].copy()
        for point in ((11, 6), (11, 7), (12, 7)):
            faulty.putpixel(point, (50, 50, 50, 255))
        check_tile(faulty, 'left_tip', True)  # Only the adjoining bridge closes the hole.
        left[1].fitted = [faulty]
        with self.assertRaisesRegex(ValueError, 'enclosed joint gaps.*left_tip/' + left[1].id):
            verify(catalog, self.original)

    def test_gap_count_matches_flood_fill(self):
        # All 3×3 connected cutouts, including diagonal contacts and an interior gap.
        grid = list(product(range(1, 4), repeat=2))
        patterns = []
        expected = 0
        for bits in range(1, 1 << len(grid)):
            mask = {point for index, point in enumerate(grid) if bits & (1 << index)}
            if len(regions(mask)) != 1:
                continue
            tile = Image.new('RGBA', (5, 5))
            for point in mask:
                tile.putpixel(point, (50, 50, 50, 255))
            expected += len(holes(tile))
            patterns.append(mask)
        self.assertGreater(expected, 0)
        self.assertEqual(assembly_gap_count([patterns]), expected)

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
        parts = copy.deepcopy(self.candidates)
        left = parts['left_tip']
        duplicate = copy.deepcopy(left[1])
        duplicate.id = 'examplemod:shifted'
        moved = Image.new('RGBA', (32, 32))
        moved.paste(left[1].loose[0], (1, 0))
        duplicate.loose = [moved]
        left.append(duplicate)
        with self.assertRaisesRegex(ValueError, 'examplemod:shifted: repeated silhouette'):
            verify(parts, self.original)

    def test_import_real_png_pairs(self):
        for slot in ('left_tip', 'right_tip', 'handle', 'bridge'):
            design = self.parts[slot][1]
            root = ASSETS / 'textures/item/finishes' / slot
            source, decoded, animation = encode_pair(
                slot, root / (design.path+'.png'), root / (design.path+'_fitted.png'))
            self.assertIn('['+slot+'.fitted ', source)
            self.assertEqual(animation, design.animation)
            for name, original in ((slot, design.loose), (slot+'.fitted', design.fitted)):
                self.assertEqual([f.tobytes() for f in original], [f.tobytes() for f in decoded[name]])

    def test_import_holds_and_never_overwrites(self):
        root = ASSETS / 'textures/item/finishes/handle'
        argument = ('handle', 'examplemod:candidate', 'Cut bone with a ferrule',
                    root/'antler.png', root/'antler_fitted.png')
        with TemporaryDirectory() as tmp:
            folder = Path(tmp)
            with self.assertRaisesRegex(ValueError, 'repeated silhouette'):
                propose(*argument, folder)
            self.assertEqual(list(folder.iterdir()), [])
            with self.assertRaisesRegex(ValueError, 'outside src'):
                propose(*argument, ASSETS)
            # Simulate a first proposal against a clean bronze-only installation.
            (folder/'catalog.json').write_text('{"entries":[{"id":"examplemod:bronze"}],"editions":[{}]}')
            icons = folder/'textures/item'
            icons.mkdir(parents=True)
            for item in ITEMS.values():
                name = item+'.png'
                (icons/name).write_bytes((ASSETS/'textures/item'/name).read_bytes())
            with (patch('pickaxe_appearances.SOURCE', folder), patch('pickaxe_appearances.ASSETS', folder)):
                proposal = propose(*argument, folder/'proposals')
                self.assertEqual({p.name for p in proposal.iterdir()},
                                 {'candidate.pixels', 'entry.json', 'handle-001.png'})
                self.assertEqual(manifest()['editions'], [{}])
                self.assertNotIn('review', manifest())
                with self.assertRaisesRegex(ValueError, 'already exists'):
                    propose(*argument, folder/'proposals')

    def test_import_rejects_scaled_alpha_and_motion_errors(self):
        design = self.parts['left_tip'][1]
        root = ASSETS / 'textures/item/finishes/left_tip'
        installed = root / (design.path+'_fitted.png')
        with TemporaryDirectory() as tmp:
            loose = Path(tmp)/'bad.png'
            Image.new('RGBA', (16, 16)).save(loose)
            with self.assertRaisesRegex(ValueError, 'expected a 32px'):
                encode_pair('left_tip', loose, installed)
            sprite = design.loose[0].copy()
            sprite.putpixel((1, 1), (1, 2, 3, 100))
            sprite.save(loose)
            with self.assertRaisesRegex(ValueError, 'binary alpha'):
                encode_pair('left_tip', loose, installed)
            sprite = Image.new('RGBA', (32, 64))
            sprite.paste(design.loose[0], (0, 0))
            sprite.paste(design.loose[1], (1, 32))
            sprite.save(loose)
            with self.assertRaisesRegex(ValueError, 'animated silhouette'):
                encode_pair('left_tip', loose, installed)
            loose.write_bytes((root/(design.path+'.png')).read_bytes())
            meta = loose.with_suffix('.png.mcmeta')
            meta.write_text('{"animation":{"frames":[0,1,2],"frametime":3}}')
            with self.assertRaisesRegex(ValueError, 'timing differs'):
                encode_pair('left_tip', loose, installed)
            meta.write_text('{"animation":{"frames":[0,1]}}')
            with self.assertRaisesRegex(ValueError, 'do not match'):
                encode_pair('left_tip', loose, installed)
            meta.write_text('{"animation":{"interpolate":true}}')
            with self.assertRaisesRegex(ValueError, 'only frames'):
                encode_pair('left_tip', loose, installed)

    def test_batch_preview_from_held_pairs(self):
        with TemporaryDirectory() as temp:
            folder = Path(temp)
            source = folder / 'catalog.json'
            source.write_text('{"entries":[{"id":"examplemod:bronze"}],"editions":[{}]}')
            controls = source.read_bytes()
            (folder / 'reserved-identities.json').write_text(json.dumps({item: [] for item in ITEMS.values()}))
            icons = folder / 'textures/item'
            icons.mkdir(parents=True)
            for item in ITEMS.values():
                name = item + '.png'
                (icons / name).write_bytes((ASSETS / 'textures/item' / name).read_bytes())
            proposals = []
            with (patch('pickaxe_appearances.SOURCE', folder), patch('pickaxe_appearances.ASSETS', folder)):
                for slot, name in [('left_tip', 'animated_study'), ('connector', 'pin_study')]:
                    root = ASSETS / 'textures/item/finishes' / slot
                    path = self.parts[slot][1].path
                    proposals.append(propose(slot, 'examplemod:' + name, 'A fitting under test',
                                             root / (path+'.png'), root / (path+'_fitted.png'), folder))
                draft = read_catalog(self.original, proposals=proposals)
                self.assertEqual(len(editions(draft)), 1)
                with self.assertRaisesRegex(ValueError, 'isolated preview'):
                    dict(fitting_exports(self.original, review_catalog=draft))
                preview = dict(fitting_exports(self.original, preview=True, review_catalog=draft))
                live = preview['pickaxe_live_finishes.json']
                self.assertEqual(preview['pickaxe_finish_editions.json'], [self.versions[0], live])
                self.assertEqual(live['pickaxe_left_tip'][-1], 'examplemod:animated_study')
                self.assertEqual(live['ancient_tool_connector'][-1], 'examplemod:pin_study')
                prefix = 'textures/item/finishes/left_tip/animated_study'
                expected = self.parts['left_tip'][1]
                self.assertEqual(preview[prefix+'.png.mcmeta']['animation'], expected.animation)
                self.assertEqual(preview[prefix+'_fitted.png'].tobytes(),
                                 b''.join(frame.tobytes() for frame in expected.fitted))
                normal = dict(fitting_exports(self.original))
                self.assertEqual(normal['pickaxe_live_finishes.json'], self.versions[0])
                self.assertNotIn(prefix+'.png', normal)
                self.assertEqual(source.read_bytes(), controls)

    def test_preview_revalidates_external_folders(self):
        with TemporaryDirectory() as temp:
            folder = Path(temp)
            metadata = folder / 'entry.json'
            metadata.write_text('{"id":"examplemod:../blade","description":"invalid name"}')
            with self.assertRaisesRegex(ValueError, 'invalid or repeated'):
                read_catalog(self.original, proposals=[folder])
            metadata.write_text('{"id":"examplemod:ice_shard","description":"already used"}')
            with self.assertRaisesRegex(ValueError, 'repeated finish'):
                read_catalog(self.original, proposals=[folder])
            metadata.write_text('{"id":"examplemod:extra","description":"mixed slots"}')
            (folder / 'extra.pixels').write_text(
                'a ffffff\n[handle 1 1]\na\n[handle.fitted 1 1]\na\n'
                '[bridge 1 1]\na\n[bridge.fitted 1 1]\na\n')
            with self.assertRaisesRegex(ValueError, 'exactly one slot'):
                read_catalog(self.original, proposals=[folder])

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
        metadata = {f'{slot}/{design.path}{suffix}.png.mcmeta' for slot, rows in self.parts.items()
                    for design in rows[1:] if design.animation for suffix in ('', '_fitted')}
        root = ASSETS / 'textures/item/finishes'
        self.assertEqual({p.relative_to(root).as_posix() for p in root.rglob('*.mcmeta')}, metadata)

    def test_refit_markers_cannot_become_designs(self):
        art = ASSETS / 'textures/item/finishes/handle'
        for marker in ('examplemod:legacy', 'examplemod:forged_iron'):
            entry = {'id': marker, 'description': 'Cut bone with a ferrule'}
            with TemporaryDirectory() as tmp:
                folder = Path(tmp)
                with self.subTest(marker=marker, route='png'), self.assertRaisesRegex(ValueError, 'reserved'):
                    propose('handle', marker, entry['description'], art/'antler.png',
                            art/'antler_fitted.png', folder)
                self.assertFalse(list(folder.iterdir()))
                (folder/'entry.json').write_text(json.dumps(entry))
                with self.subTest(marker=marker, route='proposal'), self.assertRaisesRegex(ValueError, 'reserved'):
                    read_catalog(self.original, proposals=[folder])
                data = manifest()
                data['entries'].append(entry)
                with patch('pickaxe_appearances.manifest', return_value=data):
                    with self.subTest(marker=marker, route='catalog'), self.assertRaisesRegex(ValueError, 'reserved'):
                        read_catalog(self.original)

    def test_reserved_paths_and_malformed_animations(self):
        for changes, error in [
            ({'id': 'examplemod:molten_fissure_fitted'}, 'reserved'),
            ({'id': 'examplemod:bronze'}, 'repeated finish ID'),
            ({'frame_time': 4}, 'unknown finish properties'),
            ({'frames': [0, True]}, 'animation'),
            ({'frames': [0, 1, 10**12]}, 'animation'),
            ({'frametime': .5}, 'animation'),
        ]:
            data = manifest()
            data['entries'][1].update(changes)
            with self.subTest(changes=changes), patch('pickaxe_appearances.manifest', return_value=data):
                with self.assertRaisesRegex(ValueError, error):
                    read_catalog(self.original)

    def test_published_editions_and_retired_art(self):
        data = manifest()
        data['editions'][1]['left_tip'] = []
        with patch('pickaxe_appearances.manifest', return_value=data):
            with self.assertRaisesRegex(ValueError, 'append-only'):
                editions(self.candidates)
        data = manifest()
        data['editions'].append({})  # A later release withdraws all variants.
        with patch('pickaxe_appearances.manifest', return_value=data):
            withdrawn = editions(self.candidates)
        self.assertEqual(withdrawn[-1], self.versions[0])
        self.assertEqual(released(self.candidates, withdrawn), self.parts)

    def test_duplicate_or_unordered_release_keys(self):
        with TemporaryDirectory() as temp, patch('pickaxe_appearances.SOURCE', Path(temp)):
            path = Path(temp) / 'catalog.json'
            path.write_text('{"editions":[{}, {"left_tip":[],"left_tip":[]}]}')
            with self.assertRaisesRegex(ValueError, 'repeated manifest key left_tip'):
                editions(self.candidates)
            path.write_text('{"editions":[{}, {"left_tip":{}}]}')
            with self.assertRaisesRegex(ValueError, 'ordered list'):
                editions(self.candidates)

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
