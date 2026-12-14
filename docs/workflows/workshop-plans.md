# Building the runic workshops

[In-game gallery](#minecraft-gallery) · [Operating instructions](workshop-controls.md) · [Gleaning Circle and Whetstone Cross](workshop-arrays.md)

Place the central rune facing you. Use it to see the next missing block and its coordinates. Face the same way to place all fittings, including the sideways sluices. Sneak while placing a block against a control. The frame forms automatically when complete. The Runestone and Runeglass turn into a machine with a lit central glyph. Watch for white sparks and listen for a chime. Breaking the frame returns the remaining blocks to their original form. If an apparently correct block is flagged, check its orientation.

Each drawing shows one layer from above. **Start at layer 0 with the front edge at the bottom**. Leave a walkway in front for operating the controls. Remove temporary supports before the final test. The patterns rotate with the rune.

| Mark | Block |
| --- | --- |
| `@` | Central rune and work surface |
| `#` | Runestone |
| `g` `r` `b` | Clear, red, blue Runeglass |
| `a` `t` `v` | Cyan, tinted, purple Runeglass |
| `H` `C` `O` | Runic Intake for heat, coolant or a donor |
| `L` `R` `P` | Runic Valve for heat, quenching or a pressure pull |
| `D` `=` | Runic Dial and horizontal Runic Sluice |
| `w` `s` | Water source and sculk block |
| `_` `.` | Required air and unused space |

If a frame breaks, rebuild the missing section to resume the batch. Mining the central rune returns the physical contents separately. The Rune of Distillation carries the stored measures when mined. The distiller and transfer forge consume their donors when a pour finishes. For instant treatments, the confirmation commits the change before the animation ends.

## Alloy Foundry

### Guardian layout

Use the **Rune of Melting**. Leave an **11 × 5 footprint, five blocks tall**, with room to walk in front. The rune is the middle block of the second row from the front. Stand at the front and face the back wall when placing the rune, intakes, valves and sluices.

Gather 122 Runestone, five Runic Sluices, two Runic Intakes, two Runic Valves, three clear Runeglass, three red Runeglass, one blue Runeglass and one Rune of Melting. Put the five sluices end to end, parallel to the front. The underscores reserve the travel path for the hoist. Remove temporary supports from those spaces.

```text
Layer 0        Layer 1        Layer 2
#####......    .####......    .####......
#####..###.    .####..###.    .####....#.
###########    .####__####    .#rr#___###
#H###@#####    .L__ggg#b##    .r##____###
.._#####C##    .._____##R.    ..______###

Layer 3        Layer 4
.####......    .###.......
.####....#.    .###.......
.####____#.    .####......
.####___##_    .##=====###
.________#_    .________..
```

[Feed the guardian and collect the casting](workshop-controls.md#guardian-layout)

## Scaling Still

### Iron Press layout

Use the **Rune of Distillation**. Allow **9 × 3 blocks, six blocks tall**. Leave room to walk along the front. Place the rune in the middle row, third block from the left. Place the four sluices end to end across the upper channel. Keep the five spaces marked `_` clear for the hood and side wheel.

Gather 105 Runestone, nine clear Runeglass, two red Runeglass, four Runic Sluices, one Runic Intake, one Runic Dial, one Runic Valve and the Rune of Distillation. Stand at the bottom edge of each diagram, facing the back wall.

```text
Layer 0     Layer 1     Layer 2
########.   ########.   ##g###_#.
##@#####.   #####rr#.   ##g###g#.
########.   .D#P.#O#.   ##g#.#_#_

Layer 3     Layer 4     Layer 5
##g###_#.   #########   #####....
##g###g#.   ##g====##   #####....
##g#.###_   ####.###.   .........
```

[Operate the iron press](workshop-controls.md#scaling-still)

## Restoration Bath

Use the **Rune of Cleansing**. Gather 29 × `#`, 1 × `P`, 2 × `a`, 3 × `b`, 6 × `g`, 3 × `w`.
Build all four basin walls before adding the water.

```text
Layer 0  Layer 1  Layer 2
#####    #####    .aga.
#bbb#    #www#    .....
#####    #ggg#    .....
##@##    #g_g#    ...#.
.....    ...P.    ...#.
```

## Unveiling Table

Use the **Rune of Unveiling**. Gather 16 × `#`, 1 × `D`, 1 × `P`, 4 × `g`, 1 × `v`.

```text
Layer 0  Layer 1  Layer 2
.###.    .#g#.    .#v#.
##@##    .D_#.    .g.g.
.....    ...P.    ...#.

Layer 3
.###.
..g..
.....
```

## Transfer Forge

Use the **Rune of Transfer**. Gather 22 × `#`, 2 × `=`, 1 × `D`, 1 × `O`, 1 × `P`, 2 × `r`.

```text
Layer 0   Layer 1   Layer 2
#######   #r#.###   .r..###
###.@##   .O==_D.   ._...#.
.......   .....P.   .....#.
```

## Influence Altar

Use the **Rune of Influence**. Gather 22 × `#`, 1 × `D`, 1 × `P`, 4 × `r`, 4 × `v`.

```text
Layer 0  Layer 1  Layer 2
#####    #r.v#    #r.v#
##@##    rD_#v    r..#v
.....    ...P.    ...#.

Layer 3
##.##
#...#
.....
```

## Sculk Chamber

Use the **Rune of Binding**. Gather 20 × `#`, 1 × `P`, 3 × `a`, 5 × `s`, 6 × `t`.

```text
Layer 0  Layer 1  Layer 2
##s##    #sas#    #tat#
#s@s#    t._#t    t..#t
.....    ...P.    ...#.

Layer 3
.###.
##a##
.....
```

## Sculk Temple

**Design D** uses a separate **7 × 7 footprint, four blocks tall**. Allow two extra blocks of headroom above the rune for the rising offering. Gather 72 Runestone, nine sculk blocks, two tinted Runeglass, two cyan Runeglass and one Rune of Binding. The cyan glass on the right becomes a sensor when the temple forms.

Build the three terraces from the ground up. Keep every `_` clear for the stairs and the walk around the summit. Place the rune facing the stairs, in the center of layer 3. If you need building hints, sneak-use the unfinished Rune of Binding to switch between the chamber and temple plans.

```text
Layer 0    Layer 1    Layer 2    Layer 3
#######    _______    _______    _______
#######    _#####_    _______    _______
#######    _#####_    __###__    _______
###s###    _##t##_    __sat__    __s@a__
#######    _s####_    __s##__    _______
s######    _s####_    _______    _______
ss#####    _______    _______    _______

Layer 4    Layer 5
.......    .......
.......    .......
..___..    .......
..___..    ..._...
..___..    .......
..___..    .......
.......    .......
```

Climb the front steps and stand on the top landing. Place a component on the central rune. With both hands empty, tap the **cyan sensor on your right** to preview the cost, then sneak and tap it to confirm. The [Sculk Chamber rules](workshop-controls.md#other-component-workshops) apply. **Corruption permanently ends all work on the piece.**

## Minecraft gallery

[Compare all 28 designs](workshop-studies.md). Designs A, B and C share a plan for each workshop. Sculk Temple D has its own plan. The original two footprints for the foundry and still only remain available to existing saves.
