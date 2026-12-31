# Operating the runic workshops

Stand at the front with both hands empty. Shift-right-click the unfinished rune to place one block from inventory or hold to keep building. A standing click shows a hint and switches layouts on the Runes of Transfer and Resonance. When the frame is complete the rune becomes the loading surface, the controls sparkle and a chime sounds. Use the actual blocks with your main hand. Keep the space above the center clear.

## Preview a cycle in Creative

Find the **Universal Test Component** beside the Workshop Builder in the Ancient Discoveries tab, or use `/give @s examplemod:universal_test_component`. Hold it in your main hand and right-click an empty workshop’s usual input or control. The machine plays once and clears its display. You keep the item. No materials, XP or linked anvil are needed, and there is no result to collect.

Use either rail on the Grafting Engine. At the Still, tap the far-right distiller to see distillation or the work surface to see infusion. At the Influence Altar, use the left button for Nether or the right for End. Stand on the temple summit as usual.

## Alloy Foundry

### Guardian layout

1. Right-click the guardian’s open mouth with a lava bucket. The tank holds up to **10 buckets**. Watch the lava rise behind the grille below the mouth or check the count in the action bar. Pour water into the right basin. Both pours return an empty bucket immediately in Survival. Use an empty bucket at the same opening to drain one bucket.
2. Place a reusable cast on the raised mould on the right. Craft one with seven bricks and a centre ingredient. Use the pattern `B B / BMB / BBB` with bricks at B and an iron ingot, iron block or copper ingot at M for the Ingot, Block or Connector Cast respectively.
3. Right-click the centre crucible once per item, in any order. Feed any required lava additive into the mouth and water additive into the right basin. Current recipes use neither. An empty hand takes materials back before starting.
4. **Sneak-right-click the crucible with an empty hand** to start. Melting takes five seconds and quenching takes four. An obstruction or missing frame pauses the batch until repaired.
5. Right-click the right-hand mould empty-handed to take the result. Each completed batch uses one bucket of lava and one bucket of water. The cast stays in place. Refill the water for each batch. Another empty-hand click removes the cast. Before a batch, use an empty hand on the mouth or water basin to retrieve its additive.

| Cast | Crucible ingredients | Result |
| --- | --- | --- |
| Connector | 1 Ancient Ingot and 1 copper ingot | 1 Artificial Tool Connector |
| Ingot | 1 Ancient Scrap or Ancient Debris, 1 gold ingot and 2 iron ingots | 4 Ancient Ingots |
| Ingot | 1 unopened archaeology artifact | 1 Ancient Scrap |
| Block | 12 Ancient Crystals and 1 diamond block | 1 Block of Ancient Crystal |

The foundry supports all three Ruined Ancient Forge recipes. The original forge still works independently.

To extend the foundry, add a row to `FoundryRecipe.ALL` with a cast, up to three distinct crucible ingredients and counts, one optional item per bath, and an output item and count. Use disjoint ingredient predicates within each recipe. The same list controls loading, starting and finishing.

