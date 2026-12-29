# Physical geodes

## Try the current playtest

Open **Ancient Discoveries: Geodes** in Creative. Start with a fresh **Reef Ancient Geode** or **Moonstone Ancient Geode**. Sneak and use the item in open air to cycle through ordinary, Big and Massive. Search Stormglass and take the separate **Tall** entry for a 1×2×1 study.

Make room east, south and above the block you place. Leave walking room around it. Take a Brush, Archaeology Drill, Archaeology Hammer and Magnifying Glass. Bring four brushes, a spare drill and a torch for a Massive dig. A standard brush lasts 64 successful uses.

| Formation | First moves |
| --- | --- |
| Reef | Follow the moving light to the peach tips and brush each coral fan. Brush the white glint in the turquoise crystal. Hammer the four amber teeth. On Massive, face south toward the center of the low rim. Start about one block away and jump forward. Drill each orange cap from above and hammer the silver ring underneath. |
| Moonstone | Face the opening of the crescent. Hammer its three gold stars in any order. Hitting the crown can send shocks to three more exposed points. Hit a side to keep the strike local. |
| Tall Stormglass | Hammer the flashing fork near the top. Brush the rippled sand and drill through the ribs. |

Drill through ordinary rock and brush pale sand. Red previews warn of damage. Check an exposed tip with the magnifying glass. When only a few grains remain, pink marks show which ones you can reach from that side. Walk around if the total is higher. Try a shallow angle across the blade. A grain tucked into a notch may be visible through a narrow gap.

**Use the exposed tip with both hands empty to lift it.** Sneak and use the study with empty hands to pack it instead. If the tip is hard to see, widen the opening with the drill. On a Massive Reef or Moonstone, try lifting one find, packing the other and setting it down elsewhere. Each has its own orientation, condition and payment. A normal Creative middle click on any visible section gives a fresh template.

**Where to dig** depends on the shape of the rock. Try these with fresh Creative templates. A placed or packed study keeps its saved finds.

- **Big Reef and Big Moonstone** can hold a tip out toward the rim or deeper in the bed.
- **Massive Reef and Massive Moonstone** can hide both tips on the same side. Check the thick ridges and the raised crescent as well as the floor. Each tip needs its own sand, a layer of stone around that sand and room for an independent brush stroke. If either tip runs out of placement attempts, both retry in separate halves with the same checks.
- **Tall Stormglass** can hold a tip higher or lower in the dune. Its glass fork breaks away. A tight fit falls back to a central pocket with protective sand, leaving the brushable surface intact.

Ordinary Reef and Moonstone are too shallow for the wider search to give full-size tips a useful range of angles. They retain their original placements. Regular Stormglass and geodes still using the earlier models are unchanged.

If a physical study reports a missing section, wait until the whole area loads. Sneak and use a surviving section with both hands empty. Place the packed study in clear space to continue. This requires the original owner at the lower northwest corner.

The prototype gives Massive studies a left and a right pickaxe tip. The smaller shapes contain one left tip. This is a playtest selection. The standalone branch uses bronze artwork. Additional finishes come from the appearances branch. Existing single-find studies, regular Stormglass and other geodes keep their prior layouts. The archaeology table and its rewards stay independent.

## Verification

- The wider placement check used the same 256 Massive Reef seeds and component finishes before and after the change. The number of pairs on the same half went from 0 to 37. Of 512 tip centers, 188 landed in the front or back third, up from one. These are generated layouts with the combined playtest artwork. Native screenshots used assisted cutaways to show the positions.
- Extending that check to Massive Moonstone put both centers in the same half in 61 of 256 layouts, previously zero. The two ordinary forms and the previously widened Massive Reef reproduced their original layouts on all 256 seeds each. The server tests cover a same-side pair in both claim orders on each Massive formation.

- The Java 25 field server passed all 20 tests with the partial recovery fix. They include both claim orders, stale clicks, packing, block save and load, an earlier save format and a deliberately stale placement record alongside a paid find. An extra temporary test removed a section while the owner was unloaded and verified one exact recovery after all four chunks reloaded.
- The offline reach checks use assisted aim and known sand positions. Across 624 simulated studies they produced 1,008 intact lifts. The camera checks sampled a small range of angles around each post-opening contact. All 370 legal states in the separate shell check retained a face-connected path down to the floor.
- On the native client a real jump reached the low Massive Reef ledge after the first ten paid contacts. The final eight opening hits worked from that landing. In a full replay from a previous natural seed, assisted aiming and movement between supported positions led to two intact pickups in 323 paid hits. The player never flew.

<details>
<summary>Adding and testing another physical formation</summary>

1. Begin with one existing icon and draw its silhouette at eye level and from the side. Give every protrusion a job. Inspect it again with the HUD visible and place another example nearby to catch repeated motifs. Watch one full signal cycle from a fixed camera.
2. Choose a supported footprint. The lower northwest block owns the study. Every other section resolves that owner using `GeodeFootprint`. A big specimen has 32 pixels on each axis. Massive has 48. Tall has 16×32×16. Keep 16 cells per world block. Use `volume.at(x,y,z)`, `width()` and `height()`. Cell indices in `StudyGrid` preserve the existing section order for saves.
3. Build the bed once in a `PhysicalFormation` subclass. Group zero is diggable material. Give each removable unit a positive group and flag the exact cells where tools work. Make stage, hint, animation phase, brush targets and stroke previews agree. Validate whole groups and stage order when restoring a saved mask. Check for unsupported geometry after every legal opening choice.
4. Enroll a fresh template in `GeodeShell.freshPhysical` and map the matching original recipe and saved kind in `PhysicalFormation.fromSeal` and `of`. Existing sealed studies keep their format. Leave enough stone around a normal-sized blade and its own sand for a player to reach each find independently. A buried blade, its hit cells and its surface colors share one saved transform. Changes to the layout or the alpha mask of an existing edition need a save compatibility check.
5. Use `ANCIENT_GAME_TESTS=field bash ./gradlew runGameTestServer` on Java 25. Check both claim orders, a chipped find beside an untouched one, packing and reload, and a stale second click. Verify obstructions and a break from an upper or far section. Check that a normal Creative pick returns just a template.
6. On a disposable 1280×720 X11 display run `CLIENT_QA_SCOPE=reef-review bash tools/client_qa/run.sh`. Other repeatable scopes are `moonstone-review`, `stormglass-recovery`, `geode-pick` and `reef-grounded`. Save `build/client-qa` between runs. Review the raw views with the item alongside, every preview, the two receipts and the restored study. The standard recovery scripts supply target positions and use camera assistance. The grounded scope uses an actual jump for the opening.

