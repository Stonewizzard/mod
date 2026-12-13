# Ancient Discoveries · development roadmap

**Planning reference · 13 December 2026.** The [handoff](../HANDOFF.md) tracks current work. The [detailed design reference](ARTIFACTS_AND_RUNIC_PROGRESSION.md) explains alternatives, dependencies and open questions.

## Playable now

In the [physical excavation prototype](EXCAVATION_PROTOTYPE.md), players place a 16³ sample, carve visible stone, brush sand and retrieve one Resonant Core. An adult Cruncher opens a Hardened Artifact in four bites. The sample keeps its cuts and condition when moved. Regular artifacts continue to use the Archaeology Table.

This prototype tests how excavation feels. The wider reward redesign remains on hold. Keep the current hammer and drill balance, the lens, the existing tables and saved items intact while evaluating the ideas below.

## Selected direction

| Area | Goal |
|---|---|
| Physical archaeology | Explore new finds for the playable specimen. Whole relics, components and a mix of both are still under discussion. |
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

## Suggested sequence for discussion

1. Use the playable sample to evaluate impact warnings and creature assistance. Decide what makes a discovery worth pursuing before expanding the rewards.
2. Settle the equipment model and prove one anvil restoration or assembly path.
3. Try one linked XP source, bank and useful ability. A simple inscription is a candidate.
4. Expand the equipment, creatures and finds that fit the chosen model. Revisit armor and component workshops after that.
5. Design the Forgemaster chamber, locator and progression links.
6. Develop the optional endgame sculk route and corrupted encounter.

## First decisions to work through

- Whole relics, components, or both? What makes a first discovery satisfying?
- What distinctive behavior makes ancient equipment worthwhile?
- How do players request creature help without creating a processing herd?
- Which XP source and useful ability should demonstrate the anvil's broader purpose first?

Plan inscription attachment/stacking, lab power boundaries and advanced-alloy consumers now. Add powered lab equipment after excavation is stable; add full metallurgy after its equipment/material uses are chosen. Neither needs to be tacked on at the end.

Basic FE support is included in NeoForge and can be tested without ATM10. Particular mod compatibility and general machine acceleration are separate challenges. XP and FE are not automatically interchangeable.

Costs, tiers and recipes for the proposed features remain open. The [current forge runes](FORGE_RUNES_IMPLEMENTATION.md) and existing recipes remain in use.
