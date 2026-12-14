# Creative workshop shortcuts

## Place with the Workshop Builder

Find **Workshop Builder** in Creative. Start with **Guardian Foundry** or sneak-right-click once for **Iron Press Still**. Keep cycling to reach any of the eleven layouts below. Right-click in the air to check the name and dimensions.

Right-click clear ground at the center of the front edge. The workshop extends away from you and forms with the controls facing you. Reuse the same block for another workshop. No commands or data pack required.

[See the Guardian Foundry and Iron Press Still placed in Minecraft](workshop-builder.png) · [Client run](https://github.com/Stonewizzard/mod/actions/runs/49209031849)

## Spawn a whole yard with commands

Use the optional [**workshops.zip**](https://raw.githubusercontent.com/Stonewizzard/mod/8980bda3f155864090023ae1c44f11d4d9b9271c/docs/playtest/workshops.zip) with Ancient Discoveries for Minecraft 26.3, starting with the [combined build](https://github.com/Stonewizzard/mod/pull/121). It uses ordinary mod blocks. The machines stay in your save if you remove the pack.

1. Copy the unopened ZIP into the test world's `datapacks` folder. From the world list, use **Edit → Open World Folder**. For a new world, add the ZIP under **Data Packs** during creation.
2. Open the world with cheats enabled and enter Creative mode. Run `/reload` if the world was already running.
3. Stand on a flat floor and face north. Run `/function ad:all` for the full workshop yard. Stand still for a second, then use `/function ad:check` to verify formation from the same spot.
4. Follow the [workshop controls](../workflows/workshop-controls.md) and [array instructions](../workflows/workshop-arrays.md) to load and operate each station.

Each command always builds north of your feet, with the controls facing south. Leave room for the full yard from 14 blocks west to 14 east, 3 to 29 blocks north and six blocks tall. The pack checks every layout's space before placing the first block. Move to a clear spot if grass, snow, water or an existing build obstructs it. Use a test world because the machines are permanent, start empty and can drop their construction materials when mined.

![The two alternate layouts at the front of the test yard in Minecraft](workshop-pack-gallery.png)

[Formation check](workshop-pack-check.png) · [Minecraft client run](https://github.com/Stonewizzard/mod/actions/runs/49201462139)

## Layout sizes and individual pack commands

| Command | Layout | Width × depth × height |
| --- | --- | --- |
| `/function ad:guardian` | Guardian Alloy Foundry | 11 × 5 × 5 |
| `/function ad:press` | Iron Press Scaling Still | 9 × 3 × 6 |
| `/function ad:foundry` | Original Alloy Foundry | 13 × 3 × 3 |
| `/function ad:still` | Original Scaling Still | 7 × 3 × 6 |
| `/function ad:bath` | Restoration Bath | 5 × 5 × 3 |
| `/function ad:unveil` | Unveiling Table | 5 × 3 × 4 |
| `/function ad:transfer` | Transfer Forge | 7 × 3 × 3 |
| `/function ad:influence` | Influence Altar | 5 × 3 × 4 |
| `/function ad:sculk` | Sculk Chamber | 5 × 3 × 4 |
| `/function ad:circle` | Gleaning Circle | 5 × 5 × 3 |
| `/function ad:cross` | Whetstone Cross | 5 × 5 × 3 |

After editing layouts, regenerate the pack with `python3 tools/workshop_pack.py`. The client test installs the ZIP in a disposable world, obstructs the last frame and checks that the first rune is absent. It then removes the obstruction and checks all eleven formed runes.
