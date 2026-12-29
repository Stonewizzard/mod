# Field laboratory playtest

The lab is an optional branch off physical excavation. A player can still carry a specimen home, use the same hand tools on the same faces, and recover each exposed find normally.

**Quick setup.** Look for all three instruments in the ordinary Ancient Discoveries Creative tab. Face the geode and place the imager or locator between you and the sample, level with the section it touches. Keep the opposite side open so you can reach the surface. Put away your shield or torch as well as your main tool before operating the controls. After a restart the imager remembers the view and the microscope keeps its pieces. Mark the surface again if you need a pointer.

| Stage | Existing gameplay | Optional lab action | Decision the player makes |
| --- | --- | --- | --- |
| Survey | Find a deposit or choose a shell in Creative. The Survey Stand measures dense clay across one row. | Put a Strata Imager beside the placed sample. | Which side has work for my brush? |
| Excavate | Hammer bulk cover, drill edges, brush loose cover. The lens checks depth at one spot and highlights the last grains. Creature treatments stay in the field. | Watch a live surface map change with each cut. | Should I change sides, switch tools or bring a helper? |
| Coordinate | Locate one visible grain, switch tools or ask a partner to take the next stroke. | Hold a shared point with the Surface Locator. | Can we both see the same point and reach it? |
| Examine | Collect a part with its original condition and origin when recorded. | Set two recovered pieces on a comparison microscope. | Which one should I keep for a tool or display? |
| Reconstruct | Assemble or refit with the existing equipment. | Take both pieces back unchanged. | The choice of parts and timing stays with the player. |

## Boundaries

The Archaeology Table handles older sealed artifacts and its own board. The vault Ancient Geode keeps its Cruncher interaction. Neither enters the physical imaging route. The lab has no crafting recipes, generators, processing costs, material chain, research unlocks or workshop changes. Cosmetic differences confer no mechanical benefit.

The imager can read the first exposed surface seen from the chosen side. It must never ask a specimen for a reward, profile, name, seed, hidden depth or claim. Surface measurements belong to the current view only. The study continues to own every cut, treatment, pose and independent score.

## Strata Imager

Find **Strata Imager** beside the Survey Stand in the regular Ancient Discoveries tab or use `/give @s examplemod:strata_imager`. It is also in Functional Blocks. No operator setting is required for Creative search. Hover over any instrument to see its basic controls.

1. Put two full supports side by side, with one farther away from you. The near support gets the imager. Face the far support as you place it, so the screen faces you. Put **Reef Ancient Geode** directly behind it, at the same height. The Survey Stand can serve as the geode support.
2. Empty both hands. Tap the imager for a top view. The edge nearest the console appears at the bottom. The sliding head follows the scan line. Blue bands follow surface contours. Amber stripes mark places where the current brush action can succeed. The count shows possible targets. One stroke may clear several of them.
3. Brush an amber patch on the actual geode. Compare the changed pattern. Tap the imager again to cycle near, right, far and left faces, each seen from outside looking in, then the top again. The five keys select those views directly. The square shows the top. The arrows point to the near, right, far and left edges of the map. The chosen key lights up. Sneak-use the imager with empty hands to park it.
4. Pack the geode mid-study using its normal controls. The display should go dark. Put it back and the same view follows the saved cuts. A different specimen gets its own reading. For a Big or Massive sample, any section directly behind the instrument can link to its owner. Keep the imager outside the planned footprint.

The brush guidance comes from the current excavation preview. A target can include an exposed edge that brushes nearby grains. It does not grant reach or clear material for you. A view shows the geode's exposed surface from that direction, regardless of other blocks around it. Leave room to reach it. A missing, sealed or fully excavated specimen parks the carriage. Only orientation and the view selector persist. The client reads a fresh map when either changes or the study replaces its immutable volume. The imager stores no inventory, profile or copy of the study.

## Surface Locator

Find **Surface Locator** in the regular Ancient Discoveries tab or Functional Blocks, or use `/give @s examplemod:surface_locator`. A second player is optional. It helps when you want to switch tools and keep your place, or when you want to point out a precise grain to someone else.

