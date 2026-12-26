# Ancient Discoveries · one change at a time

**Review complete · 54 of 54 decisions recorded.** The reviewed 6.2.1 baseline was merged into main via [#199](https://github.com/Stonewizzard/mod/pull/199) at [476456d](https://github.com/Stonewizzard/mod/commit/476456dc85880033887b390222a6ec15bfeafd3a). Prioritize separating the three stations before the deferred animation work. See [item 54](#scope-and-merge-readiness) for the gap between the build and the decisions. For follow-up reviews, show actual Minecraft screenshots stacked vertically in a compact image for a phone.

Read [Pick up here](../../../HANDOFF.md#pick-up-here) on this documentation branch, then start new gameplay work from the latest `main`. Items 01–54 are the completed review record. A checked box means the decision is recorded. See the scope table for implementation status.

For new work, show one change at a time, give a candid assessment and wait for feedback. Group routine fixes when helpful. Log each new decision and preserve the original choices below. Get explicit instructions before merging, closing or rebasing any PR.

**Build** means present in the merged Workshop Preview 6.2.1 baseline. **Choice** is a separate experiment. **Check** is evidence or QA. Some clips show an earlier build to illustrate a change. Every link to a PR identifies the source of the work, even where the final version was integrated elsewhere.

[61 original PRs and their review numbers](branches.md) · [Media sources and checksums](sources.tsv) · [Handoff](../../../HANDOFF.md) · [Next chat prompt](NEXT_CHAT.txt)

These are compact copies of actual Minecraft recordings. Some use scripted cameras, test fixtures, reduced tick rates or labeled comparisons. Where transcoding altered a clip’s timing, the original clip is retained. The stills are exact copies. Original full-resolution material is indexed in `/workspace/shared/Ancient-Discoveries-progress.md` when that workspace is available. If GitHub only offers a download, fetch the file from this branch. No Actions download is needed for the included media.

**Decision log** · All 54 items reviewed. Items marked Revise or Revisit remain in the scope below.

| Item | Decision | Notes | Next |
| --- | --- | --- | --- |
| 01 | Keep | Bell B and the temporary Creative placement block. Testing tab move remains deferred. | 02 |
| 02 | Keep | Retain the front-to-back swing and clapper motion. | 03 |
| 03 | Keep | Keep the softer second and third strikes with the existing timing. | 04 |
| 04 | Keep | Retain the original 31.25 ms contact time. | 05 |
| 05 | Keep | Select the propped placement for the tested bridge and tip. Other shapes remain unreviewed. | 06 |
| 06 | Keep | Start the rune at the component and rejoin the original path after six ticks. | 07 |
| 07 | Keep | Keep shared collection after the bell settles. Only the reviewer can confirm their preview. | 08 |
| 08 | Keep | Choose the hinged arm with the magnifying glass that follows the rune. | 09 |
| 09 | Keep | Keep the hinged arm’s pickup and landing with the bridge and tip in their shown positions. | 10 |
| 10 | Revisit | Keep the wider player view and modifier label for now. Revision details deferred. | 11 |
| 11 | Keep | Place the donor handle crosswise across both rails. | 12 |
| 12 | Keep | Place the receiving handle across both rails, matching the donor. | 13 |
| 13 | Revisit | Improve donor and pour visibility later. Include the particles that obscure the melting bridge, per 18. Preserve its corrected position, both strikes and the release. | 14 |
| 14 | Revise | Retire Cinderstamp annulment and keep it exclusively on the Creaking Heart Bell. Decision recorded for implementation. | 15 |
| 15 | Revise | Move extraction exclusively to the Grafting Engine. Implementation pending. | 16 |
| 16 | Keep | Keep the two short Heavy Core knocks and the completion chime. | 17 |
| 17 | Keep | Keep the corrected head bridge contact on the Cinderstamp anvil. | 18 |
| 18 | Keep | Keep the head bridge in contact with the melt. Particle review belongs with 13. | 19 |
| 19 | Keep | Choose the original angled tool placement and pickup on the left. The preview uses the flat version B, so restoring A is pending. | 20 |
| 20 | Keep | Retain the alternating silk pulls and cocoon wrapping with the angled pickup chosen in 19. | 21 |
| 21 | Keep | Keep the breakable cocoon and current tool release without adding an interaction hint. | 22 |
| 22 | Keep | Keep the cocoon sealed on both screens when opening is refused. Release one tool on a successful retry. | 23 |
| 23 | Keep | Retain Minecraft’s normal first-person hand animation when placing a tool on the bed. | 24 |
| 24 | Keep | Keep both repair beds working independently from one shared XP bank. | 25 |
| 25 | Keep for now | Keep the wrapped repeat repair. Revisit the brief backward steps in the animation later. | 26 |
| 26 | Keep | Keep the replacement Willow or Spindle idle during the previous machine’s cooldown. | 27 |
| 27 | Skip | Skip further conversion work. The baseline already handles the last 24 ticks of an old repair. | 28 |
| 28 | Keep | Build anvil outlines on demand to reduce the pause when opening the first cocoon after loading a save. | 29 |
| 29 | Keep | Keep the rising donor and the stars that travel through the pendant to light the crescent. | 30 |
| 30 | Keep | Retain Moonfall’s infusion animation and a water sound on each of the three landings. | 31 |
| 31 | Keep | Keep Moonfall’s corrected droplet timing when the player looks away and returns during a new infusion. | 32 |
| 32 | Revisit | Revisit only the water animation, including how much of the handle the stream obscures during peak flow (see 37). Keep the gate motion, wash timing, quality gain and existing modifiers. | 33 |
| 33 | Keep | Select the softer splash at first contact, at 40% of the first trial’s volume. Retain the completion chime. The splash is pending implementation. | 34 |
| 34 | Revisit | Keep the Archive reveal for now. Revisit selection clarity across the workshops together, including how the lens shows the chosen offer and whether on-screen instructions obscure the action (see 48). | 35 |
| 35 | Keep | Retain the map rolling up, the stamp pressing into wax and the lamps fading from amber back to cyan. | 36 |
| 36 | Keep | Use the soft stamp tap when the seal touches the wax for both reveal and lock. Retain the completion chime. The tap is pending implementation. | 37 |
| 37 | Keep | Keep both the handle and head bridge positions at Bluefall and the Archive. Review handle visibility with the water animation in 32. | 38 |
| 38 | Keep | Keep the Bluefall, Archive and Bell progression. The lock stays with Mining Rhythm when annulment moves it to another slot. | 39 |
| 39 | Revisit | Defer judgment on the Soul Willow deposit pulse and lantern visibility until the user can see them in game. | 40 |
| 40 | Keep | Keep the linked Soul Willow and Spindle Hollow repair process. Four banked XP restored 16 drill durability without spending personal XP. | 41 |
| 41 | Revisit | Revisit only the lava animation. Keep the rest of the Nether offering, including the gate and confirmation behavior. | 42 |
| 42 | Revise | Keep the lilac light until pickup. Rework the rejected purple arc later so the energy transfer feels like the End. | 43 |
| 43 | Keep for now | Select B, the smaller lift for both parts. Recheck contact and visibility after the Nether and End animation edits in 41 and 42. Implementation pending. | 44 |
| 44 | Revisit | Revisit the molten metal, splash and steam visuals, including the particles during pauses and fast restarts (see 45 and 46). Keep the machinery, chain movement and approved timing fixes. | 45 |
| 45 | Keep | Keep the pause and resume fix. Airborne metal and spray finish falling and steam clears while the mechanism is paused. Revisit the visuals with 44. | 46 |
| 46 | Keep | Keep the first splash timed to water contact without replaying it on restart. Revisit the particles with 44. | 47 |
| 47 | Keep | Keep the Basalt Wyrm fix that prevents a second splash on returning to a paused cast while preserving active droplets during uninterrupted cooling. | 48 |
| 48 | Keep | Keep the workshop controls in place. Revisit the on-screen instructions with the selection interface in 34. | 49 |
| 49 | Keep | Keep the checks for interrupted work, reloads, preview ownership and a single successful pickup. Keep shared collection after completion as agreed in 07. | 50 |
| 50 | Keep | Keep the five-socket worn pickaxe refit checks for durability, modifiers, progression, returned parts, XP and hammer wear when the anvil reloads between strikes. | 51 |
| 51 | Keep | Keep the Survey Chart and excavation checks across three seeds, including saving cuts and recovering one pristine tip. Travel and aim were assisted. | 52 |
| 52 | Keep | Keep the two-client Cold Vault test across two server restarts, including the visitor refusal and single imprint for the owner. | 53 |
| 53 | Keep | Keep the server test isolation fixes so neighboring tests cannot interfere with one another. Gameplay structures stay unchanged. | 54 |
| 54 | Keep | Adopt 6.2.1 as the development baseline. Prioritize the station split. Merge authorization covered #199 alone. | Complete |

## Creaking Heart Bell B

- [x] **01 · Bell B and the temporary placement block** · Keep · Build · [#141](https://github.com/Stonewizzard/mod/pull/141) · [#190](https://github.com/Stonewizzard/mod/pull/190)

  Start here. Place the temporary Creative block, then use the stump and Witness Stone from one Survival position. The blocky shell, amber vein, tree and Witness Stone are the selected design. Check the silhouette and reach. Moving the block to a testing tab is still deferred.

  [Watch two angles together](clips/106-0.mp4?raw=1) · [places the temporary block](stills/106-3.png) · [Witness Stone](stills/106-4.png) · [returned](stills/106-5.png)

- [x] **02 · Front-to-back swing and clapper** · Keep · Build · [#141](https://github.com/Stonewizzard/mod/pull/141) · [#192](https://github.com/Stonewizzard/mod/pull/192)

  Watch the clapper shoulder hit the inner wall three times. The stone is a control and the shell swings past it. The near rim hides the rear strike. The second clip looks up from below at 4 TPS.

  [Side](clips/130-0.mp4?raw=1) · [Three strikes in close-up](clips/110-1.mp4?raw=1) · [first](stills/110-2.png)

- [x] **03 · Three fading strikes** · Keep · Build · [#167](https://github.com/Stonewizzard/mod/pull/167) · [#171](https://github.com/Stonewizzard/mod/pull/171)

  Compare the original sound with the quieter second and third strikes. I favor the taper. The same three hits occur at ticks 61, 78 and 95. The listening tests also covered range and a returning client.

  [Original then softer](clips/251-0.mp4?raw=1)

- [x] **04 · How long the clapper stays in contact** · Keep · Choice · [#192](https://github.com/Stonewizzard/mod/pull/192)

  Left holds for 31.25 ms, right for 50 ms. Start at normal speed, then check the reverse in slow motion. I prefer the original rebound on the left. The longer hold catches more exact contact frames.

  [31.25 ms versus 50 ms](clips/15-0.mp4?raw=1)

- [x] **05 · How the offering sits on the stump** · Keep improved placement · Choice · [#196](https://github.com/Stonewizzard/mod/pull/196)

  The original bridge floats 1.851 model pixels above the cord pad. The propped trial at right touches the pad and rear lip. The exposed gold tab is the tradeoff. Decide on the bridge and tip before generalizing to other shapes.

  [Bridge](clips/37-0.mp4?raw=1)

- [x] **06 · Where the rune first appears** · Keep emergence from the item · Choice · [#196](https://github.com/Stonewizzard/mod/pull/196)

  Both versions use the propped position. The right side starts the rune at the part, then rejoins the old path after six ticks. I prefer the right. The normal-speed tip missed the brief contact window. A diagonal handle was calculated only and has never been filmed.

  [12-second comparison](clips/41-0.mp4?raw=1)

- [x] **07 · Who can confirm and collect** · Keep shared collection · Check · [#155](https://github.com/Stonewizzard/mod/pull/155) · [#167](https://github.com/Stonewizzard/mod/pull/167) · [#171](https://github.com/Stonewizzard/mod/pull/171)

  Two real Survival clients. B cannot confirm A’s preview or retrieve mid-ring. A wins this simultaneous pickup and exactly one tip returns. The separate reload check used simulated players. The HUD-free clip alone cannot identify the winner.

  [Uncut 13-second take](clips/257-0.mp4?raw=1)

## Grafting Engine and extraction

- [x] **08 · Straight carriage or hinged arm** · Keep B · Choice · [#140](https://github.com/Stonewizzard/mod/pull/140) · [#162](https://github.com/Stonewizzard/mod/pull/162)

  The early A/B is staged in Minecraft. Compare the travel under the magnifier. I favor the hinged arm because it shows which side gave the rune. These are display studies. There is no separate playable Grafting station.

  [Grafting Engine A and B](clips/332-0.mp4?raw=1)

- [x] **09 · Pickup and landing under the glass** · Keep · Choice · [#162](https://github.com/Stonewizzard/mod/pull/162)

  Follow the arm from the donor to the recipient. The four-second edit omits the middle. The two low views support keeping the tip and bridge where they are. The pale stop partly covers the point.

  [Four seconds at half speed](clips/59-0.mp4?raw=1) · [Grip](stills/59-1.png)

- [x] **10 · Selection and player sightline** · Revisit later · Choice · [#153](https://github.com/Stonewizzard/mod/pull/153) · [#162](https://github.com/Stonewizzard/mod/pull/162) · [#164](https://github.com/Stonewizzard/mod/pull/164)

  The study displays an actual forge transaction. Fortune and Mining Speed both transfer, the unselected roll stays, the donor is spent, and the farthest control is 4.151 blocks away. I favor the wider stance, although it crops the top of the lens.

  [Fortune from the controls](clips/219-2.mp4?raw=1)

- [x] **11 · Handle giving the rune** · Keep B · Choice · [#162](https://github.com/Stonewizzard/mod/pull/162)

  Compare the upright handle on the tablet at left with the handle across both rails at right. I prefer the right. Both ends stay visible under the gripper. A tiny remnant hangs briefly over the slot as the donor shrinks.

  [Donor comparison](clips/give.mp4?raw=1) · [Grip](stills/giveGrip.png)

- [x] **12 · Handle receiving the rune** · Keep B · Choice · [#162](https://github.com/Stonewizzard/mod/pull/162)

  At right the rails support the handle and the gripper still reaches the same place. The central joint and sparks mask some of it. The release differs by two to three frames. All 20 crosswise and seated transfers passed. The earlier upright series needed a camera retry.

  [Recipient comparison](clips/take.mp4?raw=1) · [Landing](stills/takeSeat.png)

## Cinderstamp Forge

- [x] **13 · Upgrade and donor pour** · Revisit melting, pouring and particle visibility · Build · [#139](https://github.com/Stonewizzard/mod/pull/139) · [#166](https://github.com/Stonewizzard/mod/pull/166) · [#170](https://github.com/Stonewizzard/mod/pull/170)

  The donor leans over the cup and feeds the target before the two blows. The shallower lean helps the player see it. The cup still hides much of the donor. The easier camera turn was only for filming.

  [tip upgrade](clips/13-3.mp4?raw=1)

- [x] **14 · Annulment on the forge** · Revise · Build · [#139](https://github.com/Stonewizzard/mod/pull/139) · [#155](https://github.com/Stonewizzard/mod/pull/155)

  The player chose Bell-only annulment. Both stations still offer annulment in the recorded preview. The Bell currently requires Creative placement, so check Survival access when retiring the forge mode.

  [annulment](clips/13-4.mp4?raw=1)

- [x] **15 · Extraction on the forge** · Revise · Build · [#139](https://github.com/Stonewizzard/mod/pull/139) · [#155](https://github.com/Stonewizzard/mod/pull/155)

  The player chose the Grafting Engine as the only extraction station. The recorded preview still uses Cinderstamp. Make the Grafting Engine playable before retiring forge extraction so players retain access. Keep upgrades on Cinderstamp.

  [extraction](clips/13-5.mp4?raw=1)

- [x] **16 · Impact sounds** · Keep B · Build · [#157](https://github.com/Stonewizzard/mod/pull/157) · [#170](https://github.com/Stonewizzard/mod/pull/170)

  The early listening study plays the old sound, a short heavy-core knock at 6 seconds and the louder anvil at 12. The preview uses the shorter knock for the two donor operations. Listen for the completion chime.

  [Three identical upgrades](clips/312-0.mp4?raw=1)

- [x] **17 · Head bridge on the anvil** · Keep · Build · [#193](https://github.com/Stonewizzard/mod/pull/193) · [#194](https://github.com/Stonewizzard/mod/pull/194)

  The short bridge used to float by 1.408 model pixels. The early comparison has 6.2 at left. The second clip is the final 6.2.1 operation. Check contact before tipping and on return. The die hides four frames from one side.

  [Anvil comparison](clips/116-0.mp4?raw=1) · [Watch at normal speed](clips/11-0.mp4?raw=1) · [first](stills/11-5.png)

- [x] **18 · Head bridge in the cup** · Keep corrected positioning · Build · [#193](https://github.com/Stonewizzard/mod/pull/193) · [#194](https://github.com/Stonewizzard/mod/pull/194)

  The donor follows the melt as it shrinks. Use the low view to see past the rim. The final build also falls back safely when a custom model lacks paired edges. This is the only gameplay-rendering difference from 6.2.

  [Cup comparison](clips/116-1.mp4?raw=1)

## Spindle Hollow

- [x] **19 · Tool pickup and placement** · Keep A, original angled placement · Build · [#137](https://github.com/Stonewizzard/mod/pull/137) · [#156](https://github.com/Stonewizzard/mod/pull/156) · [#159](https://github.com/Stonewizzard/mod/pull/159)

  The flat pickup on the right replaced a version balancing on its bit. The hooks close before lifting and tipping the actual tool. A flat tool is thin in profile. All nine tool and tier combinations were checked. The earlier upright height trial remains separate.

  [Actual Survival comparison](clips/314-0.mp4?raw=1)

- [x] **20 · Silk drawn by the side arms** · Keep · Build · [#137](https://github.com/Stonewizzard/mod/pull/137) · [#159](https://github.com/Stonewizzard/mod/pull/159)

  Watch the alternating claws take the knot, pull across the tool and hand off while the bundle turns. The current repair takes 180 ticks. A foreleg can hide a grip in profile. Inspect the low and slow angles before deciding.

  [Full speed](clips/131-0.mp4?raw=1) · [Binding](stills/85-5.png)

- [x] **21 · Completed shell and the repaired item** · Keep · Build · [#137](https://github.com/Stonewizzard/mod/pull/137) · [#154](https://github.com/Stonewizzard/mod/pull/154) · [#160](https://github.com/Stonewizzard/mod/pull/160)

  The bundle seats before the hooks let go. The completed cocoon is a breakable entity. Opening clears the bed before the single tool appears. Check the handoff across a reload, two connected players and one pickup. Repair cost is still paid at activation.

  [refused opening and retry](clips/87-0.mp4?raw=1) · [completed shell](stills/85-7.png)

- [x] **22 · Refused opening and retry** · Keep · Build · [#160](https://github.com/Stonewizzard/mod/pull/160) · [#176](https://github.com/Stonewizzard/mod/pull/176)

  A vetoed punch keeps the shell on both screens. The next accepted hit releases one tool. The earlier failure momentarily cleared a bed. In the 6.2 run all five releases showed one copy across 478 measured presentations.

  [refused opening and retry](clips/87-0.mp4?raw=1)

- [x] **23 · Held tool to bed** · Keep · Check · [#189](https://github.com/Stonewizzard/mod/pull/189)

  The owner’s old hand model lowers for two frames. The other player sees the hand clear immediately. Exactly one marked stack exists. I would keep the normal Minecraft hand transition.

  [Normal and quarter speed](clips/104-0.mp4?raw=1)

- [x] **24 · Shared bank and two busy beds** · Keep · Check · [#154](https://github.com/Stonewizzard/mod/pull/154) · [#197](https://github.com/Stonewizzard/mod/pull/197)

  Seven XP pays four for a drill, one for a hammer and two to finish the drill. The second payment retires the old hitbox. A more worn hammer instead empties the bank and the repeat is refused. Both cases preserve ownership and personal XP.

  [Labeled clip](clips/21-0.mp4?raw=1)

- [x] **25 · Fixed view of a repeat repair** · Keep for now, revisit timing later · Check · [#197](https://github.com/Stonewizzard/mod/pull/197)

  A native click during each busy pass caused no second payment. All 256 live repeat poses kept the drill covered. Three small backward steps remain in the on-screen pose log, including a 10.34° reversal. No handoff was crossed. Leave timing open for review.

  [Fixed camera](clips/steady.mp4?raw=1) · [Covered lift](stills/steadyPose.png)

- [x] **26 · Switching a running frame** · Keep · Build · [#158](https://github.com/Stonewizzard/mod/pull/158) · [#163](https://github.com/Stonewizzard/mod/pull/163)

  A replacement Willow or Spindle stays at rest during the previous layout’s cooldown. Compare the phantom bundle at about seven seconds. The frame change was scripted with time frozen. The marked tool stays recoverable.

  [Before and after](clips/320-0.mp4?raw=1)

- [x] **27 · Converting an old 24-tick loom job** · Skip · Build · [#158](https://github.com/Stonewizzard/mod/pull/158) · [#174](https://github.com/Stonewizzard/mod/pull/174)

  The right side plays only the last 24 ticks of descent. It is less frantic but the wrap appears instantly on conversion. Switching a repeat job through Willow and back can still expose the tool. The [6.2.1 code](https://github.com/Stonewizzard/mod/blob/e0440ecd1e2de12e376c6f89103fa6b38e9351e6/src/main/java/com/example/examplemod/WorkshopArray.java#L167-L174) already includes this behavior. Further conversion work was skipped.

  [Front](clips/302-0.mp4?raw=1)

- [x] **28 · First release after loading a save** · Keep · Build · [#180](https://github.com/Stonewizzard/mod/pull/180) · [#181](https://github.com/Stonewizzard/mod/pull/181)

  Deferring unrelated anvil outline work reduced the initial stall. The lower pair still pauses and timing varies by client. The 22,728 tested edges match. The expanded anvil can still show a single-block outline, an older issue left unchanged.

  [Normal speed and quarter speed](clips/197-0.mp4?raw=1)

## Moonfall

- [x] **29 · Distillation** · Keep · Build · [#138](https://github.com/Stonewizzard/mod/pull/138) · [#170](https://github.com/Stonewizzard/mod/pull/170)

  Trace the donor into the telescope and the measures into the ring. The tank goes from nine to twelve over 80 ticks. Night makes the lighting clear. The existing lights and crescent remain intact.

  [Distillation](clips/79-0.mp4?raw=1)

- [x] **30 · Infusion and the three landing sounds** · Keep · Build · [#138](https://github.com/Stonewizzard/mod/pull/138) · [#157](https://github.com/Stonewizzard/mod/pull/157) · [#170](https://github.com/Stonewizzard/mod/pull/170)

  The pool draws in, three measures fall and the component returns after 60 ticks. The second listening take adds the sounds at ticks 35, 42 and 49. The final night drop can be hard to hear. Check the A to S result.

  [Infusion](clips/79-4.mp4?raw=1) · [Watch two infusions](clips/306-0.mp4?raw=1) · [first](stills/79-6.png)

- [x] **31 · Leaving and returning mid-batch** · Keep · Build · [#143](https://github.com/Stonewizzard/mod/pull/143) · [#186](https://github.com/Stonewizzard/mod/pull/186) · [#187](https://github.com/Stonewizzard/mod/pull/187)

  The corrected client keeps the current count and landing pose when the camera misses a handoff. The slower comparison freezes at 24 ticks remaining. A completely unseen replacement with identical observed data remains indistinguishable.

  [Matched left and right comparison in #186](clips/81-4.mp4?raw=1)

## Bluefall Weir and Cartographer’s Archive

- [x] **32 · Wash, spill and drainage** · Revisit water animation later, keep the rest · Build · [#142](https://github.com/Stonewizzard/mod/pull/142) · [#144](https://github.com/Stonewizzard/mod/pull/144) · [#172](https://github.com/Stonewizzard/mod/pull/172) · [#179](https://github.com/Stonewizzard/mod/pull/179)

  Follow water from the upper pool, over the lip and onto the piece. The receding crest now stays attached. Packed ice remains fixed. The 50-tick wash preserves the rolls and raises the supplied piece from 80% to 90%.

  [Wash](clips/134-0.mp4?raw=1) · [Contact](stills/134-3.png)

- [x] **33 · Optional water sound** · Keep B · Choice · [#178](https://github.com/Stonewizzard/mod/pull/178)

  Compare the current wash with the quieter splash. I prefer the second trial at 40% of the first trial’s volume. This mix is outside the preview.

  [the wash versus Preview 6](clips/180-2.mp4?raw=1)

- [x] **34 · Archive reveal** · Revisit selection interface later · Build · [#142](https://github.com/Stonewizzard/mod/pull/142) · [#145](https://github.com/Stonewizzard/mod/pull/145) · [#179](https://github.com/Stonewizzard/mod/pull/179)

  The lens moves to the chosen offer before focusing. Check the first and third positions. They are easier to distinguish before focus. A reveal replaces the eligible hidden roll.

  [Reveal](clips/135-0.mp4?raw=1)

- [x] **35 · Archive lock** · Keep · Build · [#145](https://github.com/Stonewizzard/mod/pull/145) · [#179](https://github.com/Stonewizzard/mod/pull/179)

  The die lands on the wax beside the component. The lamps settle before idle. The lock follows the selected roll. Check that the ending reads differently from reveal.

  [Lock](clips/135-1.mp4?raw=1) · [wax next to the tip](stills/135-4.png)

- [x] **36 · Optional Archive sounds** · Keep B for both reveal and lock · Choice · [#178](https://github.com/Stonewizzard/mod/pull/178)

  The separate listening test compares the existing operation with a softer seal cue. Decide on reveal and lock individually if they need different treatment.

  [the lock versus Preview 6](clips/180-4.mp4?raw=1)

- [x] **37 · A handle versus a head bridge** · Keep both positions, revisit water with 32 · Check · [#188](https://github.com/Stonewizzard/mod/pull/188)

  Compare contact in Bluefall and both Archive actions with the two shapes. Water briefly covers half the handle for about 0.4 seconds. The eight tested actions returned legal parts.

  [Matched contact clip](clips/97-0.mp4?raw=1)

- [x] **38 · One bridge through all three stations** · Keep · Check · [#191](https://github.com/Stonewizzard/mod/pull/191)

  The same part goes through Bluefall, Archive reveal and lock, then Bell B. The ring breaks, Kinetic battery disappears and Mining rhythm stays locked after moving slots. Personal XP stays at 25. The short edit omits walking.

  [17-second edit](clips/93-0.mp4?raw=1)

## Soul Willow and Far Kingdoms

- [x] **39 · Soul Willow deposit** · Revisit in game · Build · [#147](https://github.com/Stonewizzard/mod/pull/147) · [#148](https://github.com/Stonewizzard/mod/pull/148) · [#178](https://github.com/Stonewizzard/mod/pull/178) · [#185](https://github.com/Stonewizzard/mod/pull/185)

  A confirmed transfer pulses from the root into the working lamp for 24 ticks. Foliage partly hides the light. An unlinked rod and an empty repeat do not add XP. The actual bank credit is immediate.

  [Standing deposit and empty repeat](clips/186-2.mp4?raw=1) · [lantern](stills/186-7.png)

- [x] **40 · From a loose orb to a repaired drill** · Keep · Check · [#143](https://github.com/Stonewizzard/mod/pull/143) · [#185](https://github.com/Stonewizzard/mod/pull/185) · [#187](https://github.com/Stonewizzard/mod/pull/187)

  Follow the continuous walk. Seven banked XP becomes three, drill wear falls from 23 to seven, and the player keeps 27 XP. The neighboring-bed film is a separate follow-up on the same transaction.

  [Continuous walk](clips/85-0.mp4?raw=1)

- [x] **41 · Nether feed** · Revisit lava animation later, keep the rest · Build · [#147](https://github.com/Stonewizzard/mod/pull/147) · [#148](https://github.com/Stonewizzard/mod/pull/148)

  The rim drops, lava travels down the shelf and the source closes. Inspect the landing and the clear central gap. Wrong-side confirmation did not assign a permanent influence.

  [Nether](clips/136-0.mp4?raw=1)

- [x] **42 · End feed and result color** · Keep the indicator fix, rework the End animation later · Build · [#148](https://github.com/Stonewizzard/mod/pull/148) · [#166](https://github.com/Stonewizzard/mod/pull/166)

  The slimmer arc reaches the piece. The selected lilac light now holds until removal instead of turning orange early. The 50-tick operation still awards only one influence.

  [End](clips/136-1.mp4?raw=1) · [Earlier and held light](clips/261-0.mp4?raw=1)

- [x] **43 · How deep the offering sits** · Keep B for now, recheck after 41 and 42 · Choice · [#195](https://github.com/Stonewizzard/mod/pull/195)

  Original is on the left in each clip. I favor the smaller lift. It reveals more of the bridge while the tip stays partly recessed. The flush trial exposes the tip but makes a step in draining lava. Both trials are separate from 6.2.1.

  [Smaller lift](clips/49-0.mp4?raw=1) · [Flush seat with raised paths](clips/49-1.mp4?raw=1)

## Basalt Wyrm

- [x] **44 · Pour and first quench** · Revisit pouring and quenching effects later, keep the rest · Build · [#149](https://github.com/Stonewizzard/mod/pull/149) · [#161](https://github.com/Stonewizzard/mod/pull/161) · [#165](https://github.com/Stonewizzard/mod/pull/165)

  Watch the metal reach the mould and listen for the hiss as the tray enters water. The pour sound follows falling metal. Check the normal and fast settings. The accepted structure and chains are unchanged.

  [Normal cast](clips/138-0.mp4?raw=1) · [Spray](stills/174-3.png)

- [x] **45 · Closing the chain mid-pour** · Keep the fix, revisit effects with 44 · Build · [#169](https://github.com/Stonewizzard/mod/pull/169) · [#173](https://github.com/Stonewizzard/mod/pull/173)

  The tray pauses while airborne metal and spray finish falling. The fixed view shows the last metal and resumed flow. The camera operator is a real client. Some valve changes used a simulated second operator.

  [Earlier and revised quench](clips/241-0.mp4?raw=1)

- [x] **46 · Fast restart at the waterline** · Keep the timing fix, revisit particles with 44 · Build · [#175](https://github.com/Stonewizzard/mod/pull/175)

  Compare reopening just before and just after contact. The first case needs the splash. The second needs steam alone. At 44 ticks remaining the measured sound-to-droplet delay fell from about 2.25 seconds to about 115 ms.

  [matched retest](clips/245-5.mp4?raw=1)

- [x] **47 · Returning to a running cast** · Keep · Build · [#183](https://github.com/Stonewizzard/mod/pull/183) · [#187](https://github.com/Stonewizzard/mod/pull/187)

  At the same 35 ticks remaining, a stopped stream should return with steam alone while continuous flow still has falling droplets. History is limited to 32 ticks and 64 locations in that client world. A change the client never observed cannot be reconstructed.

  [Wyrm, 4 seconds](clips/73-1.mp4?raw=1)

## Gameplay checks and integration

- [x] **48 · Controls at standing height** · Keep controls, revisit text with 34 · Check · [#153](https://github.com/Stonewizzard/mod/pull/153) · [#164](https://github.com/Stonewizzard/mod/pull/164) · [#166](https://github.com/Stonewizzard/mod/pull/166)

  Native Survival controls were exercised from player height across the workshops. Some HUD text and rims obscure motion. The Bell placement block itself uses Creative. Filming cameras and supplied fixtures are QA conveniences.

  [Watch two angles together](clips/106-0.mp4?raw=1)

- [x] **49 · Paused work, reloads and ownership** · Keep · Check · [#154](https://github.com/Stonewizzard/mod/pull/154) · [#155](https://github.com/Stonewizzard/mod/pull/155) · [#167](https://github.com/Stonewizzard/mod/pull/167) · [#182](https://github.com/Stonewizzard/mod/pull/182)

  Two real players tested the cocoon and Witness Stone. Interrupted Moonfall and forge work used simulated operators and full block-entity reloads. Repeat claims and confirmation by another player were rejected. Listen for duplicated server cues after a reload.

  [Uncut 13-second take](clips/257-0.mp4?raw=1)

- [x] **50 · Worn pickaxe refits** · Keep · Check · [#146](https://github.com/Stonewizzard/mod/pull/146)

  Five sockets on a worn mixed pickaxe were refitted with codec reloads between strikes. Review durability, modifiers, provenance, XP and returned parts in the server test. No separate visual revision.

- [x] **51 · Survey Chart and excavation** · Keep · Check · [#150](https://github.com/Stonewizzard/mod/pull/150)

  An assisted approach on three world seeds yielded one pristine tip each after 55, 48 and 56 strokes. Wrong tool, full inventory, unload and duplicate collection were checked. This was a field test only.

  [Assisted approach](clips/357-0.mp4?raw=1)

- [x] **52 · Cold Vault restart and claim** · Keep · Check · [#151](https://github.com/Stonewizzard/mod/pull/151)

  Two actual clients and two dedicated server restarts. The same Smith persisted through warning and victory. A visitor was refused and the owner received one imprint. This is independent of the workshop build.

  [Two clients together](clips/358-0.mp4?raw=1)

- [x] **53 · Isolation of server tests** · Keep · Check · [#152](https://github.com/Stonewizzard/mod/pull/152) · [#168](https://github.com/Stonewizzard/mod/pull/168) · [#177](https://github.com/Stonewizzard/mod/pull/177) · [#182](https://github.com/Stonewizzard/mod/pull/182)

  Test fixtures could spill water or pillars into other tests. Review separation of the anvil, forge, fittings, firebox, collection rune and guardian checks. These edits concern reproducibility. Preserve the gameplay structures.

## Scope and merge readiness

- [x] **54 · Combined builds and final scope** · Keep 6.2.1 as the development starting point · Check · [#143](https://github.com/Stonewizzard/mod/pull/143) · [#163](https://github.com/Stonewizzard/mod/pull/163) · [#174](https://github.com/Stonewizzard/mod/pull/174) · [#184](https://github.com/Stonewizzard/mod/pull/184) · [#187](https://github.com/Stonewizzard/mod/pull/187) · [#193](https://github.com/Stonewizzard/mod/pull/193) · [#194](https://github.com/Stonewizzard/mod/pull/194)

  All seven parent links below were verified against the PR heads and GitHub commit comparisons. The 42-second montage is 6.1. The 14-route run was 6.2. The narrower 6.2.1 rerun covered the forge change and references. Leave the other PRs alone unless the user explicitly requests further action.

  [All nine workshops in 42 seconds](clips/124-0.mp4?raw=1)

  **Scope check against [Preview 6.2.1](https://github.com/Stonewizzard/mod/pull/194) · Baseline merged**

  At review close, [the combined changes](https://github.com/Stonewizzard/mod/compare/9bd94d0cfd1cfb11e4905e2ad513d495b3f627ad...e0440ecd1e2de12e376c6f89103fa6b38e9351e6) were 27 commits ahead of main and zero behind. All seven gameplay PRs were drafts. [#199](https://github.com/Stonewizzard/mod/pull/199) uses the exact tested snapshot from #194 and targets main directly. [#198](https://github.com/Stonewizzard/mod/pull/198) carries only handoff documents and media. The separate studies and outstanding decisions below require follow-up.

  **Merge verified.** The user approved merging the baseline into main. [#199](https://github.com/Stonewizzard/mod/pull/199) was squash-merged as [476456d](https://github.com/Stonewizzard/mod/commit/476456dc85880033887b390222a6ec15bfeafd3a) on 2026-12-26 UTC. The merged commit and e0440ec share Git tree `546afbf0da21d5b456e2a49737b2a545b2792f6a`. The [combined build](https://github.com/Stonewizzard/mod/actions/runs/51892705653) passed all 78 required server tests and produced the same JAR checksum recorded below. The [Minecraft client run](https://github.com/Stonewizzard/mod/actions/runs/51892705658) passed nine layouts, the gallery and the workshop yard. The branch-specific Spindle multiplayer job was skipped on #199.

  The [post-merge build on main](https://github.com/Stonewizzard/mod/actions/runs/51894092473) passed all 78 server tests, asset checks and client rendering. Its installable JAR matches the reviewed 6.2.1 SHA-256 below.

  | Area | In the preview | Decisions still to implement or revisit |
  | --- | --- | --- |
  | Cinderstamp, Bell and Grafting Engine · 01–18 | Cinderstamp still offers all three operations. The bridge seating and impact sounds are in. Bell B works after Creative placement. The Engine study runs on a forge transaction. | Keep upgrades on Cinderstamp. Check Survival access to the Bell for exclusive annulment and make the hinged Engine playable for exclusive extraction before removing either forge option. Use the chosen lens, bridge and tip positions and crosswise handles. Apply the Bell's propped bridge and tip and start the rune at the part. Revisit melting, pouring and particles later. |
  | Spindle Hollow and Soul Willow · 19–28, 39–40 | Flat pickup B, wrapping, shared XP, release and retry fixes. The skipped legacy descent is already present. | Restore angled pickup A with the existing wrap. Revisit repeat timing later and judge the Willow pulse and lantern in game. |
  | Moonfall, Bluefall and Archive · 29–38 | Moonfall’s three water landings and timing fix, wash, reveal and lock are in. | Add the softer Bluefall splash and Archive tap on reveal and lock. Keep the chimes. Revisit the water with 32 and the selection interface and instructions across workshops with 10, 34 and 48. |
  | Far Kingdoms · 41–43 | The lilac light holds until pickup. The original seat and rejected End arc remain. | Apply the smaller lift B to both parts. Rework the End transfer, revisit Nether lava and recheck contact after those edits. |
  | Basalt Wyrm · 44–47 | Pause, restart and return timing fixes are in. | Keep the machinery and timing. Revisit the pour, quench, steam and particles together. |
  | Checks · 48–53 | These cover controls, interruptions, refits, excavation, the vault and test isolation. Several runs used separate branches. | Retain these checks. Their approval does not put the separate PRs into the build. |

  Screenshots for the scope review show [Cinderstamp extraction in 6.2.1](clips/13-5.mp4?raw=1), [Bell B in the 6.1 montage](clips/124-0.mp4?raw=1) and the [separate Engine study](clips/219-2.mp4?raw=1).

## Build and limits

- Reference main was [`9bd94d0`](https://github.com/Stonewizzard/mod/commit/9bd94d0cfd1cfb11e4905e2ad513d495b3f627ad). The playable review is [`e0440ec`](https://github.com/Stonewizzard/mod/commit/e0440ecd1e2de12e376c6f89103fa6b38e9351e6) on [#194](https://github.com/Stonewizzard/mod/pull/194), branch `codex/cinder-seat`. Use only one mod JAR in a disposable Minecraft 26.3 world with NeoForge 26.3.0.77 and Java 25.
- The preview was built from `9bd94d0` → #143 → #163 → #174 → #184 → #187 → #193 → #194. The combined tree landed in one squash commit through #199. The other PRs overlap or remain separate. The Grafting Engine, alternate Bell stops and seats, Far Kingdoms seat trials, and extra Bluefall and Archive sounds are outside 6.2.1. Extraction remains on Cinderstamp.
- The [final build](https://github.com/Stonewizzard/mod/actions/runs/50981279058) passed 78 server tests. Its [client run](https://github.com/Stonewizzard/mod/actions/runs/50981278990) exercised the bridge and reference forge routes. The broader 14-route run was 6.2. The 6.2.1 JAR SHA-256 is `b3c0c9245919693218cef2ebcc605b9229e2cd3485dc0060ad00af10a11e82cc`.
- Last QA runs were [#162 at e4529f3](https://github.com/Stonewizzard/mod/actions/runs/50989261217) and [#197 at 336dbc3](https://github.com/Stonewizzard/mod/actions/runs/50989968257). Both passed. No interpolation change was made from the last Spindle trace. The only later Bell handle proposal is numerical. Its unfilmed transform is translate (0, 11.159667, −16.361287), rotate X 40°, then local Z −139°, size 16, with the trial rune offset of +0.75. The foot rests on a corner. No visual approval is implied.
- Preserve chosen designs, textures, mechanics, controls, costs and timing unless specifically requested. Use GPT-6.3 Astra with Ultra reasoning for any agent doing texture work, including review. For changes, require independent judgment on real game footage from player height and a second angle. Verify grip, contact, occlusion, state, cost, result and return to idle. Use GitHub PRs. Leave the independent geode [#136](https://github.com/Stonewizzard/mod/pull/136), First Scream and historical #101, #109 and #120 alone.
