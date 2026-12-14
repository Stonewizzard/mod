# Layered Ancient Geodes at three sizes

[Playtest only](https://github.com/Stonewizzard/mod/pull/120) · [Real Minecraft run](https://github.com/Stonewizzard/mod/actions/runs/49198148156) · [Build](https://github.com/Stonewizzard/mod/actions/runs/49198148088)

From left to right, the Massive geode has **Frostbound, Whispering and Salt over Basalt**. The Big geode has Starfall and Coral over Void. The ordinary-sized geode has Cinder over Frostbound. Each was placed from the Survival hotbar in a test world. [The feature draft](https://github.com/Stonewizzard/mod/pull/118) contains the layer system. This separate build also includes [the size prototype](https://github.com/Stonewizzard/mod/pull/106).

![Three placed specimens](../visuals/layered/specimen-sizes.png)

## Opening the first band

| Four vents | Drill preview |
| --- | --- |
| ![Intact Frostbound layer](../visuals/layered/specimen-layered-frost.png) | ![First vent targeted](../visuals/layered/specimen-layered-aim.png) |
| First cut, 70 cells | Four cuts, 252 cells |
| ![One vent drilled](../visuals/layered/specimen-layered-cut.png) | ![First Whispering note revealed](../visuals/layered/specimen-layered-whispering.png) |

Each stroke used the actual drill through a secondary block of the Massive specimen. Each preview matched the change in the saved volume. Condition stayed at 100%. Hammer the bright notes next, then brush the salt to reach the full Basalt puzzle.

## Integration notes

The recorded client used the gameplay from `e1f0c25` in #118 and the size integration from `26c528c` in #109. When combining those branches, apply the same height to the local voxel shape and the vertical section offset. Keep the original cut addresses below row 16. [SpecimenShape.java](../../src/main/java/com/example/examplemod/SpecimenShape.java) contains the combined picker and collision calculation. This branch routes the test client to the combined scene and should stay out of main.
