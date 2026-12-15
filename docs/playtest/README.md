# Creative workshop shortcuts

## Place with the Workshop Builder

Find **Workshop Builder** in Creative. Start with the **Alloy Foundry** or sneak-use once for the **Scaling Still**. Sneak-use cycles through nine workshops. For 02, 03, 04, 06 and 08, **right-click in air** to choose design A, B or C. The item name shows your selection.

01A Basalt Wyrm, 05A Cinderstamp, [07B First Scream](../workflows/workshop-plans.md#sculk-temple) and [09B Spindle Hollow](../workflows/workshop-arrays.md) each have one current design.

Right-click clear ground at the center of the front edge. The workshop extends away from you and forms with the controls facing you. Reuse the same block for another workshop. No commands or data pack required.

[Compare the current designs in Minecraft](../workflows/workshop-review-4.md)

## Spawn a whole yard with commands

Use the optional [**workshops.zip**](workshops.zip) with the matching version of Ancient Discoveries. It places all nine construction plans using ordinary mod blocks. Look between the two rows of workshops for the temple. Use the Workshop Builder to see all three styles on frames that share a plan. The machines stay in your save if you remove the pack.

1. Copy the unopened ZIP into the test world's `datapacks` folder. From the world list, use **Edit → Open World Folder**. For a new world, add the ZIP under **Data Packs** during creation.
2. Open the world with cheats enabled and enter Creative mode. Run `/reload` if the world was already running.
3. Stand on a flat floor and face north. Run `/function ad:all` for the full workshop yard. Stand still for a second, then use `/function ad:check` to verify formation from the same spot.
4. Follow the [workshop controls](../workflows/workshop-controls.md) and [array instructions](../workflows/workshop-arrays.md) to load and operate each station.

Each command always builds north of your feet, with the controls facing south. Leave room for the full yard from 14 blocks west to 14 east, 3 to 30 blocks north and eight blocks tall. The pack checks every layout's space before placing the first block. Move to a clear spot if grass, snow, water or an existing build obstructs it. Use a test world because the machines are permanent, start empty and can drop their construction materials when mined.

## Layout sizes and individual pack commands

| Command | Layout | Width × depth × height |
| --- | --- | --- |
| `/function ad:foundry` | Alloy Foundry | 11 × 5 × 5 |
| `/function ad:still` | Scaling Still | 9 × 3 × 6 |
| `/function ad:bath` | Restoration Bath | 5 × 5 × 5 |
| `/function ad:unveil` | Unveiling Table | 5 × 2 × 4 |
| `/function ad:transfer` | Transfer Forge | 7 × 4 × 5 |
| `/function ad:influence` | Influence Altar | 5 × 3 × 4 |
| `/function ad:temple` | Sculk Temple | 13 × 13 × 8 |
| `/function ad:willow` | Soul Willow | 7 × 5 × 5 |
| `/function ad:spindle` | Spindle Hollow | 5 × 4 × 4 |

The older shortcut `/function ad:cross` also places Spindle Hollow. The pack places the first available style of each workshop. At the temple, **placing a component immediately corrupts it**. The 100 XP point cost applies in Survival.

After editing layouts, regenerate the pack with `python3 tools/workshop_pack.py`. The client test installs the ZIP in a disposable world, obstructs the last frame and checks that the first rune is absent. It then removes the obstruction and checks all nine formed runes, including the temple summit.
