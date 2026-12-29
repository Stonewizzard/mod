# Pickaxe appearances

Work on `codex/overnight-appearances` starts from the workshop playtest at `96b4b469`. The current branch is a development build. The artist and an independent reviewer must both see a new design in game before it enters a playtest. A passing image test cannot make that judgment.

## What can be drawn

| Component | Live designs, including the original | Held for in-game inspection |
| --- | ---: | --- |
| Ancient Pickaxe Left Tip | 1 | Molten Fissure, revision 3 |
| Ancient Pickaxe Head Bridge | 1 | None |
| Ancient Pickaxe Right Tip | 1 | Ice Shard, revision 3 |
| Ancient Tool Connector | 1 | None |
| Ancient Tool Handle | 1 | None |

Bronze is the original. The separate forged iron items do not count. There are no approved additions yet. Approximately 200 distinct designs per component is a long-term goal. Only pieces that read well at inventory scale, in hand, embedded and fitted count.

## Review log

The first source sheet came from `0a94f880`. The artist and independent coordinator reviewed it on 29 December at 06:40 UTC. All ten submissions were held. The initial sources remain in that commit. The original IDs are reserved in [reserved-identities.json](../../tools/asset_sources/pickaxe-finishes/reserved-identities.json). Unreleased variants have no models in the default pack.

| ID | Slot | Decision and reason |
| --- | --- | --- |
| molten_fissure | Left tip | Held. The continuous orange line resembled tubing. Revision 3 exposes small, separate pools through chipped dark basalt. A narrow brass shoe seats it against the bridge. Check the break between the two fitted pools at native size. |
| molten_fissure | Bridge | Held. A luminous eye occupied the bearing. Rebuild it around a visible socket with a load-bearing band. |
| molten_fissure | Right tip | Held. The silhouette worked, but an orange border traced nearly the entire blade. Retain the weight and break the surface into plates. |
| molten_fissure | Connector | Held. The five-point badge and hanging ember obscured the fastening. Give the shaft a seat and show a physical fastener. |
| molten_fissure | Handle | Held. A glowing stripe left no credible hand grip. Explore a matte charred haft with wrapped leather and a ferrule. |
| ice_shard | Left tip | Held. The mirrored arrow cut and bright streak looked generic. Draw a different edge and fracture pattern. |
| ice_shard | Bridge | Held. The suspended gem lacked a structural support. Mount a smaller mineral face in a metal bearing. |
| ice_shard | Right tip | Held. The first bright slashes lost the cutting edge. A second draft looked like three bands of armor. Revision 3 keeps the riveted collar, reduces the width and cuts one spur under a narrow, cold facet. Check that it does not outweigh the opposite tip. |
| ice_shard | Connector | Held. The snowflake symbol gave no indication of how the tool fitted together. Replace it with a collar that grips both parts. |
| ice_shard | Handle | Held. Twin finials made this a wand. Establish a usable grip and one lower end cap. |

### Native item inspection

The disposable `qa-r3` client on 29 December used only stock parts plus the two revision 3 candidate tips. No other family pieces were present. A real Ingredients mouse grab placed each design and its bronze counterpart into the hotbar. The number-key shortcut resolved another left tip on the server, with one listing per component across Ingredients, Ancient Discoveries and Search. The inventory gallery below uses fixture stacks. The Survival trial uses a prepared starting inventory, anvil and camera positions. Normal clicks forge, place, strike, mine and refit the actual objects.

| Piece | What held up in game | What remains to check |
| --- | --- | --- |
| Molten Fissure, left | The brass shoe meets the bronze and iron shoulders. Two pools remain legible on the fitted blade, with a dark interruption between them through the one-second cycle. The narrow dark point recedes against blackstone. | See the full silhouette in a frame. Inspect the partly exposed blade in a Reef study. |
| Ice Shard, right | The small fastener survives at hotbar scale. A brief glint crosses two blue facets in 32 ticks. The single spur separates it from the stock wedge. | The far right point runs past the first-person edge at this field of view, as on the bronze tool. Check the whole edge in a frame and inside a study. |

The independent reviewer also found both pieces readable in the inventory, hotbar and hands. These observations apply to the exact source pixels at `1cfa1315`. Both remain out of fresh rolls pending an embedded review.

Under `/workspace/scratch/discoveries-night/appearances/qa-r3/build/client-qa/`, inspect `creative-appearance-result.json`, `result.json`, `session.mp4` and `captures/`. Start with `appearance-ingredients.png`, `appearance-pair.png`, `appearance-drop.png`, `fixture-dark-mixed.png` and `fixture-mixed-inventory.png`. The 245-second video frame is also saved as `light-mixed-from-video.png` above the test directory. A contact-sheet command overwrote that individual still. The original footage remains intact. `cycle-molten.png`, `cycle-ice.png` and `cycle-mixed.png` there show 20 consecutive native frames each.

For the anvil run, compare `fitting-tool-before.png` and `fitting-tool-and-return.png` with the matching state JSON, then `appearance-refit-inventory.png`. Eight forge strikes, four assembly strikes, one mined stone and two refit strikes left one tool with its earned XP, level and wear. The rejected replacement consumed nothing. The original field tip survived, the table tip replaced the forged right and the old right returned once. The earlier gallery wall obscured the initial third-person view. A taller stage and item frames are planned for the next recording.

## How it works

