"""Place and use the instruments through Minecraft's native input path."""
import json
import time


def run(qa, process, chat, command, expect, capture, wait_for, window, physical):
    def key(name):
        process("xdotool", "key", str(name))

    def use():
        time.sleep(.3)
        process("xdotool", "click", "3")

    def public_equipment():
        command("operator_items", enabled=False)
        key("e")
        ui = wait_for(lambda s: "creativeContents" in s, "public Creative inventory")
        tab = "Ancient Discoveries"
        gear = {1: "Strata Imager", 5: "Comparison Microscope"}
        for group in (tab, "Functional Blocks", "Search Items"):
            assert set(gear.values()).issubset(ui["creativeContents"][group]), group

        def point(x, y, *args):
            px, py = physical(ui, (ui["guiWidth"]-195)//2+x, (ui["guiHeight"]-136)//2+y)
            process("xdotool", "mousemove", "--window", window, str(px), str(py), *args)

        if tab not in ui["creativeTabs"]:
            point(185, -40, "click", "1")
            ui = wait_for(lambda s: tab in s.get("creativeTabs", {}), "public mod tab")
        location = ui["creativeTabs"][tab]
        point(27*location["column"]+13, -15 if location["top"] else 149, "click", "1")
        grid = ui["creativeContents"][tab][:45]
        expect(creativeGrid=grid)
        for slot, name in gear.items():
            index = grid.index(name)
            point(17 + 18*(index % 9), 26 + 18*(index // 9))
            time.sleep(.25)
            key(slot)
            wait_for(lambda s: s.get("creativeHotbar", [""]*9)[slot - 1] == name, name + " from Creative")
            capture("lab-public-" + str(slot))
        key("Escape")
        expect(screen="InGame")

    def beside_iron(slot, name):
        held = {1: "imager", 5: "scope"}[slot]
        key(4)
        expect(labHeld="iron", labIron=False)
        key("f")
        expect(labHeld="empty", labIron=True)
        key(slot)
        expect(labIron=True, labHeld=held)
        capture("lab-" + name)
        key("f")
        expect(labHeld="iron", labIron=False)
        capture("lab-" + name + "-left")
        key("f")
        expect(labIron=True, labHeld=held)
        key(4)
        expect(labHeld="empty")
        key("f")
        expect(labHeld="iron", labIron=False)
        key(slot)
        expect(labHeld=held)

    def inspect(camera, name):
        command("lab_" + camera)
        time.sleep(.6)
        expect(labHud=True)
        key("F1")
        expect(labHud=False)
        capture("lab-" + name)
        key("F1")
        expect(labHud=True)

    def retrieve(camera, part, other):
        command("lab_" + camera)
        expect(labSlide=part, labPart="empty")
        capture("lab-scope-aim-" + part)
        process("xdotool", "keydown", "Shift_L")
        try:
            expect(labSneaking=True, labSlide=part)
            capture("lab-scope-take-" + part)
            use()
            expect(labPart=part, labA=-1, labB=other)
        finally:
            process("xdotool", "keyup", "Shift_L")

    key("Escape")
    expect(screen="InGame")
    public_equipment()
    chat("time set noon")
    command("lab_fixture")
    key(1)
    expect(labHeld="imager", labAim="stand")
    time.sleep(2.5)
    process("xdotool", "keydown", "F3", "key", "d", "keyup", "F3")
    beside_iron(1, "held")
    use()
    expect(labHeld="empty", labActive=False, labFacing="NORTH", labView=0)
    inspect("detail", "parked")
    command("lab_panel")
    expect(labAim="panel")
    use()
    expect(labActive=False, labView=0)
    capture("lab-hint")

    command("lab_place")
    key(2)
    expect(labHeld="sample", labAim="base")
    use()
    # A client prediction starts as PLAIN. Do not teleport the operator to
    # the panel until the specimen's own server payload has arrived.
    placed = expect(labHeld="empty", labCleared=0, labActive=False, labDeposit="BASALT")
    capture("lab-mounted")
    command("lab_panel")
    expect(labAim="panel")
    use()
    top = expect(labActive=True, labView=1, labCleared=0, labCondition=100)
    targets = top["labTargets"]
    assert targets > 0, top
    capture("lab-reading")
    inspect("detail", "top")
    inspect("rail", "carriage")
    inspect("overview", "reef")
    command("lab_brush")
    key(3)
    expect(labHeld="brush", labAim="sample", labBrushable=True)
    capture("lab-brush")
    use()
    cut = wait_for(lambda s: s.get("labCleared", 0) > 0 and s.get("labTargets") != targets,
                   "new surface measurement after the first brush stroke")
    assert cut["labCondition"] == 100
    key(1)
    expect(labHeld="empty")
    inspect("detail", "after")
    inspect("shade", "shade")
    command("lab_panel")
    expect(labAim="panel")
    use()
    side = expect(labView=2, labCleared=cut["labCleared"], labCondition=100)
    assert side["labRows"] == placed["labStudyRows"], side
    inspect("panel", "north")
    command("lab_key")
    expect(labAim="panel")
    use()
    expect(labView=1, labTargets=cut["labTargets"])
    command("lab_panel")
    expect(labAim="panel")
    use()
    expect(labView=2, labTargets=side["labTargets"])
    command("lab_pickup")
    expect(labAim="sample", labHeld="empty")
    time.sleep(.6)
    process("xdotool", "keydown", "Shift_L")
    try:
        expect(labSneaking=True, labAim="sample")
        use()
        expect(labHeld="sample", labActive=False, labTargets=0)
    finally:
        process("xdotool", "keyup", "Shift_L")
    inspect("panel", "empty")
    command("lab_place")
    expect(labAim="base", labHeld="sample", labSneaking=False)
    use()
    expect(labActive=True, labView=2, labTargets=side["labTargets"],
           labCleared=cut["labCleared"], labCondition=100)
    inspect("detail", "returned")

    command("lab_scope")
    key(5)
    expect(labSlide="base", labPart="scope")
    beside_iron(5, "scope-held")
    use()
    expect(labPart="empty", labA=-1, labB=-1)
    inspect("pair", "scope-parked")
    command("lab_left")
    key(6)
    expect(labSlide="left", labPart="left")
    use()
    expect(labPart="empty", labA=90, labB=-1)
    command("lab_right")
    key(7)
    expect(labSlide="right", labPart="right")
    use()
    expect(labPart="empty", labA=90, labB=100)
    inspect("pair", "scope-pair")
    inspect("room", "both")
    command("lab_left")
    expect(labPart="empty", labSlide="left")
    use()
    view = expect(screen="MicroscopeScreen", labZoom=5, labPanned=False)
    capture("lab-scope-view")
    px, py = physical(view, (view["guiWidth"]-310)//2+210, (view["guiHeight"]-224)//2+31)
    process("xdotool", "mousemove", "--window", window, str(px), str(py))
    capture("lab-scope-grade")
    process("xdotool", "mousemove", "--window", window, "5", "5")
    process("xdotool", "click", "--repeat", "4", "--delay", "180", "4")
    wait_for(lambda s: s.get("labZoom", 0) > 5, "wheel magnification")
    capture("lab-scope-detail")
    process("xdotool", "mousemove", "--window", window, str(view["windowWidth"]//3),
            str(view["windowHeight"]//2), "mousedown", "1")
    try:
        for _ in range(4):
            time.sleep(.15)
            process("xdotool", "mousemove_relative", "12", "9")
        expect(labPanned=True)
    finally:
        process("xdotool", "mouseup", "1")
    capture("lab-scope-pan")
    key("Escape")
    expect(screen="InGame", labA=90, labB=100)
    retrieve("take", "left", 100)
    key(1)
    expect(labPart="empty", labSneaking=False)
    inspect("pair", "scope-retrieve")
    command("lab_right")
    expect(labSlide="right", labPart="empty")
    use()
    expect(screen="MicroscopeScreen", labZoom=5, labPanned=False)
    capture("lab-scope-single")
    key("Escape")
    expect(screen="InGame", labA=-1, labB=100)
    retrieve("take_right", "right", -1)
    key(6)
    expect(labPart="empty", labSneaking=False, labOccupied=0)
    inspect("pair", "scope-cleared")

    # Deliberately unscored mixed components, one with a long name.
    command("lab_mixed")
    for slot, part, tray, occupied in ((2, "bridge", "left", 1), (5, "connector", "right", 3)):
        command("lab_" + tray)
        key(slot)
        expect(labSlide=tray, labPart=part)
        use()
        expect(labPart="empty", labOccupied=occupied, labA=-1, labB=-1)
    inspect("pair", "scope-plain")
    command("lab_left")
    expect(labPart="empty", labSlide="left")
    use()
    expect(screen="MicroscopeScreen", labZoom=5, labOccupied=3)
    capture("lab-scope-mixed")
    key("Escape")
    expect(screen="InGame", labOccupied=3)
    key(6)
    expect(labPart="empty")
    result = {"pass": True, "microscope": True, "scope": "lab", "before": targets, "after": cut["labTargets"],
              "cleared": cut["labCleared"], "north": side["labTargets"], "rows": side["labRows"]}
    (qa / "result.json").write_text(json.dumps(result, indent=2))
    print("LAB_NATIVE_PASS", result, flush=True)
