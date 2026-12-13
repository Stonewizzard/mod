# Artifacts, equipment and runic progression — working design reference

Updated 2026-12-13. **Planning document, not a change to live gameplay.** The user is continuing to supply ideas. Treat the selected directions below as goals to develop, not authorization to remove the current implementations or finalize the unspecified details.

Read [the short direction summary](MOD_DIRECTION.md) first. Older feature documents describe current or historical implementations, not automatic decisions for this redesign.

## 1. Intent and decision status

**Selected direction** means the user explicitly wants that goal. **Recommendation** means an approach to evaluate. **Open** means a decision still needs discussion or a prototype. A particular creature, new rune name, tier, recipe, XP rate or reward is not approved merely because this document illustrates it.

The overall promise is a hands-on archaeology and ancient magic mod: uncover the work of a lost civilization, understand and restore it, rebuild its workshop, and use its knowledge. XP is a working resource for crafting and useful abilities. The civilization's fall to sculk connects the setting to a voluntary endgame escalation.

Earlier constraints still apply:

- Preserve all existing content for now. The Archaeology Table, Reconstruction Table, tools, weapons, modifiers, workshops, geodes, creature behavior, boss prototype, recipes and owned items continue to work.
- Workshop and archaeology progression should run alongside one another. They can exchange discoveries and materials without becoming one rigid chain that forces every activity for every upgrade.
- Sniffers and revived ancient creatures are important. No breeding or progression that rewards keeping large populations as production workers. Give each creature a recognizable role and useful player decisions.
- Multiblocks are important. Endgame players should feel they have rebuilt a substantial ancient workshop; the already-built anvil structure is an investment to give uses to.
- Loot and equipment must justify participating even when vanilla enchanted diamond tools or other mods provide good gear. Ore doubling or larger numerical stats alone do not resolve that concern.
- Preserve reasonable access in unusual world-generation/modpack environments. Guidance and alternative encounter access should avoid hours of unguided structure hunting; an alternative can preserve the challenge rather than bypass it.
- Existing approved rune recipes and effects are not rewritten by this plan. The new utility layouts are a separate design problem from the 22 forge-specific runes.
- Official Ponder only is the current documentation preference. Keep the book until compatible official support is established; this redesign does not depend on Ponder being available.

Terminology: **Ancient Anvil** is the current hammer-crafting structure and XP reservoir. **Ruined Ancient Forge** is the fireplace alloying structure. The user's broader “forge”/“workshop” vision can include both; do not inadvertently move the XP bank or tool assembly into the fireplace.

## 2. What exists and what is reusable

| Existing area | Current implementation worth retaining | Rework boundary |
|---|---|---|
| Artifact identity | `ArtifactProfile` seals seed, rarity, matrix and find; moving/reopening does not reroll the contents. | Add world placement without replacing this provenance contract blindly. |
| Excavation | `ExcavationStudy` stores a 28×12 board of depth/scar values, condition and strokes. The four tool roles, held-item behavior and existing tests are useful references. | This is a depth-map board, not an existing 3D voxel volume. Do not claim it can be copied unchanged into a world block. |
| Components | Excavation quality, rarity, matrix, original specimen and modifier information survive recovery and assembly. | The final component/whole-item model is open; preserve all old records while exploring it. |
| Reconstruction | `ReconstructionPattern` has a five-piece pickaxe and three-piece patterns for sword, axe, shovel, hoe, mace and spear. | Keep these items and recipes while testing a future anvil path; no decision that the new model must keep these counts. |
| Component workshops | `ComponentWork`, `AncientModifiers` and `ComponentCorruption` already separate operations from prototype stations. | Reuse their separation where appropriate; defer replacement structures and reconsider semantics only explicitly. |
| Anvil | Physical inputs, hammer work, recipes, XP bank, rune structure and guides exist. | A normal recipe currently creates a declared output item/count. Component-aware assembly would need to copy actual input data into the result, not discard it into a plain output. |
| XP transfer | Manual deposits, standing Input/Extraction runes and standard transactional fluid ports exist. | These transfer XP. There is no developed runic generation system or identity-based remote layout/item network. |
| Forgemaster | Invocation currently summons a prototype guardian, whose cores craft the Sky nodes needed for Tier 5. | A proper giant construct and protected chamber are future content; decide how Invocation evolves instead of deleting it. |
| Sculk | Infection prototypes and component finalization/corruption already exist. | Distinguish those systems from a new endgame corruption branch and boss transformation. |

