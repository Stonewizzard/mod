# Runic workshop

See [Wave 4 recordings, prices and branch status](runic-review.md) for the playable trials. Keep the following design tests open where the review lists a gap.

[Existing forge runes](../FORGE_RUNES_IMPLEMENTATION.md) keep their structural slots, effects and recipes. A face mark, a freestanding formation and a portable item each have their own activation rules. All three can draw from one Ancient Anvil.

**Modpack test.** Give inscriptions, layouts and portable items equal design weight. Share the bank interface while allowing each branch to work independently. Test each with a manually funded bank and with the other branches unused. Then connect them and show what the combination adds. Check coexistence with other automation mods where available. Report exactly which integrations were exercised.

### Shared contract · owned by 16

- Select an anvil with a linking implement, then touch a face mark or formation center to bind it. For items, use the implement in air with the item in the offhand. Show destination, cost in XP points and availability before use. Provide explicit unlinking. Show distinct marks for nearby anvils.
- Validate dimension, position and persistent core identity on the server. Start with loaded targets in the same dimension. Check permission to link and use. A moved or replaced bank requires rebinding. Never force chunk loads. A stale link stays visibly broken.
- Linked devices spend only the selected bank's points. Unbound portable items use carried points from current level and progress. Existing hammer payment stays unchanged. Validate the action, simulate funds and commit once with the effect. A rejected action spends nothing. Preserve capacity, overfill and transfer budgets.
- Start with 16 and 08. Until the common service lands, test the others against a fixture. Keep prices provisional and configurable. Send measured costs to 20.

## 08 Face inscriptions

**First play.** Etch a Dispatch arrow on a barrel. Tap its rim with the stylus to send one item through that face into an adjacent barrel for one point. Sneak with the stylus to erase a single face. Later, an adjacent Tally mark could reserve the last sample of each item type for future study. Trial crop growth separately. Limit acceleration to machines offering an explicit safe operation.

**Build and art.** Own loaded-chunk attachment data, face selection, removal and rendering. Store up to six marks per host without occupying neighboring cells. Support ordinary barrel access. Show the arrow on the exposed face before adding the receiver, then trace its direction along the exposed rim when covered. Select covered faces from their visible rims. Use transactional NeoForge item handlers with 16's debit.

**Judge.** Show a six-face barrel after reload and a close-up transfer into a touching barrel. Test full targets, host replacement and repeated clicks. Reject stale marks, phantom items or charges on failure. One successful press moves one item and costs exactly one point.

## 09 Runestone layouts

**First play.** Build a Windwell to lift an excavator out of a pit. Face four carved rune blocks inward at the cardinal edges of a 3×3 floor around a linked center stone. Standing at the center and activating it buys one controlled ascent of up to eight blocks for four points. Require a clear shaft and a reachable landing ledge. Reserve global time changes for a multiplayer consent design.

**Build and art.** Own formation recognition, orientation and movement safety. Give 16 the same validator for its two-stone pattern. Keep forge bonuses and Vigilance separate. Carve curling vents, show a spiral rising to the landing height and close the vents on obstruction.

**Judge.** Record side and rider views. Test reversed stones, closed ceilings, an obstruction mid-flight, another rider and logout. Reject clipping, stranded riders, double debit or charges for a blocked start.

## 10 Portable runic items

**First play.** Carry a Thread Spool into winding caves. While held, remember up to 32 recent walkable turns for this player. Spend two points to retrace them in reverse with a private trail for 20 seconds. Stop at blocked paths or unloaded terrain. Clear history on dimension or holder change.

**Build and art.** Own route sampling and client visibility. Bind via 16. Leave field scanning to 01 and quest maps to 18. Wind copper around a split crystal. Animate a strand unwinding into directional stitches at floor height.

**Judge.** Capture a forked tunnel from two players' views. Only the user sees the correct branch. Test a broken link, empty history and a bound spool with a rich player but empty bank. Require zero charge on failure.

## 16 XP generation and storage

**First play.** Build a lapis mill with two inward-facing grinding stones around a linked offering slab. Crush one lapis lazuli into eight banked XP points on activation. Separately test routing one genuine XP orb to a linked collector. Keep collection and generation distinct in accounting.

**Build and art.** Own the shared contract and bank adapter. Test single-slab activation before wiring in 09’s formation validator. Show the offered gem between stone teeth, blue dust settling and a pulse toward the selected bank. A full bank leaves the gem intact.

**Judge.** Film the mill funding two Windwell trips or eight Dispatch transfers. Verify exact balances through reload, concurrent requests and same-position bank replacement. Race a player pickup against collection and count the orb once. With 20, audit lapis production against discounts, salvage and bonus crafts before Survival recipes.
