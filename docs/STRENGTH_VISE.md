# Upgrade a modifier in the Strength Vise

Keep your best recovered component in the **left jaws**. Sacrifice a second recovered part in the **right cup** to improve one revealed modifier they share. The donor can come from a different slot if the modifier fits both. **The entire donor is destroyed**, including its other rolls. Leave valuable pieces at home until you are ready to make the trade.

## Build the vise

Pick up Ruined Forge Bricks for the recipe. Craft in this arrangement, then put the vise on another Ruined Forge Bricks block.

| Left | Middle | Right |
| --- | --- | --- |
| Iron ingot | | Flower pot |
| Copper ingot | Ancient Ingot | Copper ingot |
| Ruined Forge Bricks | Ruined Forge Bricks | Ruined Forge Bricks |

Use an Iron Forge Hammer for the final strike. Have both hands empty to turn the collar or retrieve parts. The vise is a shared work surface. Other players can take its contents or turn its selector.

## Preview and strike

1. Use the part to keep on the vise first. It seats in the jaws. Use the donor next. It sits in the cup. Only detached, recovered pieces can be loaded.
2. Right-click with empty hands. The collar advances to a valid modifier. Compare its **effective value on this component** before and after. The numbers after T are strength tiers. The letter is the retained growth grade. Turn again to cycle choices. To back out, sneak and right-click with empty hands. The donor comes back first, then the target.
3. With your other hand empty, **sneak and right-click with the forge hammer** within 15 seconds of your own preview. A standing click leaves both parts untouched. Changing the parts, another player turning the collar, or reloading the world requires a fresh preview.
4. At impact the donor is spent, the chosen roll changes and the hammer takes one wear in Survival. No XP is charged. Watch the molten thread reach the jaws. After the hiss, sneak and use with empty hands to retrieve the upgraded target. Breaking the vise before a strike returns both pieces. After a strike, only the improved piece remains.

## What changes

A stronger [value tier](modifier-value-tiers.md) has a lower number. T1 is strongest. The chosen roll adopts the donor's raw value and tier. The target keeps its grade, quality, identity, other rolls and artwork. Quality and caps matter. A roll that would already be capped on this piece gives no offer. Other equipped parts and earned growth can further limit the benefit on a complete tool.

An F–S **grade** controls growth as a tool levels. The planned scaling essence bath would improve that grade separately. Neither the vise nor the [existing workshops](component-workshops.md) require that future bath. Existing randomization, unveiling and corruption still work.

Keep corrupted pieces, locked donors and donors with an unresolved ancient choice out of the cup. A locked target roll cannot be selected. A zero-quality target needs restoration before a usable improvement can be previewed.

## Retest

Use `examplemod:strength_vise` in the GameTest server and `strength-vise` in native visual QA. The disposable client fixture supplies two pairs with shared Mining Speed and Fortune, a floor, a vise and hammers. Real inputs place and operate the vise.
