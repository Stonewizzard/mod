# Linking a workshop to an Ancient Anvil

A Linking Rod records one destination. It carries no XP. Devices keep their own copy of the destination, so you can reuse the rod for several banks.

## Survival setup

Craft a rod on a diagonal. Put an amethyst shard in the top right and copper ingots in the middle and bottom left. Collecting amethyst unlocks the recipe. Any assembled [Ancient Anvil](ANCIENT_ANVIL.md) works, even Tier 0.

1. Use an empty main hand on the lower anvil body to deposit up to ten XP points at a time. Tier 0 holds 250 points.
2. Use the rod on the anvil. Check the short mark, coordinates and balance. Selecting a second anvil changes the rod. Existing devices keep their first connection.
3. Touch a supported device with the rod. For a portable item, hold it in the offhand and use the rod in the air. The passive rod never pays for an action by itself.
4. To disconnect, empty your offhand and sneak-use the rod in the air. Use the cleared rod on the device or with the portable item in your offhand.

The rod must be within 64 blocks of its selected core to bind. A connected device uses the bank only while the anvil is present, assembled and loaded in the same dimension. Keep the necessary chunks loaded through ordinary play. Replacing or moving a core requires a new selection and binding. A broken link cannot fall back to your personal points. Only explicitly unbound portable items use carried XP.

Anvils remain shared work surfaces. Players with build access to the bank and target can use them. The bank mark identifies a core and grants no additional permissions. Existing hammer recipes, payment order and rune sockets stay in effect.

## Experimental Lapis Mill

In Creative, take one **Lapis Mill**, two **Grinding Stones** and lapis lazuli. Place the stones on opposite sides of the mill along either horizontal axis. Empty-hand taps turn the arrows toward the offering. Bind the center to an anvil. Load one lapis, then tap the center with an empty hand. Stay within six blocks until the jaws close.

One lapis credits eight points at contact. The teal pulse shows the destination. A whole payment must fit, so even a 243/250 bank retains the lapis. Sneak and use an empty hand to recover an unprocessed gem. Removing the center drops any unspent offering. Interrupting the motion before contact leaves the gem available. A completed payment never creates a second XP orb.

The mill has no Survival recipe in this trial. Mining bonuses can copy placed lapis blocks. Each extra block could supply nine offerings or 72 points before costs. Test a second independent input or restrict that duplication before enabling production. Existing loot behavior stays intact.

## For pack authors and contributors

The logical server reads point values from the mod's local config under `runic`. Each accepts 1–40. The defaults are 8 for `lapisCredit`, 1 for `dispatchCost`, 4 for `windwellCost` and 2 for `threadSpoolCost`. The consuming prototypes live on separate branches. A transaction uses the same directional transfer budget as liquid XP ports. Forge discounts and bonus outputs do not apply.

Run the bank and mill GameTests at defaults. The `mill` native route supplies two empty anvils, an inward pair and a Survival inventory. It selects both banks and exercises the mill by actual clicks. The last check supplies the remaining 242 points directly to exercise refusal at capacity.
