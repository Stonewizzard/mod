# Far Kingdoms · Nether flow proposal

[Phone screenshots](nether-flow.jpg) · [Review 41 and 43](https://github.com/Stonewizzard/mod/pull/198) · [Smaller offering lift](https://github.com/Stonewizzard/mod/pull/204)

**Pending player feedback.** This draft starts from the smaller offering lift in #204. It changes only the Nether lava animation. The gate, seal, fixture positions, End transfer, activation, 50-tick operation and permanent influence rules stay as they were.

The fall narrows at the lip and fills the recess under its entire footprint. A thin tongue spreads across the shelf. Two swells travel down the lava and flatten before contact with the part.

The first three frames are from one low-angle Minecraft clip. Follow the lava as it lands, reaches the head bridge and drains. The fourth is a separate close-up of the left tip. The lift on both parts is the smaller one from #204.

I prefer the way the front spreads across the red paving. The two swells are easy to follow from nearby. At standing height the straight edges can still make the lava look rigid. At its fullest it hides the point of the tip, which remains partly recessed even after the drain.

## Contact and timing

On #204 at tick 13 the first bed touched about 2% of the falling column's footprint. The stream was connected but almost all of it overhung the bed. In this trial the entire column lands together. Lava reaches the lower floor about half a tick later. The pour now uses up to 27 decorative boxes, compared with five. The added sections remain outside targeting and collision.

An isolated check compared 5,001 samples of the emitted geometry from each build. The gate crossing, well attachment and contact windows agreed at every sample. Consecutive sections shared a face, the fall cleared the gate and the lava contacted both the original center and a point on the smaller lift's tilted plane on ticks 28–47. The tail leaves the well after tick 36 and clears the seal by tick 48. The in-tree tests check the footprint, widening front, moving crests and contact window.

## Client checks

The disposable Minecraft 26.3 client ran NeoForge 26.3.0.77. The [#195 fixtures](https://github.com/Stonewizzard/mod/pull/195) supplied both parts, assisted aim and fixed low and standing-height cameras. Native Survival input loaded, previewed, confirmed and collected each part. The clock was held for setup, then released at 20 TPS. The software renderer submitted 12–18 moving poses per Nether take. The phone frames are crops from the recorded gameplay.

All eight takes passed across both realms, both parts and both views. Wrong-button confirmation and repeat attempts failed as intended. Every result retained the committed rolls and one permanent influence at zero XP. A separate observer confirmed that the End light still held until pickup.

```sh
ANCIENT_GAME_TESTS=workshop ./gradlew runGameTestServer
```
