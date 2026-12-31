# Pickaxe appearances

Work on `codex/overnight-appearances` starts from the workshop playtest at `96b4b469`. The current branch is a development build. The agent drawing the art and a second agent reviewing it independently must both inspect the actual game before a new design enters a private playtest. A passing image test cannot make that judgment. The player retains the final say on the art.

## What can be drawn

| Component | Live designs, including the original | Held for in-game inspection |
| --- | ---: | --- |
| Ancient Pickaxe Left Tip | 200 | None |
| Ancient Pickaxe Head Bridge | 200 | None |
| Ancient Pickaxe Right Tip | 200 | None |
| Ancient Tool Connector | 200 | None |
| Ancient Tool Handle | 200 | None |

Bronze is the original. Edition 1 is the preserved bronze-only baseline. Edition 2 adds **Molten Fissure on the left** and **Ice Shard on the right**, both at revision 3. Edition 3 keeps those and adds **Wedged Iron for the bridge** and **Antler for the handle**. Edition 4 adds **Pinned Clevis for the connector**. Edition 5 keeps these and adds **Nephrite Adze, Knapped Obsidian and Amber Fern** on the left. Edition 6 adds **Chisel Tusk and Jasper Chisel** on the right. Edition 7 adds **Linen Ash** for the handle. Edition 8 adds **Bound Saddle** for the bridge and **Split Collet** for the connector. Edition 9 adds **Survey Hammer** for the left tip. Edition 10 adds **Gilt Yoke** for the bridge, **Flanged Socket** for the connector and **Sharkskin Crook** for the handle. Edition 10 allowed 1,536 combinations. The separate forged iron items do not count. The catalog has reached 200 designs for every component. Only pieces that read well at inventory scale, in hand, embedded where applicable and fitted count.

To try the new looks, pull fresh tips, bridges, connectors or handles from Creative Ingredients. Each design in its slot has the same chance of appearing. Carrying a copy between slots keeps its original look. At the Ancient Anvil, use eligible scored pieces such as the existing **Random Test Left Tip** and **Random Test Right Tip** items or actual recovered parts. A plain Creative copy has no gameplay rolls.

### Current pool

Edition 17 has 1,000 live components including bronze, allowing 320,000,000,000 combinations. The additions since edition 10 are cosmetic. The artist and a second reviewer inspected the loose and fitted items in a disposable Minecraft client. The trials used prepared inventories, mixed assemblies, daylight and cave lighting. Tip reviews also used fully exposed Reef specimens with simulated excavation. The table counts only approved designs. The ordered lists in `pickaxe_finish_editions.json` preserve the pools used for earlier discoveries.

### Inventory review

Use the 32 × 32 loose item for inventory, drops and the exposed tip art. Inspect it separately from the fitted layer. In particular, Murex Shell uses stepped pink ribs and Gilt Yoke has square brass straps. Their fitted layers retain the same shape and colors. Watch for disconnected shadows and letter-shaped outlines at hotbar size. Check the brass and stone boundaries in both hands and against the dark wall.

The client checks cover the individual pieces and selected assemblies. The joint test covers every combination with the native masks. In first person, some lower grips and the outermost right edges extend outside the viewport. The existing Amber Fern tip can also leave a small visible opening against some bridge shoulders in the angled view, including Bound Saddle.

### Edition 10 hardware

The Gilt Yoke has two brass straps across a blue steel arch. The red wedge on the Flanged Socket sits between the arch and the brass ferrule on the Sharkskin Crook. Follow the two pins down the teal grip to the curved blackwood heel. Each piece can appear independently. Earlier sealed finds keep their original appearance pools.

For the three-piece comparison, set `QA_FINISHES=examplemod:gilt_yoke,examplemod:flanged_socket,examplemod:sharkskin_crook` on the appearances client run below. In `fixture-frames-flanged_socket.png`, compare the connector on a bronze tool, with the mixed tips, and finally with both new neighbors. The loose items use the existing Creative entries.

### Check the Reconstruction Table preview

In Creative with commands enabled or server operator permission, turn on **Options → Controls → Operator Items Tab**. Open **Ancient Discoveries Testing** (pickaxe icon) for the **Reconstruction Table** and **Random Test** parts. Ordinary parts stay in **Ingredients** with the option off.

1. Pull the five ordinary pickaxe parts from Creative Ingredients. For the mixed example, keep Molten Fissure on the left and Ice Shard on the right. Pick up an additional Jasper Chisel right tip.
2. Open a Reconstruction Table, select Pickaxe and shift-click all five parts into the blueprint. At 5/5, the gold **Preview** label and a full-color tool replace the faint stock icon. Clicking the icon should leave the cursor empty and the five pieces in place.
3. Switch to Sword to see the spare-parts warning. Switch back, remove the ice tip and check for the pale 4/5 blueprint. Install Jasper Chisel. Only the right blade should change between completed previews, apart from the pulsing lava.
4. Click **Assemble** once. The label becomes **Result**. Collect the tool and compare its hotbar and held views with the preview. Ordinary draws still have no modifiers. Scored, recovered parts keep the existing quality calculation.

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

