# Geode progress · 65 Creative entries

IDs are one-based Creative positions at `6fcb6d17`. Each ordinary entry has three sizes. Tall has its own single footprint. The verified count is **65 of 65 entries complete, 193 of 193 size cases complete**.

**Evidence** — [Native shots](geode-photos/) · [Client results](geode-verification.json). This pass covered the 62 remaining entries, starting with Fairyring. The other seven size cases were previously approved. Verification records tool behavior and recovery. No new player approval is implied.

**Helper coverage** — Live Rootsnout on ordinary Mossy and live Cruncher on all three Hardened sizes. Amber, Brood and Starfall were prepared in Survival, with a Creative stand-in for the final release on the server. Live Survival releases for those three remain unverified.

**Next ID** — none. All catalog rows, the local Creative inventory audit and the sealed regional regression passed. Draft #215 remains open for review.

## Fixed sequences

The last word in the layer sequence is the deposit. See `LayeredGeode.java` for the registered order. Regular Stormglass has its own three sizes. Keep its separate Tall variant intact.

| ID | Geode | Identity | Ordinary | Big | Massive |
|---|---|---|---|---|---|
| 33 | Brine | SALT/RIVERBED | verified | verified | verified |
| 34 | Halite | SALT/SHALE | verified | verified | verified |
| 35 | Saltmarsh | SALT/REEDED/BOG | verified | verified | verified |
| 36 | Evaporite | SALT/RIPPLED/TUFA/DESERT | verified | verified | verified |
| 37 | Rime | FROSTBOUND/DRIPSTONE | verified | verified | verified |
| 38 | Iceberg | FROSTBOUND/CORAL | verified | verified | verified |
| 39 | Snowfield | FROSTBOUND/SANDSTONE/PLAIN | verified | verified | verified |
| 40 | Permafrost | FROSTBOUND/MOSSY/BOG/PETRIFIED | verified | verified | verified |
| 41 | Sunstone | AMBER/MICA | verified | verified | verified |
| 42 | Copal | AMBER/HONEYCOMB | verified | verified | verified |
| 43 | Rosin | AMBER/MYCELIAL/PETRIFIED | verified | verified | verified |
| 44 | Sundew | AMBER/CORAL/REEDED/BOG | verified | verified | verified |
| 45 | Obsidian | CINDER/MIRROR | verified | verified | verified |
| 46 | Scoria | CINDER/TUFA | verified | verified | verified |
| 47 | Kiln | CINDER/HARDENED/BASALT | verified | verified | verified |
| 48 | Caldera | CINDER/BASALT/FAULTED/ERODED | verified | verified | verified |
| 49 | Thunderhead | FULGURITE/LODESTONE | verified | verified | verified |
| 50 | Stormglass | FULGURITE/DESERT | verified | verified | verified |
| 51 | Aftershock | FULGURITE/SPIRED/FAULTED | verified | verified | verified |
| 52 | Tempest | FULGURITE/FROSTBOUND/RIVERBED/WHISPERING | verified | verified | verified |
| 53 | Moonstone | STARFALL/ORBIT | verified | verified | verified |
| 54 | Eclipse | STARFALL/VOID | verified | verified | verified |
| 55 | Meteorite | STARFALL/FAULTED/CINDER | verified | verified | verified |
| 56 | Aurora | STARFALL/MICA/LODESTONE/FROSTBOUND | verified | verified | verified |
| 57 | Morel | MYCELIAL/REEDED | verified | verified | verified |
| 58 | Truffle | MYCELIAL/BOG | verified | verified | verified |
| 59 | Lichen | MYCELIAL/MOSSY/SHALE | verified | verified | verified |
| 60 | Fairyring | MYCELIAL/HONEYCOMB/AMBER/ORBIT | verified | verified | verified |
| 61 | Atoll | CORAL/SALT | verified | verified | verified |
| 62 | Lagoon | CORAL/RIVERBED | verified | verified | verified |
| 63 | Nacre | CORAL/MICA/MIRROR | verified | verified | verified |
| 64 | Reef | CORAL/SALT/DRIPSTONE/BASALT | verified | verified | verified |

