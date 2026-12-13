"""Simulate first pickaxe acquisition. See docs/PICKAXE_PACING.md for assumptions."""
import argparse
import math
import random
from dataclasses import dataclass

# SnifferDebrisLootModifier -> ArchaeologyContent.specimen(false) -> ArtifactProfile.roll.
# Each upper bound is an exclusive cumulative percent. Each conditional parts
# chance is the share left over after the core and alloy rolls.
SNIFFER = ((70, 55), (95, 75), (100, 55))
HEADS = {"PICKAXE_LEFT", "PICKAXE_BRIDGE", "PICKAXE_RIGHT"}
CONNECTOR = "TOOL_CONNECTOR"
REQUIRED = HEADS | {CONNECTOR, "TOOL_HANDLE"}
METAL = (
    "PICKAXE_LEFT", "PICKAXE_BRIDGE", "PICKAXE_RIGHT", CONNECTOR,
    "TOOL_HANDLE", "SWORD_BLADE", "AXE_HEAD", "SHOVEL_HEAD", "HOE_HEAD",
    "MACE_HEAD", "SPEAR_TIP",
)
CACHE_DENOMINATOR = 10  # SpecimenCacheLootModifier, per eligible chest
ANVIL_INGOTS = 3 * 9 + 4
BATCHES = math.ceil(ANVIL_INGOTS / 4)
SPLIT_SCRAP = 9


def sniffer(rng):
    rarity = rng.randrange(100)
    for upper, chance in SNIFFER:
        if rarity < upper:
            return rng.choice(METAL) if rng.randrange(100) < chance else None


def fresh_debris(digs):
    """Every successful dig also supplies one scrap. Smelt extra debris only if needed."""
    missing = max(0, BATCHES - digs)
    return digs + math.ceil(missing / SPLIT_SCRAP)


@dataclass(frozen=True)
class Hunt:
    head: int | None
    connector: int | None
    all_five: int | None

    def head_and_connector(self):
        if self.head is not None and self.connector is not None:
            return max(self.head, self.connector)


def hunt(rng, limit):
    # All goals share the same dig stream, including duplicates and non-parts.
    first = {}
    for n in range(1, limit + 1):
        part = sniffer(rng)
        if part in REQUIRED:
            first.setdefault(part, n)
            if len(first) == len(REQUIRED):
                break
    return Hunt(
        min((first[p] for p in HEADS if p in first), default=None),
        first.get(CONNECTOR),
        max(first.values()) if len(first) == len(REQUIRED) else None,
    )


def cache(rng, limit):
    for n in range(1, limit + 1):
        if rng.randrange(CACHE_DENOMINATOR) == 0:
            return n


def matching_donors(rng, families, limit):
    """What-if only. All three donors can occupy the same slot."""
    matches = 0
    for n in range(1, limit + 1):
        if rng.randrange(families) == 0:
            matches += 1
            if matches == 3:
                return n


def summary(samples, limit):
    # Failed searches rank after every success. Keep them in the denominator.
    successes = sorted(n for n in samples if n is not None)
    count = len(samples)

    def quantile(percent):
        rank = math.ceil(count * percent / 100)
        return successes[rank - 1] if rank <= len(successes) else f">{limit}"

    within = sum(n <= 8 for n in successes) / count
    return quantile(50), quantile(90), within, count - len(successes)


def report(label, samples, limit):
    p50, p90, within, misses = summary(samples, limit)
    print(f"{label:43} {p50:>5} {p90:>5} {within:>7.2%} {misses:>8}")


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--seed", type=int, default=20261213)
    parser.add_argument("--runs", type=int, default=20000)
    parser.add_argument("--limit", type=int, default=100, help="maximum digs or chest rolls per hunt")
    parser.add_argument("--finish-pool", type=int, action="append", default=[],
                        help="optional hypothetical uniform pool of eligible finishes, repeatable")
    args = parser.parse_args()
    if any(families < 1 for families in args.finish_pool):
        parser.error("positive finish pool size required")
    if args.runs < 1 or args.limit < 8:
        parser.error("need positive runs and a limit of at least 8 for the by-8 column")
    # Separate streams for each hunt so shortening the cap preserves every trial prefix.
    seeds = random.Random(args.seed)
    hunts = []
    caches = []
    for _ in range(args.runs):
        hunts.append(hunt(random.Random(seeds.getrandbits(64)), args.limit))
        caches.append(cache(random.Random(seeds.getrandbits(64)), args.limit))
    print(f"Seed {args.seed}, {args.runs:,} hunts, cap {args.limit} per source")
    print(f"{'Milestone and counted resource':43}   p50   p90    by 8   missed")
    report("Reconstruction Table / digs", [h.all_five for h in hunts], args.limit)
    report("First head / digs", [h.head for h in hunts], args.limit)
    report("First head + new anvil / debris",
           [fresh_debris(h.head) if h.head else None for h in hunts], args.limit)
    report("Head and ancient connector / digs", [h.head_and_connector() for h in hunts], args.limit)
    report("Pyramid left tip / chests", caches, args.limit)
    if args.finish_pool:
        print("Cosmetic scenarios only, per eligible recovered part. No live finish drops.")
        for families in args.finish_pool:
            sims = random.Random(args.seed ^ families)
            counts = [matching_donors(random.Random(sims.getrandbits(64)), families, args.limit)
                      for _ in range(args.runs)]
            report(f"Three matching donors / pool of {families}", counts, args.limit)
    print(f"New anvil: {ANVIL_INGOTS} ancient ingots, {BATCHES} firings, "
          f"{BATCHES} scrap, {BATCHES} gold, {2 * BATCHES} iron.")
    print("Four forged fittings + assembly: 4 copper, 4 iron, 12 XP. One swap: 2 XP.")


if __name__ == "__main__":
    main()
