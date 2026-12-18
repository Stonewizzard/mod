# Excavation redesign work log

[PR #130](https://github.com/Stonewizzard/mod/pull/130) merged the first set of improvements to the [64-geode inventory](https://github.com/Stonewizzard/mod/pull/128). Continue on `codex/geode-continuation` from current `main`. Open a draft PR with the first new batch and continue on that PR. Keep workshop animations, the vault reward and the random Layered entry separate. Wait for the player to request a merge.

## Original geodes

Use [the original review and its twelve acceptance tests](https://github.com/Stonewizzard/mod/blob/ff5acf3fce807b62aa7500636a0f8d04b49d6197/docs/workflows/original-geode-review.md#changes-to-try-in-order). The other 19 are regression controls. Check each box after the rule works, independent review findings are resolved, and the automated evidence is linked. Record any remaining human playtest separately.

- [x] Fulgurite — stop a discharge at a severed fork.
- [x] Dripstone — show how to reach each neck from ground level.
- [x] Brood — [choose an airway and invite a Cindercoil](#live-cindercoil-on-brood--draft-136).
- [x] Faulted — reward a precise seam strike without removing the slower route.
- [ ] Riverbed — make flow direction change the best first move.
- [ ] Cinder — let a vent cool the opposite rim.
- [x] Mycelial — follow connected runners and offer a fallback at a severed stump.
- [ ] Starfall — let the player choose and redirect the arrival path.
- [x] Amber — [prepare two threads and pull the crown with a Sapwing](#live-sapwing-on-amber--draft-136).
- [ ] Mirror — give local feedback only for a successful far-side bore.
- [ ] Coral — direct a low brush stroke toward the working tip.
- [ ] Lodestone — teach the difference between drilling from an end and from above.

Separate the player puzzle from creature integration in commits. Try Sapwing first, then Cindercoil and the Orbit ray. Check visible contact, obstructed approaches, interrupted actions, concurrent helpers and single reward delivery. Preserve the buried find. An empty-hand Creative release can test a prepared puzzle but cannot demonstrate animal behavior. Keep additional creature candidates in the review until selected.

## Named sequences

[Sequence review](sequence-review.md) covers all 32 named combinations. A thin cap uses `GeodeLayers` and the exposed base uses `RegionalChallenge`. Retest each affected combination after base changes. Compare with a bare base and a sibling with the same opening. If a base fix resolves a finding, show the evidence before deciding whether a separate cap change would improve play. Preserve tool-only completion.

The 18 follow-ups below use the tests in the sequence review. Keep the other 14 as controls.

- [ ] Fairyring
- [ ] Caldera
- [ ] Meteorite
- [x] Saltmarsh
- [ ] Evaporite
- [ ] Rime
- [ ] Snowfield
- [ ] Permafrost
- [x] Rosin
- [x] Sundew
- [ ] Kiln
- [ ] Thunderhead
- [ ] Aftershock
- [ ] Moonstone
- [ ] Aurora
- [x] Truffle
- [x] Lichen
- [ ] Reef

## How to run a batch

1. Pick the next unchecked design or a small group sharing a rule. Identify a concrete mistake to reproduce and the choices a player should see. Capture the old behavior when a visual comparison will help.
2. Add a focused regression case, implement the interaction and test the original review's pass condition. Use GPT-6.3 Astra with Ultra reasoning for every agent working on textures, including reviewers. Read the repository's Minecraft assets skill for artwork.
3. Have an independent design judge examine the cue, cost of a mistake, distinctiveness and recovery path. Have a separate reviewer trace the implementation and tests for counterexamples. Record findings and fix or explain any disagreement.
4. Check accessible top and side routes, all three tip poses, total wear including caps, preview versus actual cut cells, condition, packing mid-puzzle and reward integrity. Record the automated route and any gaps. Keep human first-attempt targets open until someone actually tests them.
5. Run the relevant Minecraft GameTests and native client checks. For regional interactions extend `tools/client_qa/regional.py` so the visual workflow runs the regional route. Inspect the run's scope, captured grid or hit, result JSON and unedited PNGs. Include the cursor for targeting changes. A successful unrelated route does not verify a geode.
6. Push the batch and link the tested commit, runs, screenshots, verdict and next work here. Continue from this log after a break. Recheck all 64 inventory entries and run the full suite at the end.

## Evidence

### Fulgurite

The [baseline client run](https://github.com/Stonewizzard/mod/actions/runs/49716310219) targets the north fork at (8, 10, 0). Repeat that strike after the change. The gameplay test also drills through one side of a fork and checks the exact eight junction cells plus three connected cells. The code reviewer found no route uphill, across a gap or through another plane. A partial cut through the double-width center vein can still conduct along the intact parallel side.

In a standalone simulation of the Java rules, the same front-face strike cleared 162, 149 and 163 cells for flat, upright and diagonal poses before the fix. It reached six different depth planes. The revised strike cleared exactly 34 marked cells on the near wall in all three poses. All three Fulgurite routes ended at full condition. Replaying the 96 named routes produced identical stroke counts to the original run.

The independent sequence reviewer flagged missing cap wear in the test harness. The updated GameTest carries cap strokes and brush uses into the base solver and checks all three poses of every named sequence. The [route table](sequence-review.md#simulated-routes-before-redesign) records totals from the standalone simulation.

[cc5283a](https://github.com/Stonewizzard/mod/commit/cc5283ad99da7e87680fa28ab790443c320d311b) passed [78 required GameTests](https://github.com/Stonewizzard/mod/actions/runs/49716952853/job/153153148896). The regional client logs confirm [162 before](https://github.com/Stonewizzard/mod/actions/runs/49716310219/job/153148770371) and [34 after](https://github.com/Stonewizzard/mod/actions/runs/49716955224/job/153150914342), matching preview and removal at 100 condition. The design judge accepted the fork rule and flagged the promise that every flash reaches the foot. The revised guide recommends starting high and warns about gaps.

[Before captures](https://github.com/Stonewizzard/mod/actions/runs/49716310219/artifacts/16962655564) · [After captures](https://github.com/Stonewizzard/mod/actions/runs/49716955224/artifacts/16962651133). See the later cursor review for the repeated aim and open views.

### Dripstone

Baseline route in regional.py targets the top of the northwest tooth, then its north neck at (3, 13, 3). Test the same preview at both eye heights before striking from ground height. These are Creative camera positions over the fixture floor. Human discovery remains untested (four of five within 30 seconds at each height). Next compare the lip, refusal, stand, ground and open views with the seam and side clue, then revisit Rime and Reef.

[Baseline client](https://github.com/Stonewizzard/mod/actions/runs/49726438645) · [Before PNGs and result](https://github.com/Stonewizzard/mod/actions/runs/49726438645/artifacts/16966037715) · [Revised client](https://github.com/Stonewizzard/mod/actions/runs/49727110585) · [After PNGs and result](https://github.com/Stonewizzard/mod/actions/runs/49727110585/artifacts/16967046339)

[Dripstone change](https://github.com/Stonewizzard/mod/commit/12bfacd42743bfdae41cb61a6f705a5f19145965) carries a lighter bend over two outward lips of each tooth. An overhead hammer refusal now tells the player to step back and strike sideways. The design judge accepted placement and recovery. The independent reviewer confirmed the active layer gets its own hint first. Reef still uses its original shallow layer. The reviewer found a stale camera sample could pass both views. The client now checks eye height and face as well as cell identity.

Both native runs reported regional scope, 47 PNGs, 142 cells previewed and removed on Dripstone and 34 on Fulgurite at 100 condition. The Dripstone driver requires an empty overhead preview, unchanged cuts after the click, then NORTH at (3, 13, 3) at relative eye heights 1.62 and 0.62. It strikes at 0.62. These are simulated viewpoints. The regional-only route does not run the Creative catalog or generate creative-result.json.

[Baseline build](https://github.com/Stonewizzard/mod/actions/runs/49726438636) and [6211733 build](https://github.com/Stonewizzard/mod/actions/runs/49727110635/job/153185373846) passed all 78 required tests. The latter passed on retry after an unrelated Cruncher walk failure. No fixes outside geodes. The revised GameTest ray-picks four necks at both heights on bare Dripstone and exposed Rime across three poses, including the taller Rime grid. It checks both horizontal approaches, exact quadrant masks, overhead safety and seam continuity.

**Verdict** — automated mechanics pass. Keep visual acceptance open. The reviewer noted that recess shading can darken the neck. Inspect the lip, refusal, stand, ground and open PNGs, including the action bar after the click. Unchanged cuts alone cannot distinguish refusal from a missed click. This session had no execution workspace to open the ZIPs. The temporary branch-only visual trigger was removed after both runs. GitHub had started only push builds on this draft. Use the existing visual workflow dispatch on codex/geode-workflow if PR checks still do not start.

**Next** — review the captures and compare Rime’s last vent with Iceberg and bare Dripstone before deciding on a cap change. Keep the human discovery trial separate. Brood is next in the original queue. Test both airway choices and the blocked center-only case before integrating a real Cindercoil.

### Brood

[Baseline driver](https://github.com/Stonewizzard/mod/commit/36c927de345092cf8c11d87c79873404b7c32ca5) · [Minecraft client](https://github.com/Stonewizzard/mod/actions/runs/49734459217) · [GameTests](https://github.com/Stonewizzard/mod/actions/runs/49734459362)

The design judge called out the north approach stripe. A player following the gold can land on the wrong square. The independent reviewer checked the straight-down rays to (9, 12, 3) and (8, 12, 8). The driver requires a drill in hand, UP on those exact cells, zero risk and previews of zero and 16 respectively. It records the response to the stripe click and checks the real center cut count. The existing Creative stand-in accepts the center alone. That is the behavior to reverse.

The first build failed in anvil_tier6 and forge_rune_integration. Retried without changing either system. [All 78 required tests passed on retry](https://github.com/Stonewizzard/mod/actions/runs/49734459362/job/153209251383). The regional run logged 16 center cuts followed by 1,408 total cuts with neither side prepared. [Cursor PNGs, hit records and result](https://github.com/Stonewizzard/mod/actions/runs/49734459217/artifacts/16970110487). The Creative click simulates a release. No live animal, charge or human playtest was involved.

The visual judge inspected 13 native PNGs from the baseline. The stripe and square look continuous and the refusal did not distinguish the center. The Dripstone action bar confirmed the overhead refusal and both horizontal views showed the intended quadrant. Its dark neck still needs a human discovery trial. Fulgurite's lower branches cleared with upper stubs intact. Placement messages from the adjacent specimens obscured the initial views, so the next driver waits for them to clear.

**Player puzzle** — drill the center, then enter one of two lateral passages from its outer face. Check that the blocked side and the untouched side refuse release, then try the prepared lip with both hands empty. Keep Cindercoil integration separate. Review the side cues and compare the old and new cursor views before acceptance.

[Airway implementation](https://github.com/Stonewizzard/mod/commit/02886db81967abbcb8e0d74030e2a3f271904415) · [78 required tests passed](https://github.com/Stonewizzard/mod/actions/runs/49735305691/job/153210867690) · [Regional client](https://github.com/Stonewizzard/mod/actions/runs/49735305689/job/153210867286) · [Revised cursor PNGs, hit records and result](https://github.com/Stonewizzard/mod/actions/runs/49735305689/artifacts/16970750539)

Center-only use left 16 cuts. The west drill preview matched 48 more. The untouched east side left 64 cuts and the west lip released the nest at 1,406 total and full condition. The difference from the baseline total depends on tip pose. GameTests cover both sides and all poses, a missing airway cell, packing, a blocked approach, wear, condition and the sealed reward. The native client used the west airway only.

The design judge accepted the choice and fallback but found the prompt ambiguous on the closed side. Name the open side, or either lip once both are drilled. The code reviewer flagged the old center-only route, replaced above, and requested negative checks for touching the wrong cell and carrying an offhand item. The follow-up checks these changes.

[Side-specific prompt](https://github.com/Stonewizzard/mod/commit/6c9a21ccab8ae4c40dea1b0acd07200ba8291358) · [78 GameTests](https://github.com/Stonewizzard/mod/actions/runs/49736178091/job/153213678640) · [Regional native pass](https://github.com/Stonewizzard/mod/actions/runs/49736178267/job/153213678609) · [Final cursor PNGs and result](https://github.com/Stonewizzard/mod/actions/runs/49736178267/artifacts/16970683792)

**Verdict** — automated player puzzle passes. The second west route recorded 16 center cuts, 48 more from the side and 1,408 after release at full condition. The same route repeated 142 on Dripstone and 34 on Fulgurite. The revised tests reject offhand items and contact one row below the lip. The draft-only push trigger was removed. Keep full captures in artifacts.

**Open** — inspect the revised PNGs against the baseline, including stripe refusal, center, mouth, wrong side, west lip and open. Check the cleared placement hints on Dripstone and Fulgurite. This session could inspect the baseline but could not unpack the revised artifact ZIPs. Human discovery and real animal behavior remain untested. The Creative action has no charge. Test interruption, contact, competing helpers and single payment with the actual animal after Sapwing.

**Next** — Faulted, then retest Aftershock and compare the thin Faulted layers in Caldera and Meteorite. Test both seam pairs, disconnected plates and the four-key fallback. Keep Rime and Reef open for the comparison above.

### Cursor review and Faulted

[Before PNGs, per-view state and result](https://github.com/Stonewizzard/mod/actions/runs/49745712800/artifacts/16973619264) · [Regional baseline](https://github.com/Stonewizzard/mod/actions/runs/49745712800/job/153244745413)

The first baseline run timed out after the client rejected an unregistered camera command. [Registering both views](https://github.com/Stonewizzard/mod/commit/f138201c64695ab83f90c51b260bfd1f23864b94) restored the route without changing play. Reviewers opened all 20 native PNGs from this rerun.

- **Fulgurite** passes the revised cursor check. The bright path stands out against purple. The open view shows cut channels with a separate gold remnant above the strike. The client removed 34 cells.
- **Dripstone** passes the revised cursor check. The refusal directs the player to the side. The ground and stand views highlight the same tooth and the open view loses only that tooth (142 cells). Keep the hint because the narrow neck can be hard to see. Compare Rime with Iceberg and bare Dripstone separately.
- **Brood** passes the player cue check. Copper guides lead to a distinct gold square. The stripe response names that square. The opened west tunnel has one gold lip and the closed east mouth remains two rows high. The center-only and wrong-side frames repeat earlier prompts. Unchanged cuts support those refusals. The positive native route used the Creative stand-in on the west side. The real Cindercoil remains open.

[Faulted implementation](https://github.com/Stonewizzard/mod/commit/cc9bc2015d784e02de25f3f6451c347129126ad5) · [78 required GameTests](https://github.com/Stonewizzard/mod/actions/runs/49746591756/job/153247607724)

The judge found the original divider indistinguishable from the other dark lines. Both original hammer targets removed zero cells. The new blue lines follow the uneven roof between gold keys. A broken line loses its paired action. Each key still works alone. The code reviewer caught a preview threshold that could accept a single large plate. The client now requires the exact south count and one of the three pose counts in the north.

The server tested both starting pairs, the four-key fallback, packing between pairs, a severed bridge and exact plate and crack masks on all three poses, including the exposed Aftershock base. The 32 named tool routes and the random Layered template remain in the suite. This tests the base after Aftershock's caps. Its Spired crossing still needs individual work.

[Revised PNGs, per-view state and result](https://github.com/Stonewizzard/mod/actions/runs/49746591838/artifacts/16975135993) · [Regional client](https://github.com/Stonewizzard/mod/actions/runs/49746591838/job/153247607942)

**Faulted passes.** Compare `regional-fault-north.png` and `regional-fault-south.png` in both runs, then `regional-fault-open.png`. The judge saw the cyan bridge on the far pair and a gold preview across both aimed plates. The near seam remains visible around the cursor. Only the remaining pair lights up after the first strike. No gold or cyan remains after the second. The Creative client matched both predictions at full condition, 514 north and 459 south. The temporary branch trigger and capture export were removed after review.

**Next** — Compare Caldera and Meteorite's thin Faulted caps against the bare puzzle and test Aftershock's Spired crossing separately. Riverbed follows in the original queue. Keep Sapwing, Cindercoil and the Orbit ray separate from player puzzle commits. No human trials ran here. Dripstone's four-of-five discovery target at both heights is still open.

### Caldera and Meteorite

[Paired sheets](https://github.com/Stonewizzard/mod/commit/24ececadc6bcf82d6cccb7b2abd704a235bc5030) · [Cue and fallback corrections](https://github.com/Stonewizzard/mod/commit/39e0eff269d30d7dc881ed747ab3334d8bbe143d) · [Final tests](https://github.com/Stonewizzard/mod/commit/61245ddd9a7e0e0336ae4ab3501ba16414417f49)

Caldera repeats the Basalt quadrants immediately on Faulted. Meteorite asks for seven hammer blows before either Cinder rim. On these two exact recipes, the final sheet now offers two blue seams alongside the four gold keys. Each intact row connects the inner edges of two keys. A missing cell breaks that row. Either pair can go first.

| Sequence | Opening | With pairs | With singles | Base to inspect |
| --- | --- | ---: | ---: | --- |
| Caldera | Two rim hits and four core drills | 8 | 10 | Spired soft lanes |
| Meteorite | Three star hits | 5 | 7 | Both Cinder rims |

The design judge flagged the raised rim in front of Meteorite’s recessed targets. The second row extends each seam onto the rim, matching bare Faulted. The code reviewer caught cyan appearing before the preceding sheet was gone, a stale four-key hint and a missing continuous fallback test. The revised cue waits for the active sheet and recommends the remaining keys once both links break.

The reviewer also spotted a bad assumption in the test setup. The [failed run](https://github.com/Stonewizzard/mod/actions/runs/49762976856/job/153302423672) confirmed an empty corner at (0,15). The corrected fixture exposes the northern seam by actually striking the rim and drilling the two northern cores on Caldera, or striking the northern star on Meteorite.

**Server verdict** — [61245dd passed all 78 required GameTests](https://github.com/Stonewizzard/mod/actions/runs/49763452273/job/153303845816), including regional_environment. Flat, upright and diagonal poses pass either pair first, four consecutive singles, exact preview masks, a severed row with its parallel row intact, overhead picking, reload between pairs, unchanged exposed bases and tool completion with the sealed reward. Both recipes on a Salt base still require four keys. The suite includes all 32 named routes and the random Layered control.

**Client evidence pending** — automatic approval review rejected a combined change to the shared client dispatcher and visual workflow. Neither file changed. The push build’s rendering job does not drive the regional route. No new screenshots or human playtests. Leave both boxes open.

**Next** — capture the original four-key routes at [8adfbfb](https://github.com/Stonewizzard/mod/commit/8adfbfb13e3ef3121d18125ba6cb770c91b9d8ef) and the paired routes at 61245dd. Aim at x 6–9 on z 3–4 and 11–12. Check the cursor before activation, after the first pair and on the first exposed base decision. Compare ground and one-block stand approaches from both ends. Check whether reaching the raised rim requires stepping up. Then review Aftershock’s Spired crossing separately and resume Riverbed. Keep the helper sequence Sapwing, Cindercoil, Orbit ray.

### Aftershock

**Design approved for testing.** The Spired arms overlap at x and z 6–9. A drill there clears both middle strips. Drilling an outside strip first preserves the choice. Drilling either middle arm away from the crossing spends the shortcut and leaves the other arm available for a single. The design judge favored this recovery rule and a hint spelling out both choices. The independent code reviewer found no blocking issue and suggested a damaged junction control. This follow-up tests one missing cell inside and just outside the crossing.

**Server evidence.** [e2f73a4](https://github.com/Stonewizzard/mod/commit/e2f73a40fca09f8960c05faceccd7b2ac2354391) passed [all 78 required GameTests](https://github.com/Stonewizzard/mod/actions/runs/49775035819/job/153343308635). The log confirms regional_environment ran. The three poses cover overhead picking at all 16 targets, exact preview and cut masks, wrong tool, an off-arm miss, packing, either middle single first, four singles, two outside drills after a double bore, intact Faulted and tool completion. The Salt control retains four singles.

**Visual verdict pending.** The push client job checks sculk. No regional screenshots or human trials came from this run. The GitHub connector has no workflow dispatch action and this session has no local execution environment. Leave Aftershock, Caldera and Meteorite unchecked. Compare Aftershock before at [1244d0f](https://github.com/Stonewizzard/mod/commit/1244d0fa6acaf7b4446202987bf75d72c8404101) and after at e2f73a4. Capture cursor views of an arm and the center, the surviving arm after a single, and the exposed Faulted keys. Check both ground and stand height. Resume the paired cap captures above, then Riverbed with Brine and Lagoon controls. Helper order remains Sapwing, Cindercoil, Orbit ray.

### Riverbed

**Approved for testing.** [566e0f8](https://github.com/Stonewizzard/mod/commit/566e0f88e473627e29e2051d994988da0067e913) keeps the original four gravel bars. Brush the wide turquoise end to follow an intact bend across two bars. The point lifts one. Flat and diagonal start on the west, upright on the east. A single changes banks and a double returns to the same bank. A gap or the last bar gives two equal ends. No animal is needed.

**Server evidence.** The [build log](https://github.com/Stonewizzard/mod/actions/runs/49784261772/job/153375123391) shows regional_environment ran and all 78 required GameTests passed. Bare Riverbed, Brine and Lagoon exercise both ends in all three poses. Two sweeps, three with recovery and four singles expose identical beds. Both extreme routes finish with accumulated wear, full condition and the sealed reward. Tests include overhead targeting, side previews, packing between doubles and a synthetic gap in the turn. The independent reviewer found the endpoint assertions could miss a reversed or missing taper. This follow-up tests the interior width along both layouts and a cut in the second bar.

**Client evidence pending.** Compare [the previous version](https://github.com/Stonewizzard/mod/commit/a496ec52b93dbacb8c0b3f755754bb51edc42fd8) with the new regional route. Inspect regional-river-before, point, wide, next and open PNGs and the river targets in result.json. Expect 62 versus 190 cells, then 418. These are predicted counts. The push client checks sculk. No regional client dispatch or human playtest yet. Keep the box open.

The [follow-up run](https://github.com/Stonewizzard/mod/actions/runs/49784714807) was canceled during GameTests. Its taper and broken second bar checks ran in the Cinder suite below.

### Cinder

**Design approved for testing.** [e3bc0d8](https://github.com/Stonewizzard/mod/commit/e3bc0d85b28eaf867280655b388accebf5cb7fa7) links the two rims with a hot channel. Hammer one rim, drill the gold floor, then hammer the pale opposite rim to shed its floor too. The judge requested a visible outer lip and a packed control after hammer, hammer, drill. The remaining bare floor stays gold and accepts only a drill. The independent reviewer found a gap in the hot channel checks. This follow-up samples both rows across the floor and up each rim, plus the neighboring color.

**Server evidence.** The [first combined run](https://github.com/Stonewizzard/mod/actions/runs/49785039530/job/153377947696) ran regional_environment. Its only reported failure was anvil_tier6. The [full rerun on 46f1f97](https://github.com/Stonewizzard/mod/actions/runs/49785505394/job/153379368270) ran regional_environment and passed all 78 required GameTests without anvil changes. This includes the Riverbed taper, both broken links, the Cinder heat channel and the six expected preview counts used by the native driver. The tests cover both starts on Cinder and after Meteorite in three poses, including both paired cap orders, side and overhead previews, exact cuts, reloading both branches, full condition and tool completion with the original reward.

**Client evidence pending.** Compare [the earlier Cinder](https://github.com/Stonewizzard/mod/commit/c7b5ff40dcb3b9a7cf1e63011dedef195510dde7) and this checkpoint. The regional driver saves the opening, cursor and after views for the rim, floor and cooled rim. Check hits and counts in result.json against 120, 126 and 246. No human playtests. The available GitHub connector cannot dispatch the [visual workflow](https://github.com/Stonewizzard/mod/actions/workflows/client-visual-qa.yml). A push build runs sculk rendering only.

**Next** — inspect regional captures for Riverbed, Brine, Lagoon, Cinder, both paired caps and Aftershock. Continue with Mycelial and the spore sequences. Keep Sapwing, Cindercoil and Orbit ray in that order for the separate helper work.

### Mycelial

**Design approved for testing.** [Live runner cuts](https://github.com/Stonewizzard/mod/commit/f25449405d8a4fb4e693c5a142d9e8fb8fc54000) replace quadrant-wide activation with a search along touching spores, runners and stems. The judge asked for a visible path up each step and a reachable stump when both feeds break. Either wall still works in one brush stroke. Only a drill aimed into the outward face of the pale riser can sever that feed while sealed. Brushing the clipped side stops at the gap. Lose both feeds and the white crown becomes a brush target from above.

**Review and GameTests.** The reviewer caught that the first test injected damage and that the northeast stem length varies by pose. Real drill strokes now reproduce both breaks. The remaining spores dim when the seal opens. The [first run](https://github.com/Stonewizzard/mod/actions/runs/49795955447/job/153415344659) reported only forge_rune_integration. The [live route](https://github.com/Stonewizzard/mod/actions/runs/49796492736/job/153417209349) ran regional_environment and passed all 78 required tests without changes to the forge. Across three poses the tests cover both walls of every cap, refusal, a 12-cell partial pull, a packed double break, exact preview masks, intact neighbors, wear, condition and the sealed reward. The native replay expects 207 on the intact northwest cap and 175, 183 or 179 on the northeast stump for flat, upright or diagonal.

**Native client.** The [first regional run](https://github.com/Stonewizzard/mod/actions/runs/49796492645/job/153417208320) drove the actual window in Creative and saved [82 PNGs and result.json](https://github.com/Stonewizzard/mod/actions/runs/49796492645/artifacts/16998858009). On DIAGONAL the north brush at hit 148 removed 207 cells. The next cap took one cut at 475, a clipped pull of 12 at 155 and one cut at 1246. The top brush at 1275 removed 179, bringing the total to 400 at 100 condition. These are automated clicks. Human discovery remains untested.

| Minecraft window | Captures and result.json | North pull |
| --- | --- | --- |
| [Original rules](https://github.com/Stonewizzard/mod/actions/runs/49797629135/job/153421159322) | [74 PNGs](https://github.com/Stonewizzard/mod/actions/runs/49797629135/artifacts/16999151594) | 205 |
| [Revised rules](https://github.com/Stonewizzard/mod/actions/runs/49798935862/job/153426610367) | [82 PNGs](https://github.com/Stonewizzard/mod/actions/runs/49798935862/artifacts/17000376593) | 207 |

**Visual pass.** The design judge inspected all three original and eleven revised Mycelial PNGs. Compare regional-mycelial-before, aim and open. Peach runners now connect the white wall patches over the steps. The clipped preview stops at the notch and the cap survives. After the second nick only the stranded crown turns white. The stump cursor shows the recovery instruction. The final stroke leaves both rear caps intact. Read the hit records for counts because the action bar can still show the previous stroke. The temporary draft trigger and screenshot export were removed after review.

### Riverbed and Cinder client checkpoint

**Riverbed and Cinder follow-up.** The same regional result recorded the upright Riverbed point at 450 (62 preview only), wide end at 461 (190 removed) and next bend at 2541 (418 removed). Cinder hits 2290, 2246 and 2301 removed 120, 126 and 246. These are bare bases. The named cap routes still need separate client evidence.

**Visual review of the bare bases.** [Cursor views and clean captures](https://github.com/Stonewizzard/mod/actions/runs/49797629135/artifacts/16999151594) from [the comparison job](https://github.com/Stonewizzard/mod/actions/runs/49797629135/job/153421159322) use the current Riverbed and Cinder rules. Only Mycelial used the original rules in that job. The reviewer inspected all 12 PNGs. Riverbed’s point lights one bar, its wide end lights two and the next sweep clears the rear pair. The turquoise ends look similar before hovering. Test first choices with people. Cinder exposes a gold floor, then the remaining rim turns icy blue with a white notch. Compare regional-cinder-after-floor.png with regional-cinder-cooled.png because the hammer preview tints that rim yellow-green. The final view shows level burgundy stone. Earlier versions and named routes still need visual comparisons.

**Next.** The design judge proposes two blue knots on Lichen’s Mossy layer only, at x 3–4 and 11–12 across z 7–8. Pair the strips within each half. A single root should disable only its own pair. Compare six, seven and eight strokes, packing and the first full Shale sheet with bare Shale. Keep Morel and other recipes as controls. Rosin and Truffle need their own cues. Return to the pending named captures and prior Riverbed and Cinder versions. Keep helper work separate in Sapwing, Cindercoil and Orbit ray order.

### Lichen

**Decision.** Keep the four spore sweeps. On Lichen’s Mossy layer, brush a blue knot to lift the two adjoining strips. A green root still lifts one. That choice costs one extra stroke on its half and leaves the opposite knot available. The design judge approved this recovery rule. No animal is required. Morel, bare Mossy and other layer combinations keep their old targets.

**Server.** [3368f99](https://github.com/Stonewizzard/mod/commit/3368f99c22f07e85ceb33432d2ca93f25e10732e) passed [all 78 GameTests](https://github.com/Stonewizzard/mod/actions/runs/49809404368/job/153462118312), including regional_environment. All three poses cover six, seven and eight brushes, both opening halves, top picking, wrong tools, packed singles, exact preview and removal masks, wear and sealed rewards. The first hammer cut matches the same seed’s bare Shale sheet. The independent reviewer suggested checking isolated damage and hint changes. A chip at z 7 breaks the west knot while a chip at z 6 leaves it usable. The paired hint retires when both knots are gone.

**Native comparison.** A fixed flat Lichen sample in Creative took four 63-cell spore sweeps. Both runs used the same brush hits on the roots at 100 condition.

| Minecraft window | PNGs and result.json | West hit 4227 | East hit 2283 | Total cleared |
| --- | --- | ---: | ---: | ---: |
| [Original](https://github.com/Stonewizzard/mod/actions/runs/49807969647/job/153457115108) | [Before](https://github.com/Stonewizzard/mod/actions/runs/49807969647/artifacts/17004868747) | 62 | 64 | 378 |
| [Paired](https://github.com/Stonewizzard/mod/actions/runs/49809404482/job/153462118456) | [After](https://github.com/Stonewizzard/mod/actions/runs/49809404482/artifacts/17005569937) | 126 | 126 | 504 |

**Visual pass for paired sweeps.** The design judge compared all five original and five revised PNGs. In `regional-lichen-after-se.png` two cyan knots interrupt the olive grid. Debris partly covers one, visible again in `regional-lichen-west-aim.png`. Compare both aim views. Each preview grows from a quarter to half the layer. After the west pull the opposite knot stays bright. In `regional-lichen-after-east.png` the original has two strips left and the revision shows only striped Shale. The temporary branch trigger and PNG log export were removed. Single recovery, the hint and the first hammer mask have server coverage only. Human discovery remains untested.

**Next.** Test Rosin after its two Amber and four spore sweeps. The judge recommends marking the east and west ends at y 12–14 and the north and south ends at y 9–11, following the existing grain rule. Compare the drill masks with bare Petrified and preserve Permafrost. For Truffle, try a spore trail over the rim to the low turquoise outlet and retire it on drainage. Return to the outstanding named comparisons and original Riverbed and Cinder views. Keep the separate helper order of Sapwing, Cindercoil and Orbit ray.

### Rosin

**Decision.** After the last spore, show the ends of two real drill bundles. The high patch faces east and west at rows 12–14. Drop three rows and turn a corner to reach the north and south patch. The judge recommended avoiding the corners and row 15, where the grain turns again. Only Amber over Mycelial over Petrified gets the marks and the three-row hint. A cross-grain stroke still costs an ordinary drill. Neither the drill nor the sealed tip changed.

**Server.** [2f37b03](https://github.com/Stonewizzard/mod/commit/2f37b034a4470dcc35371b6b2dc15fb2d1f75d1b) passed [all 78 required GameTests](https://github.com/Stonewizzard/mod/actions/runs/49819792087/job/153498950740), including regional_environment. In all three poses the six brushes survive repacking. Four side previews and cuts match bare Petrified and Permafrost. A west drill followed by a lower north drill still permits full-condition recovery with one brush and the original modifiers.

**Independent review.** A minimum count could also accept an ordinary bore. The follow-up checks the entire patch and independently traces each of twelve lines up to the first obstruction. The upright tip's dust shortens the lower cut. The client now checks each of the six brush addresses as well as the two drills.

**Native comparison.** The [first attempt](https://github.com/Stonewizzard/mod/actions/runs/49819454478/job/153497541012) stopped after Lichen because the client bridge did not recognize Rosin. The corrected driver registers all six commands.

[Before PNGs and result.json](https://github.com/Stonewizzard/mod/actions/runs/49823481806/artifacts/17011069241) · [Revised PNGs and result.json](https://github.com/Stonewizzard/mod/actions/runs/49823481806/artifacts/17012153199)

[Original client](https://github.com/Stonewizzard/mod/actions/runs/49823481806/job/153512014808) and [revised client](https://github.com/Stonewizzard/mod/actions/runs/49823481806/job/153512014081) used the same driver and Creative flat sample, seed 123. Only the original job restored RegionalChallenge from 24e437f. Both logs show ROSIN_ROUTE and REGIONAL_NATIVE_PASS. The two Amber strokes removed 126 each and the four spore strokes 63 each. West hit 1488 and north hit 165 each previewed and removed 192. Total 888 at 100 condition. [All 78 GameTests passed](https://github.com/Stonewizzard/mod/actions/runs/49823481646/job/153513780784) with the stronger masks after retrying an unrelated exposed_debris failure. No debris code changed.

**Visual pass.** The design judge compared six reduced screenshot previews per build. The last spore preview stays cyan. In `regional-rosin-after-lichen_se.png` a cream rectangle on the right sits one band above the one around the left corner. Both drill cursors land on the marks. The upper mark disappears after the first drill and the lower one stays visible. The final notches match the original. The shaded upper patch is subtler and the cursor tints the marks gold. These stand views do not establish action-bar readability or human discovery. The temporary comparison workflow edits are removed.

**Next.** Test Truffle’s trail to the low turquoise Bog outlet from all four sides and retire it on drainage. Continue pending named comparisons and earlier Riverbed and Cinder captures. Keep Sapwing, Cindercoil and Orbit ray in that order.

### Truffle

**Decision.** After the fourth brush stroke, pale spores lead from the beveled roof to the low turquoise outlet. From behind, two arrows lead around either side. The design judge flagged the missing outer roof row and the low approach where the whole roof disappears. The side arrows address both approaches. Drilling the outlet retires the trail. The bare Bog, Saltmarsh and other stacks retain their own cues.

**Review.** [Implementation and GameTests](https://github.com/Stonewizzard/mod/commit/69bb6bb8025f318383ca0bcf6e39771b3c1c3f5b) cover partial packing, three tip poses, both eye heights, misses, drainage and recovery. Independent review found that checking only the white centers would miss reversed roof arrows. The follow-up checks the wings, all 66 changed cells and the 12 untouched turquoise cells against bare Bog. The [native driver](https://github.com/Stonewizzard/mod/commit/ebaa32941df02c07ba51358bcdedd6da3beed901) checks the actual brush and drill masks. Both clients use a flat Creative sample with seed 123 and simulated eye heights of 0.62 and 1.62 above the same pedestal. An unchanged cut count alone cannot establish that a roof click registered.

**Server.** [All 78 required GameTests passed](https://github.com/Stonewizzard/mod/actions/runs/49832683208/job/153547810300) on [212efc6](https://github.com/Stonewizzard/mod/commit/212efc6226b0695c9ff5cf4205aea2f8fdc1ee34) after retrying the unrelated [exposed_debris failure](https://github.com/Stonewizzard/mod/actions/runs/49832683208/job/153544834939). The log confirms regional_environment ran. No debris changes.

[Before PNGs and result.json](https://github.com/Stonewizzard/mod/actions/runs/49832516780/artifacts/17016298206) · [Revised PNGs and result.json](https://github.com/Stonewizzard/mod/actions/runs/49832516780/artifacts/17017261410)

**Native comparison.** The [original client](https://github.com/Stonewizzard/mod/actions/runs/49832516780/job/153544035981) restored RegionalChallenge and RegionalTests from 630708f. The [revised client](https://github.com/Stonewizzard/mod/actions/runs/49832516780/job/153544036627) used the new rules. Both reported TRUFFLE_ROUTE, REGIONAL_NATIVE_PASS and regional scope. The Truffle results match exactly. Each brush removed 63 cells. A roof drill at 504 changed nothing. Both drain previews at 40 showed the same 56 cells. The lower view supplied the click, bringing the total to 308 at full condition. The temporary comparison workflow changes are removed.

**Visual pass.** The judge compared all 19 full-resolution PNGs per build. Before, only the north view showed the low turquoise patch. Now `regional-truffle-south.png` points around either corner. The side arrows lead to the dotted drop on the north face. The higher rear view compresses the roof arrows, but the rear directions remain visible. The transition and roof refusal show the full hint. In both `drain-aim` and `drain_high-aim` the cursor lands inside the outlet and the gold preview tints it green. The last-spore and open-top images match the originals byte for byte. After drainage the arrows disappear and the mud hint returns. First-time human discovery is still untested.

**Next.** Compare Saltmarsh with bare Bog and Truffle. Point from the last Reeded stalk toward the low outlet, check every last-stalk choice and verify that drilling the roof leaves the drain sealed. Keep Sundew’s paired reeds separate. Continue pending named comparisons and the original Riverbed and Cinder captures. The helper queue remains Sapwing, Cindercoil, then Orbit ray.

### Saltmarsh

**Baseline verified.** The design judge found that any of four strips can be last. Each offers sixteen legal drill hits. A clue attached to a single fixed stalk would miss most approaches. Keep every gold target, point from the remaining strip toward the outlet wall and carry the clue around both sides for players below the rim. Keep Sundew separate.

[Regression test](https://github.com/Stonewizzard/mod/commit/91691baf5267a900a015557cf9180d474e7bafeb) · [All 78 required GameTests passed](https://github.com/Stonewizzard/mod/actions/runs/49844466114/job/153586558080)

The log confirms regional_environment ran. Independent code review found no blocking issues. Across three poses the test checks 192 final hits and repeats each drill into the roof without opening the drain. Packing before the last strip and after one representative finish per strip preserves the cuts. Salt removes 252 cells, reeds another 252 and the separate low drill 56, for 560 at full condition. One route per pose continues through the reward check. Stroke and brush totals are solver counts. No human playtest.

**Implementation and review.** [Native comparison driver](https://github.com/Stonewizzard/mod/commit/eae30eff6adc455e18b960ffe84d8a2884d76ab2) · [Leaf trail and cue tests](https://github.com/Stonewizzard/mod/commit/f512ef4f45c6ca89e5b0580961e6f156e4cf8e54) · [All 78 required GameTests passed](https://github.com/Stonewizzard/mod/actions/runs/49845535890/job/153592067169) after retrying unrelated anvil_tier6 and pickaxe_fittings failures. The independent reviewer confirmed 146 changed Bog cells, no lost gold targets and the three camera heights for the different grids. The review flagged a missed roof click as a possible false pass, so the refusal prompt matters.

[Before PNGs and result.json](https://github.com/Stonewizzard/mod/actions/runs/49845535786/artifacts/17024080415) · [Revised PNGs and result.json](https://github.com/Stonewizzard/mod/actions/runs/49845535786/artifacts/17021644814)

**Native comparison.** The [original](https://github.com/Stonewizzard/mod/actions/runs/49845535786/job/153590372567) restored the three rule and test files from eae30ef. The [revision](https://github.com/Stonewizzard/mod/actions/runs/49845535786/job/153597879724) ran after a package mirror retry. Both logged SALTMARSH_ROUTE, BOG_ROUTE, TRUFFLE_ROUTE and REGIONAL_NATIVE_PASS with regional scope. The final drill at 2557 took 62, the roof attempt at 2541 took zero, and the low drill at 40 took 56. Both JSON records end at 560 cuts and 100 condition. Bare Bog and Truffle ended at 56 and 308. The clients used Creative input, seed 123, flat pose and two simulated heights on the same pedestal.

**Visual pass.** The judge inspected 28 reduced frames from each job. Compare `regional-saltmarsh-last-strip.png`, `-last-stalk.png`, `-top.png`, `-south.png` and `-refusal.png`. The old roof was blank. Two green leaf pairs now point along the stem. From behind, either direction leads around to the front. The sides are dimmer against the earth bands. The refusal restores the leaf hint. Both drain aim views show the crosshair inside the outlet. The high cursor almost fills the target vertically. Only the low aim supplies the click. All six open views lose the trail. Human first attempts remain open.

### Sundew

**Decision.** The design judge chose two blue Y forks on the Reeded sheet, one per half. Each joins two strips without replacing a gold key. Taking a single extinguishes only its own fork. The independent reviewer checked the 16 new targets and advised confirming old misses in post-click views. The driver captures both refusal prompts and retries the roof in the east fork column.

**Server pass.** [Paired reeds, tests and native driver](https://github.com/Stonewizzard/mod/commit/1877ff8604b6f5235a3fb86924c041e16699c806) · [All 78 required GameTests passed](https://github.com/Stonewizzard/mod/actions/runs/49849903294/job/153606011252). The log confirms regional_environment ran. Both orders and every combination of single and paired cuts were tested across three poses. The tests compare the ordinary targets with a reordered stack, chip each of the sixteen fork cells, check a chip outside the fork, repack between drills and finish a six, seven and eight stroke opening per pose through the reward check.

[Before PNGs and result.json](https://github.com/Stonewizzard/mod/actions/runs/49849903305/artifacts/17024966361) · [Revised PNGs and result.json](https://github.com/Stonewizzard/mod/actions/runs/49849903305/artifacts/17024244830)

**Native comparison.** The [original client](https://github.com/Stonewizzard/mod/actions/runs/49849903305/job/153606011781) restored GeodeLayers and RegionalTests from 704dbf8. The [revised client](https://github.com/Stonewizzard/mod/actions/runs/49849903305/job/153606012630) used the new rules. Both logged SUNDEW_ROUTE and REGIONAL_NATIVE_PASS. Both regional JSON files show four 126-cell brush strokes, then these drill results on a flat Creative specimen with seed 123.

| Target | Original | Revised |
| --- | ---: | ---: |
| West fork 2291 | 0 | 126 |
| East fork 2283 | 0 | 126 |
| Gold singles | 62, 64, 64, 62 | Skipped |
| Roof 2267 | 0 | 0 |
| Outlet 40 | 56 | 56 |

The original probes are misses, excluded from the eight productive cap strokes. The revised route needs six. Both finish the comparison at 812 cuts and 100 condition. Every drill preview matched the actual change. The mixed and all-single routes under the new rules have server coverage.

**Visual pass for paired cuts.** The judge checked all 57 reduced views including Saltmarsh controls. Compare `regional-sundew-reeds.png`, `-fork_w-aim.png`, `-after-west.png` and `-fork_e-aim.png`. The original probes bring back the golden stalk instruction. Overhead, the new junctions look like small blue ties. They flatten into dashes from high behind and disappear behind the rim at level height. The gold preview covers only the selected half. The opposite blue mark survives the west cut. The separate roof click restores the low outlet prompt. Both aim heights land inside the outlet. Only the low click opens it. The bare Bog layout still shows the outlet only from the front. Saltmarsh retains its green route and 560 cuts. The two runs differ in lighting. Human discovery, including recognition of the fork shape, remains open.

**Next.** Return to Amber. Test both thread preparation orders and preserve the tool routes for named layers. Keep the player puzzle separate from the Sapwing landing and one-shot release. Follow with Cindercoil and the Orbit ray. The earlier Riverbed and Cinder comparisons and pending named routes still need native evidence. The temporary paired workflow has been restored to its original configuration.

## Amber preparation · visual pass for the west-first route

The design judge recommended keeping the two raised gold targets and showing a separate pale thread along each brushed inner edge. A short bend points to a landing patch that lights after both strokes. The first brush names the remaining band. Saved cuts drive both cues. Named Amber layers retain their tool rules.

[Puzzle and tests](https://github.com/Stonewizzard/mod/commit/bdc25bea44bf1bbb7aa80ecb48094d783287a20e) · [78 required GameTests passed including regional_environment](https://github.com/Stonewizzard/mod/actions/runs/49858689636/job/153637262269) · [Original PNGs](https://github.com/Stonewizzard/mod/actions/runs/49858689660/artifacts/17030266167) · [Revised PNGs](https://github.com/Stonewizzard/mod/actions/runs/49858689660/artifacts/17028662712)

The [original client](https://github.com/Stonewizzard/mod/actions/runs/49858689660/job/153637265252) restored RegionalChallenge and RegionalTests from 05d5c16. The [revised client](https://github.com/Stonewizzard/mod/actions/runs/49858689660/job/153637265918) used the same driver. Both logged AMBER_ROUTE and REGIONAL_NATIVE_PASS. West hit 2035 and east hit 2043 each previewed and removed 60 cells for 120 total at 100 condition.

The judge inspected all 14 reduced views. Compare regional-amber-before.png, -w-aim, -w-top, -e-aim, -e-top and both angled views. Both cursors select only their raised band. The first cream thread turns inward while the center stays dim. It survives aiming at the second band. The pair joins a smaller gold patch. The prompt was fading, so human readability and discovery remain open.

The independent reviewer checked both orders across all three poses. The server tests include packing after each stroke, premature refusal, the existing one-shot simulated release and completion. The follow-up assertions check both bends, all 16 landing cells and the 60-cell masks. The follow-up Build passed as recorded below. The standard visual workflow is restored.

**Next.** Implement the Sapwing separately. Check a blocked landing and interruption preserve both threads, actual contact precedes the pull and competing animals cannot release twice. Then Cindercoil and the Orbit ray. The native Amber captures cover preparation only. Riverbed, Cinder and outstanding named comparisons still need evidence. No human playtest.

## Sapwing contact and release · server contract

[Amber follow-up](https://github.com/Stonewizzard/mod/actions/runs/49861094240/job/153645786114) confirmed the bend and landing assertions. [Contact checks](https://github.com/Stonewizzard/mod/commit/fd886952d6e029a0fe32a5c9915169c81513463e) passed [78 required GameTests](https://github.com/Stonewizzard/mod/actions/runs/49870822752/job/153680249461).

The design judge recommended continuous contact on the lit four-by-four patch. Each helper owns a temporary pull attempt. Ten consecutive ticks is a provisional half-second wind-up. Losing contact, missing a tick, blocking the landing or replacing the study interrupts it. The first successful pull opens the crown immediately. A second attempt cannot claim that opening. Only a successful return may authorize payment when the animal is connected.

The independent reviewer found that the packed fixture started at zero strokes, so a reset to zero could pass. [Revised GameTest](https://github.com/Stonewizzard/mod/commit/a4b8c61f69e07523ddbe5c205ce58e5dac905f95) uses a mock Survival player to brush both bands in either order on all three poses. It checks 120 cuts, rejection after just one band, hovering, the patch boundary, a roof appearing mid-pull, takeoff, missed and duplicate ticks, replacement, competing attempts and preservation of two strokes, condition and sealed reward data.

**Server verdict.** [Build](https://github.com/Stonewizzard/mod/actions/runs/49871181163/job/153681502499) ran regional_environment and passed all 78 required tests. Foot positions and ticks are simulated on single-block Amber. No animal spawned. The push client checks sculk. The earlier Amber cursor views cover preparation only. No human playtest.

**Next.** Connect one attempt per live Sapwing to server time and actual feet. Check approach clearance for its body, interruption, payment once, larger footprints and a layered base. Capture the landing, taut threads, pull and recovery in the regional client before accepting Amber. Then continue Cindercoil and the Orbit ray. Riverbed, Cinder and named comparisons remain open.

## Sapwing landing and honeycomb · server fixture

[First collision test](https://github.com/Stonewizzard/mod/commit/d01443f9a74de7e11523989ad445fc059afcef6f) ran the regional environment. The [only failure](https://github.com/Stonewizzard/mod/actions/runs/49884277528/job/153727871808) was rune_audit_rituals. No rune code changed. [Landing and payment](https://github.com/Stonewizzard/mod/commit/882704889810bdf8487bb909e84d57e9721b126b) passed [all 78 required GameTests](https://github.com/Stonewizzard/mod/actions/runs/49884798282/job/153729741055), including regional_environment.

The design judge accepted checking the whole descent and keeping the honeycomb until the pull succeeds. The adapter reads a living mob's bounds and the server clock. The caller must keep offering honeycomb in the selected hand within eight blocks of the helper. This provisional distance follows the existing Rootsnout range. Building permission and mob griefing must allow the pull. Success consumes one honeycomb in Survival. Creative payment exemption still needs a test.

The reviewer found that a stone above the neighboring column also hit the resting body. The revised test uses an upper slab and verifies that only the descending body hits it. A hover of 1/128 block tests support inside the existing height tolerance. The peeled Mica over Amber fixture now packs as a three-block specimen with cap and brush strokes recorded. Withdrawal at tick 30 preserves the entire packed item. The next ten ticks allow one release, with the packed result compared against the expected crown cut. The follow-up assertions in this checkpoint require both helpers to reach nine ticks and inspect the caller's hand directly.

**Verdict.** Automated server coverage only. Two bats with AI disabled supply real bounding boxes. The fixture sets their positions and grounded flags. No normal mob has access to this action. The push client checks sculk. The [earlier Amber cursor views](https://github.com/Stonewizzard/mod/actions/runs/49858689660/artifacts/17028662712) cover preparation only. No human trial or live Sapwing footage.

**Next.** Bind the invitation to one adult Sapwing and one reserved study. Check sight, perch, flight, cancellation, rest and two pulls against [the creature plan](regional-geodes.md). Test the two-block footprint and Creative exemption. Capture the actual approach, thread tension, release and interrupted recovery in the regional client before accepting Amber. Continue Brood, Starfall and the outstanding original and named comparisons. Leave Survival distribution unchanged.

## Amber landing and payment · [draft #136](https://github.com/Stonewizzard/mod/pull/136)

The [initial server run](https://github.com/Stonewizzard/mod/actions/runs/49907458338/job/153811151527) logged regional_environment and passed all 20 required tests at 7280315. It exercised a peeled Mica cap over Amber on three blocks in Survival and two in Creative. Both used stationary bats with AI disabled.

The design judge requested an obstruction outside the bat's descent and a second offer in the other hand. On two blocks the bat now stands at the low corner while a slab blocks the opposite column. The three-block case still isolates a clipped descent and races two helpers. Independent review prompted checks for nine ticks before each interruption, zero afterward and both payment modes on the same two-block footprint. [Revised tests](https://github.com/Stonewizzard/mod/commit/fde54da6e8532bdfa2617cc4c2e12b6320fd0e49) require a fresh ten ticks and compare the packed crown release and both hands on two blocks.

**Server checks passed.** The [revised job](https://github.com/Stonewizzard/mod/actions/runs/49908008342/job/153813110798) logged regional_environment and passed all 20 required tests. The [client job](https://github.com/Stonewizzard/mod/actions/runs/49908008266/job/153813116669) ran the workshop route. Neither AMBER_ROUTE nor REGIONAL_NATIVE_PASS appeared. This batch changes tests only. No human trial or live Sapwing evidence. Next bind one adult to one reserved study, then check sight, perch, flight, cancellation, rest and two pulls. Capture approach, tension, release and recovery in the regional client. Brood, Starfall and the remaining original and named comparisons are still open.

## Amber contact reservation and both brush orders · [draft #136](https://github.com/Stonewizzard/mod/pull/136)

[Server change](https://github.com/Stonewizzard/mod/commit/b2a7916604e74752caea77881d6e11c3f2ed4e4d) gives the first valid landing exclusive contact with that prepared study. Withdrawing the offer frees the patch immediately. A rival ticking first must allow the owner its entire following tick. After a missed tick the new owner starts at one of ten. The transient token holds no mob or player reference. The low-level simulated pull race still exercises single release independently of the landing gate.

The design judge requested reversed tick order, a stale cancellation, independent callers and a fresh hold after takeover. The code reviewer identified a second caller inside the footprint. Both callers now stand outside. [All 78 required GameTests passed](https://github.com/Stonewizzard/mod/actions/runs/49920294218/job/153856931097), including regional_environment. Two stationary bats with AI disabled supply the collision bodies. This covers contact and payment only.

[Client test](https://github.com/Stonewizzard/mod/commit/feef7c67c8304a3f6ea32428382a9335839aa833) uses a fresh Creative placement for the reverse order. The judge asked for the first hint before it fades. Review tightened the half-width check to the exact chamfered ridges. [Real Minecraft](https://github.com/Stonewizzard/mod/actions/runs/49920294215/job/153856986426) logged AMBER_ORDER we and ew, AMBER_ROUTE and REGIONAL_NATIVE_PASS. The regional result recorded 31 names, hits 2035 and 2043, 60 distinct cells per side, 120 cuts and condition 100 in either order. Cinder rim, floor and cooled rim previews were 120, 126 and 246.

**Visual review pending.** The [191 PNGs and result.json](https://github.com/Stonewizzard/mod/actions/runs/49920294215/artifacts/17056317813) are in a ZIP. This session could retrieve the archive and read the logged JSON but had no execution environment to unpack the images. Inspect captures/regional-amber-* and regional-amber-reverse-* before accepting either order. Compare before, aim, hint, top and angled views for the opposite-side prompt, persistent first thread and joined center. No human playtest.

**Next.** Connect one adult Sapwing to one invitation and study before approach. Check perch, sight, flight, two pulls, cancellation and rest. Capture the live approach, tension, interruption, recovery and release. Keep Amber open alongside Brood, Starfall and the outstanding original and named reviews. No changes to distribution or tool routes.

## Amber departure and interrupted reservation · [draft #136](https://github.com/Stonewizzard/mod/pull/136)

**Server fixture passed.** [Initial implementation](https://github.com/Stonewizzard/mod/commit/7280966ef475a5fd177fde8607df6a89f58a668a) reserves the prepared study from an exposed log within six blocks of the resin. Check sight from the perch to just above the rim. Renew in flight without advancing either pull. The design judge asked for late interruption. After nine contact ticks remove the log in Survival or block sight in Creative. Require the packed study and honeycomb to survive unchanged. Both successful holds now start with a new invitation, as the independent reviewer requested. The reviewer also found that the caller and helper could wander away together. Reject renewal outside the radius or grounded away from the log and test immediate takeover.

**Evidence.** [9e4b252](https://github.com/Stonewizzard/mod/commit/9e4b25241bee27ec29dd1cd41aa0156f2eb671f6) passed [all 78 required GameTests](https://github.com/Stonewizzard/mod/actions/runs/49931677298/job/153898770019), including regional_environment. [Real Minecraft](https://github.com/Stonewizzard/mod/actions/runs/49931677205/job/153896728700) logged both AMBER_ORDER directions, AMBER_ROUTE and REGIONAL_NATIVE_PASS. The client hit 2035 and 2043 in either order, cutting 60 cells per side and 120 total. [Client captures and result.json](https://github.com/Stonewizzard/mod/actions/runs/49931677205/artifacts/17060948003) cover preparation only. The GitHub connector returns a ZIP and this session has no shell to extract it. Before, cursor, hint and completed views still need inspection. No human playtest. The bats are repositioned by the fixture. No human trial or change to visuals, Creative release, rewards, distribution or named routes.

**Next.** Bind the reservation to one live adult, enforce one invitation per offer, check actual flight clearance and rest, animate two pulls and capture interruption, return and release. Amber, Brood, Starfall and remaining comparisons stay open.

## Amber flight clearance · [draft #136](https://github.com/Stonewizzard/mod/pull/136)

**Server fixture passed.** The [old failure](https://github.com/Stonewizzard/mod/actions/runs/49933482970/job/153902901076) recurred with [per-tick diagnostics](https://github.com/Stonewizzard/mod/actions/runs/49940441291/job/153926804274). In both logs the next two bats and caller appear to have been created before the previous final assertion failed. The second log showed a dead helper with a live caller in range. This points to the cleanup callback running again after discarding its bats. Schedule each subsequent fixture through a sequence one tick later, outside the delayed-task iteration. Keep both callers stationary and check each uninterrupted contact, payment and packed result separately. The bats retain ordinary health and removal rules.

**Design and code review.** An eye ray can miss stone that catches the helper between the perch and hover point. Sweep the body along that segment on departure and renewal. The judge asked for a mid-flight blockage, no charge or resin loss and immediate rival takeover. Both two-block fixtures cover those cases plus refusal to depart and a clear retry. The reviewer checked the diagonal near miss and recommended tolerating flush contact. The test independently checks clear sight, both endpoints and body overlap at 60% of the route. The adjacent stone permits passage.

**Evidence.** [709e4e8](https://github.com/Stonewizzard/mod/commit/709e4e8bc2a7fac931930f21c1d109f4b44e7ae3) passed [all 78 required GameTests](https://github.com/Stonewizzard/mod/actions/runs/49940941267/job/153928633036), including regional_environment. [Real Minecraft](https://github.com/Stonewizzard/mod/actions/runs/49940941276/job/153928709431) logged AMBER_ORDER we and ew, AMBER_ROUTE and REGIONAL_NATIVE_PASS. Both orders hit 2035 and 2043, cutting 60 cells per side and 120 total at condition 100. [191 PNGs and result.json](https://github.com/Stonewizzard/mod/actions/runs/49940941276/artifacts/17065461660) cover preparation. The screenshot reviewer could retrieve an earlier archive but this run has no execution workspace to unpack ZIPs. Before, cursor, hint and completed views in regional-amber-* and regional-amber-reverse-* still need inspection. No human playtest.

**Next.** A repositioned bat checks the planned corridor only. Bind one adult to one invitation, check actual movement and off-route collisions, rest and animate the two pulls. Capture the live approach, interruption, recovery and release before accepting Amber. Brood, Starfall and the remaining original and named comparisons stay open. Distribution, random Layered and all tool routes are unchanged.

## Amber detours and preparation review · [draft #136](https://github.com/Stonewizzard/mod/pull/136)

**Server check passed.** [b9a74cb](https://github.com/Stonewizzard/mod/commit/b9a74cba46b34cfbea893e27022bca63d5229114) checks the helper’s travel from its last accepted position on flight renewal and contact. A block across a detour cancels the claim even when the planned route and both endpoints are clear. The design judge spotted that the successful fixture jumped through the log. It now flies over the resin before descending. The reviewer confirmed the rival’s immediate takeover distinguishes a cancelled approach from a same-tick landing with zero progress. Survival tests airborne renewal and Creative tests touchdown. Both preserve the packed study and offer. [All 78 required GameTests](https://github.com/Stonewizzard/mod/actions/runs/49951403106/job/153963964707) passed, including regional_environment. The fixtures reposition bats.

**Preparation visuals passed in both orders.** The [real Minecraft regional job](https://github.com/Stonewizzard/mod/actions/runs/49951403110/job/153964082783) on 6b667d7 logged AMBER_ORDER we and ew, AMBER_ROUTE and REGIONAL_NATIVE_PASS. Hits 2035 and 2043 cut 60 cells each at condition 100. The [artifact](https://github.com/Stonewizzard/mod/actions/runs/49951403110/artifacts/17070014422) includes result.json and captures/regional-amber-* and regional-amber-reverse-*. The visual reviewer inspected all 18 before, aim, hint, top and angled views as 800×450 JPEG previews of the window captures. The temporary preview export was removed after inspection.

Each crosshair picks out one mint-highlighted gold ridge. The first hint names the opposite band correctly despite the particles. The exposed cream thread remains visible while aiming at the other ridge. Both threads join a bright gold square after the second stroke. The final top and angled previews match across orders. This verifies the prepared state only. No human playtest.

**Next.** Bind one adult Sapwing to one invitation. Verify live flight, two visible pulls, interruption, recovery, release and rest in Minecraft before accepting Amber. Brood, Starfall and outstanding original and named comparisons remain open. No changes to distribution, random Layered or tool routes.

## Amber invitations and rest · [draft #136](https://github.com/Stonewizzard/mod/pull/136)

**Server behavior passed with stand-ins.** One caller and one adult can reserve one prepared study at a time. A replacement honeycomb stack ends the invitation, even if it matches the old stack. Two independent pairs can work side by side. Interruptions release the caller and helper without payment or rest. A successful release starts a 400-tick rest on that helper in either mode. The tests check immediate refusal on a fresh study and query the rest deadline at +399 and +400.

**Review and correction.** The design judge requested competing invitations across two valid studies, independent pairs and a successful adult’s rest. The independent reviewer caught a rival reused for perch departure and direct contact. The [first run](https://github.com/Stonewizzard/mod/actions/runs/49958343803/job/153987179477) confirmed the failure on tick 43. Separate those controls and rebind the caller when a replaced study starts a fresh hold. Probe stale cancellation by trying the occupied caller against a free study. [7ffb7f5](https://github.com/Stonewizzard/mod/commit/7ffb7f582217a8c808f3e4bb5d2115db9d37f80f) passed [all 78 required GameTests](https://github.com/Stonewizzard/mod/actions/runs/49958791866/job/153988612486), including regional_environment. A pig tested juvenile and adult eligibility on the same log. Repositioned bats tested approach and contact.

**Preparation regression.** The [Minecraft client](https://github.com/Stonewizzard/mod/actions/runs/49958791822/job/153988753330) logged AMBER_ORDER we and ew, AMBER_ROUTE and REGIONAL_NATIVE_PASS. Both orders hit 2035 and 2043 for 60 cells per band. The [artifact](https://github.com/Stonewizzard/mod/actions/runs/49958791822/artifacts/17074121175) contains result.json and 191 original PNGs, including captures/regional-amber-* and captures/regional-amber-reverse-*. The reviewer inspected all 18 Amber previews at 800×450. Each cursor selected one ridge. The hint named the remaining band and the first thread stayed visible during the second aim. Both angled finishes matched. A stray brush particle overlapped the reverse overhead view. The masks matched at condition 100. Temporary preview export removed.

**Next.** Connect the invitation to an actual Sapwing adult. Fly from the log, show each pull, interrupt and retry, then check release and return to the perch during rest. Record the live route and human trials separately. Amber remains open. Brood, Starfall and remaining comparisons still need review. No distribution, random Layered or named tool changes.

## Amber flight under a low ceiling · [draft #136](https://github.com/Stonewizzard/mod/pull/136)

**Server motion passed with a stand-in.** [84dc81e](https://github.com/Stonewizzard/mod/commit/84dc81ea432e689c768dc82daf0efbce53cfbe1f) passed [all 78 required GameTests](https://github.com/Stonewizzard/mod/actions/runs/49966802391/job/154015117596), including regional_environment. A fresh AI-disabled bat starts on a log beside a two-block layered study. After setup, Minecraft resolves every movement and grounded contact. The test withdraws honeycomb midflight and again after nine supported ticks. Both trips return without a charge, rest or packed study change. The third trip releases once on contact ten, spends one Survival honeycomb and returns during rest.

**Review.** The design judge asked for real supported landings, interrupted recovery and a fresh retry. The independent reviewer found that the first return path climbed an extra eighth of a block above the log. That could strand the helper under a ceiling after payment. Retrace the cleared approach to the log surface and probe for support. The fixture now includes that ceiling and compares position, phase and contact count across duplicate ticks.

**Preparation regression.** The [Minecraft client](https://github.com/Stonewizzard/mod/actions/runs/49966802204/job/154015238735) logged AMBER_ORDER we and ew, AMBER_ROUTE and REGIONAL_NATIVE_PASS. Hits 2035 and 2043 each cleared the expected 60 cells at condition 100. The [artifact](https://github.com/Stonewizzard/mod/actions/runs/49966802204/artifacts/17077068526) includes result.json and 191 original PNGs. See captures/regional-amber-* and captures/regional-amber-reverse-*. The visual reviewer inspected all 18 window captures as 800×450 JPEG previews. Each crosshair sits in the selected mint highlight. West appears on screen right. Brushing it exposes the right thread and prompts east. The reverse order mirrors that cue. Both finish with joined threads and a central gold square. Final top and angled previews matched byte for byte across orders. Temporary preview export removed.

**Next.** Only the test constructs SapwingFlight. Bind it to a real adult and its invitation, coordinate two visible pulls with the ten supported ticks and capture live interruption, retry, release and return. No human playtest. Amber, Brood, Starfall and pending comparisons remain open. No distribution, random Layered or named tool changes.

## Amber invitation before takeoff · draft #136

[7570eb7](https://github.com/Stonewizzard/mod/commit/7570eb78a845b33808fc9b3d3a014b2f7b9b5118) closes a gap between creating a flight and its first server tick. The independent reviewer traced it to the first claim, which could silently adopt a different stack. The flight now checks the original honeycomb at construction and requires that same stack to launch. After launch the landing reservation handles withdrawal so the helper can fly home.

The design judge called for separate preflight and airborne responses. The moving bat stays on its log if the player substitutes an identical stack before launch. A swap after five flight steps turns it home immediately. The test also withdraws the offer in flight and after nine supported ticks. It checks both stack counts, the packed study and rest, then requires a single release on a fresh invitation.

**Automated verdict.** All [78 required GameTests](https://github.com/Stonewizzard/mod/actions/runs/49975014965/job/154042199802) passed, including regional_environment. The [Minecraft client](https://github.com/Stonewizzard/mod/actions/runs/49975015463/job/154042194796) logged AMBER_ORDER we and ew, AMBER_ROUTE and REGIONAL_NATIVE_PASS. West hit 2035 and east hit 2043. Each cleared 60 cells in either order. The [new artifact](https://github.com/Stonewizzard/mod/actions/runs/49975015463/artifacts/17079339283) contains 191 PNGs. See captures/regional-amber-* and captures/regional-amber-reverse-*.

**Visual scope.** The new run reported the route and counts without embedding images. The visual judge inspected all 18 [earlier window previews](https://github.com/Stonewizzard/mod/actions/runs/49966802204/job/154015238735) of the unchanged preparation route at 800×450. Each cursor selected one ridge, the hint identified the remaining side and the first thread stayed visible during the second aim. Overhead and angled finishes matched across orders. No human trial.

**Next.** Amber remains open. Only the test creates a flight. Connect the adult Sapwing and invitation, show two pulls over ten supported ticks, and capture live interruption, retry, release and return. Brood, Starfall and pending comparisons remain open. No changes to distribution, random Layered or tool routes.

## Live Sapwing on Amber · draft #136

**How to try it.** Put a log beside the study. On a one-block Amber geode, place the log two blocks to the side with its top level with the crown. Stand on the log and run `/summon examplemod:sapwing ~ ~ ~`, then step away. Brush both gold bands in either order and use honeycomb on the prepared Amber once. Keep the same stack in hand as the Sapwing flies over and pulls west, then east. Switching away before the second pull finishes sends it home for a free retry. Success costs one honeycomb in Survival and starts a 20-second rest. The adult is summonable. No new Survival distribution, Creative tab entries or changes to Layered selection and named tool routes.

**First live pass.** [8966a33](https://github.com/Stonewizzard/mod/commit/8966a33edea7bfafd807b7e09a0742b9d8c78c42) passed [78 required GameTests](https://github.com/Stonewizzard/mod/actions/runs/49978572819/job/154053980826). After the bat collision cases, a registered Sapwing flew to a two-block layered study. The test interrupted after five contacts, checked the packed contents, retried, checked ten consecutive contacts, one payment and the resting animal's refusal. [Minecraft window](https://github.com/Stonewizzard/mod/actions/runs/49978572805/job/154053884529) · [201 original PNGs, state and video](https://github.com/Stonewizzard/mod/actions/runs/49978572805/artifacts/17082525847). A Survival click and hotbar change interrupted the second pull. The judge could distinguish the two leans but the head hid much of the raised resin in the [first attempt](https://github.com/Stonewizzard/mod/actions/runs/49978572805/artifacts/17082525847). The independent reviewer also requested real click coverage for the offhand.

**Verdict.** [0f4d5c0](https://github.com/Stonewizzard/mod/commit/0f4d5c0f09e631834ffddfcd1df8eb59da9b6212) passed [all 78 required tests on rerun](https://github.com/Stonewizzard/mod/actions/runs/49979901768/job/154059321741) after an unrelated pickaxe fittings failure. [Native client](https://github.com/Stonewizzard/mod/actions/runs/49979901724/job/154058254903) · [205 PNGs, session video and state](https://github.com/Stonewizzard/mod/actions/runs/49979901724/artifacts/17082382768). West then east ran continuously with offhand honeycomb. East then west used the main hand and paused the game clock at observed milestones for screenshots. Both completed at 912 cleared cells and condition 100. The actor now reaches wider and raises its head. The attachment points scale with the footprint. The visual judge inspected all 14 reduced Sapwing captures. Both views show the first thread held through the second pull.

| Second pull before switching slots | Interrupted, both threads released | Back on the log, crown intact |
| --- | --- | --- |
| ![Both threads lifted](sapwing/before-interruption.jpg) | ![Wings open and threads down](sapwing/interrupted.jpg) | ![No charge or damage](sapwing/reset.jpg) |
| **Retry with two honeycomb** | **Approach** | **West rises on screen right** |
| ![Aim at prepared Amber](sapwing/retry-cursor.jpg) | ![Retry in flight](sapwing/retry.jpg) | ![Contact four](sapwing/west-pull.jpg) |
| **East joins west** | **Crown opens on contact ten** | **Return during rest** |
| ![Contact nine](sapwing/east-pull.jpg) | ![Crown off](sapwing/release.jpg) | ![Back on the log](sapwing/return.jpg) |

The prepared study stayed at 120 cleared cells and two honeycomb through the interruption on contact seven and the retry through contact nine. Release spent exactly one. Original PNGs are under `captures/sapwing-*`. The window shows one-block Amber. The server exercised a live adult on two blocks and stand-ins on three. No human discovery test. Next review Brood and its Cindercoil interaction, then Starfall and the Orbit ray. Keep the remaining comparisons open.

**Repeatability.** The [next window run](https://github.com/Stonewizzard/mod/actions/runs/49981540196/job/154063532590) exposed a QA mistake. The two separately placed specimens finished at 912 and 892 cells. Their rock layouts can differ. The regression now reads each prepared rock mask before inviting the Sapwing, independently computes the expected crown and four band ends, and checks exact cell identities before and after release for each route. Gameplay is unchanged.

## Brood airways and Cindercoil contact · draft #136

**Player puzzle passes automated review.** [Client driver](https://github.com/Stonewizzard/mod/commit/9a632e139dac4aa2903698a2deccc7f8d1a0986e) · [Minecraft window](https://github.com/Stonewizzard/mod/actions/runs/49991282809/job/154095433488) · [216 original PNGs, video and result.json](https://github.com/Stonewizzard/mod/actions/runs/49991282809/artifacts/17087788145). The regional route placed two fresh Brood geodes. Each center preview and cut covered 16 cells. Each side drill added 48. The empty-hand Creative test refused the center alone and the closed side. Both releases preserved condition 100. West cleared 1,408 cells and east 1,406. The two rock masks differ at y 4. Neither release touched the lower four rows or the protected middle below the roof.

The reviewer spotted that an overview click could miss the lip. The driver now checks the face and cell at y 11 before each attempt and waits for the drill hint to expire before trying the wrong side. The judge checked 22 reduced window captures. The center-only response refreshes the airway prompt. The wrong-side response names the correct lip. The opening narrows the shoulder from sixteen cells to twelve above the broad foot. The exact masks are in `broodCreative`. A human discovery test remains open.

| Center target | Both choices after drilling | Center alone refused |
| --- | --- | --- |
| ![Cursor over the gold center](brood/center.jpg) | ![Two trails exposed](brood/drilled.jpg) | ![Prompt at the sealed lip](brood/center-only.jpg) |
| **West drill** | **East refused** | **West lip** |
| ![West mouth](brood/mouth.jpg) | ![West prompt at east](brood/wrong-side.jpg) | ![West contact](brood/west.jpg) |
| **East drill** | **West refused** | **East lip** |
| ![East mouth](brood/east-first-mouth.jpg) | ![East prompt at west](brood/east-first-wrong-side.jpg) | ![East contact](brood/east-first-east.jpg) |
| **Before either passage** | **West release** | **East release** |
| ![Broad shoulder](brood/ready.jpg) | ![West opened](brood/open.jpg) | ![East opened](brood/east-first-open.jpg) |

**Server contact passes with simulated points.** [Curl implementation and tests](https://github.com/Stonewizzard/mod/commit/2721ae83696cdc2dbd7519b79990c9a1ee0798b2) · [all 78 required GameTests passed after removing the temporary frame export](https://github.com/Stonewizzard/mod/actions/runs/49992746523/job/154100094360). The design judge required keeping the chosen side when both passages are available. An obstruction on contact 44 ends that attempt even when the other side remains clear. A fresh attempt on the opposite side works. Only one competing curl can signal success. Independent review added single-airway wins from both sides, a missing lip, and replacement of the packed study. Duplicate ticks, skipped ticks and misplaced contact cannot advance a release. These fixtures exercise one-block specimens with simulated timing. They have no actor, inventory payment or charge.

**Next** — Keep Brood unchecked until live Cindercoil integration passes. Test crimson fungus through the actual block interaction in both hands, including a rejected offering above plantable ground. Check for accidental planting or consumption. Bind the caller and adult to the chosen lip, check safe access including lava and larger footprints, and verify interruption, retry, one payment and cooldown. Capture approach, tail hook, squeeze, vent and uncurl. Then review Starfall and the Orbit ray. No change to distribution, random Layered, named routes or the other shells.


## Brood lava and large footprints · draft #136

**Simulated contact passes.** [Guard](https://github.com/Stonewizzard/mod/commit/506dd11d1039ccfb2b422e812ee0efca368f9596) · [expanded regression](https://github.com/Stonewizzard/mod/commit/3f57a22a251c1ba96a47975f308f6d7223ce4fe5) · [78 required GameTests passed](https://github.com/Stonewizzard/mod/actions/runs/50000100640/job/154124065901). A curl now checks for lava immediately beneath the two clear approach blocks at each contact. The design judge limited the new check to the chosen lip and kept the Creative rule unchanged. Independent review caught a missing second column in the two-block test. The fixture now puts lava at every approach and footing position on contact 44, for both sides of two- and three-block nests. The packed stack stays unchanged. Clearing lava cannot restart that curl. A fresh attempt succeeds with lava beside the opposite lip and matches the expected packed release.

**Creative regression passes.** [Minecraft window](https://github.com/Stonewizzard/mod/actions/runs/50000100735/job/154124193545) · [216 PNGs, video and result.json](https://github.com/Stonewizzard/mod/actions/runs/50000100735/artifacts/17091746152). Regional scope ran both one-block routes. Each drilled 16 then 48 cells and refused the closed side. West released 1,408 cells and east 1,406 at condition 100. Neither mask touches the bottom four rows. The judge confirmed both cursors hit the indicated gold lip and both releases narrow the shoulder above the broad foot. The west view exposes more gold at the front corner than the previous capture. The six views below are reduced copies of the window captures.

| Before | Cursor | After |
| --- | --- | --- |
| ![West setup](brood/scale/ready.jpg) | ![West lip](brood/scale/west.jpg) | ![West release](brood/scale/open.jpg) |
| ![East setup](brood/scale/east-first-ready.jpg) | ![East lip](brood/scale/east-first-east.jpg) | ![East release](brood/scale/east-first-open.jpg) |

**Next** — Brood remains open. Verify crimson fungus handling in both hands over plantable ground. Test a live adult’s approach and body clearance, interruption, retry, single payment and cooldown. Capture the hook, squeeze, vent and uncurl before Starfall. No human trial ran.

## Brood fungus offers · draft #136

**Rejected offers pass.** [Tested revision](https://github.com/Stonewizzard/mod/commit/c756fb09dd888a937f32cf65af55560b07cbd19f) · [78 required GameTests passed](https://github.com/Stonewizzard/mod/actions/runs/50010466860/job/154161058956). While the exposed Brood shell still needs a release, normal use reserves crimson fungus for the nest. An empty main hand defers to the offhand. The design judge flagged accidental planting and misleading Creative instructions. Early offers now retain the drilling clue, missed offers point to the open lip, and a valid offer explains that no Cindercoil is available.

The Survival test uses both hands from both directions on a center-only nest, at the prepared lip, on the closed side and below the lip. Refusals preserve the packed specimen and stack without planting or starting a cooldown. Sneaking on the same hit plants one fungus on crimson nylium. Both hands also passed the prepared Creative case.

**[Regional Minecraft window](https://github.com/Stonewizzard/mod/actions/runs/50010466861/job/154158665527)** · [222 original PNGs, result.json and video](https://github.com/Stonewizzard/mod/actions/runs/50010466861/artifacts/17096555981). Independent review caught neighboring blocks in the camera path and a missing-click risk in the state checks. The fixture clears the adjacent pedestal after the gallery shot. Both Creative captures show the refusal message after the click. West hit cell 2224 with the main hand and east hit 2239 with the offhand. Both kept two fungus, 64 cuts, condition 100 and clear space above the soil. Subsequent empty-hand releases matched each rock mask at 1,408 and 1,406 cuts respectively. These views are reduced copies.

| Prepared | Cursor | After use |
| --- | --- | --- |
| ![West preparation](brood/offers/prepared.jpg) | ![West main hand](brood/offers/offer.jpg) | ![West refusal](brood/offers/refused.jpg) |
| ![East preparation](brood/offers/east-first-prepared.jpg) | ![East offhand](brood/offers/east-first-offer.jpg) | ![East refusal](brood/offers/east-first-refused.jpg) |

**Next** — Keep Brood open. Connect the offered hand and selected lip to a live adult Cindercoil. Verify safe approach and body clearance, interruption, retry, competing adults, single payment and cooldown. Capture hook, squeeze, vent and uncurl before Starfall. No human playtest ran.

## Brood contact and payment · draft #136

**Server contact passed with a stand-in.** [Contact and payment](https://github.com/Stonewizzard/mod/commit/ecbdc5980ebd801e0496f55eecab9e6abc193bd7) · [Live lava check](https://github.com/Stonewizzard/mod/commit/66dec5a0830ce9edba0db80f50e67fa8b75e4dac) · [78 required GameTests passed, including the regional environment](https://github.com/Stonewizzard/mod/actions/runs/50020580837/job/154192849120).

A stationary adult pig supplies the collision box. The test advances the clock explicitly. Its flank reaches the chosen lip from the west with a main-hand offer and from the east with an offhand offer. After 43 valid ticks, substituting an identical stack or putting stone or lava across the outer edge cancels the attempt. The packed study, both fungi and the helper’s charge survive. Independent review caught stale entity fluid state, so contact checks the current lava in every cell the body overlaps.

A fresh 44-tick hold spends one fungus in Survival. Repeating the winning tick spends nothing. The helper rests through tick 399 and can start again at 400. Creative completion keeps the remaining fungus. The 20-second rest follows Sapwing’s timing pending playtesting.

**[Regional Minecraft regression](https://github.com/Stonewizzard/mod/actions/runs/50020580800/job/154198743233)** · [222 PNGs, result.json and video](https://github.com/Stonewizzard/mod/actions/runs/50020580800/artifacts/17101407315). The retry after a display setup timeout reached REGIONAL_NATIVE_PASS. West hit 2224 with the main hand and east hit 2239 with the offhand. Each refusal kept two fungi, 64 cuts and condition 100. Both Creative releases matched their 1,408-cell masks in this run. Independent visual review used the six earlier views above. The new archive was verified through the route log and capture count only. The client still shows the refusal path, with no successful animal payment shown.

**Next** — Brood remains open. The contact code has no live caller yet. Bind a real adult Cindercoil to the selected invitation, check the full body along approach and departure as the design judge requested, and test competing adults and interruption in motion. Capture hook, squeeze, vent and uncurl before Starfall. No human playtest ran.

## Brood rival offers and slide clearance · draft #136

**Server regression passed with two adult pigs.** [Tested revision](https://github.com/Stonewizzard/mod/commit/3d9e95e77fdec4ccdee2a11e7d9218055cb3e856) · [78 required GameTests](https://github.com/Stonewizzard/mod/actions/runs/50031616814/job/154230582937) · [Regional client](https://github.com/Stonewizzard/mod/actions/runs/50031616771/job/154230612975) · [222 PNGs, result.json and video](https://github.com/Stonewizzard/mod/actions/runs/50031616771/artifacts/17103864583)

Both adults reached 43 contacts on opposite lips. At tick 44 only the winner spent its fungus and entered rest. The test reverses the winning side. The full body sweep caught stone and lava between clear endpoints on approach and a new stone obstacle on departure. Clearing the exit allowed passage without another payment. The fixture repositions the animals and advances time explicitly. Independent review caught a misplaced method and an endpoint outside the fixture. Both were corrected before the passing run.

**Client regression passed for refusal and Creative release.** The regional log reached REGIONAL_NATIVE_PASS. West main hand hit 2224 and east offhand hit 2239. Each refusal kept both fungi, condition 100 and the exact 64 prepared cells. Each Creative release matched its 1,408-cell mask. The design judge rechecked the six earlier views in [Brood fungus offers](#brood-fungus-offers--draft-136). Both cursors sit on gold and both refusals show two fungi with no visible planting. This session could download the new ZIP but could not extract it. Its PNGs and result.json still need inspection. No human playtest ran.

**Next** — Keep Brood open. The slide check covers horizontal clearance only. Bind a live adult to the chosen lip and hand, reserve the study against rival invitations and check support and clearance on every step in both directions. The judge recommends stopping safely if the exit becomes blocked after payment. Test interruption and fresh retry in motion. Capture hook, squeeze, vent and uncurl before Starfall.

## Brood footing during the curl · draft #136

**Passed with adult pig stand-ins on both sides.** [Tested revision](https://github.com/Stonewizzard/mod/commit/db0af7a5a09f04850badd8f6233a5e7effebeab8) · [78 required GameTests](https://github.com/Stonewizzard/mod/actions/runs/50041923965/job/154266112091) · [Regional Minecraft client](https://github.com/Stonewizzard/mod/actions/runs/50041924015/job/154266185088) · [222 PNGs, result.json and video](https://github.com/Stonewizzard/mod/actions/runs/50041924015/artifacts/17110667142)

The level slide requires a continuous surface under the entire body, including the narrow overhang of the south flank. Independent review caught the difference between placement support and the height an animal stands on. The helper now checks the collision shape it encounters. A missing tile, lower slab or soul sand interrupts the approach. An upper slab flush with the floor works. Losing support on contact 44 cancels without payment or rest and requires a fresh attempt. A gap after payment blocks the return until repaired and leaves the charge spent.

**Fresh client regression.** The design judge inspected the six views below. Read down each column for preparation, aim and refusal. West is on the left, east on the right. The crosshairs land on gold. West main hand hit 2224 and east offhand hit 2239. Each refusal kept two fungi, bare soil, the same 64 cells and condition 100. The regional route reached REGIONAL_NATIVE_PASS. Creative releases matched the expected masks for these finds, 1,406 cells west and 1,408 east.

![West and east Brood preparation, cursor and refusal in Minecraft](brood/offers/footing.jpg)

**Next** — Brood stays open. The pigs were positioned by the fixture. No live movement, successful animal payment on screen or human playtest yet. Bind an adult Cindercoil to one invitation, side and hand. Reserve the study, check each step and pause at a blocked exit after payment. Test interruption and retry in motion. Capture hook, squeeze, vent and uncurl before Starfall.

## Brood invitation ownership · draft #136

[Server changes and race fixtures](https://github.com/Stonewizzard/mod/commit/9d450099d6083a9b0acad9ca0d8f71dbac40ae34) · [Build](https://github.com/Stonewizzard/mod/actions/runs/50051523754) · [Minecraft window](https://github.com/Stonewizzard/mod/actions/runs/50051523798/job/154298890481)

The design judge recommended one adult per study across both lips. The first valid inward step reserves both the adult and the study. A rival gets zero contact ticks and must receive a new invitation. Missing a tick frees both claims. A stale cancellation leaves a successor alone. Creative empty-hand release waits for the reservation to end. Independent review caught cleanup order for the shared weak reference and a missing check on direction and lane. The reviewer verified both fixes. The fixtures use stationary adult pigs on both sides, including one adult offered a second study.

[All 78 GameTests passed](https://github.com/Stonewizzard/mod/actions/runs/50051523754/job/154302125545) on the same revision after separate failures in rune_audit_rituals and forge_rune_integration. Neither system changed. [Client archive](https://github.com/Stonewizzard/mod/actions/runs/50051523798/artifacts/17115723732) · The log reached REGIONAL_NATIVE_PASS. West main hand hit 2224 and east offhand hit 2239. Both refusals preserved two fungi, 64 cuts and condition 100. Creative cleared 1,408 cells west and 1,406 east. The judge rechecked the [six prior preparation, cursor and refusal views](brood/offers/footing.jpg). This run had no ZIP extraction environment, so the fresh frames remain uninspected. The client exercised the existing no-helper route only.

**Next** — Brood remains open. A live adult must hold the invitation, apply each validated step, maintain contact and pause on a blocked paid return. Test cancellation and fresh retry in motion. Capture hook, squeeze, payment, vent and uncurl before Starfall. No human playtest ran.

## Brood approach and paid return · draft #136

[Movement driver](https://github.com/Stonewizzard/mod/commit/c4a57156c978d4479619f6280e5a02292c5e9ef1) · [Return ownership and regression checks](https://github.com/Stonewizzard/mod/commit/2a826cb535b0a76a870c1b4684ad024173cb7e92) · [78 GameTests passed](https://github.com/Stonewizzard/mod/actions/runs/50063346963/job/154339805399) · [Minecraft window](https://github.com/Stonewizzard/mod/actions/runs/50063347864/job/154339811888) · [Original frames](https://github.com/Stonewizzard/mod/actions/runs/50063347864/artifacts/17122203424)

**Server verdict** — The driver moves a pig stand-in by at most one eighth of a block per tick. A duplicate tick cannot advance it. Swapping identical fungi in motion cancels the invitation without charge. A fresh invitation earns all 44 contact ticks after arrival, pays once and returns to its own starting point. The test advances the clock explicitly on both sides. Independent review caught a reused stack and an extra tick in the return assertion. A blocked return now drops references to the player and study and keeps the adult busy even after its 400-tick rest expires. The fixture tries a competing invitation at that point and verifies the eighth step finishes the repaired return.

**Client verdict** — REGIONAL_NATIVE_PASS. The west main hand hit 2224 and east offhand hit 2239. Both refusals kept two fungi, bare soil, 64 cut cells and condition 100. Each Creative release matched its 1,406-cell mask. The design judge compared all six frames with footing.jpg and confirmed both crosshairs on gold and both refusal messages legible. West is on the left and east on the right. Read down for preparation, aim and refusal.

![Brood preparation, cursor and refusal on both lips](brood/offers/slide.jpg)

**Next** — Brood remains open. Give a live adult Cindercoil ownership of the slide, require a hit on the chosen lip and keep the no-helper refusal. Capture the hook, squeeze, payment, vent and uncurl from an oblique angle that shows the flank and held count. Verify interruption and retry in the live client before Starfall. No human playtest ran.

### Brood adult selection and caller ownership · draft #136

[Selection](https://github.com/Stonewizzard/mod/commit/1f45e864b9bc51c191204140c5e4b310efe5a0c0) · [Reviewed tests](https://github.com/Stonewizzard/mod/commit/2d4660ec71c4d4ed84558754e56fb2754ad2c583) · [78 GameTests passed](https://github.com/Stonewizzard/mod/actions/runs/50075597962/job/154384455590) · [Minecraft window](https://github.com/Stonewizzard/mod/actions/runs/50075598036/job/154382508555) · [Capture archive](https://github.com/Stonewizzard/mod/actions/runs/50075598036/artifacts/17127253015)

**Server verdict** — The invitation selects the nearest eligible flank on the offered side. The design judge flagged an adult aligned with a missing contact cell and a blocked lane beyond the first step. Selection checks the projected support cell and the full sweep before reserving. An adult already at the lip earns no free contact. Pig stand-ins exercised opposite sides, a blocked lane, a nearer juvenile, interruption and a second invitation. The independent reviewer found that the caller test also reused the adult or study. The revised test uses a different adult, second study and offhand, then repeats the invitation after expiry. The first build of the reviewed tests failed only in sculk_collar. All 78 passed on the same revision without changing sculk.

**Client verdict** — REGIONAL_NATIVE_PASS. The reviewer caught an empty main hand masking an offhand cooldown. The fixture now remembers any observed cooldown on the fungus itself. West main hand hit 2224 and east offhand hit 2239. Both refusals kept two fungi, 64 cuts, condition 100 and bare soil with no observed cooldown. Both Creative masks matched 1,408 cells. Compared with the [previous run](brood/offers/slide.jpg), the cursor still sits on gold and both refusal messages are legible. The rows show preparation, aim and refusal, with west on the left. Reviewed the six window captures through the Actions montage and checked the route log. The original PNGs and result.json remain in the archive and were not separately extracted.

![West and east Brood offers after the invitation checks](brood/offers/selection.jpg)

**Next** — Brood stays open. The live offer now checks the first visible face, cell and outside eye position. Only the tests supply candidates. Bind the selector to nearby adult Cindercoils, store the winning slide on that adult, tell the player to keep holding the fungus and preserve the no-helper refusal. Verify interruption, retry, hook, squeeze, payment, vent and return with an oblique client view before Starfall. No human playtest ran.

## Live Cindercoil on Brood · draft #136

**Automated verdict — pass.** [Adult and client fixture](https://github.com/Stonewizzard/mod/commit/3faae9648fd9ca898c488689f47b769e2294e3b4) · [Camera timing](https://github.com/Stonewizzard/mod/commit/8d9c8469b29e0fb162b0f9015a5b4dee88f8a60a) · [Retry cue](https://github.com/Stonewizzard/mod/commit/9d51350b9552bbb54d78e31ea0e891840880ef2c) · [78 GameTests](https://github.com/Stonewizzard/mod/actions/runs/50091502242/job/154438671087) · [Minecraft window](https://github.com/Stonewizzard/mod/actions/runs/50091502100/job/154438608249) · [Original PNGs, video and result.json](https://github.com/Stonewizzard/mod/actions/runs/50091502100/artifacts/17135075795)

**Try it.** Drill straight down through the bright center and clear either shoulder. For a one-block nest, stand centered three blocks west or east of it on a level, solid lane with your feet level with the nest base. Run `/summon examplemod:cindercoil ~ ~ ~` and step to one side. Use crimson fungus on the gold lip facing the animal. Hold that stack through the squeeze. Switch slots to interrupt for free, then offer again. A successful Survival release costs one fungus. The adult rests for 20 seconds. Like the Sapwing, this adult is summonable. Natural acquisition and heat-based recharging remain outside this interaction test.

**Server review.** The adult owns the slide and releases it on removal. Both west main hand and east offhand tests used registered adults, including removal before movement, interruption without rest, fresh contact, single payment and return to the retry point. The reviewer caught a synthetic clock rewind and a camera race. The test advances the slide clock monotonically and the driver waits for each native click to start movement before switching views. The [first suite](https://github.com/Stonewizzard/mod/actions/runs/50088664376/job/154428772314) failed only in anvil_canopy. [All 78 passed on rerun](https://github.com/Stonewizzard/mod/actions/runs/50088664376/job/154430747978) without changes there, then passed again with the new prompt.

**Window review.** [Earlier refusal views](brood/offers/selection.jpg) · [First live run](https://github.com/Stonewizzard/mod/actions/runs/50088664369/job/154428822759) · [First archive](https://github.com/Stonewizzard/mod/actions/runs/50088664369/artifacts/17133327746) · [Before the cue fix](brood/live/hold.jpg). The judge spotted a stale hold instruction after switching slots. Row two now asks for a new offer while the hand is empty, then restores the hold instruction after the next click. The judge checked both live montages and the earlier refusal views. The hook and squeeze look similar at this reduced size. The full PNGs and JSON remain in the archives and were not separately extracted.

The final run logged CINDERCOIL_PASS and REGIONAL_NATIVE_PASS. The west Survival cursor targeted cell 2224. Two fungi and 64 cuts remained through contact 43. The next tick left one fungus and exactly 1,406 cut cells at condition 100. The adult returned to x −2.5 relative to the study center. Intermediate client positions lag the server during interpolation. Both no-helper refusals passed. West and east Creative releases matched their respective 1,406 and 1,408 cell masks.

Read across each row for setup and cursor, interruption and retry, hook and squeeze, last unpaid contact and vent, then uncurl and return.

![Live Brood invitation, free retry, contact, payment and return](brood/live/retry.jpg)

**Next** — Review Starfall and its Orbit ray before implementation. Keep the named sequences and random Layered entry tool-completable. No human playtest ran. Check whether a first-time player finds the notch, chooses a side and understands the retry cue without coaching.

## Starfall first approach and baseline · draft #136

**In progress.** The [first approach](https://github.com/Stonewizzard/mod/commit/e9ba1003bd5b0ffc8f905ec9f9efcfaae11fdc2f) is north for (8,4), west for (4,11) and east for (11,11). Both orders of the other two stars remain legal. The six orders converge on the same cuts. Save the choice only while sealed and check it against the struck star on reload. Independent review caught a legacy ambiguity. Recover a lone strike, leave an unordered old pair or triple unselected and clear the choice on release.

**Review and tests.** The design judge recommends using spent stars for redirection and a separate center target for confirmation to avoid accidental releases. The regional GameTest packs after each strike in all six orders across three poses and checks legacy saves. The [client dispatcher](https://github.com/Stonewizzard/mod/commit/270dd1e3e05b6f9ef419844895425aa570a41534) now recognizes all three cursor views. [All 78 required GameTests passed](https://github.com/Stonewizzard/mod/actions/runs/50100200082/job/154469628925) at [ebdae50](https://github.com/Stonewizzard/mod/commit/ebdae50750ca8f6bbe54624af6b6594be97822b1).

**Automated baseline passed.** [Minecraft window](https://github.com/Stonewizzard/mod/actions/runs/50100200096/job/154469729649) · [Full PNGs and JSON](https://github.com/Stonewizzard/mod/actions/runs/50100200096/artifacts/17140040571). STARFALL_PREPARED logged hits 1272, 3060 and 3067. Each preview matched the exact removal, with 43, 31 and 31 cells respectively. North persisted through all three hits at condition 100. REGIONAL_NATIVE_PASS confirmed 105 cuts. This Creative route stops before release. No human playtest.

**Visual verdict.** The design judge inspected all eight frames below. Gold contrasts with violet but the upper two stars touch. The cursor reaches all three centers. After each strike the roof hides the choice. With the hint gone, the prepared roof looks blank. Keep the spent sockets visible and mark the arrival edge and confirmation pad. Starfall stays unchecked.

![Opening, three cursor and after pairs, and the prepared roof](starfall/baseline.jpg)

**Next** — Compare the unchanged baseline against the curved route preview. Give old prepared studies a choice. Test on-path, off-path and late obstructions, free redirects, packing and one release before developing the Orbit ray separately.

## Starfall flight clearance and redirection · draft #136

**Server prototype passed.** The [arrival arc](https://github.com/Stonewizzard/mod/commit/739d05df9d072ad25bafc79829e8e5700c30b1f1) bows one block clockwise before hovering half a block above the roof center. Check 32 short segments with a provisional 0.75 × 0.4 block body. Each segment uses a conservative bounding box. Recheck when confirming an approach and during the eventual flight. Revisit narrow gaps once the Orbit ray has real dimensions.

[All 78 required GameTests passed](https://github.com/Stonewizzard/mod/actions/runs/50112572328/job/154513298993) at [2eb8674](https://github.com/Stonewizzard/mod/commit/2eb8674ee1dc09f4ffded308ee3c79a1b8338519). North, west and east were clear at spans 1–3. Stone in the bend blocked north while west stayed clear. Removing it restored north. A clipped lower edge and blocked hover failed clearance. Stone in an unused corner passed. Independent review caught a west entry outside the fixture. Moving only the largest east test west kept all nine approaches inside. The reviewer verified the corrected bounds and edge contact.

Prepared studies can now change their saved side through the volume API. All six strike orders survived redirection and packing with identical cuts, condition and release masks. Ambiguous prepared saves accepted each side. Invalid, early, repeated and post-release choices had no effect.

**Client regression only.** [Minecraft window](https://github.com/Stonewizzard/mod/actions/runs/50112572378/job/154513205286) · [Fresh PNGs and JSON](https://github.com/Stonewizzard/mod/actions/runs/50112572378/artifacts/17145285597) · [Earlier cursor views](starfall/baseline.jpg). STARFALL_PREPARED confirmed north through 1272, 3060 and 3067 with 43, 31 and 31 cuts. REGIONAL_NATIVE_PASS reported 105. The design judge compared all eight frames. The same three gold centers appeared under the crosshair, lower then upper right then upper left. Only debris and label timing visibly varied. The upper stars still touch and the prepared roof still goes blank. The run ends before release. No human playtest ran.

**Next** — Keep Starfall unchecked. Show the spent sockets, selected edge, curved approach and distinct center confirmation target. Connect the redirect and clearance checks to the controls. Compare cursor views before and after a free redirect, including an old prepared save, a late obstruction and a single successful release. Develop the Orbit ray separately.

## Starfall confirmation and stale invitations · draft #136

**Server prototype passed.** [All 78 required GameTests](https://github.com/Stonewizzard/mod/actions/runs/50124321912/job/154554657059) passed at [9731681](https://github.com/Stonewizzard/mod/commit/97316816fc80bc9c9597bf48c333f606e4433563). The regional fixture tries incomplete stars and an old prepared study without a side. Stone added after preview stops north. A free west redirect releases the same roof once at unchanged condition. Independent review caught a stale invitation after switching north → west → north. Confirmation now compares the invited study with the current one by identity. With the stone removed, only a fresh invitation succeeds on that same north approach. The reviewer verified the fix.

**Client regression only.** [Minecraft window](https://github.com/Stonewizzard/mod/actions/runs/50124321849/job/154554631192) · [Fresh capture archive](https://github.com/Stonewizzard/mod/actions/runs/50124321849/artifacts/17149886791) · [Reviewed baseline](starfall/baseline.jpg). STARFALL_PREPARED kept north at 1272, 3060 and 3067 with 43, 31 and 31 cuts. REGIONAL_NATIVE_PASS confirmed 105 cuts. The route ends before confirmation. The judge rechecked eight baseline views. The upper stars touch and the last strike leaves a blank roof once the hint fades. Fresh frames await inspection because this session could not extract the ZIP. No human playtest ran.

**Next** — Keep Starfall unchecked. Connect the prepared sockets, chosen edge, flight preview and center pad to the controls. Pass the live study and retained invitation into confirmation and apply the returned volume only if changed. Capture a legacy choice, blocked bend, free redirect and one release with before, cursor and after views. Keep the live Orbit ray separate.


## Starfall starting sides · draft #136

**Preparation passed for all three starts. Visible route selection remains open.** [28f0a6f](https://github.com/Stonewizzard/mod/commit/28f0a6fa572dc3063d5295bb8bfb60b236fb8f35) passed [78 required GameTests](https://github.com/Stonewizzard/mod/actions/runs/50138197418/job/154603484601) and the [regional Minecraft client route](https://github.com/Stonewizzard/mod/actions/runs/50138197458/job/154603510610). The three Creative runs rotate north → west → east, starting on a fresh shell each time. Each retained its first side through 105 cuts at 100 condition. The reviewer pointed out that identical totals could hide a cell moving between stars. The test now checks each preview against actual removal, compares each star's cells across runs and requires 43 at 1272, 31 at 3060 and 31 at 3067.

[North first](starfall/north-first.jpg) · [West first](starfall/west-first.jpg) · [East first](starfall/east-first.jpg) · [Full captures and JSON](https://github.com/Stonewizzard/mod/actions/runs/50138197458/artifacts/17154049805)

The design judge reviewed all 24 frames from the client log. Read each sheet across rows from intact roof through three cursor and result pairs to the prepared roof. The upper stars touch, yet striking either first leaves the other intact. All nine strikes center correctly. Once the hint fades the three roofs look alike. The judge also recovered and inspected the previous eight north-first frames from job 154554631192. No human playtest ran.

**Next** — Keep Starfall unchecked. Show spent sockets, the chosen edge and curved approach, with a distinct center pad. Wire redirect and confirmation to the live study and retained invitation. Repeat these views plus legacy selection, a blocked bend, free redirect and one release. The live Orbit ray remains separate.

## Starfall prepared roof · draft #136

**Visual markers passed. Starfall remains open.** [ee05d1a](https://github.com/Stonewizzard/mod/commit/ee05d1a2c213efe1b41c5d2064505aa2aa6b2183) passed [78 required GameTests](https://github.com/Stonewizzard/mod/actions/runs/50148934557/job/154641186821) and the [regional Minecraft route](https://github.com/Stonewizzard/mod/actions/runs/50148934576/job/154641031288). The independent reviewer found no new defect. The tests sample socket centers, outlines, rim and pad across all six orders, packed redirects and an ambiguous old save. They do not check every pixel.

![Prepared roofs from left to right, north, west and east](starfall/roof-comparison.jpg)

| First strike | Previous roof and cursors | New roof and cursors |
| --- | --- | --- |
| North | [Before](starfall/north-first.jpg) | [After](starfall/roof-north.jpg) |
| West | [Before](starfall/west-first.jpg) | [After](starfall/roof-west.jpg) |
| East | [Before](starfall/east-first.jpg) | [After](starfall/roof-east.jpg) |

The design judge inspected all 24 new frames and three crops from the client log. After the third strike the filled mint socket matches the rim chevron at the bottom for north, right for west and left for east in this camera. The hollow lilac sockets remain separate and the gold center stays distinct after the hint fades. Each STARFALL_PREPARED trace retained its first side through 43 cells at 1272 and 31 each at 3060 and 3067. REGIONAL_NATIVE_PASS confirmed 105 cuts. [Original captures and JSON](https://github.com/Stonewizzard/mod/actions/runs/50148934576/artifacts/17160871961) remain archived. This session could inspect the log sheets only. No human playtest ran.

**Next** — Draw the curved approach from StarfallArc and connect the sockets and pad to free redirect and confirmation. Creative still releases anywhere and Survival lacks those controls. Check the live study against the retained invitation and apply only a changed result. Capture an ambiguous save, a blocked bend, redirect and one release with cursor views. Keep the live Orbit ray separate.

## Starfall placed invitations · draft #136

**Server transaction passed. Starfall remains open.** The earlier forge failure [passed on retry](https://github.com/Stonewizzard/mod/actions/runs/50151730406/job/154684021402) without workshop changes. [1d6f4f0](https://github.com/Stonewizzard/mod/commit/1d6f4f0fd602d905b196b1b083c39c93b2489e20) passed [all 78 GameTests](https://github.com/Stonewizzard/mod/actions/runs/50161621314/job/154685861402) and the [regional Minecraft client](https://github.com/Stonewizzard/mod/actions/runs/50161621352/job/154685838727).

The invitation retains the placed owner and its study. A changed result updates the block only while that owner and footprint are live. On each tip pose the GameTest selected north on an ambiguous save, rejected an old invitation after switching away and back, and rejected the removed owner after replacement. Stone at the north bend stopped confirmation. Redirecting west cost no strokes and preserved the packed find. Only one of two invitations released the roof. Independent review found no substantive defect. The placed test still needs a damaged study and a missing section on a larger footprint.

[North first](starfall/placed-north.jpg) · [West first](starfall/placed-west.jpg) · [East first](starfall/placed-east.jpg) · [Original captures and JSON](https://github.com/Stonewizzard/mod/actions/runs/50161621352/artifacts/17166776159)

The design judge reviewed 24 reduced frames and three roof crops against the previous run. All nine cursors centered on their stars. The client checked exact cut sets and 100 condition again after the prepared view. All three STARFALL_PREPARED traces retained the starting side through 43 cells at 1272 and 31 each at 3060 and 3067. REGIONAL_NATIVE_PASS confirmed 105 cuts. A fragment partly covered the east chevron but the filled socket remained clear. This route ends at preparation. No human playtest ran.

**Next** — Draw the curved trail and StarfallArc preview. Connect the socket and center pad controls to StarfallInvitation, preserving reach and permission checks. Creative still has the unrestricted shortcut and Survival lacks the controls. Capture the legacy choice, late obstruction, free redirect and single release with cursor and before/after views. Keep live Orbit ray work separate.

## Starfall damaged studies and missing corners · draft #136

**Server checks passed. Starfall remains open.** [09c3d2f](https://github.com/Stonewizzard/mod/commit/09c3d2f4e2a1cbd61b7cb44a8eba19ab88bb736b) passed [all 78 required GameTests](https://github.com/Stonewizzard/mod/actions/runs/50172624522/job/154724526393). No player controls or gameplay rules changed.

The regional test now places each tip pose on two- and three-block footprints with condition 88 and seven strokes. The far upper corner starts empty because mining a part would destroy the owner. Even with a clear north arc, the incomplete study refused confirmation and westward redirection. Both refusals kept the same live study and packed item. Adding just that corner enabled a free redirect and one release. The test checks condition, wear and the sealed find. Independent review prompted separate checks for the packed size and a distinct release result.

**Minecraft preparation regression** · [North](starfall/preparation-north.jpg) · [West](starfall/preparation-west.jpg) · [East](starfall/preparation-east.jpg) · [Client log](https://github.com/Stonewizzard/mod/actions/runs/50172624493/job/154724487635) · [Original captures](https://github.com/Stonewizzard/mod/actions/runs/50172624493/artifacts/17170893745)

The design judge compared 24 reduced frames and three roof crops with the previous sheets. All nine cursors centered on their stars. The filled socket, matching rim and gold pad stayed clear after the hint faded. Debris partly hid an unselected socket on north and west. All three STARFALL_PREPARED traces kept the first side through 43 + 31 + 31 cuts. REGIONAL_NATIVE_PASS confirmed 105. The client ended at preparation. Damaged and incomplete studies, redirect and release have server coverage only. No human playtest ran.

**Next** — Show the curved trail and flight preview. Connect the sockets and center pad to the placed invitation with reach and permission checks. Capture legacy selection, late obstruction, free redirect and single release with before, cursor and after views. Keep the live Orbit ray separate.

## Starfall constellation trails · draft #136

**Preparation passed. Starfall remains open.** [ac91900](https://github.com/Stonewizzard/mod/commit/ac91900d9f4e12af2ad492e85e538c3ed10f89d8) lights two curves from the first socket. Either remaining star can go next. A completed branch turns mint and the other stays pale lilac. Both clear when the prepared roof appears. The change affects roof colors only.

| First strike | Before | After, including cursors |
| --- | --- | --- |
| North | [Old](starfall/preparation-north.jpg) | [New](starfall/trail-north.jpg) |
| West | [Old](starfall/preparation-west.jpg) | [New](starfall/trail-west.jpg) |
| East | [Old](starfall/preparation-east.jpg) | [New](starfall/trail-east.jpg) |

The design judge compared 24 reduced Minecraft frames with the old sheets and inspected three roof crops. All nine cursors centered on gold. The short lilac curves look nearly white at this scale. Debris briefly crossed the east target and north socket. The settled views show the selected socket and rim, two hollow sockets and a distinct gold pad. The [client traces](https://github.com/Stonewizzard/mod/actions/runs/50183176504/job/154761139782) kept each starting side through 43 + 31 + 31 cuts. REGIONAL_NATIVE_PASS recorded 105. The [original PNGs and JSON](https://github.com/Stonewizzard/mod/actions/runs/50183176504/artifacts/17176049535) remain archived. Review used the log previews.

The regional GameTest samples all three branches after packing each strike in all six orders, plus untouched and ambiguous studies. Independent review found no blocking issue. [All 78 GameTests passed](https://github.com/Stonewizzard/mod/actions/runs/50183176346/job/154762687025) after retrying the unrelated pickaxe_fittings failure on the same revision. No human playtest ran.

**Next** — Preview the actual StarfallArc above the prepared roof. Connect the sockets and center pad to placed invitations with reach and permission checks. Capture legacy selection, late obstruction, free redirect and single release. Keep live Orbit ray work separate.

## Starfall flight preview · draft #136

**Preview passed. Starfall remains open.** At [ae4caff](https://github.com/Stonewizzard/mod/commit/ae4caffdc3b0bda0e77be40d054a7cd82646bbff) the last hammer strike reveals a gold entry marker and a dotted path following the server’s StarfallArc. The static markers show the intended route. They do not signal clearance or animate travel.

[Before and after the third strike](starfall/flight-approaches.jpg) · [Prepared roofs](starfall/flight-roofs.jpg) · [North cursors](starfall/flight-north.jpg) · [West cursors](starfall/flight-west.jpg) · [East cursors](starfall/flight-east.jpg)

[78 GameTests](https://github.com/Stonewizzard/mod/actions/runs/50191238096/job/154788856662) · [Regional Minecraft client](https://github.com/Stonewizzard/mod/actions/runs/50191238080/job/154788835224) · [Original PNGs and JSON](https://github.com/Stonewizzard/mod/actions/runs/50191238080/artifacts/17180900723)

The design judge reviewed the reduced Minecraft log sheets. Across 24 preparation frames, all nine cursors centered on gold stars. Each wide pair shows the path appearing only after the last strike. The north curve crosses neighboring blocks in perspective. A lilac marker grazes the east socket from above. The mint selection, rim and gold pad remain readable on all three roofs. The three STARFALL_PREPARED traces retained their starting side through 43 + 31 + 31 cuts at 100 condition. REGIONAL_NATIVE_PASS recorded 105 for Starfall.

Independent code review found no blocking issue. The GameTest checks preview eligibility, all three directions at spans one through three, free redirect and disappearance on release. Client evidence covers preparation on one block only. No human playtest ran.

**Next** — Connect the sockets and gold pad to placed invitations with reach and permission checks. Explain a blocked approach and how to choose another socket. Capture a legacy choice, late obstruction, free redirect and single release with before, cursor and after views. Keep the live Orbit ray separate.

## Starfall player controls · draft #136

**Puzzle controls passed. Keep Starfall open for the live Orbit ray.** [2cb9aaa](https://github.com/Stonewizzard/mod/commit/2cb9aaa20aae46cdb052596b9642fce2fce6b584) lets players redirect with empty hands on a spent socket. Only the gold center simulates release in Creative. Survival can change the approach and still needs the helper.

[Ten Minecraft frames in order](starfall/controls.jpg) · [Blocked pad](starfall/blocked.png) · [West redirect](starfall/redirected.png) · [Open roof](starfall/released.png) · [Original captures and JSON](https://github.com/Stonewizzard/mod/actions/runs/50201425349/artifacts/17185556387)

The [regional Minecraft client](https://github.com/Stonewizzard/mod/actions/runs/50201425349/job/154823551743) reached REGIONAL_NATIVE_PASS. All three starts retained their side through 105 cuts. On a simulated old one-block save, the player chose north at 1224. Stone placed at the bend after selection blocked confirmation at 2248. Changing to west at 3012 preserved exactly 105 cuts and 100 condition. With the stone still in place, the center opened the roof. The release and repeat observations matched the same 1,617 cells at full condition.

The design judge inspected ten original PNGs and the preparation comparisons. The selected socket, rim and dots move together. Bright dots slightly reduce contrast behind the routine hint. The blocked warning and targets remain clear. The opening hint now explains the first strike. Independent review caught a test where stone could hide a broken Survival or wrong-target check. Both denials now run with the approach verified clear before placing stone. [All 78 GameTests passed](https://github.com/Stonewizzard/mod/actions/runs/50201425239/job/154826128291) after retrying the unrelated forge_rune_integration failure. The temporary full PNG log export was removed. No human playtest ran.

**Next** — Give the live Orbit ray a retained invitation and follow the previewed arc. Test obstruction during flight, redirection, competing helpers, physical contact and single delivery on all three spans. Keep the Creative shortcut separate from evidence for the animal.

## Starfall final approach · draft #136

**Server controller passed with stand-ins.** [Flight and tests](https://github.com/Stonewizzard/mod/commit/f18948bc544373407e48bbdb8c45d441be51773a) · [78 GameTests passed, including regional_environment](https://github.com/Stonewizzard/mod/actions/runs/50209496502/job/154850301095). Two bats follow the 32 preview segments on a simulated clock and descend to the exposed pad. Only the first delivers. The tests cover north and east at span one, west at spans two and three, a new obstruction, redirect away and back, displacement, duplicate calls and preservation of the packed find and wear. Skipped ticks cancel in code but lack a dedicated test.

The design judge caught the gap below the hover point. Landing now accounts for the study height and span and checks physical support. Independent review led to two moving competitors, an east start and a preflight wear baseline. The reviewer found no remaining blocker.

[Creative client regression](https://github.com/Stonewizzard/mod/actions/runs/50209496608/job/154850246603) reached REGIONAL_NATIVE_PASS with three starts, north 1224, blocked center 2248, west 3012 and center 2248 for 1,617 cuts. [Run captures and JSON](https://github.com/Stonewizzard/mod/actions/runs/50209496608/artifacts/17189190623). The judge separately rechecked the [earlier before and after frames](starfall/controls.jpg), [blocked cursor](starfall/blocked.png), [redirect](starfall/redirected.png) and [release](starfall/released.png). The marker, rim and dots change together. Only part of the arc is visible.

**Next** — Keep Starfall open. Connect the registered Orbit ray to entry, server ticks, interruption and departure. Verify live competition, blocked descent and single delivery with the actual body. Capture the full path, pad contact and departure in Survival. No live ray or human playtest is claimed.
