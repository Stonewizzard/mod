# Cold Vault multiplayer check

The **Cold Vault multiplayer** workflow runs on a same-repository pull request from
`codex/vault-pair` that changes this directory or its workflow. Manual dispatch is
limited to that branch. The test uses a disposable development server bound to
`127.0.0.1` and two Minecraft 26.3 clients with offline developer profiles.
Only `VaultOwner` and `VaultVisitor` are on its allowlist. The server checks both
entries after each restart. It requires no game credentials or existing world.

1. Both Survival clients use a reusable seal at the same pedestal. The owner
   starts the trial and the visitor tries to join it. Shut down when all 18
   grates glow during the warning.
2. Reopen the saved world. Require the same smith at full health, cool grates,
   closed vents and empty reward counts. Challenge again. The visitor attacks
   first from the exposed lane and must do no damage. The owner's sword strikes
   then defeat the smith. Confirm one owner imprint, none for the visitor and
   no dropped copy in the vault. Shut down again.
3. Reopen that world, verify the same spent smith and saved inventories,
   and have both players retry the seal. The trial must stay spent and the
   imprint counts must stay unchanged.

The server fixture places the normal template, equips both players once and
teleports them into position. Each client drives its own multiplayer interaction
controller to use the seal and attack. The test checks server events, distinct
loopback connections and matching player UUIDs in both client logs. It covers
clean shutdowns with space for the imprint. It does not cover a crash, a full
inventory, human aiming or remote network conditions.

For a local Linux run, use JDK 25 and the X11, SDL and Mesa prerequisites listed
in [the workflow](../../.github/workflows/vault-pair.yml). From the repository root run

```sh
./gradlew --no-daemon --no-configuration-cache -I tools/vault_pair/prepare.gradle prepareVaultPair
LIBGL_ALWAYS_SOFTWARE=1 LP_NUM_THREADS=2 ALSOFT_DRIVERS=null SDL_VIDEODRIVER=x11 SDL_VIDEO_FORCE_EGL=1 \
  xvfb-run -a -s '-screen 0 1280x720x24 +extension GLX +render -noreset' python3 tools/vault_pair/run.py
```

Only the explicit Gradle init script adds these test listeners and switches
build output to `build/vault-pair-test/`. Each JVM has a private temporary
directory for native libraries. The visitor starts once the owner connects,
and both stay connected throughout each trial. The supervisor closes remaining
processes and deletes the temporary game directories on exit. Look for
`VAULT_PAIR_PASS` and `build/vault-pair-results/summary.json` after a successful
run. The workflow uploads process logs, available Minecraft crash reports and
the failing thread from any HotSpot fatal error report even on failure.

### Record both views

The workflow adds `--record` to the Python command. Use this option only on a
dedicated Xvfb display as shown above, with FFmpeg installed. Each client
positions its own 640 × 360 window. The owner is on the left and the visitor
is on the right. Both verify their window placement and reach the pedestal
before capture starts. After each seal use the players turn to watch the smith.
The hotbars, combat feedback and server-controlled positioning remain visible.

Find three live clips and five stills in `build/vault-pair-results/gameplay/`.
FFmpeg samples both windows together at 20 frames per second. Playback uses
the original timing, including any slow frames on the software renderer.
The stills come from the clips at phases logged by the owner. The clips use
the owner's stereo in-game mix. The start is estimated from the bytes OpenAL
had written when recording began. Each boot includes the original WAV as well.
The shared `tools/pair_qa/recording.py` validates the two-window dimensions and
the audio stream. The Vault's camera positions and shot timings stay here.
