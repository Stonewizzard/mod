# Placeable artifact playtest

Use Creative search for **Excavation Prototype** in Ancient Discoveries. For the ordinary sample, you can also run `/give @s examplemod:excavation_specimen`. Put it on a single block at waist height with room to walk around it. There is no need to get underneath.

Use **right-click** directly on the specimen. The small outline marks one pixel. With the hammer it frames just the face you will strike. The colored patch previews the tool's reach.

| Tool | Try this |
|---|---|
| Magnifying Glass | Hold it over a face to see the turquoise projection. Right-click to check depth along that face, progress and condition. At 95% cleared the lens highlights remaining material in pink. |
| Archaeology Hammer | Use broad, shallow blows to remove outer stone. A red preview with a second outline means the blow will chip 4 points off condition. Try aiming at the top and side of a ledge. The same pixel can be safe from one direction if the impact misses nearby exposed sand or core. |
| Archaeology Drill | Bore a 3×3 channel up to ten pixels deep. Each column stops at sand, the core or a gap. Use it on tight edges when the hammer preview turns red. |
| Brush | Use the vanilla Brush on pale sand to uncover the core safely. You can also sweep nearby sand by targeting exposed crystal. |

**Move an unfinished specimen** by sneaking and right-clicking with both hands empty. Mining it in Survival also returns the saved sample. Replacing it preserves every cut, its condition and the original orientation.

Try the **Badlands Artifact** from Creative alongside an ordinary sample. Aim the drill at the center of a vertical face. It chips just the outer pixel of each dense clay column. The ordinary sample loses three layers there. Switch to a hammer for broad cuts through the rust and ochre bands. When the hammer preview turns bright red, use the drill to finish the edge safely. It bores at full depth through the softer stone inside. Brush the same pale sand around the core. The thicker shell adds 300 removable pixels. This Badlands sample still contains a Resonant Core.

For the optional **Hardened Artifact**, place it on the ground or on a one-block pedestal near an adult Cruncher. Give it room to stand three blocks from the center with a clear path for its jaws. It looks within eight blocks horizontally and two vertically. Watch from the side as it draws back and bites four times over two seconds. The last bite unlocks the specimen in place. As with geodes, mob griefing must be enabled.

**On the original samples, collect the Resonant Core** after clearing all the stone and sand. Sneak and right-click with both hands empty or mine the display in Survival. Either gives one standard crafting component and ends the excavation. Leave it in place to keep it on display. Regular artifacts and existing Archaeology Table studies keep their current behavior.

## Pickaxe field finds

Search Creative for **Pickaxe Find**. Try the flat, upright and diagonal left tips in both compact sandstone and broad banded clay. Start from above on the flat tip and compare the side profiles on the others. Take a sample home halfway through. After the last grain, crouch and use with empty hands, or mine the display in Survival.

In this trial a desert pyramid chest has a 10% chance of an additional **Sealed Field Study**. The grade of the artifact is Uncommon. Each chest rolls independently. The buried find is always a left tip for now. Table artifacts, Sniffer digs, geodes and the contents of existing studies are unchanged.

The recovered part fits the left slot of the Reconstruction Table. It keeps its original modifier rolls and any hidden offers, name, condition, pose, native bronze finish and number of successful strokes. A worn physical tip can be restored even at zero quality. The ordinary table's salvage rules still apply to table studies.

## Feedback to look for

- Does the highlighted pixel stay under the crosshair at corners, along ledges and inside a drill hole?
- Can you tell when to put the hammer away without hitting the core first?
- Are the last grains easy to locate by circling the specimen with the lens?

## Implementation notes

`SpecimenVolume` defines the version 1 shape and tool footprints. Both preview and server use the same stroke calculation. A bit mask stores cuts in block-local coordinates with X changing fastest, then Y, then Z. Only cover can be removed. An optional `Crust` field selects the Badlands layout. `Pose` selects one of the three tip profiles. An absent pose uses the original core. Tip studies preserve an additional stroke counter and check the original seal before returning a component. Existing records without that field use the original sandstone shape. If the layout changes, preserve version 1 for existing samples or provide a migration.

`SpecimenShape` supplies the native picking and collision grid. `SpecimenRenderer` caches just the exposed faces for each immutable volume. The game server checks geometry, saving and real item interactions in `SpecimenTests`. The native client route places, excavates, moves and finishes a sample with real input, then checks core collection and Cruncher visits at both heights. Its screenshots and video are in the **Real Minecraft visual QA** workflow artifacts.
