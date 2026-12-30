"""CLIENT_QA_SCOPE=geode-gallery GEODE_ENTRIES=fairyring,48,55 bash tools/client_qa/run.sh

Use a new disposable world. The fixture supplies Creative templates, a floor and assisted
camera positions. A real Survival player places and strikes each size with native mouse input.
"""
import json
import os

from creative import GEODES


def entries(names, requested):
    assert len(set(names)) == len(names) == 65, names
    catalog = [name.removesuffix(" Ancient Geode").lower() for name in names]
    assert catalog[-1] == "tall stormglass" and catalog[59] == "fairyring", catalog
    chosen = []
    for part in requested.lower().split(","):
        token = part.strip()
        entry = int(token) if token.isdecimal() else catalog.index(token) + 1
        if not 1 <= entry <= 64:
            raise ValueError("Use the regular entries 1–64. Tall has its own stormglass-recovery scope.")
        if entry not in chosen:
            chosen.append(entry)
    return [(entry, catalog[entry - 1]) for entry in chosen]


def validate(entry, name, span, study):
    assert study["physical"], "Legacy fallback. A version 2 study was required."
    assert study["kind"] == ("stormglass_regular" if name == "stormglass" else name), study
    assert study["span"] == span and study["width"] == study["height"] == span * 16, study
    assert study["finds"] == (2 if span == 3 and entry > 2 else 1), study
    assert study["cleared"] == 0 and study["condition"] == 100, study
    if entry > 32:
        assert study["source"] == "LAYERED" and study["recipe"], study
        assert study["recipe"] == study["shells"] + "/" + study["deposit"], study
        assert study["active"] == study["shells"].split("/")[0], study
    elif entry == 32:
        assert not study["recipe"] and study["source"] == "LAYERED", study
        caps = study["shells"].split("/")
        assert caps[0] and 1 <= len(caps) <= 3 and len(caps) == len(set(caps)), study
        assert study["active"] == caps[0], study
    elif entry > 2:
        assert study["source"] == study["deposit"] and not study["shells"], study


