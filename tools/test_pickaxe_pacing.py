"""Run with python3 tools/test_pickaxe_pacing.py from the repository root."""
import json
import random
import unittest
from collections import Counter
from pathlib import Path
from unittest.mock import patch

import pickaxe_pacing as pacing


RECIPES = Path(__file__).resolve().parents[1] / "src/main/resources/data/examplemod/recipe"


def recipe(name):
    return json.loads((RECIPES / f"{name}.json").read_text())


def ingredients(name):
    data = recipe(name)
    return Counter(data["key"][k] for row in data["pattern"] for k in row if k != " ")


class PickaxePacingTests(unittest.TestCase):
    def test_hammer_anvil_and_scrap_costs(self):
        self.assertEqual(ingredients("iron_forge_hammer"),
                         {"minecraft:iron_ingot": 3, "minecraft:stick": 2})
        base = ingredients("ancient_anvil")
        unit = ingredients("ancient_metal_block")["examplemod:ancient_ingot"]
        self.assertEqual(pacing.ANVIL_INGOTS, base["examplemod:ancient_metal_block"] * unit
                         + base["examplemod:ancient_ingot"])
        split = recipe("ancient_scrap_from_netherite_scrap")
        self.assertEqual(split["ingredients"], ["minecraft:netherite_scrap"])
        self.assertEqual(split["result"]["count"], pacing.SPLIT_SCRAP)
        self.assertEqual([pacing.fresh_debris(n) for n in (0, 1, 7, 8, 9)], [1, 2, 8, 8, 9])

    def test_all_five_plain_fittings(self):
        pieces = ["left_tip", "bridge", "right_tip", "connector", "handle"]
        marks = ["west_inner", "north_inner", "east_inner", "south_inner", "south_outer"]
        for part, mark in zip(pieces, marks):
            recipe_id = "forged_" + part
            path = RECIPES.parent / "anvil_recipes" / (recipe_id + ".json")
            data = json.loads(path.read_text())
            self.assertEqual(data["ingredients"], {"center": {"item": "minecraft:iron_ingot"},
                                                   mark: {"item": "minecraft:copper_ingot"}})
            self.assertEqual(data["result"], {"id": "examplemod:" + recipe_id, "count": 1})
            self.assertEqual((data["anvil_tier"], data["hammer_tier"], data["work"],
                              data["xp_per_hit"], data.get("allow_bonus", False)), (0, 1, 2, 1, False))

    def test_finish_model_counts_repeats_and_misses(self):
        self.assertEqual(pacing.matching_donors(random.Random(1), 1, 3), 3)
        self.assertIsNone(pacing.matching_donors(random.Random(1), 1, 2))

    def test_duplicate_heads_do_not_complete_the_set(self):
        finds = [None, pacing.CONNECTOR, "PICKAXE_LEFT", "PICKAXE_LEFT",
                 "PICKAXE_BRIDGE", "TOOL_HANDLE", "PICKAXE_RIGHT"]
        with patch.object(pacing, "sniffer", side_effect=finds):
            hunt = pacing.hunt(None, len(finds))
        self.assertEqual((hunt.head, hunt.head_and_connector(), hunt.all_five), (3, 3, 7))

    def test_misses_count_against_percentiles(self):
        self.assertEqual(pacing.summary([1, 9, None, None], 10), (9, ">10", .25, 2))
        self.assertEqual(pacing.summary([None] * 3, 8), (">8", ">8", 0, 3))
        self.assertIsNone(pacing.Hunt(1, None, None).head_and_connector())

    def test_first_find_matches_independent_probability(self):
        # Compare eight searches with the closed forms under the default loot weights.
        digs, chests = random.Random(23), random.Random(37)
        runs = 20000
        hunts = [pacing.hunt(digs, 8) for _ in range(runs)]
        head = sum(h.head is not None for h in hunts) / runs
        upgrade = sum(h.head_and_connector() is not None for h in hunts) / runs
        cache = sum(pacing.cache(chests, 8) is not None for _ in range(runs)) / runs
        p = .60 / 11
        self.assertAlmostEqual(head, 1 - (1 - 3*p)**8, delta=.015)
        self.assertAlmostEqual(upgrade, 1 - (1-p)**8 - (1-3*p)**8 + (1-4*p)**8, delta=.015)
        self.assertAlmostEqual(cache, 1 - .9**8, delta=.015)


if __name__ == "__main__":
    unittest.main()
