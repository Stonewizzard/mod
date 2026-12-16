"""Verify tabs, search and the displayed grid in the native Creative inventory."""
import json
import time

MOD = "Ancient Discoveries"
TEST = "Ancient Discoveries Testing"
STATIONS = {"Unveiler", "Anuller", "Corruptor", "Locker", "Restorer", "Influencer",
            "Strength Vise", "Casting Bench"}
ARTIFACTS = {prefix + "Ancient Artifact" for prefix in ("", "Uncommon ", "Rare ", "Epic ", "Legendary ", "Unique ")}
MOVED = STATIONS | ARTIFACTS | {"Ancient Geode", "Reconstruction Table"}
SAMPLES = ("Random Test ", "Scaling Test Pickaxe ", "Ancient Test ")


def run(qa, window, process, command, expect, capture, wait_for, physical):
    def key(name):
        process("xdotool", "key", name)

    def point(state, dx, dy, *args):
        x, y = physical(state, (state["guiWidth"] - 195) // 2 + dx, (state["guiHeight"] - 136) // 2 + dy)
        process("xdotool", "mousemove", "--window", window, str(x), str(y), *args)

    def inventory(enabled):
        key("Escape")
        expect(screen="InGame")
        command("operator_items", enabled=enabled)
        key("e")
        state = wait_for(lambda s: "creativeContents" in s, "Creative inventory")
        contents = state["creativeContents"]
        testing = contents.get(TEST, [])
        assert len(testing) == (42 if enabled else 0), testing
        for name in (MOD, "Functional Blocks", "Ingredients", "Natural Blocks") + (() if enabled else ("Search Items",)):
            entries = contents[name]
            assert not MOVED.intersection(entries), name
            assert not any(item.startswith(SAMPLES) for item in entries), name
        for name in (MOD, "Functional Blocks"):
            assert {"Ascender", "Scaling Randomizer", "Archaeology Table"}.issubset(contents[name]), name
        assert "Sandstone Ancient Geode" in contents[MOD]
        assert any(item.startswith("Workshop Builder") for item in contents[MOD])
        if enabled:
            assert MOVED.issubset(testing)
            assert [sum(item.startswith(prefix) for item in testing) for prefix in SAMPLES] == [15, 6, 5]
        return state

    def select(state, name):
        if name not in state["creativeTabs"]:
            point(state, 185, -40, "click", "1")
            state = wait_for(lambda s: name in s.get("creativeTabs", {}), "page with " + name)
        tab = state["creativeTabs"][name]
        point(state, 27 * tab["column"] + 13, -15 if tab["top"] else 149, "click", "1")
        process("xdotool", "mousemove", "--window", window, "5", "5")
        entries = state["creativeContents"][name]
        expect(creativeGrid=(entries + [""] * 45)[:45])

    normal = inventory(False)
    select(normal, MOD)
    capture("creative-public")
    point(normal, 90, 54, "click", "--repeat", "24", "--delay", "100", "5")
    process("xdotool", "mousemove", "--window", window, "5", "5")
    bottom = wait_for(lambda s: "Scaling Randomizer" in s.get("creativeGrid", []), "last rows of public tab")
    assert "Ascender" in bottom["creativeGrid"]
    capture("creative-equipment")
    testing = inventory(True)
    select(testing, TEST)
    capture("creative-testing")
    inventory(False)
    (qa / "result.json").write_text(json.dumps({
        "pass": True, "scope": "creative", "normal": len(normal["creativeContents"][MOD]),
        "testing": len(testing["creativeContents"][TEST]), "operatorToggle": [False, True, False]
    }))