## Regional deposits

The first four have different display and deposit names. Keep the original puzzle, side effects and helper interactions in view when making the new shape. See `GeodeShell.regional` and `RegionalChallenge`.

| ID | Geode | Identity | Ordinary | Big | Massive |
|---|---|---|---|---|---|
| 03 | Banded | PLAIN | verified | verified | verified |
| 04 | Spired | ERODED | verified | verified | verified |
| 05 | Rippled | DESERT | verified | verified | verified |
| 06 | Mossy | WOODED | verified | verified | verified |
| 07 | Salt | SALT | verified | verified | verified |
| 08 | Shale | SHALE | verified | verified | verified |
| 09 | Mica | MICA | verified | verified | verified |
| 10 | Faulted | FAULTED | verified | verified | verified |
| 11 | Frostbound | FROSTBOUND | verified | verified | verified |
| 12 | Riverbed | RIVERBED | verified | verified | verified |
| 13 | Amber | AMBER | verified | verified | verified |
| 14 | Basalt | BASALT | verified | verified | verified |
| 15 | Cinder | CINDER | verified | verified | verified |
| 16 | Whispering | WHISPERING | verified | verified | verified |
| 17 | Brood | BROOD | verified | verified | verified |
| 18 | Mirror | MIRROR | verified | verified | verified |
| 19 | Orbit | ORBIT | verified | verified | verified |
| 20 | Void | VOID | verified | verified | verified |
| 21 | Starfall | STARFALL | verified | verified | verified |
| 22 | Reeded | REEDED | verified | verified | verified |
| 23 | Coral | CORAL | verified | verified | verified |
| 24 | Honeycomb | HONEYCOMB | verified | verified | verified |
| 25 | Tufa | TUFA | verified | verified | verified |
| 26 | Dripstone | DRIPSTONE | verified | verified | verified |
| 27 | Bog | BOG | verified | verified | verified |
| 28 | Petrified | PETRIFIED | verified | verified | verified |
| 29 | Fulgurite | FULGURITE | verified | verified | verified |
| 30 | Lodestone | LODESTONE | verified | verified | verified |
| 31 | Mycelial | MYCELIAL | verified | verified | verified |

## Special cases

These need explicit handling for their rewards or generator. Preserve their existing behavior until that is tested. Only count Layered as verified when several different generated and explicit combinations work at each size.

| ID | Geode | Identity | Ordinary | Big | Massive |
|---|---|---|---|---|---|
| 01 | Sandstone | Resonant Core | verified | verified | verified |
| 02 | Hardened | Cruncher gate, Resonant Core | verified | verified | verified |
| 32 | Layered | 1–3 random caps + base | verified | verified | verified |

## Fixed-height reference

| ID | Geode | Identity | 1×2×1 |
|---|---|---|---|
| 65 | Tall Stormglass | FULGURITE/DESERT + Tall flag | verified |

## Progress and decisions

- 29 Dec 2026 · 53 Moonstone, 64 Reef, 65 Tall Stormglass. The player liked the new placements and asked for a geodes-only pass. Preserve these seven forms. Draft #215 at `6fcb6d17`. References are in the geodes handoff branch under `docs/overnight/geodes-next/reference/`.
- The two one-block terraces remain shallow. The other five forms support wider placement. Keep previously generated finds where they are. At handoff no other entry had been marked complete.

