# A pickaxe from one discovery · 13 December 2026

> This page records the individual branch trials. See the [later combined tests and current revisions](morning-review.md) for follow-up results.

[Watch the Minecraft session](../visuals/refit/refitting.mp4) · [Try the recipes](https://github.com/Stonewizzard/mod/blob/6e5fd7344e01274528728a783c2002c524f6e12a/docs/PICKAXE_REFITTING.md) · [Reproduce the pacing tests](https://github.com/Stonewizzard/mod/blob/0b03c478c1d125cd3c2753e2628c35f8a2cba076/docs/PICKAXE_PACING.md)

An excavated tip or bridge is enough to begin. Forge whichever four parts are missing. Replace them individually as better finds turn up. **Keep at least one recovered head piece installed.** A recovered connector or handle by itself cannot anchor the tool.

## At the anvil

Use a basic Ancient Anvil and an Iron Forge Hammer. Place iron in the center and copper on a neighboring mark. Check the [recipe preview](../visuals/refit/fitting-forge-preview.png) and strike twice for each fitting. Then lay the pieces out like this and [check the assembly preview](../visuals/refit/fitting-layout-preview.png). Four blows finish the pickaxe.

![Bronze field tip with four forged parts on the anvil](../visuals/refit/fitting-plate.png)

To exchange a part, place the replacement on the first mark toward the horn, then set the pickaxe in the center. This order also works with a Restoration rune. Free one inventory slot. Read the return preview and strike twice.

| Trying to remove the last recovered tip | Installing a recovered right tip |
| --- | --- |
| ![Last recovered head warning](../visuals/refit/fitting-rejected.png) | ![Preview names the right tip coming back](../visuals/refit/fitting-swap-preview.png) |

| One field tip and four fittings | After the second find |
| --- | --- |
| ![Silver right tip in hand](../visuals/refit/fitting-tool-before.png) | ![Teal right tip in hand](../visuals/refit/fitting-tool-after.png) |
| ![Player holding the first tool](../visuals/refit/fitting-front-before.png) | ![Player holding the upgraded tool](../visuals/refit/fitting-front-after.png) |

[The removed silver tip in the first hotbar slot](../visuals/refit/fitting-tool-and-return.png) can be used again. The other four layers stay in place. The original ancient art and one new forged design per slot establish the joins. A larger library, coatings and melting remain future work.

## What the client proved

The [native client run](https://github.com/Stonewizzard/mod/actions/runs/49093300719) used the `pickaxe-fitting` route at 1280×720. A fixture provided the workshop, 17 stored XP, materials, a field tip and a second tip from the table route. Real inputs forged the four fittings, assembled the tool, mined stone, attempted a forbidden change and exchanged the right tip. The clip begins just before the workshop appears. The screenshots retain their client filenames.

- Four iron, four copper and 12 XP bought the first tool. The driver took 14.88 seconds to make all four fittings and 23.63 seconds total to hold the tool, excluding capture waits. Both times include camera moves and synchronization.
- Mining left the tool at level 1 with 1 XP and 1 damage. The rejected swap spent nothing. The successful exchange preserved all three values and the original field record. It returned exactly one fitting. Total cost reached 14 XP and 14 hammer wear.
- Independent review found the revised plate, rejection message and tip change readable in motion. Another player's view over a network, pack overrides and a fresh Survival journey remain unverified. The test uses the front camera for third person.

## Is one discovery enough?

Keep the connector optional. With an established anvil, **75.91%** of 20,000 seeded hunts found a usable head within eight successful Sniffer digs. Requiring a connector too brought that to **25.82%**. Each dig consumes one exposed Ancient Debris. The model assumes successful recovery at the table.

| Goal from a standing start | Median | 90th percentile |
| --- | ---: | ---: |
| Any tip or bridge | 4 digs | 13 digs |
| Head and connector | 15 digs | 41 digs |
| All five parts for the Reconstruction Table | 38 digs | 70 digs |
| One sealed left tip | 7 pyramid chests | 22 pyramid chests |

The server sampled the actual Sniffer reward generator separately. It returned 3,250 heads, 1,077 connectors and 1,072 handles in 20,000 rolls. The expected head share is 60% × 3/11, about 16.36%. The pyramid source needs one successful physical excavation after finding the specimen.

A fresh anvil costs 31 Ancient Ingots, or eight batches, plus the forge setup and a hammer. Time the workshop, travel and a failed hunt before changing loot rates. Maps and handheld scanners still need sources. For the proposed three matching donors, an independent uniform pool of 24 finishes took a median 64 eligible pieces. Narrowing the pool to four by region took 11. Try a huntable region before setting any Void price.

## Branches and next owners

- [Equipment #86](https://github.com/Stonewizzard/mod/pull/86) starts from [field finds #84](https://github.com/Stonewizzard/mod/pull/84) at `e418000797cc4341305335fa6b419f909c8ac490`. [Pacing #87](https://github.com/Stonewizzard/mod/pull/87) starts from #86 at `6e5fd7344e01274528728a783c2002c524f6e12a`. Its head is `0b03c478c1d125cd3c2753e2628c35f8a2cba076`.
- [Equipment CI](https://github.com/Stonewizzard/mod/actions/runs/49093300712) and [pacing CI](https://github.com/Stonewizzard/mod/actions/runs/49093551001) each passed all 50 GameTests, rendering and asset checks. The first equipment run failed the existing Invocation guardian assertion. It passed on the same commit on retry. Watch for recurrence in 11. The fitting test covers all five slots, serialized stacks and anvil state, an enchanted and ascended tool, damaged tools, full inventory, stale actions and the ordinary table. Six Python tests check the model.
- A temporary combined tree with Survey Stand #85 at `0bb8a8c` and donor transfer #81 at `35b82ca` passed local asset, catalog, link and pacing checks. Run a combined client and server before integration. Keep ordinary Reconstruction Table tools intact. They have summaries only. The anvil adds full stacks in `FittedParts` with `RefitVersion` 1. Reserve custom model flags 0–4 for forged slots. Preserve native finish separately from coatings.
- **06 and 07** should operate on detached recovered stacks only. Reject plain fittings for donor and essence work. Keep tool XP and growth on the tool. **05 and 20** must resolve the Ascender cost before opening Survival past level 10. A player with Creative access to that station can remove expensive modifiers, ascend cheaply and reinstall the parts. **15** should retest site search costs once maps and scanners exist.
