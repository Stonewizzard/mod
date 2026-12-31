# From first dig to first pickaxe

**The first head fits the eight-excavation goal.** In 20,000 simulated Sniffer hunts, 75.91% found a usable head piece within eight successful digs. Requiring one specific additional part brought that down to 25.82%. Keep the connector optional. The next playtest should measure the cost of getting a workshop running before changing loot weights.

## What the trial measures

Run from the repository root with Python 3.10 or later. The snapshot below used Python 3.12.

```sh
python3 tools/test_pickaxe_pacing.py
python3 tools/pickaxe_pacing.py --seed 20261213 --runs 20000 --limit 100
```

| Milestone | Counted unit | Median | 90th percentile | By 8 units | Misses at 100 |
| --- | --- | ---: | ---: | ---: | ---: |
| Five recovered parts, Reconstruction Table | Sniffer digs | 38 | 70 | 0.19% | 373 |
| One tip or bridge, established anvil | Sniffer digs | 4 | 13 | 75.91% | 0 |
| Same head with a new anvil | Total debris | 5 | 13 | 75.91% | 0 |
| Head plus recovered connector | Sniffer digs from start | 15 | 41 | 25.82% | 67 |
| Sealed left tip, desert pyramid | Eligible chests | 7 | 22 | 56.82% | 1 |

Each Sniffer dig here consumes one exposed Ancient Debris and supplies one Ancient Scrap plus one regular artifact. Assume an adult Sniffer, enabled mob griefing, a successful dig and full recovery of each artifact at the Archaeology Table. A head means either tip or the bridge. A connector found earlier counts toward the upgrade. No particular modifier is required. The Reconstruction Table route uses the five matching excavated parts and skips the anvil.

The pyramid route counts unopened eligible chests looted until the first success. It takes **one physical excavation** after that, plus one smelted debris for a new anvil if starting without scrap. There is no connector in this chest bonus. Travel, failed attempts to trigger a dig and damaged finds require separate observations. Chest rolls and Sniffer digs represent different player effort.

Each run shares its Sniffer sequence across milestones. A separate stream samples chests. A miss remains in the denominator and ranks after every success. A percentile beyond the cap prints as `>100` at default settings. Try `--limit 8` to see the short searches fail on the same trial prefixes. The Python generator models independent loot probabilities. The seed reproduces the simulation only.

## Inputs to recheck when changing loot

- [Sniffer debris rewards](../src/main/java/com/example/examplemod/SnifferDebrisLootModifier.java) call [ArchaeologyContent.specimen](../src/main/java/com/example/examplemod/ArchaeologyContent.java) with the ordinary distribution. Common, Uncommon and Rare account for 70%, 25% and 5% of finds.
- [ArtifactProfile.roll](../src/main/java/com/example/examplemod/ArtifactProfile.java) leaves 55%, 75% and 55% respectively for one of eleven equally likely metal parts. That averages 60% parts, or 16.36% per dig for any of three head pieces and 5.45% for a connector. The default inputs are mirrored in the script. [FittingTests](../src/main/java/com/example/examplemod/FittingTests.java) samples 20,000 actual generator calls in Minecraft as a separate cross-check. Update both when the loot rules change.
- [SpecimenCacheLootModifier](../src/main/java/com/example/examplemod/SpecimenCacheLootModifier.java) adds an Uncommon left tip on one in ten [desert pyramid chest rolls](../src/main/resources/data/examplemod/loot_modifiers/specimen_cache.json). The three poses and two crusts alter the excavation. They all recover the same slot.

## Cost at the bench

Follow the [anvil playtest](PICKAXE_REFITTING.md). Use a plain Tier 0 anvil with no rune effects and an unenchanted [Iron Forge Hammer](../src/main/resources/data/examplemod/recipe/iron_forge_hammer.json). Three iron ingots and two sticks buy 250 durability. Each accepted hit does one work and costs one XP point and one durability.

| Operation | Materials | Hits and XP points |
| --- | --- | ---: |
| Forge one missing fitting | One iron at center and one copper at the chosen position | 2 |
| Assemble | One recovered head piece plus four matching pieces | 4 |
| Replace the Artificial Tool Connector | One recovered connector, with the old fitting returned | 2 |

With four placeholders the first tool costs four iron, four copper and 12 XP on an established bench. Install earlier finds at assembly to save two XP and one of each ingot per fitting. Installing an early connector also saves the later swap. A player who acquires the connector afterward has spent 14 XP in total with four initial placeholders.

For a fresh workshop, add the following before the first strike.

1. Find and repair or [build the Ruined Ancient Forge](RUINED_ANCIENT_FORGE.md). Bring flint and steel.
2. Use scrap already received from Sniffer digs. If short of eight, smelt one extra Ancient Debris and [split the Netherite Scrap](../src/main/resources/data/examplemod/recipe/ancient_scrap_from_netherite_scrap.json) into nine Ancient Scrap. This explains the debris row.
3. Make eight [alloy batches](../src/main/java/com/example/examplemod/AncientAlloy.java) using eight Ancient Scrap, eight gold and sixteen iron. Spend 31 of the 32 Ancient Ingots on the [anvil](ANCIENT_ANVIL.md). The eight firings take 3,200 active forge ticks before handling or interruptions. Craft the hammer separately.

Building the entire hearth by hand takes 21 forge bricks (four for the hearth and 17 for the frame), two copper blocks, two iron ingots and one blast furnace. Six batches of four bricks cover the masonry. Finding and repairing a ruin can skip most of this setup. The legacy table route avoids it entirely. Track these prerequisites separately from the artifact count. The Ascender currently has no Survival recipe. The first gate at level 10 needs a separate progression decision.

## Matching finishes · hypothetical

The field trial has one native bronze tip. Void donors do not drop yet. To compare finish distributions without changing the game, use this command.

```sh
python3 tools/pickaxe_pacing.py --seed 20261213 --runs 20000 --limit 250 --finish-pool 24 --finish-pool 4
```

Each eligible recovered part contributes one chance at the desired finish, even a duplicate slot. The goal is three matches. Both scenarios draw uniformly and independently inside the selected pool.

| Hypothetical source | Median eligible parts | 90th percentile | Misses at 250 |
| --- | ---: | ---: | ---: |
| Any region, 24 finishes | 64 | 126 | 43 |
| A targeted region, four finishes including Void | 11 | 20 | 0 |

Keep the large art library. Let the player narrow the pool through exploration. These counts exclude the trip to a site, finds with no finish and the cost of melting donors. They say nothing about the odds of rolling a strong modifier.

## Survival check still needed

Record fresh and established starts separately. Log world seed, minutes acquiring prerequisites and tools, travel including a failed search, chest rolls, digs, debris, excavations, hands-on time, forge waits and XP spent. Capture the first tool in use and a connector swap. Repeat swaps and check exactly one returned piece per exchange. Track the time until the player first chooses this tool over their existing one.

No player timings are inferred from these counts. Map hunts, scanner targeting and cosmetic donor hunts have no tested weights in this branch.
