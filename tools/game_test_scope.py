"""Select a server GameTest group only for small, clearly isolated changes."""
import os
from pathlib import PurePosixPath
import subprocess

JAVA = "src/main/java/com/example/examplemod/"
# Shared code (registries, formats, XP, base anvil and specimen logic) deliberately
# has no shortcut. Extend this list only after checking the integration tests.
PREFIXES = {
    "field": ("Rootsnout", "Cruncher", "SurveyStand", "SurveyChart", "SurveyStation",
              "QuarryCache", "Regional", "HammerLesson"),
    "workshop": ("AnvilCanopy", "AnvilBasin", "Firebox", "AncientForge"),
    "equipment": ("StrengthVise", "ComponentStation", "PickaxeLevelSound"),
    "runes": ("Windwell", "ThreadSpool", "ThreadTrail", "Dispatch", "LapisMill"),
    "sculk": ("SkulkParasite", "SculkCollar"),
    "vault": ("Vault",),
}


def scope(paths):
    changes = {p for p in paths if not p.startswith("docs/") and not p.endswith(".md")}
    if not changes or len(changes) > 8:
        return "all"
    groups = set()
    for path in changes:
        if not path.startswith(JAVA) or not path.endswith(".java"):
            return "all"
        name = PurePosixPath(path).stem
        matches = [key for key, prefixes in PREFIXES.items() if name.startswith(prefixes)]
        if len(matches) != 1:
            return "all"
        groups.add(matches[0])
    return groups.pop() if len(groups) == 1 else "all"


def select(event, ref):
    if event not in ("push", "pull_request") or ref == "refs/heads/main" or ref.startswith("refs/tags/"):
        return "all"
    try:
        # Compare the whole branch, including both sides of renames. A documentation
        # follow-up must never hide shared code changed earlier in the PR.
        diff = subprocess.check_output([
            "git", "diff", "--no-renames", "--name-only", "-z", "origin/main...HEAD",
        ])
    except subprocess.CalledProcessError:
        return "all"
    return scope(os.fsdecode(diff).split("\0")[:-1])


if __name__ == "__main__":
    print(select(os.getenv("GITHUB_EVENT_NAME"), os.getenv("GITHUB_REF", "")))