- 29 Dec 2026 · 60 Fairyring started from draft `6fcb6d17`. The existing sheet takes four spore pulls, six pockets and two resin bands. Try a nine-stroke route with three linked inlets and keep all twelve singles. No new player verdict. The new computer has no Minecraft cache and the NeoForge and Mojang downloads returned HTTP 403. Use the repository's real client and gameplay checks for native evidence. Preserve the references above.
- 60 Fairyring · Isolated Java opening check with game types stubbed. Each size had 82 reachable states, 276 transitions and 9–12 brushes. All 4,096 whole-group masks per size matched the reachable states. No unsupported pieces in those states. Native Minecraft photos and field checks pending. Try the mint inlet at the front of each gold track before clearing its far pocket.
- 29 Dec 2026 · 60 Fairyring on the prepared computer, from `4e104995`. The first field pass failed on an ordinary north ray. Starting side rays 0.8 blocks outside the footprint kept them within the test room. All 20 field tests then passed, including linked and reverse routes, reload, four-way Orbit and local side strikes, and two claim orders. The first gallery produced black frames. Discard those for visual review. The extended fixture compares the entire cumulative mask with each client preview.
- 60 Fairyring · `60d0ef1` gallery on Minecraft 26.3. [Sizes](geode-photos/fairyring.jpg) · [Assisted inlet](geode-photos/fairyring-honeycomb-aim.jpg) · [Orbit](geode-photos/fairyring-opened.jpg). 27/27 Survival brush uses matched the full cumulative preview with one wear each. All three at 100% on opening. Assisted aim including overhead flight. The nine-brush route reads best on Big. Massive hides the mint ends behind the front ledge. Field 20/20 on the same game code. Claims and reverse order use server fixtures, not a blind player trial. No player verdict. On this computer use the prepared env.sh and Xvfb with MIT-SHM disabled for real captures.
- 48 Caldera · [Sizes](geode-photos/caldera.jpg) · [Assisted bridge](geode-photos/caldera-faulted-aim.jpg). Native 3/3, eight strikes each with exact wear and previews. Field route checked the ten-strike singles alternative, both claims and open lanes before Meteorite failed. Big has a clear split skyline. The copper lane looks like a straight stripe on Massive. No player verdict.
- 55 Meteorite · Pre-fix ordinary fell back to v1. The failing field seed was 8719118198545022750. Big and Massive both reached Cinder after five native strikes. On 129 layouts per size the old ordinary base rejected 76, widening the foot fitted all 129. Rerun the gallery and field checks.
- 55 Meteorite · `86d6af2` field 20/20 including Caldera. [Sizes](geode-photos/meteorite.jpg) · [Assisted bridge](geode-photos/meteorite-faulted-aim.jpg) · [Cinder bed](geode-photos/meteorite-cinder.jpg). The corrected client run with the new fixed-sequence lookup passed all three sizes, five hammer strikes to Cinder at full condition each. Seven singles and the cooled and uncooled rim routes passed in server checks. Ordinary stars look crowded. No player verdict.
- 33 Brine · `cf3919e`. [Sizes](geode-photos/brine.jpg) · [Assisted brush](geode-photos/brine-riverbed-aim.jpg). All three opened in three full-condition Survival clicks. Both the wide and thin end routes passed after reload. Big shows the terraces most clearly. Massive benefits from the overhead view. No player verdict.
- 34 Halite · `cf3919e`. [Sizes](geode-photos/halite.jpg) · [Overhead](geode-photos/halite-crown.jpg) · [Worked](geode-photos/halite-worked.jpg). The side brush matched all three previews. The original overhead server ray struck the room ceiling on Massive, now fixed. Field 20/20 with the next two beds, including the exact shale seam checks. The hopper shapes are clearer from above than at eye height. No player verdict.
- 35 Saltmarsh · `4a76a22`, field 20/20. [Sizes](geode-photos/saltmarsh.jpg) · [Assisted outlet](geode-photos/saltmarsh-bog-aim.jpg). All three sizes opened in eight Survival clicks. The leaf stripe points to the outlet, but the bank looks boxy on Massive. No player verdict.
- 36 Evaporite · `4a76a22`, field 20/20. [Sizes](geode-photos/evaporite.jpg) · [Assisted crest](geode-photos/evaporite-rippled-aim.jpg) · [Pore](geode-photos/evaporite-tufa-aim.jpg). Five clicks on each size, one wear per use, full condition. Big shows off the salt flowers better than the high walls on Massive. No player verdict.
- 37 Rime · `9fb2763` field 20/20 and all three eight-stroke client routes passed. [First sizes](geode-photos/rime.jpg) · [Side contact](geode-photos/rime-dripstone-aim.jpg). Big and Massive look too similar. Keep open while testing a frozen arch. No player verdict.
- 38 Iceberg · `9fb2763` field 20/20, six native clicks per size. [Sizes](geode-photos/iceberg.jpg) · [Brush](geode-photos/iceberg-coral-aim.jpg). The peaks frame the fan on Massive. The second fan is hard to see head on. Assisted aim. No player verdict.
- 39 Snowfield · `9fb2763` field 20/20, six native clicks per size. [Sizes](geode-photos/snowfield.jpg) · [Channel](geode-photos/snowfield-sandstone-aim.jpg). Both sand routes exposed identical clay. The valley reads well, the top looks icy. Assisted aim. No player verdict.
- 40 Permafrost · `9fb2763` field 20/20 and all three nine-stroke client routes passed. [First sizes](geode-photos/permafrost.jpg) · [Drain](geode-photos/permafrost-bog-aim.jpg). Open pending a clearer split in the largest piece. No player verdict.
- 37 Rime · Revised on `29496a1`. [Sizes](geode-photos/rime.jpg) · [Assisted side drill](geode-photos/rime-dripstone-aim.jpg). Arch distinguishes Massive from Big, though the spire tips look tempting. All three eight-hit routes passed again. Field 20/20. No player verdict.
- 41 Sunstone · `29496a1` field 20/20. [Sizes](geode-photos/sunstone.jpg) · [Assisted mica](geode-photos/sunstone-mica-aim.jpg). Six brushes per size at 100%, inside-first attempts blocked. Big reads best, Massive needs height to see the petals. No player verdict.
- 42 Copal · `29496a1`. [Initial sizes](geode-photos/copal.jpg) · [Honeycomb](geode-photos/copal-honeycomb.jpg). Two native brushes per size, six paired releases on server. Taller sizes too similar. Retest the high center. No player verdict.
- 43 Rosin · `29496a1`, field 20/20. [Sizes](geode-photos/rosin.jpg) · [Assisted caps](geode-photos/rosin-mycelial-aim.jpg). Six brushes per size at full condition. Split trunk communicates end grain well. Tiny caps look like crosses. No player verdict.
- 44 Sundew · `29496a1`. [Initial sizes](geode-photos/sundew.jpg) · [Assisted fork](geode-photos/sundew-reeded-aim.jpg) · [Outlet](geode-photos/sundew-bog-aim.jpg). Eight Survival strokes per size. Singles and pairs agree. Big and Massive need clearer separation. No player verdict.
- 40 Permafrost · `21da263` in field run `e468c70`, 20/20. [Revised sizes](geode-photos/permafrost.jpg) · [Assisted drain](geode-photos/permafrost-bog-aim.jpg). Nine native strokes per size, full condition. The cleft now draws the eye down to the outlet. Ordinary gives less direction. No player verdict.
- 44 Sundew · One low bank lost a fit in the stand-alone placement sample. Raised it on `e6c268d`. With normal side selection all 257 layouts per size fitted on Sundew, Thunderhead, regular Stormglass, Aftershock and Tempest. Most ordinary tips used the reserve search. Gameplay checks pending.
- 42 Copal · `21da263` field 20/20 with `e468c70`. [Sizes](geode-photos/copal.jpg) · [Honeycomb](geode-photos/copal-honeycomb.jpg). Two native brushes per size at full condition. The central reservoir now stands out. Rear pockets need an elevated view. No player verdict.
- 45 Obsidian · `e468c70`, field 20/20. [Sizes](geode-photos/obsidian.jpg) · [Overhead](geode-photos/obsidian-crown.jpg) · [One rim](geode-photos/obsidian-worked.jpg). Both assisted hammer strikes passed on each size. Server checked opposite faces. The four peaks overlap at eye level. No player verdict.
- 46 Scoria · `e468c70`, field 20/20. [Sizes](geode-photos/scoria.jpg) · [One rim](geode-photos/scoria-worked.jpg) · [Open](geode-photos/scoria-opened.jpg). Six native hits passed and crossing channels spared the sand on server. Strong vent silhouettes, conspicuous pore grid. No player verdict.
- 47 Kiln · `e468c70`, field 20/20. [Sizes](geode-photos/kiln.jpg) · [Assisted paired hit](geode-photos/kiln-hardened-aim.jpg) · [Basalt](geode-photos/kiln-basalt.jpg). Four native strikes per size to expose basalt, each collar independently locked until drilled. Big obscures the seam from the floor. No player verdict.
- 44 Sundew · `e6c268d` with field run `06f1208`, 20/20. [Sizes](geode-photos/sundew.jpg) · [Assisted drill](geode-photos/sundew-reeded-aim.jpg) · [Outlet](geode-photos/sundew-bog-aim.jpg). Eight native hits each, clear height change. Lower fork and drain compete for attention. No player verdict.
- 49 Thunderhead · `101ae0d`, field 20/20. [Sizes](geode-photos/thunderhead.jpg) · [Fork](geode-photos/thunderhead-crown.jpg) · [Worked](geode-photos/thunderhead-worked.jpg). Single assisted hit each. Bent top and straight end verified. Gold looks like a ridge head on. No player verdict.
- 50 Stormglass · `101ae0d`, field 20/20. [Sizes](geode-photos/stormglass.jpg) · [Overhead](geode-photos/stormglass-crown.jpg) · [Worked](geode-photos/stormglass-worked.jpg). Single assisted hit each. Tall kept its marker and separate recovery test. Big shows the lean best. Gold blends with Massive sand. No player verdict.
- 51 Aftershock · `101ae0d`, field 20/20. [Sizes](geode-photos/aftershock.jpg) · [Assisted crossing](geode-photos/aftershock-spired-aim.jpg) · [Faults](geode-photos/aftershock-faulted.jpg). One hammer and three drills per size. Four single drills exposed the same plate mask. The X needs a higher view on Massive. No player verdict.
- 52 Tempest · `101ae0d` field 20/20. [Sizes](geode-photos/tempest.jpg) · [Bank](geode-photos/tempest-riverbed-aim.jpg) · [Pipes](geode-photos/tempest-whispering-aim.jpg). Twelve assisted hits each, skips rejected. Strong wave on Massive. Small pipes crowded. Pitch logic reviewed without an audio audition. No player verdict.
- 54 Eclipse · `06f1208` field 20/20. [Initial sizes](geode-photos/eclipse.jpg) · [After three hammer hits](geode-photos/eclipse-opened.jpg). Nine hits total. Checkerboard dominates and taller silhouettes look alike. Retest revised horns. No player verdict.
- 56 Aurora · `06f1208` field 20/20. [Sizes](geode-photos/aurora.jpg) · [Poles](geode-photos/aurora-lodestone-aim.jpg) · [Vents](geode-photos/aurora-frostbound-aim.jpg). Thirteen assisted hits per size. Vertical vent miss free, lateral hits successful. Big shows its ribbons well, Massive hides a low star. No player verdict.
- 54 Eclipse · `940d79a`, field 20/20. [Horns](geode-photos/eclipse.jpg) · [Islands](geode-photos/eclipse-opened.jpg). Three native strikes per size. Quieter sides, front star framed. Ordinary is still busy. No player verdict.
- 57 Morel · `1ef91b8`, field 20/20. [Sizes](geode-photos/morel.jpg) · [Reeds](geode-photos/morel-opened.jpg). Four assisted brushes per size. Deep and local bores available. Big shows the stems best, one hidden on Massive. No player verdict.
- 58 Truffle · `1ef91b8`, field 20/20. [Sizes](geode-photos/truffle.jpg) · [Outlet](geode-photos/truffle-bog-aim.jpg). Six native strokes per size. Widening path points to the outlet. Largest lobes resemble peaks. No player verdict.
- 59 Lichen · `1ef91b8`, field 20/20. [Sizes](geode-photos/lichen.jpg) · [Junctions](geode-photos/lichen-mossy-aim.jpg) · [Shale](geode-photos/lichen-opened.jpg). Six assisted brushes per size. Eight singles and full tilted sheets verified. Mint junctions could stand out more. No player verdict.
- 61 Atoll and 62 Lagoon · `a1b5152` native 3/3 each with two and four brushes. Server checked salt faces and both river routes. Detached ends on larger fans. Recheck both after fixing the shared branching rule. No player verdict.
- 63 Nacre · `a1b5152`. Six assisted brush strokes per size and reflected drill checks passed. Both fans converge over the pearl. Recheck the branching rule. No player verdict.

