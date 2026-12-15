# Rune of Resonance arrays

The [three Soul Willows](workshop-review-3.md#08-soul-willow) collect loose XP. [Spindle Hollow](workshop-review-4.md#09b-spindle-hollow) spends it on worn tools. They draw on the same bank. The [Windwell, Lapis Mill and portable tools](runic-review.md) keep their existing controls.

## Build an array

Face the rune and valve toward you. Sneak-use an unfinished Rune of Resonance to cycle its building hints. Read each layer from above with the front edge at the bottom. Build from layer 0 up. Use Runestone at `#`, clear Runeglass at `g`, cyan at `a` and red at `r`. Place the Rune of Resonance at `@` and a Runic Valve at `P`. Keep `_` clear. Dots mark unused space.

| Design | Runestone | Clear Runeglass | Cyan Runeglass | Red Runeglass |
| --- | ---: | ---: | ---: | ---: |
| 08 A–C · Soul Willow | 56 | 3 | 6 | 0 |
| 09B · Spindle Hollow | 27 | 2 | 0 | 2 |

### 08 A–C · Soul Willow

[Creative shortcut](../playtest/README.md) `/function ad:willow`

```text
Layer 0   Layer 1   Layer 2   Layer 3   Layer 4
..###..   ..###..   ...##..   ..###..   ..###..
.#####.   ..###..   ...##..   .#####.   .#####.
.g.@.g.   ..._...   .a...a.   a#####a   .#####.
.#...#.   ....P..   ..a.a..   .#####.   ..###..
..#g#..   .......   .......   .......   .......
```

### 09B · Spindle Hollow

[Creative shortcut](../playtest/README.md) `/function ad:spindle`. The older name `/function ad:cross` works too.

The bed sits just behind the open entrance. The 5 × 4 × 4 frame has a hanging pull on the right. Stand directly in front of the bed to load a tool. Leave air at `_` above the rune.

```text
Layer 0   Layer 1   Layer 2   Layer 3
..#..     .....     .....     .....
#####     ##r##     #####     .###.
g#@#g     .#_##     .#r##     .....
.....     ...P.     ...#.     .....
```

In a world with a previous 09B, let the station form with both former track blocks loaded. The Runestone and clear Runeglass on the old track return to ordinary blocks. You can mine both without breaking the station. Saved Silkweaver’s Loom and Broodstone builds keep their original form while their full frame is intact.

## Choose a bank

Touch an expanded Ancient Anvil with a Linking Rod. Keep the rod in your main hand and use it on the array’s pull chain. The rod chooses the bank for that pull, so two players can use different anvils at the same array. Keep the anvil loaded and within 64 blocks in the same dimension. Replacing an anvil requires a fresh selection.

Using the center with the rod shows the current action. Pulling starts a short rune pulse. When the light fades after 24 ticks, the array is ready for another pull.

## Soul Willow

Bring loose experience orbs over the array and pull with the selected rod. The tree draws light toward its roots. Each pull deposits the nearest orb within the five-by-five square centered on the Rune of Resonance, from its base to one block above its top.

A merged orb goes into the bank in full. For example, a pair of three-point pickups needs room for six XP. If the nearest orb exceeds the available capacity or the anvil’s current transfer allowance, the whole orb stays on the floor for normal pickup. Moving out of range, losing access or pulling without a selected bank also leaves it alone.

## Tool repair

1. Place one worn field drill, brush or archaeology hammer on the Rune of Resonance. Precision and Resonant tools work too.
2. Read the quote. Each point repairs up to four durability. One pull repairs up to 16 durability, so a tool missing 21 takes two pulls costing four XP and two XP.
3. Pull the chain with the selected rod. When the pulse fades, pull again or take the tool from the center with an empty hand.

The station preserves the tool’s name, enchantments and tier. Only the selected anvil pays, even if the player carries enough points. An empty bank leaves the tool unchanged. You can retrieve a tool from the center after rearranging the array into a willow.

## Development checks

[WorkshopArrayTests](../../src/main/java/com/example/examplemod/WorkshopArrayTests.java) uses real server orbs, an expanded anvil, three willows and Spindle Hollow. The test checks merged pickups, insufficient space, repeated activation, partial repairs, bank replacement at the same position and exact XP accounting. The server resolves the layout before activation and commits the effect on the pull. The remaining ticks control feedback only.
