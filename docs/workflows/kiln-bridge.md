# Sun Kiln and Casting Bridge

The drum rolls on two drive wheels and feeds a suspended crucible. The hoist carries the metal across the bridge to the right, tips it into a water-cooled mould and returns. The bar loses its glow and slides onto the front tray.

![One complete casting cycle in Minecraft](../visuals/kiln-bridge/cycle.gif)

## Compare the finishes

The camera, workshop, lighting and timing stay fixed for each machine. Open a screenshot for the full 1280 × 720 capture. The clips show the same eleven seconds of motion.

| Alloy Foundry | Scaling Still |
| --- | --- |
| **A · Hammered metal** · [Watch A](../visuals/kiln-bridge/a.mp4) | **A · Hammered metal** |
| ![Hammered metal, carry](../visuals/kiln-bridge/a-carry.png) | ![Hammered metal, still](../visuals/kiln-bridge/a-still.png) |
| **B · Copper and oak** · [Watch B](../visuals/kiln-bridge/b.mp4) | **B · Copper and oak** |
| ![Copper and oak, carry](../visuals/kiln-bridge/b-carry.png) | ![Copper and oak, still](../visuals/kiln-bridge/b-still.png) |
| **C · Stepped ironwork** · [Watch C](../visuals/kiln-bridge/c.mp4) | **C · Stepped ironwork** |
| ![Stepped ironwork, carry](../visuals/kiln-bridge/c-carry.png) | ![Stepped ironwork, still](../visuals/kiln-bridge/c-still.png) |
| **D · Firebrick and sandstone** · [Watch D](../visuals/kiln-bridge/d.mp4) | **D · Firebrick and sandstone** |
| ![Firebrick and sandstone, carry](../visuals/kiln-bridge/d-carry.png) | ![Firebrick and sandstone, still](../visuals/kiln-bridge/d-still.png) |

### What changed

- **A → B** keeps the curved geometry identical. A uses the tinted hammered-metal sheet from the earlier mockups. B uses Minecraft’s own material textures at one texel per model pixel on flat surfaces. Compare the timber rail and copper column.
- **B → C** keeps the copper and dark stone palette and simplifies the shapes. The kiln has stepped edges, the crucible has flat sides and the still uses a square coil. Compare the wheels, firebox and hand controls at walking distance.
- **C → D** keeps the stepped shapes identical. The lighter stone, brick and dark prismarine shift the emphasis from ironwork to masonry.

The old metal sheet is 64 pixels wide. It already samples roughly 16 texture pixels per block across most surfaces. Fine spokes and narrow bands also affect how busy the machines look. The controls in this comparison are visual stand-ins.

### Recommended direction

C gives the foundry a broad timber beam and a clear view of the tipping crucible. Keep the hot channel visible as the drum turns. On the still, try keeping B’s open copper coil on C’s simpler supports. The square coil in C reads as stacked plates from the front.

## Filling and cooling

| Kiln to crucible | Crucible to mould |
| --- | --- |
| **A** ![Hammered metal, fill](../visuals/kiln-bridge/a-fill.png) | **A** ![Hammered metal, pour](../visuals/kiln-bridge/a-pour.png) |
| **B** ![Copper and oak, fill](../visuals/kiln-bridge/b-fill.png) | **B** ![Copper and oak, pour](../visuals/kiln-bridge/b-pour.png) |
| **C** ![Stepped ironwork, fill](../visuals/kiln-bridge/c-fill.png) | **C** ![Stepped ironwork, pour](../visuals/kiln-bridge/c-pour.png) |
| **D** ![Firebrick and sandstone, fill](../visuals/kiln-bridge/d-fill.png) | **D** ![Firebrick and sandstone, pour](../visuals/kiln-bridge/d-pour.png) |

## Scope

These are visual mockups. The screenshots are unchanged Minecraft captures. The short videos trim the desktop recording to each cycle. The GIF is a reduced-size conversion of version C. The [Minecraft client run](https://github.com/Stonewizzard/mod/actions/runs/49172629113) used [this temporary studio revision](https://github.com/Stonewizzard/mod/tree/c07e89f2201dd70aca9f138172f3197dc30bbe37). To repeat the capture, use the workshop visual QA route at that revision. The gallery revision leaves the playable workshops unchanged.

[Playable still](still-study.md) · [Earlier foundry choices](https://github.com/Stonewizzard/mod/blob/1f2b0d4/docs/workflows/foundry-gallery.md) · [Playtest controls](workshop-controls.md)