### Regional pass and revised fans · f4c6522

All 20 required field tests passed. Fresh placement in the native client, assisted aim in ordinary / Big / Massive order. Counts below are cells removed through the gallery checkpoint. No player verdicts. A subsequent randomized field run hit the test route’s 800-stroke limit on a Massive specimen. Investigating.
- 61 [Atoll](geode-photos/atoll.jpg) · 72/416/1884. Attached tips, clear pool, square compact rim.
- 62 [Lagoon](geode-photos/lagoon.jpg) · 306/2390/7951. Compact fans crowd the channel. [Riverbed](geode-photos/lagoon-riverbed-aim.jpg).
- 63 [Nacre](geode-photos/nacre.jpg) · 300/1224/3265. Pearl stands out, pink fans blend in. [Mica](geode-photos/nacre-mica-aim.jpg).
- 03 [Banded](geode-photos/banded.jpg) · 9/9/9. Gold seams match across the rift. Big looks too regular.
- 04 [Spired](geode-photos/spired.jpg) · 9/9/9. Clear lane through towers. Compact height difference is subtle.
- 05 [Rippled](geode-photos/rippled.jpg) · 23/28/90. Strong dunes overhead, broad flat wall.
- 06 [Mossy](geode-photos/mossy.jpg) · 104/688/2412. Bright ribbon directs the brush. Server Rootsnout walked to fresh ordinary.
- 07 [Salt](geode-photos/salt.jpg) · 232/804/47. White versus blue is clearest on Massive.
- 08 [Shale](geode-photos/shale.jpg) · 38/50/90. Coherent slope, slightly busy seams.

