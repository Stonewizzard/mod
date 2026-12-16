# Pickaxe modifiers

Newly completed pickaxe parts roll modifiers once, on the server. Each part contributes `raw roll × its excavation score / 100 before growth`. A +10% mining-speed roll contributes +5% at score 50 and +0% at score 0. Assembly preserves every part's raw values, score, seed and catalog revision. The assembly's average score is informational and never multiplies the contributions again.

The five compatible pieces are the left tip, head bridge, right tip, connector and handle. Other equipment has no active modifier effects yet. Completed pickaxe-compatible finds remain usable below 60 condition; a completely ruined find still yields fragments. Existing completed/recovered parts retain their saved rolls, including previously empty records.

| Artifact | Modifier count | Extra-roll chances | Available modifier families |
| --- | --- | --- | --- |
| Common | 1 | none | speed, durability, Fortune, XP |
| Uncommon | 1–2 | 20% | adds magnetism, underwater and airborne recovery |
| Rare | 1–3 | 45%, 10% | adds Silk Touch chance and block reach |
| Epic | 1–3 | 65%, 25% | adds smelting chance |
| Legendary | 1–4 | 80%, 50%, 15% | all role-eligible families |
| Unique | 1–4 | 90%, 70%, 35% | all role-eligible families |

Every compatible piece gets one guaranteed roll. Extra attempts are independent and can all fail. Duplicate traits and multiple harvest traits (Fortune/Silk/Smelting) on the same piece are excluded. Different pieces have different family weights and options; magnetism is available on connectors and handles. Common pieces cannot roll Silk Touch.

Each modifier family now owns **weighted value tiers**, with its own number of bands and per-rarity weights. Common Mining speed is 94% T6 (+4–12%), 5% T5 (+12–22%), and 1% T4 (+22–40%), conditional on selecting speed. Legendary can roll every speed band, with better average strength. Higher artifact rarity no longer forces a fixed higher minimum value. See [modifier value tiers](modifier-value-tiers.md) for all speed probabilities, editable definitions, and save compatibility.

Each new modifier also rolls an independent **F–S scaling grade**, which controls its ascension and normal-level growth. Existing ungraded modifiers use B. See [pickaxe progression](pickaxe-progression.md) for the grade rates, exact formula, compatibility policy, and six Creative comparison tools.

## Influences

Only the Influencer can assign a permanent Nether or End influence to a recovered component. Ordinary tagged modifiers can still appear on uninfluenced pieces without assigning influence. Matching tags receive 6× family weight, neutral modifiers keep normal weight, foreign tags are excluded, and exclusive modifiers require matching influence. [Influence rules and editable configuration](influences.md) explain locks, permanent assignment, and the End-only Phasebound modifier.

## Component customization

Epic and higher artifacts can recover an obfuscated ancient roll. The [component workshops](component-workshops.md) provide fixed three-choice unveiling, permanent locks, annulment, scaling rerolls, terminal corruption, and restoration up to 120% quality. These actions apply to recovered pieces, not finished tools. Original extraction provenance remains saved; reconstruction copies the finalized component values.

## Effects

- **Mining speed:** multiplies native mining speed, including normal Efficiency enchantments.
- **Reinforced:** increases the assembled tool's native maximum durability. Unbreaking, repairs and Mending keep their native behavior.
- **Fortune:** adds fractional levels. A total of 1.5 uses Fortune I or II with equal probability per block. The combined native Fortune level is capped at III; existing higher command enchantments are never lowered.
- **Magnetized:** attracts the holder's recently mined block drops within the effective radius. It uses normal item motion and pickup, and does not pull arbitrary thrown items or other players' marked drops. Marking lasts 60 seconds.
- **Silk Touch:** uses the effective value as an activation probability. A 50% raw chance at score 50 activates 25% of the time. Successful Silk Touch takes precedence over Fortune and smelting and grants no mining XP. A normal Silk Touch enchantment remains unconditional.
- **Scholar:** increases the block's native mining XP. Fractional XP is stochastic-rounded so small bonuses retain their expected value.
- **Aquatic / Steady hands:** remove the indicated fraction of the native underwater/airborne mining penalty. Existing underwater mining attributes are respected.
- **Long reach:** adds native main-hand block interaction range.
- **Phasebound:** chance to insert each final mined-drop stack directly into the mining player's inventory. Full or partially full inventories leave the uncollected remainder in the world. Only matching End-influenced Legendary/Unique components can roll it.
- **Smelter:** chance to convert drops using native smelting recipes, preserving output counts and granting the recipe's XP. It does not run on a Silk Touch harvest.

Contributions add after per-part quality scaling. Aggregate caps are: +600% mining speed, Fortune III, 12-block magnet radius, 100% Silk/smelting chance, +200% durability, +300% mining XP, full removal of each movement penalty, +2.5 blocks of reach, and 100% Phase collection chance. These keep combined rolls bounded; caps can make a combined total grow less than linearly near its limit. Normal tool enchantments remain separate from part rolls. Virtual loot enchantments never alter the actual tool.

Fortune/Silk use native block loot generation. Ender Chest Silk Touch is supported; dynamic block-entity/container drops otherwise stay intact. Ability handling stays server-authoritative for drops, XP, Creative rolls and magnetism; speed and native attributes also work on the client for responsive mining.

## Creative testing

[Ancient Discoveries Testing](../README.md#creative-testing) includes 0/50/100-score variants of all five pieces, named **Random Test … [score/100]**. Each catalog entry is an unrolled template. Once a fresh copy enters the actual player inventory, the server assigns a new seed and rolls the **Unique** pool so every ability is available for testing. Each fresh grab is independent, including the zero-score variants. Tooltips show the raw roll and effective score-scaled value. Zero-score pieces have real rolls with zero bonus.

Moving a resolved piece, storing it, opening a UI or assembling it never rerolls it. Direct transfer of a still-pending Creative template to the table is resolved before assembly as a fallback. Use fresh artifacts of each rarity to test their actual tier restrictions.

## Balance configuration

`ArtifactModifierCatalog.java` contains the six artifact rarity entries, each family's independent value-tier list and per-rarity weights, and the per-part family weight maps. Edit these to add/remove options or rebalance ranges/counts. `PickaxeTrait.java` defines stable IDs, display units and aggregate caps. `PickaxeEvents.java` implements runtime mining/drop/pickup effects; `PickaxeModifiers.java` aggregates scores and growth and applies native components; `PickaxeTooltips.java` formats item information.

`Rarity.chances` specifies one probability per roll attempt; `[1.0, .45, .10]` means one guaranteed roll, a 45% second attempt and a 10% third attempt. Modifier value-tier weights and per-part family weights are separate. Pool iteration uses enum order so seeds remain stable across JVMs. Definition validation rejects invalid IDs, weights, ranges and duplicate entries.

`examplemod:part_modifiers` remains version 1 with catalog revision 6 and optional `Scaling`, `ValueTier`, and `TierRank` fields per roll. Existing records are never overwritten. `examplemod:reconstruction.Parts` retains each part's complete record. Unknown modifier IDs remain stored but have no active effect. Unknown tier IDs remain preserved; an existing known modifier keeps its saved value. Old untiered rolls remain untiered. Keep IDs stable and increment the catalog revision when changing future rolls; the data format stays compatible with existing saves.
