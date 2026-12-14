# Alloy Foundry · Ten picks from 25 Minecraft mockups

These are static models in a Minecraft workshop. The metal and water show one moment of each proposed process. All ten screenshots come directly from the [same client run](https://github.com/Stonewizzard/mod/actions/runs/49157503879). Open any image for its full 1280 × 720 view.

I ranked them by how easily you can recognize the machine across a room, follow the metal and imagine working the controls from the floor. The camera distance varies with the size of the build.

| | |
| --- | --- |
| **1. Sun Kiln**<br>![Sun Kiln](../visuals/foundry/01-sun-kiln.png) | **2. Bellfoundry**<br>![Bellfoundry](../visuals/foundry/02-bellfoundry.png) |
| **3. Casting Bridge**<br>![Casting Bridge](../visuals/foundry/03-casting-bridge.png) | **4. Casting Carousel**<br>![Casting Carousel](../visuals/foundry/04-casting-carousel.png) |
| **5. Firebrick Kiln**<br>![Firebrick Kiln](../visuals/foundry/05-firebrick-kiln.png) | **6. Confluence**<br>![Confluence](../visuals/foundry/06-confluence.png) |
| **7. Millrace**<br>![Millrace](../visuals/foundry/07-millrace.png) | **8. Split Geode**<br>![Split Geode](../visuals/foundry/08-split-geode.png) |
| **9. Drop Forge**<br>![Drop Forge](../visuals/foundry/09-drop-forge.png) | **10. Ingot Mint**<br>![Ingot Mint](../visuals/foundry/10-ingot-mint.png) |

## What each design would play like

| Rank | Foundry | Proposed interaction and tradeoff |
| --- | --- | --- |
| 1 | [Sun Kiln](../visuals/foundry/01-sun-kiln.png) | Turn the kiln on its rollers until the glowing opening meets the spout. Give the two lower wheels distinct heat and quench markings so their jobs are obvious. |
| 2 | [Bellfoundry](../visuals/foundry/02-bellfoundry.png) | Raise the bell with one chain and release the pour with the other. The arch keeps the centre clear. A cooling jacket around the bowl could show the second stage. |
| 3 | [Casting Bridge](../visuals/foundry/03-casting-bridge.png) | Roll the suspended ladle along the bridge from a loading station to a mould, then tip it. The long span earns its space if the ladle travels most of it. |
| 4 | [Casting Carousel](../visuals/foundry/04-casting-carousel.png) | Turn the table one stop per pull. A mould passes through filling, cooling and collection. Start with fewer moulds so it still makes sense for one component. |
| 5 | [Firebrick Kiln](../visuals/foundry/05-firebrick-kiln.png) | Feed the two flues separately and open the grate to cast. The brick arch suits a compact workshop. The two chimneys need distinct markings. |
| 6 | [Confluence](../visuals/foundry/06-confluence.png) | Meter each channel at the front wheels. A hot pour followed by a cold one would make timing readable. Both streams are shown together for comparison. |
| 7 | [Millrace](../visuals/foundry/07-millrace.png) | Use a working waterwheel to pump coolant. The broad wheel is easy to spot, though the return channel needs to be clearer. |
| 8 | [Split Geode](../visuals/foundry/08-split-geode.png) | Set a recovered piece inside the opened shell and draw molten metal through the seams. The excavation theme is strong. The side ribs could obscure the controls. |
| 9 | [Drop Forge](../visuals/foundry/09-drop-forge.png) | Lower a counterweighted press and slide the die forward into the bath. This reads well as a finishing step, but the source of the molten metal needs a visible inlet. |
| 10 | [Ingot Mint](../visuals/foundry/10-ingot-mint.png) | Feed the hopper and collect cast bars as they cool along the rollers. The colour progression works best for batches and leaves little room for a single special piece. |

## Revisit the studies

[Draft #111](https://github.com/Stonewizzard/mod/pull/111) preserves the ten picks. [The capture revision](https://github.com/Stonewizzard/mod/tree/3fb1c674976927ad3d37d155f15ceaf6191ad786) has the temporary Minecraft studio and all [25 model definitions](https://github.com/Stonewizzard/mod/blob/3fb1c674976927ad3d37d155f15ceaf6191ad786/tools/client_qa/foundry_studies.py). To reproduce the complete shoot, use that revision in a disposable checkout with the normal visual QA environment and `CLIENT_QA_SCOPE=workshops`. The studio is absent from the final gallery revision. The playable foundry remains on [#108](https://github.com/Stonewizzard/mod/pull/108).
