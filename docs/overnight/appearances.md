# Pickaxe appearances

Work on `codex/overnight-appearances` starts from the workshop playtest at `96b4b469`. The current branch is a development build. The artist and an independent reviewer must both see a new design in game before it enters a playtest. A passing image test cannot make that judgment.

## What can be drawn

| Component | Live designs, including the original | Held for in-game inspection |
| --- | ---: | --- |
| Ancient Pickaxe Left Tip | 2 | Nephrite Adze and Knapped Obsidian |
| Ancient Pickaxe Head Bridge | 1 | Wedged Iron |
| Ancient Pickaxe Right Tip | 2 | None |
| Ancient Tool Connector | 1 | None |
| Ancient Tool Handle | 1 | Antler |

Bronze is the original. Edition 1 is the preserved bronze-only baseline. Edition 2 adds exactly **Molten Fissure on the left** and **Ice Shard on the right**, both at revision 3. The separate forged iron items do not count. Approximately 200 distinct designs per component is a long-term goal. Only pieces that read well at inventory scale, in hand, embedded and fitted count.

To try the two new looks, pull fresh **Ancient Pickaxe Left Tip** and **Ancient Pickaxe Right Tip** copies from Creative Ingredients. Each side has two equally likely appearances. Carrying a copy between slots keeps its original look. At the Ancient Anvil, use eligible scored pieces such as the existing **Random Test Left Tip** and **Random Test Right Tip** items or actual recovered parts. A plain Creative copy has no gameplay rolls.

## Review log

The first source sheet came from `0a94f880`. The artist and independent coordinator reviewed it on 29 December at 06:40 UTC. All ten submissions were held. The initial sources remain in that commit. The original IDs are reserved in [reserved-identities.json](../../tools/asset_sources/pickaxe-finishes/reserved-identities.json). Unreleased variants have no models in the default pack.

| ID | Slot | Decision and reason |
| --- | --- | --- |
| molten_fissure | Left tip | R1 held, R3 passed. The continuous orange line resembled tubing. Revision 3 exposes small, separate pools through chipped dark basalt. A narrow brass shoe seats it against the bridge. Both fitted pools remain separate in motion. |
| molten_fissure | Bridge | Held. A luminous eye occupied the bearing. Rebuild it around a visible socket with a load-bearing band. |
| molten_fissure | Right tip | Held. The silhouette worked, but an orange border traced nearly the entire blade. Retain the weight and break the surface into plates. |
| molten_fissure | Connector | Held. The five-point badge and hanging ember obscured the fastening. Give the shaft a seat and show a physical fastener. |
| molten_fissure | Handle | Held. A glowing stripe left no credible hand grip. Explore a matte charred haft with wrapped leather and a ferrule. |
| ice_shard | Left tip | Held. The mirrored arrow cut and bright streak looked generic. Draw a different edge and fracture pattern. |
| ice_shard | Bridge | Held. The suspended gem lacked a structural support. Mount a smaller mineral face in a metal bearing. |
| ice_shard | Right tip | R1 and R2 held, R3 passed. The first bright slashes lost the cutting edge. A second draft looked like three bands of armor. Revision 3 keeps the riveted collar, reduces the width and cuts one spur under a narrow, cold facet. The heavier shoulder still leaves the basalt blade legible. |
| ice_shard | Connector | Held. The snowflake symbol gave no indication of how the tool fitted together. Replace it with a collar that grips both parts. |
| ice_shard | Handle | Held. Twin finials made this a wand. Establish a usable grip and one lower end cap. |

### Native item inspection

The disposable `qa-r3` client on 29 December used only stock parts plus the two revision 3 candidate tips. No other family pieces were present. A real Ingredients mouse grab placed each design and its bronze counterpart into the hotbar. The number-key shortcut resolved another left tip on the server, with one listing per component across Ingredients, Ancient Discoveries and Search. The inventory gallery below uses fixture stacks. The Survival trial uses a prepared starting inventory, anvil and camera positions. Normal clicks forge, place, strike, mine and refit the actual objects.

| Piece | What held up in game | Study and full-tool findings |
| --- | --- | --- |
| Molten Fissure, left | The brass shoe meets the bronze and iron shoulders. Two pools remain legible on the fitted blade, with a dark interruption between them through the one-second cycle. The narrow dark point recedes against blackstone. | The lit seams, offset heel and brass shoe remain clear in the buried face. Some light-colored rim pixels project as tan steps on the underside. |
| Ice Shard, right | The small fastener survives at hotbar scale. A brief glint crosses two blue facets in 32 ticks. The single spur separates it from the stock wedge. | The far right point runs past the first-person edge at this field of view, as on the bronze tool. The full edge is visible in third person. A small dark notch appears on the projected upper rim at high magnification. |

The independent reviewer also found both pieces readable in the inventory, hotbar and hands. These observations apply to the exact source pixels at `1cfa1315`. At 07:36 UTC the coordinator recorded a private playtest pass for both after viewing the unobstructed third-person comparison, native animation and a Survival claim of each from the same Reef. The review ledger records the complete loose and fitted resource hashes beginning `3caeaaee` and `9988cdb3`, respectively. The geode team is checking the small rim projection issues separately. Inspect `/workspace/scratch/discoveries-night/coord/evidence/mixed03/combined-both-tips.png` and `detail.png` for the original observation.

Under `/workspace/scratch/discoveries-night/appearances/qa-r3/build/client-qa/`, inspect `creative-appearance-result.json`, `result.json`, `session.mp4` and `captures/`. Start with `appearance-ingredients.png`, `appearance-pair.png`, `appearance-drop.png`, `fixture-dark-mixed.png` and `fixture-mixed-inventory.png`. The 245-second video frame is also saved as `light-mixed-from-video.png` above the test directory. A contact-sheet command overwrote that individual still. The original footage remains intact. `cycle-molten.png`, `cycle-ice.png` and `cycle-mixed.png` there show 20 consecutive native frames each.

