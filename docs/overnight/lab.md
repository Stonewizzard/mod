# Field laboratory playtest

The lab is an optional branch off physical excavation. A player can still carry a specimen home, use the same hand tools on the same faces, and recover each exposed find normally.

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
2. Empty both hands and tap the locator. The lens turns and the amber indicator starts. Within 15 seconds, aim directly at an exposed grain. Hold still for half a second. Both the crosshair and the center of that face must have a clear line of sight.
3. A second click sound and a cyan light confirm the mark. Four bright corners bracket the face. You can switch tools. A partner looking from a clear angle sees the same point. Another player or a block, even glass, can obscure it. Looking through the specimen from behind cannot reveal the mark.
4. Make the stroke by hand or tap the base again to clear the mark. A changed study, pickup, unload, leaving the area or a one-minute timeout also clears it. Another player cannot replace your active mark. Nobody gains extra reach, a tool hint, a free stroke or any information about covered material.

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
- Run `ANCIENT_GAME_TESTS=field ./gradlew --offline runGameTestServer`. The `examplemod:strata_imager` test covers an active Reef cap, brush projections, sealed and absent samples, permission and hand checks, the five keys in four orientations, replacement, packing data, a state and block-entity round trip, a hidden void, exactly one instrument drop, and reads via secondary sections on both larger footprints. A fresh Massive Reef goes through Survival placement. Four readers at mid-height address different non-owner sections. Every top pixel should rotate with the observer. Mining one contact must release a single unchanged study and park all four readers.
- The `examplemod:comparison_microscope` test checks restoration through 120%, missing records, finish and public name preservation, all orientations, oblique selection of either slide in all four occupancy states, unchanged collision, competing users, full inventory, permission and hand checks, update privacy, interrupted storage and exact drops.
- The `examplemod:surface_locator` test checks an absent or closed specimen, occupied hands, two people, blocked and off-center sight lines, movement during acquisition, the exact visible face and a second viewing angle. It checks expiration, reload, pickup and interrupted work, then places a fresh Massive Reef and verifies a single point from four non-owner sections.
- Set `CLIENT_QA_SCOPE=lab` for `tools/client_qa/run.sh` in the [native client harness](../REAL_CLIENT_QA.md). The test takes all three instruments from the regular Creative tab with operator items off and checks their listings in Search and Functional Blocks. A disposable Survival fixture retains one of each and supplies a counter, sealed Reef, brush, iron ingot and camera positions. OS input checks each instrument in both hands against held iron, places the imager and Reef, switches on the top view, brushes one indicated point, checks the new target count, selects another view, picks up the specimen and returns it. The second fixture supplies two test parts. The first simulates a recovered tip restored from 80% to 90%. The other is a 100% table find. Native input places the microscope, loads both slides, opens the screen, hovers over the graded name, zooms and pans, removes each item and verifies that both slides clear. The second retrieval approaches the right slide at an angle. Finally, a plain head bridge and connector exercise mixed names and absent scores. The final fixture adds one support for a locator. The player marks a remaining Reef target, views the reticle with and without the HUD, checks that glass hides it, switches to the brush and uses another real stroke to release the mark. Inspect the real window captures in `build/client-qa/captures/lab-*.png` alongside `result.json`.
- The standalone source targets the existing fixed-width excavation grid, whose variable height includes additional layers. When combining with the new geode grid, the three accessors in `LabSurface` should use `volume.width()`, `volume.at(x, y, z)` and `volume.brushTarget(hit, face)`. For a vertical grid that differs from the horizontal span, use `study.blocksHigh() / (double) volume.height()` for the vertical pitch in `LabSurface`. Keep the horizontal pitch at `study.span() / (double) volume.width()`. The mapper uses the actual dimensions and steps inward with `volume.adjacent`. Do not change study ownership or persist a second copy of any find.

## Checkpoint on 29 December

The initial standalone imager passed 21 field GameTests. In the real client, a stroke on the legacy Reef cleared 126 grains and reduced the top brush targets from 36 to 18. Packing and placing the study preserved all cuts and the north reading of 12 targets over 19 rows at 100 condition. A second pass shortens the hint, darkens the lower bezel and adds marked selector keys. The second pass includes a working comparison microscope. All 22 required field GameTests passed on the standalone branch, including the fresh Massive Reef with four readers, full slides and competing mock players. All six CI asset checks and the laboratory model check passed. The first paired client run confirmed both Creative listings, the five selector symbols in daylight and shade, both displayed pieces and 5× to 9× wheel magnification. It also caught a drag failure. The fix uses this version’s left mouse button constant.

Later real client runs confirmed panning and caught a narrow gap in the selectable outline above each slide. The occupied outline now follows the slope of the displayed piece while collision stays the same. Both straight and angled retrievals worked. Hovering showed “Pristine Ancient Pickaxe Right Tip” in full. The plain bridge and connector displayed their complete names without inventing scores. The final result writer failed after these assertions when a loop reused the name of the north reading. Its variables are now separate.

The coordinator’s isolated combined server run passed 40 tests on lab commit `c16f0038`. The probe compared 104,960 imager pixels with actual brush previews. Two finds recovered at 96 and 100 in either order then went through the microscope, a storage reload, exact retrieval and assembly. These checks include the variable grid adapter. The standalone branch still has main’s legacy excavation model.

The coordinator also tested `c16f0038` with geodes `888c6255` and appearances `642c7734` on a dedicated server. Two real Survival clients used scripted controls and assisted camera positions. Both recovered parts appeared on their own slides. The observer stayed in the comparison view while one slide remained and left it automatically when the other player removed the last piece. Both original items returned to the player with no extra drops.

All 23 standalone field GameTests passed with the locator. Two mock players tested obstruction and alternate sight lines. The first fixture needed the mock’s head to turn with its body before aiming over a slab. The corrected ray reached the edge of a surface grain, while the slab blocked the view to its center. No mark appeared. An unobstructed mark matched the same physical point with the base attached to each of four secondary sections on a Massive Reef. Native testing of the three instruments together is the next check.

## Next review

On the combined branch, check all four readers on a physical Massive Reef, recover two independently scored pieces from it and inspect them together. Compare both displayed finishes against the held originals after retrieval. Have one person mark a visible point and a second take the stroke. Check a tall study at the seam between its blocks, and verify that a real cut clears the shared mark.
