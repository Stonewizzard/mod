# Moonfall and the Archive lens

These [in-game views](https://github.com/Stonewizzard/mod/actions/runs/49723411255) show the [workshop changes in #133](https://github.com/Stonewizzard/mod/pull/133). Use the [Workshop Builder or the Creative yard](../playtest/README.md) to try the machines.

## 02C · Moonfall

![Scaling Still with the crescent on the left and the angled telescope on the right](../visuals/workshop-optics/side.webp)

Place the donor on the crystal surface under the telescope. The crescent has twelve sockets. Each lights up for one measure of Runic Distillate. Put the target in the reflecting pool, choose a modifier on the left and use the small hanging star at the right of the pool to [preview and confirm](workshop-controls.md#scaling-still).

| Crescent and crystal | Donor tray and telescope |
| --- | --- |
| ![Amethyst edging and the suspended crystal](../visuals/workshop-optics/crescent.webp) | ![Side view of the optical tube and open fork](../visuals/workshop-optics/telescope.webp) |

[Front view](../visuals/workshop-optics/moonfall.webp) · [Raised view](../visuals/workshop-optics/raised.webp) · [Earlier distillation](../visuals/workshop-optics/moonfall.mp4?raw=1)

### Moonfall in motion

Start with both daytime clips at normal speed. Follow the donor on the right, then watch the same three lights return to the item over the pool.

| Minecraft recording | Distillation | Infusion |
| --- | --- | --- |
| Playing distance · 20 ticks/s | [Charge three sockets](../visuals/moonfall-motion/distill.mp4?raw=1) | [Spend three measures](../visuals/moonfall-motion/infuse.mp4?raw=1) |
| Oblique view · 10 ticks/s | [Along the telescope](../visuals/moonfall-motion/telescope.mp4?raw=1) | [Through the pendant](../visuals/moonfall-motion/pendant.mp4?raw=1) |
| Contact · 10 ticks/s | [Donor and intake](../visuals/moonfall-motion/donor.mp4?raw=1) | [Three impacts and the final glint](../visuals/moonfall-motion/basin.mp4?raw=1) |
| [Night](../visuals/moonfall-motion/night.png) · 20 ticks/s | [Nine measures to twelve](../visuals/moonfall-motion/fill.mp4?raw=1) | [Twelve measures to nine](../visuals/moonfall-motion/drain.mp4?raw=1) |

| A charge crosses the crescent | The item glints after the last drop |
| --- | --- |
| ![Three lights travelling from the telescope along the crescent](../visuals/moonfall-motion/charge.png) | ![The item glints above the reflecting pool as the splash clears](../visuals/moonfall-motion/finish.png) |

The [donor rises into the lens](../visuals/moonfall-motion/lens.png). The crank tips the telescope five degrees toward the lower horn. Each measure leaves the donor as it shrinks into the lens. The prism windows flash in sequence, and the lower crystal redirects a star through the pendant. A socket lights on arrival. For three measures the arrivals are at ticks 58, 67 and 76 of 80.

Infusion empties the most recently lit sockets first. The pendant lowers and sheds one drop per measure. The receiving item slides forward to clear the lip, dips on contact and settles back over the pool. In the three-measure cycle, drops land at ticks 35, 42 and 49 of 60. Only the displayed item glints during the finish.

#### Independent review

Each reviewer saw the two normal-speed recordings without an explanation before inspecting the closer views.

1. The sockets clearly filled and emptied in the first take. The handoff at the telescope was hard to follow, and the drops appeared to graze the tool. The next pass lit the two prism windows, gave the stars four points and brought the item under the drops for two ticks of visible contact.
2. The second viewer followed both directions and saw three separate hits. The item looked unchanged after the last splash. The final pass tapered the drops, moved the finishing sparks apart and put a brief glint directly on the item.
3. **Both cycles passed.** The final viewer followed the charges around the moon, confirmed contact at the intake and basin and saw the upper three sockets fill and drain at night. The weakest cue is the short glint at playing distance. It clears when the item becomes available. The grade is easiest to verify after collection.

#### Reproduce the check

Use the [client QA environment](../../.github/workflows/client-visual-qa.yml) with JDK 25.

```sh
CLIENT_QA_SCOPE=moonfall xvfb-run -a -s '-screen 0 1280x720x24 +extension GLX +render -noreset' bash tools/client_qa/run.sh
```

The driver loads and collects at the real ports. With the camera in place, the integrated server runs the usual preview and confirmation. The clips follow the server clock throughout. The driver verifies that the donor disappears, the balance changes once and the selected modifier on the collected item goes from A to S. For player input checks including the selector and hanging control, use `CLIENT_QA_SCOPE=workshops`.

[WorkshopProcessTests](../../src/main/java/com/example/examplemod/WorkshopProcessTests.java) covers all 66 valid transitions for one to three measures in either direction. [MoonfallMotion](../../src/main/java/com/example/examplemod/MoonfallMotion.java) uses the starting balance and the actual yield or cost. Only [WorkshopProcess](../../src/main/java/com/example/examplemod/WorkshopProcess.java) changes the stored balance or either item.

## 04B · Cartographer’s Archive

![The reading glass, jade grip and adjacent chart from above](../visuals/workshop-optics/overhead.webp)

Tap the glass to cycle the offers and locks. The mark along the front of the desk tracks the selection. The red stamp still previews and confirms it.

[Full desk](../visuals/workshop-optics/archive.webp) · [Angled view](../visuals/workshop-optics/lens.webp) · [Cursor on the glass](../visuals/workshop-optics/selector.webp)

## Workshop visibility

Minecraft draws a formed workshop through its rune. The old renderer stopped drawing the whole machine 64 blocks from the rune even while its chunks remained visible. All nine workshops still passed the formation check. Moving closer brought them back without rebuilding anything.

The renderer now follows the effective client and server render distance. It allows ten extra blocks for the farthest corner of a workshop and keeps the original minimum of 64 blocks. The normal checks for visible sections and the camera's field of view still apply. Chunk loading, simulation distance and workshop logic are unchanged.

These two superflat worlds use ten chunks of render distance and matching spectator positions relative to the yard. The front machines are about 79 blocks from the camera in the far view. Zoom in on the white crescent just right of center.

| Camera | [Original renderer](https://github.com/Stonewizzard/mod/actions/runs/49724011644) | [Distance fix](https://github.com/Stonewizzard/mod/actions/runs/49724719834) |
| --- | --- | --- |
| Middle | ![Back row disappears](../visuals/workshop-optics/middle-before.webp) | ![Back row visible](../visuals/workshop-optics/middle-after.webp) |
| Far | ![Only shadows and water remain](../visuals/workshop-optics/far-before.webp) | ![Workshop yard visible](../visuals/workshop-optics/far-after.webp) |
