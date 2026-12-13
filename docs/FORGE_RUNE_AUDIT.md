# Forge rune audit — December 12, 2026

This audits the 22 implemented functional forge runes plus the structural Runestone of the Sky. Vigilance is a standalone future rune and is not part of this roster. Approved ingredient layouts are unchanged. Numerical balancing remains provisional.

## Findings requiring attention

1. **Nether/End Transmutation selection conflict — reproduced, unresolved.** With both domain runes installed, the default cobblestone recipes both match. Sorted recipe order selects `transmute_end`; the Nether conversion cannot be selected while both are active. A Nether Batching template stages the same cobblestone and does not override the matcher. Temporary workaround: remove the End Transmutation rune to make Netherrack. A player-facing recipe-selection mechanism is preferable to changing approved rune ingredients or silently changing the conversion recipes.
2. **Stacked XP discounts need a balance pass.** Efficiency, Specialization and sequence discounts multiply. For example, 50 Efficiency + 200 Familiarity + 100 matching Specialization at a 100-craft streak multiply XP by approximately 0.0045. That allocation fits the large workshop. Fractional prepayment correctly preserves sub-point prices, but such discounts can make XP almost irrelevant. No caps or balance changes were introduced during this audit.
3. **Not every rune benefits from unlimited copies.** Tempering intentionally reaches zero wear at 100. Transmutation and Invocation unlock a capability rather than scaling it. Expansion currently has no default recipe needing its additional sockets, although extra-input recipes work. This is a content/balance limitation, not evidence that those blocks failed to register.
4. **Third-party XP compatibility is not universal.** Standard NeoForge transactional capabilities are tested, including abort/commit and a shared directional budget. Export is this mod's tagged liquid XP, 1 mB per XP point. A pipe/mod with another XP fluid, conversion ratio or older API can require an adapter. No particular external pipe mod has been certified.
5. **High-tier survival progression remains incomplete by design.** Individual Ancient Crystals and Energized Ancient Crystals still have no survival acquisition path, as previously requested. Master Craftsmanship applies only to recipes opting into bonuses; Mutation only to recipes with a mutation outcome. Ordinary Runestone/recycling conversions are deliberately excluded from bonus yields.

## Defects corrected

- The Forgemaster dropped only one core: its loot used the legacy `functions` / `function` count format. Minecraft 26.3 expects an entry `modifier` with `type`. The table and its generator now use that format; the real death/drop regression requires four cores. This restores the intended one-victory supply for all sixteen Sky nodes.

- XP transactions through multiple ports kept separate rollback snapshots for the same bank. Aborting a transaction which both extracted and inserted could restore the snapshots in an order that retained speculative changes. All ports now use one bank-owned journal; the multi-port abort regression verifies XP and both directional budgets together.

- Standing transfers reserved their whole requested throughput before checking the player's XP or the bank. A player with three XP could consume ten points of the shared budget. An empty player could repeatedly reserve capacity without depositing anything. Transfers now reserve only the amount actually moved; regression checks cover partial, empty and full-bank conditions.
- Recounting an established 552-rune build reconstructed its entire socket set once per already-owned rune. Counting now validates same-owner members from the current survey and reuses other-owner socket sets within that survey. Ownership and tier checks remain intact; counts are never capped. Passive runes also skip unneeded ownership/socket reconstruction in their per-block ticker.
- Vanilla crouch routing could skip Grand Pattern interaction when the main hand was empty but the offhand held an item. Empty-main-hand packing now explicitly permits block interaction. A normal server interaction regression exercises a torch in the offhand.

## Per-rune coverage

Every functional rune has an actual paid hammer craft in `ForgeRuneIntegrationTests`: all reviewed ingredients, one output, exact configured XP debit and no leftover inputs. Every rune is also checked at working tiers 0–6. Below are the additional behavioral checks; a passing check does not settle the balance concerns above.