### Regional locks · f1b5753 client, 85badd2 field

All 20 field tests passed on rerun. Earlier run reached the 800-step test limit at seed 5321629152613464423 on Massive. The old failure did not log the deposit. Assisted route now hammers compacted rock when safe and reports the deposit on exhaustion. No player verdicts. Fresh placement in the native gallery, assisted aim. Counts give cumulative cells at the pictured checkpoints.
- 09 [Mica](geode-photos/mica.jpg) · 408/5020/14036, four rings. Massive front hides center.
- 10 [Faulted](geode-photos/faulted.jpg) · 416/3192/10444, paired bridges. Big reads best.
- 11 [Frostbound](geode-photos/frostbound.jpg) · 772/6648/32932, four horizontal bores. Small white stripe is subtle.
- 12 [Riverbed](geode-photos/riverbed.jpg) · 352/2383/7573, two linked releases. Big valley easier than compact.
- 13 [Amber](geode-photos/amber.jpg) · 144/944/5702, two bands, pale edge less obvious on Massive. Server rejected empty Survival release and accepted Creative stand-in. No live Sapwing tested.
- 14 [Basalt](geode-photos/basalt.jpg) · 448/5544/17608, eight hits. Tall pillars conceal cores from ground.
- 15 [Cinder](geode-photos/cinder.jpg) · 270/2142/5351, first rim. Broken crown works but hides floor.
- 16 [Whispering](geode-photos/whispering.jpg) · 192/2280/7872, three notes. Middle pipe obscures glow on Massive.
- 17 Brood first pass · 36/244/760. Front wall blank. Recheck orange throat after 66917ce.