The current rune audit also records a Nether/End conversion-selection conflict and strong multiplicative XP discounts. Expanding the XP economy should account for them, rather than treating current prices as a settled baseline. See [FORGE_RUNE_AUDIT.md](FORGE_RUNE_AUDIT.md).

## 3. Placeable, excavatable specimens

### Selected direction

Artifacts become specimens players can place in the world and excavate directly. Drill, hammer and brush remove visible material from the block, exposing an item, block or equipment component within. The magnifying glass helps players understand the specimen. This is physical excavation, rather than simply opening another table menu with the same board.

### Recommended first interaction model

| Tool | Intended interaction to prototype | Explainability requirement |
|---|---|---|
| Hammer | Remove a broad patch of substantial outer material; force near the find can be risky. | Show the affected patch and a readable risk cue before a costly mistake. |
| Drill | Remove a smaller, deeper/controlled patch for precise work. | The hit point, actual removed volume and stopping behavior must agree. |
| Brush | Clear loose cover and finish close to the find gently. | A harmless “wrong material” response should explain why thick stone is not brushing away. |
| Magnifying glass | Inspect matrix, conditions and likely inclusion location/outline. | Helpful clues, no damage and no mandatory wall of tooltips. Exact reveal strength remains open. |

Maintain tactile sound, particles and visible shape changes. A player should be able to pause, walk around the specimen and understand their progress. Untimed work remains the recommended starting point; adding physical interaction is not a reason to add a deadline.

**Open geometry choice:** a genuinely carved volume, several excavatable faces backed by depth, or a shell around an inclusion. A 16×16×16 voxel specimen is a useful technical prototype, not an approved production resolution. Six independent surface pictures can look promising but will fail if they disagree where two faces meet; test corners and access to recessed material early.

**Open completion choice:** expose the complete find and deliberately retrieve it; release it after a supported final action; or remove a surrounding matrix shell first. Prefer a clear completion signal and a deliberate single claim. Breaking a block with a normal pickaxe must not ambiguously destroy, finish or duplicate an unfinished find.

**Open failure/quality choice:** how careful work changes quality, how damage is communicated, and when salvage replaces an intact find. Current table thresholds and modifier multipliers are context, not automatically the correct rules for 3D work. Avoid turning voxel count into an obligatory clicking marathon.

### Specimen rules recommended for any prototype

- One specimen owns one fixed find and one excavation state across item form, placed block, save/load and creature treatment.
- Moving, breaking, replacing or rotating it cannot reset damage, regenerate material, reroll modifiers or claim an output twice.
- Define what rotation means for the find and excavation coordinates. Different faces still work on the same material volume.
- Two players can work on the same specimen without their actions applying to stale geometry or both claiming its find.
- Render the carved surface, target selection and work feedback consistently. Keep physical collision understandable; do not immediately require one collision box per tiny voxel.
- Condition/status and the result of the next action should be understandable through the world presentation, brief inspection and concise messages.

## 4. Conditions and ancient creature assistance

### Selected direction

A condition such as **Hardened** can prevent normal excavation until a Cruncher cracks the outer layer. Other ancient animals can remove other conditions or assist particular excavation stages. Creature involvement becomes part of understanding a specimen, not simply feeding an interchangeable loot-processing machine.

The proposed new role does not remove Cruncher's existing geode behavior yet. A replacement or coexistence policy comes after the new treatment is enjoyable and accessible.

### Recommended model

A condition is an explicit state with a visible cue, a discoverable response and a completed treatment. Creature treatment changes the same specimen; it does not replace it with a freshly rolled artifact. Different conditions can form meaningful choices without multiplying every modifier combination into a new item or block ID.

