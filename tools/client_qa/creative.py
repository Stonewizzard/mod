"""Verify tabs, search and the displayed grid in the native Creative inventory."""
import json
import time

MOD = "Ancient Discoveries"
GEODES = "Ancient Discoveries: Geodes"
TEST = "Ancient Discoveries Testing"
STATIONS = {"Unveiler", "Anuller", "Corruptor", "Locker", "Restorer", "Influencer",
            "Strength Vise", "Casting Bench"}
ARTIFACTS = {prefix + "Ancient Artifact" for prefix in ("", "Uncommon ", "Rare ", "Epic ", "Legendary ", "Unique ")}
HEADS = {"Ancient " + tool + " Head" for tool in ("Pickaxe", "Axe", "Shovel", "Hoe", "Mace")}
HEADS.update({"Ancient Sword Blade", "Ancient Spear Tip"})
MOVED = STATIONS | ARTIFACTS | HEADS | {"Ancient Geode", "Reconstruction Table", "Cold Vault Seal", "Sculk Collection Collar"}
SAMPLES = ("Random Test ", "Scaling Test Pickaxe ", "Ancient Test ")


def run(qa, window, process, command, expect, capture, wait_for, physical, chat):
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
        assert len(testing) == (52 if enabled else 0), testing
        for name in (MOD, "Functional Blocks", "Ingredients", "Natural Blocks") + (() if enabled else ("Search Items",)):
            entries = contents[name]
            assert not MOVED.intersection(entries), name
            samples = [item for item in entries if item.startswith(SAMPLES)]
            assert samples == (["Random Test Pickaxe"] if name in (MOD, "Search Items") else []), name
        assert contents["Search Items"].count("Random Test Pickaxe") == 1
        for name in (MOD, "Functional Blocks"):
            assert {"Ascender", "Scaling Randomizer", "Archaeology Table", "Strata Imager", "Comparison Microscope", "Surface Locator"}.issubset(contents[name]), name
        for name in (MOD, "Ingredients"):
            assert {"Energized Ancient Crystal", "Ancient Pickaxe Left Tip", "Ancient Pickaxe Head Bridge",
                    "Ancient Pickaxe Right Tip", "Ancient Tool Connector", "Ancient Tool Handle"}.issubset(contents[name])
        assert "Forgemaster Seal" in contents[MOD]
        geodes = contents[GEODES]
        assert len(geodes) == len(set(geodes)) == 65, geodes
        assert geodes[-1] == "Tall Stormglass Ancient Geode", geodes[-1]
        models = state["creativeGeodeModels"]
        assert len(models) == len(geodes) and len(set(models)) == 64 and "null" not in models, models
        assert [name for name, model in zip(geodes, models) if model == "examplemod:stormglass_geode"] == [
            "Stormglass Ancient Geode", "Tall Stormglass Ancient Geode"], models
        assert models[31] == "examplemod:layered_geode", models
        assert all(n.endswith(" Ancient Geode") for n in geodes)
        assert not set(geodes).intersection(contents[MOD])
        assert set(geodes).issubset(contents["Search Items"])
        assert "Universal Test Component" in contents[MOD]
        assert any(item.startswith("Workshop Builder") for item in contents[MOD])
        if enabled:
            assert MOVED.issubset(testing)
            assert [sum(item.startswith(prefix) for item in testing) for prefix in SAMPLES] == [16, 6, 5]
            assert testing.count("Random Test Pickaxe") == 1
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
    index = normal["creativeContents"][MOD].index("Random Test Pickaxe")
    assert index < 45
    point(normal, 17 + 18 * (index % 9), 26 + 18 * (index // 9))
    capture("creative-public-pickaxe")
    key("7")
    wait_for(lambda s: s.get("creativeHotbar", [])[6:7] == ["Restored Ancient Pickaxe"]
             and s["creativeFinishes"][6], "rolled pickaxe with operator items disabled")
    point(normal, 17 + 6 * 18, 120)
    capture("creative-public-rolled")
    point(normal, 90, 54, "click", "--repeat", "24", "--delay", "100", "5")
    process("xdotool", "mousemove", "--window", window, "5", "5")
    bottom = wait_for(lambda s: "Scaling Randomizer" in s.get("creativeGrid", []), "last rows of public tab")
    assert "Ascender" in bottom["creativeGrid"]
    capture("creative-equipment")
    select(bottom, GEODES)
    capture("creative-geodes")
    point(normal, 90, 54, "click", "--repeat", "3", "--delay", "120", "5")
    process("xdotool", "mousemove", "--window", window, "5", "5")
    last = normal["creativeContents"][GEODES][27:]
    expect(creativeGrid=last + [""] * 7)
    capture("creative-geodes-bottom")
    # Select the actual Tall entry in the second column of the final row.
    point(normal, 35, 98)
    time.sleep(.25)
    key("8")
    wait_for(lambda s: "creativeHotbar" in s and s["creativeHotbar"][7] == last[-1],
             "Tall Stormglass Ancient Geode in hotbar")
    capture("creative-geodes-tall")
    testing = inventory(True)
    select(testing, TEST)
    capture("creative-testing")
    # Take the same template by mouse and number key. The server must replace both copies.
    index = testing["creativeContents"][TEST].index("Random Test Pickaxe")
    x, y = 17 + 18 * (index % 9), 26 + 18 * (index // 9)
    point(testing, x, y, "click", "1")
    point(testing, 17 + 4 * 18, 120, "click", "1")
    point(testing, x, y)
    time.sleep(.25)
    key("6")
    wait_for(lambda s: s.get("creativeHotbar", [])[4:6] == ["Restored Ancient Pickaxe"] * 2
             and all(s["creativeFinishes"][4:6]), "two complete rolled pickaxes")
    point(testing, 17 + 4 * 18, 120)
    capture("creative-random-pickaxes")
    point(testing, 90, 54, "click", "5")
    process("xdotool", "mousemove", "--window", window, "5", "5")
    expect(creativeGrid=testing["creativeContents"][TEST][9:] + [""] * 2)
    capture("creative-testing-bottom")
    # Take the actual templates from Creative so the in-hand check exercises their components.
    normal = inventory(False)
    select(normal, GEODES)
    for slot, model in enumerate(("layered_geode", "banded_geode", "brine_geode"), 1):
        index = normal["creativeGeodeModels"].index("examplemod:" + model)
        name = normal["creativeContents"][GEODES][index]
        point(normal, 17 + 18 * (index % 9), 26 + 18 * (index // 9))
        time.sleep(.25)
        key(str(slot))
        wait_for(lambda s: "creativeHotbar" in s and s["creativeHotbar"][slot - 1] == name, name + " in hotbar")
    key("Escape")
    expect(screen="InGame")
    chat("item replace entity @s hotbar.3 with minecraft:iron_ingot")
    chat("tp @s ~ ~ ~ 0 32")
    process("xdotool", "keydown", "F3", "key", "d", "keyup", "F3")
    key("1")
    capture("creative-layered-held")
    key("f")
    time.sleep(.4)
    key("4")
    capture("creative-layered-iron")
    key("2")
    capture("creative-layered-banded")
    key("3")
    capture("creative-layered-brine")
    key("q")
    capture("creative-brine-dropped", 1.1)
    (qa / "creative-result.json").write_text(json.dumps({
        "pass": True, "scope": "creative", "normal": len(normal["creativeContents"][MOD]),
        "geodes": len(normal["creativeContents"][GEODES]), "testing": len(testing["creativeContents"][TEST]), "operatorToggle": [False, True, False]
    }))
