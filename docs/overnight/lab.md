# Field laboratory playtest

The lab is an optional branch off physical excavation. A player can still carry a specimen home, use the same hand tools on the same faces, and recover each exposed find normally.

| Stage | Playable on main | Lab proposal | Decision the player makes |
| --- | --- | --- | --- |
| Survey | Find a deposit or choose a shell in Creative. The Survey Stand measures dense clay across one row. | Put a Strata Imager beside the placed sample. | Which side has work for my brush? |
| Excavate | Hammer bulk cover, drill edges, brush loose cover. The lens checks depth at one spot and highlights the last grains. Creature treatments stay in the field. | Watch a live surface map change with each cut. | Should I change sides, switch tools or bring a helper? |
| Examine | Collect a part with its original condition and origin when recorded. | Set two recovered pieces on a comparison microscope. | Which one should I keep for a tool or display? |
| Reconstruct | Assemble or refit with the existing equipment. | Take both pieces back unchanged. | The choice of parts and timing stays with the player. |

## Boundaries

The Archaeology Table handles older sealed artifacts and its own board. The vault Ancient Geode keeps its Cruncher interaction. Neither enters the physical imaging route. The lab has no crafting recipes, generators, processing costs, material chain, research unlocks or workshop changes. Cosmetic differences confer no mechanical benefit.

The imager can read the first exposed surface seen from the chosen side. It must never ask a specimen for a reward, profile, name, seed, hidden depth or claim. Surface measurements belong to the current view only. The study continues to own every cut, treatment, pose and independent score.

## Strata Imager

Find **Strata Imager** beside the Survey Stand in the regular Ancient Discoveries tab or use `/give @s examplemod:strata_imager`. It is also in Functional Blocks. No operator setting is required for Creative search.

1. Put two full supports side by side, with one farther away from you. The near support gets the imager. Face the far support as you place it, so the screen faces you. Put **Reef Ancient Geode** directly behind it, at the same height. The Survey Stand can serve as the geode support.
2. Empty both hands. Tap the imager for a top view. The edge nearest the console appears at the bottom. The sliding head follows the scan line. Blue bands follow surface contours. Amber stripes mark places where the current brush action can succeed. The count shows possible targets. One stroke may clear several of them.
3. Brush an amber patch on the actual geode. Compare the changed pattern. Tap the imager again to cycle near, right, far and left faces, each seen from outside looking in, then the top again. The five keys at the left select those views directly, starting with the top view. The chosen key lights up. Sneak-use the imager with empty hands to park it.
4. Pack the geode mid-study using its normal controls. The display should go dark. Put it back and the same view follows the saved cuts. A different specimen gets its own reading. For a Big or Massive sample, any section directly behind the instrument can link to its owner. Keep the imager outside the planned footprint.

The brush guidance comes from the current excavation preview. A target can include an exposed edge that brushes nearby grains. It does not grant reach or clear material for you. A view shows the geode's exposed surface from that direction, regardless of other blocks around it. Leave room to reach it. A missing, sealed or fully excavated specimen parks the carriage. Only orientation and the view selector persist. The client reads a fresh map when either changes or the study replaces its immutable volume. The lab stores no inventory, profile, or copy of the study.

## Reproduction and integration

- Run `python3 tools/generate_lab_models.py --check` to check the generated item, block, loot and facing models. The generator validates nonintersecting solids inside the one occupied cell. Its cuboids use vanilla material tiles and automatic model-space UVs.
- Run `ANCIENT_GAME_TESTS=field ./gradlew --offline runGameTestServer`. The `examplemod:strata_imager` test covers an active Reef cap, brush projections, sealed and absent samples, permission and hand checks, the five keys in four orientations, replacement, packing data, a state and block-entity round trip, a hidden void, exactly one instrument drop, and reads via secondary sections on both larger footprints.
- Set `CLIENT_QA_SCOPE=lab` for `tools/client_qa/run.sh` in the [native client harness](../REAL_CLIENT_QA.md). A disposable Survival fixture supplies a two-block counter, imager, sealed Reef, brush, iron ingot and camera positions. OS input places the imager and Reef, switches on the top view, brushes one indicated point, checks the new target count, selects another view, picks up the specimen and returns it. Inspect the real window captures in `build/client-qa/captures/lab-*.png` alongside `result.json`.
- The standalone source targets the existing fixed-width excavation grid, whose variable height includes additional layers. When combining with the new geode grid, the three accessors in `LabSurface` should use `volume.width()`, `volume.at(x, y, z)` and `volume.brushTarget(hit, face)`. The mapper uses the actual dimensions and steps inward with `volume.adjacent`. Do not change study ownership or persist a second copy of any find.

## Checkpoint on 29 December

The imager is implemented on the standalone lab branch. All 21 field GameTests passed. The four existing asset checks and the laboratory model check passed. The new test uses the current single-owner samples and legacy variable-height Reef. Combined physical-grid and multiplayer trials are still pending. Native window review is queued.

## Next review

Verify the combined reader against independently scored finds, including a claim followed by packing mid-excavation. Check both sample sizes and visibility of the illuminated selector under a roof. Before adding another station, test whether a side-by-side microscope would help distinguish original excavation condition from current restored quality. Unscored parts should say that the record is missing. No additional lab instrument is implemented in this pass.
