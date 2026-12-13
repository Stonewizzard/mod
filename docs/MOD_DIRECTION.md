# Current mod direction

Updated 2026-12-13. **Planning only; preserve every existing system and owned item.** New ideas can amend this draft. See [the detailed reference](ARTIFACTS_AND_RUNIC_PROGRESSION.md) for rationale, alternatives, dependencies and open questions.

## Selected direction

| Area | Goal |
|---|---|
| Physical archaeology | Place artifacts as specimens; drill, hammer and brush visibly remove material to expose an item, block or component. Inspect with the magnifying glass. |
| Ancient creatures | Fictional extinct animals that feel prehistoric and Minecraft-like, following the Sniffer rather than only real dinosaur species. Give them distinct specimen treatments; avoid breeding/processing herds. |
| Equipment | Explore restoring/building ancient tools and weapons at the anvil; armor should share the eventual artifact system. Retain the current tools, weapons and Reconstruction Table while designing this. |
| Tampering | Eventually turn component-tampering functions into multiblocks, after their inputs and purposes are settled. |
| Anvil payoff | Make the workshop useful beyond better tool statistics: its stored XP supplies functional runic layouts and portable abilities. Day/night changes are one example. |
| Inscriptions | Inscribe up to six runes on existing blocks, one per face, without occupying adjacent space. Initial goals: acceleration, directional item transfer and crop growth; neighboring faces may interact. |
| XP supply | Add runic collection/generation. A provisional Rune of Linking could connect layouts to a chosen anvil. |
| Portable magic | Items can spend player XP and potentially use an anvil through a provisional Rune of Binding. Ability list and payment order remain open. |
| Lab archaeology | Place a specimen on a support and link surrounding equipment for bonuses, probably using FE/RF-style power. Lower implementation priority until excavation is settled. |
| Advanced alloying | An upgraded Ancient Forge with heating/quenching is a goal. Define its material uses now, implement the larger process later. Keep the starter forge. |
| Sculk | An XP-related side/alternative route with ancient-city connections. Active corruption progression belongs in the endgame. |
| Forgemaster | A giant forge construct inside a protected vault in a sculk-overrun complex. Archaeology can provide an Eye-of-Ender-like locator. |
| Final encounter | Players deliberately corrupt the Forgemaster to activate a much harder fight and earn ultimate rewards; Gaia Guardian II is a progression/difficulty reference. |

Archaeology and workshop progression remain parallel, connected tracks. Each should offer desirable payoffs even alongside vanilla enchanted diamond gear and other mods. Creature choice should matter more than collecting workers.

## Recommended sequence — not permission to start implementation

1. Decide what a specimen contains and why that find is useful.
2. Prototype one placeable specimen and one creature treatment alongside the table.
3. Settle the equipment model and prove one anvil restoration/assembly path.
4. Prove one linked XP supply → bank → useful ability loop; a simple inscription is a candidate. Design its economy now.
5. Expand equipment/creatures, then armor and tampering multiblocks.
6. Build the normal Forgemaster chamber, locator and intentional progression links.
7. Develop the optional endgame sculk route and corrupted encounter.

## First decisions to work through

- Whole relics, components, or both? What makes a first discovery satisfying?
- What distinctive behavior makes ancient equipment worthwhile?
- How do players request creature help without creating a processing herd?
- Which XP source and useful ability should demonstrate the anvil's broader purpose first?

Plan inscription attachment/stacking, lab power boundaries and advanced-alloy consumers now. Add powered lab equipment after excavation is stable; add full metallurgy after its equipment/material uses are chosen. Neither needs to be tacked on at the end.

Basic FE support is included in NeoForge and can be tested without ATM10. Particular mod compatibility and general machine acceleration are separate challenges. XP and FE are not automatically interchangeable.

Recipes, prices, tiers, roster, links, inscription costs, lab bonuses and metallurgy rules remain open. The long reference labels recommendations explicitly.
