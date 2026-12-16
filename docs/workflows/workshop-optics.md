# Moonfall and the Archive lens

These [in-game views](https://github.com/Stonewizzard/mod/actions/runs/49723411255) show the [workshop changes in #133](https://github.com/Stonewizzard/mod/pull/133). Use the [Workshop Builder or the Creative yard](../playtest/README.md) to try the machines.

## 02C · Moonfall

![Scaling Still with the crescent on the left and the angled telescope on the right](../visuals/workshop-optics/side.webp)

Place the donor on the crystal surface under the telescope. The crescent has twelve sockets. Each lights up for one measure of Runic Distillate. Put the target in the reflecting pool, choose a modifier on the left and use the small hanging star at the right of the pool to [preview and confirm](workshop-controls.md#scaling-still).

| Crescent and crystal | Donor tray and telescope |
| --- | --- |
| ![Amethyst edging and the suspended crystal](../visuals/workshop-optics/crescent.webp) | ![Side view of the optical tube and open fork](../visuals/workshop-optics/telescope.webp) |

[Front view](../visuals/workshop-optics/moonfall.webp) · [Raised view](../visuals/workshop-optics/raised.webp) · [Distilling a donor in Minecraft](../visuals/workshop-optics/moonfall.mp4?raw=1)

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