Illustrative possibilities, **not a selected creature roster**:

| Condition | Example assistance | Player decision |
|---|---|---|
| Hardened | Cruncher cracks the dense outer crust. | Treat first to make the specimen workable while protecting what lies within. |
| Root-bound | A future ancient grazer/digger clears entangled material. | Choose help for that obstruction rather than an extra general processing worker. |
| Encrusted | A future cleaning/soaking creature loosens a particular mineral cover. | Change the finishing method or make inspection easier. |
| Unstable/resonant | A future ancient creature steadies a specimen during treatment. | Preserve a difficult find with a different specialist. |

The user selected the Hardened/Cruncher concept; the other rows only illustrate how distinct roles might work.

Avoid the late-game incentive to keep a pen of 50 helpers. Prefer deliberate, bounded treatments on the specimen, after which a creature's essential role is complete. Multiple creatures should not repeatedly stack the same treatment on one specimen or multiply its reward. Creature count should not become the main throughput upgrade. A player-requested treatment on the specimen currently being examined is worth testing before any autonomous bulk queue. That would make animals field helpers rather than unattended factory workers. Scheduling several specimens, progression of treatments and whether any manual alternative exists remain open; no breeding or arbitrary new mob caps are proposed.

If a creature treatment is mandatory for a specimen type, obtaining that creature must be reasonably guided and possible before that specimen's required progression gate. Do not make finding the creature depend on the very find it unlocks. The revival/acquisition loop for additional ancient animals still needs its own design.

## 5. Equipment model before station replacement

### Selected direction

Tools and weapons should eventually be restored/built at the Ancient Anvil, and armor should share the archaeological foundation. The user has not decided the final equipment model. Keep the Reconstruction Table and everything it produces until that decision is made and a replacement is proven.

The first question is **what is inside the artifact and why is that find valuable?** Choosing a station layout before answering that would lock in the wrong equipment system.

| Candidate model — all open | Strength | Main risk |
|---|---|---|
| Several excavated role-specific parts, assembled into equipment | Preserves much of today's component customization and provenance. | Many nearly interchangeable drops, inventory clutter and a long wait for one missing role. |
| A principal recovered relic/body plus a small number of meaningful fittings | Fewer collection bottlenecks; each choice can change how equipment behaves. | Needs a clear difference between a body, a fitting and an ordinary upgrade ingredient. |
| Whole ancient equipment recovered, then restored/awakened at the anvil | Direct archaeology fantasy and quick payoff from a discovery. | Less assembly depth; can devolve into a generic item-upgrade machine. |
| A mix of whole relics and parts | Allows useful discoveries beyond gear and different specimen sizes. | Loot clarity and duplicate/unwanted finds need deliberate handling. |

No candidate is selected by this table. Compare the same imagined sword or pickaxe through these models before choosing one.

Equipment decisions needed before bulk implementation:

- Whole items versus parts, number of meaningful roles and whether those roles are interchangeable.
- How excavation quality changes the reward, without making one imperfect stroke invalidate a long investment.
- Which modifier, influence, revelation, lock, level and ascension ideas remain, change or become optional.
- The purpose of duplicates and unwanted finds, without creating a lossless XP/recycling loop.
- The balance of useful early gear, distinctive later abilities and long-term player attachment.
- What survives refitting, repair, further tampering or an eventual equipment migration.

### Proposed reason to care

Give ancient equipment distinct behavior, not only a higher mining-speed number. Possible benefits to evaluate include deliberate excavation/mining control, utility outside combat, an interaction with a supported runic layout, or a specialization chosen through recovered parts. These are categories for design, not approved abilities.

A player should gain something useful before completing the largest anvil tiers. A regular enchanted diamond tool can remain a valid general-purpose choice while ancient equipment offers actions and combinations it does not provide. Avoid demanding a complete ancient gear set to use ordinary workshop utilities.

### Future anvil assembly requirements

A future assembly process must preserve the actual recovered parts' information: identity, provenance, excavation result, selected modifiers and other applicable customization. Simply consuming those items in today's fixed-result recipe format would lose the feature's meaning.

