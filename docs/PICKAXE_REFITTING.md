# Building a pickaxe around one discovery

Start with an [Ancient Anvil](ANCIENT_ANVIL.md), an Iron Forge Hammer and a **recovered left tip, bridge or right tip**. The basic anvil works without a foundation. A Sniffer dig can supply an artifact for the Archaeology Table. A [Sandstone or Banded Ancient Geode](EXCAVATION_PROTOTYPE.md#pickaxe-field-finds) from a desert pyramid gives a left tip. To try the field route in Creative, search for **Banded Ancient Geode**.

For a first tool with four plain fittings, bring **four iron ingots, four copper ingots and 12 XP points**. The anvil spends stored XP before carried XP. Counts below assume a plain hammer and no runes.

## Forge the missing pieces

Stand at the square end with the horn pointing away from you. Use the lit marks on the top plate. Place one iron ingot in the center. Pick one mark for the copper ingot. Check the preview, strike twice with the hammer and collect the fitting from the center.

| Copper position relative to center | Makes |
| --- | --- |
| First mark left | Left tip |
| First mark toward the horn | Head bridge |
| First mark right | Right tip |
| First mark toward you | Connector |
| Second mark toward you | Handle |

Forge only the pieces you need. Plain fittings carry no ancient rolls. They give you a working tool while you look for better parts.

## Strike to assemble

Leave the other marks and expansion sockets empty. Place the five parts in a T with the head across the middle row.

| Left | Middle | Right |
| --- | --- | --- |
| Left tip | Bridge at center | Right tip |
| | Connector | |
| | Handle | |

Strike four times. Take the pickaxe from the center. A recovered connector or handle alone cannot anchor a tool. A zero-quality excavated tip still qualifies, with its bonuses dormant. The tooltip shows the average quality of the recovered pieces. Head speed still depends on all three head positions, so a plain fitting contributes zero.

## Swap one part

1. Put the replacement on the first mark toward the horn. Put your anvil-built pickaxe in the center. Loading the replacement first avoids triggering a Restoration rune on a lone worn tool.
2. Check the slot and the outgoing piece in the preview. Free one inventory slot for the return. To replace your only ancient head piece with a plain one, first fit a different ancient tip or bridge.
3. Strike twice. The old part goes to the player landing the last blow. Collect the changed pickaxe at center. A Collection rune can move that output to storage.

Swapping preserves the exact removable stacks, including names and workshop changes. Existing tool XP, level, ascensions, enchantments and damage stay on the pickaxe. Refit a worn pickaxe with care. Removing a durability bonus is refused if accumulated damage would break the new tool. Level gains tied to a slot and modifier stay dormant while the matching modifier is absent.

## Prototype limits

- Existing Reconstruction Table tools retain their original behavior. They store summaries, so the anvil cannot return the original stacks from them. Use the anvil for tools you want to refit.
- This trial mixes the original ancient artwork with one forged design per slot. Native finish identifiers remain separate from any future coatings.
- The Ascender is still Creative-only. Survival progression reaches its first gate at level 10. In a world with an Ascender, swapping expensive rolls out before ascending and reinstalling them can bypass part of the material cost. Settle that before adding a Survival ascension recipe.
- To retest, run the `examplemod:pickaxe_fittings` GameTest and the `pickaxe-fitting` native client route. Check the five positions, XP, tool wear, old-part return, rejected last head and the changed right blade in the hotbar.
