# Independent geode review

These are first-pass playtest grades for [#107](https://github.com/Stonewizzard/mod/pull/107). **A** means the rock teaches a distinctive decision in play. **B** means the mechanic works but needs a clearer cue or a longer payoff. **C** identifies a specific issue to fix before Survival. The grades cover the excavation, including a prepared animal interaction where applicable. The [three future creatures](regional-geodes.md#creature-pass) are still represented by a Creative hand action.

I checked the [first fifteen in Minecraft](https://github.com/Stonewizzard/mod/actions/runs/49150224720), including the side vent and nest preparation, and compared each rule to its visual cues. The route checks below are simulations. A legal solution does not establish that the puzzle reads well from the ground.

## First fifteen

| Geode | Grade | Feedback to the builder |
| --- | --- | --- |
| Salt | C | Dissolving one face feels different. On an angled ledge the brush removed 254 other cells and missed its target. Include the aimed grain. |
| Shale | A− | Pale seams predict the direction of a useful split. Keep the drill as the precise alternative. |
| Mica | B+ | The pink rosette guides the eye inward. Keep a bright moving edge so the second flake teaches the order. |
| Faulted | B | The four gold keys are easy to read. Carry a visible fissure down each side so even a low viewpoint shows the plate release. |
| Frostbound | A− | Walking around the block pays off. A single side vent visibly opens a wedge of the roof. Preserve the four separate approaches. |
| Riverbed | C+ | Four ordered brushes repeat Mica in straight lines. Let the player choose a bank or change sides as the current moves. |
| Amber | B | Two raised gold strips frame the resin. Show an exposed thread when the Sapwing can land. |
| Basalt | A− | Choosing which pillar to cool and when to switch tools is strong. Keep the silver collar distinct from the dark rim. |
| Cinder | C+ | The crater is memorable but one hammer and one drill end the whole puzzle. Give the rim two opposing vents. |
| Whispering | A− | The blue note and three heights work without sound. Give each correct strike its own ascending pitch. |
| Brood | C+ | The cutaway after the coil is satisfying. The rim hides the initial gold target from the front. Cut a notch or run gold seams toward it. |
| Mirror | B+ | Paired bores change the drilling plan. Signal a successful far-side cut with an audible response. |
| Orbit | B+ | A side tap stays local while a top hit can carry risk around a corner. Keep the combined red preview even on a locally safe hit. |
| Void | A− | Brushable islands interrupt bores throughout the dig. Keep wide strokes from tunneling through mint rock. |
| Starfall | B− | Three bright posts work as clear targets. Sharpen their points to read as stars when seen from above. |

## Ten more Overworld geodes

| Geode | Grade | Feedback to the builder |
| --- | --- | --- |
| Reeded | B+ | Yellow tubes reward drilling straight down. Show a worked tube against an untouched neighbor. |
| Coral | B | Finding the two pink tips on opposite sides changes how players approach the block. Keep the lower fan intact until a tip releases. |
| Honeycomb | B− | Staggered pockets sustain the tool choice. The first trial needed 26–27 honey sweeps before ordinary dust. Try joining neighboring pockets to keep one brush viable. |
| Tufa | A− | A single pore produces real crossing bores. Describe crossing tunnels in the clue because existing air and sand can shorten the six paths. |
| Dripstone | B− | Knocking an overhang loose feels physical. Just 16 neck faces had a straight side approach on a fresh sample. Widen the strike zone. |
| Bog | B+ | A low outlet drains the basin and changes the job. Keep the explicit instruction to brush the drained mud. |
| Petrified | A− | Alternating grain rewards reading the strata throughout the excavation. Preserve an end-grain cue as each face recedes. |
| Fulgurite | B | The hammer can follow a lightning branch deep into the stone. Give a major discharge a distinctive sound. |
| Lodestone | C | The side bore bent toward unmarked edges. Always preferring the drill took 384–395 drill actions with 256 starting durability. Mark the poles and preserve some straight cutting. |
| Mycelial | B− | Matching spores to a cap is legible but resembles the ice vents. Tear out a connecting stem as the cap comes free. |

## Revision checks

The builder fixed Salt’s ledge selection, gave Riverbed alternating banks, split Cinder into independent halves, and cut a sightline to Brood’s target. Faulted now cracks down the sides. Amber exposes a ready cue, Basalt reveals a silver collar, Whispering plays ascending notes and Starfall has pointed arms. The Orbit test covers an apparently safe strike where only a remote echo threatens the find. Void blocks attempts to drill through protected islands.

In the second batch, high Honeycomb pockets now drain lower pockets. Hammer-first routes used 35–47 brush actions, down from 49–56. Dripstone went from 16 to 24 neck faces with an unobstructed side approach. Lodestone adds a magnetic fork to the normal bore and keeps pole-side drilling straight. The same drill-first routes used 189–203 drill actions, down from 384–395.

I ran a separate Java simulation of the revised excavation rules with three tool preferences across all three poses for each geode. All **225 routes** finished at 100% condition using just the top and sides. The 38,999 strokes matched their previews. I also checked 293,346 fresh face and tool combinations. Every nonempty preview included the aimed cell. These checks used the production volume rules, simulated directions, periodic cut-mask reloads and the three helper releases. They exclude travel, wear limits, player reach and creature AI. The counts describe these routes only.

### In-game follow-up

I reviewed the [updated Minecraft gallery](https://github.com/Stonewizzard/mod/actions/runs/49151365299) at `20b3f45`. All 25 shells were placed. The Frostbound vent removed 210 cells and the Reeded bore removed 186 with condition intact. Brood’s gold channel now leads directly toward the recess. The Riverbed target is a small turquoise corner, the Bog outlet stands out and Lodestone’s red poles frame the path clearly.

I would retest **Dripstone** first at player eye level. The necks are wider but still hidden behind the overhang from the elevated gallery camera. A short pale line on the lip could direct the eye underneath. Mirror and Fulgurite could still use sound cues. The gallery shows placements and selected interactions. A full manual clear of every shell and large-size combinations remain separate playtests.
