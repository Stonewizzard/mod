# Workshop station split

The [54 decisions](https://github.com/Stonewizzard/mod/blob/79b25f696b75a109741327b2c8d3a8e2028b1a27/docs/review/workshop/README.md) remain closed. Gameplay starts at [6.2.1](https://github.com/Stonewizzard/mod/commit/476456dc85880033887b390222a6ec15bfeafd3a).

## First review · One extraction at the Grafting Engine

**Player decision · Keep as shown for now.** Revisit visibility and modifier selection later. Make the Engine available in Survival and retire the overlapping extraction option on Cinderstamp. This is an unreleased mod. Prior downloads do not constrain the design.

The [hinged design](https://github.com/Stonewizzard/mod/pull/162) now runs its own extraction jobs. This review covers choosing a roll, moving it between two parts and picking up the result.

1. In Survival, [build the two pedestals and arch](../../workflows/workshop-plans.md#grafting-engine) around a Rune of Transfer. The Creative placement shortcut is still available.
2. Put a revealed, unlocked donor on the left rails and a recovered part with a compatible vacancy on the right. Use an empty hand on either seat to take its part back before starting.
3. With both hands empty, tap the left lit key to cycle the eligible donor rolls. Tap the right key to preview. Sneak-use that same key within 15 seconds to confirm.
4. The 50-tick job consumes the donor on completion. Take the result from the right rails with an empty hand.

The client check uses supplied recovered parts, assisted aim and native clicks in a disposable world. For a Creative controller run it with `CLIENT_QA_SCOPE=grafting xvfb-run -a -s '-screen 0 1280x720x24 +extension GLX +render -noreset' bash tools/client_qa/run.sh`. The first run uses 5 TPS for captures. The second runs uninterrupted at 20 TPS from a second angle. Both handle close-ups use Minecraft’s tick stepping after confirmation.

## Survival access

The hand-built Grafting Engine uses one Rune of Transfer, 58 Runestone, six clear Runeglass, two sluices, a dial, an intake and a valve. This implementation uses the same materials and same progression as Cinderstamp. One kit can be rebuilt as either station. Keeping both assembled takes two kits. No new recipe, power or extraction charge.

New extraction jobs start only at the Engine. The Forge upgrades shared rolls and still offers annulment without a donor. The Bell works in Survival once placed, but placing its temporary controller still requires Creative. Keep the annulment fallback until Survival players can build the Bell.

[Survival build screenshots](grafting-survival.jpg) show the last placement from player height, then a wider view of the loaded Engine. The client check stages the 69 surrounding blocks with commands and supplies a Rune of Transfer. The player in Survival places the rune through the open aisle using a native right-click. The second frame uses a spectator camera while the job is paused. Add `GRAFT_SURVIVAL=1` to the client command above to run this route.

The Survival route completed four transfers on the same assembled station. Two tips gained Fortune and Mining Speed respectively. A handle donated Mending affinity to a connector and a second handle received it from a connector. Each result preserved its original identity and quality 80, consumed one donor and recorded one action. XP stayed at 25. Its controls were at most 3.90 blocks away. The last construction click was 4.33 blocks from the player's eye.

## In-game check

[Phone screenshots of the Fortune transfer](grafting-engine.jpg) show selection, pickup, travel and contact. The camera stays at the player's position and turns from the left key toward the center after confirmation. The top of the lens leaves the frame at mid-stroke.

On Minecraft 26.3 with NeoForge 26.3.0.77, the first tip gained Fortune T2 [S] and the second gained Mining Speed T3 [D]. Each kept Aquatic T3 [B], quality 80 and the player's 25 XP. Each recorded one action. The farthest hit was 3.90 blocks away.

[Both crosswise handles](grafting-handles.jpg) show pickup from a donor handle above and landing on a receiving handle below. These are two separate Survival transfers with a connector on the opposite side. Both results gained Mending affinity T2 [S], kept Reinforced T5 [A], quality 80 and the recipient’s identity, and cost one donor and one action. The rails make the placement easy to read, though the gold grip covers the middle of the handle during contact. The two close-ups use fixed cameras and native tick stepping.

## Compatibility checks

The server tests load 6.2.1 save fields directly on both forge layouts. They resume an upgrade, a second-roll extraction and an already-paid annulment with two ticks remaining. Each must finish once without changing the original frame IDs. At the Engine, withdrawing and replacing an identical donor cancels a preview. A confirmed extraction survives an obstruction and reload, and the first empty hand can claim the finished part once.

Mining an Engine or Bell now checks the player's permission across the formed station before dismantling. The server suite models a boundary in both directions and checks that an allowed break still returns the original pair or the committed Bell result once. A separate disposable GameTest server moved the world border between the Engine controller and its outer frame with one tick left. Mining from either accessible side was refused. The frame, both inputs and the pickaxe stayed intact. This exercises vanilla interaction permissions. Third-party land claims were outside this check.

An Engine save with an unsupported foundry phase could wait forever for a heat or cooling control. Reload now clears that invalid countdown and leaves the parts available for pickup. The test covers both foundry phases and a normal extraction that resumes on its final tick.

### Multiplayer and saved worlds

Two Survival clients on one local server tested the Engine at 69cc794e. The second player could not confirm the first player's preview. The first player then confirmed it without another review. Both requested pickup on the same server tick after the 50-tick job. The second player got the marked tip with Fortune added. The first found an empty seat. One tip remained across the inventories and no drops appeared. XP stayed at 27 and 11. The test supplied the station, parts and aim and synchronized the pickup requests. Remote latency remains untested.

A separate dedicated server saved six working forges on 6.2.1 and reopened the same world twice on 7419911c. Each layout resumed an upgrade, extraction and annulment with 33 ticks remaining. The Bell resumed with 151. All seven finished once and kept their exact results through the next restart. A blocked Engine still had its two inputs and one tick left. Clearing the obstruction finished it. A second Engine kept the selected roll and refused the stale confirmation. All ten withdrawals succeeded once. This used a simulated Survival player, prebuilt frames spanning two chunks, an empty legacy controller fixture for the retired layout and clean shutdowns.

### Frame recovery at a chunk boundary

A server edit can remove a controller while part of its frame is outside the loaded area. The old cleanup could bring a neighboring chunk back mid-pass and leave the first invisible cell behind. With random ticks off that cell blocked rebuilding. In the reverse case, removing an outer piece while the controller was unavailable could leave a hole in a working station.

A fully loaded station still dismantles immediately. With a missing chunk the contents return immediately and the remaining frame waits for the controller chunk to tick again. A working station repairs a missing air cell only after checking the whole footprint. A solid obstruction still pauses work.

The dedicated-server check kept random ticks disabled, removed an Engine and a Bell controller with the far side unavailable, replaced a pending frame block at each with a stocked barrel and restarted before cleanup. After loading, zero stray frames remained. Both barrels kept all seven copper ingots and each station returned its marked input once. Two other stations lost an outer cell during the same test. Both recovered their full frames and kept their inputs. These were server-side edits in a disposable world. A bulk edit that removes every queued block can still leave remote pieces dependent on random ticks.