</details>

<details>
<summary>Earlier checkpoints and reproduction notes</summary>

The branch starts at the workshop integration `96b4b469`, which has the same tree as `722c6eb5`. These dated entries describe intermediate prototypes and the problems found during testing.

## 06:10 UTC • Study coordinates

The volume now exposes width, height, cell lookup and a read-only brush query. The same addresses drive collision, picking, ordinary tools, highlights and mesh coordinates. Each section owns 4,096 bits. A 48³ mask needs at most 13,824 bytes. New shapes and recovery follow in separate checkpoints.

- Java 25 standalone checks visited every address at 16³, three extended row counts, 16×32×16, 32³ and 48³. All were unique and round-tripped.
- A standalone harness used the real mineral rules with direction, item and shell stand-ins. Brush predictions matched 89,040 top-face previews across deposits, pattern poses and layer counts. The bundled bronze tip yielded 302 opaque texels.
- All four asset checks passed. The Minecraft build, GameTests and native client are pending. The fresh cloud lacks Minecraft dependencies.

## 06:46 UTC • First physical Reef

The new format applies to **fresh Reef Ancient Geode templates** only. Existing Reef studies and the other 63 entries retain their old layouts. The ordinary, Big and Massive prototypes reserve the existing 1³, 2³ and 3³ footprints. No unowned blocks are drawn or excavated. The tall footprint is still a proposal.

- Try Reef from Creative. Sneak and use it in the air to select a size, then place the northwest bottom corner. Follow the shimmer up each branch and brush its peach tip. Brush the turquoise salt crystal. Hammer the amber teeth, drill each orange vent from above, then hammer the silver ring. The mineral formations release as groups. Ordinary stone thereafter uses the same world-size hammer, bit and brush at every size.
- Drill toward the pieces. Brush the pale sand from all accessible sides, including the back. Inspect a tip for its remaining grain count. Use empty hands on a free tip to recover it. Sneak with both hands empty to pack the rest. Mining returns the packed specimen. Lifting the final find consumes the rest of the bed.
- The first Massive prototype holds a left and right pickaxe tip. This is a playtest choice, not a new loot table. Smaller Reefs hold one left tip. Index zero retains the original profile seed. The other seed depends on that original and the index. The chosen side, six transform coordinates, seal, score, stroke count and claim survive packing. Exposure is reconstructed from the cut mask. Hitting the pale sand with a hammer chips its own find by four points. A normal rock stroke counts toward the nearest remaining find.
- Appearances owns `SpecimenTip` and `TipArtwork`. The paired API commit is `868aaf28`, cherry-picked from `d2b29308`. The stand-alone geode branch uses bundled bronze left and right textures. The geometry rasterizes a pitched, yawed and rolled cutout extruded at a fixed world scale. This first renderer assigns one sampled color per occupied pixel. Evaluate narrow details against the integrated art.
- The lab can query `SpecimenBlock.study`, `SpecimenVolume.width()`, `height()`, `at(x,y,z)`, `material(i)` and `brushTarget(i,face)`. The integrated fixture can use `RegionalStudies.reef(span)`, `SpecimenBlockEntity.findSeed(index)` and the volume's `findCount()`, `findAt(i)`, `claimed(index)`, `ready(index)` and `score(index)`.

### Checks so far

Java 25 compiled the recovered grid and physical implementation. A lightweight Java harness, using the production formation and tip raster with direction and tag stand-ins, placed 256 seeds at each size. All 768 layouts fit. Each bronze tip occupied 106–172 cells. The opening solver found legal top targets at all sizes. The four Minecraft asset checks passed with 126 sprites. No item art changed here.

### 06:47 UTC • Server checkpoint

- `source /workspace/scratch/env`, then `ANCIENT_GAME_TESTS=field flock /workspace/scratch/one-minecraft-session.lock bash ./gradlew --offline runGameTestServer` passed **all 20 required tests**. The large geode test now checks 105 seeded size/pose combinations, actual section rays, top and side solver strokes, exact previews, opposite first claims, a 96/100 damaged/intact pair, save restoration, packing between claims, stale same-tick claims, remaining ownership and final teardown. It prepares the mask with real volume operations before invoking player interactions. It does not simulate walking to perform every stroke.
- A separate lightweight fit test filled the entire inner 28×28 envelope as a worst-case mask. Thirty-two seeds at each size fit. The exact integrated molten and ice art, native camera and cursor review, pacing, corrupt-save checks, full suite and follow-up visual polish remain pending.
- To review the first playable silhouette, set `CLIENT_QA_SCOPE=reef` and run `tools/client_qa/run.sh` under a 1280×720 Minecraft X11 display. The fixture supplies three fresh templates in Survival. It uses native mouse placement and one real Massive brush click. See `build/client-qa/result.json` and `build/client-qa/captures/reef-*.png`.

### 07:01 UTC • First native review and revised art

The native Survival route on `33845f03` placed 16³, 32³ and 48³ Reefs on the same floor. The cursor hit cell 37199 on the Massive north face. The brush preview and actual cut both covered 1,099 cells at 100% condition. See the unedited captures and session video under `native-33845f03` in the geode scratch directory. This verifies placement and a first brush only. The rendered tip still used a single color per cell.

Review found repeated upright forks, overly regular wall stripes, distracting vent stacks and a tubular salt center. The revision uses three individually authored rock reliefs, a broad lateral fan on the Big shelf and distinct broken antlers surrounding a low turquoise crystal in the Massive ravine. The vents reveal their colors as each becomes usable. A Java geometry sweep verified all groups are connected and all 256 bronze seeds fit per size. Each visible artifact face now samples a 3×3 grid through the inverse of its stored transform, keeping the authoritative collision raster intact. Claiming removes a payable seal's modifier rolls from the packed archive. The field and client reruns for this revision are pending.

### 07:09 UTC • Revised Reef server and mask checks

Commit `2098262c` passed all 20 required field tests in 2m40s on Java 25 with the field command above. Added malformed section, mask, transform and score cases, conservation of the original seed and transform through capture, a brush stroke through a real section with durability loss, and rejection of a reactivated claim. Existing main version 1 specimens retain their own layout. Earlier experimental version 2 layouts are disposable.