### Regional follow-up · ede6196 gallery, da33a7c field through Orbit

All 45 initial native size cases from Brood through Mycelial passed. No player verdicts. The added top-only island check found no reachable mint pocket above ordinary Void despite accessible side contacts. Reopened that row, changed the height map at 76e60d2, and queued targeted tool views. Pending entries need the complete field rerun.
- 17 [Brood](geode-photos/brood.jpg) · 36/240/756. Orange slope is visible, slightly stair-like. West vent test and Creative stand-in only, no live Survival helper.
- 18 [Mirror](geode-photos/mirror.jpg) · 69/117/64. Far face visibility checked. Massive top bore hides the echo.
- 19 [Orbit](geode-photos/orbit.jpg) · 360/296/228. Side blow local, top preview combines risks. [Linked hit](geode-photos/orbit-aim.jpg) clearer from above.
- 20 [Void](geode-photos/void.jpg) · first drill 9/24/12. Checkerboard on Big. Compact needs mint access from the top.
- 21 [Starfall](geode-photos/starfall.jpg) · 48/456/1338. First rim masked stars. Recheck lower front.
- 22 [Reeded](geode-photos/reeded.jpg) · 30/80/73. Regular rows, good valley on Massive.
- 23 [Coral](geode-photos/coral.jpg) · 112/788/2583. Blue channel separates fans. Front hides rear on Massive.
- 24 [Honeycomb](geode-photos/honeycomb.jpg) · 7/64/32. Wax wall hides pockets.
- 25 [Tufa](geode-photos/tufa.jpg) · 39/80/60. Twin peaks stand out, small pores look striped.
- 26 [Dripstone](geode-photos/dripstone.jpg) · 340/2440/8496. Four side hammer blows, compact necks difficult from above.
- 27 [Bog](geode-photos/bog.jpg) · 894/3922/14860. Clear trail, large outlet.
- 28 [Petrified](geode-photos/petrified.jpg) · 33/252/90. End grain legible, resembles lumber.
- 29 [Fulgurite](geode-photos/fulgurite.jpg) · 28/72/41. Regular diamonds easy to follow.
- 30 [Lodestone](geode-photos/lodestone.jpg) · 38/89/58. Clear poles, red top may mislead.
- 31 [Mycelial](geode-photos/mycelial.jpg) · 376/2500/8036. Four pulls, most legible runners on Big.

