# Building the runic workshops

[Operating instructions](workshop-controls.md) · [Gleaning Circle and Whetstone Cross](workshop-arrays.md)

Place the central rune facing you. Use it to see the next missing block and its coordinates. Face the same way to place all fittings, including the sideways sluices. Sneak while placing a block against a control. The frame forms automatically when complete. Look for a lit glyph, white sparks and a chime. If an apparently correct block is flagged, check its orientation.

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

Use the **Rune of Melting**. Gather 41 × `#`, 8 × `=`, 1 × `C`, 1 × `H`, 1 × `L`, 1 × `R`, 2 × `b`, 1 × `g`, 2 × `r`.

```text
Layer 0         Layer 1         Layer 2
###.#####.###   #r#.##g##.#b#   .r..#...#..b.
###.##@##.###   .H====_====C.   ._..#...#.._.
###.......###   ....L...R....   ....#...#....
```

## Scaling Still

Use the **Rune of Distillation**. Gather 35 × `#`, 4 × `=`, 1 × `D`, 1 × `O`, 1 × `P`, 7 × `g`, 1 × `r`.

```text
Layer 0   Layer 1   Layer 2
###.###   ###.#r#   #g#....
#@#.###   D_#.#O#   #g#..g.
.......   ..P....   ..#....

Layer 3   Layer 4   Layer 5
#g#....   ###....   .......
#g#..g.   #g====.   ###....
.......   .......   .......
```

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
