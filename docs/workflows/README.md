# Ancient Discoveries development workflows

Read [HANDOFF](../../HANDOFF.md) and [AGENTS](../../AGENTS.md) first. These are assignments and experiments. Check the live branch, open PRs and CI before claiming anything is playable. Start with one observable player decision in each area. Carry a promising interaction through to Survival where it works.

## Player direction

These preferences apply across the 20 workflows. The examples in the briefs are experiments. Check the interaction in game before expanding a whole family.

- **Workshop.** Weathered masonry, dark iron, warm bronze and small luminous runes. Expose the occasional working gear, axle or chain. Show the actual material traveling through the mechanism. Aim for the detailed movement and liquid flow of Create or Oritech, with original shapes and restrained effects. A player watching with the HUD off should know what went in, what is happening and when to act.
- **Scale and layout.** The video review showed how much work was squeezed into individual blocks. Spread workshop stages across distinct blocks with visible transfers. Keep small runic devices alongside larger arrays where the layout of player-placed rune blocks determines the effect. Blood Magic is a reference for building patterns. Try a second arrangement with the same pieces and show which rune breaks an incomplete pattern.
- **Exploration.** Maps and scanners lead to rare hidden sites. For advanced excavation, favor distinct prerequisites that give a creature or invention a real job. Mix in problems with several solutions and occasional signaled hazards or timed steps. Show the missing prerequisite early and preserve the specimen for a return trip.
- **Creatures and finds.** Favor strange, original extinct species with striking silhouettes and believable prehistoric movement. Look to Minecraft Dungeons for how a few blocky forms communicate a personality. Give each recovered part a lasting visual identity. Build a large, extensible library well beyond five textures per part. Let players keep eccentric mixes or melt down recovered pieces for a matching cosmetic finish. Trial three Void donors for one coordinated pickaxe. Keep cosmetics independent of power.
- **Progression.** Better machinery reduces routine effort. Optional skill upgrades can reward a well-timed action. Make each runic branch useful alone in a modpack. The first Forgemaster trial got a poor reception on video. Revisit the concept after hands-on feedback. Keep it manually placed and defer its sculk variant. Voluntary sculk combines costly power, changing appearance, mounting local danger and explicit warnings for permanent choices.

[Overnight results, current PR dependencies and test footage](morning-review.md)

## Work order index

