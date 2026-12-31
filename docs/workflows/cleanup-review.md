# Ancient Discoveries cleanup shortlist

## Creative inventory

[Ancient Discoveries Testing](../../README.md#creative-testing) holds 52 entries. Operators can enable it with **Operator Items Tab**. The main tab keeps the Workshop Builder, Ascender and Scaling Randomizer. The Randomizer rerolls all unlocked grades. Moonfall raises a single chosen grade.

- Eight older workstations now appear in Testing. The six component prototypes also leave Functional Blocks. Placed blocks, stored items and both Survival recipes still work.
- The vault Ancient Geode and Reconstruction Table move to Testing, leaving Natural Blocks and Functional Blocks respectively. The 64 placeable excavation geodes have their own [Ancient Discoveries: Geodes](layered-geodes.md) tab. Vault loot and the table recipe are unchanged.
- All six Ancient Artifact rarities move from the mod and Ingredients tabs to Testing. Sniffer and Cruncher loot stays the same.
- The Cold Vault Seal and seven one-piece parts move to Testing. These include the pickaxe, axe, shovel, hoe and mace heads, the sword blade and the spear tip. The five parts for the modular pickaxe, the Energized Ancient Crystal and the Forgemaster Seal stay visible.
- The Sculk Collection Collar is in the third slot of the second row of Testing pending a decision on whether to keep it. Its Tier 6 linking behavior is unchanged.
- The test samples include one Random Test Pickaxe, 15 Random Test parts, six Scaling Test Pickaxes and five Ancient Test parts.

[Minecraft screenshots](https://github.com/Stonewizzard/mod/actions/runs/49718818202) · [First rows](../visuals/creative-cleanup/creative-public.png) · [Equipment](../visuals/creative-cleanup/creative-equipment.png) · [Testing](../visuals/creative-cleanup/creative-testing.png) · [Testing after scrolling](../visuals/creative-cleanup/creative-testing-bottom.png)

| Station in Testing | [Workshop with a related action](workshop-controls.md) |
| --- | --- |
| Unveiler and Locker | Unveiling Table |
| Anuller | Transfer Forge with an empty donor intake |
| Restorer | Restoration Bath |
| Influencer | Influence Altar |
| Corruptor | Sculk Temple. The temple charges 100 XP points in Survival. The old Corruptor still works for free. |
| Strength Vise | Transfer Forge with a donor |
| Casting Bench | Alloy Foundry |

## Open proposals

- **Strength Vise and Casting Bench** are candidates if the Transfer Forge and Alloy Foundry should own their jobs. The smaller stations offer cheaper construction and different operating costs. Check early access to donor upgrades and Forged Connectors first. Retire each recipe and its unlock advancement together. [Costs](https://github.com/Stonewizzard/mod/blob/34dd7c7/docs/workflows/workshop-review.md)
- **Restored Ancient Sword and Axe** have [plain crafting recipes](https://github.com/Stonewizzard/mod/tree/34dd7c7/src/main/resources/data/examplemod/recipe) that consume a recovered part without copying its quality or modifiers. Consider removing those shortcuts once Reconstruction Table access is assured.

## Keep the Archaeology Table for now

Sniffer digs and Crunchers opening vault geodes still award table artifacts. [Physical geodes](https://github.com/Stonewizzard/mod/blob/34dd7c7/src/main/java/com/example/examplemod/SpecimenBlockEntity.java#L173-L180) currently yield a Resonant Core or a left pickaxe tip. The table covers all eleven equipment parts, cores and salvage. First move both loot routes and the full reward pool to physical excavation. Preserve seeded finds, unfinished studies and stored tools. Leave old tables usable through migration.

The vault **Ancient Geode** could be renamed **Vault Geode** to distinguish it from excavatable shells. Keep the Reconstruction Table for ordinary assembly, the Ancient Anvil for pickaxe refits, the Ruined Ancient Forge for ingots and recycling, and existing multiblock layouts for saved builds.
