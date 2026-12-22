# Standing workshop views

These seven routes run only in the player-view review. They record the live game window with the HUD visible. The separate close-up routes on the parent branch are for checking points of contact. Each stance route uses one standing position per fixture. Aim changes are scripted. Actions use native keys and mouse buttons. A player may crouch to confirm and walk to retrieve a dropped item.

The launcher copies Java sources under the build directory, patches three existing QA hooks and adds these six observers. The Gradle initialization script selects that copy only on the requested development run. No new listeners are installed by a normal build. Use a fresh checkout and disposable Superflat saves. The World tab turns off generated structures to keep village fences away from the test plot.

For a local run on Linux with the same client libraries as the workflow, run from the repository root, for example

```sh
PLAYER_VIEW=1 CLIENT_QA_SCOPE=cinder_native CINDER_STANCE=1 xvfb-run -a -s '-screen 0 1280x720x24 +extension GLX +render -noreset' bash tools/client_qa/run.sh
```

| Scope | Additional variable set to 1 | Check |
| --- | --- | --- |
| cinder_native | CINDER_STANCE | Upgrade, annul, then extract onto the same tip. Recheck each result before reseating. |
| wyrm | WYRM_STANCE | Place the last stone, load the foundry, pull each chain, retrieve the connector and both buckets. |
| bell | BELL_STANCE | Place the temporary block in Creative for South. Check a Survival use and all three strikes in each facing. |
| bank_repeat | SPINDLE_STANCE | Deposit, link the rod, mend, punch, walk and collect in each facing. |
| wash_archive | WASH_STANCE | Operate the bath, then reveal and lock a choice at the desk. |
| realms_willow | REALM_STANCE | Try the other button and then commit each influence at Far Kingdoms. |
| moon_native | MOON_STANCE | Complete the frame, distill, select a roll, infuse and retrieve. |

The output is under `build/client-qa/`. Each take uses its own 24 fps capture and the corresponding stereo OpenAL stream. A configured 20 TPS clock does not guarantee a new frame every 50 ms. Use the tick journals for timing and examine the actual clips for readability. The fixtures supply inputs and position the camera during setup. These checks do not establish how easily a new player can find the correct standing position or guess a control.

## Follow-up on the two control views

The focus branch runs the Cinderstamp and Far Kingdoms rows. It adds two experiments to the temporary source tree. The Cinderstamp camera turns between the donor and the controls over several server ticks, then checks the actual local aim before clicking. Far Kingdoms displays the finished item's realm while it remains on the plinth. The test waits an extra 1.3 seconds before pickup to examine the indicators and asserts that the real selector has reset to 0. These experiments are absent from a normal mod build.
