# Placeable artifact playtest

Search Creative for **Ancient Geode**. Start with a **Sandstone Ancient Geode** or use `/give @s examplemod:excavation_specimen`. Place it at waist height with room to walk around it. You can reach everything from the sides or top.

| Physical shell | What to look for |
| --- | --- |
| Sandstone Ancient Geode | Pale brown stone with a small crystalline seam. Try the hammer across a broad face. |
| Hardened Ancient Geode | Dark stone plates with a narrow split. Lead an adult Cruncher alongside it. |
| Banded Ancient Geode | Layers of rust and ochre clay. The drill slows in the dense outer bands. |
| Spired Ancient Geode | Twin red peaks. Aim the drill along a pale seam between hard pillars. |
| Rippled Ancient Geode | Golden ridges. Sweep off the loose sand with a brush. |
| Mossy Ancient Geode | Green runners across the red clay. Brush the roots and bring a Rootsnout. |

[See all six in the Minecraft hotbar](visuals/sites/geodes.png). The first six slots follow the order above. The [client recording and screenshots](https://github.com/Stonewizzard/mod/actions/runs/49143316241) show each model in hand.

The dark obsidian **Ancient Geode** from an Ominous Vault is a separate block. A Cruncher opens it for an Archaeology Table artifact.

Use **right-click** directly on the specimen. The small outline marks one pixel. With the hammer it frames just the face you will strike. The colored patch previews the tool's reach.

| Tool | Try this |
|---|---|
| Magnifying Glass | Hold it over a face to see the turquoise projection. Right-click to check depth along that face, progress and condition. At 95% cleared the lens highlights remaining material in pink. |
| Archaeology Hammer | Use broad, shallow blows to remove outer stone. A red preview with a second outline means the blow will chip 4 points off condition. Try aiming at the top and side of a ledge. The same pixel can be safe from one direction if the impact misses nearby exposed sand or core. |
| Archaeology Drill | Bore a 3×3 channel up to ten pixels deep. Each column stops at sand, the core or a gap. Use it on tight edges when the hammer preview turns red. |
| Brush | Use the vanilla Brush on pale sand to uncover the core safely. You can also sweep nearby sand by targeting exposed crystal. |

**Move an unfinished specimen** by sneaking and right-clicking with both hands empty. Mining it in Survival also returns the saved sample. Replacing it preserves every cut, its condition and the original orientation.

Try the **Banded Ancient Geode** from Creative alongside an ordinary sample. Aim the drill at the center of a vertical face. It chips just the outer pixel of each dense clay column. The ordinary sample loses three layers there. Switch to a hammer for broad cuts through the rust and ochre bands. When the hammer preview turns bright red, use the drill to finish the edge safely. It bores at full depth through the softer stone inside. Brush the same pale sand around the core. Older Badlands samples with a Resonant Core keep it.

For the **Hardened Ancient Geode**, place it on the ground or on a one-block pedestal near an adult Cruncher. Give it room to stand three blocks from the center with a clear path for its jaws. It looks within eight blocks horizontally and two vertically. Watch from the side as it draws back and bites four times over two seconds. The last bite unlocks the specimen in place. Mob griefing must be enabled.

**On the original samples, collect the Resonant Core** after clearing all the stone and sand. Sneak and right-click with both hands empty or mine the display in Survival. Either gives one standard crafting component and ends the excavation. Leave it in place to keep it on display. Regular artifacts and existing Archaeology Table studies keep their current behavior.

## Pickaxe field finds

Place a **Banded**, **Spired**, **Rippled** or **Mossy Ancient Geode** from Creative. Each fresh placement rolls the find once. The same inventory entry can bury a left tip flat, upright or diagonally. Packing it and placing it again preserves its pose and modifier rolls. The Sandstone and Hardened Creative samples still demonstrate the original Resonant Core.

In Survival, loot generation seals the find. A desert pyramid chest has a 10% chance of an extra Sandstone or Banded Ancient Geode with an Uncommon left tip. Each chest rolls independently. The buried part and pose stay hidden when you collect the geode. A Survey Chart can also lead to a Badlands station.

The recovered part fits the left slot of the Reconstruction Table. It keeps its original modifier rolls and any hidden offers, name, condition, pose, native bronze finish and number of successful strokes. A worn physical tip can be restored even at zero quality. The ordinary table's salvage rules still apply to table studies.

## Feedback to look for

- Does the highlighted pixel stay under the crosshair at corners, along ledges and inside a drill hole?
- Can you tell when to put the hammer away without hitting the core first?
- Are the last grains easy to locate by circling the specimen with the lens?

## Implementation notes

`SpecimenVolume` defines the version 1 shape and tool footprints. Both preview and server use the same stroke calculation. A bit mask stores cuts in block-local coordinates with X changing fastest, then Y, then Z. Only cover can be removed. An optional `Crust` field selects the Badlands layout. `Pose` selects one of the three tip profiles. An absent pose uses the original core. Tip studies preserve an additional stroke counter and check the original seal before returning a component. Existing records without that field use the original sandstone shape. If the layout changes, preserve version 1 for existing samples or provide a migration.

`SpecimenShape` supplies the native picking and collision grid. `SpecimenRenderer` caches just the exposed faces for each immutable volume. The game server checks geometry, saving and real item interactions in `SpecimenTests`. The native client route places, excavates, moves and finishes a sample with real input, then checks core collection and Cruncher visits at both heights. Its screenshots and video are in the **Real Minecraft visual QA** workflow artifacts.