A separate geometry probe decoded the provisional 32×32 RGBA masks supplied by Appearances. For each left/right combination of bronze, molten and ice, it checked 512 seeds per size and alternated the Massive lobes. No placement failed across the 6,144 checks. Molten and ice occupied 110–184 cells apiece in the Massive bed. This uses the real production bed and pose raster, with stand-ins for Minecraft tags and directions. It checks fit only. The branch still contains bronze only.

### 07:21 UTC • Live cuts, wear and old saves

The revised native Survival gallery in `cc2b8bf5` passed. The three widths were 16, 32 and 48, the Massive north-face brush hit cell 36690 and exactly 867 previewed cells came away at full condition. Evidence is under `native-cc2b8bf5` in the geode scratch directory. The shelf and lateral fan now read as one formation. A connected arch above a split teal center distinguishes the Massive bed. The light gold fleck at the small Reef's foot was protective sand. The next build keeps this sand inside a dark crust until it can be brushed.

`CLIENT_QA_SCOPE=reef-recovery` selects targets and teleports the camera in a disposable Survival world. It knows where the grains are. Every placement, cut, claim, pack and replacement uses ordinary mouse input. In the first run the nearest-ray route collected find zero at 96 after 145 strokes. Its claim, both seeds and the other score of 100 survived sneak packing and replacement. At 251 strokes the two vanilla brushes had each worn out after 64 uses. The 114 drill and 9 hammer strikes also cost their normal durability. With 8,285 cells cleared the script found another grain but had no working brush. The second tip was still buried. This is a failed end-to-end check, retained with its video and stroke ledger. The next fixture brings a spare brush and bit, opens adjacent sight lines before sweeping, and inspects the broad face before collection. Tool behavior is unchanged.

`ef94c9ff` maps non-bronze seals to opaque native texels along the old flat, upright and diagonal casts. Only a visible relic face can request a color. Bronze and resonant cores keep their original palette. Collision and all v1 cell indices are untouched. `CLIENT_QA_SCOPE=legacy-tips` places three genuinely sealed, pre-exposed alternative specimens beside three bronze controls. This needs integrated finish resources. `legacy-bronze` exercises the same setup on this branch. `reef-review` runs gallery and recovery, and `reef-controls` adds the bronze controls. Native and field reruns pending.

The standalone Java route replay used the same failed seed, production pose raster, study mask, tool code and assisted target selection with stand-ins for item loading and Minecraft directions. It reached both ready states with 51 brush, 161 drill and 9 hammer strokes including the extra clearance. Five additional seeds needed 44–52 brush strokes in total. This is a simulation, not native recovery evidence.

### 07:45 UTC • Protect independent access

All 20 field GameTests passed at `5b5e5c19` in 3m04. The revised gallery passed and the small Reef's gold fleck was gone. The second assisted native recovery attempt found a seed the initial field samples missed. Its 96 clicks exactly matched a deterministic replay. At cell (33, 10, 22) a grain on find zero had a clear line only to the west, through find one's protective sand. The test stopped at 6,181 cleared cells, well within brush durability. The video, gallery and ledger are in `native-5b5e5c19` in scratch.

The pocket test now excludes rays through any other site's sand as well as the artifacts themselves. This leaves the pose and the rigid artifact mask alone. The same pocket decision runs deterministically on first sealing, loading, packing and replacement. Previous experimental layouts are disposable. Original version 1 saves keep their existing geometry.

The updated small Java harness checked 197,058 individual grain paths across 512 Massive layouts. Both recorded seeds, `-7357878469717541867` and `-8986734073740359717`, completed in both orders for every combination of bronze or molten left and bronze or ice right. These 16 assisted replays used the production geometry, planner and tool strokes with decoded appearance masks and stand-ins for Minecraft data and directions. Every first pickup left all of the other tip's sand untouched. The two scores stayed at 96 and 100. Real field reruns now cover both seeds, a full per-cell comparison after regeneration and serialization, each order, and a pack between pickups. Native retry pending.

### 07:50 UTC • One payable record per unclaimed find

A physical wrapper keeps the source profile and finish. It no longer stores a duplicate of the first site's modifier rolls. Only an unclaimed nested seal can carry that site's payable record. The existing interaction path already used the nested seal. This closes the alternate path of supplying a completed version 1 view to the public reward helper.

The replay cases cover the two native seeds and seed zero, whose flat pose also matches the numeric overload. Each case tests a legitimate single-find version 1 reward, both direct overloads against a packed wrapper before either pickup and after each first-claim order, exact record equality for the untouched nested seal, and every rolled value and tier on both rewards. The only allowed change to the recovered rolls is each find's quality multiplier. Field and native reruns pending.

All 20 required Minecraft field tests passed at `888c6255` in 3m17 using the Java 25 field command above. This includes both previously blocked seeds and seed zero, regeneration and reload, both claim orders, the unchanged unclaimed roll record and the attempted alternate payments. See `field-protected-paths.log`.

### 08:04 UTC • Surface color at angled edges

The inverse transform still projects each exposed face onto the same 3×3 samples. Where a sample falls outside the native cutout, it now borrows an existing color from the nearest supported edge. A five-texel cross just inside that edge selects the middle brightness. This prevents a one-pixel glint or dark keyline from filling a whole stepped face. Thin teeth keep a local source pixel. Direct art, occupancy, angles, contacts, masks and strokes are unchanged.

The stand-alone probe used the provisional molten and ice RGBA masks from Appearances across 96 paired orientations. All 228,750 direct samples in 485,874 projected points retained their source RGB. On transparent fallback samples, the count of dark ice outlines went from 107,829 to 19,044. Isolated tan molten highlights went from 8,858 to 1,408. See `rim/first.log` in scratch. A new GameTest checks that the rim colors come from each actual source palette. Native mixed art review and this field rerun are pending.

### 08:24 UTC • Both actual pickups

The Java 25 Xvfb run at `c0602ecf` passed `CLIENT_QA_SCOPE=reef-controls`. The native Survival gallery placed three fresh Reefs at widths 16, 32 and 48. The Massive brush hit 36690 and removed all 867 previewed cells. A separate fresh Massive study went through the complete camera-assisted recovery route.

