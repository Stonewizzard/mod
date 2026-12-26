# Spindle Hollow · original angled pickup

[Phone screenshots](spindle-pickup.jpg) · [Decisions 19 and 20](https://github.com/Stonewizzard/mod/blob/79b25f696b75a109741327b2c8d3a8e2028b1a27/docs/review/workshop/README.md#spindle-hollow)

The bare tool starts at 30° and height 17 as in [the original pickup](https://github.com/Stonewizzard/mod/pull/143). The hooks close at different heights before the lift. At tick 22 the motion matches 6.2.1 again. The six alternating silk pulls, sealed cocoon, 180-tick clock, wrapped repeat repair and release stay in place.

The first screenshot shows the Survival player’s view. The next three use fixed cameras at 10 TPS to show the profile, first lift and binding. The angle makes the drill easier to recognize from the controls. The bottom of the bit still intersects the bed, especially from the side. This keeps the chosen A pose. The later height trial stays separate.

## Survival run

Minecraft 26.3 and NeoForge 26.3.0.77 with a supplied marked drill, an assisted camera and native clicks. The linked bank went from seven XP to three. Drill damage fell from 23 to seven. Personal XP held at 27. A retry during repair spent nothing. Breaking the sealed cocoon released one drill. The player walked forward to collect it, and the empty bed held no second tool. All 11 checkpoints passed.

A second client run filmed the base drill at normal speed and then at half speed from the front, side, low and profile angles. It used the quick route with the faster isolated-display capture option from [#202](https://github.com/Stonewizzard/mod/pull/202). It did not film other tool variants or the wrapped repeat cycle.

## Regression checks

All 78 server tests passed. This includes separate bare and wrapped pose checks. The first test run exposed a collision between a neighboring guide pillar and two cells of the Tier 6 test anvil. A separate test-only commit moves the fixture above the neighboring canopy and contains the water. The gameplay anvil is unchanged.

Run each in a disposable world.

```sh
./gradlew runGameTestServer
CLIENT_QA_SCOPE=bank_trip xvfb-run -a -s '-screen 0 1280x720x24 +extension GLX +render -noreset' bash tools/client_qa/run.sh
SPINDLE_CONTACT=1 SPINDLE_QUICK=1 CLIENT_QA_SCOPE=spindle xvfb-run -a -s '-screen 0 1280x720x24 +extension GLX +render -noreset' bash tools/client_qa/run.sh
```
