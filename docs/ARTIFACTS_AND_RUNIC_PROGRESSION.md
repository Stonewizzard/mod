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
- Existing approved rune recipes and effects are not rewritten by this plan. The new utility layouts and block-face inscriptions are separate design problems from the 22 forge-specific runes.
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

**Keep the representations distinct:** a rune block, an inscription attached to an existing block face, a recognized layout of blocks, and the effect being applied. A linked utility layout is not automatically another forge-stat rune. Existing Storage, Extraction, Input, Collection and other forge runes keep their meanings until explicitly expanded.

### Linking and binding — proposed contract

Rune of Linking and Rune of Binding are working names suggested by the user, not finalized recipes or registrations.

| Connection | Intended purpose | Open choices |
|---|---|---|
| Layout/inscription ↔ anvil | A generating layout sends XP to a specific bank; a consuming layout draws XP from it. Inscriptions could use the same link, but their payment is still a proposal. | How players select the bank, distance, dimension, visible link state and sharing. |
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
| 0. Design foundation | Specimen contents, useful payoffs, creature theme/condition rules, XP source/sink examples, inscription attachment rules and metallurgy inputs/outputs. | The same example find can be followed from discovery to a useful outcome without a circular gate. | Removing current systems; exact economy numbers and art. |
| 1. Physical specimen prototype | One specimen, visible excavation, four existing tool roles and one Cruncher/Hardened treatment. | A player understands the material removed, how treatment helps, and how to recover one fixed find; progress survives moving/reloading. | Broad specimen/creature roster and permanent loot changes. |
| 2. Equipment model and one anvil path | Compare whole relics/parts; carry a chosen result's data into one anvil restoration/assembly. | The result has a desirable reason to use it, and the player understands components, quality and cost. | Replacing all gear, armor, Reconstruction Table retirement and workshop art. |
| 3. Linked XP loop | One explicit bank link, collection/generation example and practical consuming layout/item; a simple inscription is another candidate. | Earn → store → spend is visible and useful; unavailable/full banks and link changes behave understandably. | Huge utility lists and cross-dimension/chunk-loading assumptions. |
| 4. Expand the settled loop | More conditions/creatures/finds, appropriate weapons/tools, then armor and component-tampering multiblocks. | Expansion follows stable data and interaction rules rather than rebuilding the prototype for each addition. | Unrelated generic rune filler to meet tier counts. |
| 5. Forgemaster chamber | Locator, protected vault, normal construct fight and intentional progression links. | Guided discovery, a fair repeatable encounter and useful rewards work in a normal world; pack access is defined. | Endgame infection mechanics disguised as entry requirements. |
| 6. Endgame sculk | The alternate/side route, clear corruption choice and final Forgemaster variant. | Voluntary escalation changes play and earns distinct endgame rewards. | Silently replacing existing component corruption or forcing every player down the branch. |

The first useful XP ability may be prototyped alongside the equipment discussion once the banking contract is clear. The table is a dependency guide, not a mandate to finish every row before experimenting with any part of the next one.

Two additional tracks should be designed now but implemented after their dependencies are stable:

- **Lab-assisted archaeology:** equipment around a linked specimen support, probably using FE. Lower implementation priority until physical excavation and useful bonuses are proven. The basic power API is testable without a tech modpack; that alone need not push this to the end.
- **Advanced metallurgy:** define how new alloys will supply equipment, inscriptions or workshop equipment now. Build heating/quenching later, after those consumers are chosen. Do not wait until all their recipes are final before deciding metallurgy's role.

A simple directional item-transfer inscription is a recommended first cross-mod utility experiment, before general machine acceleration. It can prove face targeting, linking, cost and capability integration with a much clearer success condition. None of these experiments is authorized for implementation by the planning draft.

## 12. Implementation boundaries for later

Prefer data and shared operations that let us expand content without rewriting the block or item classes:

