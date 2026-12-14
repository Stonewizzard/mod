# Rune of Resonance arrays

Choose one of the [three Gleaning Circles](workshop-studies.md#8-gleaning-circle) to collect loose XP from your workshop floor. Any of the [three Whetstone Crosses](workshop-studies.md#9-whetstone-cross) can spend those points to repair excavation tools. The two A designs share a set of movable blocks. All six arrays run on demand. The [Windwell, Lapis Mill and portable tools](runic-review.md) keep their existing controls.

## Build the floor plans for A

Use eleven Runestone blocks, four clear Runeglass blocks, a Rune of Resonance and one Runic Valve. Face the rune and the valve toward you. Read the following floor plans from above, with the front edge at the bottom. Each `#` is Runestone, `g` is clear Runeglass, and `@` is the Rune of Resonance. Leave the dots free of additional pattern stones.

```text
Gleaning Circle      Whetstone Cross
     .#g#.                ..g..
     #...#                .###.
     g.@.g                g#@#g
     #...#                .###.
     .#g#.                ..g..
```

Leave the space directly above the rune open. Place the valve one block up, one block to the right and one block toward you from the rune. Place a Runestone block directly over the valve, then another one touching the back of that block and a support beneath the rear block.

To change effects, move the eight floor stones between the outer ring and the inner square. Leave the glass, rune and valve assembly in place. A floor containing both patterns cannot operate.

## Tall arrays

Each of these four builds uses a Rune of Resonance at `@` and a valve at `P`. The valve faces you at the front of the structure. Sneak-use the unfinished rune to change its building hints. Read the layers bottom to top, with the front edge at the bottom of each picture. For materials use Runestone at `#`, clear Runeglass at `g`, cyan at `a` and red at `r`. Keep `_` clear. Dots mark unused space.

Each build needs one rune and one valve in addition to the materials below.

| Design | Runestone | Clear Runeglass | Cyan Runeglass | Red Runeglass |
| --- | ---: | ---: | ---: | ---: |
| 8B · Soul Willow | 56 | 3 | 6 | 0 |
| 8C · Sunwell Gate | 33 | 4 | 6 | 0 |
| 9B · Ember Mill | 28 | 3 | 0 | 1 |
| 9C · Iron Mantis | 37 | 2 | 0 | 4 |

### 8B · Soul Willow

Collect XP with the same Linking Rod. [Creative shortcut](../playtest/README.md) `/function ad:willow`.

```text
Layer 0    Layer 1    Layer 2    Layer 3    Layer 4
..###..    ..###..    ...##..    ..###..    ..###..
.#####.    ..###..    ...##..    .#####.    .#####.
.g.@.g.    ..._...    .a...a.    a#####a    .#####.
.#...#.    ....P..    ..a.a..    .#####.    ..###..
..#g#..    .......    .......    .......    .......
```

### 8C · Sunwell Gate

Collect XP with the same Linking Rod. [Creative shortcut](../playtest/README.md) `/function ad:sunwell`.

```text
Layer 0  Layer 1  Layer 2  Layer 3  Layer 4
.###.    .....    .....    .....    .....
#####    #aga#    #aga#    #aga#    .#g#.
##@##    #._.#    #...#    #...#    .....
#...#    #..P#    #..##    .....    .....
.....    .....    .....    .....    .....
```

### 9B · Ember Mill

Repair tools with the same Linking Rod. [Creative shortcut](../playtest/README.md) `/function ad:mill`.

```text
Layer 0  Layer 1  Layer 2  Layer 3
..#..    .....    .....    .....
#####    ##r##    #####    .###.
g#@#g    .#_##    .#.##    .....
..#..    ...P.    ...#.    .....
..g..    .....    .....    .....
```

### 9C · Iron Mantis

Repair tools with the same Linking Rod. [Creative shortcut](../playtest/README.md) `/function ad:mantis`.

```text
Layer 0  Layer 1  Layer 2  Layer 3
.###.    .###.    .#r#.    ..#..
#...#    #r#r#    #####    .#r#.
##@##    #g_g#    .#.#.    .....
#...#    #..P#    ##.##    .....
.....    .....    .....    .....
```

## Choose a bank

Touch an expanded Ancient Anvil with a Linking Rod. Keep the rod in your main hand and use it on the array’s pull chain. The rod chooses the bank for that pull, so two players can use different anvils at the same array. Keep the anvil loaded and within 64 blocks in the same dimension. Replacing an anvil requires a fresh selection.

Using the center with the rod shows the current action. Pulling starts a short rune pulse. When the light fades after 24 ticks, the array is ready for another pull.

## Gleaning Circle

Bring loose experience orbs over the array and pull with the selected rod. Green sparks travel toward the center. Each pull deposits the nearest orb within the five-by-five square centered on the Rune of Resonance, from its base to one block above its top.

A merged orb goes into the bank in full. For example, a pair of three-point pickups needs room for six XP. If the nearest orb exceeds the available capacity or the anvil’s current transfer allowance, the whole orb stays on the floor for normal pickup. Moving out of range, losing access or pulling without a selected bank also leaves it alone.

## Whetstone Cross

1. Place one worn field drill, brush or archaeology hammer on the Rune of Resonance. Precision and Resonant tools work too.
2. Read the quote. Each point repairs up to four durability. One pull repairs up to 16 durability, so a tool missing 21 takes two pulls costing four XP and two XP.
3. Pull the chain with the selected rod. When the pulse fades, pull again or take the tool from the center with an empty hand.

The cross preserves the tool’s name, enchantments and tier. Only the selected anvil pays, even if the player carries enough points. An empty bank leaves the tool unchanged. You can retrieve a tool from the center after rearranging the array into a circle.

## Development checks

[WorkshopArrayTests](../../src/main/java/com/example/examplemod/WorkshopArrayTests.java) uses real server orbs, an expanded anvil and all six layouts. The test checks merged pickups, insufficient space, repeated activation, partial repairs, bank replacement at the same position and exact XP accounting. The server resolves the layout before activation and commits the effect on the pull. The remaining ticks control feedback only.