### Core rewards and contact reruns · da33a7c field, 76e60d2 native

- 01 [Sandstone](geode-photos/sandstone.jpg) · First drill 17/56/48. Clear turquoise seam, no direct clue to Core position. 257/257 fits per size, server pack/reload, full-condition single Core payout and stale-click rejection.
- 02 [Hardened](geode-photos/hardened.jpg) · [Live adult Cruncher](geode-photos/hardened-bite.jpg) followed by [unlocked rock](geode-photos/hardened-cracked.jpg) and one paid drill hit at each size. 518/5337/8875 cumulative cuts including shell. Low contrast beneath the shell. 257/257 fits per size, server gate, reload and single Core payout after damage. Plain Core reward, no pickaxe rolls.
- 18 [Mirror side echo](geode-photos/mirror-aim.jpg) · 144/180/180. Both full bores are clear in the count.
- 20 [Void](geode-photos/void.jpg) · Mint now accessible above all three, 64/16/32 per brush.
- 21 [Starfall](geode-photos/starfall.jpg) · Three stars visible from the floor, 48/456/1338. Client waits for helper.
- 22 [Reeded](geode-photos/reeded-aim.jpg) · Vertical bundles 52/120/172, more than the earlier side contacts.
- 24 [Honeycomb](geode-photos/honeycomb-aim.jpg) · High brush 69/144/216. Neighboring pockets stay bright.
- 25 [Tufa](geode-photos/tufa-aim.jpg) · Pore bores 112/150/185.
- 28 [Petrified](geode-photos/petrified-aim.jpg) · End grain 125/384/576.
- 29 [Fulgurite](geode-photos/fulgurite-aim.jpg) · Downward flash 34/59/97. Front line goes dark.
- 30 [Lodestone](geode-photos/lodestone-aim.jpg) · Forks 87/132/156. Red poles flank the cut.
- 32 Rolled stack probe at 4d105cd · 2250 three-sheet skylines. Each eligible top shell over each allowed base with two stress layers under it, three sizes. Every cap cleared through visible top keys and the mask stayed valid. No player verdicts.

