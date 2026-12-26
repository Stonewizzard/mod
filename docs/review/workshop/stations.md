# Workshop station split

The [54 decisions](https://github.com/Stonewizzard/mod/blob/79b25f696b75a109741327b2c8d3a8e2028b1a27/docs/review/workshop/README.md) remain closed. Gameplay starts at [6.2.1](https://github.com/Stonewizzard/mod/commit/476456dc85880033887b390222a6ec15bfeafd3a).

## First review · One extraction at the Grafting Engine

**Awaiting player feedback.** The [hinged design](https://github.com/Stonewizzard/mod/pull/162) now has its own controller. This review covers choosing a roll, moving it between two parts and picking up the result.

1. In Creative, place **Grafting Engine** on clear ground at the front edge of an 8 × 4 × 5 space. Click the right of the two middle blocks. Switch to Survival to try the controls.
2. Put a revealed, unlocked donor on the left rails and a recovered part with a compatible vacancy on the right. Use an empty hand on either seat to take its part back before starting.
3. With both hands empty, tap the left lit key to cycle the eligible donor rolls. Tap the right key to preview. Sneak-use that same key within 15 seconds to confirm.
4. The 50-tick job consumes the donor on completion. Take the result from the right rails with an empty hand.

The client check uses supplied recovered parts, assisted aim and native clicks in a disposable world. Run it with `CLIENT_QA_SCOPE=grafting xvfb-run -a -s '-screen 0 1280x720x24 +extension GLX +render -noreset' bash tools/client_qa/run.sh`. It slows the stroke to 5 TPS for captures. The second run moves the camera after confirmation.

## Survival access

The Bell and Engine operate in Survival once placed. Their temporary items require Creative placement. The Bell has no Survival recipe, loot source or world placement. Adding a recipe alone would still leave the placement restriction in place. A Survival acquisition path for each station remains open. Cinderstamp retains all three operations and its saved jobs until the replacements are accessible.

## In-game check

[Phone screenshots of the Fortune transfer](grafting-engine.jpg) show selection, pickup, travel and contact. The camera stays at the player's position and turns from the left key toward the center after confirmation. The top of the lens leaves the frame at mid-stroke.

On Minecraft 26.3 with NeoForge 26.3.0.77, the first tip gained Fortune T2 [S] and the second gained Mining Speed T3 [D]. Each kept Aquatic T3 [B], quality 80 and the player's 25 XP. Each recorded one action. The farthest hit was 3.90 blocks away. These two runs cover bridge-to-tip extraction. The crosswise handles still need a live check on this station.