[Build this layout](workshop-plans.md#guardian-layout)

## Scaling Still

At the [Moonfall still](workshop-plans.md#iron-press-layout), the donor goes into the distiller on the far right. Each glowing amethyst on the front of the crescent represents one measure of Runic Distillate. Tap the crescent for an exact count. The three moon phases on the [back of the pool](../visuals/moonfall-lights/back.webp) are decorative.

| [Three measures](../visuals/moonfall-lights/three.webp) | [Twelve measures](../visuals/moonfall-lights/charged.webp) |
| --- | --- |
| ![Three amethysts lit above the pool](../visuals/moonfall-lights/front.webp) | ![Full crescent at midnight](../visuals/moonfall-lights/night.webp) |

Upper sockets in daylight · [Empty](../visuals/moonfall-lights/empty.webp) · [Full](../visuals/moonfall-lights/full.webp)

**Distill a donor.** Put one recovered piece in the distiller. The piece must be uncorrupted, have at least one known modifier and have no locks or hidden rolls. With both hands empty, tap the distiller to check the yield. Tap it again standing to retrieve the donor intact. **Sneak and tap to destroy the whole donor.** After four seconds the next sockets light up. The tank holds twelve measures. It refuses a batch that would overflow.

**Raise one growth grade.** Put a recovered component in the reflecting pool under the crescent. With both hands empty, turn the dial on the left to choose a revealed, unlocked modifier. Tap the small hanging star on the right to preview. Sneak and tap the star again to infuse the piece. Wait three seconds, then lift the piece with an empty hand. The selected letter advances one step along F → D → C → B → A → S. The raw roll and strength tier stay unchanged.

| Best grade on the donor | Measures produced | Current grade on the target | Measures spent |
| --- | ---: | --- | ---: |
| F or D | 1 | F or D | 1 |
| C or B | 2 | C or B | 2 |
| A or S | 3 | A | 3 |

For example, a donor with D and S yields three measures. That pays for one A → S improvement. S is the maximum.

## Other component workshops

Place a recovered component on the central work surface. Use the [controls shown in Minecraft](workshop-details.md). With both hands empty, **tap the control while standing to preview, then sneak and tap the same control to confirm**. Only the player who saw the preview can confirm it. Changing a piece or selection cancels the preview. It also expires after 15 seconds. Wait for the chime and lift the piece with an empty hand.

| Workshop | What to try |
| --- | --- |
| Restoration Bath | Place the piece in the lower bowl. Use the **copper button to the right of the bowl** to preview and confirm. Each cycle restores 10 quality points, up to 120%. |
| Unveiling Table | Tap the reading lens beside the desk map to pick a saved ancient offer or permanently lock a revealed modifier. Each component can have one lock. Preview and confirm with the red wax stamp. The candle on the ledgers is decorative. |
| Transfer Forge with donor | Put a revealed, unlocked donor in the intake. Tap the outer studs to choose a stronger shared tier. Preview and confirm at the lit center key. The upgrade keeps the receiving roll’s grade and destroys the donor. Retrieve the donor with an empty hand before confirming to cancel. |
| [Grafting Engine](workshop-plans.md#grafting-engine) | Put a revealed, unlocked donor on the left rails and a part with a compatible vacancy on the right. With both hands empty, tap the left key to cycle rolls. Tap the right key to preview, then sneak-use it within 15 seconds to confirm. The donor is consumed after 2.5 seconds. The selected modifier keeps its grade at the receiving part’s quality. Take the result from the right rails. |
| Transfer Forge without donor | **Random annulment.** The center key turns red. Confirming will permanently remove one unlocked roll, potentially including a hidden ancient choice. |
| Influence Altar | Tap the lower left button for Nether or the lower right for End. Sneak-use the same button to confirm. This permanently sets the influence and rerolls unlocked modifiers. |

## Sculk Temple

**Placing a valid component immediately starts permanent corruption.** The temple charges 100 XP points in Survival. There is no second click or cancellation. The result can improve the piece, weaken it or leave its stats unchanged. Corruption ends further component work in all three cases.

1. [Build the five terraces](workshop-plans.md#sculk-temple). Climb the front staircase and stand on the top landing. Tap the cyan sensor on your right to read the warning safely.
2. Use one recovered, uncorrupted component on the central tool bed. If you lack the XP, the piece stays in your hand. Otherwise, the temple takes it and the sculk spreads over it.
3. Stay on the summit. After the chime, use an empty hand on the bed to take the piece. The animation lasts 50 ticks, about 2½ seconds.

An unconfirmed offering saved in an earlier build can still be lifted safely with an empty hand. The retired Sculk Chamber keeps its own two-step controls.

## Runic arrays

Use a Linking Rod on an expanded Ancient Anvil first. Keep the anvil loaded within 64 blocks. Hold the linked rod in your main hand and use it on the front-right control. See the [two plans](workshop-arrays.md) for each arrangement around the Rune of Resonance. Keep only one pattern complete at a time.

- **Soul Willow** · Leave the center empty. Tap the **gold-rimmed lantern** with the linked rod to bank the nearest eligible XP orb over the array.
- **Spindle Hollow** · Place a worn excavation drill, hammer or brush on the center. Tap the **right cocoon or its blue button** with the linked rod. Each use restores up to 16 durability at one banked XP point per four durability, rounded up. Take the tool with an empty hand.

See [the earlier single-block trials](workshop-review.md) for the existing Strength Vise and Casting Bench.