- **Specimen definition:** matrix/material, conditions, inclusion identity/shape and authored tool/treatment responses.
- **Specimen instance:** fixed find, provenance/seed, excavation state, treatment state, condition/quality and claim state, with explicit data versions.
- **Treatment definitions:** required condition, eligible helper/tool, visible transformation and resulting state. Do not encode every creature into the excavation renderer.
- **Recovered-find/equipment definition:** supported result family and component roles, separate from one station's slots or a fixed five-part layout.
- **Assembly/restoration operation:** validates actual inputs and preserves chosen component data. The existing anvil can host it without owning every equipment rule.
- **Runic layout definition:** shape/material rules, input/output role and effect. Keep recognition, linking, payment and the effect separate.
- **Inscription definition/instance:** stable effect ID, host position/identity and face, configuration, link and optional neighbor requirements. One block can own six face slots without becoming six new world blocks or replacing the host.
- **Excavation equipment:** a linked target and a declared bonus/energy requirement. Devices ask the excavation operation to apply a benefit; they do not mutate the specimen's mesh or reward record independently.
- **Metallurgy process definition:** ingredients, heat/process stages, permitted quench media and declared result. Keep material identity/treatment data independent from the forge's geometry and future equipment stat choices.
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
9. What powers an inscription, how do multiple faces combine, and what happens when its host moves or is replaced?
10. Which lab benefit complements hand excavation and creature treatments without making either obsolete?
11. Which first advanced alloy has a clear consumer, and what choice should heating/quenching add?

Additional user ideas are expected. Append or amend their topic section and the short summary; record whether each is selected direction, an open possibility or a recommendation. No later suggestion silently authorizes deleting the systems preserved here.


## 15. Runic inscriptions on existing blocks

### Selected direction

Players can inscribe a rune on a block face, with **one inscription per face and up to six inscriptions on one block**. These inscriptions occupy no adjacent block space: another block can be placed flush against an inscribed face. Adjacent inscriptions may eventually form synergies or prerequisites. The system should be useful with vanilla blocks and particularly valuable alongside other mods.

The user's initial effects are machine acceleration, directional item pushing/pulling and faster crop growth. Industrial Foregoing Souls' Soul Surge is an acceleration reference, not an assumed dependency or a promise to support exactly the same targets.

### Representation and interaction

An inscription belongs to the existing host block; it is not a thin separate block that consumes the neighbor's position, an item frame, or a replacement version of every modded machine. It should leave the host's block identity, inventory and ordinary operation intact. Normal block placement must continue to work beside it.

Recommended interaction: a deliberate inscribing action selects the exact face, displays the existing inscription and allows inspection/removal/configuration without stealing ordinary machine interaction. The inscribing implement, material cost, recipe and whether applying an existing rune item is involved are open. Existing forge-rune recipes do not automatically acquire a second function.

A covered face should not render through neighboring solids. Whether that inscription remains active, needs an exposed face, or needs a particular neighboring inscription is an effect-specific rule still to define. A face-to-face connection between two touching blocks can therefore be meaningful without a cable-sized gap. Inspecting or editing a hidden face also needs a deliberate interaction rule.

### First effects to design

| Effect selected in principle | Concrete behavior to settle | Compatibility issue |
|---|---|---|
| Push items | Candidate meaning: move items from the host inventory outward through the inscribed face. | Respect the host's extraction rules and the neighbor's sided insertion/filtering rules. |
| Pull items | Candidate meaning: take items from the block beside that face into the host. | Respect the source's sided extraction and the host's accepted inputs/capacity. |
| Crop growth | Improve growth of a defined plant target. Farmland supporting a crop is one possible host. | Decide host versus affected plant, which modded plants qualify, and harvest/replant behavior. |
| Acceleration | Increase useful work on supported machines/blocks. | A machine can use block-entity ticks, scheduled work, game-time checks or another mod's processing system; there is no automatic guarantee that extra ticks accelerate every machine correctly. |

