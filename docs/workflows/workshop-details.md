# Six revised workshops

These are captures from the Minecraft client. Open a picture for its full 1280 × 720 view. The controls below apply to the [Creative Builder](../playtest/README.md) designs. The [construction plans](workshop-plans.md) still use the same materials, including the dial and valve inside the Influence Altar.

For the Archive, Forge, Bath and Altar, use both hands empty. **Tap to preview, then sneak and tap the same control to confirm.** The preview belongs to the player who requested it and expires after 15 seconds. Choosing a different operation cancels the previous preview.

## 04B · Cartographer’s Archive

See the [updated reading glass and Moonfall](workshop-optics.md) for the next revision.

The hanging map shows a river crossing and a trail to a red X. The smaller island chart lies beside a brass reading lens. Tap the lens to cycle the offers and locks. The lit mark along the edge shows the selection. Use the red stamp to press the seal.

| Wall map | Desk map and lens |
| --- | --- |
| ![The river map between the candle and quill](../visuals/workshop-details/atlas.webp) | ![Island chart, glass, selection marks and wax stamp](../visuals/workshop-details/lens.webp) |

[Full desk](../visuals/workshop-details/archive.webp) · [Lens under the cursor](../visuals/workshop-details/lens-hud.webp) · [Stamp close-up](../visuals/workshop-details/stamp.webp) · [Stamp under the cursor](../visuals/workshop-details/stamp-hud.webp) · [Watch the seal and map move](../visuals/workshop-details/4B.mp4?raw=1)

## 05A · Cinderstamp

The hanging grip and its projecting arm are gone. Use the two rows of studs to cycle the available transfers. Tap the illuminated center key to preview. With an empty donor intake, the key turns red for **random annulment**. Confirming removes one unlocked modifier permanently.

| Open work area | Center key under the cursor |
| --- | --- |
| ![Cinderstamp with the donor intake on the left](../visuals/workshop-details/cinderstamp.webp) | ![The lit key between the selector studs](../visuals/workshop-details/key-hud.webp) |

[Selector close-up](../visuals/workshop-details/key.webp) · [Earlier transfer](../visuals/workshop-details/cinderstamp.mp4?raw=1)

### Watch the press

[Upgrade](../visuals/cinderstamp-motion/upgrade.mp4?raw=1) · [Extraction](../visuals/cinderstamp-motion/extract.mp4?raw=1) · [Annulment](../visuals/cinderstamp-motion/annul.mp4?raw=1)

At normal speed, follow the donor from the left crucible down the stepped channel. A bead of hot metal lands on the flat workpiece. Both slide under the die. The first blow flattens the bead. The item advances a little farther for the second blow, then slides out and tips upright. The finishing sparks match the selected key, cyan for an upgrade and gold for extraction.

With the crucible empty, annulment skips the pour. A single strike throws a red chip back into the channel. A red key after a transfer means the intake is empty and annulment is available. Check the preview before confirming again.

| [First blow, oblique view at half speed](../visuals/cinderstamp-motion/oblique.mp4?raw=1) | [Second blow, side view at half speed](../visuals/cinderstamp-motion/side.mp4?raw=1) |
| --- | --- |
| ![First strike over the receiving item](../visuals/cinderstamp-motion/first.png) | ![Second strike from beside the anvil](../visuals/cinderstamp-motion/second.png) |

[Metal reaching the flat workpiece](../visuals/cinderstamp-motion/feed.png) · [Release after the second strike](../visuals/cinderstamp-motion/release.png)

### Animation review

The first blind viewer saw two strokes but spotted the charge passing in front of the workpiece. Moving the feed later lets the bead land before the work slides back. The next viewer followed the transfer and recognized the finishing gleam. The sparks briefly formed a solid row across the die, so they now leave the corners at staggered intervals.

The final viewer followed the donor down the channel, counted two hits and singled out the turquoise sparks and gleam on release. They distinguished the single red blow from both transfer cycles. The weakest cue is the exact effect on the stats. Two similar inputs can look like a repair, and the red key can initially look like a failure. The item keeps its artwork and the key keeps its warning. Use the preview to identify the modifier.