Prototype one result with clear physical input positions, understandable XP/work cost and a deliberate collection step. Reuse the existing plate/hammer behavior where it fits. Do not redesign every tool, invent all armor part counts or remove old recipes as part of that first prototype.

## 6. The anvil as an XP source for useful magic

### Selected direction

Runes and layouts outside the anvil should do useful things and draw from its stored XP. Changing day/night is an explicit example. XP-powered portable items should also exist; they can use player XP and may be bound back to an anvil.

This gives the anvil three related jobs: restore/craft, store earned XP, and supply practical abilities elsewhere. Its size and upgrades should support capabilities players actually want, alongside equipment restoration.

**Keep three design objects distinct:** a rune block, a recognized layout of blocks, and the effect of that layout. A linked utility layout is not automatically another forge-stat rune. Existing Storage, Extraction, Input, Collection and other forge runes keep their meanings until explicitly expanded.

### Linking and binding — proposed contract

Rune of Linking and Rune of Binding are working names suggested by the user, not finalized recipes or registrations.

| Connection | Intended purpose | Open choices |
|---|---|---|
| Layout ↔ anvil | A generating layout sends XP to a specific bank; a consuming layout requests XP from it. | How players select the bank, distance, dimension, visible link state and sharing. |
| Item ↔ anvil, possibly through a Binding rune | Portable abilities can use an explicitly selected reservoir. | Direct versus anchor-based binding, rebind/unbind action, range and payment fallback. |
| Player ↔ item | An unbound item can use carried XP for an ability. | Whether binding replaces that source, permits explicit fallback or supports a selected mode. |

Recommended starting interaction: deliberately select an anvil, then connect the receiving layout/item. Show its linked bank and whether the connection is usable. Do not silently use the nearest anvil or charge an unrelated player's reservoir.

Recommended behavior to discuss: an unbound item uses carried XP; a bound item uses its bank and reports unavailable/insufficient XP rather than silently spending the player's levels. An optional player-paid fallback could be a visible setting/action. **This payment order is not selected yet.**

Use XP **points**, not an unexplained number of levels. Preview costs and pause cleanly when unaffordable. Generators pause when the bank cannot accept their output; consumers do not destroy an input or perform half an effect before payment succeeds.

### Candidate consuming layouts and portable items

These are an idea pool, not a promised content list or tier assignment.

| Candidate | Purpose | Design question |
|---|---|---|
| Day/night layout | Explicitly move the world to a chosen time. | Multiplayer consent/permissions, cooldown, dimension applicability and cost. |
| Local ward layout | A useful protected work area around an excavation/workshop. | What it affects and how visible upkeep/range should be. |
| Field return/tether | A portable, paid return to a deliberately prepared destination. | Safe destination, distance and whether it competes fairly with other travel options. |
| Survey/inspection implement | Locate or inspect a particular kind of find, site or effect. | How much it reveals without replacing archaeology or the Forgemaster locator. |
| Workshop-linked utility implement | A convenient field action backed by stored XP. | Pick one concrete action before making a generic magical multitool. |

Botania, Blood Magic and Thaumcraft are references for desirable abilities, physical structures and progression. They do not settle our recipes, resource conversions, item roster or network rules.

## 7. XP generation: define the whole economy

### Selected direction

Add runic means of supplying the anvil, beyond clicking/standing to deposit the player's XP. The source, transfer, storage and spending rules should be designed together.

A layout that gathers existing XP is useful, but it is **collection**, not new generation. Be explicit about the distinction so a player knows whether a layout creates XP, routes it, or converts a consumed resource.

| Source concept — proposed, not selected | Role | Main balance issue |
|---|---|---|
| Linked orb collector | Routes actual nearby XP orbs to the anvil. | Useful bridge to vanilla XP sources; one orb must not be credited both to a player and a bank. |
| Archaeological study/recovery layout | Produces a defined XP reward from genuinely completed research or recovery. | Pay for a real consumed/discovered specimen, not endless inspection, repeated placement or resetting one find. |
| Resource-fed generation layout | Converts a selected consumed input into XP through an authored process. | The input must have a real supply/cost; do not infer conversion values from every modded item. |
| Sustained world-condition layout | Produces XP while meeting chosen environmental conditions, possibly with upkeep. | Passive generation can be intentional, but its rate, scale and role relative to active archaeology need deciding. |
| Sculk-related conversion | Late-game or alternative generation linked to the setting. | Distinguish newly earned XP from XP already converted into sculk; do not credit the same source twice. |