Push/pull orientation above is a recommendation, not a selected UI or transport rate. Additional useful synergies remain open rather than filling a tier list prematurely.

**Recommendation:** use the earlier linked-anvil XP idea for inscription costs so useful machine improvements become another payoff for the workshop. The user has not explicitly chosen inscription payment, upkeep, range, tier or stacking. Do not silently convert these into FE-powered inscriptions merely because lab equipment may use FE.

### Combinations and balance

Decide whether different faces contribute separate effects, repeated effects add together, or opposing/neighboring faces establish special relationships. For example, an outward face and a matching receiving face could define a transfer connection; this is an illustration, not a required pair or an approved recipe.

The six-face model is the selected physical limit. No extra arbitrary inscription-count cap is proposed. Acceleration and growth still need chosen scaling/cost rules, an operational work budget and behavior for incompatible combinations. Extra machine processing should continue consuming that machine's own materials and energy when its normal rules require them. Paying inscription XP is not permission to manufacture free machine power or duplicate output.

Check interactions with XP generators and other accelerators. In particular, do not recursively accelerate the inscription/network manager, or accidentally create a loop where accelerated XP output pays for unlimited acceleration without an intended cost. This is part of designing a strong ability, not a reason to discard it.

### Persistence and code boundary

One candidate is saved per-chunk inscription data keyed by host position and face, with a renderer and shared effect manager. This can cover ordinary blocks without block entities as well as modded machines; storing data only on our own block entities cannot meet the goal. The exact storage strategy remains open.

Plan host lifecycle behavior before implementation: ordinary growth/state changes, breaking, replacement with a different block, rotation, pistons, modded moving structures and Grand Pattern relocation. An unrelated new machine at an old position must not inherit stale inscriptions. Whether inscriptions are recovered, destroyed or travel with a particular moved block is undecided; do not claim support for every mod's movement system automatically.

For item transport, prefer the loader's standard sided item capability and transactional transfers over editing a foreign machine's inventory fields. Acceleration will probably need supported target behavior, explicit compatibility adapters or configurable eligibility. Unsupported targets should be understandable to the player. Test a normal vanilla target first, then a specifically identified modded target; a passing generic API test is not certification for every machine.

## 16. Ancient creature design language

### Selected direction

The roster should feel prehistoric without being restricted to real dinosaur species. The Sniffer is the model: a fictional extinct animal with a strong silhouette, readable behavior and a natural place in Minecraft. Existing real prehistoric inspiration can contribute, but the mod should not become a collection of literal dinosaur replicas.

Recommended creature brief for each proposed species:

- A recognizable blocky silhouette and one memorable anatomical feature/behavior, rather than detail that only reads in a close-up render.
- A habitat, food/behavior and ancient ecological role that make it feel like an animal rather than an interchangeable processing block.
- A distinct excavation treatment or assistance role, with a visible reason that creature can provide it.
- A discovery/revival path compatible with the progression that needs it.
- A bounded, intentional interaction with a specimen, rather than value determined by breeding or mob population.

Names, species, extra biomes and the complete creature roster remain open. Preserve Sniffer/Cruncher identity while establishing a consistent family resemblance for new designs. Technology-assisted excavation should be designed alongside these roles; making every unique animal treatment a generic powered machine upgrade would undermine this direction.

## 17. Technology-assisted archaeological workspace

### Selected direction and inspiration

Place a specimen on a supporting excavation block, then arrange and link separate pieces of lab equipment around it to help excavation. “Excavation block” is only a descriptive placeholder, not the block's selected name. The arrangement/linking of Oritech's Enderic Laser around its Atomic Forge is a reference for the physical setup; it does not imply copying that device or adding an Oritech dependency.

FE/RF-style power is the user's likely preference, but the energy choice is tentative. The feature is lower priority than the core artifact interaction. Its benefits, device roster and exact arrangement are not settled.

