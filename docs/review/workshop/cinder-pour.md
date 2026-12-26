# Cinderstamp Forge · following the pour

[Phone frames](cinder-pour.jpg) · [Decisions 13 and 18](https://github.com/Stonewizzard/mod/pull/198) · [Head bridge seating](https://github.com/Stonewizzard/mod/pull/194)

**Proposal only.** Smaller flecks rise behind the donor, toward the two sides of the cup. The metal rises above each rail, falls along the same path and flattens before the bead reaches the receiving part. Upgrades and the existing forge extraction use this effect. Annulment keeps its separate red burst. Station access and all three jobs stay available.

## From the floor

Read each pair from top to bottom, main followed by the proposal. The first pair shows the bridge melting, the second follows the upper channel, and the last looks along the lower rail toward the anvil. All six frames are crops from Minecraft during two separate head bridge upgrades in the same stance, slowed to 5 TPS. The moments are close. Small differences in how far the parts have turned are down to the sampled frame.

The biggest improvement is the upper channel. I can follow the metal over the edge instead of losing it behind the copper. The lower stretch still looks like separate blocks in places. The smaller sparks help, but the bridge is still a sliver as it sinks, even without anything in front of it. Moving the cup to solve that would disturb the approved contact.

## Matched views

The client supplied the camera, rendered station and part silhouettes at 1280 × 720. For each sampled pose a local check projected the original and proposed effects into that same view. These estimates count exposed geometry before lighting, the hand and the HUD. A taller pour occupies more pixels.

| Head bridge upgrade on the 5 TPS clock | Main | Proposal |
| --- | ---: | ---: |
| Donor at tick 9.62 | 85 | 368 |
| Upper pour at 12.31 | 247 | 2,198 |
| Lower pour at 19.00 | 716 | 2,921 |

At the first pose, the cup and surrounding solids already hid 1,847 of 2,245 donor pixels. At tick 11 the rim still hides the last of it. Across 17 sampled poses with a donor between ticks 5 and 11 on main, the estimate rose from 6,141 to 8,836 donor pixels in total. Moving the flecks freed the remaining visible strip.

## Checks

I used supplied parts and assisted aim at the same standing position. Survival clicks loaded, previewed, confirmed and collected two upgrades at 20 TPS and two at 5 TPS. Each tip or head bridge gained Mining Speed tier 3 in 50 ticks, retained its own scaling and quality, and cost one donor. The player kept 25 XP. The camera turned from the key to the forge after confirmation.

At 20 TPS, the software renderer submitted just four pour frames per run. The view settled late on both takes. I could follow the drop and the final run to the anvil. The slow takes show the difference at the cup more clearly.

Four more bridge upgrades used fixed cameras with scripted confirmation. The wide view and press ran at 20 TPS, the anvil and cup at 5 TPS. The cup close-up makes the tradeoff clear. The higher leading piece briefly overlaps the donor from above, and the separate blocks are conspicuous. The rendered bridge edges stayed on the cup and anvil. Five samples caught the start of flow with the donor above the melt, three caught the first strike and six the second.

The server test samples the moving effect every eighth of a tick through the pour. A separate comparison covered 401 poses apiece for upgrade, extraction and annulment. The part positions, effect counts, colors, bead, strikes at ticks 29 and 38, and release matched main. The pour keeps its horizontal path. Neither the collision boxes nor sound calls changed.
