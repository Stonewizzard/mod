# Survey Stand playtest

Search Creative for **Survey Stand** and **Banded Ancient Geode**. Place the stand, then use its top plate to place the specimen. Leave space to walk around it. In Survival, craft the stand with a row of three planks, copper ingot / iron ingot / copper ingot in the middle and three stone bricks along the bottom. You can also find Banded Ancient Geodes in desert pyramids and at Badlands stations.

1. With both hands empty, right-click a side. The copper paddle pivots and the brass pins lift across the face.
2. Read the horizontal row just above the specimen's midpoint. Each pin lines up with the column directly above it. Taller pins mean more consecutive layers of exposed dense clay. The tallest means three or more layers. The probe stops at gaps and the center of the specimen. A low turquoise tip means there is no exposed dense clay on that half of the specimen. Dark copper tips mean the probe is resting.
3. Drill the middle of the band. Each stroke drops three pins one step. The hammer removes a wider patch. Watch the hammer's own red warning near exposed sand.
4. Tap an adjacent side of the stand to read that face. Return to the first side and compare. Tap the active side again to fold the probe.

The probe reads neither the find nor its depth. An ordinary sandstone sample shows a flat row of turquoise tips, even over buried crystal. Hardened specimens need a Cruncher first. A complete or missing sample parks the pins. The stand keeps its selected side and latch position. It reads the next specimen placed on top if left engaged.

## Checks

- Server GameTest `examplemod:survey_stand` exercises every orientation, rejected actions, unchanged specimen data, cuts, folding and pickup.
- Native visual QA scope `survey-stand` places the stand and sample with real input. Compare `survey-parked`, `survey-full`, `survey-cut`, `survey-overview`, `survey-shade` (same cut under a workshop roof), `survey-east`, `survey-clear` and `survey-empty`. Inspect the hinge and staggered pins in the recorded session. The middle pin should step down three times as the drill clears 9, 18 and 27 pixels at full condition. The adjacent uncut face must still read three layers.