Recommended interaction: keep the artifact as the same placed specimen above its support, make each device's selected workspace visible, and apply benefits through the shared excavation rules. Relocating the specimen or linking a device must not regenerate its contents or reset its progress. Range, line of sight, fixed sockets versus flexible positions, device counts and whether equipment can serve multiple workspaces remain open.

### Bonus ideas — not selected devices

| Assistance | Benefit to evaluate | Avoid undermining |
|---|---|---|
| Scanning/inspection | Better clues about inclusions, cover or conditions. | The purpose of inspection and discovering what is actually inside. |
| Stabilization | Safer controlled work or mitigation of a defined risk while powered. | Creature-specific treatments and all meaningful excavation decisions. |
| Precision guidance | Clearer work preview or a better stop before a protected surface. | Making tool choice irrelevant. |
| Controlled tool assistance | A chosen improvement to effective strokes or convenience. | Turning hand excavation into an unattended reward dispenser by accident. |

Whether any device actually removes material automatically is an open decision. Lab equipment should initially improve the core activity rather than force us to decide a complete automation system. Manual excavation remains the baseline available without another mod or an external power network.

Recommend treating creature help and lab bonuses as complementary axes: an animal may resolve a biological/material condition, while equipment improves information, control or the work environment. A late-game technological substitute for a creature treatment would be an explicit balance/design choice, not an automatic side effect of adding power.

### Power standard and realistic test scope

“RF” is still a familiar player-facing label, but on this loader the practical shared integration is **NeoForge Energy, commonly called FE**. That capability is included with NeoForge; accepting it does not inherently require adding a separate RF mod or installing ATM10.

The checked upstream **26.3.x** source exposes `Capabilities.Energy.BLOCK` using transactional `EnergyHandler`, with `SimpleEnergyHandler` available for a basic buffer. Upstream also has energy transfer tests covering insertion, extraction, abort and commit. This is the current API shape to investigate, rather than copying an older tutorial built around `IEnergyStorage`. Verify the exact dependency version when implementation begins.

A basic integration is feasible to test in isolation: a controlled source feeds the equipment, the equipment spends energy only under its chosen active-use policy, and benefits stop appropriately when power runs out. Check storage, limits, persistence, rollback and idle behavior without loading a full tech pack. Later, test one concrete generator/cable/machine combination on matching Minecraft versions before claiming compatibility with it. ATM10's particular mod versions do not establish 26.3 compatibility.

**Assessment:** basic power handling is probably not the dominant development risk. The specimen interaction, bonus semantics, placement/linking and visual clarity are larger design dependencies. Keeping the feature lower priority is sensible while those settle; postponing it solely because an RF connection would be impossible to test is unnecessary.

Source references checked 2026-12-13 (pinned upstream snapshot, not an implemented/tested mod integration):

