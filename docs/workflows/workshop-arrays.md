# Rune of Resonance arrays

The Soul Willow collects loose XP. Spindle Hollow spends it on worn tools. Both arrays can use the same bank. The [Windwell, Lapis Mill and portable tools](runic-review.md) keep their existing controls.

## Build an array

Face the rune and valve toward you. Sneak-use an unfinished Rune of Resonance to cycle its building hints. Read each layer from above with the front edge at the bottom. Build from layer 0 up. Use Runestone at `#`, clear Runeglass at `g`, cyan at `a` and red at `r`. Place the Rune of Resonance at `@` and a Runic Valve at `P`. Keep `_` clear. Dots mark unused space.

Both plans need one valve on layer 1. When the frame forms, the valve becomes part of the lantern or the cocoon control. Dismantle the frame to reveal the original valve.

| Design | Runestone | Clear Runeglass | Cyan Runeglass | Red Runeglass |
| --- | ---: | ---: | ---: | ---: |
| 08A · Lanternheart | 56 | 3 | 6 | 0 |
| 09B · Spindle Hollow | 27 | 2 | 0 | 2 |

### 08A · Soul Willow

[Creative shortcut](../playtest/README.md) `/function ad:willow`. Look for the **gold-rimmed lantern** hanging at the front right of Lanternheart.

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

The bed sits just behind the open entrance of the 5 × 4 × 4 frame. Stand directly in front of the bed to load a tool. Look for the [cocoon with the blue button](workshop-details.md#09b--spindle-hollow) to your right. Leave air at `_` above the rune.

```text
Layer 0   Layer 1   Layer 2   Layer 3
..#..     .....     .....     .....
#####     ##r##     #####     .###.
g#@#g     .#_##     .#r##     .....
.....     ...P.     ...#.     .....
```

In a world with a previous 09B, let the station form with both former track blocks loaded. The Runestone and clear Runeglass on the old track return to ordinary blocks. You can mine both without breaking the station. Saved Silkweaver’s Loom and Broodstone builds keep their original form while their full frame is intact.

## Choose a bank

Touch an expanded Ancient Anvil with a Linking Rod. Keep the rod in your main hand. The rod chooses the bank for each use, so two players can use different anvils at the same array. Keep the anvil loaded and within 64 blocks in the same dimension. Replacing an anvil requires a fresh selection.

Using the rod on the center shows the current action. Soul Willow takes 24 ticks (1.2 seconds). Spindle Hollow takes 180 ticks (9 seconds). Wait for the spider to let go before opening the cocoon or starting another cycle.

## Soul Willow

Leave the center empty, bring loose experience orbs over the array and tap the **gold-rimmed lantern** with the linked rod. The tree draws light toward its roots. Each use deposits the nearest orb within the five-by-five square centered on the Rune of Resonance, from its base to one block above its top.

A merged orb goes into the bank in full. For example, a pair of three-point pickups needs room for six XP. If the nearest orb exceeds the available capacity or the anvil’s current transfer allowance, the whole orb stays on the floor for normal pickup. Moving out of range, losing access or using an unlinked rod also leaves it alone.

## Tool repair

1. Place one worn field drill, brush or archaeology hammer on the Rune of Resonance. Precision and Resonant tools work too.
2. Read the quote. Each point repairs up to four durability. Each use repairs up to 16 durability, so a tool missing 21 takes two uses costing four XP and two XP.
3. Tap the **right cocoon or its blue button** with the linked rod. The spider lifts the tool in its hooks and [passes the silk between its side claws](workshop-details.md#repair-in-motion). The tool spins inside a growing silk cocoon. The spider tucks the ends into the wrap and sets the bundle down.
4. Right-click the **center cocoon** to check remaining wear. To repair more, leave it wrapped and use the linked rod on the right cocoon again. **Hit the center cocoon once** to release the tool when you’re done. A bare hand works. Pick up the dropped item.

The station preserves the tool’s name, enchantments and tier. Only the selected anvil pays, even if the player carries enough points. An empty bank leaves the tool unchanged. You can retrieve a tool from the center after rearranging the array into a willow.

## Development checks

[WorkshopArrayTests](../../src/main/java/com/example/examplemod/WorkshopArrayTests.java) uses real server orbs, an expanded anvil, Soul Willow and Spindle Hollow. The test checks merged pickups, insufficient space, repeated activation, partial repairs, bank replacement at the same position and exact XP accounting. It interrupts a repair in each facing and reloads it with the tool raised. The server commits the repair and charges the bank once at activation. The test also checks a second repair while wrapped, restoration of a missing cocoon, repeated hits on the same shell and dismantling the workshop with a sealed tool.

Run `CLIENT_QA_SCOPE=spindle bash tools/client_qa/run.sh` on a 1280 × 720 X display for the focused Minecraft review. It records two normal-speed views, a repeat repair with a mouse click to open the shell and six slow-motion clips in `build/client-qa/captures`. Add `SPINDLE_QUICK=1` for a drill-only rehearsal. Use the [animation review](../../AGENTS.md#multiblock-animation-review) before presenting the results.