The independent reviewer also found both pieces readable in the inventory, hotbar and hands. These observations apply to the exact source pixels at `1cfa1315`. At 07:36 UTC the coordinator recorded a private playtest pass for both after viewing the unobstructed third-person comparison, native animation and a Survival claim of each from the same Reef. The review ledger records the complete loose and fitted resource hashes beginning `3caeaaee` and `9988cdb3`, respectively. The later rim trial below checked these projection issues separately. Inspect `/workspace/scratch/discoveries-night/coord/evidence/mixed03/combined-both-tips.png` and `detail.png` for the original observation.

Under `/workspace/scratch/discoveries-night/appearances/qa-r3/build/client-qa/`, inspect `creative-appearance-result.json`, `result.json`, `session.mp4` and `captures/`. Start with `appearance-ingredients.png`, `appearance-pair.png`, `appearance-drop.png`, `fixture-dark-mixed.png` and `fixture-mixed-inventory.png`. The 245-second video frame is also saved as `light-mixed-from-video.png` above the test directory. A contact-sheet command overwrote that individual still. The original footage remains intact. `cycle-molten.png`, `cycle-ice.png` and `cycle-mixed.png` there show 20 consecutive native frames each.

For the anvil run, compare `fitting-tool-before.png` and `fitting-tool-and-return.png` with the matching state JSON, then `appearance-refit-inventory.png`. Eight forge strikes, four assembly strikes, one mined stone and two refit strikes left one tool with its earned XP, level and wear. The rejected replacement consumed nothing. The original field tip survived, the table tip replaced the forged right and the old right returned once. The initial gallery wall obscured the third-person view. The raised stage in `qa-antler/build/client-qa/captures/fitting-front-before.png` and `fitting-front-after.png` shows the whole tool clearly.

### Hardware review

Two hardware revisions passed independent inspection at 07:59 UTC. The corresponding loose and fitted resource hashes start with `635df8d5` for the handle and `e4020e18` for the bridge. The full ledger is with the coordinator. The four admitted designs in edition 3 match the actual preview sprites and animation metadata byte for byte.

| Piece | Rejected studies | What changed and what survived in game |
| --- | --- | --- |
| Antler, handle | R1 had a heavy palm stop and a fork that read like a slingshot. R3 established the curved grip and oxblood hide binding. | R8 shortens the sawn tine and uses one warm rivet on a blackened ferrule. The sawn face is small when fitted, but the pale spur, dark hide and palm stop remain distinct on both mounted tools. |
| Wedged Iron, bridge | R1 doubled the copper key into an eye-like center. R6 removed the second bright mass but the body still looked like a helmet. | R10 has two open square sleeves, a shadow at the sliding shoulder and one copper wedge in the central mortise. The key survives between the warm and cold tips. Low light softens its color. |
| Pinned Clevis, connector | R1 resembled a helmet. R7 read as a slipper and R8 as a horseshoe. | R13 squares one gripping toe and runs a brass cross-pin between the jaws. The open end can look like a magnet when loose. The pin singles out the seat on bronze and remains visible in a dark cave. At a distance the neck blends with the iron bridge. |

Inspect `qa-left/build/client-qa/captures/` under the scratch directory above. The first two slots of `fixture-frames-wedged_iron.png` show stock and the two new tips. The third adds the new bridge. In `fixture-frames-antler.png`, the first frame has just the two tips, the middle one adds the handle, and the last shows all four changes. The frames hold actual assembled stacks. The script reads each frame's five appearance strings after the player's right click. The corrected drops are separated on the ground. The six-candidate review also includes two other left-tip studies that remain outside the edition.

The coordinator admitted Pinned Clevis R13 at 08:51 UTC. Its resource hash starts with `f21a80f8`. Under `qa-hook/build/client-qa/`, compare `captures/fixture-frames-pinned_clevis.png` with `mounted-pinned_clevis.json`. The left frame shows stock plus the new collar. The middle adds both revised tips. The right includes the iron bridge and antler handle. Look at `fixture-light-complete-connector.png` and `fixture-cave-complete-connector.png` for the seating on this last combination. The first is a daylight view. The second had sky light 0 and block light 5.

Five gallery stills caught an arm movement even after the camera waited for four raised frames. Keep the original stills for comparison. The unaltered footage in `session.mp4` shows the raised tool at 326.0 seconds for the dark control, 357.8 for the pale pry hook, 406.0 for dark amber, 514.0 for the fully fitted dark collar, and 521.7 for the pale collar with mixed tips. These frames are also in `hook-motion/` above the QA tree.

