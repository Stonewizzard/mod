# Creaking Heart Bell · where the offering rests

[Open the phone screenshots](bell-offering.jpg) · [Decisions 05 and 06](https://github.com/Stonewizzard/mod/blob/79b25f696b75a109741327b2c8d3a8e2028b1a27/docs/review/workshop/README.md#creaking-heart-bell-b) · [Original trial](https://github.com/Stonewizzard/mod/pull/196)

**Player review 02 · Keep.** The player approved the tip and head bridge seating and the rune rising from the offering as shown. The Bell’s Survival construction plan remains open.

**Review preference.** Save minor adjustments for the player’s in-game review. Keep unreviewed proposals open and show one substantial change at a time.

The first two frames show the left tip on the cut and the head bridge against the rear lip. The final two show the rune edge-on as it leaves the bridge and rejoins the existing path six ticks later. The shorter bridge now looks supported. The exposed gold tab draws my eye, and the moment of contact is easy to miss at full speed.

The two measured models keep their 40° tilt. The client measured their bottom edges at 6.10 and 6.54 model pixels. Other parts and models without matching generated edges keep their previous position and rune path. No change to placement, controls, the 168-tick cycle, strikes, costs or pickup.

## Verification

All 21 workshop server tests passed. The in-game run placed the temporary item in Creative, then used Survival clicks with supplied two-roll parts. Each of four operations returned one part with a single remaining roll. Two runs used continuous normal-speed playback. The close-ups used spectator cameras and vanilla tick stepping for the brief rise. The game client can receive a running countdown one tick behind the server.

Run with Minecraft 26.3, NeoForge 26.3.0.77 and Java 25 in a disposable world.

```sh
ANCIENT_GAME_TESTS=workshop ./gradlew runGameTestServer
BELL_CONTACT=1 CLIENT_QA_SCOPE=bell xvfb-run -a -s '-screen 0 1280x720x24 +extension GLX +render -noreset' bash tools/client_qa/run.sh
```