**Verdict** — Ready for player review. The oblique clip shows the whole transfer best. The first strike leaves the tip visible. The second covers the workpiece briefly, then clears it before the return. Neither angle showed a missed strike or clipping. From the close side view the hot metal looks like a string of beads, and a few sparks cross the rising item.

The 50-tick cycle uses the same pose for the press and the displayed stack. The transfer contacts occur at ticks 29 and 38, with the target flat on the bed both times. Annulment hits at tick 21. The Survival process test checks these poses every quarter tick. The in-game captures use native clicks for loading and collection. For a fixed camera, the integrated server runs preview and confirmation through the normal process. The driver checks an A-grade T6 to T3 upgrade, a two-to-one modifier annulment, and extraction back to two.

```sh
CLIENT_QA_SCOPE=cinderstamp xvfb-run -a -s '-screen 0 1280x720x24 +extension GLX +render -noreset' bash tools/client_qa/run.sh
ANCIENT_GAME_TESTS=workshop ./gradlew runGameTestServer
```

## 03A · Bluefall Weir

Water falls into the upper pool, then runs down the middle channel toward the bowl. The three steps beside the waterfall are packed ice. Place a component in the bowl and tap the small copper button on its right. The adjacent ice no longer triggers restoration.

| Channel and copper gate | Ice beside the falls |
| --- | --- |
| ![View down the water channel toward the bowl](../visuals/workshop-details/trough.webp) | ![Stepped ice beside the waterfall](../visuals/workshop-details/ice.webp) |

[Watch the current](../visuals/workshop-details/trough.mp4?raw=1) · [Check the stationary ice](../visuals/workshop-details/ice.mp4?raw=1) · [Full bath](../visuals/workshop-details/bluefall.webp) · [Button close-up](../visuals/workshop-details/basin.webp)

![The cursor on the existing copper button to the right of the bowl](../visuals/workshop-details/basin-hud.webp)

## 06A · Far Kingdoms

The gap between the two realms stays open above the offering. The two existing buttons in the base now handle both selection and confirmation. **Lower left applies Nether. Lower right applies End.** Sneak-using the other button cannot confirm the preview. Influence is permanent and rerolls unlocked modifiers.

![The Nether fortress, clear work surface and End city without the hanging latch or selector dial](../visuals/workshop-details/realms.webp)

| Nether | End |
| --- | --- |
| ![Cursor on the orange left button](../visuals/workshop-details/nether-hud.webp) | ![Cursor on the purple right button](../visuals/workshop-details/end-hud.webp) |

## 01A · Basalt Wyrm

The two straight chains lift the crucible from opposite sides. The open space beside the cup stays clear. Set the quench rate with the remaining lower copper loop on the right.

| Hoist clearance | Quench control |
| --- | --- |
| ![Cursor passing through the space to the right of the chains](../visuals/workshop-details/clearance-hud.webp) | ![Single lower copper handle on the right tower](../visuals/workshop-details/quench.webp) |

[Full foundry](../visuals/workshop-details/foundry.webp) · [Side view of the yoke](../visuals/workshop-details/yoke.webp) · [Watch the lift, pour and return](../visuals/workshop-details/foundry.mp4?raw=1)

## 09B · Spindle Hollow

Walk up to the bed and place a worn excavation tool. Use the linked rod on the right cocoon or its blue button. The hanging knot is gone. The existing blue light brightens during repair.

| Entrance and tool bed | Cocoon under the cursor |
| --- | --- |
| ![Open approach to the center of Spindle Hollow](../visuals/workshop-details/hollow.webp) | ![The cursor on the blue button in the cocoon](../visuals/workshop-details/spindle-hud.webp) |

[Cocoon close-up](../visuals/workshop-details/spindle.webp) · [Watch the repair pulse](../visuals/workshop-details/9B.mp4?raw=1) · [Link an XP bank](workshop-arrays.md#choose-a-bank)

[All operating instructions](workshop-controls.md) · [Previous review](workshop-fittings.md)
