# Spindle Hollow multiplayer check

The [temporary QA workflow](../../.github/workflows/spindle-pair.yml) starts two
Minecraft clients and a dedicated server on loopback. It allows only the two
offline development profiles SpindleA and SpindleB. The explicit Gradle init
script compiles the listeners into a separate build directory.

1. Both Survival clients link a rod to the same empty Ancient Anvil. SpindleA
   places a uniquely marked Riverbed drill with 23 wear. Each client uses the
   Soul Willow lantern and the right Spindle control. The fixture pauses world
   ticks for these inputs so the loose seven-point orb stays in reach. The
   server checks one deposit and a four-point repair. It removes a frame block
   with 120 ticks left and shuts down once the remaining time is stable.
2. Both clients reconnect to that world and confirm the paid, paused repair.
   The fixture replaces the frame block. The server checks each remaining tick
   and stops after both clients report one sealed drill.
3. Both clients reconnect and identify the same newly reconstructed cocoon.
   Each attacks that target once, then uses the bed empty-handed. The server
   can ignore a stale attack after the first opening. Each subsequent bed use
   confirms that the server processed that connection through the attack.
   The fixture moves both players within pickup range of the one released
   drill and waits for vanilla pickup. Either player can win.

The server compares the full item stack against the original mark with seven
wear, verifies both live links, and requires three bank XP and unchanged player
balances of 27 and 11 on all three boots. The runner checks both clients' UUIDs,
the bank identity, and the drop and pickup IDs in the process logs. It removes
the disposable game directories after the run and keeps available logs and a
successful summary under `build/spindle-pair-results/`.

The clients use their multiplayer interaction controllers at fixed targets.
This covers clean restarts and competing requests with two local connections.
It does not exercise manual aiming, a process crash or remote network latency.

### Optional paired recording

With FFmpeg installed on the dedicated Xvfb display, add `--record` to the
workflow's Python command. SpindleA is on the left and SpindleB is on the
right. The clients verify their 640 × 360 windows and wait for the recorder
before the first input of each boot. Each player turns from the control
toward the working spider and follows the dropped drill with their own camera.
The hotbars remain visible. The server controls movement and timing as usual.

Each boot writes a 1280 × 360 live clip at 20 frames per second, an uncompressed
copy of SpindleA's OpenAL mix with background music off, and stills to
`build/spindle-pair-results/gameplay/`. The stills use times logged by SpindleA.
The audio start is estimated from the bytes OpenAL had written when capture began.

During the third recorded boot the clients log one `PAIR_FRAME` per extracted
world frame at the frame flip. Compare `binding`, `item` and `overlap` against
the entity ID, hand and inventory counts. A slow software renderer can hold a
single game frame across many samples of the 20 FPS recording. Use the
timestamps in the logs and `3-capture-start-ms.txt` to locate that frame.

### Cancellation and retry

The compatibility workflow adds `--veto` to the three-boot trial. Boot three
starts from a restored seal. A punches first. The test server cancels the
marked item spawn and sends an ordered test message after the normal rollback
packets. Both clients intercept the message, verify the original marked tool
and present another frame containing the same seal before B can retry. Only
the successful attack has a follow-up use, so a bed refresh cannot rescue a
missing rollback.

Read `veto/summary.json` for the rejected UUID and the first, last and empty
frame numbers per viewer. A frame with an empty bed is a visual diagnostic.
Seeing the canceled item, losing the drill or changing the hitbox fails the run.
The test also requires an empty bed on both clients at the exact arrival of the
successful drop. The separate `--repeat-releases` run covers four new repairs
with simultaneous attacks and no veto. The network is local to the runner.

### First drop after a restart

The optional `--record --veto --compare-dwell` trial copies the stopped
development server after the second boot. The original reopens immediately.
The second copy waits 215 extra server ticks after both clients present the seal,
before the first punch. This brings the time on camera close to the first fresh
repair. Each copy must independently return its one matching drill. The copy
is a timing control and does not count as an extra repair in the original save.

With JDK 25, add `--drop-flight` to that run or to `--repeat-releases`.
Only SpindleB samples the release boot. SpindleA records the same release
without sampling. Each drop-flight.txt shows elapsed time from the client
finding the drill to the extraction hook and the next frame flip. Compare
with PAIR_FRAME for both clients. Sampling and software rendering can affect
the observed duration. These figures describe the loopback setup.

The opt-in launcher enables CPU, native, class load, monitor, park and GC pause
events. The reader keeps relative timing and selected public names around the
release. Native samples skip generated stubs and JNI wrappers to keep the
first graphics calls visible. Raw recordings stay inside the temporary game directory and are discarded
after the reader exits. The normal build and client launch do not use the profiler.

The frame check also requires a visible item entity with one nonempty item
model. A valid model can still turn nearly edge-on to one camera. Use the
recordings to judge readability and the server log to check ownership.