1. Put the locator beside an open geode at the same height. Its parked lens should face you, with the geode immediately behind the base. It can share a study with an imager mounted on another side.
2. Empty both hands and tap the locator. The lens turns and the amber indicator starts. Within 15 seconds, aim directly at an exposed grain. Hold still for half a second. Both the crosshair and the center of that face must have a clear line of sight. Switching tools early cancels the search.
3. Wait for the higher click and four bright cyan corners before switching tools. Stay within ten blocks of the base. Step to one side so your partner has a clear view of the same face. Another player or a block, even glass, can obscure it. Looking through the specimen from behind cannot reveal the mark.
4. Make the stroke by hand or tap the base again to clear the mark. A changed study, pickup, leaving the area or a one-minute timeout also clears it. Another player cannot replace your active mark. Nobody gains extra reach, a tool hint, a free stroke or any information about covered material.

The server checks the operator’s own view and sends only the locator state and a local point, face and size. The client checks the observer’s view before drawing the mark. The locator stores no target in its world save.

## Comparison Microscope

Find **Comparison Microscope** beside the imager in the regular Ancient Discoveries tab or use `/give @s examplemod:comparison_microscope`. It is also in Functional Blocks. Face the eyecups and the pair of windows on the foot of the instrument.

1. Hold a **loose component** and use the cyan slide on your left or the orange slide on your right. Supply another part on the other side, or study just one. A lens descends over each occupied slide. The twelve marks on the front show current quality in steps of ten. A dash means no score was recorded.
2. Empty both hands. Use the instrument to compare the two actual item models at the same scale. Scroll to magnify from 5× to 14×. Drag to move both fields together. Long part names use two lines. Hover over a shortened name to see the full title, including any grade. Press Escape to go back. This screen has no inventory slots.
3. Compare **At recovery** and **Current quality**. Restoring a part can raise the second number above 100%. Matrix, crust and stroke count come from the saved record. A dash means the record omits that field. Plain Creative parts can still show their shapes and finishes. For scored test pieces, use the existing Creative component samples or recovered items from either excavation route.
4. Empty both hands and sneak-use a side to take its piece back. Aim at the raised piece or the colored strip below it. Your empty main hand can receive it even with every other slot full. The other slide stays in place. Stored pieces survive a reload. Breaking the instrument drops them. This is a shared bench, so another player can also retrieve a piece.

The full original stacks stay on the server until retrieval. The client receives each item type, its appearance components, a plain name and a small set of recorded measurements. The display omits seeds, modifier rolls, offers and hidden seals. It cannot improve, reassign or reseal a find. Use the existing stations for restoration, reconstruction and refitting.

## Reproduction and integration

- Run `python3 tools/generate_lab_models.py --check` to check the generated item, block, loot and facing models. The generator validates nonintersecting solids inside the one occupied cell. Its cuboids use vanilla material tiles and automatic model-space UVs. The item-only parked versions show the resting carriage and retracted objectives at vanilla first-person block scale (0.40).
- Run `ANCIENT_GAME_TESTS=field bash ./gradlew --offline runGameTestServer`. The `examplemod:strata_imager` test covers an active Reef cap, brush projections, sealed and absent samples, permission and hand checks, the five keys in four orientations, replacement, packing data, a state and block-entity round trip, a hidden void, exactly one instrument drop, and reads via secondary sections on both larger footprints. A fresh Massive Reef goes through Survival placement. Four readers at mid-height address different non-owner sections. Every top pixel should rotate with the observer. Mining one contact must release a single unchanged study and park all four readers.
- The `examplemod:comparison_microscope` test checks restoration through 120%, missing records, finish and public name preservation, all orientations, oblique selection of either slide in all four occupancy states, unchanged collision, competing users, full inventory, permission and hand checks, update privacy, interrupted storage and exact drops.
- The `examplemod:surface_locator` test checks an absent or closed specimen, occupied hands, two people, blocked and off-center sight lines, movement during acquisition, the exact visible face and a second viewing angle. It checks expiration, reload, pickup and interrupted work, then places a fresh Massive Reef and verifies a single point from four non-owner sections.
- For all groups and the complete build, run `ANCIENT_GAME_TESTS=all bash ./gradlew --offline build runGameTestServer`.

