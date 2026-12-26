# Spindle Hollow · proposal for repeat repairs

[Phone screenshots](spindle-repeat.jpg) · [Earlier observation](https://github.com/Stonewizzard/mod/pull/197) · [Decision 25](https://github.com/Stonewizzard/mod/pull/198)

**Pending review.** The current decision keeps the wrapped repeat. This independent experiment changes only the client clock while lifting, turning and returning a tool that was already wrapped. Fresh pickups, idle shells, legacy 24-tick repairs, payments, the 180-tick duration and collection are unchanged. The separate angled pickup is in [#203](https://github.com/Stonewizzard/mod/pull/203).

If the client time steps back or a click produces an extra update, hold the current pose until time catches up. Use the existing two-tick prediction limit. When a new payment changes the tool's wear, start a fresh clock even if the camera missed the entire handoff. The tradeoff is that a frame can briefly hold. The clock cannot turn a low frame rate into smooth motion.

## Gameplay

The screenshots show the second payment control, the wrapped lift, the landing and the drill after release. Minecraft 26.3 with NeoForge 26.3.0.77 ran the original and proposed paths in separate disposable worlds. The test provided the tools, orbs, two repair beds and assisted aim. Native Survival clicks made the payments, retried while busy and opened both cocoons. The neighboring hammer was advanced between takes. Both recorded drill passes ran at 20 TPS with a fixed player view.

Both runs passed all 18 checks. Banked XP went from seven to three for the drill, two after starting the neighboring hammer and zero on the repeat. Personal XP stayed at 27. Drill wear went from 23 to seven to zero. Hammer wear went from four to zero. Busy clicks spent nothing and walking over the drops returned one of each tool.

Each running repeat frame showed a fully covered tool. The original submitted 41 poses and the proposal 40. Neither run showed a backward step. That is sparse sampling compared with the 256 poses in the earlier study. I would reserve judgment on the feel until we can see it at a higher frame rate. The stills show the wrap and release. They cannot establish a timing improvement.

A third run slowed the fresh pass to 5 TPS and kept the repeat at 20 TPS. The first attempt missed the overlap check under load. Running the same route on its own passed all 18 checks. The 65 repeat poses held the wrap. The fresh pass showed one 0.37-tick reversal after a busy click, with no lost spin or repeated handoff. That pass still uses the original clock. Its actual packet timestamps are included in the test for the proposed clock.

## Controlled timing check

In a disposable Minecraft client I fed copies of the old and proposed renderer clocks the same synthetic timestamps during a wrapped repair. These samples never changed the live tool, camera or countdown. The two cases simulate a client clock correction and a packet that advances by just one tick. They show how a reversal can happen. The exact trigger of the earlier three reversals is unknown.

| Sample | Game tick | Fraction | Ticks left | Original pose | Proposed wrapped pose |
| --- | ---: | ---: | ---: | ---: | ---: |
| Start | 100 | .250 | 84 | 96.250 | 96.250 |
| Advance | 101 | .515 | 84 | 97.515 | 97.515 |
| Correction | 101 | .175 | 84 | 97.175 | 97.515 |
| Extra packet instead of correction | 102 | .175 | 83 | 97.175 | 97.515 |
| Catch up | 103 | .250 | 82 | 98.250 | 98.250 |

In each case the old spin moved back 10.34°. The proposed wrapped repair held its angle and then caught up. Both versions produced identical bare-tool poses, including the reversal on those synthetic inputs. A later change in wear at the same remaining count restarted prediction for the next paid pass. Wear alone cannot distinguish two different tools with identical damage if the camera misses every intervening state.

The standalone clock test covers the recorded and synthetic sequences. All 397 clock checks and 21 workshop server tests passed. The two-bed recording and the side-by-side clock probe used a local adaptation of #197 outside the mod.

```sh
javac -d build/valve-test src/main/java/com/example/examplemod/client/ContactClock.java tools/client_qa/checks/ContactClockCheck.java
java -cp build/valve-test com.example.examplemod.client.ContactClockCheck
ANCIENT_GAME_TESTS=workshop ./gradlew runGameTestServer
```