| Stage | Brush | Drill | Hammer | Result |
| --- | ---: | ---: | ---: | --- |
| Open and recover the left tip | 30 | 59 | 9 | 6,334 cells removed. Seed `8985310925719123310` paid 96 after one deliberate chip. |
| Pack, replace and recover the right tip | 21 | 73 | 0 | 8,609 cells removed in total. Seed `1939281671332770179` paid 100 and the bed disappeared. |

The player used vanilla mouse input. The test chose targets with knowledge of the layout and moved the camera. All 192 strokes matched a separate Java replay on tool, find, cell, side, preview size, cumulative cuts and both scores. The left claim survived sneak packing and replacement. The two held-item frames show both rewards in the hotbar after the second claim. Six pre-exposed bronze v1 controls also passed. Archive `native-c0602ecf` has the unedited video, 35 PNGs, associated states and ledgers. The four asset checks passed on all 126 sprites.

The renderer is still under review. On the separate combined client, projecting a bright interior midtone beyond a dark outline produced a second apparent edge on ice and jade. A darker contour trial is isolated in scratch for comparison at the same angle. No original sprite has been changed.

### A single connected blade

With a continuous rotation a pixel at the point of a tip can occasionally land touching the cast at only a corner or an edge. A check of 2,048 bronze, molten and ice tips found 11 examples, each involving one detached cell. Freshly sealed studies now try another rigid pose if a flood fill cannot reach every artifact cell across shared faces. This is a placement check only. No source pixel is erased, no saved transform is repositioned, and each stored mask still loads with its original hit addresses.

The same 2,048-tip sweep found zero detached cells after the change. The five representative seeds in the field tests cover both sizes where it occurred. New tests verify that the retry stays deterministic across a second placement and a save/load. See `route/examples.log` and `solid/retest.log` in scratch.

An independent Java probe also used nine exact 32×32 masks from the artist's provisional `preview-tusk-r7` set. These checks do not add or approve any new item art. It tested all 18 left/right combinations on Massive and all six lefts on each smaller size. The 3,840 layouts held 6,144 connected tips. The check found 1,266,119 independent sand paths. Both earlier native seeds ran in each order for each pairing, for 72 simulated routes. The first claim left the other site's sand untouched in every route and scores were always 96 and 100. The 195–260 strokes per route included 39–63 brush strokes, 141–195 drill strokes and nine hammer strikes. The planner knows the layout. These are assisted counts with tag and loading stand-ins. See `solid/fits.log`.

### 08:26 UTC • A lens for the last grains

When an exposed tip has 1–12 remaining grains, look directly at its face with the existing lens. Only sand on this same find with an unobstructed line from that side turns pink. A lens click explains when to look from another side. Empty hands on an unfinished tip report its count and suggest using the lens. Nothing is removed by looking. Ordinary lens depth, tool radius, wear, damage and brush behavior stay unchanged. The legacy all-stone finishing highlight stays with version 1 studies.

The field fixture now places a rock over one final grain, checks that another visible find's grain stays unmarked, changes a returned mask without affecting the next query, and checks the cutoff at twelve and thirteen grains. The same cases passed 180 times in the stand-alone probe on two candidate formations, 18 mask pairs and five seeds. See `forms/lens-test.log`. The assisted native fixture can inspect each find once near completion and records those observations separately from paid tool strokes. Minecraft tests and native lens captures pending.

### 08:32 UTC • Moonstone

Only fresh named Moonstone templates now grow a physical Starfall shell over Orbit. Try the same three Creative sizes or `RegionalStudies.moonstone(span)`. The small crescent wraps a mint crystal, the larger horns sweep backward, and the Massive crescent splits across a basin. The three gold stars can be hammered in any order. Once they lift, matching points on the terraces shine together on quarter turns. Break or cover one point and that full four-point signal goes out. A side hammer stays local. A hammer on the crown echoes onto visible stone at the same height, with red warnings for danger. Every threatened find loses four points once per swing, even if more than one echo reaches it. The drill and brush keep their existing reach and behavior.

The bed stores its name, original layer recipe and width against the existing per-find records. The same records, transform lookup, brush API, individual payment and pack path work on both formations. Each original version 1 Moonstone keeps its previous cells.

The stand-alone probe in `forms/draft.log` checked 3,840 layouts and 1,269,205 grain paths with the nine provisional masks. All 72 assisted Moonstone routes completed with 96 and 100. Both finds offered a visible lens target on each route. The first narrow glowing ring could mark only eight complete quarter-turn sets on the Massive crest, all dangerous on one seed. Including the lower terrace and restricting the signal to four live, visible contacts left a safe four-way stroke in all 576 additional test cases. See `forms/crown3.log`. These probes use stand-ins for tags and texture loading.

`CLIENT_QA_SCOPE=moonstone-review` will place all three in Survival, hammer the three stars, check a shared preview and run both pickups with the lens. The field tests now cover six strike orders, kind/seal mismatches, remote score risk, interrupted signals, native section hits and partial packing. Minecraft field and native results pending.

### 08:45 UTC • Tall Stormglass field candidate

Java 25 Minecraft field tests through Moonstone at `6079eca2` passed all 20 in 3m32s. The command was `ANCIENT_GAME_TESTS=field bash ./gradlew --offline runGameTestServer`. See `field-native-details.log`. The separate Moonstone client review uses a source snapshot of that commit.

Search **Stormglass** and take the Tall entry at the end of the Geodes tab, or use `RegionalStudies.tallStormglass()`. Leave two air blocks above the floor. Watch the gold seam descend both faces of the fork. Hammer it once, then brush the exposed dune and drill the stone. The glass roots above the seam between blocks remain real targets. Sneak with empty hands on one to pack the whole study. Lift the exposed tip with empty hands. The ordinary, Big and Massive Stormglass entries and size cycle retain their original studies.

The bottom block owns the seal and claims. Its state uses section 36 and the upper satellite uses 37. Existing numbers 0–35 keep their meanings. Through either section, `SpecimenBlock.study(level, pos)` returns the same owner. Use `span()` for horizontal extent, `blocksHigh()` for vertical extent and `volume().width()` and `height()` for the pixel grid. Here that is 1×2 blocks and 16×32 pixels. Ray, collision and render pitch are 1/16 in all axes.