Recommended first slice: one simple collection path plus one genuine generation concept, paired with one useful consuming ability. This makes the reservoir useful before an elaborate list of generators is built. Which generation concept comes first remains open.

Set provisional source/sink budgets before setting recipe prices. Compare normal play sessions: what does a specimen fund, how many useful activations can a player afford, and what does a larger workshop improve? Include ordinary enchanting and repair, so the mod does not simply consume all XP the player needs for vanilla.

Audit complete cycles: XP → crafting with Swift/Efficiency/Familiarity/Specialization → bonus outputs → salvage/transmutation/generation → XP. Discounts and Master Craftsmanship must not turn an ordinary repeatable conversion into unintended limitless XP. We can still allow deliberately designed passive sources without leaving accidental arbitrage loops.

Do not fix the economy with arbitrary rune-count limits. Existing count investment remains meaningful; tune curves, physical inputs, upkeep, effect value and source behavior together.

## 8. Component tampering and armor — deliberately later

The user wants artifact-tampering functions to become multiblocks, but explicitly wants foundational decisions settled first. Retain the existing prototype blocks and their operation classes.

After the equipment model is chosen, compare separate dedicated structures with modular treatments around a shared workshop. Existing unveiling, locking, restoration, influence, annulment, scaling and corruption operations can inform that design; we are not committing to seven large structures now. Inputs, outputs, irreversible steps and XP requirements must be clear before spending time on geometry and art.

Armor should reuse the same specimen/provenance, recovery, customization and anvil concepts where useful. Armor part count, slot-specific effects, set bonuses and whether it shares tool modifiers are open. Do not simply copy the current five-part pickaxe and its mining modifiers into four armor slots.

## 9. Normal Forgemaster, chamber and locator

### Selected direction

The Forgemaster should be a **giant forge construct**, encountered in a discoverable chamber with a trial-chamber-like appeal. The complex is overrun by sculk, suggesting the civilization fell to it, while a protected vault has kept the construct isolated. Archaeology should help players discover a locator resembling the role of an Eye of Ender.

This calls for an actual encounter identity, a readable arena and progression context, rather than treating the current iron-golem-bodied summoning prototype as final.

### Dependencies and access

The current route is Tier 4 Invocation → Forgemaster Core → Runestone of the Sky → Tier 5. Decide explicitly how the new chamber relates to it. A proposed future role for Invocation is unlocking/awakening the encounter or creating an access seal; an alternative encounter access method can serve unusual modpacks. Neither change is approved here, and the present summoning behavior stays.

Avoid a circular gate: the locator, chamber key and normal boss access cannot require a Sky node or other reward obtained only after defeating that boss. Ancient/Energized Crystal acquisition remains unresolved in current content; do not accidentally use a creative-only material to enter normal survival progression.

A locator should give actionable direction before players spend hours searching. Candidate acquisition: discovering knowledge/fragments through ordinary archaeology, then assembling a reusable or consumable locator. Exact acquisition, eye-like behavior, target selection, durability and whether it is consumed are open. Consider already-cleared chambers, multiplayer access and a world without the structure. An alternate access method should still require the encounter and its effort.

### Encounter design to work through

- Why the protected construct attacks or tests the player, and how entering/awakening it is communicated.
- A combat rhythm built around its giant forged body: clear attacks, recovery windows, arena interactions and phases. Specific attacks are not selected yet.
- Arena scale, fair access with different equipment, and avoiding an encounter that can only be fought with its own rewards.
- Persistence, repeat fights and multiplayer reward access, including what happens when an encounter is abandoned or the area unloads.
- Rewards that both serve existing workshop progression and open desirable possibilities. Loot quantities and combat tuning stay provisional.