- [26.3.x energy capabilities](https://github.com/NeoForged/NeoForge/blob/4dfee609dfebecf1200c29d5ef34674714955fb4/src/main/java/net/neoforged/neoforge/capabilities/Capabilities.java)
- [EnergyHandler contract](https://github.com/NeoForged/NeoForge/blob/4dfee609dfebecf1200c29d5ef34674714955fb4/src/main/java/net/neoforged/neoforge/transfer/energy/EnergyHandler.java)
- [SimpleEnergyHandler](https://github.com/NeoForged/NeoForge/blob/4dfee609dfebecf1200c29d5ef34674714955fb4/src/main/java/net/neoforged/neoforge/transfer/energy/SimpleEnergyHandler.java)
- [Upstream energy tests](https://github.com/NeoForged/NeoForge/blob/4dfee609dfebecf1200c29d5ef34674714955fb4/tests/src/junit/java/net/neoforged/neoforge/unittest/transfer/EnergyTests.java)

Open economy choices: who supplies power in a standalone installation, which equipment needs continuous versus per-action power, and whether any hybrid device uses both XP and FE. **No FE↔XP conversion is selected.** Keep XP as the established magical resource; do not accidentally make a generic tech generator replace the entire XP economy.

## 18. Advanced alloying and an upgraded Ancient Forge

### Selected direction

Expand alloying beyond the current Ancient Ingot recipe through an upgraded forge for metals. Heating and quenching are the user's initial process idea. Full implementation is lower priority, but its place in the rest of the mod needs planning now so it does not become a late, disconnected addition or force extensive recipe rework.

Preserve the repaired starter forge, its Ancient Ingot recipe, artifact melting and crystal-block processing. Its current no-menu fireplace interaction and black-to-white completion smoke remain unchanged by these notes.

### Define its place before building the whole process

Recommended division of responsibilities:

| System | Potential responsibility to design |
|---|---|
| Archaeology | Supplies ancient finds, knowledge and selected material discoveries. Not every valuable artifact needs to be melted down. |
| Upgraded forge | Produces chosen alloys or treated metal blanks through metallurgy. |
| Ancient Anvil | Shapes, restores/assembles and applies appropriate runic/equipment work. Its XP reservoir remains distinct from the forge's heat process. |
| Inscriptions and lab equipment | Possible consumers of advanced materials with a clear mechanical purpose. The actual recipes remain open. |

Choose one or two meaningful material uses before inventing a long alloy ladder: a fitting for a chosen equipment model, a required material for a particular inscription, or a component for an excavation device are candidates. The first advanced alloy needs a reason to exist beyond being the ingredient for the next alloy.

**Plan now:** where metallurgy joins the progression, what its outputs mean, and what later recipes may need those material categories. **Build later:** forge geometry, a broad recipe roster, all temperatures/media and automation. The current initial alloy remains a route to the first anvil; requiring an advanced anvil-only material to produce its own starter Ancient Ingots would create a circular gate.

### Heating and quenching — open process model

A candidate sequence is load an authored batch → heat into a readable process band → complete the required treatment → quench in an appropriate medium → collect the declared result. Heating and quenching might happen in one structure or use a separate treatment station; that is undecided.

Select the meaningful choice before adding complexity. Recipe suitability, temperature band, hold time and quench medium can support metallurgy, but we do not need to approve a full thermodynamics simulation or several new hidden equipment-quality stats. Whether treatment changes recipe output, a meaningful property or later forging options depends on the equipment model.

Give clear visible feedback: metal appearance, heat indication, sound/steam and an understandable ready state. Do not assume a narrow reaction-time minigame or irreversible material loss is required. The timing, consequences of incorrect treatment, ability to pause and progression of control are still open.

Quench inputs should be authored fluids/tags or other declared media so modpack fluids can participate. The current anvil fluid-basin concepts are useful references; those basins do not automatically become the forge's quench structure or have their present functions changed.

Fuel, heating method, fluid consumption, FE-assisted equipment and any XP role all remain open. Adding powered excavation equipment does not imply the starter or upgraded forge must become electrically powered. A player should understand what heat, electrical power and magical XP each accomplish when more than one is involved.

### Reuse and compatibility notes

`AncientAlloy` and `ForgeProcess` implement today's small set of reserved timed batches. Future stages should preserve the same useful guarantees: exact ingredients, understandable completion, no duplicate products on reload and a defined response to interrupted structures. Plan data-driven batch/process definitions and saved heating/quenching state rather than growing one special-case branch per metal forever.

The current forge shares `ReconstructionTableBlockEntity`. Eventually retiring the Reconstruction Table's gameplay role must not blindly delete that shared class/data identity and break existing forges. A later refactor needs an intentional compatibility path; none is performed here.

The larger metallurgy feature can follow the core excavation/equipment proof, but its material and recipe interfaces belong in the current design discussion. This preserves the opportunity to connect relic recovery, restoration, inscriptions and technical archaeology without committing to their entire implementation at once.
