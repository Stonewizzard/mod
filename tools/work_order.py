"""Print one Ancient Discoveries brief from the versioned Markdown, without network access."""
import argparse
import re
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1] / "docs" / "workflows"
ROLES = ("concept", "implementation", "texture", "integration", "judge")


def sections(document):
    for part in re.split(r"(?m)^## ", document)[1:]:
        heading, _, body = part.partition("\n")
        yield heading, body.strip()


def orders():
    index = {}
    shared = (ROOT / "README.md").read_text(encoding="utf-8")
    rules = dict(sections(shared))
    for path in sorted(ROOT.glob("*.md")):
        document = path.read_text(encoding="utf-8")
        for heading, body in sections(document):
            number = heading.split()[0]
            if not number.isdecimal():
                continue
            if number in index or not body:
                raise ValueError(f"Duplicate or empty assignment {heading}")
            context = "" if path.name == "README.md" else document.split("\n## ", 1)[0]
            index[number] = (heading, context, body)
    if set(index) != {f"{i:02}" for i in range(1, 21)}:
        raise ValueError("Expected one work order for each of 01–20")
    return index, rules


def main():
    index, rules = orders()
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("number", nargs="?", choices=sorted(index))
    parser.add_argument("role", nargs="?", choices=ROLES)
    args = parser.parse_args()
    if not args.number:
        for key in sorted(index):
            print(index[key][0])
        return
    heading, context, body = index[args.number]
    roles = rules["Roles in each workflow"]
    if args.role:
        roles = next(line for line in roles.splitlines()
                     if line.startswith(f"- **{args.role.title()}**"))
    print(f"# {heading}")
    print("Read HANDOFF.md, AGENTS.md and docs/workflows/README.md first. Check active PRs.")
    print("Work in an isolated checkout. Preserve saves and existing systems. Never auto-merge.")
    for part in (roles, rules["Player direction"], context, body,
                 rules["Shared technical agreements"], rules["Visual review"]):
        if part:
            print("\n" + part.strip())


if __name__ == "__main__":
    main()
