# Ancient Discoveries · development handoff

**Checkpoint · 13 December 2026** · [Placeable excavation](https://github.com/Stonewizzard/mod/pull/77), [field tools and core pickup](https://github.com/Stonewizzard/mod/pull/78) and [Cruncher bites and hammer aim](https://github.com/Stonewizzard/mod/pull/80) are on `main` through `38a66a1`. [PR #79](https://github.com/Stonewizzard/mod/pull/79) added this handoff and the recordings. [PR #76](https://github.com/Stonewizzard/mod/pull/76) brings the roadmap up to date as planning documentation. Check newer commits and open PRs before starting.

## Pick up here

**Keep the current hammer and drill balance.** The player considers this first excavation design close. The placeable prototype still runs alongside the Archaeology Table. The player likes the four-bite animation. Keep the stance and timing. Next, check whether the new crunch is comfortable at workshop distances and whether players can tell why an edge turns red. Leave the magnifying glass alone for now. A scanner could be a later upgrade.

**Keep existing gameplay and saves intact.** The regular artifacts, both tables, equipment, modifiers, component workshops, geodes and creature interactions are still in use. The broader reward loop is on hold. Collecting the prototype's one standard Resonant Core is the agreed exception.

**The big design question** is why someone who already has an enchanted diamond pickaxe or great modpack gear would keep excavating and build the whole workshop. Give discoveries distinctive uses. More damage, mining speed or ore doubling alone would leave that question open.

## What to try in game

In Creative, search **Excavation Prototype** in Ancient Discoveries. For the ordinary sample use `/give @s examplemod:excavation_specimen`. See the [playtest guide](docs/EXCAVATION_PROTOTYPE.md).

1. Place the artifact and work around it. Hammer broad areas. The white outline marks the struck face. Hitting a different face of the same rock pixel can change which exposed sand or relic the blow reaches. Red warns of a four-point condition loss. Drill a 3×3 bore up to ten pixels deep near fragile edges. Brush pale sand. The lens shows depth and highlights the last 5%.
2. Sneak and right-click with both hands empty. An unfinished specimen keeps its cuts, identity and condition when moved. A finished display gives **one existing Resonant Core** and ends the study. Survival mining follows the same rule. Condition does not change this prototype's output.
3. Place a **Hardened Artifact** on the ground or a one-block pedestal near an adult Cruncher. Leave a clear side and enable mob griefing. It lines up three blocks from the specimen center, lifts its neck for a pedestal, and closes its jaws four times over two seconds. The first three bites spread vanilla mining cracks across the crust. A deeper fourth crunch opens it without cutting the sample or affecting condition. Interrupted bites clear the temporary overlay. Feeding ordinary legacy artifacts still recycles them into Ancient Scrap.

[Watch with game audio](docs/visuals/cruncher-bites.mp4) · [Silent loop](docs/visuals/cruncher-bites.gif) · [Pedestal](docs/visuals/cruncher-pedestal.png) · [Ground](docs/visuals/cruncher-ground.png)

On #80 at `7a760e1`, [all 49 required server tests passed](https://github.com/Stonewizzard/mod/actions/runs/49073185203). The [real client run](https://github.com/Stonewizzard/mod/actions/runs/49073185201) cleared all 3,044 pixels, collected one core and opened both placements. The server test counts four bite sounds and checks a four-point front blow and a safe side blow on one pixel. If a warning still changes on the **same face** without a cut, record the held tool, face and surrounding cuts before changing balance.

## Where the mod is going

Players should uncover a lost civilization, revive its creatures and rebuild a working ancient workshop. Archaeology and workshop construction progress in parallel. Let discoveries benefit both paths while leaving players choices about what to pursue. Keep alternatives for modpacks with unusual world generation.

| Area | Desired direction and decisions still open |
| --- | --- |
| Finds and equipment | Reveal items, blocks or parts through excavation. Decide between whole relics, components or a mix before moving tool and weapon assembly to the Ancient Anvil. Preserve provenance. Armor follows that decision. Revisit tampering multiblocks once their jobs are clear. |
| Ancient life | Revive fictional, prehistoric Minecraft creatures in the Sniffer family. Give each a distinct treatment or decision like Hardened and the Cruncher. Avoid progression that rewards breeding or maintaining processing herds. Existing breeding mechanics remain in place. |
| XP and utility | Make experience the main resource. Link XP-generating layouts and useful consuming layouts, such as changing day or night, to a chosen anvil bank. Portable abilities could spend player XP or draw from a bound anvil. Linking, Binding, costs and payment priority are proposals. |
| Inscriptions | Attach one rune per block face, up to six, leaving adjacent space usable. Explore directional item transfer, crop growth, machine acceleration and neighboring-face interactions. Consider mod compatibility and runaway acceleration. Keep standalone utilities such as Vigilance separate from anvil runes. |
| Field lab and alloys | Later, link surrounding equipment to an excavation stand for optional bonuses. Explore NeoForge Energy for RF-style integration. Plan material uses early for an upgraded heating and quenching forge. Both systems are lower priority. |
| Forgemaster | Use an archaeological locator to find a trial-style complex overrun by sculk. A protected vault holds a giant forge construct. Decide how the current Invocation encounter and Tier 5 unlock fit into that journey. |
| Sculk endgame | Explore an optional XP route tied to Ancient Cities. Reserve full corruption for late progression. Players deliberately corrupt the Forgemaster to trigger a harder final encounter with unique rewards. Existing infection and component corruption are foundations to build on. |

See the [roadmap](docs/MOD_DIRECTION.md) and [detailed design reference](docs/ARTIFACTS_AND_RUNIC_PROGRESSION.md) for proposed systems and open decisions. When asked to revisit progression, compare one meaningful find through several equipment models or sketch one XP source → anvil → useful ability. Keep these proposals separate from the current playtest.

## Workshop facts worth keeping straight

- The [Ruined Ancient Forge](docs/RUINED_ANCIENT_FORGE.md) is the fireplace for alloying and melting. Find or craft it. Load ingredients directly, ignite with flint and steel and watch black smoke turn white.
- The [Ancient Anvil](docs/ANCIENT_ANVIL.md) handles 13 physical slots, hammer crafting and stored XP. It spends banked XP first. Tier 0 stands alone. A centered 5×5 Runestone base, directional fluid pools, corner towers, outer rings and pillars, then a floating canopy lead to [Tier 6](docs/ANCIENT_ANVIL_TIER6.md). Tier 6 uses energized caps, normal End Crystals and 25 matching Runeglass blocks. The builder places blocks. Players fill the basins and place End Crystals manually.
- The [reviewed rune recipes](docs/FORGE_RUNE_PROPOSAL.md) from #71 landed through #72. Use the implementation notes for current behavior and names.
- [22 functional forge runes](docs/FORGE_RUNES_IMPLEMENTATION.md) plus the structural Runestone of the Sky exist. Preserve investment across the full structure. Balance stacking without arbitrary copy limits. Invocation summons a provisional Forgemaster that drops four cores for 16 Sky runes.
- [Known issues](docs/FORGE_RUNE_AUDIT.md) include competing Nether and End cobblestone conversions and extreme stacked XP discounts. Third-party pipe support needs mod-specific verification. Individual Ancient Crystals and Energized Ancient Crystals remain Creative-only by choice.

## Working in this repository

- Minecraft 26.3, NeoForge 26.3.0.77, JDK 25, saved namespace `examplemod`. Check [Gradle properties](gradle.properties) and live recipes when historical docs disagree. Use GitHub PRs, never auto-merge and skip build downloads unless requested.
- [Java sources](src/main/java/com/example/examplemod) include `SpecimenVolume` for shared previews and strokes, `SpecimenShape` for picking, `SpecimenBlockEntity` for saves and interaction, `client/SpecimenRenderer` for drawing and `Cruncher` for treatment. Keep the versioned cut mask compatible.
- Prefer focused checks. For excavation use `SpecimenTests`, [the native client driver](tools/client_qa/drive.py) and [visual QA](.github/workflows/client-visual-qa.yml). Local tasks include `./gradlew runClient` and `./gradlew runGameTestServer`. Show actual in-game screenshots during visual iterations. Keep captures compact.
- Favor tactile interactions, readable vanilla-scale pixel art, visual instructions and short tooltips. Follow [AGENTS.md](AGENTS.md) for assets. Keep the [Workshop Manual](docs/FIELD_GUIDE.md) until an official compatible Ponder release is available. Check upstream again before revisiting integration.

Refresh the checkpoint, next decision and links when the project changes direction.

## Copy into a new chat

> We’re continuing Ancient Discoveries in Stonewizzard/mod. Read HANDOFF.md and AGENTS.md, then check for changes since the checkpoint. Use only the relevant deeper references. Preserve existing systems and saves. The current focus is how physical excavation feels. Keep the reward redesign on hold until I ask. Treat the roadmap as context. My next request is …
