# Far Kingdoms · smaller offering lift

[Phone screenshots](realms-offering.jpg) · [Decision 43](https://github.com/Stonewizzard/mod/pull/198) · [Original comparison B](https://github.com/Stonewizzard/mod/pull/195)

The left pickaxe tip and head bridge sit 0.591946 model pixels higher throughout placement, preview, treatment and pickup. This applies to Far Kingdoms 06A only. The seal, item tilt, gate, controls, feeds, 50-tick duration and permanent influence rules are unchanged.

The first two frames show how each part meets the seal. The third shows lava reaching the bridge. The last is the standing view after the End treatment, with the lilac light still on. The bridge meets the seal cleanly. The point of the tip still sinks into it. The earlier geometry study put the bridge bottom at 15 and the tip bottom at about 13.65. From standing height the lava still hides part of the offering. Check the contact again when revisiting the Nether and End effects in 41 and 42. This change leaves both effects alone.

## In-game checks

Minecraft 26.3 with NeoForge 26.3.0.77 in a disposable Superflat world. The driver supplied the station and existing test items, aimed the player, and froze the world to set up the cameras. These fixtures match the two shapes in the comparison. Their quality and modifiers can differ. Placement, preview, confirmation and pickup used native Survival clicks. The low and standing-height shots use fixed spectator cameras and the clock runs at 20 TPS during treatment.

Eight runs covered both parts, both realms and both views. At the low angle each wrong-button attempt left the preview and item unchanged. Each confirmation committed one action at zero XP. The confirmed rolls stayed on the single item through pickup. The driver checks the selected lift value. The screenshots provide the separate check on visible contact.

```sh
REALM_SEAT=1 CLIENT_QA_SCOPE=realms_willow xvfb-run -a -s '-screen 0 1280x720x24 +extension GLX +render -noreset' bash tools/client_qa/run.sh
ANCIENT_GAME_TESTS=workshop ./gradlew runGameTestServer
```

The local capture used the optional Xvfb screenshot reader from [#202](https://github.com/Stonewizzard/mod/pull/202) for short intervals. The client route also exercises the existing Willow bank after the altar sequence.
