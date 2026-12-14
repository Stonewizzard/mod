# Ancient Discoveries cleanup shortlist

Reviewed [main at 34dd7c7](https://github.com/Stonewizzard/mod/tree/34dd7c7). This is a source audit only. No items or recipes have been removed.

## Clear the Creative inventory first

1. **Move 26 test stacks to an opt-in testing tab.** Keep the generators for playtesting. The public tab currently lists 15 Random Test parts, six Scaling Test Pickaxes and five Ancient Test parts. Keep normal components and the Creative structure builder easy to find. [Creative entries](https://github.com/Stonewizzard/mod/blob/34dd7c7/src/main/java/com/example/examplemod/ExampleMod.java#L158-L221)
2. **Hide six single-block prototypes** in both the mod tab and Functional Blocks. I found no bundled crafting recipes for them. Update the Workshop Manual entries in `FieldGuideChapters.java` at the same time. Keep placed stations, stored items and shared code working. [Workshop operations](https://github.com/Stonewizzard/mod/blob/34dd7c7/docs/workflows/workshop-controls.md#other-component-workshops)

| Older station | Where the action lives now |
| --- | --- |
| Unveiler and Locker | Unveiling Table |
| Anuller | Transfer Forge with an empty donor slot |
| Restorer | Restoration Bath |
| Influencer | Influence Altar |
| Corruptor | Sculk Chamber. Old Corruptors skip the 100 XP cost, even after hiding. |

3. **Hide the Ancient Pickaxe Head** in the mod and Ingredients tabs. New rolls use three separate head pieces. Keep its old crafting recipe for players with saved heads. Legendary and Unique Ancient Artifacts could also move into testing until they have a Survival source. [Roll pool](https://github.com/Stonewizzard/mod/blob/34dd7c7/src/main/java/com/example/examplemod/ArtifactProfile.java)

## Decide before retiring recipes

- **Strength Vise and Casting Bench** are candidates if the Transfer Forge and Alloy Foundry should own their jobs. The smaller stations offer cheaper construction and different operating costs. Check early access to donor upgrades and Forged Connectors first. Retire each recipe and its unlock advancement together. [Costs](https://github.com/Stonewizzard/mod/blob/34dd7c7/docs/workflows/workshop-review.md)
- **Restored Ancient Sword and Axe** have [plain crafting recipes](https://github.com/Stonewizzard/mod/tree/34dd7c7/src/main/resources/data/examplemod/recipe) that consume a recovered part without copying its quality or modifiers. Consider removing those shortcuts once Reconstruction Table access is assured.
- **Scaling Randomizer** rerolls unlocked grades. The Scaling Still improves a selected grade. Keep randomization available for testing until that design choice is settled.

## Keep the Archaeology Table for now

Sniffer digs and Crunchers opening vault geodes still award table artifacts. [Physical geodes](https://github.com/Stonewizzard/mod/blob/34dd7c7/src/main/java/com/example/examplemod/SpecimenBlockEntity.java#L173-L180) currently yield a Resonant Core or a left pickaxe tip. The table covers all eleven equipment parts, cores and salvage. First move both loot routes and the full reward pool to physical excavation. Preserve seeded finds, unfinished studies and stored tools. Leave old tables usable through migration.

The vault **Ancient Geode** could be renamed **Vault Geode** to distinguish it from excavatable shells. Keep the Reconstruction Table for ordinary assembly, the Ancient Anvil for pickaxe refits, the Ruined Ancient Forge for ingots and recycling, and existing multiblock layouts for saved builds.
