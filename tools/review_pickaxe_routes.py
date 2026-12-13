"""Additional pacing comparisons for a checkout containing both field and workshop branches.

Count eligible pyramids, not world distance. Chart positions use test_survey_pacing.
Direct drops are independent controls at the observed rate, not Java loot RNG replays.
For digs, assume every required part is recovered, with no cost for failed digs.
"""
from collections import Counter
from pathlib import Path
from random import Random
import pickaxe_pacing as pick
import test_survey_pacing as survey


def pyramids():
    repo = Path(__file__).resolve().parents[1]
    survey.check_source(repo)
    worlds, drops = Random(survey.TRIAL_SEED), Random(20261213)
    first, matched, both, missing = [], 0, 0, 0
    for _ in range(50000):
        seed = worlds.getrandbits(64)
        rx, rz = worlds.randrange(-2048, 2048), worlds.randrange(-2048, 2048)
        direct = None
        for step in range(32):
            x, z = survey.center(seed, rx + step, rz)
            chart = any(survey.roll(seed, x + dx, 53, z + dz) == 0 for dx, dz in survey.OFFSETS)
            if any(drops.randrange(pick.CACHE_DENOMINATOR) == 0 for _ in survey.OFFSETS):
                direct = direct or step + 1
            if chart:
                matched += direct is not None
                both += direct == step + 1
                first.append(direct or step + 1)
                break
        else:
            missing += 1
            first.append(direct)
    print('50k worlds, seed', survey.TRIAL_SEED, 'Y53, four eligible chests, control seed 20261213')
    print('No chart in 32', missing, 'direct by chart', matched, 'of which same pyramid', both)
    print('Direct OR chart in one pyramid', first.count(1))
    print('First direct OR chart p50, p90, fraction by 8, censored', pick.summary(first, 32))


def workshops():
    seeds = Random(20261213)
    prices, extra, baseline = Counter(), [], []
    for _ in range(20000):
        rng = Random(seeds.getrandbits(64))
        overlay = Random(seeds.getrandbits(64))
        supports = set()
        early = None
        for n in range(1, 101):
            part = pick.sniffer(rng)
            if part in pick.REQUIRED - pick.HEADS:
                supports.add(part)
            if overlay.randrange(20) == 0:
                early = early or n
            if part in pick.HEADS:
                prices[4 + 2 * (4 - len(supports))] += 1
                baseline.append(n)
                extra.append(early or n)
                break
        else:
            baseline.append(None)
            extra.append(early)
    print('20k dig streams seed 20261213, p50, p90, fraction by 8, censored')
    print('Default to head', pick.summary(baseline, 100))
    print('Optional 1/20 Desert study on same digs', pick.summary(extra, 100))
    print('Default assembly XP if all prior supports used', dict(prices))


def connector_after_station():
    # A successful chart or direct find supplies only the left tip. If players
    # build immediately, subsequent digs cannot offset the initial anvil cost.
    seeds = Random(20261213)
    costs = []
    for _ in range(20000):
        hunt = pick.hunt(Random(seeds.getrandbits(64)), 100)
        seeds.getrandbits(64)  # match the pacing script's independent chest stream
        costs.append(hunt.connector)
    print('Post-tip connector, 20k trials seed 20261213, p50, p90, fraction by 8, censored')
    print('Successful Sniffer digs after initial physical excavation', pick.summary(costs, 100))
    print('Total debris incl. fresh anvil built before digs',
          pick.summary([n + 1 if n is not None else None for n in costs], 101))


def finish_scenarios():
    # Three examples of a chosen finish, any of the five pickaxe slots, repeats permitted.
    # Model uniform sampling among the five parts conditional on a pickaxe-compatible roll.
    eligible = 0
    prev = 0
    for end, chance in pick.SNIFFER:
        eligible += (end - prev) * chance / 10000 * len(pick.REQUIRED) / len(pick.METAL)
        prev = end
    print('Hypothetical only. Same target, same uniforms, 20k trials seed 20261213')
    for pool in (24, 4):
        rng = Random(20261213)
        samples = []
        for _ in range(20000):
            hunt = Random(rng.getrandbits(64))
            matches = 0
            for n in range(1, 1001):
                if hunt.random() < eligible / pool:
                    matches += 1
                if matches == 3:
                    samples.append(n)
                    break
            else:
                samples.append(None)
        print('Pool', pool, 'Sniffer digs to three, p50, p90, fraction by 8, censored',
              pick.summary(samples, 1000))


if __name__ == '__main__':
    pyramids()
    workshops()
    connector_after_station()
    finish_scenarios()
