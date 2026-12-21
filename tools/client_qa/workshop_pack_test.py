"""Install the distributed ZIP into the fresh client test world. Use only ordinary chat commands."""
from pathlib import Path
import json
import shutil
import subprocess
import time


def run(root, qa, process, native_chat_command, expect, capture, prepared=False):
    world, = (root / "run/visual-qa/saves").glob("New World*")
    packs = world / "datapacks"
    packs.mkdir(exist_ok=True)
    shutil.copyfile(root / "docs/playtest/workshops.zip", packs / "workshops.zip")
    chat = native_chat_command
    if prepared:
        # The builder tour ends in Survival, standing on the raised test platform.
        # Return to the flat world well away from the gallery and previous placements.
        # Superflat can generate a village here. Prepare just the disposable yard
        # and its standing point before adding the deliberate Spindle obstruction.
        chat("gamemode spectator")
        chat("tp @s 144.5 -56 8.5 180 0")
        chat("fill 130 -60 -22 158 -53 9 air")
        chat("fill 130 -61 -22 158 -61 9 grass_block")
        chat("tp @s 144.5 -60 8.5 180 0")
        chat("gamemode creative")
    else:
        process("xdotool", "key", "Escape")
        expect(screen="InGame")
    chat("reload")
    time.sleep(3)
    chat("time set noon")
    chat("tp @s ~ ~ ~ 180 0")
    # Block the last machine, verify that the first one was untouched.
    chat("setblock ~11 ~ ~-29 stone")
    chat("function ad:all")
    chat("execute if block ~-6 ~ ~-4 air run say FIRST_EMPTY")
    chat("setblock ~11 ~ ~-29 air")
    chat("function ad:all")
    chat("function ad:check")
    # The temple occupies the middle of the yard. Check its summit above the fifth terrace.
    chat("execute if block ~ ~5 ~-16 examplemod:binding_rune[formed=true,facing=south] run say SUMMIT_OK")
    chat("execute if block ~11 ~ ~-27 examplemod:resonance_rune[formed=true,facing=south] if block ~11 ~ ~-26 air if block ~11 ~ ~-25 air run say SPINDLE_CLEAR")
    capture("workshop-pack-check", .5)
    chat("gamemode spectator")
    chat("tp @s ~ ~20 ~8 180 44")
    process("xdotool", "key", "F1")
    capture("workshop-pack-gallery", 1.5)
    process("xdotool", "key", "F1")
    if not prepared:
        # Move the spectator directly back from the two front controllers. Keep
        # their chunks loaded and point the camera at the same part of the yard.
        for label, dz, pitch in (("near", 12, 28), ("middle", 20, 19), ("far", 32, 12)):
            chat(f"tp @s ~ ~ ~{dz} 180 {pitch}")
            process("xdotool", "key", "F1")
            capture("workshop-distance-" + label, 2)
            process("xdotool", "key", "F1")
        # In the fixed 1280x720 yard view the white crescent is over grass just
        # right of center. A formed-block check alone passes even if nothing draws.
        view = qa / "captures/workshop-distance-far.png"
        patch = subprocess.check_output(["convert", str(view), "-crop", "84x64+642+350",
                                         "+repage", "-depth", "8", "rgb:-"])
        bright = sum(min(r, g, b) > 145 for r, g, b in zip(patch[::3], patch[1::3], patch[2::3]))
        assert bright > 30, f"Moonfall vanished beyond 64 blocks ({bright} bright pixels)"
    log = (qa / "client.log").read_text(errors="replace")
    for marker in ("No room for spindle", "FIRST_EMPTY", "All 9 workshops formed.", "SUMMIT_OK", "SPINDLE_CLEAR"):
        assert marker in log, marker
    result = qa / "result.json"
    report = json.loads(result.read_text()) if prepared else {}
    report.update({"pass": True, "layouts": 9, "blocked": True, "yard": True})
    result.write_text(json.dumps(report))
