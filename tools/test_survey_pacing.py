"""Reproduce #96's chart roll on four chest positions per pyramid, with no game install.

This is conditional on visiting eligible pyramids. Use adjacent random-spread regions
as a repeatable same-world sequence, without trying to predict terrain or biomes.
All four chest origins must be valid and have fewer than 26 preexisting loot stacks.
"""
import argparse
from collections import Counter
from itertools import combinations
from math import ceil, log, sqrt
from pathlib import Path
from random import Random

TRIAL_SEED = 0x41746C6173
MULT = 0x5DEECE66D
MASK = (1 << 48) - 1
# DesertPyramidPiece places the four chests two blocks from the center at local (10,-11,10).
OFFSETS = ((-2, 0), (2, 0), (0, -2), (0, 2))
SIDES = "WENS"


def next24(state):
    """Java Random.nextInt(24), including the rejection of the last 8 possible values."""
    while True:
        state = (state * MULT + 11) & MASK
        bits = state >> 17
        if bits < (1 << 31) // 24 * 24:
            return state, bits % 24


def center(seed, rx, rz):
    # Vanilla desert_pyramids random_spread, spacing 32 chunks, separation 8, linear.
    salt = seed + rx * 341873128712 + rz * 132897987541 + 14357617
    state, dx = next24((salt ^ MULT) & MASK)
    _, dz = next24(state)
    return (rx * 32 + dx) * 16 + 10, (rz * 32 + dz) * 16 + 10


def roll(seed, x, y, z, fold=True):
    # BlockPos.asLong. Truncate the Java long before the unsigned right shift.
    pos = ((x & 0x3FFFFFF) << 38) | ((z & 0x3FFFFFF) << 12) | (y & 4095)
    chart_seed = (seed ^ (pos * 0x9E3779B97F4A7C15) ^ 0x41746C6173) & ((1 << 64) - 1)
    if fold:
        chart_seed ^= chart_seed >> 32
    # RandomSource.create(long) uses the legacy Java LCG. nextInt(8) takes its top 3 bits.
    return (((chart_seed ^ MULT) * MULT + 11) & MASK) >> 45


def check_source(repo):
    src = repo / "src/main/java/com/example/examplemod"
    cache = "".join((src / "QuarryCacheLoot.java").read_text().split())
    modifier = "".join((src / "SpecimenCacheLootModifier.java").read_text().split())
    assert ("longroll=seed^chest.asLong()*0x9e3779b97f4a7c15L^0x41746c6173L;"
            "returnRandomSource.create(roll^(roll>>>32)).nextInt(8)==0") in cache, "Update chart model"
    assert "origin!=null&&loot.size()<26&&QuarryCacheLoot.chartAt(" in modifier
    assert "if(random.nextInt(10)!=0)returnloot;" in modifier, "Update the control"
    # Reference values from java.util.Random including negative world and block coordinates.
    for seed, expected, rolls in [(0, (-1510, 1034), (0, 4, 5, 7)),
                                   (42, (-1398, 1162), (7, 1, 4, 1)),
                                   (-199, (-1350, 1210), (5, 6, 3, 1))]:
        x, z = center(seed, -3, 2)
        assert (x, z) == expected
        assert tuple(roll(seed, x + dx, 53, z + dz) for dx, dz in OFFSETS) == rolls
    # Pre-fix, adding 1024 to x changes only bits 48..63 of the packed position.
    x, z = -1512, 1034  # west chest in the first reference pyramid
    assert roll(0, x, 53, z, False) == roll(0, x + 1024, 53, z, False)
    assert roll(0, x, 53, z) == 0 and roll(0, x + 1024, 53, z) == 2


def simulate(trials, y):
    rng = Random(TRIAL_SEED)
    patterns, waits = Counter(), Counter()
    identical = changed = 0
    for _ in range(trials):
        seed = rng.getrandbits(64)
        rx, rz = rng.randrange(-2048, 2048), rng.randrange(-2048, 2048)
        # Use only the first candidate for the unbiased four-chest pattern histogram.
        for step in range(32):
            x, z = center(seed, rx + step, rz)
            rolls = tuple(roll(seed, x + dx, y, z + dz) for dx, dz in OFFSETS)
            if step == 0:
                patterns[tuple(r == 0 for r in rolls)] += 1
                # Same-seed position probe, without claiming a pyramid exists to the east.
                east = roll(seed, x - 2 + 1024, y, z)
                identical += rolls[0] == east
                changed += (rolls[0] == 0) != (east == 0)
            if 0 in rolls:
                waits[step + 1] += 1
                break
        else:
            waits[33] += 1  # censored, never count these as a success
    return patterns, waits, identical, changed


def report(trials, y):
    patterns, waits, identical, changed = simulate(trials, y)
    p = [sum(n for hits, n in patterns.items() if hits[i]) / trials for i in range(4)]
    found = waits[1] / trials
    duplicates = sum(n for hits, n in patterns.items() if sum(hits) >= 2) / trials
    print(f"Seed {TRIAL_SEED}, {trials:,} worlds, fixed chest y={y}, all four eligible")
    print("Chart per chest", f"{sum(p)/4:.3%}", *(f"{s}={q:.3%}" for s, q in zip(SIDES, p)))
    for i, j in combinations(range(4), 2):
        both = sum(n for hits, n in patterns.items() if hits[i] and hits[j]) / trials
        sd = sqrt(p[i] * p[j] * (1 - p[i]) * (1 - p[j]))
        phi = (both - p[i] * p[j]) / sd if sd else float("nan")
        print(f"{SIDES[i]}{SIDES[j]}  both={both:.3%}  correlation={phi:+.4f}")
    error = 1.96 * sqrt(found * (1 - found) / trials)
    print(f"Chart per pyramid {found:.3%} ± {error:.3%} (approx. 95% sampling error), "
          f"independent 1/8 reference {1-(7/8)**4:.3%}, "
          f"two or more {duplicates:.3%}")
    print(f"Same-seed eastward candidates, no success in 32 for {waits[33]} worlds")
    for q in (.5, .9):
        actual = next((n for n in range(1, 33)
                       if sum(waits[k] for k in range(1, n + 1)) >= q * trials), ">32")
        control = ceil(log(1 - q) / (4 * log(.9)))
        print(f"p{round(q*100)} pyramids to first chart {actual}, direct find {control}")
    print(f"Legacy direct find control 10% per chest, {1-.9**4:.3%} per pyramid (independent).")
    print(f"x + 1024 probe, identical rolls {identical/trials:.3%} (was 100%), "
          f"chart decision changed {changed/trials:.3%} (was 0%).")
    print("No biome, travel, station availability or loot capacity rates are estimated.")


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--repo", type=Path, default=Path(__file__).resolve().parents[1])
    parser.add_argument("--trials", type=int, default=250_000)
    parser.add_argument("--y", type=int, default=53, help="fixed chest elevation for this scenario")
    args = parser.parse_args()
    if args.trials <= 0:
        parser.error("The trial count must be positive.")
    check_source(args.repo)
    report(args.trials, args.y)
