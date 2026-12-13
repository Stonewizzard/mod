# Field trials · 13 December 2026

> This page records the individual branch trials. See the [later combined tests and current revisions](morning-review.md) for follow-up results.

Two separate drafts build on [Badlands #82](https://github.com/Stonewizzard/mod/pull/82) at `e4d6bdd2547533ee1ab415e3cb70f69512191445`. All screenshots below come from Minecraft's native client. The fixtures supply cameras, tools and specimens. Placement, cuts and pickup use real player input.

## A left tip in three poses

On [#84](https://github.com/Stonewizzard/mod/pull/84) search Creative for **Pickaxe Find**. Each pose fits compact sandstone and broad Badlands clay. Clear the cover, then crouch and use the display with empty hands to collect the part. Mining the display gives the same result. Moving it earlier preserves the cuts.

| Compact · flat | Broad · upright | Compact · diagonal |
| --- | --- | --- |
| ![Flat left tip](../visuals/field/specimen-flat-complete.png) | ![Upright left tip](../visuals/field/specimen-upright-complete.png) | ![Diagonal left tip](../visuals/field/specimen-diagonal-complete.png) |
| [Halfway](../visuals/field/specimen-flat-half.png) · [Edge](../visuals/field/specimen-flat-edge.png) · [Second angle](../visuals/field/specimen-flat-oblique.png) | [Halfway](../visuals/field/specimen-upright-half.png) · [Edge](../visuals/field/specimen-upright-edge.png) · [Second angle](../visuals/field/specimen-upright-oblique.png) | [Halfway](../visuals/field/specimen-diagonal-half.png) · [Edge](../visuals/field/specimen-diagonal-edge.png) · [Second angle](../visuals/field/specimen-diagonal-oblique.png) |

Compare the cream tooth, bronze socket and turquoise channel with the [collected item](../visuals/field/specimen-flat-collected.png). The flat pose reads best. The diagonal profile looks shorter. Check whether its socket still feels long enough when shown beside the others.

**Survival trial.** Desert pyramid chests each have a 10% chance of an extra Uncommon Sealed Field Study. With four independent rolls, that gives about 34% per intact pyramid and a median of two pyramids to the first tip, before travel and excavation. This is a provisional test source. We dropped the initial table conversion because it let players sort unopened finds. Keep the table, Sniffer and geode routes intact when adding maps and rare sites.

## Hammer warning

[Safe preview on clay](../visuals/field/specimen-badlands-hammer.png) · [Risk over sand](../visuals/field/specimen-badlands-warning.png) · [Risk on the clay rim](../visuals/field/specimen-badlands-rim.png)

Drill the center of a Badlands face and hammer the same opening once. Aim at the clay lip to the left of the exposed sand in the screenshot. A second outline on the struck face accompanies the red preview when a blow would cost four condition. Different faces of one cell can reach different exposed material. Damage and reach are unchanged.

## Survey Stand

On [#85](https://github.com/Stonewizzard/mod/pull/85), craft the stand with three planks above copper, iron and copper ingots, then three stone bricks below. Place the Creative **Badlands Artifact** on top. Use a side with both hands empty. Switch sides to compare readings, or use the same side to fold it.

| After drilling once | Same cut under a roof | After three strokes |
| --- | --- | --- |
| ![Three dipped pins](../visuals/field/survey-overview.png) | ![Reading in shade](../visuals/field/survey-shade.png) | ![Turquoise pins at zero](../visuals/field/survey-clear.png) |

[Watch the probe turn and pins rise in Minecraft](../visuals/field/survey.mp4) · [Full row](../visuals/field/survey-full.png) · [First cut](../visuals/field/survey-cut.png) · [Uncut side](../visuals/field/survey-east.png) · [After pickup](../visuals/field/survey-empty.png)

Each pin reads the first continuous run of exposed dense clay in one column of the middle row, stopping at the center. The highest step means three or more layers. The row starts level on a fresh specimen. Its value comes after the first cut. Try following the dipped pins to decide where to drill again. An ordinary sandstone sample reads zero across the row. The stand is optional and has no inventory.

## Independent review

Both drafts passed visual review for player testing at 1280×720. The turquoise channel shows through the debris on all three early reveals. The double outline remains distinct on the rusty band, though the outer edge of the red area blends into the clay. Check that boundary while playing. The original stand caps measured about 1.8∶1 against the wood under the roof. Raising the minimum brightness on engaged caps brought brass to about 4.3∶1 and teal to 4.0∶1 in the same shot. The parked mechanism keeps its natural shadow.

## Checks and next steps

- **Finds ·** `e418000797cc4341305335fa6b419f909c8ac490` · [49 server tests](https://github.com/Stonewizzard/mod/actions/runs/49087287302) · [Native excavation](https://github.com/Stonewizzard/mod/actions/runs/49087287267). The server exercises all six layouts, including packing, reload, preserved modifier rolls, two claimants in one tick and 600 rolls each for pyramid and dungeon chests. The client recovered one tip in each pictured pose at full condition. The original control cleared 3,044 cells in 55 strokes and gave one Resonant Core.
- **Stand ·** `0bb8a8c587d4928e8e62ba3fc66d873f0e5ffe95` · [50 server tests](https://github.com/Stonewizzard/mod/actions/runs/49087619602) · [Native survey](https://github.com/Stonewizzard/mod/actions/runs/49087619596). Check the north face after 9, 18 and 27 cells, the untouched east face and retraction after pickup.
- **Together.** A temporary combined tree (`aae9d232c8060a63c291a118a8f36846681ebdbd`) applied cleanly. Catalog, assets and QA script syntax passed. A standalone Java geometry check with a direction stub compared all 16 pins on four sides and followed three drill cuts per side on the broad tips. An intact row disclosed no pose. Run both native routes on an integrated game build before releasing. The survey route takes priority when both paths change.
- **Pacing.** A simulated route picked the largest safe cut each turn, ignoring the underside. Compact flat, upright and diagonal took 32, 45 and 37 strokes. Broad took 55, 49 and 56. The last 1% on broad samples still took 15, 11 and 14 strokes respectively. Check the remaining-pixel cue with a player before changing any tool. Consider testing a late brush upgrade if chasing isolated grains feels repetitive.

## Equipment handoff

Workflow 05 can consume the existing `examplemod:pickaxe_left_tip` directly. Its `examplemod:recovered` record carries `ShapeId=examplemod:pickaxe_left_tip`, `NativeFinish=examplemod:bronze`, pose, crust, original profile, quality, score and stroke count. Read the sealed rolls via `ArtifactModifiers`. Preserve custom names and the whole component on swaps. The current assembly record copies recovery data, modifiers and customization, but does not retain every item component. Never derive the donor finish from an applied coating. A zero-quality physical tip remains eligible for restoration.

Workflow 15 can call `SpecimenTip.sample(seed, rarity, crust, pose)` once at the source. Give the resulting stack a neutral sealed name like the pyramid trial. Reuse that same stack through movement. Keep the ordinary core path for records without a pose. Leave scanner targeting to 01 and 14 once a site exists.
