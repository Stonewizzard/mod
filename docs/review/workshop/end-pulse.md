# Far Kingdoms · End transfer proposal

[Phone screenshots](end-pulse.jpg) · [Review 42 and 43](https://github.com/Stonewizzard/mod/pull/198) · [Smaller offering lift](https://github.com/Stonewizzard/mod/pull/204)

**Pending player feedback.** This experiment depends on the approved tip and bridge lift in #204. Only the End transfer changes. Two pulses leave the well ten game ticks apart. A narrow line passes under the bridge, around the front of the pier and down behind the offering. The pulses contract on the way in. The light, city, seal, controls, Nether flow, permanent influence and 50-tick timing stay as they were.

The first four phone frames follow the bridge from release through contact, the held lilac light and pickup. The last frame is a separate close look at contact on the left tip. The low and standing views come from separate takes.

I can see more of the city between pulses and follow the transfer to both parts. The flat stretch is also the weakest part. From standing height the pale squares can look like beads on a wire. The bridge meets the seal cleanly. The tip remains partly recessed. I would keep this open for a judgment in motion.

## Verification

The disposable Minecraft 26.3 client used NeoForge 26.3.0.77, supplied parts from the [#195 study](https://github.com/Stonewizzard/mod/pull/195), native Survival clicks, assisted aim and fixed low and standing-height cameras. The clock was held to set up each shot, then released at the normal 20 TPS setting. The software renderer submitted 13–22 moving poses per End take. The images are crops of real frames, with no interpolated poses.

Eight runs covered the two parts, two realms and both cameras. The opposite control could not confirm the preview. Each success applied one permanent influence at zero XP. Each collected item matched the committed rolls. Attempts to change an assigned realm failed. Both parts kept the smaller lift throughout.

A local observer recorded the choice submitted to the renderer separately from the process selector and item. All four End takes kept the lilac choice through settlement with the selector back at zero, including 105 fixed-camera submissions over holds of 3.13–3.62 seconds each. The next empty altar rendered its default choice with the End item in hand. The four Nether controls stayed on their own choice.

A separate geometry check sampled 5,001 poses. The path cleared the rim, pier and bridge, stayed joined along the route and reached the original and lifted contact points together on whole ticks 30–47. It remained attached to the well through tick 36 and was gone at tick 48. In-tree tests guard the contact window and the two pulses under the bridge.

```sh
ANCIENT_GAME_TESTS=workshop ./gradlew runGameTestServer
```