### Field checkpoint · 2e11d0a (code 4d105cd)

All 20 required field tests passed in 2m37s with the core tests, the revised compact Void, revised Starfall, all ten terrain deposits and Layered. Verified IDs 20–31 with native evidence above. Starfall used a Creative Orbit ray stand-in after a blocked Survival attempt. Fulgurite stopped at the interrupted vein, and a nicked Mycelial runner left the cap for a separate brush stroke. Catalog routes use assisted aim, real placement and claim rays, and direct volume steps between selected paid hits. They do not measure unaided discovery or prove a player can finish with a single tool.
Layered passed seven deterministic rolls and three explicit combinations per size, including the first cut through reload, all openings, and a further fresh recovery run per size. It uses the original seeded distribution, excludes four gated bases and keeps the underlying bed. The additional tag distinguishes rolls from named stacks in the save. Explicit helper-dependent custom recipes keep their legacy path.

### Layered · 84bb5ce native gallery, 4d105cd implementation

Nine fresh placements. In each set the shots show ordinary, Big and Massive in that order. All 64 cap strokes matched the preview, cost one durability and preserved condition. All nine reached the selected base. A rolled helper-themed cap follows its layer rule, so Brood here is a nest, never a helper-gated base. No player verdict.
- [Draw one](geode-photos/layered.jpg) · 7/8/8 hits. Bog → Whispering → Starfall on Riverbed, Honeycomb → Tufa on Salt, Banded → Void on Cinder. [After the caps](geode-photos/layered-opened.jpg). The thin layers leave recognizable silhouettes, though the floor view can hide the pattern.
- [Draw two](geode-photos/layered2.jpg) · 10/2/4 hits. Faulted → Coral → Dripstone on Tufa, Amber on Mica, Petrified on Lodestone. [After the caps](geode-photos/layered2-opened.jpg). Best contrast on Big.
- [Draw three](geode-photos/layered3.jpg) · 8/12/5 hits. Shale → Starfall → Brood on Salt, Frostbound → Mycelial → Petrified on Salt, Mirror → Salt on Banded. [After the caps](geode-photos/layered3-opened.jpg). Strong split on Massive but the pale contacts read best from above.

[Native verification records](geode-verification.json) cover 192 successful placements of the 62 entries in this pass. Six are additional Layered draws. For each size the retained run is the latest passing capture, including its first find seed. The 730 assisted tool uses each matched the preview, increased tool wear by one and left condition at 100. The first Hardened cut count includes the real Cruncher release before paid excavation. The 7 cases for Moonstone, Reef and Tall Stormglass come from the earlier accepted work.

### Final inventory and compatibility · bb4318a

The [Creative tab](geode-photos/creative-tab.jpg) passed in Minecraft with 65 distinct names and 64 models, including regular and Tall Stormglass on the shared icon. The test toggled operator items off, on and off again. The regional client regression passed all 31 shell identities, full condition and free refusals. Its fixed cell addresses now use previously sealed regional samples. The separate gallery picked fresh templates from the actual Creative tab for the new formations.

The field suite passed all 20 required tests. GitHub Build [passed on bb4318a](https://github.com/Stonewizzard/mod/actions/runs/52676328144). No builds published and no merges. Live helper coverage and the distinction between assisted tests and player feedback are summarized at the top.
