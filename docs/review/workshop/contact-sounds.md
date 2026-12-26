# First contact sounds

These are the softer takes selected in [decisions 33 and 36](https://github.com/Stonewizzard/mod/blob/79b25f696b75a109741327b2c8d3a8e2028b1a27/docs/review/workshop/README.md#bluefall-weir-and-cartographers-archive) from [the listening trial](https://github.com/Stonewizzard/mod/pull/178). Each action keeps its original completion chime at tick 50. No changes to timing, payment, controls or visuals.

## Bluefall Weir · 33

[Phone screenshots](bluefall-sound.jpg) · [Listen in Minecraft](bluefall-detail.mp4?raw=1)

Water first reaches the component at tick 20. The splash uses volume 0.038 and pitch 1.16. I can distinguish the splash from the chime without either masking the other. The falling water still hides part of the piece during peak flow. That visual question stays open under 32.

## Cartographer’s Archive · 36

[Phone screenshots](archive-sound.jpg) · [Reveal](archive-reveal-front.mp4?raw=1) · [Lock](archive-lock-front.mp4?raw=1)

The bottom of the die touches the wax at tick 22 for reveal and 29 for lock. The short tap uses volume 0.046 and pitch 1.08 for both. It sounds like a small wooden knock. The later tap helps mark the lock stroke, but the sound alone cannot tell you which modifier was selected. That remains part of the separate clarity review.

## How the checks work

The server uses the saved countdown and choice. The checks stop and reload the machine immediately before and after contact, including each action order at the Archive. They also compare the timing with the actual water and die geometry and verify one completion chime and a single pickup.

The recordings use real Minecraft 26.3 with NeoForge 26.3.0.77, supplied components, assisted aim and native Survival clicks. The camera moves while paused before each 50-tick operation. The recorder applies one gain to each full clip, so compare each cue with its own chime. Host performance can affect video pacing.

```sh
ANCIENT_GAME_TESTS=workshop ./gradlew runGameTestServer
ARCHIVE_ENDPOINTS=1 CLIENT_QA_SCOPE=wash_archive xvfb-run -a -s '-screen 0 1280x720x24 +extension GLX +render -noreset' bash tools/client_qa/run.sh
```

On a slow capture host, add `QA_XVFB_CAPTURE=1` for the faster screenshot path used here. It requires Pillow with XCB and a disposable 1280 × 720 Xvfb display containing only the game. The normal window capture remains the default.
