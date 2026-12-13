# One Ancient Anvil, three ways to use its XP

> This page records the individual branch trials. See the [later combined tests and current revisions](morning-review.md) for follow-up results.

[Mill clip](../visuals/runic/mill.mp4) • [Dispatch clip](../visuals/runic/dispatch.mp4) • [Windwell clip](../visuals/runic/windwell.mp4) • [Thread Spool clip](../visuals/runic/thread.mp4)

Each device has its own draft. Pick one to try with an ordinary Tier 0 Ancient Anvil. The prices below are configurable defaults in whole XP points. Existing forge runes, hammer prices and manual deposits still work.

| Device | Default cost | What happens on a successful use |
| --- | ---: | --- |
| [Dispatch](https://github.com/Stonewizzard/mod/pull/91) | 1 | Move one item through one inscribed barrel face. |
| [Windwell](https://github.com/Stonewizzard/mod/pull/92) | 4 | Charge on solid ground, then step out onto a dry ledge up to eight blocks above. |
| [Thread Spool](https://github.com/Stonewizzard/mod/pull/93) | 2 | Show a private route back along your footsteps for 20 seconds. |

## Choose a bank

Craft a Linking Rod along a diagonal with copper ingots in the bottom left and center and an amethyst shard at the top right. Use an empty main hand on the lower anvil body to deposit up to ten points. Use the rod on the assembled anvil. Check the short mark, coordinates and current balance, then touch the device with the rod within 64 blocks of the core.

The selected bank must be loaded, accessible and in the same dimension when paying. A device remembers its own bank even after you select a different one. Moving, packing or replacing the core requires relinking. To clear the rod, empty the offhand and sneak-use in air. Use the cleared rod to disconnect a device. [Bank behavior and settings](https://github.com/Stonewizzard/mod/blob/2cddb5e48343fc4c49f5e19da9175cf7811d5214/docs/RUNIC_LINKS.md)

## Experimental source

Place two inward-facing Grinding Stones on opposite sides of a Lapis Mill. Link the middle, place one lapis and tap with an empty hand. Stay nearby. The teeth move twice before the final snap. Blue fragments and a teal pulse show which anvil received the eight points. Sneak-use with an empty hand to recover a waiting gem.

| Before the snap | Payment | Full bank |
| --- | --- | --- |
| ![Lapis between the teeth](../visuals/runic/mill-approach.png) | ![Blue chips and a pulse to the selected bank](../visuals/runic/mill-release.png) | ![Gem stays in place with the anvil at capacity](../visuals/runic/mill-full.png) |

[Two banks](../visuals/runic/mill-bay.png) • [Eight points received](../visuals/runic/mill-paid.png) • [Mill measurements](../visuals/runic/mill.json)

**Creative supply only.** Bonus mining drops can duplicate placed lapis blocks. Each additional block could yield nine offerings worth 72 XP before costs. Resolve that loop before offering a Survival mill recipe. Preserve the current excavation and loot balance in the meantime.

## Dispatch

Place flint at the top right, a copper ingot in the center and redstone dust at the bottom left. Tap the middle of a barrel face with the stylus, then bind that mark with the rod. Put another barrel against the face. Tap the small cyan arrow at the middle of the exposed rim on the sending barrel. Sneak with the stylus to erase just that mark. The color shows a binding. The bank is checked on use.

| Exposed face | Receiver covers the mark | First transfer |
| --- | --- | --- |
| ![Linked cyan glyph](../visuals/runic/dispatch-bound.png) | ![Cyan arrow at the seam](../visuals/runic/dispatch-rim.png) | ![One item sent and seven points left](../visuals/runic/dispatch-paid-1.png) |

The [front](../visuals/runic/dispatch-six-front.png) and [back](../visuals/runic/dispatch-six-back.png) show all six marks. The server test also saved and reloaded them. The [ninth tap](../visuals/runic/dispatch-empty-bank.png) left [eight shards in the receiver](../visuals/runic/dispatch-received.png), one in the source, and 25 points in the player's wallet. [Server inventory counts after each tap](../visuals/runic/dispatch.json)

## Windwell

Craft the center with an amethyst shard above a feather, copper ingots on both sides of the feather and a bottom row of deepslate bricks. Forge four Runestones with deepslate in the four diagonal corners of a Tier 0 anvil and gold in the center. Surround a feather with those four Runestones in a cross to make four Wind Vents.

Lay a cross in the floor. Tap the vents empty-handed to turn them inward, then link the center. Leave a clear vertical shaft and a solid ledge beside it with two blocks of headroom. Stand in the middle and use an empty hand. The highest safe ledge wins, with ties checked north, east, south, west. Check the direction underfoot and step off to cancel. The server verifies the same exit throughout the 40-tick charge. The rider stays grounded until the final move.

| Four inward vents | Locked exit | Updraft |
| --- | --- | --- |
| ![Linked Windwell](../visuals/runic/windwell-02-linked.png) | ![Gold arrow underfoot and the east ledge quote](../visuals/runic/windwell-13-direction.png) | ![Updraft around the rider](../visuals/runic/windwell-06-crest.png) |

The [empty bank](../visuals/runic/windwell-03-empty.png) refused the lift. One lapis then paid for two six-block trips. The player deposited four more points by hand and [rode a third time](../visuals/runic/windwell-14-manual.png). Both banks and the wallet ended at zero. [Trip measurements](../visuals/runic/windwell.json)

## Thread Spool

Place an amethyst shard between two strings with copper ingots above and below it. Hold the spool while walking. Sneak-use to inspect the price. To bind or unlink, carry the spool in the offhand and use the rod in air. An unbound spool spends carried points. An unavailable or empty linked bank never draws from your wallet.

| Fork before payment | Return path |
| --- | --- |
| ![Unmarked fork in a stone passage](../visuals/runic/thread-fork-before.png) | ![The thread turns left before the dead end](../visuals/runic/thread-stitches.png) |

The route retains up to 32 turns and 256 steps. It follows flat dry surfaces including bottom slabs and carpet. Irregular stairs can reset the trail. The server sends the visible stretch only to the payer. Connections without the overlay channel get individual dust particles. Blocked paths and unloaded terrain cut it short. The recorded client walked 15 steps through three turns, checked [refusal despite six carried points](../visuals/runic/thread-empty-bank.png), spent two banked points, waited for expiry and explicitly unlinked for [a second walk using carried points](../visuals/runic/thread-carried.png). [Minimal particles check](../visuals/runic/thread.json)

## Verification and next review

The client clips are trimmed recordings of Minecraft. QA supplies work areas, items, input XP and camera positions. The mill capacity test tops up 242 points. The spool trial supplies two points directly. The Windwell trial grants the player four points before the real deposit. The player uses ordinary clicks, walking and held items for the interactions.

| Draft | Tested head | Dedicated server | Real client |
| --- | --- | --- | --- |
| [16 · bank and mill #90](https://github.com/Stonewizzard/mod/pull/90) | `2cddb5e` | [51 tests](https://github.com/Stonewizzard/mod/actions/runs/49106663751) | [Mill](https://github.com/Stonewizzard/mod/actions/runs/49106663763) |
| [08 · Dispatch #91](https://github.com/Stonewizzard/mod/pull/91) | `2d0a2b2` | [52 tests](https://github.com/Stonewizzard/mod/actions/runs/49106705521) | [Six faces](https://github.com/Stonewizzard/mod/actions/runs/49106705482) |
| [09 · Windwell #92](https://github.com/Stonewizzard/mod/pull/92) | `ca39c18` | [52 tests](https://github.com/Stonewizzard/mod/actions/runs/49106697423) | [Three trips](https://github.com/Stonewizzard/mod/actions/runs/49106697253) |
| [10 · Thread Spool #93](https://github.com/Stonewizzard/mod/pull/93) | `1d6d61e` | [52 tests](https://github.com/Stonewizzard/mod/actions/runs/49107294678) | [Two walks](https://github.com/Stonewizzard/mod/actions/runs/49107294698) |
| [16 · orb race #94](https://github.com/Stonewizzard/mod/pull/94) | `2978199` | [52 tests](https://github.com/Stonewizzard/mod/actions/runs/49106433841) | Server fixture only |

The bank draft starts on main at `aef403ec61f07a92443e5aaec6f96dffc767c855`. The four dependent drafts forked from `a424f41dfb8e9207913cade77b415b9a81c09270` on #90. Its subsequent head `2cddb5e48343fc4c49f5e19da9175cf7811d5214` moves registration and client test routing to avoid conflicts with the earlier workshop drafts. Existing canopy and guardian tests each needed a rerun during development.

The collector test runs vanilla pickup and a linked receiver in both orders. It leaves stacked orbs alone, credits the remaining single pickup once, and refuses partial deposits. This uses real orbs and a deterministic saved count for the merged pair. No collector runs during ordinary play.

Independent review accepted the Creative mill, Dispatch, the revised Windwell direction marker and the gold turn arrows on the spool trail. Try the default prices in a Survival world before expanding the catalog. Check whether a point per item feels worthwhile next to a hopper. A future reserve mark could let a workshop keep its last sample. The runic drafts applied together in a disposable checkout with Survey Stand `0bb8a8c`, pacing `0b03c47`, Strength Vise `3a6c60b`, Casting Bench `1f658cb` and their prerequisites. We checked 58 item sprites, the modifier catalog, generated materials, the five recipe definitions and unlocks, six pacing tests and eight client QA routes there. Only the isolated drafts ran in Minecraft. Combined play, old-world migration, claim or automation mods and the second player's view of a trail remain unverified.