### Alternate tips

The coordinator and creator inspected the three new left tips on the item wall, in low light and on the exposed Reef. Their approved loose and fitted hashes begin with `0292169e` for Nephrite, `d5825ad9` for Knapped and `31dbfe54` for Amber. Compare the pair views with the matching embedded close-ups under `/workspace/scratch/discoveries-night/coord/evidence/rim13/`. Each pair shows the new blade next to Ice Shard. Check `legacy-diagonal-3.png` there for the old layout. Its thick staircase is unchanged. The heavy striping on the narrow face is gone, though a faint stripe remains where bronze meets jade.

The three passes apply only to the named revisions. The originals, drafts and game proofs are kept apart under `/workspace/scratch/discoveries-night/appearances/`.

| Role and ID | Revision history | Verdict |
| --- | --- | --- |
| Left tip, `examplemod:nephrite_adze` | R1 looked like a curved green pouch. R6 defined the ground blade, dark shoulder, peg and small nick in the cutting edge. R8 narrows the lower fitted bevel so the working point meets the edge. | R8 passed. The bevel survives against blackstone, in a frame and by a soul lantern. The revised rim removes the doubled lower edge on the exposed head. The old geometry remains more angular. |
| Left tip, `examplemod:knapped_obsidian` | R1 repeated parallel bright ridges. R5 introduced broader pressure scars and crossed hide lacing. R7 lost the point against deepslate at block light 5 and sky light 0. The independent reviewer agreed to hold it. R8 brightened too much of the blade. | R9 passed. The interrupted fracture extends to the point in the same cave and on the pale wall. The newer `qa-hook` stills show the hand raised. The lashing and narrow purple edge remain legible in the exposed study. |
| Left tip, `examplemod:pry_hook` | R10 gave the hooked jaw a conspicuous round rivet and it read as an eye. R12 replaces the brow with a flat sleeve and a muted copper key. | R12 held. On quartz the jaw reads clearly. In a cave it almost disappears. A tiny bright chip floats above the buried blade. R15 opens the notch. R16 carries the inside bevel into the shank. R16 held. In a frame the gap is narrow. In the raised hand, the extrusion almost closes the gap against the shaft. The inside edge remains too dark in a cave. R30 narrows the jaw and continues the ground bevel. Rejected. It reads well on the wall and still appears to touch the shaft against quartz in the raised hand. The tiny return disappears in cave light. |
| Left tip, `examplemod:amber_fern` | R1 looked like another lava vein. R4 placed a sprig in honey-colored amber behind a gray cutting spine. R7 simplifies the smaller fitted inclusion. | R7 passed. The forked inclusion remains visible in hand and in the frame. The fitted iron lip is blunt at the smallest scale. The very end fades into the study wall from above, but the fossil and gray spine are recognizable. |
| Right tip, `examplemod:chisel_tusk` | R1 looked like a banana. R3 had a credible long tooth but lost its point at hotbar size. R5 curved the tip inward. R7 adds an iron lip around the copper key and a small chip on the return bevel. | R7 passed. The steel seat separates the ivory from a quartz wall. Its mounted return survives the iron wedge and the dark outline recedes against blackstone. The first-person pose clips the far point as on the original. |
| Right tip, `examplemod:jasper_chisel` | R1 resembled meat. R4 split into two legs. R8 gave the shoulder a bright cuff. R10 sharpened the return and R11 overlit the pale quartz intrusion. R16 had a blocky jaw over the slot. R17 fits a low iron back over a single broken mineral band. | R17 passed. The small face is clearly red beside the dark lava tip. On the wood mount the last few pixels blend into the frame. The metal back and pale intrusion stand apart against quartz and at block light 5. |

Under `qa-stone/build/client-qa/captures/`, look first at `appearance-ingredients.png`, then both `fixture-frames-*.png` images and the corresponding `mounted-*.json` records one folder above. `fixture-light-mixed-pry_hook.png` shows the tight return gap. Compare `fixture-cave-mixed-pry_hook.png` and `fixture-quartz-jasper_chisel.png` against the standard mounts. In the original session video, the dropped items turn from 244.9 and 254.2 seconds onward. The controlled hand test records both the active slot and the rendered art. It waits for the equip and swing movements to finish and rechecks the photographed pose. If either moves, it saves the transition and retries.