The presence of sculk around a mid-progression vault is **environmental storytelling**, not a requirement to complete the endgame corruption branch before fighting the ordinary boss.

## 10. Sculk route and corrupted Forgemaster

### Selected direction

Sculk is a flavorful XP-related side/alternative route. Active sculk corruption progression should be endgame. The final boss is an intentionally player-corrupted Forgemaster, substantially harder than the ordinary encounter, opening the strongest endgame rewards. Gaia Guardian II is a reference for the importance of a deliberate second-stage challenge, not a design to copy wholesale.

Ancient Cities can supply archaeological context, clues and a later connection to sculk/XP mechanics. Discovering that lore early need not grant access to active endgame corruption. The specific city content is still open.

Keep an ordinary, useful workshop/equipment route worthwhile in its own right. “Alternative progression” should not secretly mean all earlier progress becomes useless until the player accepts corruption. Whether particular ultimate rewards exclusively require the corrupted encounter is still to be specified.

The player deliberately enables the harder encounter; it is not a random nearby-infection event that transforms someone else's normal fight. Two trigger concepts to discuss: prepare a corrupted access/awakening ritual before combat, or deliberately corrupt a normal encounter through a clear arena action. The exact timing, cost and failure behavior are open. The first activation must be achievable without requiring drops exclusive to the corrupted fight itself.

The hard version should change decisions, phases or arena behavior, not merely multiply health and damage. Its gains should be explicit before the player commits; decide which rewards are genuinely endgame and how repeat wins work. No actual boss mechanics, loot list or new anvil tier is approved by this reference.

### Keep different meanings of corruption separate

1. Sculk present in the world/chamber, potentially long before the player can use its power.
2. A specimen condition or active sculk treatment, if that is selected later.
3. The existing permanent component `Corrupted` finalization state.
4. A player choosing the corrupted boss encounter/endgame route.

They can eventually interact, but one existing flag must not accidentally opt a player into every other system. In particular, old component corruption does not authorize changing existing items or forcing a boss transformation.

## 11. Dependencies and staged work

Design the complete loop now; implement small, reviewable parts only after their decisions are settled. This order is a recommendation, not permission to start code in this planning task.

| Stage | Work to settle/prove | Completion criterion | Deliberately deferred |
|---|---|---|---|
| 0. Design foundation | Specimen contents, useful payoffs, creature condition rules, XP source/sink examples. | The same example find can be followed from discovery to a useful outcome without a circular gate. | Removing current systems; exact economy numbers and art. |
| 1. Physical specimen prototype | One specimen, visible excavation, four existing tool roles and one Cruncher/Hardened treatment. | A player understands the material removed, how treatment helps, and how to recover one fixed find; progress survives moving/reloading. | Broad specimen/creature roster and permanent loot changes. |
| 2. Equipment model and one anvil path | Compare whole relics/parts; carry a chosen result's data into one anvil restoration/assembly. | The result has a desirable reason to use it, and the player understands components, quality and cost. | Replacing all gear, armor, Reconstruction Table retirement and workshop art. |
| 3. Linked XP loop | One explicit bank link, collection/generation example and practical consuming layout/item. | Earn → store → spend is visible and useful; unavailable/full banks and link changes behave understandably. | Huge utility lists and cross-dimension/chunk-loading assumptions. |
| 4. Expand the settled loop | More conditions/creatures/finds, appropriate weapons/tools, then armor and component-tampering multiblocks. | Expansion follows stable data and interaction rules rather than rebuilding the prototype for each addition. | Unrelated generic rune filler to meet tier counts. |
| 5. Forgemaster chamber | Locator, protected vault, normal construct fight and intentional progression links. | Guided discovery, a fair repeatable encounter and useful rewards work in a normal world; pack access is defined. | Endgame infection mechanics disguised as entry requirements. |
| 6. Endgame sculk | The alternate/side route, clear corruption choice and final Forgemaster variant. | Voluntary escalation changes play and earns distinct endgame rewards. | Silently replacing existing component corruption or forcing every player down the branch. |

