# Placeable artifact playtest

Use Creative search for **Excavation Prototype** in Ancient Discoveries. For the ordinary sample, you can also run `/give @s examplemod:excavation_specimen`. Put it on a single block at waist height with room to walk around it. There is no need to get underneath.

Use **right-click** directly on the specimen. The small outline marks one pixel. The colored patch previews the tool's reach.

| Tool | Try this |
|---|---|
| Magnifying Glass | Hold it over a face to see the turquoise projection. Right-click to check depth along that face, progress and condition. At 95% cleared the lens highlights remaining material in pink. |
| Archaeology Hammer | Take broad, shallow bites out of brown stone. The hammer stops at the pale sand. A direct strike on sand shows a red preview and chips 4 points off condition. |
| Archaeology Drill | Cut a one-pixel-wide channel up to four pixels deep. Aim down the hole to go deeper. The drill stops at sand. |
| Brush | Use the vanilla Brush on pale sand to uncover the core safely. You can also sweep nearby sand by targeting exposed crystal. |

**Move it** by sneaking and right-clicking with both hands empty. Mining it in Survival also returns the saved sample. In Creative, use the sneak shortcut to keep progress. Replacing the sample preserves the original world orientation.

For the optional **Hardened Artifact**, hold the sample and right-click an idle adult Cruncher once before excavating. If it is already placed, pick it up first. The animal cracks the crust on the same sample.

The goal is to uncover a turquoise Resonant Core in its setting. It stays on display. This single 16×16×16 layout has no loot, claim action or progression rewards. Regular artifacts and existing Archaeology Table studies keep their current behavior.

## Feedback to look for

- Does the highlighted pixel stay under the crosshair at corners, along ledges and inside a drill hole?
- Can you tell when to put the hammer away without hitting the core first?
- Are the last grains easy to locate by circling the specimen with the lens?

## Implementation notes

`SpecimenVolume` defines the version 1 shape and tool footprints. Both preview and server use the same stroke calculation. A bit mask stores cuts in block-local coordinates with X changing fastest, then Y, then Z. Only cover can be removed. If the layout changes, preserve version 1 for existing samples or provide a migration.

`SpecimenShape` supplies the native picking and collision grid. `SpecimenRenderer` caches just the exposed faces for each immutable volume. The game server checks geometry, saving and real item interactions in `SpecimenTests`. The native client route places, excavates, moves and finishes a sample with real input. Its screenshots and video are in the **Real Minecraft visual QA** workflow artifacts.