In the separate `coord/gallery-19/build/client-qa/captures/` test, compare each `gallery-*-flat-pair.png` and `gallery-*-inclined-pair.png` with the matching `detail` view. This was a staged field with six live seeds and simulated excavation. The ivory bevel and inset pin are clear in the flatter Tusk case at seed 1357. Seen nearly edge-on at seed 12, the tip merges into its dark backing and one horizontal step cuts across the shoulder. Jasper’s uninterrupted red edge and pale mineral band are clear at seed 387. Both remain visible at the steeper angle at seed 396. Both reviewers approved these two right tips for private testing. The ledger records hashes beginning `25fe2b98` for Chisel Tusk and `2787aeb9` for Jasper Chisel. Pry Hook R16 has a continuous return at seed 661 but a detached-looking bright patch at seed 126. Keep that revision out.

Nephrite and the earlier glass mask passed 6,144 geometry checks. Pry Hook and Amber Fern passed 1,024 layouts and 16 assisted replays. The isolated tusk trial exercised it against all six current left silhouettes in 1,024 layouts and 24 assisted replays. These checks cover space and access. They cannot approve art.

The **Survey Hammer** left tip (`examplemod:survey_hammer`) passed at R13. R1 and R6 flared into axe-like cutting edges. R10 still had a bright, sharp lip. R13 shortens the poll and shows a separate striking plane, a dark heel and a brass collar. Beside the long turquoise original it reads as a short counterweight. It is lighter than the broad Jasper Chisel but the square working face stays clear. At cave light 5 the underside recedes into shadow while the chamfer catches light. Both reviewers approved the exact loose and fitted pair at hash `db213996`.

Compare `qa-survey/build/client-qa/captures/fixture-frames-survey_hammer.png` with `fixture-quartz-survey_hammer.png`. From left to right the blade faces the bronze original, Jasper Chisel, then Jasper on Wedged Iron. The mixed inventory shows all 20 bridge and right-tip combinations including forged iron. The rotating drop at 261.2–263 seconds shows the square impact plane on both sides. The crosshair covers part of the shank. See `survey-motion/` for the recording crops.

In `coord/gallery-28/build/client-qa/captures/`, open the two `gallery-survey_hammer-*-pair.png` views and the corresponding detail stills. The staged study used simulated excavation. At seed 661 the square face is nearly horizontal. At seed 126 it tilts and the two bright corners look like small studs in the close-up. Both remain attached to the bevel. The squared steel body and brass ring read clearly at working distance in both poses.

### Second hardware studies

| Slot and ID | Revision history and verdict |
| --- | --- |
| Handle, `examplemod:linen_ash` | R12 passed. R1 had a bulky heel. A loose fabric end on R6 read as another antler tine. R8 folds it back under the upper turn. R10 cut too straight across the grip. R12 retains the diagonal tuck and shows the lower edge when fitted. The fitted wrap remains visible from the hotbar. A held pick clips its heel, which is fully visible in the frame. |
| Bridge, `examplemod:bound_saddle` | R21 passed. R1 looked like a hat with a slash. R3 looked like a parcel. Both overlapped the right tip. R5 has two open jaws and an oxidized bearing. R6 put a bright, distracting spot at the lower fastening. R10 tucks the leather tail under the socket lip. Its installed outline shares 51 of 54 combined pixels with Wedged Iron. R16 lowers the crown into a flat binding seat. Both reviewers read the red fastening in a frame. Rejected. Small open notches on both sides of the upper seat admitted slivers of the quartz wall. R17 collided with the stock right tip. R18 closed both upper gaps but shared 47 of 50 positions with bronze. R19 left a new step beside two tips. R20 added a distracting dot. R21 keeps the cap low and steps the seat inward instead. Both shoulders now meet the blades cleanly against quartz. The folded red binding remains visible across the pale jaws in the hand and on the wall. |
| Connector, `examplemod:split_collet` | R15 passed. R1 looked like a beak. R6 had a projecting pin and R7 read as a mitten. Early splits clipped the bridge or trapped gaps. R13 had a thin fitted neck. R15 retains the split down to two steel feet beneath a square eye. The pale rim meets the shaft cleanly against quartz. In shadow the loose socket is hard to see, but the copper key and green patina still separate the jaws when fitted. |

In `qa-ash/build/client-qa/captures/`, compare `appearance-ingredients.png` with `fixture-mixed-inventory-linen_ash.png`, then inspect `fixture-frames-linen_ash.png` and `fixture-quartz-linen_ash.png`. The left tool is the two-tip control. The middle introduces the new handle. The right also uses the rejected R16 bridge. The fitted wrap retains the lower fold in both mounted views. A crosshair partly obscures the loose heel in the rotating drop at 216–218 seconds. The team approved Linen Ash R12 at hash `d0e4dcf5`. This gallery also used a provisional left hook. The hook and the R16 bridge stayed out of the catalog.