Standalone draft geometry and texture-mask checks passed with 1,536 Tall layouts, 314,200 sand paths, 96 intact assisted recoveries and 96 visible lens cases. Across seven fresh formations and worked copies at coordinates near the world border, a separate probe matched 404 section owners, 1,654,784 occupancy cells and 218,276 exposed face centers. These probes use stand-ins for tags, class loading and Minecraft shapes. See `forms/draft.log` and `shapes/latest.log`.

Changed Java files compiled against local Java 25 and Minecraft classes. Python syntax and `git diff --check` passed. The new Minecraft case covers obstruction, hits through rows 15 and 16, an upper collision before and after the strike, normal wear, a stale click, upper packing, movement, single drops from either half, intact recovery and Creative removal. The native scope is `CLIENT_QA_SCOPE=stormglass-recovery`. Minecraft results for Tall are pending.

### 08:57 UTC • Repeatable blade edges

The combined native client compared five identical seed pairs between `study-09` and `rim-13` with unchanged item art and poses. Extending a brighter interior beyond the artist's dark line left a second lip on the ice and green blades. The chosen projection continues a nearby contour over transparent samples only. Broad dark backing still shows up close on the ice crest and the jade socket. The underlying step in the real occupied cell is intact.

For prior single-find studies, the Appearances trial uses an interior color on tangent faces. In particular, the alternating mint and black ribs on top of the diagonal jade profile have gone. The face looking at the player still uses its original native sample. This keeps old bronze and resonant cores unchanged. All six native legacy placements were inspected. The field regression compares tangent and broad samples for all three poses, checks silhouette transitions against the immediate outline and retains the original saved cells.

The selected inputs were verified byte for byte with `rim-13/inputs.txt`. `TipRim.java` has SHA-256 `c82d70925cba6c5d147879ac53735b26fa8ad89425693747dea43b913544632e`. `LegacyTipProjection.java` has SHA-256 `fda14f5779f321576eb53633ed0769bbaea83b41436ca2d15e00d0dd4f3c7759`. The block entity passes the actual face to that projection. Direct Java 25 compile passed. Full field rerun pending.

### 08:58 UTC • Mesh rebuilds on large studies

A Massive bed has 110,592 addresses. The server's physical masks and the collision queries are unchanged. When a cut invalidates the render mesh, start with the shared unbroken boundary and the neighbors of cuts, vents and cast cells. Recheck every candidate against the same live per-face exposure test. A small, Tall or mostly empty bed can simply scan its remaining cells. Legacy studies still get the original full scan. The shared boundary is at most 13,824 bytes of bits per formation, allocated on first use. A rebuild needs at most two extra temporary masks of the same size.

The scratch probe compared the two mesh-building paths on seven formations with the same two seeds, complete assisted routes and seven synthetic cut densities from 13% to 100%. All 31,488,928 compared faces matched in order, side, color, pulse, fan and every art sample. In the warmed repeat, median thread CPU time in the standalone mesh builder for a Massive Reef went from 8.36 to 4.17 ms. A Massive Moonstone went from 7.32 to 4.11 ms. This is a single-machine Java comparison with loading stand-ins, with no GPU or frame-rate measurement. See `cost/dense.log`. New field checks cover fresh and packed studies, active and cleared caps, the void after one pickup, the legacy scan and both Tall sections. Minecraft results pending.

### 09:19 UTC • Moonstone client and Tall inventory

The native `CLIENT_QA_SCOPE=moonstone-review` session at `6079eca2` placed all three sizes in Survival. On the Massive specimen, the stars released 64, 69 and 68 cells. The first safe Orbit hammer removed its full 291-cell preview. A second fresh Massive specimen yielded a 96% left tip after 150 strokes, then a 100% right tip after 122 more. The script deliberately chipped the first tip. Sneaking with empty hands packed the partly paid study between claims. The two lens shots marked four grains from the west and three from above.

All 272 positive previews matched 8,475 removed cells. The drill took 216 uses, the brush 52 and the hammer four. The camera and target selection had access to the hidden sand. The script used real mouse and keyboard control in Survival. Sources in `native-6079eca2/` include 33 captures, the recording and the complete ledger.

The Creative test now expects 65 distinct names, with only the two Stormglass sizes sharing an icon. The final row has seven empty slots. The script picks the Tall entry into hotbar slot eight. A local check against the enum names, translated labels and model files verified the grid index and rejected four malformed lists. See `creative-proof.log`. Actual Creative client check pending.

### 09:27 UTC • Field pass with both Stormglass sections

Java 25 `ANCIENT_GAME_TESTS=field bash ./gradlew --offline runGameTestServer` passed all 20 required tests at `e16a53fb` in 2m39s. This includes Tall placement, both upper and lower interactions, collision, movement, one-drop checks, the two physical Massive forms, render visibility, contour color checks and previous single-tip controls. All four asset checks passed again on 126 sprites. See `field-tall.log` and `asset-e16a53fb.log`. The Moonstone replay matched every tool, surface, cost, cumulative score, lens check and pickup face in `ledger/moonstone-verified.log`.

### Standing reach

A player at normal eye height can reach the first ten Massive Reef contacts from the floor just north of the center of the split. A level floor alone leaves three vents too high to drill from above. The test looks for real footing on the rock. A single position 15/16 of a block above the floor gives a line to all four tops and all four rings. The six neighboring faces of every occupied shell cell were checked for attachment to the floor in all 370 possible layer states across the seven formations. This checks intact and opening shells. Free excavation can of course leave isolated chips of ordinary stone.

The separate ray script in `walk/column.log` started from untouched formations. It uses known sand positions and exact hammer previews, with a normal 1.62-block standing eye and a stricter 4.35-block range. After opening the layers it can change position anywhere on the unobstructed flat floor outside the footprint. Every strike stops at the first solid cell. This probes reach, with no estimate of human search time or travel between positions.

All 504 scripted routes, including both claim orders, produced 888 intact finds. They use four earlier client seeds, six left masks and four right masks. One pry-hook grain at (8,7,28) needed rock cleared above it before a brush on the visible tip reached it. A naive first pass gave up there. Clearing the upper column from the side solved it with the existing brush.

| Formation | Routes | Minimum / median / maximum paid tool uses |
| --- | ---: | ---: |
| Reef | 24 | 61 / 73 / 94 |
| Big Reef | 24 | 92 / 110 / 144 |
| Massive Reef | 192 | 242 / 358 / 515 |
| Moonstone | 24 | 44 / 70 / 90 |
| Big Moonstone | 24 | 92 / 118 / 186 |
| Massive Moonstone | 192 | 307 / 438 / 609 |
| Tall Stormglass | 24 | 65 / 75 / 93 |

