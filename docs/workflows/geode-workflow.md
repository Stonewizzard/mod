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
