# Two ways to work the metal

> This page records the individual branch trials. See the [later combined tests and current revisions](morning-review.md) for follow-up results.

[Watch the vise](../visuals/workshops/vise.mp4) · [Watch the casting bench](../visuals/workshops/casting.mp4) · [Vise recipe](https://github.com/Stonewizzard/mod/blob/3a6c60b02bcfdd67b7e312efa3d3f177df44f2c4/docs/STRENGTH_VISE.md) · [Casting recipe](https://github.com/Stonewizzard/mod/blob/1f658cb5e098d27e2f8d59ffc8a8077676d9775b/docs/CASTING_BENCH.md)

Both experiments are craftable in Survival on their respective draft branches. Pick up Ruined Forge Bricks to unlock the recipes. Each station sits on another masonry block. Leave the hearth entrance clear. There is no menu. Both are shared surfaces, so another player can remove an item.

## Strength Vise

Seat the piece you want to **keep** in the jaws first. Add a donor to the ceramic cup. With both hands empty, right-click to turn the collar and preview one shared, revealed modifier. Repeat to cycle. Sneak with empty hands and use the vise to get the donor back intact.

| Loaded | Hammer impact and flow |
| --- | --- |
| ![Left tip in the jaws and bridge in the cup](../visuals/workshops/vise-loaded.png) | ![Molten thread running from the donor to the tip](../visuals/workshops/vise-near-flow.png) |

**Sneak and use a forge hammer with the other hand empty to destroy the donor.** The last player to preview has 15 seconds to confirm. A new selection, changing either part or reloading the world cancels the preview. One wear, no XP. After the hiss, sneak and use the vise with empty hands to take the improved piece.

![Mining speed, retained grade, tiers, cost and effective values](../visuals/workshops/vise-preview-speed.png)

- In the first trial, the left tip retained grade A and 80% quality. Mining speed went from T6 to T3, raising the contribution from 25.6% to 160%. These supplied rolls deliberately make it easy to see the difference.
- In a separate pair, the second turn picked [Fortune](../visuals/workshops/vise-preview-fortune.png). The T4 → T2 change kept grade B. Both tips came back. Two bridges and two hammer durability were spent.
- [Small HUD](../visuals/workshops/vise-preview-small.png) · [Hammer reminder](../visuals/workshops/vise-cost.png) · [Wrong tool](../visuals/workshops/vise-wrong-hammer.png) · [Standing use](../visuals/workshops/vise-no-confirmation.png) · [Across the room](../visuals/workshops/vise-far-flow.png)

The preview uses the actual quality of the loose component and applies its trait cap. Adding other pieces to the final tool can still run into the combined cap. A locked donor, a hidden donor choice, a corrupted piece, a forged fitting or a transfer with no effective improvement cannot fund the operation. A zero-quality target needs restoration first.

**Strength and growth are separate.** T1 is the strongest value tier. The vise changes that tier and raw value on one existing roll. F–S controls growth. Distilling and pouring scaling essence to advance one letter remains a proposal. Preserve the current grade randomizer and other workshops. A donor melted here cannot later yield a finish or a second modifier.

## Casting Bench

Put a lava cauldron on the left and water on the right. Load one Ancient Ingot and one copper ingot in either order. The last fleck disappears after five seconds of heat. Use an empty hand to tip, wait for the seam to fill, then use again to quench. Lift the connector when the latch turns teal and the chime sounds.

| [Warm the batch](../visuals/workshops/casting-heat.png) | [Tip into the mold](../visuals/workshops/casting-pour.png) |
| --- | --- |
| ![The latch rises over molten metal](../visuals/workshops/casting-molten.png) | ![Tilted crucible filling the connector mold](../visuals/workshops/casting-pour.png) |
| ![Water arriving through the right wall](../visuals/workshops/casting-steam.png) | ![The cooled connector and teal latch](../visuals/workshops/casting-ready.png) |

[Bay](../visuals/workshops/casting-bay.png) · [First ingot](../visuals/workshops/casting-load.png) · [Hot seam](../visuals/workshops/casting-seam.png) · [Dry bath](../visuals/workshops/casting-dry.png) · [Collected part](../visuals/workshops/casting-collected.png)

The dry attempt left the casting in place. Filling the bath and trying again consumed one water level, retained the lava and produced one plain Forged Connector for slot 3 of the [refittable pickaxe](equipment-review.md). There is no time penalty for waiting to tip or quench. At 20 ticks per second the pour takes 2¼ seconds and cooling takes 3½ seconds.

**Balance question.** An anvil takes 31 ingots from eight batches of four. This trial uses the spare ingot and saves one iron, two XP and two hammer wear at an established bench. Building the bench and its two baths takes three cauldrons. A single connector is a weak reason to build it. Keep the anvil recipe available and test a second useful casting before adding timing bonuses or automation. Coating a tool with three matching donors is still open.

## Verification and handoff · 13 December 2026

| Work | Base | Tested revision | Results |
| --- | --- | --- | --- |
| [06 · #88](https://github.com/Stonewizzard/mod/pull/88) | [#81](https://github.com/Stonewizzard/mod/pull/81) at `35b82ca89dedfd337afa7396d2a087381be3b9ed` | `3a6c60b02bcfdd67b7e312efa3d3f177df44f2c4` | [Server and assets](https://github.com/Stonewizzard/mod/actions/runs/49099981128) · [Client](https://github.com/Stonewizzard/mod/actions/runs/49099981106) |
| [07 · #89](https://github.com/Stonewizzard/mod/pull/89) | [#86](https://github.com/Stonewizzard/mod/pull/86) at `6e5fd7344e01274528728a783c2002c524f6e12a` | `1f658cb5e098d27e2f8d59ffc8a8077676d9775b` | [Server and assets](https://github.com/Stonewizzard/mod/actions/runs/49099618084) · [Client](https://github.com/Stonewizzard/mod/actions/runs/49099618146) |

The native routes `strength-vise` and `casting-bench` use disposable Survival fixtures. Cameras, platforms, materials and rolls were supplied. Real player input placed and operated each station. These recordings cover the work at the bench. They do not time the search for matching donors. The two server tests use competing players and exercise saved data, removal and repeat actions. The casting test also puts two benches on one last measure of water.

A temporary checkout combined both revisions with Survey Stand #85 at `0bb8a8c` and pacing #87 at `0b03c47`. The catalog, materials, 55 sprites, negative controls, six pacing tests, QA script syntax and local documentation links passed. Minecraft ran separately on each feature branch. For 13, run the combined client and server, detach a named bronze tip from a levelled tool, transfer one tier, refit it beside a cast connector and check the original finish, XP and wear. Test actual remote players on the shared stations. For 08–10 and 16, keep XP bank changes separate. Neither operation draws on an anvil bank.

**Independent verdict.** Both trials are ready for player review. The vise passed 50 required GameTests and the casting branch passed 51. Both passed rendering and asset checks. The first vise warning ran too wide. The final 960×720 capture shows the Fortune comparison at a 320-unit GUI width. Longer labels with fine decimal differences still need a minimum-width spot check. The last casting revision added a visible spout and delayed steam until water reaches the metal. The plume briefly covers the center of the mold in the still. Watch the clip for the sequence.
