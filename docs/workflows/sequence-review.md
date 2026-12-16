# Review of the 32 named geode sequences

**Start with Fairyring, Caldera and Meteorite.** Fairyring asks for 12 consecutive brush strokes before the best part, Orbit. Caldera asks the player to clear the same four quadrants twice. Meteorite front-loads seven hammer blows before the first Cinder rim. Keep the mineral combinations. Give players a reason to aim carefully or choose a route.

## What the review measured

I reviewed [the named sequences](https://github.com/Stonewizzard/mod/blob/4306e33/docs/workflows/layered-geodes.md) from [PR #128](https://github.com/Stonewizzard/mod/pull/128). A thin layer is a sheet over the original skyline. Its bright targets accept one tool. A successful stroke removes a group from that sheet. Only Mica, Riverbed and Whispering impose an order. The original regional puzzle starts intact after the last sheet comes off. For example, a Fulgurite sheet disappears with one hammer blow. Fixing connectivity on the full Fulgurite geode alone will leave these sheets unchanged.

I ran the Java excavation rules outside Minecraft with stand-ins for directions and shell labels. For each sequence I removed visible layers from above, then followed the [GameTest](https://github.com/Stonewizzard/mod/blob/4306e33/src/main/java/com/example/examplemod/RegionalTests.java#L184-L266) search for safe strokes on the top and sides. **All 96 routes** across flat, upright and diagonal tips finished at 100% condition. They took 76–133 successful strokes including layers. Eclipse used the most brush strokes, 60 with an upright tip. The simulation measured one route per pose. It did not optimize cost or measure human completion time.

The [Minecraft client run](https://github.com/Stonewizzard/mod/actions/runs/49714556778) verified the inventory. I did not conduct a human playtest. Readability and pacing below are design judgments. The last column gives a proposed change and a future acceptance test wherever I found a weakness.

## Verdicts in Creative order

Keep 14 sequences, tune nine and rework nine. The 18 proposed changes each have a check below.

The number in **Strokes** counts only the added sheets, before the named base begins. **Keep** retains a useful contrast or teaching step. **Tune** improves the cue or transition. **Rework** changes a decision or payoff. A base improvement in the [original review](https://github.com/Stonewizzard/mod/blob/ff5acf3/docs/workflows/original-geode-review.md) should apply to every sequence that reveals it.

| Sequence | Base | Strokes | Verdict and reason | Change and test |
|---|---|---:|---|---|
| Brine | Riverbed | 1 | **Keep.** A forgiving Salt sweep introduces the brush before the much smaller alternating bank targets. | |
| Halite | Shale | 1 | **Keep.** One broad white sheet gives way to sloped seams. The player must switch from brushing a face to reading an angle. | |
| Saltmarsh | Bog | 5 | **Tune.** Four downward Reeded drills leave the player looking at the roof when the drain is low on a wall. | Let the last stalk point toward the drain wall. From each approach, verify that following the clue finds the outlet and drilling the roof leaves it closed. |
| Evaporite | Rippled | 7 | **Rework.** Four Rippled strips repeat the sand theme before the same base. Tufa's crossing cut is the more interesting decision. | Let a crest sweep lift two strips where ripples converge. Two well-aimed sweeps should replace four ordinary ones. Both routes must leave every Tufa pore intact. |
| Rime | Dripstone | 4 | **Tune.** Edge vents draw attention to the right area, but the next targets are hidden below the lips. | Carry the final vent cue down the side to a neck. Test on the ground and on a stand. A horizontal hammer blow should work and an overhead one should cost nothing. |
| Iceberg | Coral | 4 | **Keep.** Moving from four edge vents to two opposing fan tips rewards walking around the exposed base. | |
| Snowfield | Banded | 8 | **Rework.** Four vents followed by four strips of sand that accept a brush anywhere offer little payoff for precision. | Give the sand two visible wind channels. A sweep along a channel should lift two adjacent strips. Test two precise sweeps and four ordinary sweeps against identical Banded clay. |
| Permafrost | Petrified | 9 | **Tune.** A single Bog outlet interrupts four vent drills and four root sweeps. “North” is difficult to read when circling the stand. | Angle the exposed roots toward the outlet and add a short pulse on the open rim. Test from all four sides without a compass. Only the outlet should release the Bog sheet. |
| Sunstone | Mica | 2 | **Keep.** Two broad resin bands ease the player into the stricter outside-in Mica rings. | |
| Copal | Honeycomb | 2 | **Keep.** Resin introduces the brush quickly. The highest pockets then reward thinking about the reach of each sweep. | |
| Rosin | Petrified | 6 | **Tune.** The four spore releases end with an abrupt switch from brushing above to drilling along the grain. | After the last spore, indicate which side matches the first exposed band. Confirm the recommended face gives a bundle and switching height changes the recommendation. |
| Sundew | Bog | 8 | **Rework.** Two pairs of brush targets then four reed strips largely repeat Saltmarsh over the same drain. | Let a well-aimed drill at a fork clear a pair of reeds. Keep single stalks usable. Test both approaches and confirm the outlet still needs its own stroke. |
| Obsidian | Mirror | 2 | **Keep.** Splitting a rim into halves introduces symmetry before the player has to consider the hidden opposite face. | |
| Scoria | Tufa | 2 | **Keep.** Two broad strikes reveal tiny pores with much wider drilling reach. The change in scale is useful. | |
| Kiln | Basalt | 6 | **Rework.** After two rim strikes, four hard plates occupy the same quarters the Basalt cores and collars will use. | Give Hardened a breakable seam between each pair. Two seam strikes or four individual edges should expose four intact hot cores. |
| Caldera | Spired | 10 | **Rework.** Basalt cores and Faulted keys repeat the same quadrant pattern with different tools. | Let a precise strike where two Faulted cracks meet free both connected quarters. Two such strikes should save two blows. Individual keys still work. Check that the soft lanes below survive untouched. |
| Thunderhead | Lodestone | 1 | **Tune.** A single forked flash is a good introduction to lateral drilling but gives no clue which faces fork. | Point the fading flash toward the two straight-drilling ends. At one corner, compare the top preview with the end preview. Only the top should fork. |
| Stormglass | Rippled | 1 | **Keep.** A fast break before a long sand dig is welcome. Preserve this short route when revising full Fulgurite. | |
| Aftershock | Faulted | 5 | **Rework.** Spired draws a cross but a drill releases one parallel strip regardless of which arm is struck. | Give the crossing a wider central bore. Hitting it first should free both center strips. Confirm that two outside strokes then finish the sheet and that missing the crossing still permits four singles. |
| Tempest | Whispering | 9 | **Keep.** Lightning, vents, alternating banks and rising notes make a clear progression from free order to a musical sequence. | |
| Moonstone | Orbit | 3 | **Tune.** Three risk-free hammer blows teach a habit that can damage the find once Orbit takes over. | On the last star, cue the four possible impacts before the next swing. Test a top hit with one unsafe remote contact and a local side hit. The warning should distinguish them. |
| Eclipse | Void | 3 | **Keep.** Brief hammer work gives way to repeated choices between drilling dark rock and brushing islands. Leave the brush budget alone. | |
| Meteorite | Cinder | 7 | **Rework.** The star, key and rim stages all reward hitting every mark with the same tool. | Use Caldera's paired Faulted seams. The star and fault stages together should take five precise blows or seven ordinary ones. A seam strike must leave both Cinder rims untouched. |
| Aurora | Frostbound | 9 | **Tune.** The two Lodestone poles accept downward drills. The next four vents require horizontal drilling despite the same held tool. | Trace a cooling line over the rim toward a side bubble. Test that a top miss gives a side cue with no wear and a side hit vents only its wedge. |
| Morel | Reeded | 4 | **Keep.** Four small spore groups give way to deep stalk bores. The larger payoff makes a precise hit worth seeking. | |
| Truffle | Bog | 4 | **Tune.** The drain can be missed after four top-only brush targets. | Reuse Saltmarsh's directional clue as a trail of spores. A player approaching from behind should find the correct wall without a compass. |
| Lichen | Shale | 8 | **Rework.** Four spores followed by four root strips give the brush eight similar jobs before the sloped seams appear. | Let a brush at a visible root junction catch a paired strip. Test two junctions versus four single roots. The first exposed Shale seam must retain its full sheet. |
| Fairyring | Orbit | 12 | **Rework.** Four spores, six pockets and two resin halves make the longest single-tool opening. The Honeycomb sheet loses the base's drainage choice. | Pair the three front pockets with three offset rear pockets along visible channels. Starting at each marked inlet should drain two, reducing 12 strokes to nine. Test reverse order, partial reload and an untouched Orbit base. |
| Atoll | Salt | 2 | **Keep.** Two fan tips give way to broad sweeps. The same brush now rewards changing faces. | |
| Lagoon | Riverbed | 2 | **Keep.** Two freely chosen ends lead into alternating banks. Retest the handoff after the full Riverbed redesign. | |
| Nacre | Mirror | 6 | **Keep.** The transition from opposite fans to concentric rings to a reflected drill rewards recognizing changes in symmetry. | |
| Reef | Basalt | 7 | **Tune.** Four top hammer targets share the Dripstone name with a side-only puzzle. That can teach the wrong approach to the full geode. | Explicitly call these shallow teeth and mark the top strike in the hint. Compare Reef and Rime side by side. The player should predict the correct face before either first hammer blow. |

## Creature candidates

Keep a complete tool route for all 32. **Fairyring** is the best optional Sapwing trial. After a player opens a honey channel, the animal could carry resin between two exposed cells and show where the paired sweep will land. **Lichen** is a good place to reuse a Rootsnout to tug a root junction. **Saltmarsh and Truffle** could test the proposed amphibian as a drain finder only if the directional clues still fail. A creature that merely skips a one-hit sheet adds little. I would keep the other sequences tool-driven.

## Verification before accepting changes

- First change the shared base where appropriate, then replay the affected sequences. Keep the same named recipes and fresh finds. Limit new shortcuts to the intended stacks unless separately tested on random and command-generated combinations.
- Compare a precise route with the ordinary fallback on each tip pose. Preview and cut must match. Pack after a partial stroke sequence, reload and finish at full condition. Include cap strokes in tool wear. The existing [base solver](https://github.com/Stonewizzard/mod/blob/4306e33/src/main/java/com/example/examplemod/RegionalTests.java#L184-L238) starts its brush count after the caps.
- Capture the last sheet and the first base decision with the cursor in Minecraft. Test the ground and a one-block stand, including the approach opposite the target. Record separate judgments for readability and solvability.
- Source references include [sheet targets and grouping](https://github.com/Stonewizzard/mod/blob/4306e33/src/main/java/com/example/examplemod/GeodeLayers.java), [regional actions](https://github.com/Stonewizzard/mod/blob/4306e33/src/main/java/com/example/examplemod/RegionalChallenge.java) and [tool wear and feedback](https://github.com/Stonewizzard/mod/blob/4306e33/src/main/java/com/example/examplemod/SpecimenBlockEntity.java#L290-L367).

## Simulated routes before redesign

Each pose shows total strokes with brush strokes in parentheses. The cap tools appear in order with **B** for brush, **D** for drill and **H** for hammer. Every route finished at full condition. These counts cover one safe path for each pose.

| Sequence | Cap tools | Flat | Upright | Diagonal |
|---|---|---:|---:|---:|
| Brine | B | 76 (28) | 99 (28) | 85 (29) |
| Halite | B | 101 (24) | 94 (26) | 103 (28) |
| Saltmarsh | BDDDD | 83 (25) | 101 (30) | 99 (33) |
| Evaporite | BBBBBDD | 121 (52) | 132 (57) | 133 (57) |
| Rime | DDDD | 77 (20) | 87 (25) | 96 (30) |
| Iceberg | DDDD | 91 (21) | 93 (23) | 96 (28) |
| Snowfield | DDDDBBBB | 97 (26) | 111 (27) | 104 (27) |
| Permafrost | DDDDBBBBD | 91 (26) | 99 (25) | 100 (28) |
| Sunstone | BB | 88 (32) | 85 (27) | 82 (28) |
| Copal | BB | 111 (44) | 114 (50) | 112 (43) |
| Rosin | BBBBBB | 88 (28) | 96 (27) | 97 (30) |
| Sundew | BBBBDDDD | 86 (28) | 104 (33) | 102 (36) |
| Obsidian | HH | 82 (19) | 83 (19) | 95 (27) |
| Scoria | HH | 80 (17) | 85 (22) | 92 (25) |
| Kiln | HHHHHH | 95 (19) | 109 (24) | 92 (21) |
| Caldera | HHDDDDHHHH | 94 (23) | 119 (24) | 103 (27) |
| Thunderhead | H | 92 (23) | 89 (22) | 89 (24) |
| Stormglass | H | 115 (47) | 126 (52) | 127 (52) |
| Aftershock | HDDDD | 91 (25) | 89 (24) | 94 (31) |
| Tempest | HDDDDBBBB | 93 (28) | 95 (31) | 87 (27) |
| Moonstone | HHH | 81 (18) | 92 (24) | 85 (26) |
| Eclipse | HHH | 106 (51) | 113 (60) | 118 (59) |
| Meteorite | HHHHHHH | 88 (22) | 108 (24) | 95 (25) |
| Aurora | HHHBBBBDD | 84 (26) | 97 (27) | 98 (29) |
| Morel | BBBB | 89 (25) | 100 (29) | 99 (29) |
| Truffle | BBBB | 82 (28) | 100 (33) | 98 (36) |
| Lichen | BBBBBBBB | 108 (31) | 101 (33) | 110 (35) |
| Fairyring | BBBBBBBBBBBB | 90 (30) | 101 (36) | 94 (38) |
| Atoll | BB | 76 (34) | 82 (35) | 87 (41) |
| Lagoon | BB | 77 (29) | 100 (29) | 86 (30) |
| Nacre | BBBBBB | 86 (25) | 87 (25) | 99 (33) |
| Reef | BBBHHHH | 96 (22) | 110 (27) | 93 (24) |