| Tier | Rune | Additional evidence and limits |
|---|---|---|
| 1 | Storage | Base capacity plus per-rune capacity; all 552 copies contribute; removal preserves overfull XP and pauses deposits; bank save/load. |
| 1 | Extraction | Standing deposit direction, partial/empty player, crouching speed, Conduit, Creative exclusion; committed/aborted pipe exports and shared budget. Native standing/spectator checks are separate from mock-player checks. |
| 1 | Input | Exact XP withdrawal to player, partial bank, standard pipe import, rejection of water/reversed direction, full-bank refusal without bandwidth loss. |
| 2 | Swift Forging | Minimum one swing; surplus copies continue increasing per-hit cost; actual combination with Efficiency/Deliberation; every count through 552. |
| 2 | Tempering | Actual hammer remains undamaged at 100; wear never becomes negative through 552. |
| 2 | Conduit | Actual player transfer increases with copies; crouching boost and shared import/export bandwidth remain enforced. |
| 3 | Restoration | Damaged pickaxe and enchanted/named Elytra; stored-XP payment, zero-XP pause, no overrepair, no overspend, preservation of non-damage components; refuses work while Expansion ingredients are staged. |
| 3 | Efficiency | Every count 1–552 still improves price; diminishing returns beyond 50; actual discounted hit and persistent fractional XP credit. |
| 3 | Expansion | Real additional input beyond thirteen; missing and stray ingredients reject matching; exact consumption; no default extra-input recipes yet. |
| 3 | Transmutation | Overworld domain recipe requires its own rune; unrelated runes do not satisfy it. |
| 3 | Nether Transmutation | Independent domain gate; overlapping default cobblestone conversion conflict reproduced with End rune. |
| 3 | End Transmutation | Independent domain gate; actual End recipe match; supported Mutation substitution. |
| 4 | Batching | Same-template buffers cooperate; different ready templates cycle fairly; exact ingredient conservation; unrelated item rejection; buffers/templates save/load. Actual chest ticks test filtered pulling, no auto-hammer and missing-template pause. |
| 4 | Invocation | Seal consumption, exactly one boss, existing boss refusal, missing-rune/blocked-space refusal without seal loss; actual boss death/drop test. Combat difficulty and art remain provisional. |
| 4 | Collection | Actual output extraction; full destination retains output; partial transfer exact; pending output save/load; actual chest delivery. |
| 4 | Deliberation | Additional swings and total-job discount; actual combination with Swift/Efficiency and fractional pricing. |
| 5 | Specialization | Matching category discounts, other category penalizes; selected template/category persistence and existing native template interaction coverage. |
| 5 | Familiarity | Repeated recipe streak increments; changing recipe removes discount; actual price responds to streak. |
| 5 | Alternation | Changed recipe discount; repeated recipe resets streak/removes discount. |
| 6 | Master Craftsmanship | 100 copies guarantee a complete extra batch; 128 output items remain as two collectible stacks; gated by recipe's bonus permission. |
| 6 | Grand Pattern | Exact required workshop/XP/input/fluid/crystal round trip; blocked space/container refusal, same floor restoration, Creative item consumption, collision/lava-safe relocation; occupied-offhand packing route. |
| 6 | Mutation | Supported recipe outcomes replace rather than duplicate the output; repeated actual outcomes include both ordinary and mutated results; unsupported recipes retain ordinary results. |
| Enables 5 | Runestone of the Sky | Existing saved ID and sixteen structural locations retained; boss-gated recipe remains; native 16px Sootstone/amber glyph family; Tier 6's sixteen unique beam targets unchanged. |

## Runeglass changes

Tier 6 now requires 25 matching Runeglass blocks instead of ordinary glass. Clear, tinted and all sixteen dyed colors retain their beam colors. Mixed variants fail the tier; the guide and builder retain the selected variant. Existing vanilla-glass lenses downgrade until replaced; no existing player blocks are automatically destroyed or converted.

Crafting table recipes:

- Eight clear glass around one blank Runestone → eight Runeglass.
- Eight Runeglass of any variant around one dye → eight of that dyed Runeglass.
- Four Amethyst Shards around one clear Runeglass → two Tinted Runeglass.

Runeglass recipes are tested through Minecraft's recipe manager, including recoloring. All eighteen placed variants recover themselves. The updated Tier 6 suite checks every variant, ordinary-glass rejection, mismatched colors, colored hammer pulses and exact builder inventory consumption.

`canopy_keystone` remains the registry ID for saved-world compatibility. Its display name is **Runestone of the Sky**. Sky and Runeglass source art/generators are versioned; native Minecraft screenshots are captured by the focused `rune-audit-glass` visual route.

## Validation records

Implementation commit `2c2f3e8` passed [all 48 required Minecraft GameTests, build, client-render checks and asset guardrails](https://github.com/Stonewizzard/mod/actions/runs/49042013500). The [native Minecraft window run](https://github.com/Stonewizzard/mod/actions/runs/49042013548) also passed, including standing Extraction, spectator exclusion, the complete Runeglass lens and its colored pulse. Automated server behavior, actual client interactions, static artwork checks and design/balance review are distinct evidence. GameTest mock players hard-code spectator status; that guard is verified with the real client rather than weakening production behavior for the mock.

## Native Minecraft captures

These are actual Minecraft window captures, with the new Runestone of the Sky and all Runeglass variants. The disposable pulse fixture holds the effect briefly for software capture; production pulse timing is unchanged.

![Runeglass variants with the Sky, Storage and blank Runestone blocks](images/runeglass-sky-gallery.png)

![The twenty-five-block Runeglass lens and matching Sky runes](images/runeglass-lens.png)

![The blue forging pulse through the Runeglass lens](images/runeglass-pulse.png)