For the anvil run, compare `fitting-tool-before.png` and `fitting-tool-and-return.png` with the matching state JSON, then `appearance-refit-inventory.png`. Eight forge strikes, four assembly strikes, one mined stone and two refit strikes left one tool with its earned XP, level and wear. The rejected replacement consumed nothing. The original field tip survived, the table tip replaced the forged right and the old right returned once. The initial gallery wall obscured the third-person view. The raised stage in `qa-antler/build/client-qa/captures/fitting-front-before.png` and `fitting-front-after.png` shows the whole tool clearly.

### Additional source studies

Only the named source revision is under review. Until both inspections pass, no work in this table enters a new study or Creative draw. The originals, drafts and game proofs are kept apart under `/workspace/scratch/discoveries-night/appearances/`.

| Role and proposed ID | Revision history | Outstanding evidence |
| --- | --- | --- |
| Handle, `examplemod:antler` | R1 had a heavy palm stop and a fork that read like a slingshot. R3 established the curved grip and oxblood hide binding. R8 shortens the sawn tine and uses one warm rivet on a blackened ferrule. Compare `antler-r1.png` with `antler-r8.png`. | Check that the pale cut surface remains distinct from the wrapping against both walls and that the grip sits naturally on a complete pickaxe. |
| Bridge, `examplemod:wedged_iron` | R1 doubled the copper key into an eye-like center. R6 removed the second bright mass but the body still looked like a helmet. R10 has two open square sleeves, a shadow at the sliding shoulder and one copper wedge in the central mortise. See `wedge-r10.png`. | Check the key still reads at the socket, especially between the two revised tips. |
| Left tip, `examplemod:nephrite_adze` | R1 looked like a curved green pouch. R6 defined the ground blade, dark shoulder, peg and small nick in the cutting edge. R8 narrows the lower fitted bevel so the working point meets the edge. | Check the low-resolution edge against the stock pick and inspect a real exposed face. |
| Left tip, `examplemod:knapped_obsidian` | R1 repeated parallel bright ridges. R5 established larger pressure scars on volcanic glass with a rawhide binding. R6 had too many evenly spaced highlights. R7 keeps one short reflection and clarifies the crossed tie. | Check the glass outline against blackstone and in a dark cave, then embedded. Hold the study if the edge disappears. |

The two later left-tip candidates are isolated in `preview-left-review/left_tip-001.png`. Both passed a geometry-only sweep of 6,144 combined cases. Neither the sweep nor the sheet is a Minecraft visual review.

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

For the live pair, or with a separate review overlay installed in a disposable tree, run `CLIENT_QA_SCOPE=appearances bash tools/client_qa/run.sh` on a 1280×720 display. Inspect the real window captures and session video under `build/client-qa/`. Keep the overlay out of the distributable build.

### What the joint check proves

A loose icon and an installed part must each be connected. A fitted layer must cover the fixed contact pixels and may never overwrite another socket. The importer then checks the real assembled silhouettes for enclosed gaps. It counts their edges and corners using Euler's formula on the pixel grid. The count includes every possible combination without allocating a texture for each one. A failure identifies the specific pieces and enclosed cells. This matters for an open hook or notch where a different version of the same tip would fill the opening.

## Checkpoints, 29 December 2026 UTC

- 06:04 • Shared 32×32 adapter at `94656f7d`. The initial bronze left tip has 302 opaque pixels.
- 06:20 • Two preliminary animated families at `0a94f880`. These were source studies. The first review held all ten.
- 06:34 • Independent left and right sample recovery API at `d2b29308`, paired with `868aaf28` in the physical study branch.
- 06:44 • The first engineering run passed the build and all 38 field and equipment GameTests, including the actual Creative packet, direct drop, old and tampered seals, native pixel colors, a mixed assembly, save codec and refit. This run used the preliminary art.
- 06:49 • The bronze-only gate passed all four asset checks and six focused tests. The separate two-tip preview reproduced the candidate assets byte for byte. The revised field and equipment run follows below.
- 07:00 • Both revised tips passed the native Creative and Survival routes in a disposable preview. The geode agent also fitted the two exact masks without layout failures in a separate 6,144-case geometry sweep. That sweep checks space and placement only.
- 07:12 • The bronze-only build at `1cfa1315` passed all 38 field and equipment GameTests and the coordinator's private jar ledger check. This run exercised the restricted Creative and study pools. A separate combined preview of the two candidate tips passed all 39 field and equipment checks including both claim orders and 64 refits.
- 07:35 • Repeated the real Creative and Survival checks in a disposable hardware preview. Both candidate hardware pieces remain on hold. The first item-frame setup placed empty frames beyond the player's interaction range. The second dropped item overlapped the first.
- 07:36 • The independent reviewer admitted only the revised molten left and ice right to the private playtest. The other eight original studies and the later candidates are held separately.
- 07:38 • All 18 generated resources matched the tested two-tip preview byte for byte. Seven focused tests, all four asset checks and the independent ledger check on the source resource archive passed for exactly two additions.
- 07:43 • The joint check matched direct inspection of all 40 source assemblies in a scratch study. Ten appearance tests and all asset guardrails passed, including an intentional gap at a bridge. A timing check reused masks to simulate a large catalog. Repeated masks do not count as designs.

Next, check the corrected frame placement with actual mounted item data, compare both hardware pieces separately and together, and inspect the two other left-tip candidates under low light. Wait for a separate visual decision on each.
