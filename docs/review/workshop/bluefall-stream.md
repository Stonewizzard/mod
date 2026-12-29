# Bluefall Weir · lower stream proposal

[Phone comparison](bluefall-stream.jpg) · [Review 32 and 37](https://github.com/Stonewizzard/mod/pull/198) · [Original player views](https://github.com/Stonewizzard/mod/pull/188)

**Pending player feedback.** The falling water drops behind the upper half of the part. A shallow final step carries it across the middle, where the flow still divides toward both drains. Only the heights of the eight falling sections change. The parts, gate, spill, drops, bowl, sound and 50-tick clock keep their existing behavior. [The approved sound change](https://github.com/Stonewizzard/mod/pull/202) is a separate draft.

The four frames show the handle on main, the proposed handle wash, the bridge on main and the proposed bridge wash. These are crops from Minecraft at the right step, with the HUD hidden. The phases are close. Individual splash positions vary.

I can follow the top of the handle through contact on the step. The water still looks blocky on the way down. The new landing is shallower, so the sideways splash does more of the work of showing contact. In one floor run a higher aim put the quality message over the handle. The floor cameras differed in pitch, so I left them out of the comparison.

## What the numbers mean

| Right step | Main peak coverage | Proposed peak coverage |
| --- | ---: | ---: |
| Handle | 58% | 26% |
| Head bridge | 25% | 16% |

These are geometry estimates. The local check used the actual 1280 × 720 camera matrices and the extruded item silhouettes. At each quarter tick it counted visible part pixels with water geometry closer to the eye, including spray and the rising basin. This treats water as opaque and excludes the HUD, lighting and video frame rate. The handle exceeded half coverage for about 0.4 seconds at nominal speed on main. Neither part reached half coverage in the proposal. The 201 samples retained the same contact window, connected stream sections and unchanged geometry outside the falling sheet.

## Live checks

A disposable Minecraft 26.3 client with NeoForge 26.3.0.77 used the [#188](https://github.com/Stonewizzard/mod/pull/188) Survival fixtures, assisted aim and fixed floor and step positions. The game ran at its normal 20 TPS setting without deliberate pauses. Software rendering missed some intermediate frames. The phone stills show the wash in progress and do not establish exact timing.

Both builds went through native placement, preview, crouch-confirmation and collection with each part from both positions. Each wash completed in 50 game ticks. The single returned part had 90% quality from 80%, one action, unchanged modifiers and all three saved offers. The player's 25 XP points were unchanged. The in-repository regression checks contact on ticks 20 through 40 and clearance above the center.

```sh
ANCIENT_GAME_TESTS=workshop ./gradlew runGameTestServer
```
