"""Install the distributed ZIP into the fresh client test world. Use only ordinary chat commands."""
from pathlib import Path
import json
import shutil
import time


def run(root, qa, process, native_chat_command, expect, capture):
    world, = (root / "run/visual-qa/saves").glob("New World*")
    packs = world / "datapacks"
    packs.mkdir(exist_ok=True)
    shutil.copyfile(root / "docs/playtest/workshops.zip", packs / "workshops.zip")
    process("xdotool", "key", "Escape")
    expect(screen="InGame")
    chat = native_chat_command
    chat("reload")
    time.sleep(3)
    chat("time set noon")
    chat("tp @s ~ ~ ~ 180 0")
    # Block the last machine, verify that the first one was untouched.
    chat("setblock ~12 ~ ~-27 stone")
    chat("function ad:all")
    chat("execute if block ~-6 ~ ~-4 air run say FIRST_EMPTY")
    chat("setblock ~12 ~ ~-27 air")
    chat("function ad:all")
    chat("function ad:check")
    # The temple sits behind the still. Check its summit separately from the old chamber.
    chat("execute if block ~6 ~3 ~-11 examplemod:binding_rune[formed=true,facing=south] run say SUMMIT_OK")
    capture("workshop-pack-check", .5)
    chat("gamemode spectator")
    chat("tp @s ~ ~14 ~6 180 36")
    process("xdotool", "key", "F1")
    capture("workshop-pack-gallery", 1.5)
    process("xdotool", "key", "F1")
    log = (qa / "client.log").read_text(errors="replace")
    for marker in ("No room for cross", "FIRST_EMPTY", "All 10 workshops formed.", "SUMMIT_OK"):
        assert marker in log, marker
    (qa / "result.json").write_text(json.dumps({"pass": True, "layouts": 10, "blocked": True}))
