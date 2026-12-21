# Creaking Heart Bell · playable B

[Front cycle with game audio](../visuals/creaking-heart-bell/bell-live-front.mp4?raw=1) · [Side cycle with game audio](../visuals/creaking-heart-bell/bell-live-side.mp4?raw=1)

![The square bell and stepped amber vein above a recovered left tip](../visuals/creaking-heart-bell/bell-side-lift.png)

## Try the bell

Use Minecraft 26.3 with NeoForge 26.3.0.77 in a test world. Replace the previous Ancient Discoveries JAR in the mods folder. Keep just one copy of the mod.

1. In Creative, search **Creaking Heart Bell** in **Ancient Discoveries** or run `/give @s examplemod:creaking_heart_bell`. The temporary block has its own slot. The nine choices on the Workshop Builder stay the same.
2. Stand outside a clear space 9 blocks wide, 5 deep and 7 high. Use the block on the ground at the middle of the front edge. The bell faces you.
3. Take a spare recovered, uncorrupted component with an unlocked modifier. **Random Test Left Tip** in **Ancient Discoveries Testing** provides one for experiments. Right-click the stump to load it.
4. Empty both hands and right-click the Witness Stone on the right to preview. **Sneak and right-click the same stone within 15 seconds to permanently remove one random unlocked modifier.** Confirmation commits the change immediately. It costs no XP.
5. Wait 8.4 seconds for the bell to settle. Right-click the stump with an empty hand to collect the component. The three strikes represent one annulment.

| Load the stump | Review at the Witness Stone |
| --- | --- |
| ![The crosshair on the sawn surface](../visuals/creaking-heart-bell/bell-stump-hud.png) | ![The permanent removal warning at the stone](../visuals/creaking-heart-bell/bell-preview-hud.png) |

Placement is Creative-only. You can operate a placed bell in Survival. Breaking a formed part dismantles the bell and returns the held component once, including any confirmed change. The temporary block has no recipe or drop. Remove the bell before taking a test world back to an older version of the mod.

## Motion and verification

![The first strike above the stationary component](../visuals/creaking-heart-bell/bell-front-strike.png)

The square bell swings forward and back on its axle. The clapper strikes the hollow casting at ticks 61, 78 and 95. Only the first stroke breaks the floating rune. The stone stays fixed. Cinderstamp still offers its original modes.

The two captures show separate Survival operations with a two-modifier component. The client test freezes the world during the move from the control to the camera position and resumes it for the entire 168-tick cycle. Both clips include the Minecraft audio from that run. The side view briefly aligns the clapper and the rune. The front view shows the space between them.

Run the workshop checks and the opt-in player test with JDK 25 and the Linux dependencies from client visual QA.

```sh
ANCIENT_GAME_TESTS=workshop ./gradlew runGameTestServer
CLIENT_QA_SCOPE=bell xvfb-run -a -s '-screen 0 1280x720x24 +extension GLX +render -noreset' bash tools/client_qa/run.sh
```