The highest individual tool costs for one Massive study in this sample were 408 drills, 94 brushes and 119 hammer strikes. Bring a spare drill and brush. The tests use physical gameplay code with stand-ins for loading art, Minecraft ray casting and save tags. See `anchor/support.log` for the shell checks and `walk/column.log` for the complete routes.

The follow-up client fixture runs as `CLIENT_QA_SCOPE=reef-grounded` alone or `CLIENT_QA_SCOPE=stormglass-rim` after Tall recovery. It starts with feet on level ground. After placing a Massive Reef the camera may turn to aim but cannot move the player. One real forward jump must reach the last eight contacts. The new field case checks the space for that jump, support under the feet and all 18 paid strikes. Both new checks pending.

### 09:49 UTC • Real upper-root pack and forward jump

The native `stormglass-rim` client scope passed at `c84c6b7c`. In Survival the first hammer took off the flashing fork. A sneak click on an exposed root in the upper block packed the whole Tall study. Placing that stack restored both sections, the broken crown and the original buried seed. A lens on the north face marked four of ten remaining grains. The 84 paid strokes removed 2,108 cells and produced one 100% left tip. The opening hammer, 60 drill uses, 23 brushes, lens and pickup face all matched the independent replay. This was real mouse input with a flying camera and target assistance. A late drill stroke left an isolated sandstone pixel until the final pickup.

The same client then stood on flat ground just north of a new Massive Reef. After the six brushes and four hammer strikes it pressed forward and jump for 0.38 seconds. The player landed one block higher and finished all eight remaining top contacts from there. All 18 used ordinary Survival reach, at most 3.428 blocks. They cleared 3,746 cells. Only aiming was assisted after placement. No flying, repositioning or extra support block. The server logged one block resync during the jump. The level checks now cover both the shorter 15/16 lip and this observed landing at the ninth depth plane. Only Massive Reef gets the low-rim hint, and only when the orange tops are open.

Evidence under `native-c84c6b7c` includes 23 unedited native frames, the session recording, `stormglass-recovery.json`, `recovery-steps.json` and the Reef opening `result.json`. See `ledger/tall-verified.log` for the replay. The Tall fork reads well from the front and back, though it flattens to a dark stripe from the right. The rear sandstone base still has a square foot.

### 09:50 UTC • Repeat a formation with a fresh template

In Creative, normal middle click on any section of a physical Reef, Moonstone or Tall Stormglass requests a fresh template of the same formation and size. A second placement makes new finds. The block callback keeps vanilla Ctrl+pick and Survival behavior, as well as the existing path for version 1 studies. This does not change mining or empty-hand packing.

Direct Java 25 compile and Python syntax checks passed. The field case checks the full footprint of fresh formations and partly paid, replaced studies. The native `CLIENT_QA_SCOPE=geode-pick` route cuts each form in Survival, switches to Creative and middle clicks a worked satellite. It compares the hotbar item with the exact unseeded Creative template and checks a new placement at full condition with a new seed and zero cuts. Minecraft checks pending.

### 09:55 UTC • Count visible marks separately

In the Tall lens capture, the tip had ten grains left and only four visible from the north. The lens now says “10 left • Brush 4 pink grains”. When all remaining grains are visible it gives just the brush count. The existing face visibility test, twelve-grain limit, brush size and scoring are unchanged. Direct Java 25 compile passed. The field assertions cover both singular and partial counts.

### 10:06 UTC • Broken Moonstone facets

The revised Big and Massive beds have inclined faces, a deep cleft below the front star and sloping rear shoulders. Each cut is real missing stone. The ledge carrying the four-way Orbit pulse stays intact. The ordinary Moonstone keeps its inner volume. An earlier, more deeply cut trial left too little room for a tilted tip in the smallest size and was discarded. The recipe, tools, layer order, scoring and wear rules are unchanged.

In a disposable Survival client with the revised sides, the three gold stars released 64, 69 and 68 cells. A safe four-point Orbit preview covered 437 cells and removed exactly those 437. The bottom of the new Massive shell still looks quite dark. The Big and Massive eye-height captures show the clefts most clearly. The first ordinary front capture caught the stock sandstone during placement sync. Use the side, rear or full gallery for this run. See `actual/sandbox/build/client-qa/facets-gallery.json`, original `captures/moonstone-*.png` and the earlier and new views stacked in `review/moon-*.jpg`. The new shape source has SHA-256 `4eb279d35cf38d15a7573596704573fa776c25bcad17a86d07f4f17d54158c0a`.

- The three gold hammer targets are easiest to see from the north. All 297 front stances at 0.75, 1.5 and 2 blocks from the footprint, with a 1.62 block eye and 4.35 block reach, had an unobstructed line to each of the three stars. Walking around from the back can reveal a star hidden behind the crescent. This is a geometric visibility check. Human recognition time is unmeasured.
- Standalone checks with Minecraft loading stand-ins covered 4,608 layouts, 1,616,477 independent grain paths, 96 recoveries including both orders and 192 lens checks. A separate floor solver made 432 intact lifts in 240 fresh studies. Median paid uses are now 70, 108 and 332 for the three sizes. These are assisted routes. See `sight/stars.log`, `facets/verified.log` and `facets/standing.log`. The full field pass is pending.

### 10:29 UTC • Keep one physical study on the block

A saved Massive Reef after packing and re-placement had 251 recorded strokes, with the first find already recovered at 96 and the second intact at 100. The generic Minecraft block entity component map also retained the item as it looked at stroke 145. The two records agreed on the first payment. Each held a 13,671-byte removed-cell mask. The whole uncompressed block entity was 32,675 bytes. See `saved/twins-before.log` in the geode scratch directory.

On physical studies the placed block now discards the extra excavation and template fields from that map. Its live packed stack owns the cuts and claims. The vanilla explicit block-data copy path collects that current stack’s custom data and skips a second nested Specimen. Ordinary Creative middle click still gives a fresh template. Version 1 studies retain their original block data.

The field checks use a real single-block placement for a version 1 Reef and a new physical Reef. Both carry a custom name and a separate catalog note through replacement and reload. They also exercise Tall after one hammer stroke. After each first Massive claim a test loads a copy of the block with the genuine *pre-claim* components deliberately restored alongside the current study. The paid tip must stay paid, and the surviving tip must retain its full original data.

