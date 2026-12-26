# Ancient Discoveries · development handoff

## Pick up here

**The workshop review is complete. All 54 decisions are recorded.** [PR #199](https://github.com/Stonewizzard/mod/pull/199) merged Workshop Preview 6.2.1 into `main` at [`476456d`](https://github.com/Stonewizzard/mod/commit/476456dc85880033887b390222a6ec15bfeafd3a) on December 26, 2026 UTC. The next priority is separating the three stations. Keep the earlier review closed.

Read [AGENTS.md](AGENTS.md), the [decision log](docs/review/workshop/README.md) and [item 54’s scope table](docs/review/workshop/README.md#scope-and-merge-readiness) on `codex/workshop-review-handoff` ([#198](https://github.com/Stonewizzard/mod/pull/198)). That branch holds documentation and review media. **Create a fresh gameplay branch from the latest `main`** after checking for changes since `476456d`. The [61-PR map](docs/review/workshop/branches.md) is historical. The seven stacked drafts already contributed their combined snapshot through #199. Leave them and the separate experiments open.

### Next change · Separate the stations

| Station | Approved role | Current state and next work |
| --- | --- | --- |
| Cinderstamp Forge | Upgrades only | Still offers all three operations. Keep the bridge seating, two Heavy Core knocks, chime and upgrade behavior. Retire each other option when its replacement is usable. |
| Creaking Heart Bell B | Annulment only | The temporary placement block requires Creative. A placed Bell works in Survival. Check how a Survival player will access it before retiring forge annulment. Keep the Witness Stone confirmation personal and allow shared collection once the Bell settles. |
| Grafting Engine | Extraction only | [#162](https://github.com/Stonewizzard/mod/pull/162) displays a real forge transaction through a test renderer. The Engine still needs a playable station. Use the hinged arm, rune-following magnifier, approved bridge and tip positions and both handles crosswise on the rails. |

**Suggested first change.** Trace the current forge transaction and Bell access on `main`. Then make one donor-to-recipient extraction work through the Engine, with the player choosing the roll. Show this first in game before moving on. Preserve existing costs, eligibility, saved jobs and inventory behavior. If Survival access needs a new recipe or progression choice, flag it for the player.

- In [WorkshopTreatments.java](https://github.com/Stonewizzard/mod/blob/476456dc85880033887b390222a6ec15bfeafd3a/src/main/java/com/example/examplemod/WorkshopTreatments.java), `options` currently groups `BELL` and `TRANSFER`. For the forge, codes 0–7 select upgrades, 8–15 extraction and 16 annulment. Keep saved codes stable. Follow `WorkshopProcess.use`, `WorkshopControls`, `WorkshopBlockEntity` and `WorkshopBuilderItem.Bell`. Append new saved layout IDs. Preserve existing frames and in-progress work.
- The [#162 study source](https://github.com/Stonewizzard/mod/tree/e4529f3698a210a6bc86b10f59eebe2734939fcb/tools/client_qa/grafting) and [driver](https://github.com/Stonewizzard/mod/blob/e4529f3698a210a6bc86b10f59eebe2734939fcb/tools/client_qa/grafting_cycle.py) show the chosen motion. See [items 08–12](docs/review/workshop/README.md#grafting-engine-and-extraction) and 14–15. Reuse the real transaction logic and keep test instrumentation out of gameplay.
- Verify one selected modifier transfers, other target rolls survive, the donor is spent once and the result can be claimed once. Test interruption, reload, full inventory and repeated use. Check control reach, grip, contact, visibility and return to idle from player height and a second angle. Run regression checks for upgrades and the Bell before removing the corresponding forge controls.

### Follow-up decisions

- **Approved, still to implement.** Prop the Bell bridge and tip and start the rune at the item (05–06). Restore Spindle’s angled pickup A while keeping the wrap (19–20). Add Bluefall’s softer splash and the Archive taps for both actions (33, 36). Apply the smaller Far Kingdoms lift B to both parts and recheck it after the effects change (43).
- **Rework later.** The End transfer was rejected. Keep the lilac indicator fix (42). Revisit Nether lava (41), forge melting and pouring (13, 18), Bluefall water (32, 37), Wyrm pouring and quenching (44–47), selection and text (10, 34, 48), repeat repair timing (25) and Willow visibility in game (39). Preserve the accepted mechanics and timing fixes.
- **Separate scope.** Leave the geode workflow, First Scream, sculk pyramid and historical reviews alone. No unattended jobs. Preserve unrequested designs, textures, controls, costs and timing. Follow [AGENTS.md](AGENTS.md) for any texture work, including review.

### Verification and review

The merged Git tree and JAR match [#194](https://github.com/Stonewizzard/mod/pull/194) at `e0440ec`. The [main build](https://github.com/Stonewizzard/mod/actions/runs/51894092473) passed all 78 server tests, asset checks and client rendering. [#199’s Minecraft run](https://github.com/Stonewizzard/mod/actions/runs/51892705658) passed nine layouts, the gallery and yard. The branch-specific two-client Spindle job was skipped. The earlier 14-route run was on 6.2. Check which client routes a new branch actually runs. Use Minecraft 26.3, NeoForge 26.3.0.77, JDK 25 and a disposable world.

Show one meaningful change at a time with **actual Minecraft screenshots**, stacked in one compact JPEG for the player’s phone. For motion, select frames from real footage. Give a candid assessment and label test fixtures or limitations. Wait for feedback and log each decision. Routine fixes may be grouped. Use PRs. The merge authorization applied only to #199. **No further merges, closures or rebases without explicit permission.**

## Copy into a new chat

[Open the short handoff prompt](docs/review/workshop/NEXT_CHAT.txt)

---

<details>
<summary>Historical notes from before the 54-item review. Use the current instructions above for new work.</summary>

## Previous starting point before the animation pass

The [earlier combined gameplay build](https://github.com/Stonewizzard/mod/actions/runs/49896095499) at [`5b6f1e4`](https://github.com/Stonewizzard/mod/commit/5b6f1e4088f664e412a69b967371d7c6dc96d8c8) included [geode work through #130](https://github.com/Stonewizzard/mod/pull/130), the [render distance fix](https://github.com/Stonewizzard/mod/pull/134) and [Moonfall’s final lighting and crescent](https://github.com/Stonewizzard/mod/pull/135).

Read [AGENTS.md](AGENTS.md) first. Work through GitHub PRs and wait for an explicit merge request for each batch. Keep #101, #109 and #120 as historical review snapshots. Preserve unmarked parts, controls, costs and timing. Give candid feedback when a motion would hide the item, miss the point of contact or put a control out of reach. Earlier annotations used red for removal, blue for rework and green for loading. Follow each new caption first. Use **GPT‑6.3 Astra with Ultra reasoning** for any agent creating, editing, reviewing or troubleshooting textures.

### Historical animation requests addressed during the review

**09B · Spindle Hollow** is the clearest place to start if the player gives no other priority. Watch the [current repair](docs/visuals/workshop-details/9B.mp4?raw=1) and check the [cocoon control](docs/visuals/workshop-details/spindle-hud.webp). The spider should pick up the actual tool with its arms, work on it and set it back on the bed. Check the grip from the front and side with a drill, brush and hammer. The tool should stay visible and touch the arms throughout the lift.

- In [WorkshopRenderer](src/main/java/com/example/examplemod/client/WorkshopRenderer.java), `Motion.sample` interpolates the server phase. The current repair tool uses the shared `s.target` display at (0, 17, 0). Move that single item together with the arms. [SpiderWorkshops](src/main/java/com/example/examplemod/SpiderWorkshops.java) rounds progress to 24 ticks. Share the pose with the item and check the swept shapes in [WorkshopBounds](src/main/java/com/example/examplemod/WorkshopBounds.java).
- Limit this pass to `ARRAY`, layout 11 (`SPINDLE`), design 1, `hollow(false)`. Keep the floor clear. Legacy layout 7 uses `hollow(true)`.
- [WorkshopArray.mend](src/main/java/com/example/examplemod/WorkshopArray.java) repairs and debits once at activation. Each linked XP point restores up to four durability, up to 16 per use. The following 24 ticks provide feedback and prevent a second activation. Keep that transaction intact through interruptions and repeated clicks.

**02C · Moonfall** needs a motion review. The exact change is still open. Compare the [earlier distillation clip](docs/visuals/workshop-optics/moonfall.mp4?raw=1) with the current [front](docs/visuals/moonfall-lights/front.webp), [rear](docs/visuals/moonfall-lights/back.webp), [three charges](docs/visuals/moonfall-lights/three.webp), [full arc](docs/visuals/moonfall-lights/charged.webp) and [night view](docs/visuals/moonfall-lights/night.webp). The clip predates the new lights. The [latest Minecraft run](https://github.com/Stonewizzard/mod/actions/runs/49891500073) records `captures/workshop-live-moonfall.mp4` in the full visual QA artifact while available.

- For `STILL`, layout 1, design 2, follow `WorkshopRenderer.submit` into [IronPressRenderer](src/main/java/com/example/examplemod/client/IronPressRenderer.java). The donor rises from 30 to 42 and shrinks away between 13% and 27% of distillation. Trace `moon()` from the telescope through the pendant to the sockets, then `pour()` down to the pool during infusion. [IronPressModel](src/main/java/com/example/examplemod/IronPressModel.java) shares the moving pose with the bounds.
- [WorkshopProcess](src/main/java/com/example/examplemod/WorkshopProcess.java) commits distillation after 80 ticks and infusion after 60. Check both directions, including the last tick, the lit count and the item left in the pool. The client test uses three measures to upgrade A to S.

### Current Builder designs

Search **Workshop Builder** in Creative. It starts on the Foundry. Sneak-use once for Moonfall or eight times for Spindle Hollow. Use in air to check the name and size. Click clear ground at the middle of the front edge. The [optional yard pack](docs/playtest/README.md) places all nine designs. Keep saved frame indices in `WorkshopPattern.ALL` append-only and older layouts playable. See [controls](docs/workflows/workshop-controls.md), [arrays](docs/workflows/workshop-arrays.md) and the [Minecraft gallery](docs/workflows/workshop-details.md).

| Selected workshop | What to preserve |
| --- | --- |
| 01A Alloy Foundry · Basalt Wyrm | [Floor loading and both hoist chains](docs/visuals/workshop-details/foundry.mp4?raw=1). Keep the rear chain clear of the stream, the gap beside the cup and the lower crank. |
| 02C Scaling Still · Moonfall | White crescent with amethyst edging, twelve glowing sockets, restrained Ancient Crystal inlays, angled telescope and open donor tray. Keep the rear ivory and free of backing and stars. The three phases sit on the pool. |
| 03A Restoration Bath · Bluefall Weir | Water runs toward the bowl. Stepped ice stays still. The waterfall and spray let the cursor through. Tap the copper button on the right to preview, then sneak-use to confirm. |
| 04B Unveiling Table · Cartographer’s Archive | Lit candle, both maps and [brass reading glass with jade grip](docs/visuals/workshop-optics/overhead.webp). Select with the lens, preview and confirm with the red stamp. |
| 05A Transfer Forge · Cinderstamp | Donor intake, outer selection studs and center key for confirmation. Red warns of annulment. |
| 06A Influence Altar · Far Kingdoms | Nether fortress, flowing lava and End city. Use the lower left button for Nether or lower right for End. Sneak-use the same button to confirm. |
| 07B Sculk Temple · First Scream | Separate review. Placement commits permanent corruption immediately and costs 100 XP points in Survival. The sensor previews the risk. |
| 08A Soul Willow · Lanternheart | Use the linked rod on the [gold-rimmed lantern](docs/workflows/workshop-fittings.md) to bank XP. |
| 09B Tool repair · Spindle Hollow | Walk straight up to the bed, place the tool, then use the linked rod on the right cocoon or its blue button. |

### Capture and test the motion

Show real Minecraft footage. Match the player’s camera for a before-and-after comparison, then show a short uninterrupted cycle at playing distance. Include a cursor view if a control moves. Inspect the clips for clipping, duplicated items and jumps between the last frame and idle. Check reach, collision and empty space in all four facings, obstruction recovery, save/reload and dismantling. Preserve the [distance fix](docs/workflows/workshop-optics.md#workshop-visibility) for the formed rune.

Use JDK 25 and the Linux dependencies and graphics settings in [client visual QA](.github/workflows/client-visual-qa.yml). Check the scope the job actually selected, particularly for renderer-only changes.

```sh
ANCIENT_GAME_TESTS=workshop ./gradlew runGameTestServer
CLIENT_QA_SCOPE=workshop_builder xvfb-run -a -s '-screen 0 1280x720x24 +extension GLX +render -noreset' bash tools/client_qa/run.sh
./gradlew runGameTestServer
```

- The [client driver](tools/client_qa/drive.py) routes `workshop_builder` through [placement](tools/client_qa/workshop_builder.py), the [live gallery and interactions](tools/client_qa/workshops.py) and the yard pack. Inspect `build/client-qa/captures/workshop-live-9B.mp4`. The gallery uses a seeded repair cycle. Check the linked rod and real bank debit separately.
- Use `CLIENT_QA_SCOPE=workshops` for the shorter Moonfall route. It records `workshop-live-moonfall.mp4`, captures infusion and checks the count at 0, 3 and 12, including a night view. Use `workshop_pack` for the yard distance check.
- [WorkshopArrayTests](src/main/java/com/example/examplemod/WorkshopArrayTests.java) checks the linked bank and repeated activation. [WorkshopProcessTests](src/main/java/com/example/examplemod/WorkshopProcessTests.java) covers distillation, capacity and infusion. [WorkshopTests](src/main/java/com/example/examplemod/WorkshopTests.java) exercises formation and persistence.

### Separate background work

The hourly geode workflow continues on `codex/geode-continuation` with a draft PR at the next substantive batch. [The work log](docs/workflows/geode-workflow.md) tracks remaining tests and reviews. At the #130 merge, 4 of 12 original fixes and 5 of 18 sequence follow-ups had passed review. The Sapwing test uses a stand-in. The creature is still in development. Keep this work out of animation PRs. The [Geodes tab](docs/workflows/layered-geodes.md) has 64 entries, including a distinct Layered sprite. Keep the separate vault reward in Testing.

The [Creative cleanup](docs/workflows/cleanup-review.md) moved eight stations, the vault Ancient Geode, Cold Vault Seal, Sculk Collection Collar, seven one-piece tool parts, Reconstruction Table, six Ancient Artifact rarities and 26 test stacks into [Testing](README.md#creative-testing). The Ascender and Scaling Randomizer remain in regular tabs. The vise and bench recipes, Sniffer and Cruncher drops and Archaeology Table remain active. This is a private development build. Flag any effect on the player’s test world before retiring features.

[Copy the next-chat prompt](#copy-into-a-new-chat)

## Earlier reviews

These dated notes describe the choices, branches and controls at each review. Use the current designs and instructions in [Pick up here](#pick-up-here) for new work.

### Workshop design review 4 · 15 December 2026

Continue on [draft #125](https://github.com/Stonewizzard/mod/pull/125). Wait for an explicit merge request. Use the letters in the [fourth gallery](docs/workflows/workshop-review-4.md). Check each revision in a real Minecraft window. Preserve unmarked features.

- **03** has three variations on Bluefall. **04** has three variations on the Scribe’s Archive. The player has yet to choose between the new designs. The frame, water sources, item height and controls stay the same.
- Keep **05A Cinderstamp**, **07B First Scream** with **07A**’s five lower terraces, stairway and serpent rails, and **09B Spindle Hollow** without rails. At the summit, placing a valid offering immediately spends 100 XP points in Survival and irreversibly corrupts it. The climb, sensor and 50-tick animation stay intact.
- **01A** keeps the floor cup. The player favors **02C** and **06A** pending playtesting. The three **08** Soul Willows are unchanged. The [Builder](docs/playtest/README.md) now offers 19 designs on [nine plans](docs/workflows/workshop-plans.md). Preserve the letters, including B for First Scream and Spindle Hollow.
- Keep WorkshopPattern.ALL append-only. Repair frame 11 leaves both spaces in front of the tool empty. Previous frame 7 B releases one Runestone and one clear Runeglass as ordinary blocks on reassembly. Keep the saved tool, other frame 7 designs and saved 05 and 07 alternatives playable. The [array plans](docs/workflows/workshop-arrays.md) and yard pack reflect the smaller footprint. Test that the player can walk up to the bed from level ground.

The earlier reviews below describe their original controls and options.

### Workshop design review 3 · 14 December 2026

Keep [draft #125](https://github.com/Stonewizzard/mod/pull/125) open until the player asks to merge. Use the letters in the [third gallery](docs/workflows/workshop-review-3.md). All images and clips come from the game. Preserve features the player has left alone. In particular, keep **01A** Basalt Wyrm with floor loading, **02C** Moonfall and **06A** Far Kingdoms. Moonfall is tentative until the player tests it.

- **03, 04, 05** explore new springs, revealing tools and working transfer forges. **08** stays close to Lanternheart, especially A. **09** builds on Spindle Hollow. Every repair design now uses the same frame. The Builder supports all 25 choices on nine [plans](docs/workflows/workshop-plans.md) including [two arrays](docs/workflows/workshop-arrays.md).
- **07** keeps the climb and lower terraces. The player wants the summit to look like a place people once worked tools, now overrun by sculk. A breaks a gilded anvil tablet, B opens shrieker ribs and C tears through a carved pick shrine. Preserve the first-person view of the item and the stair pulse.
- **Placement is final by explicit request.** On the summit a valid component costs 100 XP points in Survival and corrupts on first use. The sensor gives information only. No second input. The result is committed before the 50-tick motion so breaking or unloading the temple cannot undo the roll. Old unconfirmed items can still be collected. Retired chambers retain their preview. See [controls](docs/workflows/workshop-controls.md#sculk-temple).
- Preserve the saved frame indices in WorkshopPattern.ALL. The tall bath and shallow unveiling table append new frames. Prior components and controllers need their legacy render and shape paths. Check actual gameplay, texture flicker, tool visibility and hit surfaces in the Minecraft window. The new QA covers Moonfall infusion and each transfer forge, plus gallery cycles driven through the integrated server.

The earlier dated reviews below record their original controls and options.

### Workshop design review 2 · 14 December 2026

Keep [draft #125](https://github.com/Stonewizzard/mod/pull/125) open until the player requests a merge. Use the [second Minecraft gallery](docs/workflows/workshop-review-2.md) and its new letters. The [first gallery](docs/workflows/workshop-studies.md) records the earlier options. Preserve unmarked features. For the next batch, check what is visible at playing distance and what the crosshair actually hits. Show the player real client captures.

- **01A** is the only Foundry. Load through the cup at ground level. Keep the moving hoist, molten pour, quench and old costs. **02A** keeps the mill. B and C are Suncomb and Moonfall. **03** builds on the previous C with three ancient ice springs.
- **04, 05 and 09** were rejected as sets. The new workshops have separate mechanisms for the same operations. **06A** keeps the player's favored Nether fortress and End city. B and C explore a harbour and forest. Use the actual animated Minecraft fluid strips for small flows. Preserve the three real water sources in the bath.
- **07** keeps only the pyramid. All three temples share a 13 × 13 footprint, five terraces and a summit interaction. The server checks footing and elevation. Preview the irreversible change on the cyan sensor before confirming. The 50-tick ritual costs 100 XP in Survival. **08** keeps Soul Willow, the earlier 08B, in three forms. The near-original silhouette is now A. The three repair stations are **09A** The Bookbinder, **09B** Spindle Hollow and **09C** Dragon’s Breath.
- The [Workshop Builder](docs/playtest/README.md) cycles through nine families. Use in air to change the letter. Eleven [construction plans](docs/workflows/workshop-plans.md) cover 25 builds, including the [four resonance arrays](docs/workflows/workshop-arrays.md). A formed rune stays in the save and supplies the inventory and interaction. Its fitted model and outline follow the work surface. An incomplete frame shows its stone rune again. The two earlier Foundry and Still models remain in [f9fc42d](https://github.com/Stonewizzard/mod/tree/f9fc42dee01bb0cc546d39fbbdbf9a4fb7f9dd58/src/main/java/com/example/examplemod).
- Keep WorkshopPattern.ALL append-only for old frame indices. Transfer layout 1 and repair layouts 7 and 9 follow all earlier cells. Saved retired frames can resume if their controller is still in place. A new controller uses the current plans. Preserve the legacy render paths. Use WorkshopSurfaceTests for coplanar faces, WorkshopBounds for movement and outlines, server GameTests for all four directions and tools/client_qa/workshops.py for native controls and pictures.

No geode, recipe or balance changes. Older notes below describe prior builds.

### Combined in-game review · 14 December 2026

Use `main` for the combined playtest. The player requested the workshop and geode features together. [Workshop construction](docs/workflows/workshop-plans.md) · [Controls](docs/workflows/workshop-controls.md) · [25 regional geodes](docs/workflows/regional-geodes.md) · [Size controls](docs/workflows/large-geodes.md) · [Layer recipes](docs/workflows/layered-geodes.md). Keep #101, #109 and #120 as historical QA snapshots. Their disposable drivers are excluded.

- The guardian and iron press are alternate layouts of the Rune of Melting and Rune of Distillation. Sneak-use an unfinished rune to change its hints. The older layouts remain playable, including #110's carving on the original Still. Saved frame indices are append-only. [Foundry studies](docs/workflows/foundry-gallery.md) and [Still studies](docs/workflows/forge-bell.md) document the design history.
- In Creative, sneak-use a fresh geode in the air to cycle its size before placement. One block entity holds the reward and cuts. The [large layered playtest](https://github.com/Stonewizzard/mod/pull/120) supplied the variable-height picking grid. Preserve the original cut addresses and scale each vertical section by the actual row count. New Badlands caches can roll larger sizes. Regional and layered prototypes have no new Survival distribution.
- Use [focused test groups](docs/TESTING.md) during iteration. Run all groups for major integrations. Review reach and cost on the new frames and check whether extra layers justify their time before tuning progression.

**Guardian foundry · 14 December.** The player chose the carved face, central loading crucible, travelling hoist and dipping mould. [#115](https://github.com/Stonewizzard/mod/pull/115) adds a second Rune of Melting layout on #108 at `4e90416`. [Plan](docs/workflows/workshop-plans.md#guardian-layout) · [Operation](docs/workflows/workshop-controls.md#guardian-layout) · [Minecraft captures](docs/workflows/guardian-casting.md). Keep the original layout, saved piece numbers and alloy costs. This uses the existing hot and cold valves. The left chain starts the trip to the guardian. The right chain controls pouring and dipping. The finished connector can be collected at the mould. The player selected the upright glass and timber frame for the Still.

**Dynamic geode trial · 14 December.** [#118](https://github.com/Stonewizzard/mod/pull/118) targets the [regional geodes](https://github.com/Stonewizzard/mod/pull/107) at `5a76ceff`. The player wants extra layers that combine aspects from any geode. Try **Layered Ancient Geode** in Creative or [specify a mix](docs/workflows/layered-geodes.md). One to three thin puzzle layers sit above an intact regional find. Keep the saved order, cuts and sealed reward together. Thin layers borrow a tool action. Full creature interactions belong to the base puzzle.

**Rootsnout and geode playtest · 13 December.** [#103](https://github.com/Stonewizzard/mod/pull/103) and [#104](https://github.com/Stonewizzard/mod/pull/104) are on `main` at `ac128bb`. The [combined build](https://github.com/Stonewizzard/mod/actions/runs/49146909563) passed all 73 server tests, rendering and asset checks. The player wants variation hidden inside a small set of recognizable geode shells. Keep one Creative entry per shell. Seal Survival rewards and poses at generation. Roll a fresh regional Creative sample on first placement. Preserve existing seals, names, tool rolls, condition and cuts when moving a find. The three existing tip poses still share a left tip. New pieces and poses should reuse the same shells. Preserve the ordinary Resonant Core, legacy table artifacts and the separate vault geode.

[Rootsnout playtest](docs/workflows/site-review.md#pulling-the-braid) replaces the original #97 procedure. Plant a fossil on moss. The player wants a crop that spreads over the moss until the block itself becomes the torso. Allow five loaded minutes (6,000 ticks) for the fronds and spreading hide, including nine seconds for the grazer to stand up. Rooted dirt remains beneath it. Test the wait in Survival before deciding on any fertilizer or acceleration mechanic. Moss can replace hanging roots for crafting and leading. Brush a root on the Wooded find (Mossy Ancient Geode in #104), then use a brush or empty hand on any face. The helper can approach any side on level ground, including a find one block up. No payment or continued holding is required. Preserve the actual sand layer, reward and condition when the helper tears away the root web and a wedge of clay. Keep the current drill and hammer balance while timing the remaining excavation.

**After the video review · 13 December 2026.** The player approved integrating the overnight prototypes and has yet to try them in game. Use `main` for playtesting. [The review](docs/workflows/morning-review.md) links the original PRs, their tested revisions and Minecraft captures. [Watch a recovered tip become a refitted pickaxe](docs/visuals/review/journey.mp4). The individual changes in #81–100 and the anvil checks in [#102](https://github.com/Stonewizzard/mod/pull/102) form the new baseline, including these [20 work orders](docs/workflows/README.md) in #83. Keep [#101](https://github.com/Stonewizzard/mod/pull/101) as a disposable test snapshot only. Its two extra integration tests and combined capture driver belong to that snapshot. **Do not merge #101.**

### Iron Press Still · 14 December

The player selected the timber Still with the iron press and side wheel from [study 2 in #117](https://github.com/Stonewizzard/mod/pull/117). [#119](https://github.com/Stonewizzard/mod/pull/119) adds [this second layout](docs/workflows/workshop-plans.md#iron-press-layout) on top of the guardian in #115. Preserve both original machines and append new frame indices after these layouts. The donor is on the right, the target under the glass. Keep the clear bench, hanging lamp and exposed sluice. The wheel closes the hood during distillation. The chain releases the stored liquid during infusion. Retain the two separate confirmations and the existing twelve-measure bank. Review the material cost and reach in Survival before balancing.

### Runic workshops · player mockups, 13 December

[#108](https://github.com/Stonewizzard/mod/pull/108) starts from the [#105](https://github.com/Stonewizzard/mod/pull/105) baseline. [Layer plans](docs/workflows/workshop-plans.md) · [Controls and prices](docs/workflows/workshop-controls.md) · [Array diagrams](docs/workflows/workshop-arrays.md). Keep the existing Ancient Anvil, Ruined Ancient Forge, Casting Bench, Strength Vise and seven component stations playable during comparison.

The player wants machinery spread across blocks. The concrete mockups communicate space and motion. Use Runestone, Runeglass and different carved runes for the final materials. The foundry has separate hot and cold intakes with independently adjustable chains feeding metal at the center. In the Scaling Still, follow the donor up from its distiller, across the high channel and into the glass tank. The chain pressurizes **Runic Distillate** (working name) onto one component. This advances one F–S grade. Keep strength-tier transfers separate. In both machines use the physical controls from floor level.

**Formation is a visual transformation.** The player rejected the first pass because the frame still looked like a pile of blocks. Follow the large, recognizable silhouettes and working parts of Immersive Engineering and Oritech with original ancient machinery. On completion the construction blocks give way to a single machine with shaped tanks, braces, gauges and moving parts. Keep the controls reachable. Breaking the structure restores its remaining materials. The saved frame `piece` values use pattern and cell order, so preserve the mapping or migrate existing saves. Collision is a conservative envelope per occupied frame cell. Check tight corners and clearance in Survival.

[In-game formation and machine gallery](docs/workflows/workshop-plans.md#minecraft-gallery) · [Iron press cycle](docs/workflows/iron-press.md)

Test the Restoration Bath, Unveiling Table, Transfer Forge, Influence Altar and Sculk Chamber as separate frames. Moving the same eight floor stones between a Gleaning Circle and a Whetstone Cross changes the effect. Keep smaller runic items useful. No broad recipe or balance pass yet.

### What to revisit after playtesting

- **Workshop review.** Check the guardian crucible, pouring and quenching, and both Still controls from floor level before extending the other machines.
- **Rune arrays.** Compare the Gleaning Circle with the Whetstone Cross. Retain smaller standalone devices and check visible feedback on incomplete patterns.
- **Revisit the Forgemaster concept.** The player disliked the encounter on video and hasn’t said which parts felt wrong yet. Keep the [Cold Vault](docs/workflows/vault-review.md) as a manually placed trial. Hold natural generation, progression gates and the sculk version until the ordinary encounter is worth repeating.

### Development record

Branch names, draft status and test counts below describe the original trials. Check current PRs and the latest main build before starting work.

[Placeable excavation](https://github.com/Stonewizzard/mod/pull/77), [field tools and core pickup](https://github.com/Stonewizzard/mod/pull/78) and [Cruncher bites and hammer aim](https://github.com/Stonewizzard/mod/pull/80) are on `main` through `aef403e`. [PR #79](https://github.com/Stonewizzard/mod/pull/79) added this handoff and the recordings. [PR #76](https://github.com/Stonewizzard/mod/pull/76) brings the roadmap up to date as planning documentation. Check newer commits and open PRs before starting.

**Wave 7 findings.** [75 server tests](https://github.com/Stonewizzard/mod/actions/runs/49125157719) and the [combined client](https://github.com/Stonewizzard/mod/actions/runs/49125157721) passed. #93 now preserves a paid trail when ground disappears behind the player. #96 checks locked loot against the actual biome and companion availability. #89 has a clearer view into the ready cup. Separate server tests carried a wooded study through the stand, Rootsnout, reloading and competing claims, and a named tip through detachment, a vise upgrade, refitting and a cast connector swap. The client used one real excavation reward, four forged parts, mining and a right-tip exchange. Keep these distinct when describing the footage.

**Test follow-up.** [#102](https://github.com/Stonewizzard/mod/pull/102) is a separate, test-only change on main after the combined snapshot. If `anvil_smithing` intermittently reports lost XP at tick 124, check whether the revision counts native orb stacks. The exact payout is still 30. The full client check now verifies the 21 occupied and 11 empty positions against the anvil geometry. No anvil gameplay changes.

**Decision for the player.** Both physical routes produce a left tip. In the model 55.9% had one by their first chart. Try a lead toward a missing component before increasing drop rates. Keep the connector optional. Four successful Sniffer digs is the median for a genuine head, rising to 15 for a head and a recovered connector. The simulation assumes successful recoveries. Keep the larger appearance library huntable by region. Matching skins remain a proposal.

**Latest direction.** Read [the player’s design choices](docs/workflows/README.md#player-direction) before following earlier proposals. Make the animated process visible in weathered masonry, iron and bronze machinery. Upgrades simplify repetition, with optional skill challenges for better outcomes. Aim for a large library of distinct textures per part, well beyond five. Preserve wild mixed looks and explore [melting recovered pieces for matching cosmetic finishes](docs/workflows/workshop.md#05-equipment). Three Void finds matching a pickaxe is the player's example. Costs and transfer rules are experimental. Let modpack players use each runic branch independently.

**First experiments.** [PR #81](https://github.com/Stonewizzard/mod/pull/81) implements the donor strength operation for a future physical station. [PR #82](https://github.com/Stonewizzard/mod/pull/82) adds a Creative Badlands specimen with thicker layers and reduced drill penetration in compacted clay. Both are separate from the baseline. Each passed all 49 required tests on its own branch. [Native Badlands captures and review](docs/workflows/field.md#first-field-trial) show the two tools on the same face. The [field catalog](docs/workflows/field.md) proposes 24 regional variants plus three advanced combinations. Biome differences can share rules if they change what a player does.

**Wave 1 field trials.** [Pickaxe finds #84](https://github.com/Stonewizzard/mod/pull/84) and [Survey Stand #85](https://github.com/Stonewizzard/mod/pull/85) are sibling drafts based on Badlands #82 at `e4d6bdd2547533ee1ab415e3cb70f69512191445`. See [native captures, checks and the equipment handoff](docs/workflows/field-review.md). Try **Pickaxe Find** in Creative. The Survival trial adds a sealed find to 10% of desert pyramid chests. Every pose gives the same left tip in native bronze. A second hammer outline marks risky faces on #84. On #85 the stand reads one exposed clay row on the specimen above it. In this pair, only #84 supplies a Survival source. #96 later adds another source.

**Wave 2 equipment.** [Anvil fitting #86](https://github.com/Stonewizzard/mod/pull/86) builds on #84. [Pacing #87](https://github.com/Stonewizzard/mod/pull/87) depends on #86. See the [client recording, recipes, exact revisions and tests](docs/workflows/equipment-review.md). One recovered tip or bridge plus four iron, four copper and 12 XP makes a usable pickaxe at a basic Ancient Anvil. Swap one part for 2 XP and get the original back. Keep a genuine head installed. Only anvil-built tools store the full removable stacks. Keep ordinary reconstruction intact. The median fell from 38 successful Sniffer digs for all five parts to four for a head. Time the workshop and travel before changing drops.

**Wave 3 workshops.** [Strength Vise #88](https://github.com/Stonewizzard/mod/pull/88) builds on donor transfer #81. [Casting Bench #89](https://github.com/Stonewizzard/mod/pull/89) builds on fitting #86. See [both Minecraft recordings, recipes, exact parents and tests](docs/workflows/workshop-review.md). Both are craftable in Survival on separate drafts. A deliberate forge hammer action destroys a donor to improve one shared strength tier. The growth letter stays put. The casting trial uses a spare Ancient Ingot, copper and a water level to make the existing plain connector. Preserve the hammered alternative. The larger finish library, three-donor coating and scaling essence bath are still open.

**Wave 4 runic devices.** [Client recordings, recipes, test evidence and parents](docs/workflows/runic-review.md). [Linking Rod and Lapis Mill #90](https://github.com/Stonewizzard/mod/pull/90) is the shared base for [Dispatch #91](https://github.com/Stonewizzard/mod/pull/91), [Windwell #92](https://github.com/Stonewizzard/mod/pull/92), [Thread Spool #93](https://github.com/Stonewizzard/mod/pull/93) and [orb pickup tests #94](https://github.com/Stonewizzard/mod/pull/94). All are drafts. Manually fund an assembled anvil in Survival. A Dispatch tap sends one item for 1 point, each lift costs 4 and a 20-second trail costs 2. Only an unbound spool can draw carried XP. Keep the eight-point mill Creative-only while placed lapis blocks can give bonus drops. The collector is a server test fixture. Keep regular anvil hammer payments and existing forge runes intact.

**Wave 5 archaeological sites.** [Field notes, native captures, seeds and exact parents](docs/workflows/site-review.md). [Regional deposits #95](https://github.com/Stonewizzard/mod/pull/95) builds on #84. [Survey station #96](https://github.com/Stonewizzard/mod/pull/96) and [Rootsnout #97](https://github.com/Stonewizzard/mod/pull/97) are sibling drafts. Four of the 24 proposed regional designs are playable across these branches. A desert pyramid chart leads to a rare Badlands station. Its teal trail ends at one brush and one Rare left tip. Leave the extra Sniffer reward off by default. The Rootsnout can pull a brushed braid on the ground or one block up. Craft the fossil before tackling the lock. The combined helper and stand passed the server fixture. Walk to a naturally generated Wooded cache before relying on it to teach this interaction.

**Wave 6 encounter trials.** [Watch the Cold Vault with game audio](docs/visuals/vault/encounter.mp4) and see the [playtest guide, prices, parent commits and native screenshots](docs/workflows/vault-review.md). [Forgemaster #98](https://github.com/Stonewizzard/mod/pull/98) is a manually placed, unrotated trial with one challenger and one commemorative imprint. Walk off the raised grates and return to strike. A vent extends the opening from three seconds to five. Keep Invocation and its four cores. [Read the Edge #99](https://github.com/Stonewizzard/mod/pull/99) demonstrates four condition at risk from the front versus zero from the side on the same pixel. [Sculk collar #100](https://github.com/Stonewizzard/mod/pull/100) builds on #90. Only the original placer of a new Tier 6 workshop can fit one. It pauses Collection until removed and sends one stack on confirmation for 32 bank XP. Heat is cosmetic. Keep the Corruptor, existing infection and equipment intact. All three are drafts.

**Next work.** Time a fresh Survival hunt through workshop construction, including an unsuccessful search and one chosen improvement. Try a naturally generated Wooded site and test two actual clients, protection mods, repair recipes and a world upgraded from main. The version-one save check used reconstructed tags. #90 already exercises a linked anvil across the first foundation upgrade. Check higher tiers and unloads. Keep the Ascender and Lapis Mill Creative-only until the cheap ascension and placed-lapis loops have solutions. Reassess the vault concept before tuning its timing. A separate handheld scanner, vault plate and ravine-specific placement remain open. Check the last few grains before changing balance. One safe route still needed 11–15 strokes after showing 99%.

**Equipment direction.** Keep recovered components. Allow forged placeholders and individual swaps. Preserve each part's provenance and the tool's earned progression. Sacrificing a recovered donor can extract one modifier or upgrade one matching strength tier. Keep unveiling, random annulment, recoverable quality via the Restorer and F–S grades for now. Try distilling and pouring scaling essence to improve grade independently of strength. Leave corruption intact pending voluntary late sculk work. Defer reorganizing the catalogue. Research trees and equipment capacity remain undecided. The [workshop brief](docs/workflows/workshop.md) separates proposals from current gameplay.

**Keep the current hammer and drill balance.** The player considers this first excavation design close. The placeable prototype still runs alongside the Archaeology Table. The player likes the four-bite animation. Keep the stance and timing. Next, check whether the new crunch is comfortable at workshop distances and whether players can tell why an edge turns red. Leave the magnifying glass alone for now. Maps and scanners should lead to rare hidden sites. Favor creature or technology prerequisites for advanced finds, alongside open-ended and occasional timed challenges.

**Keep existing gameplay and saves intact.** The regular artifacts, both tables, equipment, modifiers, component workshops, geodes and creature interactions are still in use. Explore other rewards in separate specimens. The original prototype still gives one standard Resonant Core.

**The big design question** is why someone who already has an enchanted diamond pickaxe or great modpack gear would keep excavating and build the whole workshop. Give discoveries distinctive uses. More damage, mining speed or ore doubling alone would leave that question open.

## What to try in game

In Creative, search **Ancient Geode** and choose **Sandstone Ancient Geode** for the ordinary sample. For the ordinary sample use `/give @s examplemod:excavation_specimen`. See the [playtest guide](docs/EXCAVATION_PROTOTYPE.md).

1. Place the artifact and work around it. Hammer broad areas. The white outline marks the struck face. Hitting a different face of the same rock pixel can change which exposed sand or relic the blow reaches. Red warns of a four-point condition loss. Drill a 3×3 bore up to ten pixels deep near fragile edges. Brush pale sand. The lens shows depth and highlights the last 5%.
2. Sneak and right-click with both hands empty. An unfinished specimen keeps its cuts, identity and condition when moved. A finished display gives **one existing Resonant Core** and ends the study. Survival mining follows the same rule. Condition does not change this prototype's output.
3. Place a **Hardened Ancient Geode** (formerly **Hardened Artifact**) on the ground or a one-block pedestal near an adult Cruncher. Leave a clear side and enable mob griefing. It lines up three blocks from the specimen center, lifts its neck for a pedestal, and closes its jaws four times over two seconds. The first three bites spread vanilla mining cracks across the crust. A deeper fourth crunch opens it without cutting the sample or affecting condition. Interrupted bites clear the temporary overlay. Feeding ordinary legacy artifacts still recycles them into Ancient Scrap.

[Watch with game audio](docs/visuals/cruncher-bites.mp4) · [Silent loop](docs/visuals/cruncher-bites.gif) · [Pedestal](docs/visuals/cruncher-pedestal.png) · [Ground](docs/visuals/cruncher-ground.png)

On #80 at `7a760e1`, [all 49 required server tests passed](https://github.com/Stonewizzard/mod/actions/runs/49073185203). The [real client run](https://github.com/Stonewizzard/mod/actions/runs/49073185201) cleared all 3,044 pixels, collected one core and opened both placements. The server test counts four bite sounds and checks a four-point front blow and a safe side blow on one pixel. If a warning still changes on the **same face** without a cut, record the held tool, face and surrounding cuts before changing balance.

## Where the mod is going

Players should uncover a lost civilization, revive its creatures and rebuild a working ancient workshop. Archaeology and workshop construction progress in parallel. Let discoveries benefit both paths while leaving players choices about what to pursue. Keep alternatives for modpacks with unusual world generation.

| Area | Desired direction and decisions still open |
| --- | --- |
| Finds and equipment | Reveal items, blocks or parts through excavation. Prototype component assembly and refitting on the Ancient Anvil. Explore several poses and scales for each buried find. Use physical, legible multiblocks with minimal menus. |
| Ancient life | Revive strange, original prehistoric species with varied silhouettes and personalities. Give each a distinct treatment or decision like Hardened and the Cruncher. Avoid progression that rewards breeding or maintaining processing herds. Existing breeding mechanics remain in place. |
| XP and utility | Make experience the main resource. Link XP-generating layouts and useful consuming layouts, such as changing day or night, to a chosen anvil bank. Portable abilities could spend player XP or draw from a bound anvil. Linking, Binding, costs and payment priority are proposals. |
| Inscriptions | Attach one rune per block face, up to six, leaving adjacent space usable. Explore directional item transfer, crop growth, machine acceleration and neighboring-face interactions. Consider mod compatibility and runaway acceleration. Keep standalone utilities such as Vigilance separate from anvil runes. |
| Field lab and alloys | Later, link surrounding equipment to an excavation stand for optional bonuses. Explore NeoForge Energy for RF-style integration. Plan material uses early for an upgraded heating and quenching forge. Both systems are lower priority. |
| Forgemaster | Favor direct combat and dodging with player gear. Forge cycles create optional openings. Use an archaeological locator to find a trial-style complex overrun by sculk. A protected vault holds a giant forge construct. Decide how the current Invocation encounter and Tier 5 unlock fit into that journey. |
| Sculk endgame | Explore an optional XP route tied to Ancient Cities. Reserve full corruption for late progression. Combine high XP costs, visible transformation and escalating local danger with containment and clear warnings for irreversible item changes. Players deliberately corrupt the Forgemaster to trigger a harder final encounter with unique rewards. Existing infection and component corruption are foundations to build on. |

See the [roadmap](docs/MOD_DIRECTION.md) and [detailed design reference](docs/ARTIFACTS_AND_RUNIC_PROGRESSION.md) for proposed systems and open decisions. When asked to revisit progression, compare one meaningful find through several equipment models or sketch one XP source → anvil → useful ability. Keep these proposals separate from the current playtest.

## Workshop facts worth keeping straight

- The [Ruined Ancient Forge](docs/RUINED_ANCIENT_FORGE.md) is the fireplace for alloying and melting. Find or craft it. Load ingredients directly, ignite with flint and steel and watch black smoke turn white.
- The [Ancient Anvil](docs/ANCIENT_ANVIL.md) handles 13 physical slots, hammer crafting and stored XP. It spends banked XP first. Tier 0 stands alone. A centered 5×5 Runestone base, directional fluid pools, corner towers, outer rings and pillars, then a floating canopy lead to [Tier 6](docs/ANCIENT_ANVIL_TIER6.md). Tier 6 uses energized caps, normal End Crystals and 25 matching Runeglass blocks. The builder places blocks. Players fill the basins and place End Crystals manually.
- The [reviewed rune recipes](docs/FORGE_RUNE_PROPOSAL.md) from #71 landed through #72. Use the implementation notes for current behavior and names.
- [22 functional forge runes](docs/FORGE_RUNES_IMPLEMENTATION.md) plus the structural Runestone of the Sky exist. Preserve investment across the full structure. Balance stacking without arbitrary copy limits. Invocation summons a provisional Forgemaster that drops four cores for 16 Sky runes.
- [Known issues](docs/FORGE_RUNE_AUDIT.md) include competing Nether and End cobblestone conversions and extreme stacked XP discounts. Third-party pipe support needs mod-specific verification. Individual Ancient Crystals and Energized Ancient Crystals remain Creative-only by choice.

## Working in this repository

- Minecraft 26.3, NeoForge 26.3.0.77, JDK 25, saved namespace `examplemod`. Check [Gradle properties](gradle.properties) and live recipes when historical docs disagree. Use GitHub PRs, never auto-merge and skip build downloads unless requested.
- [Java sources](src/main/java/com/example/examplemod) include `SpecimenVolume` for shared previews and strokes, `SpecimenShape` for picking, `SpecimenBlockEntity` for saves and interaction, `client/SpecimenRenderer` for drawing and `Cruncher` for treatment. Keep the versioned cut mask compatible.
- Use [focused GameTests](docs/TESTING.md) for small experiments. For example, `ANCIENT_GAME_TESTS=field ./gradlew runGameTestServer` covers excavation and both helpers. Run the whole suite for major updates or shared systems.
- For excavation use `SpecimenTests`, [the native client driver](tools/client_qa/drive.py) and [visual QA](.github/workflows/client-visual-qa.yml). Local tasks include `./gradlew runClient` and `./gradlew runGameTestServer`. Show actual in-game screenshots during visual iterations. Keep captures compact.
- Favor tactile interactions, readable vanilla-scale pixel art, visual instructions and short tooltips. Follow [AGENTS.md](AGENTS.md) for assets. Keep the [Workshop Manual](docs/FIELD_GUIDE.md) until an official compatible Ponder release is available. Check upstream again before revisiting integration.

Refresh the checkpoint, next decision and links when the project changes direction.

</details>