- Each regular part has one item identity. The public tab and Ingredients offer the same unrolled template. Mouse grabs select the cursor copy. Number keys and direct catalog drops are covered by the server. The existing Random Test templates still roll modifiers server-side. The plain entry receives neither quality nor modifiers.
- The saved finish is `NativeFinish`. New physical-study seals also include `FinishEdition`. The seed chooses from the exact list in that edition without touching gameplay randomness. A prior bronze seal remains valid and invalid seals fail closed. An interrupted archaeology-table study keeps its first choice on each save.
- `TipArtwork.forSample(sample).argb(x, y)` exposes the original 32×32 first-frame pixels for physical study geometry on both sides. The separate geode work uses those pixels for the new physical study. Existing fixed-pose fields have their original geometry. The independent archaeology-table illustration remains unchanged.
- Native item selectors read one string on a loose piece and one string per socket on the tool. A fitted iron component retains its original flag. Unknown visual IDs fall back to the original art without deleting provenance. Removal returns the exact original stack. A pickaxe uses five independently selected models, so adding a finish requires no combination textures.

## Author and inspect a candidate

1. Append a namespaced ID and description to [catalog.json](../../tools/asset_sources/pickaxe-finishes/catalog.json). Reserve a distinct identity. The accepted ID belongs permanently to that role and design. Never recycle earlier IDs. Keep ordinary candidates out of `editions`.
2. Add a file like [ice_shard.pixels](../../tools/asset_sources/pickaxe-finishes/ice_shard.pixels). Each character is one opaque RGB palette entry. A dot is transparent. For animation give the affected colors one RGB value per frame and provide a frame sequence starting at zero plus a frame duration in ticks. Keep every silhouette fixed.
3. Draw the loose and fitted pieces independently, for example `[left_tip 2 2]` and `[left_tip.fitted 2 1]`. Coordinates give the top-left in a native 32×32 canvas. Other roles are `bridge`, `right_tip`, `connector` and `handle`. Keep a clear border and connected clusters. Cover every required [joint](../../tools/pickaxe_appearances.py) without crossing another socket. Both silhouettes must differ from other designs for the same role.
4. Set `review` to the full proposed list for this review, keyed by role. Bronze is included automatically. Regenerate the source sheets. Start with the 16, 32 and 48 px samples in each component sheet. Compare the piece beside bronze hardware, the proposed mixed tips and forged iron, on both light and dark backgrounds. Check the large still last. Each page retains the original as a control. Use a fresh preview output directory. A normal finish run excludes every held design.
5. In a disposable copy of the source tree only, copy the preview directory's contents into `src/main/resources/assets/examplemod/`. Run the client route below. Inspect the hotbar first, then both hands against light and dark materials, dropped extrusion, the stationary joins and the full animation cycle. The gallery is an inventory fixture. The fitting route uses real placement, hammer strokes and collection. Check a real embedded face in the combined geode build separately.
6. Record the verdict and evidence for each role. For approved pieces only, append a new eligible set to `editions`, preserving every earlier edition. Keep `review` empty after acceptance. Rerun generation, balance checks and native verification. Previously issued art remains available for old seals if withdrawn from subsequent draws.

```sh
python -m pip install -r tools/requirements-assets.txt
python tools/finish_item_assets.py
python tools/pickaxe_appearances.py --preview-dir build/finish-review --sockets-dir build/socket-sheets
python tools/test_pickaxe_appearances.py
python tools/generate_workshop_materials.py --check
python tools/finish_item_assets.py --check
python tools/audit_minecraft_assets.py
python tools/test_asset_guardrails.py
ANCIENT_GAME_TESTS=field,equipment bash ./gradlew --offline build runGameTestServer
```

With the two-tip review overlay installed in the disposable tree, run `CLIENT_QA_SCOPE=appearances bash tools/client_qa/run.sh` on a 1280×720 display. Inspect the real window captures and session video under `build/client-qa/`. Keep the overlay out of the distributable build.

## Checkpoints, 29 December 2026 UTC

- 06:04 • Shared 32×32 adapter at `94656f7d`. The initial bronze left tip has 302 opaque pixels.
- 06:20 • Two preliminary animated families at `0a94f880`. These were source studies. The first review held all ten.
- 06:34 • Independent left and right sample recovery API at `d2b29308`, paired with `868aaf28` in the physical study branch.
- 06:44 • The first engineering run passed the build and all 38 field and equipment GameTests, including the actual Creative packet, direct drop, old and tampered seals, native pixel colors, a mixed assembly, save codec and refit. This run used the preliminary art.
- 06:49 • The bronze-only gate passed all four asset checks and six focused tests. The separate two-tip preview reproduced the candidate assets byte for byte. The revised field and equipment run follows below.
- 07:00 • Both revised tips passed the native Creative and Survival routes in a disposable preview. The geode agent also fitted the two exact masks without layout failures in a separate 6,144-case geometry sweep. That sweep checks space and placement only.
- 07:12 • The bronze-only build at `1cfa1315` passed all 38 field and equipment GameTests and the coordinator's private jar ledger check. This run exercised the restricted Creative and study pools. A separate combined preview of the two candidate tips passed all 39 field and equipment checks including both claim orders and 64 refits.

Next, inspect the two tips on the exposed study and in native item frames. Keep both candidates out of fresh draws until independent acceptance. Test the new hand-drawn antler grip and iron bridge separately alongside the same unmodified tips.