### 10:36 UTC • Aiming room on the two Massive formations

A clear line in exact arithmetic can still catch the wrong corner when Minecraft rounds the view vector. In the first floor trial on a Massive Reef the player landed a real jump and delivered 80 paid tool hits from supported stances. The next approach met stone before the intended sand. A replay with the game's trigonometric lookup reproduced that miss. The geometry and tools were unchanged.

An offline check then allowed a different standing position, a different grain on the same site, or an extra safe cut through the obstructing stone. The solver knows the sand and moves between legal stances. It provides reach evidence, with no timing or human discovery claim. It used the current shell shapes and art masks with stand-ins for Minecraft loading. Each post-opening hit had to land on the same cell and face at nine camera angles, testing the center and ±0.08° independently on yaw and pitch. The maximum allowed range was 4.35 blocks at a standing eye of 1.62.

All 384 uncut studies yielded both finds at 100, with 139,171 post-opening contacts including 768 lifts. Each bed used four previous client seeds, all 24 pairs of six left and four right silhouettes, and both pickup orders. The separate 18-hit Reef and three-hit Moonstone openings are included in these costs.

| Massive bed | Studies | Fewest paid hits | Median | Most |
| --- | ---: | ---: | ---: | ---: |
| Reef | 192 | 258 | 386.5 | 544 |
| Moonstone | 192 | 233 | 348 | 532 |

The stricter route made 6,892 alternate contacts and searched for another entrance on 76 more. The pilot with fixed ideal waypoints failed in eight of 96 runs. See `sight/angular.log`, `sight/adapt-all.log` and `sight/adapt-totals.log` in the geode scratch directory.

### 10:39 UTC • Tested save checkpoint

At `28ee0e25` the Java 25 offline field server passed all 20 required tests in 2m34. See `field-saved.log`. The earlier `field-grounded.log` failure was in the pick fixture. Minecraft's in-level mock reports Creative even after a mode switch updates its abilities. Separate Survival and Creative mock readers now assert their actual reported modes. The packed stack is checked independently. This also exercised the real collision ledge, the revised Moonstone shape and the new save cases.

The read-only workshop, sprite, asset audit and two negative-control suites passed, along with Python compilation for `drive.py`, `reef.py` and `creative.py`. See `asset-28ee0e25.log`. The next native checks are ordinary template picking across a chunk corner, an explicit copy of a worked Moonstone after replacement, and a supported-floor replay of the earlier stopped Reef route.

### 10:42 UTC • Smaller formations

The same off-client camera checks covered the five single-find shapes with six left masks at eight seeds. All 240 studies reached an intact lift. These runs include nine view-angle samples on opening contacts as well. They assume exact positioning on the surrounding floor. The loaded shapes and tool rules come from the game code. The target chooser sees buried sand.

| Shape | Fewest paid hits | Median | Most |
| --- | ---: | ---: | ---: |
| Reef | 61 | 78 | 92 |
| Big Reef | 91 | 116.5 | 143 |
| Moonstone | 44 | 69.5 | 90 |
| Big Moonstone | 87 | 105.5 | 156 |
| Tall Stormglass | 62 | 80 | 100 |

See `sight/slim-production.log` and `sight/slim-totals.log`. The separate `sight/support/base.log` check visited 104, 112 and 128 successive opening states on the three Reefs, eight on each Moonstone and two on Tall. Every remaining solid cell connected to the floor through shared faces throughout those stages.

### 10:56 UTC • Copy a live study at a chunk crossing

A disposable native client placed a fresh Massive Reef and a Massive Moonstone each at local X and Z of 15. All 27 sections across four chunks resolved to one owner. With all four chunks loaded, a normal Creative middle click on a worked section gave a clean template of the right formation and size. Clearing that section removed its study. Replacement rolled different seeds. Tall Stormglass also passed from its upper section.

Vanilla Ctrl+pick on a Moonstone owner returned 69 current cuts after the first real star, then 133 after placing that copy and hitting another star. Both copies kept the same first seed and neither had an extra nested stack. The final world held seven physical studies with no duplicate records. See `shard/candidate/build/client-qa/{result,copy}.json`, `saved/twins-after.log` and `saved/from-shard.log`. The component logic matches `28ee0e25`. This client also tried a revised Tall silhouette.

For a separate multiplayer check, the coordinator’s two local clients passed all 15 stages of `pair-27` using geodes `68e62367`, appearances `20071909` and lab `f2fecb4c`. They shared 785 removed cells on a fresh Reef. A second, prepared study let two players try one claim together. One player received that find and the other took the second. Camera and player movement were automated.

### 11:02 UTC • Initial render

On one earlier placement, the client briefly drew the default sandstone study before it received the real Moonstone. Four 10 fps frames had about 30,000 orange pixels in the central 200×240 area and almost no violet. The renderer now waits for a placement or study packet. Gallery QA also waits for the requested geology. An otherwise matching native run showed the violet crescent from its first rendered frame. See `sync/before.log`, `sync/after.log` and `shard/candidate/build/client-qa/captures/moonstone-small-eye.png`.

Each of three stationary native views sampled 18 raw frames over at least 4.9 seconds. The Moonstone stars brightened separately and the Tall lightning swept from the upper horn through the fork to its base. The Reef showed pulses along the coral at different times. The 7,000 pixels in the lower control area stayed unchanged in all three sequences. See `shard/cue-all.log` and the files beginning with `cue-` in the capture folder.

### 11:08 UTC • Looking for a find without the hidden grain map

The first simulated search reached 111 of 112 studies. On seed `-8986734073740359717` one grain beside a Jasper Chisel escaped the five straight views on a Massive Moonstone. Repeating that search with angled views found it through a notch in the blade. A ray from standing height to the west reached the grain at 1.63 blocks. Both pieces came out intact after 426 paid hits.

The revised simulation finished 112 studies for 144 intact lifts. It used four seeds with four art pairs on each shape. After the opening, it selected contacts from first-hit surface maps, lens readings, exact preview counts and additional angled first-hit rays. It could test many clicks and positions without paying for misses. This gives us a supply estimate for a careful player. It does not measure human play time or guarantee every angle is easy.