| Area | Assignments | First shared test |
| --- | --- | --- |
| [Field archaeology](field.md) | 01 survey technology · 02 extinct creatures · 03 regional artifacts · 04 physical rewards · 15 acquisition | Find a banded specimen, read its layers, change tools and recover the piece once. |
| [Workshop](workshop.md) | 05 equipment · 06 modifier multiblocks · 07 metallurgy · 20 economy | Build a usable pickaxe around one find, improve one roll and swap a part without losing progress. |
| [Runic workshop](runes.md) | 08 face inscriptions · 09 rune layouts · 10 portable items · 16 XP and linking | Fund one useful action from an identifiable bank. Show what happens when the bank is empty. |
| [Lost civilization](civilization.md) | 11 Forgemaster · 12 sculk · 14 ruins · 17 teaching · 18 treasures · 19 sound | Follow a clue to the vault and read its danger even with sound off. |
| [Cohesion](#13-cohesion-and-integration) | 13 shared design, compatibility and review | Combine independent branches in a disposable checkout and report conflicts before review. |

Use `python3 tools/work_order.py 03` to print a standalone brief for the lead. Pass a role such as `judge` as the second argument for an independent review. The tool only reads files. Actual scheduling and GitHub state live outside it.

## Roles in each workflow

- **Concept** — Read the existing system and user decisions. Propose the smallest playable interaction, its cost and its place in progression. Reuse the work order where it holds. Label original proposals.
- **Implementation** — Own game rules and save handling. Test accepted and refused actions. Add recipes and generation to Survival once the cost, acquisition route and persistence work. Keep experimental access for unfinished features.
- **Texture** — Own art, models, movement and feedback. Coordinate pivots, faces and timing with implementation first. Split equipment art by family when helpful. Follow the repository asset skill. Compare with the existing collection and vanilla references in the client.
- **Integration** — Own shared registrations, generated sources, server authority and interaction with adjacent systems. Verify the exact combined changes and both client and dedicated server behavior. Report any temporary fixtures.
- **Judge** — Independently test the strongest reason a player might dislike or exploit the feature. Inspect the actual diff, tests and captures. Return a verdict with evidence, reproducible defects and a precise retest. Ask the owner for fixes and judge the new revision.

Use distinct agents for these assignments when available. Run concept before implementation and art, then integration, then independent judgment. Reuse people across unrelated work. Keep the judge independent of the work being judged. With limited capacity, queue the next assignment or combine delivery roles. Do not claim an independent pass for self-review.

## 13 Cohesion and integration

**Before work.** The overseer checks active PRs, picks a shared base commit and identifies owners for contested files. Call out conflicting decisions in the PR. Follow the player's latest choices and preserve current behavior where unresolved. Keep one owner per shared entry point, especially registries, translations, generated catalogs, QA scripts and the handoff.

**During work.** Use a clean worktree per independent branch. Use the exact prerequisite branch as the base for dependent work and link its PR. Pin the revision used for tests. Keep related art and logic in the same review. If another run is still working, take an independent assignment. Record work through draft PRs so it survives a new checkout.

**Before review.** Compare changed files across branches. Test a temporary combination locally. Check server startup, old saves, crafting and recovery after unload, permissions, multiplayer races and duplicates. Recheck the starting anvil cost, time to first useful tool and existing paths for modded worlds. Identify duplicate content and propose retirement only with a verified replacement and save migration. Keep the Corruptor, tables and prior equipment usable. Never auto-merge.

**Review record.** Include the following in each PR description. Make unresolved work obvious.

- Workflow IDs, tested commit, parent PR, owner and player-facing change
- Survival route or exact experimental entry point, materials, cost and expected result
- Automated checks and actual native evidence links, with capture names and reproduction steps
- Independent verdict, outstanding risks, next owner and dependencies

Use **revise** for a demonstrated defect, **unverified** for missing proof and **ready for player review** for passing evidence. Any save loss, exploit, unreadable action, missing rejection feedback or changed baseline without agreement blocks a pass. A positive judgment leaves the merge decision with the player.

## Shared technical agreements

- The server validates and commits one action. Recheck live inputs and permissions at impact. Failed actions leave resources and XP untouched. Track original identities across pickup, movement, reload, interruption and concurrent use.
- 14 owns where a site appears. 15 picks the source and family. 04 seals the outcome, modifiers, pose and size at origin. 03 persists those decisions and the versioned cuts. 01 reads them. 02 may change a condition on the same sample. No reseeding or second claims.
- 05 owns assembly and swaps. 06 works on recovered, detached parts. 07 provides materials and heat treatment. Keep grade, strength, quality, provenance and equipment progression distinct. Never use a generic fixed-output recipe to reconstruct a unique item.
- 16 owns anvil identity, bank authority and XP payment. 08–10 and 12 consume that contract. Keep established anvil hammer behavior. Defer FE integration. 20 verifies costs and checks for positive feedback loops.
- 11 owns the regular encounter before 12 experiments with its corrupted form. 14 owns location lookup. 18 owns the clue. 17 and 19 teach and reinforce what the player can actually do.

## Visual review

Keep the [asset rules](../../.agents/skills/minecraft-assets/SKILL.md) and inspect real Minecraft frames. Show a readable silhouette at play distance and a close view from another side. Compare idle, contact, release and rejection where applicable. Include movement clips for moving mechanisms and creatures. Check faces, pivots, support, occlusion, legibility under shadows and gameplay with particles or sound reduced. Reject clipping, ambiguous warnings, pasted-on textures, scale mismatches and effects masking the target. Verify matching shape, hit area and action. A passing asset audit alone leaves visual quality unverified.

Use the [native client workflow](../../.github/workflows/client-visual-qa.yml) and check the selected scope actually exercises this feature. Record the exact shot names. Keep full captures in CI and preserve compact in-game evidence for lasting decisions.