def run(qa, process, chat, command, expect, capture, wait_for, *, in_game=False):
    def key(value):
        process("xdotool", "key", str(value))

    def wait(label, predicate):
        def ready(state):
            g = state.get("gallery")
            return g and g["id"] == state["commandId"] and (g["error"] or predicate(g))
        result = wait_for(ready, label, timeout=10)["gallery"]
        assert not result["error"], result["error"]
        return result

    def camera(step):
        command("geode_gallery", entry=entry, span=span, step=step)
        return wait(step, lambda s: (s["aligned"] or (step == "aim" and "preview" in s)) and s["survival"] and
                    (s["flight"] if step == "crown" or s.get("flightRequired") else
                     s["ground"] and not s["flight"]))

    def clean(angle, label):
        camera(angle)
        key("F1")
        try:
            capture(prefix + label, .55)
        finally:
            key("F1")

    # Open the real Creative inventory once to build the world-bound tab contents.
    if not in_game:
        key("Escape")
    expect(screen="InGame")
    key("e")
    inventory = wait_for(lambda s: "creativeContents" in s, "live Creative tab")
    requested = os.getenv("GEODE_ENTRIES", "fairyring")
    if in_game:
        # The draft tracks the cases under review in its live queue.
        ledger = (qa.parents[1] / "docs/overnight/geode-progress.md").read_text()
        requested = ",".join(row.split("|")[1].strip() for row in ledger.splitlines()
                             if row.startswith("| ") and "| working |" in row)
        if not requested:
            key("Escape")
            return
    queue = entries(inventory["creativeContents"][GEODES], requested)
    key("Escape")
    expect(screen="InGame")
    rows = []
    report = {"scope": "geode-gallery", "assisted_aim": True, "rows": rows, "pass": False}
    rolls = int(os.getenv("GEODE_ROLLS","1"))
    queue = [(entry,name,r) for entry,name in queue for r in range(rolls if entry==32 else 1)]
    for index, (entry, name, repeat) in enumerate(queue):
        if index % 8 == 0:
            chat("time set noon")
            process("xdotool", "keydown", "F3", "key", "d", "keyup", "F3")
        for span, size in enumerate(("ordinary", "big", "massive"), 1):
            label = name if not repeat else name + str(repeat+1)
            prefix = f"geode-{entry:02}-{label}-{size}-"
            row = {"entry": entry, "name": name, "size": size, "prefix": prefix, "pass": False}
            rows.append(row)
            try:
                key(1)
                camera("floor")
                wait("fresh template over clear floor", lambda s: s["template"] and s["floor"] and not s["live"])
                process("xdotool", "click", "3")
                study = wait("actual placement", lambda s: s["live"] and s["empty"])
                row["study"] = study
                validate(entry, name, span, study)
                clean("eye", "eye")
                clean("crown", "crown")
                strokes = row["strokes"] = []
                count = {"fairyring": 9, "caldera": 8, "meteorite": 5, "brine": 3, "saltmarsh": 8, "evaporite": 5,
                         "rime": 8, "iceberg": 6, "snowfield": 6, "permafrost": 9,
                         "sunstone": 6, "copal": 2, "rosin": 6, "sundew": 8,
                         "obsidian": 2, "scoria": 2, "kiln": 4, "aftershock": 4, "tempest": 12,
                         "eclipse": 3, "aurora": 13, "morel": 4, "truffle": 6, "lichen": 6,
                         "atoll": 2, "lagoon": 4, "nacre": 6, "mica": 4, "faulted": 2,
                         "frostbound": 4, "riverbed": 2, "amber": 2, "basalt": 8,
                         "whispering": 3, "brood": 2, "starfall": 3, "coral": 2, "bog": 4, "dripstone": 4, "mycelial": 4}.get(name, 1)
                if entry == 32:
                    count = 24
                cleared = 0
                if entry == 2:
                    assert study["locked"], study
                    camera("crunch")
                    wait("live Cruncher bite", lambda s: s["biting"])
                    capture(prefix + "bite", .12)
                    cracked = wait("Cruncher release", lambda s: not s["locked"] and s["cleared"] > 0)
                    assert cracked["seed"] == study["seed"] and cracked["condition"] == 100
                    cleared = cracked["cleared"]
                    clean("eye", "cracked")
                for index_in_bed in range(count):
                    target = camera("aim")
                    assert 2 <= target["slot"] <= 4, target
                    key(target["slot"])
                    aim = wait("client preview", lambda s: s["correctTool"] and s["ready"] and "preview" in s)
                    assert aim["safe"] and aim["preview"] > 0 and 0 < aim["distance"] <= 4.5, aim
                    if not index_in_bed:
                        row["aim"] = aim
                        capture(prefix + "aim")
                    elif aim["active"] != strokes[-1]["aim"]["active"]:
                        capture(prefix + aim["active"].lower() + "-aim")
                    process("xdotool", "click", "3")
                    after = wait("paid stroke", lambda s: s.get("cleared", 0) > cleared and s["wear"] > aim["wear"])
                    strokes.append({"aim": aim, "after": after})
                    cleared += aim["preview"]
                    assert after["wear"] == aim["wear"] + 1 and after["condition"] == 100, after
                    assert after["matches"] and after["cleared"] == cleared, after
                    assert after["seed"] == study["seed"] and after["kind"] == study["kind"], after
                    if not index_in_bed:
                        row["after"] = after
                        row["worked_view"] = "crown" if aim["side"] == "UP" else "eye"
                        key(1)
                        clean(row["worked_view"], "worked")
                    if count > 1 and after["active"] != aim["active"]:
                        clean("crown", after["active"].lower() or "opened")
                    if entry == 32 and not after["capsActive"]:
                        if after["active"]:
                            clean("crown","opened")
                        break
                if entry == 32:
                    assert not after["capsActive"], after
                else:
                    assert count == 1 or after["active"] == {"meteorite": "CINDER", "copal": "HONEYCOMB", "kiln": "BASALT", "aftershock": "FAULTED", "amber": "AMBER", "brood": "BROOD", "starfall": "STARFALL"}.get(name, ""), after
                row["pass"] = True
                print("GEODE_GALLERY_PASS", prefix, aim["tool"], aim["side"], after["cleared"], flush=True)
            except AssertionError as failure:
                row["error"] = str(failure)
                print("GEODE_GALLERY_FAILED", prefix, failure, flush=True)
                capture(prefix + "failed")
            (qa / "geode-gallery.json").write_text(json.dumps(report, indent=2))
    key(1)
    failures = [row["prefix"] for row in rows if not row["pass"]]
    report["pass"] = not failures
    (qa / "geode-gallery.json").write_text(json.dumps(report, indent=2))
    assert not failures, f"Failed cases {failures}. Details in geode-gallery.json."
    (qa / "result.json").write_text(json.dumps(report, indent=2))
