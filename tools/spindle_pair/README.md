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
