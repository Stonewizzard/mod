# Rebuilding the ancient workshop

These are prototype assignments. Keep the Reconstruction Table, existing equipment, seven [component workshops](../component-workshops.md) and saved worlds usable. Try one complete interaction before expanding its recipes.

## 05 Equipment

[Wave 2 playtest, client captures and handoff](equipment-review.md) · The anvil trial and pacing model are on drafts #86 and #87. The matching finish below is still a proposal.

**First build.** Lay out five pickaxe components on the [Ancient Anvil](../ANCIENT_ANVIL.md). Try one recovered tip or bridge in its matching head position and four player-forged replacements. Give plain fittings predictable properties and no ancient rolls. Test a simple iron and copper recipe so the first discovery can see use. Strike to assemble. Place the pickaxe back on the plate beside a replacement, preview the affected slot and strike to exchange that piece. Return the old piece intact. Require a genuine recovered tip or bridge after every swap. Build the output from actual inputs and bypass bonus-output rolls. Commit the tool and returned part atomically, checking inventory space first.

**Art and integration.** Give forged pieces clean bevels and plain rivets. Leave excavated edges weathered and inscribed. Give each slot a library of distinct shapes, materials and surface patterns. Align only the joining edges so asymmetry survives. Aim for dozens of authored looks per slot over time. Count distinctive textures separately from possible combinations. Store stable shape and native finish IDs on components. Compose the five inventory and held layers at render time without generating a texture for every combination. Keep appearance separate from modifier odds. Give legacy items a stable fallback. 05 owns slot validation, assembly records and refitting. Read recovered records from 04 and pass detached components to 06. Keep forged fittings out of donor and distillation recipes.

**Matching finishes · proposed trial.** Preserve mixed parts by default. Melt three recovered Void pieces through 07, even three duplicate tips, to coat one pickaxe. Follow the actual shapes with a shared motif, such as a fractured violet seam crossing obsidian tips and bridge, a dark socket and matching grip wraps. Preview the full tool before applying. Save the cosmetic finish on the tool so a later refit keeps the theme. Keep each part's original art underneath. Removed parts carry only their native look.

**Judge.** Compare a mixed tool, its matched finish and the same finish after a refit. Verify identical stats, provenance and modifiers before and after coating. Record assembly and a swap in game. Compare the wildest combination and a restrained one in inventory, in hand and on another player. Check every join for gaps and overlap, confirm only the swapped layer changes and verify the same appearance after reload. Test all five slots across reload and a full inventory. Try removing the last ancient head piece. Each swap must conserve the original records, tool name, earned levels and ascensions, with zero duplicate returns or free repairs. Reject a mismatched part without cost.

**Later.** Extend to the shovel, then test a distinct katana silhouette and an armor fitting. Divide art by equipment family. Defer the modifier catalogue reorganization until these examples expose shared roles.

## 06 Modifier multiblocks

[Strength Vise trial, two pours and donor checks](workshop-review.md#strength-vise) on draft #88.

**First build.** Mount a target component in a vise and a donor in a ceramic cup. Turn a collar to select one shared revealed modifier. Show its name, effective strength before and after caps, and a clear donor destruction warning before a deliberate hammer strike. Consume one donor to transfer its stronger tier and raw value. T1 is strongest. Preserve target grade, quality, provenance and every unrelated roll. Follow [saved tier semantics](../modifier-value-tiers.md).

**Art and integration.** Animate a single molten thread crossing the channel from cup to vise. Synchronize the pour with the server operation. 06 owns preview and execution. Share donor validation with 07. Melting for a finish and extracting a modifier are competing uses of the same piece. Reject a stale preview after either action. Revalidate both items on strike. 05 handles reassembly. 12 owns future sculk corruption.

**Judge.** Capture a successful pour at arm's length and from across the room. GameTest two simultaneous users, a changed donor after preview, weaker tiers, locked or hidden selections and corrupted components. Require exactly one valid payment and zero changes on rejection.

**Later.** Sacrifice a donor to extract one chosen modifier for a compatible free slot. Keep random annulment as the risk of making room. Preserve ancient unveiling, the Restorer and current corruption. Separately prototype a still that distills scaling essence into a graduated vessel. Open a spout to bathe the selected piece and advance one grade along F, D, C, B, A, S. Leave strength untouched. Keep the current randomizer until comparison.

## 07 Alloying

[Casting Bench trial, dry bath and full cycle](workshop-review.md#casting-bench) on draft #89.

**First build.** Add an optional casting bench beside the [Ruined Ancient Forge](../RUINED_ANCIENT_FORGE.md). Place an Ancient Ingot and copper in a crucible over a contained lava source. Wait for the last solid fleck to disappear, tip the crucible into a connector mold and slide the tray into water. Lift the cooled blank by hand. All actions happen in world.

**Art and integration.** Show the meniscus rising, a glowing seam running along the mold and a steam plume shrinking as the piece cools. Pair the ready state with a ringing sound and raised latch. 07 owns heat, mold and quench state. 05 owns fitting behavior. Preserve ordinary hearth recipes and the free interaction face.

**Judge.** Record a full pour and quench without opening a screen. Interrupt each stage by unloading or breaking the bench. Account for one batch exactly, with no duplicate blank, erased ingredients or instant completion.

**Cosmetic trial with 05.** Melt one eligible recovered component into a single measure of its native finish. Show the donor loss and the resulting finish before the player tips the cup. Let the liquid run into a three-mark mold. Three matching measures coat one tool. Preserve partial fills across reload, reject mismatched pours without loss and prevent copying the coating back out of a refitted tool. Test interruption and concurrent claims. Keep bonus outputs and forged placeholders out of this route.

**Upgrades.** Let a first-time smith wait for clear cues. Try a geared tilt arm and a float valve to automate repeat pours and cooling. Offer a separate manual tempering lever for players who want to time the quench by the glow of the seam. A well-timed pull can improve the result. A miss produces the ordinary output. Compare all three routes on the same batch and ensure the assisted route saves actions. Apply this principle to the modifier workshop too.

**Later.** Try a bellows for hotter alloys. Compare a slow sand bed for durability with a packed-ice jacket for a fast cooling cycle that needs a second temper. Make each treatment visible in the metal grain.

## 20 Progression and economy

**First build.** Compare the legacy Sniffer route with the map and scanner hunt for a first usable pickaxe and one chosen upgrade. Include travel, time spent finding prerequisites, and a failed search. Separately measure the hunt for three Void pieces. Compare targeted sources with uniform drops as the texture library grows. Keep matching cosmetics achievable without requiring three specific slots or modifier rolls. Count excavations, debris, ingots, XP and hands-on minutes separately. The anvil alone costs 31 Ancient Ingots or eight four-ingot batches from scratch. Include that cost even if the player finds a perfect tip immediately.

**Evidence and integration.** 20 owns a reproducible seeded simulation and a timed Survival route. Pull actual weights from 15 and 04 and costs from 05–07. Compare fresh and established workshops. Capture the first working pickaxe and its changed behavior in game. Send balance changes to the owning workflow.

**Judge.** Report median and 90th percentile over at least 10,000 runs per route, including failed runs. Separate current legacy Sniffer drops from proposed specimen sources, simulated results from actual play, and debris spent outfitting the workshop from artifacts excavated. Test an initial hypothesis of a median within eight excavations for a usable pickaxe. Flag a route that requires a specific rare roll for basic utility, relies on a Creative-only station or profits from repeated salvage. Preserve artifact scarcity while testing alternatives.