Both reviewers approved Bound Saddle R21 at `c257a4bf` and Split Collet R15 at `8d24f08d`. In `qa-collet/build/client-qa/captures/`, compare `fixture-frames-bound_saddle.png` with `fixture-quartz-bound_saddle.png` and the equivalent two `split_collet` views. Each row has three actual assembled tools. The rightmost mixed assembly shows how the new jaws and binding sit over the key. Compare `fixture-cave-complete-connector.png` for the low-light view. The dropped bridge turns at 269 seconds in the session recording, the collet at 278 seconds.

The two `fixture-mixed-inventory-*.png` stills include all 20 pairs of regular tips on the new bridge, ten more pairs with a forged tip and 16 bridge and handle combinations on the new connector. At GUI scale 3 the game draws each 32 × 32 icon in a 48 × 48 slot. Across the 46 tools, all 47,104 samples away from texel boundaries matched the assembled source. At boundaries, 74 pixels in 17 slots showed the inventory background along a fitted joint, including some with Wedged Iron or a forged component. This occasional hairline is separate from the earlier R16 notches. The mounted and held tools kept the revised shoulders intact. See `collet-samples.log` for the inventory observations.

### Inventory seams at GUI scale 3

When a 32 × 32 texture fills 48 × 48 pixels, some screen pixels sample exactly on a texture boundary. Two neighboring layers can both round toward a transparent pixel. Each of the 24 fitted models now moves left and up by a hundredth of a model unit in the GUI. The shared `display.gui.translation` value is `[-0.01, 0.01, 0]`. This also makes the choice between two valid neighbors consistent. Loose models, the held tool, drops, textures, animation and saved items are unchanged.

In the disposable `qa-offset9/build/client-qa/captures/` gallery, compare `e9-original-05-3.png` with `e9-offset-05-3.png` for Molten Fissure and Ice Shard. Page 00 uses the original tips and page 23 uses Survey Hammer and Jasper Chisel. Each page shows all 27 hardware combinations. Compare `e9-hotbar-original-1.png` with `e9-hotbar-offset-1.png`, then repeat at scales 2 and 3. Both reviewers saw a continuous neck and distinct pin on Split Collet at scale 3. The smallest hotbar still loses the tiny copper highlight.

The 48 × 48 trial used all 648 regular combinations plus 54 examples with forged iron. All 1,617,408 pixels across the 702 adjusted icons matched the assembled artwork. Each of the 648 connector substitutions changed exactly the expected 74–75 pixels. Checks of all 648 bridge and 648 handle substitutions also passed. At GUI scales 1 and 2, 81 icons per scale matched before and after the adjustment. The foregrounds of nine adjusted hotbar tools matched at all three scales. These are native screenshots on the test machine's software renderer. Other graphics drivers and resource packs remain untested.

We excluded all 27 controls in `e9-original-01-3.png`. The capture after resizing still showed the preceding bronze page, and the recording showed the requested ice page immediately afterward. In the remaining 675 original controls, 271 tools had a total of 1,110 pixels that matched none of the neighboring samples. See `offset9-check.log`, `offset9-sockets.log`, `offset9-motion/` and `offset9-views/` in the appearances scratch directory.

## How it works

- Each regular part has one item identity. The public tab and Ingredients offer the same unrolled template. Mouse grabs select the cursor copy. Number keys and direct catalog drops are covered by the server. The existing Random Test templates still roll modifiers server-side. The plain entry receives neither quality nor modifiers.
- The saved finish is `NativeFinish`. New physical-study seals also include `FinishEdition`. The seed chooses from the exact list in that edition without touching gameplay randomness. A prior bronze seal remains valid and invalid seals fail closed. An interrupted archaeology-table study keeps its first choice on each save.
- An individual sample has excavation volume version 1. Its appearance seal has its own version. Both recovery paths reject a version 2 outer study record even if a copied seal and modifier rolls remain at its root.
- `TipArtwork.forSample(sample).argb(x, y)` exposes the original 32×32 first-frame pixels for physical study geometry on both sides. The separate geode work uses those pixels for the new physical study. Existing fixed-pose fields have their original geometry. The independent archaeology-table illustration remains unchanged.
- Native item selectors read one string on a loose piece and one string per socket on the tool. A fitted iron component retains its original flag. Unknown visual IDs fall back to the original art without deleting provenance. Removal returns the exact original stack. A pickaxe uses five independently selected models, so adding a finish requires no combination textures.
- The Reconstruction Table draws a client-only preview when all five pickaxe slots are valid and the result is empty. It reads the same saved finish IDs as assembly and caches the icon until an input’s custom data changes. It never inserts a stack or rolls stats. The existing **Assemble** action still creates the only output. Other patterns and incomplete blueprints retain their existing icons.

### Native Reconstruction Table evidence