### Native client

Set `CLIENT_QA_SCOPE=lab` for `tools/client_qa/run.sh` in the [native client harness](../REAL_CLIENT_QA.md). The script takes all three instruments from the regular Creative tab with operator items off. It verifies Search and Functional Blocks as well. A disposable Survival fixture retains one of each and supplies the counter, camera positions and test items. Keyboard and mouse input operate the instruments.

| Step | Inputs and actions | Captures to inspect |
| --- | --- | --- |
| Scale | Hold each instrument beside an iron ingot in both hands. | `lab-held`, `lab-scope-held`, `lab-locator-held` and their `-left` counterparts |
| Scan | Place a layered Reef and the imager. Scan, brush one point, check the new map, change faces, pack and replace the study. | `lab-reading`, `lab-top`, `lab-after`, `lab-shade`, `lab-north`, `lab-returned` |
| Compare | Load a simulated 80% tip restored to 90% and a 100% table find. Hover, zoom, pan and retrieve both. Approach the second slide at an angle. Try a plain head bridge and connector next. | `lab-scope-view`, `lab-scope-grade`, `lab-scope-pan`, `lab-scope-take-right`, `lab-scope-mixed` |
| Mark | Aim at a remaining Reef target, inspect from another angle, interpose glass, remove it, switch to the brush and make another stroke. | `lab-locator-reticle`, `lab-locator-angle`, `lab-locator-cover`, `lab-locator-tool`, `lab-locator-cleared` |

Inspect the real window captures in `build/client-qa/captures/lab-*.png` alongside `result.json`.

### Adapting the study grid

The standalone source targets the existing fixed-width excavation grid, whose variable height includes additional layers. When combining with the new geode grid, the three accessors in `LabSurface` should use `volume.width()`, `volume.at(x, y, z)` and `volume.brushTarget(hit, face)`. For a vertical grid that differs from the horizontal span, use `study.blocksHigh() / (double) volume.height()` for the vertical pitch in `LabSurface`. Keep the horizontal pitch at `study.span() / (double) volume.width()`. The mapper uses the actual dimensions and steps inward with `volume.adjacent`. Do not change study ownership or persist a second copy of any find.

## Verified on 29 December

The standalone code at `f2fecb4c` passed the complete build and all **81** required GameTests. The focused run passed all 23 field tests. The six CI asset checks and the laboratory model check also passed. Two full native client runs covered the complete route.

- **Strata Imager.** The first stroke removed 126 grains and reduced the top brush targets from 36 to 18. After packing and placing the sample again, 12 targets remained in the north view over 19 rows. Condition stayed at 100%.
- **Comparison Microscope.** Wheel magnification from 5× to 9×, synchronized dragging, a straight retrieval and an angled retrieval all worked. The selection outline follows the raised pieces while collision stays the same. Hovering showed “Pristine Ancient Pickaxe Right Tip” in full. A plain bridge and connector kept their complete names and showed dashes for missing scores.
- **Surface Locator.** Two mock players tested obstruction and alternate sight lines. The sight rejected an exposed grain edge when a slab hid its center. A point on a Massive Reef matched from all four secondary mounts. In the real client, the mark disappeared behind glass and returned in a clear view. A second brush stroke released it and brought the total to 252 grains cleared at 100% condition. The revised dark-edged tips remained visible under the native crosshair and from an oblique angle. The white action text can still lose contrast over the imager’s pale top. The sight and distinct lock sound also confirm a mark.

### Reliability checks

Disposable fixtures tested `f2fecb4c` separately from the normal client route. A grounded Survival mock player placed a locator on each of the four sides. Each placement consumed one unit. The player acquired and released a mark on each side. Each removal dropped one instrument.

