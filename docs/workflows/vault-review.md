# The Cold Vault

> This page records the individual branch trials. See the [later combined tests and current revisions](morning-review.md) for follow-up results.

[Watch the encounter with game sound](../visuals/vault/encounter.mp4) · [Sculk collar](#sculk-collection) · [Hammer lesson](#read-the-edge)

## Try the encounter

On [#98](https://github.com/Stonewizzard/mod/pull/98), use an empty test world with commands. The vault occupies 15 × 10 × 17 blocks and **overwrites the entire space**. Use the default rotation. Bring your normal melee gear.

```mcfunction
/place template examplemod:smith_vault 0 100 0
/give @s examplemod:vault_seal
/tp @s 7.5 101 15.3 180 10
```

1. Use the reusable Cold Vault Seal on the hammer stamp in the copper threshold. Only the challenger can fight or operate the vents. The exit stays open. Walk back outside to reset an unfinished fight.
2. The bellows expand. Six rows of grates lift and light toward you. Step off the three-block strip before the fists land. The last row gives 1¼ seconds at normal speed. Standing in the lane at impact risks eight damage before mitigation.
3. Return to the cooled grates and stand close to the smith. Hit the exposed construct from the ground. The doors stay open for three seconds. A side vent buys two extra seconds. Turn either one with an empty main hand during the warning or the opening, once per cycle.
4. Repeat until the smith bows. The first victory yields one commemorative Hammer Imprint. If inventory is full, make room immediately and pick it up at your feet. The spent chamber stays spent.

| Waiting | Raised for impact | Contact | Open core | Spent |
| --- | --- | --- | --- | --- |
| ![Dormant](../visuals/vault/dormant.png) | ![Raised fists](../visuals/vault/raised.png) | ![Fists on the floor](../visuals/vault/contact.png) | ![Open furnace](../visuals/vault/open.png) | ![Bowed](../visuals/vault/spent.png) |

The smith has 40 health, an eight-point cap per hit and half a second between accepted blows. This lets the test measure the opening even with strong modded gear. The trial needs playtesting with slower gear. A player can wait beside the same strip every time. Try a second, clearly signaled lane pattern before making the boss tougher. Keep the Tier 4 Invocation, four core drops and Tier 5 path intact. No vault generation, seal progression or sculk boss yet.

## Sound and movement

[Side vent](../visuals/vault/vent.png) · [Recovery cue](../visuals/vault/cool.png) · [Near](../visuals/vault/near.png) · [Far](../visuals/vault/far.png)

The server sends four original one-shot cues at ticks 0, 25, 50 and 62 from the start of the warning. Listen for a leather intake, straining metal, impact and a steam release. The wake, vent and imprint reference Minecraft sound events with their own subtitles. The raised fists, moving floor, low strike and bright open furnace carry the timing when muted.

## Sculk Collection

[Watch the collar recoil, send a stack and come off the rune](../visuals/vault/collar.mp4) · 14 seconds, silent

On [#100](https://github.com/Stonewizzard/mod/pull/100), use a **new, player-placed** Tier 6 Ancient Anvil with a Collection rune. Existing anvils without a known placer cannot be claimed by the first visitor. Use a test workshop and leave your older one in place.

1. Finding an echo shard unlocks the collar recipe. Put a shard between copper ingots on top, two sculk sensors around an empty center, then three copper ingots below.
2. Sneak-use the collar on a single accessible chest within 64 blocks of the anvil. Keep it loaded in the same dimension. Sneak-place the marked collar atop Collection. Ordinary automatic delivery pauses.
3. Have a finished stack waiting. With both hands empty, use the collar to inspect the price, count and destination. Sneak-use within ten seconds to send the stack for **32 bank XP**. An expired or changed order needs another inspection. A rejected transfer leaves the output in place. [Mine the collar](../visuals/vault/removed.png) to restore Collection.
4. The feelers curl red on refusal and stretch toward the chest on success. The heat gauges brighten for repeated use, then cool after a minute. Heat is visual only. Existing infection, the Corruptor and individual items stay unchanged.

| Refusal | Price and destination | Delivery pulse | Chest |
| --- | --- | --- | --- |
| ![Recoil](../visuals/vault/recoil.png) | ![Preview](../visuals/vault/quote.png) | ![Delivery](../visuals/vault/send.png) | ![Three ingots](../visuals/vault/delivered.png) |

The client fixture supplied the workshop, output and funding. It refused at zero, previewed at 40, then deposited three iron ingots and left eight bank points. The player kept all 48 carried points. The server also tested partial capacity, replacement chest, missing structure, save and restore, a second player and rollback. Compare the price with Dispatch before expanding the idea. A large stack may justify this cost, while a single refitted tool rarely will. Test protection mods and restored saves before adding area hazards or permanent infusion.

## Read the Edge

On [#99](https://github.com/Stonewizzard/mod/pull/99), search the Workshop Manual for **Read the Edge**. Both pictures below show cell 645 on one ordinary Resonant Core specimen with 189 pixels already cleared. The white outline marks the face. From the front the hammer would reach fragile material and cost four condition. From the side it clears four more pixels safely. The award requires an accepted safe strike with a risky alternative face. Looking alone earns nothing.

| [Manual at scale 2](../visuals/vault/guide-2.png) | Front | Side | After the side strike |
| --- | --- | --- | --- |
| ![Cutaway at scale 3](../visuals/vault/guide-3.png) | ![Four-point risk](../visuals/vault/front.png) | ![Safe side](../visuals/vault/side.png) | ![Award at 100 condition](../visuals/vault/awarded.png) |

The client reproduced a change of face. It leaves open whether an unchanged face can ever flicker red. Keep the hammer, drill, preview and rewards unchanged while investigating reports.

## Verification

| Draft and tested revision | Parent revision | Server and client runs |
| --- | --- | --- |
| [#98](https://github.com/Stonewizzard/mod/pull/98) `f6eba74` | main `aef403ec61f07a92443e5aaec6f96dffc767c855` | [Build](https://github.com/Stonewizzard/mod/actions/runs/49118062278) · [Native vault](https://github.com/Stonewizzard/mod/actions/runs/49118062322) |
| [#99](https://github.com/Stonewizzard/mod/pull/99) `e68ee76` | main `aef403ec61f07a92443e5aaec6f96dffc767c855` | [Build](https://github.com/Stonewizzard/mod/actions/runs/49117942997) · [Native lesson](https://github.com/Stonewizzard/mod/actions/runs/49117943027) |
| [#100](https://github.com/Stonewizzard/mod/pull/100) `5fba069` | [#90](https://github.com/Stonewizzard/mod/pull/90) `2cddb5e48343fc4c49f5e19da9175cf7811d5214` | [Build](https://github.com/Stonewizzard/mod/actions/runs/49118421819) · [Native collar](https://github.com/Stonewizzard/mod/actions/runs/49118421698) |

The video pairs the 10 fps window capture with the same client's OpenAL recording, aligned at the second impact. It includes camera changes between trials. The first sidestep and return were real movement inputs. The player cleared the lane by tick 36 of 50, stayed at full health and landed a counter for eight. The vent extended the opening to 100 ticks from 60. The next tests took readings at about 12 and two blocks, deliberately took a hit, then retreated mid-warning. The smith returned to 40 health. The retry took two openings and awarded one imprint. A second seal use awarded nothing.

From the recorded mix, the distant intake and groan measured about 11 dB quieter than their near counterparts, using correlation against the original samples. Six completed warnings produced six matching impacts. One further warning was interrupted after its intake. The current one-shot may finish after interruption. There is no repeating sound. This recording checks relative levels on one client. Compare loudness against the Cruncher in a normal workshop before tuning.

Server tests use simulated challengers and entity save data for competing activations, retreat, interruption, full inventory, claim protection and reload. The room stays open. A real restart, two connected clients, a combined game build and modpack protection checks remain open.

**CI notes.** On an earlier #100 revision, one randomized test setup failed during collar fitting. The test now centers the workshop and chest in separate chunks and reports distinct errors for placement, consumption and activation. The exact earlier cause was inconclusive. On the revisions above, the first #99 build reported Cruncher pathfinding at tick 920 and the first #100 build reported an Invocation guardian at tick zero. Both passed unchanged on rerun. The three builds passed 51, 50 and 52 required tests respectively. All three native client runs passed. A dry integration check on the gameplay branches passed generation, 62 sprite checks and six pacing tests.
