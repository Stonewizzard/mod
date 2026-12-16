"""Real hotbar, clicks and formation checks in the disposable Creative superflat world."""
import json
import time


# Close views for the current Builder designs. Legacy variants have separate process tests.
DETAILS = {
    1: ('suspension', 'clearance', 'yoke', 'quench'),
    2: ('moonfall', 'crescent', 'optics'),
    3: ('waterfall', 'trough', 'ice', 'basin'),
    4: ('candle', 'atlas', 'lens_top', 'lens', 'stamp'),
    5: ('key',),
    6: ('realms', 'nether', 'end'),
    8: ('lantern',),
    9: ('spindle',),
}


def run(qa, process, chat, expect, capture):
    def key(k):
        process("xdotool", "key", k)

    def click():
        process("xdotool", "click", "3")
        time.sleep(1.1)

    def look(x):
        # Hit the ground three blocks north of the player's feet.
        chat(f"tp @s {x}.5 ~ 0.5 180 28")

    key("Escape")
    expect(screen="InGame")
    chat("difficulty peaceful")
    chat("time set noon")
    chat("give @s examplemod:workshop_builder")
    chat("give @s iron_ingot")
    key("1")
    look(0)
    process("xdotool", "keydown", "F3", "key", "d", "keyup", "F3")
    capture("workshop-builder-hand", .6)
    click()
    chat("execute if block 0 ~ -4 examplemod:melting_rune[formed=true,facing=south] run say GUARDIAN_OK")
    look(13)
    process("xdotool", "keydown", "Shift_L")
    try:
        time.sleep(.4)
        click()
        capture("workshop-builder-cycle", .1)
    finally:
        process("xdotool", "keyup", "Shift_L")
    time.sleep(.6)
    click()
    chat("execute if block 11 ~ -4 examplemod:distilling_rune[formed=true,facing=south] run say PRESS_OK")
    chat("gamemode spectator")
    chat("tp @s 6.5 ~4 8 180 14")
    key("F1")
    capture("workshop-builder-pair", 1)
    key("F1")
    # Start the matched gallery on fresh grass, out of sight of the two builds.
    chat("tp @s 60.5 ~ 8 180 14")
    log = (qa / "client.log").read_text(errors="replace")
    for marker in ("GUARDIAN_OK", "PRESS_OK"):
        assert "[Dev] " + marker in log, marker
    (qa / "result.json").write_text(json.dumps({"pass": True, "creativeBuilder": ["guardian", "press"]}))