In a real client, the tester chose **Save and Quit to Title** and reopened the world from the Singleplayer menu. The new integrated server loaded the packed study and both slide stacks with exactly the original saved components. The top scan retained 18 targets after 126 grains cleared. The locator correctly forgot its mark. Reacquiring the point and brushing brought the total to 252 at 100% condition. Both pieces came back by hand.

| Stress test | Observation |
| --- | --- |
| 32 imager and locator pairs over 100 server ticks per state | Parked and released units had no scheduled callbacks, automatic map reads or locator update tags. Median total callback time was 0.37 ms per tick while searching and 0.05 ms while marked. |
| 32 selectors changed together, 35 measured bursts | Computing fresh maps took 3.87 ms at the median and 15.57 ms at the 95th percentile. Reading the unchanged maps again took 0.08 ms at the median. |
| 20 visible pairs over 60 measured frames per state | Median client renderer work was 0.79–0.93 ms parked, 1.04–1.20 ms with live scans and 2.52 ms with all 20 marks visible. |

The biggest server spike came from changing every selector at once. These are short, synthetic tests of the standalone grid on shared hardware. The client used software graphics. Its timings cover instrument rendering code and exclude GPU time. Performance on the new physical grid still needs a separate measurement.

### Replacements and chunk boundaries

The bottom northwest section of a large geode owns its study. The test server replaced a study between reads, without another player action. Applying the same packed contents to the existing owner or to a replacement block rebuilt the map with all 36 targets intact. Changing studies during acquisition or after a lock moved the count from 36 to zero and back. Each replacement canceled the old search or mark on the next locator check.

One test kept the instruments and a secondary section available while the owner chunk became unavailable. Two hundred reads through the secondary and 200 direct reads across the boundary stayed dark without loading the owner. A dormant locator could retain a point internally until its first tick. The point was invisible while the owner was unavailable and cleared on the first explicit advance. Minecraft kept the original owner object in memory. When it became available again, both imagers built fresh maps with identical pixels.

A second test released both chunks and flushed the server’s save queue. The original owner, imager and locator all reported removal. The instruments loaded first. The new imager stayed dark and the new locator had no mark. Neither loaded the owner. Once the owner returned, the packed studies and every map pixel matched the originals. The locator could acquire a fresh point.

**Known limit after an administrative edit.** Removing one secondary section while the owner was unavailable left that section’s imager dark. An imager at a surviving section still showed the stored surface with 36 brush targets. The incomplete study correctly blocked work. The map describes the surface and cannot confirm that all sections of a damaged structure are present.

### Combined checks

The coordinator tested `f2fecb4c` with geodes `68e62367` and appearances `20071909` using two Survival clients on a local dedicated server, with scripted input and assisted camera positions. One player marked a grain on the far side of a fresh Massive Reef. The other could not take over the pointer. Glass hid it for the obstructed observer. After removing the glass, that player brushed the grain. Both clients saw the pointer release, 785 grains cleared and the top target count drop from 68 to 52. A separate study with two exposed finds exercised competing claims and both microscope slides.

The coordinator’s isolated combined server run passed 40 tests on lab commit `c16f0038`. The probe compared 104,960 imager pixels with actual brush previews. Two finds recovered at 96 and 100 in either order then went through the microscope, a storage reload, exact retrieval and assembly. These checks include the variable grid adapter. The standalone branch still has main’s legacy excavation model.

The coordinator also tested `c16f0038` with geodes `888c6255` and appearances `642c7734` on a dedicated server. Two real Survival clients used scripted controls and assisted camera positions. Both recovered parts appeared on their own slides. The observer stayed in the comparison view while one slide remained and left it automatically when the other player removed the last piece. Both original items returned to the player with no extra drops.

## Next review

Measure repeated view changes on physical Massive studies with several readers in sight. Check that a tall study reads consistently on both sides of its vertical seam. Compare both displayed finishes against the held originals after retrieval.
