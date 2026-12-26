# Basalt Wyrm · first droplet

[Phone comparison](wyrm-first-droplet.jpg) · [Decisions 44–47](https://github.com/Stonewizzard/mod/pull/198)

**Proposal only.** Shift the first steam puff one model pixel to the left and four toward the back of the bath. Every other puff stays on its existing path. The spray, waterline, pause and return logic, cast, chains and sound cues keep their original timing. This is an independent trial from 6.2.1. It leaves the molten metal alone.

## At the mould

Each pair shows the original steam first and the proposal below. The first pair catches the leading spray. The second shows the burst a little later. These crops come from two real Minecraft casts, chain setting 1 at a diagnostic 5 TPS. Both used the same assisted camera. The reference clip used the separate [metal trial](https://github.com/Stonewizzard/mod/pull/210) whose quench effects match 6.2.1. The views are close in time. The very first pair differs by about one eighth of a recipe tick, enough for one additional droplet.

I can pick out the first blue drop against the white puff. Later on, the plume still dominates and the two views look much closer. The shifted puff heads toward the left rim sooner. Some angles can trade a clearer droplet for a little more of the hot cast hidden by steam.

## Checks

Two Survival casts used a supplied yard, parts, assisted aim and frozen setup. Native inputs finished the frame, loaded each cast, pulled both chains and recovered the connectors and buckets. The first chain setting ran at 5 TPS and the fastest at 3 TPS. Both preserved the original countdown, materials and sound events. These clocks help inspect the first moment of contact. They cannot establish normal sound sync.

The first submitted spray in each proposed run had a visible gap between the droplet and the first steam box. A local comparison used those same recorded poses to test both puff positions. At the original position the first drop fit entirely inside the puff in both runs. The offset left it clear. On a separate fast reference pose it also blocked three additional sample rays toward the casting, out of 45 otherwise clear rays.

A local check of the Java emission loops compared 78,798 samples including 108 pause and release paths. The droplet bounds, counts and ages matched throughout. Only the first puff moved.

## Returning to the bath

[Return after a pause above, continuous flow below](wyrm-bath-return.jpg). The white cubes are steam. The much smaller blue ones should only be in the second shot. They are easy to pick out against the dark stone.

The test replaced the client chunk while a second, simulated operator kept the cast going. In each shot six server ticks passed away from the bath, from 42 remaining to 36. A frozen view on return gave the client time to draw the workshop. Both crops come from the live recordings after the terrain loaded. The first automatic stills were too early to use.

After the earlier splash had run out during a pause, all five observed draws on return showed steam alone. No spray returned when the clock resumed. With uninterrupted flow all four draws showed 13 drops, then eight on the first running frame. A third case returned just before water contact with no steam or droplets. Spray appeared as it crossed the waterline. A client that missed the pause cannot reconstruct it.

## Normal speed

Both casts from the lower, wider view finished at 20 TPS with the expected costs, outputs and sound events. The separate visual check failed at both speeds. The software renderer drew only six quench frames at setting 1 and one at setting 3. It skipped the splash in both. I would judge the early gap from the close-up comparison only. Its benefit at ordinary speed from the floor is still uncertain.

## Fast restart

[The two sides of first contact](wyrm-waterline.jpg). Each pair shows the same operator's view during a stop and after reopening at setting 3. These are native Survival clicks at 2 TPS. A server log timed the clicks. The supplied standing step and assisted aim put the player within reach of the chain. The second pair hides the HUD.

- **Top pair, 45 ticks left.** The tray held dry for 21 ticks. On release the contact hiss fired at 42. All 15 draws in the first sampled window after release had both spray and steam.
- **Bottom pair, 44 ticks left.** The hiss came just before the stop. Spray ran out during the 21-tick hold. Steam rose after release. None of the 59 draws after release replayed the spray.

The difference is easiest to see against the dark back of the bath. Blue squares cross the hot casting while it is still high in the second pair. The first white puff remains large beside the droplets.

The two exact stops passed their individual checks. The three-cast run failed its stricter timing check because the middle click landed at 43 instead of 44, after the first steam had already appeared. All three casts returned the expected connectors and buckets. An earlier normal-speed attempt landed much too late, at 16. The slow run establishes event order only.
