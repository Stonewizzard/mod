# Excavation redesign work log

[Draft PR #130](https://github.com/Stonewizzard/mod/pull/130) builds on the [64-geode inventory](https://github.com/Stonewizzard/mod/pull/128). Work on the `codex/geode-workflow` branch. Keep workshops, the vault reward and the random Layered entry separate. Leave PRs for the player's explicit merge request.

## Original geodes

Use [the original review and its twelve acceptance tests](https://github.com/Stonewizzard/mod/blob/ff5acf3fce807b62aa7500636a0f8d04b49d6197/docs/workflows/original-geode-review.md#changes-to-try-in-order). The other 19 are regression controls. Check each box after the rule works, independent review findings are resolved, and the automated evidence is linked. Record any remaining human playtest separately.

- [ ] Fulgurite — stop a discharge at a severed fork.
- [ ] Dripstone — show how to reach each neck from ground level.
- [ ] Brood — distinguish the drill target and give the player a choice of airways.
- [ ] Faulted — reward a precise seam strike without removing the slower route.
- [ ] Riverbed — make flow direction change the best first move.
- [ ] Cinder — let a vent cool the opposite rim.
- [ ] Mycelial — follow connected runners and offer a fallback at a severed stump.
- [ ] Starfall — let the player choose and redirect the arrival path.
- [ ] Amber — prepare two visible threads and test a Sapwing pulling the crown.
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
- [ ] Saltmarsh
- [ ] Evaporite
- [ ] Rime
- [ ] Snowfield
- [ ] Permafrost
- [ ] Rosin
- [ ] Sundew
- [ ] Kiln
- [ ] Thunderhead
- [ ] Aftershock
- [ ] Moonstone
- [ ] Aurora
- [ ] Truffle
- [ ] Lichen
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

[Before captures](https://github.com/Stonewizzard/mod/actions/runs/49716310219/artifacts/16962655564) · [After captures](https://github.com/Stonewizzard/mod/actions/runs/49716955224/artifacts/16962651133). Pending visual inspection of regional-fulgurite-aim.png and regional-fulgurite-open.png and comparison of the two result files. This run could read job logs but had no shell for extracting the archives.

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
