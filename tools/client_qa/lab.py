"""Place and use the instruments through Minecraft's native input path."""
import json
import time


def run(qa, process, chat, command, expect, capture, wait_for):
    def key(name):
        process("xdotool", "key", str(name))

    def use():
        time.sleep(.3)
        process("xdotool", "click", "3")

    def inspect(camera, name):
        command("lab_" + camera)
        time.sleep(.6)
        key("F1")
        capture("lab-" + name)
        key("F1")

    key("Escape")
    expect(screen="InGame")
    chat("time set noon")
    command("lab_fixture")
    key(1)
    expect(labHeld="imager", labAim="stand")
    capture("lab-held")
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
    expect(labHeld="empty", labCleared=0, labActive=False)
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
    assert side["labRows"] > top["labRows"], side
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
    result = {"pass": True, "scope": "lab", "before": targets, "after": cut["labTargets"],
              "cleared": cut["labCleared"], "north": side["labTargets"], "rows": side["labRows"]}
    (qa / "result.json").write_text(json.dumps(result, indent=2))
    print("LAB_NATIVE_PASS", result, flush=True)