The disposable `qa-table` client used edition 6 and the two proposed screen classes. Open `build/client-qa/captures/table-02-blueprint.png`, then `table-02a-spare.png`, `table-02b-incomplete.png`, `table-02c-updated.png`, `table-03-assembled.png` and `table-04-held.png`. The first run missed the Shift modifier on the second click. Its cursor still held the bridge. The test driver then waited for rendered frames around each Shift press and release. On the retry all six transfers used Shift. All five ordinary inputs read unscored and the preview click yielded nothing. The replacement changed the displayed right tip before assembly.

The first 48 × 48 preview matched all 721 foreground pixels of the independently assembled Molten Fissure and Ice Shard control in `coord/evidence/mixed09/table-03-assembled.png`. The Jasper preview matched all 768 foreground pixels of its actual output. Both comparisons happened to show the same animation frame in each pair. The incomplete slot restored the prior pale icon exactly. See `table-validation.log`, `table-source-samples.log` and `table-before-after-output.png` in the appearances scratch directory. These checks use real client screenshots. The separate layout comparison used recorded drawing commands.

## Author and inspect a candidate

### Start with a pair of PNG drawings

Draw the loose icon on a 32 × 32 transparent canvas. Draw the fitted piece on its own 32 × 32 canvas aligned with the complete pickaxe. Keep both at native size. Use the current `textures/item/fittings/ancient_left_tip.png` as a positioning reference for a new left tip. Turn off smoothing and leave at least one clear pixel around the art. Use fully opaque colors inside the silhouette.

Run the optional importer with your own two paths, one new ID and a short description of the material and fastening. This example uses an illustrative name.

```sh
python tools/import_pickaxe_finish.py left_tip examplemod:river_stone \
  drawings/loose.png drawings/fitted.png \
  --description "A water-worn stone blade with a pegged ash socket."
```

Open `build/pickaxe-imports/river_stone/left_tip-001.png` and any following pages. The new row is marked **held**. Look first at the smallest icons. The folder also contains `river_stone.pixels` and `entry.json`. The importer never adds a design to the catalog or changes the jar. A second run with the same name refuses to overwrite the first. Use `--output build/second-review` for a revision.

For animation, stack 32 × 32 frames vertically in each PNG. Adjacent `.png.mcmeta` files can specify integer `frames` and `frametime`. If omitted, strips run top to bottom at one tick per frame. The two moving drawings must share a sequence. Either drawing may stay still. The converter checks that every frame keeps its own silhouette. It preserves every visible color and the entire alpha mask, discarding only invisible RGB under completely transparent pixels. The hand-editable grid can represent 90 distinct color sequences across the two drawings. Extra colors, partial alpha, scaling, changing outlines, unsupported timing and mismatched sockets fail the import.

For a candidate worth testing, prepare a separate preview from the importer folder. Give each attempt a new destination. To compare multiple proposals together, pass another `--proposal` for each folder.

```sh
python tools/pickaxe_appearances.py \
  --proposal build/pickaxe-imports/river_stone \
  --preview-dir build/river-stone-trial \
  --sockets-dir build/river-stone-review \
  --compare-dir build/river-stone-comparisons
```

This stages the current live choices plus the named proposals. It leaves the catalog, published editions and stock artwork untouched. A separate text-grid `review` list has no effect on a named trial. The combined check catches conflicting IDs, copied silhouettes and collisions between proposals for adjacent sockets.

Open `build/river-stone-comparisons/` first. Each optional comparison page shows the nearest loose shape and fitted shape in that slot and the nearest loose shape in another slot. Only the overlap map centers, mirrors or turns a loose outline. The assembled views use the original positions and colors. The fraction counts shared pixels out of the area occupied by either shape. A fixed contact can account for much of a small connector. Check whether the construction is really different, including the tiny fitted region. Reject a recolor, reflected copy or token trim change even if every technical check passed. Without proposals, `--compare-dir` writes one page per non-stock component.

For a blade or bridge, check the **Upper seams** strip too. It counts neighboring designs that leave a single transparent column between two different parts in rows 1 through 5 of the 32 × 32 artwork. The top left is (0,0). Two backgrounds show the fitted neighbors with the most such pixels, and the strip lists up to five example coordinates. Forged iron has the same outline as bronze. An intentional step, such as the left rim of Wedged Iron, can read well in game. Two narrow slots on Bound Saddle R16 instead let light through both shoulders. Check the item against pale blocks in hand and in a frame before deciding.

Inspect the small comparisons in `build/river-stone-review/`. Then use `build/river-stone-trial/` as the preview directory in step 5 below. Only after both in-game inspections pass, copy the approved `.pixels` file into the source folder, append the object from `entry.json` to `entries` and continue at step 6. Every change to the artwork calls for a new review.