| Shape | Lowest cost | Median | Highest cost | Most brush uses |
| --- | ---: | ---: | ---: | ---: |
| Reef | 79 | 112 | 134 | 90 |
| Big Reef | 116 | 176.5 | 213 | 102 |
| Massive Reef | 318 | 421.5 | 528 | 215 |
| Moonstone | 65 | 110.5 | 158 | 94 |
| Big Moonstone | 138 | 163 | 196 | 107 |
| Massive Moonstone | 242 | 415.5 | 501 | 214 |
| Tall Stormglass at `28ee0e25` | 106 | 129.5 | 153 | 109 |

Cost includes paid hammer, drill and brush strokes. The forms and tools came from the game code with lightweight loading substitutes. See `discover/full.log`, `discover/oblique-one.log`, `discover/oblique.log` and `discover/results.log`. Four brushes cover 256 uses. An unenchanted drill also lasts 256 uses and an archaeology hammer lasts 192.

### 11:16 UTC • Complete Survival recovery from the floor and the low rim

An isolated 26.3 client replayed the original natural Reef seed `-8374639832027982815` with the geometry and tool code from `28ee0e25`. The harness set up a flat floor and chose targets. All strokes, both lifts and the jump went through normal player input.

- After six brush strokes and four hammer blows from the north, the player held forward and jump together for 0.38 seconds. Feet rose from the floor at `(1.46875, 0, -0.875)` to `(1.46875, 1.0625, 0.26267)` relative to the owner. The server sent one block correction at the landing. Four drills and four hammer swings opened the vents from that spot.
- For the rest of the dig the harness selected targets using the grain map and repositioned the player between 77 standing locations outside the study, at floor height. Each click waited for ground contact. There was no flight or extra supporting block. Ranges were 1.039 to 4.2603 blocks.
- The first lift scored 100 after 159 paid hits with 10,825 cells removed. All 185 grains at the second site were intact. The second lift scored 100 after 323 total paid hits with 15,634 cells removed. This was left first. The separate field tests cover both orders.
- Costs were 176 drills, 79 hammer blows and 68 brush uses. The first brush broke at 64. The two pickup frames show narrow openings. By the second lift it was dusk and the bronze was hard to distinguish from dark stone. The 344 seconds between the first approach capture and the second receipt include automated targeting and pauses for screenshots.

The earlier run stopped at contact 81 because the sight line calculated by the fixture crossed a different cell after Minecraft rounded the view angles. This replay kept the same seed and checked the quantized view before choosing a stance. A separate replay of the saved clicks verified all 325 rays, previews, grain counts, totals and rewards. See `sight/server/build/client-qa/{rim-opening,walk-steps,result}.json`, `sight/native-report.log` and `sight/floor.log`.

### 11:37 UTC • The Tall lightning fork

The upper glass now follows the item’s silhouette. Its larger horn rises to the left and bends back. The shorter horn hooks toward the viewer. A step cut out of the rear foot opens up the underside. The first trial’s pale mint face obscured the stroke. The revised front and back carry dark violet glass, teal bevels and an amber-to-ivory vein. The narrow support is still quite straight and the traveling glint is subtle at small sizes.

The real client placed this version in Survival, hammered the fork, packed from the upper section and replaced it. It lifted the original tip at 100 quality after 82 paid contacts and 2,242 removed cells. A separate replay matched every contact, preview, score, lens check and claim. This run used assisted aiming and flight. It did not test the difficulty of the dig on foot.

- Exact dark-shape source SHA-256 `336d622975eff66521ebb89ab556cf2d6ba82fd5e63c2bf774c62385575dbe3f`. See `shard/dark/build/client-qa`, `shard/contrast.log`, `shard/dark-cues.log` and `ledger/dark-verified.log`.
- The same geometry with the earlier mint face passed 3,072 layouts, 628,969 grain paths and 144 simulated standing recoveries. The color edit preserved its full 77-hit native route in a replay of seed `6072249134117855744`. See `shard/verified*.log` and `ledger/tint-verified.log`.
- Sixteen additional simulations with the final palette used the surface search above. They reached all 16 intact lifts, with a median of 134 paid contacts. See `discover/palette.log`.

### 11:55 UTC • Tested dark Tall and first-frame fix

The offline Java 25 field server passed all 20 required tests at `12e1353c` in 2m30. The workshop material check, item sprite check, asset audit, two negative-control suites and Python QA compilation passed. See `field-stable.log` and `asset-stable.log`.

### Removing a section while the owner is unloaded

A disposable integrated Minecraft server placed three Massive geodes over the same four-chunk crossing at separate heights. It used ordinary full-chunk tickets to unload the neighbors and checked the available chunks before each action. With just the northwest chunk loaded, deleting the owner triggered vanilla neighbor loads and left no geode. With just the southeast chunk loaded, an administrative removal of a satellite left 26 sections and the original saved study. On reload the strict ownership check prevented the study from being worked or packed. A third untouched study stayed intact across the same transitions. See `shard/dark/build/client-qa/boundary.json`.

A physical study with an intact owner and a missing section now permits one explicit recovery action. Wait until all chunks have loaded, then sneak and use a surviving section with both hands empty. Place the recovered stack in clear space. The study keeps all claims, condition and progress. Until then the broken formation rejects work and claims. The recovery check requires a real ray, permission across the original footprint and immediate availability of every chunk. The teardown only removes sections still owned by that study.

The permanent field checks simulate a stone replacement after the player had claimed the right tip and exposed the left tip. They exercise claim and tool rejection, the empty-hand requirement, packing, retention of the unrelated stone and successful completion after replacement on both Massive formations.

### 12:26 UTC • Four-chunk recovery confirmed

The first dedicated-server exercise ran through its polling limit before the remote terrain had generated. The retry generated the empty crossing before placement, then changed tickets to keep all four chunks, just northwest, just southeast and finally all four. The new availability check refused to pack while adjacent chunks were unavailable and left those chunks unloaded. After the southeast section was removed and all chunks returned, a mock player targeted a surviving section with a real ray. Packing returned the exact study with no leftover sections or extra drop. The restored study and the untouched control both had 27 sections and matched their original saves.

The offline field run passed all 20 required tests in 2m31 including setup. The three reviewed source files match the tested copies byte for byte. The extra remote-ticket helper and its invocation were isolated to that server. See `field-edge.log`, `field-retry.log` and `boundary/confirmed.log`.

</details>