The first useful XP ability may be prototyped alongside the equipment discussion once the banking contract is clear. The table is a dependency guide, not a mandate to finish every row before experimenting with any part of the next one.

## 12. Implementation boundaries for later

Prefer data and shared operations that let us expand content without rewriting the block or item classes:

- **Specimen definition:** matrix/material, conditions, inclusion identity/shape and authored tool/treatment responses.
- **Specimen instance:** fixed find, provenance/seed, excavation state, treatment state, condition/quality and claim state, with explicit data versions.
- **Treatment definitions:** required condition, eligible helper/tool, visible transformation and resulting state. Do not encode every creature into the excavation renderer.
- **Recovered-find/equipment definition:** supported result family and component roles, separate from one station's slots or a fixed five-part layout.
- **Assembly/restoration operation:** validates actual inputs and preserves chosen component data. The existing anvil can host it without owning every equipment rule.
- **Runic layout definition:** shape/material rules, input/output role and effect. Keep recognition, linking, payment and the effect separate.
- **XP bank connection:** a deliberate bank identity rather than only a coordinate/nearest block. Define what happens when Grand Pattern moves an anvil, it breaks, or another anvil is placed at the old spot.
- **Encounter definition:** normal/corrupted variant, activation prerequisites, arena state, persistence and reward policy, independent from a fixed giant mob class or one world-generation location.

Do not represent every removed pixel as a separate world block or block state. A small saved volume and a cached surface mesh is one technical option. Update visible changes in bounded batches, validate actual tool reach/targets on the server, and measure the prototype before choosing production resolution. Separate client presentation from saved reward decisions so unloaded rendering does not change a find.

Keep networking and XP accounting centralized: two linked consumers must not spend the same balance, a broken link should not mint XP, and a generator must not both return its consumed input and credit the bank. Linking itself need not force-load chunks. Range, cross-dimension transfer and chunk loading are design decisions, not accidental consequences of remote access.

## 13. Compatibility and rollout

This planning change leaves existing gameplay, item IDs, recipes and saves intact. Future prototypes coexist with the current tables and workshops. No automatic conversions or recipe removals are approved.

Current 28×12 progressed specimens cannot be called 3D-compatible by changing a version number. Decide whether they remain usable at the old table, use a deliberate adapter or can be explicitly converted without losing effort; keep a legacy path until a migration is designed.

Preserve the original specimen contents and owned tool/weapon records. Do not reroll or downgrade existing gear to fit a new model. Decide migration only after the replacement has proven its payoff and retains important player investment.

When a prototype is authorized, verify its changed path rather than rerunning unrelated systems unnecessarily. Relevant future checks include carved-face targeting/corners, persistence, two-player actions, one-time recovery, creature treatment without rerolls or mob-count scaling, and actual data-preserving anvil assembly. For linked XP, check genuine source → bank → consumer behavior, full/unavailable banks, simultaneous spend, ownership and moving the anvil. Native in-game review is essential for the excavation feel and readable effects.

## 14. Questions to revisit and new-idea log

Prioritize these in discussion; they are not prerequisites for recording further ideas:

1. Is the common artifact reward a whole relic, a component, or a mix? What is the smallest satisfying first discovery?
2. What can an ancient tool/weapon do that makes it worth choosing over readily available alternatives?
3. How much of the current modifier/quality/ascension model should survive, and which parts feel like clutter?
4. How do players request creature help, and which treatments are mandatory versus optional advantages?
5. What should generate XP, what should be the first useful consuming ability, and how should a normal session fund it?
6. What are the initial linking boundaries and bound-item payment rules, especially in multiplayer?
7. How does the normal chamber encounter fit the existing Invocation/Tier 5 gate and unusual world-generation packs?
8. Which choices distinguish a voluntary sculk route from ordinary progression, and how is the harder fight knowingly activated?

Additional user ideas are expected. Append or amend their topic section and the short summary; record whether each is selected direction, an open possibility or a recommendation. No later suggestion silently authorizes deleting the systems preserved here.