### Start with a text grid or prepare the review

1. Append a namespaced ID and description to [catalog.json](../../tools/asset_sources/pickaxe-finishes/catalog.json). Reserve a distinct identity. The accepted ID belongs permanently to that role and design. Never recycle earlier IDs. The suffix `_fitted` is reserved for the installed sprite. Keep ordinary candidates out of `editions`.
2. Add a file like [ice_shard.pixels](../../tools/asset_sources/pickaxe-finishes/ice_shard.pixels). Each character is one opaque RGB palette entry. A dot is transparent. For animation give the affected colors one RGB value per frame. Supply `frames` as an integer sequence beginning at zero and covering each frame at least once. Set `frametime` in whole ticks. Keep every silhouette fixed.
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

For the live set, or with a separate review overlay installed in a disposable tree, run `CLIENT_QA_SCOPE=appearances bash tools/client_qa/run.sh` on a 1280×720 display. Inspect the real window captures and session video under `build/client-qa/`. Each run reserves comparison slots for stock, Molten Fissure and Ice Shard. By default, it picks at most four additional designs, starting with the latest choices across roles. The console and `omittedFromDefaultPlan` in `creative-appearance-result.json` identify which ones still need a run. To choose the entries yourself, set `QA_FINISHES` to a comma-separated list of at most four extra IDs per trial. Use the item path as a prefix to distinguish a shared ID, such as `ancient_tool_handle/examplemod:antler`. Keep the overlay out of the distributable build.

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
- 07:59 • The six-candidate client passed Creative, 12 verified frame insertions, low-light fixtures and real Survival assembly and refit. Two hardware designs passed independent inspection. Nephrite awaits an embedded view and the first obsidian test needs revision.
- 08:00 • Edition 3 passed ten focused tests, all four asset checks and the independent source archive check. The active set contains only the four individually reviewed revisions and stock parts.
- 08:04 • Thirteen importer tests and all four asset checks passed. The added controls cover duplicate JSON keys, filenames that collide with fitted sprites, bad frame sequences, stale animation metadata and withdrawal without losing old art.
- 08:14 • The combined Reef gallery showed the jade bevel, glass lashing, return jaw and amber inclusion from above. Pale steps appeared beyond dark contours in close views. Hold these alternatives until the combined renderer comparison.
- 08:23 • Sixteen tests and the four asset checks passed. The PNG importer reproduced every frame of both active animations and the two static fittings. A separate round trip through all three paired proposals for Pry Hook, Pinned Clevis and Chisel Tusk reproduced their six PNGs byte for byte in the review output. All six were absent from the default output.
- 08:26 • The standalone edition 3 build passed all 38 field and equipment GameTests. Both tip recovery entry points rejected a copied version 2 study wrapper with valid root rolls. The completed version 1 control paid normally. The independent jar check matched all four reviewed additions, each socket and the complete geode pixel table.
- 08:51 • The separate clevis and left-tip gallery passed real Creative draws, 12 frame insertions, Survival forging, a stone break and a refit. Five stills required inspection of adjacent frames from the actual recording. Pinned Clevis alone passed both reviews for the next private edition.
- 08:54 • Edition 4 passed 16 focused tests and all four asset checks. The independent source resource check matched all five approved hashes. Both new models and both sprites matched the clevis preview byte for byte.
- 08:59 • The revised projected rim passed the private comparison for Jade, Knapped and Amber. Edition 5 passed all 16 focused tests, four asset checks and independent source archive verification for exactly eight reviewed additions. Pry Hook and both right studies remain outside all five editions.
- 09:16 • The private ivory study passed Creative pulls and a Survival forge and refit. All 25 dark, light and cave stills had a raised hand at capture. Three assembled tools stayed legible on pale quartz in `qa-tusk/build/client-qa/captures/fixture-quartz-chisel_tusk.png`. The first dropped still was edge-on. The native recording shows opposite sides at 255.1 and 257.2 seconds.
- 09:21 • The opt-in batch preview passed all 18 focused tests and all four asset checks. Reimporting the latest Pry Hook, Chisel Tusk and Jasper Chisel PNG pairs reproduced every byte of the 57-resource hand-staged overlay, including all native tip pixels. The eight approved additions remain the entire public source catalog.
- 09:35 • The separate Pry Hook R16 and Jasper Chisel R17 gallery passed Ingredients grabs, a hotbar shortcut, all six real frame insertions and a Survival forge and refit. All 33 posed hand captures had at least five settled rendered frames. Nine cave captures had block light 5 and no skylight. The creator held Pry Hook. Neither blade is live. Twenty focused tests passed including bounded gallery selection and handling IDs shared across item types.
- 09:41 • Reviewed both exposed orientations of all three held blades and the native rotation recordings. The revised Pry Hook R30 separately passed 52 assisted excavation replays using its provisional mask. These are geometry checks only.
- 09:51 • The edition 5 build passed all 38 equipment and field GameTests, 20 focused tests and all four asset checks. Seed 1 paid bronze in edition 1, Molten Fissure in editions 2–4 and Amber Fern in edition 5 after save and reload. Replacing the edition 4 selection with the newer draw failed recovery. The coordinator's jar check matched all eight approved hashes and all native tip pixels.
- 09:52 • The optional shape comparison passed 22 focused tests and the four asset checks. It caught a deliberately mirrored, offset and recolored outline in a test. Reviewing the three pending proposals produced three comparison pages and left all 57 disposable preview resources byte-identical. These pages give reviewers visual references only.
- 09:57 • Edition 6 adds only the approved Chisel Tusk R7 and Jasper Chisel R17. The eight new sprites and models matched the native review files exactly. All previous editions, left tips and hardware lists are unchanged. All 22 focused tests, four asset checks and the private resource archive review passed for all ten additions.
- 10:18 • The isolated `qa-ash` trial passed real Creative grabs, nine mounted assemblies, a Survival forge, a mined stone and a refit. All 32 held captures had 5–20 settled observations. Eight had block light 5 and no skylight. Only the handle passed both reviews.
- 10:20 • Edition 7 adds only Linen Ash. All 22 appearance tests and four asset checks passed. The two models and two sprites are byte-identical to the native trial. Independent verification of the source resource archive matched all eleven approvals, and editions 1–6 are unchanged.
- 10:26 • The optional seam comparison passed all 24 tests and the four asset checks. It flagged the one-pixel upper notches on both sides of R16. R21 left no such notches across 30 tip pairs including forged iron. A separate inspection of 480 assembly masks found no enclosed holes. These checks leave the new candidates on hold.
- 11:00 • The real table preview passed ordinary grabs, six shift-click transfers, an empty preview click, a pattern change, a blade replacement, assembly and collection. The separate layout comparison matched 2,558 unchanged states and found only the intended icon and label changes in the two ready pickaxe cases. All 78,568 button hit tests matched.
- 11:23 • The standalone edition 7 build passed all 38 field and equipment GameTests, 24 focused tests and all four asset checks. The jar matched all eleven approved additions. Its four compiled screen and nested classes matched the native preview trial byte for byte. The experimental fixture and held artwork were absent. The proposed short hammer face separately passed 672 reach checks and 52 assisted routes in the earlier geometry harness.
- 11:46 • The disposable hardware client passed real Creative grabs, six verified mounted stacks, a Survival forge, a mined stone and a refit. All 33 hand stills had 5–19 settled frames. Nine were in a cave with block light 5 and no skylight.
- 11:49 • Edition 8 adds Bound Saddle R21 and Split Collet R15. All 24 focused tests, four asset checks and independent source archive verification passed for thirteen approved additions. Editions 1–7 are unchanged. All eight new models and sprites match their native trials byte for byte.
- 12:02 • The provisional hammer client passed real Creative pulls, 25 settled hand captures including seven cave poses, three mounted tools, Survival forging, assembly, a mined stone and refitting. All 20,480 fixed inventory samples matched the source. The same separate inventory hairline occurred at 22 boundary pixels across seven slots.
- 12:18 • A disposable edition 8 client compared the original fitted models with three GUI sampling changes. Original GUI scale 3 showed 63 unexpected background pixels in 15 of 46 slots in this run. Offsetting the model by −0.01 horizontally and +0.01 vertically removed all those seams while preserving the samples at GUI 1 and 2. These are native software-rendered fixture results. The edition 9 artwork checkpoint retains the original models.
- 12:22 • Both reviewers passed Survey Hammer R13 after checking the staged paired study in both orientations. A source-only check of all 2,240 assemblies including forged components found one connected tool and no enclosed gaps at 32 × 32.
- 12:23 • Edition 9 passed 24 focused tests, four asset guardrails and the independent resource archive check for exactly 14 additions. Editions 1–8 and the original GUI models are intact. The hammer models, textures, selectors and native pixels match the two game trials. Reimporting all fourteen pairs in order reproduced the 99 generated resources, including every frame and native tip pixel.
- 12:36 • The separate inventory adjustment passed both visual reviews, 25 focused tests and four asset checks. All 24 generated model files match the checksums from the compiled client. All other 1,244 resources in the mod's asset folder match the original edition 9 archive. The independent art check confirmed the 14 approved designs and importing them again reproduced all 99 exports.

Next, verify the model hashes in the combined jar and compare a newly assembled tool at GUI scales 1 and 3 on the player's renderer. Commit `e2189281` preserves the tested edition 9 catalog with the original GUI behavior.
