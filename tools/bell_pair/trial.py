"""Record and verify one private Survival Witness Stone trial. No client seeds its own inventory."""
import json
import os
from pathlib import Path
import re
import signal
import sys
import tempfile
import uuid

ROOT = Path(__file__).resolve().parents[2]
sys.path.insert(0, str(ROOT / 'tools'))
from pair_qa.recording import Recording
from spindle_pair.run import OPTIONS, check, stage_run

PLAYERS = A, B = ('BellA', 'BellB')
MISSED = int(os.environ.get('BELL_LATE', '0'))
check(MISSED in (0, 1, 2), 'BELL_LATE must be 0, 1 or 2')
RESULTS = ROOT / 'build/bell-pair-results'
if MISSED:
    RESULTS = RESULTS / f'late-{MISSED}'
USES = [('LOAD', A), ('PREVIEW', A), ('REFUSE', B), ('CONFIRM', A), ('BUSY', B)]


def audit_arrival(server, clients, result, missed):
    returning = 61 + 17 * missed - 14
    next_hit = returning + 14
    travel = re.findall(r'BELL_TRAVEL (OUT|IN) (\d+)', server)
    check(travel == [('OUT', str(result['busyAt'])), ('IN', str(returning))]
          and result['busyAt'] < 61, 'Wrong departure or return')
    ranges = re.findall(r'BELL_RANGE (\d+) (true|false) (\d+)', server)
    check([(int(t), near == 'true') for t, near, _ in ranges]
          == [(t, i >= missed) for i, t in enumerate(result['strikes'])], 'B was in the wrong range')
    hits = [int(ms) for _, _, ms in ranges]
    gone = re.findall(r'BELL_GONE (\d+)', clients[B])
    check(len(gone) == 1 and int(gone[0]) <= hits[0], 'Missing off-site frame before strike one')
    swings = []
    for n, ms, left, drawn, angle, tongue in re.findall(
            r'BELL_SWING (\d+) (\d+) (\d+) (\S+) (\S+) (\S+)', clients[B]):
        swings.append((int(n), int(ms), int(left), float(drawn), float(angle), float(tongue)))
    check(swings and hits[missed-1] < swings[0][1] <= hits[missed], 'No fresh presented swing between strikes')
    active = [(int(n), int(left)) for n, ms, left in re.findall(
        r'BELL_FRAME (\d+) (\d+) 5 (\d+) 1', clients[B]) if int(ms) > int(gone[0])]
    check([(s[0], s[2]) for s in swings] == active, 'Missing presented Bell frames on return')
    check(all(returning <= 168 - left and 168 - left - .001 <= drawn <= 170 - left + .001
              for _, _, left, drawn, _, _ in swings)
          and all(b[2] <= a[2] for a, b in zip(swings, swings[1:])), 'Rewound or stale countdown')
    before = [s for s in swings if s[1] <= hits[missed] and s[3] < next_hit]
    check(len(before) >= 2 and any(abs(s[4] - before[0][4]) > .01 for s in before),
          'No moving shell presented before the next strike')
    result['arrival'] = dict(missed=missed, departed=result['busyAt'], absentMs=int(gone[0]),
                             returnAt=returning, firstSwing=swings[0], beforeNext=len(before), strikeMs=hits)
    for name in PLAYERS:
        skip = missed if name == B else 0
        received = [(int(ms), int(t), float(v), float(p)) for ms, t, v, p in re.findall(
            r'BELL_RECEIVE (\d+) (\d+) (\S+) (\S+)', clients[name])]
        starts = [int(ms) for ms in re.findall(r'BELL_START (\d+)', clients[name])]
        check(len(starts) == len(received) == 3 - skip, f'Missing or repeated {name} sound')
        for i, ((ms, at, volume, pitch), start) in enumerate(zip(received, starts), skip):
            # The sync interval is two ticks. A sound packet can precede its own block update.
            tick = result['strikes'][i]
            check(hits[i] <= ms <= start and (i == 2 or start < hits[i+1])
                  and tick - 4 <= at <= tick and pitch == .772 and volume == result['volumes'][i],
                  f'Wrong strike {i+1} on {name}')
        result['views'][name].update(received=received, channelStartMs=starts)


def audit(server, clients, token):
    outputs = re.findall(r'BELL_RESULT (\{.*\})', server)
    check(len(outputs) == 1, 'Expected one committed result')
    result = json.loads(outputs[0])
    uses = re.findall(r'BELL_USE (\w+) (\w+)', server)
    check(uses[:5] == USES and sorted(uses[5:]) == [('RACE', A), ('RACE', B)], 'Wrong packet order')
    check(result['mark'] == token and result['held'] == 1 and result['drops'] == 0 and result['survivor']
          and result['winner'] == uses[5][1] and result['xp'] == [27, 11], 'Wrong transfer')
    check(result['ticks'] == 168 and result['strikes'] == [61, 78, 95] and 0 < result['busyAt'] < 168,
          'Missed a beat or an active use')
    tapered = os.environ.get('BELL_TAPER') == '1'
    levels = re.findall(r'PAIR_STRIKE tick=(\d+) volume=([.\d]+) pitch=([.\d]+)', server)
    expected_levels = [0.90, 0.070, 0.040] if tapered else [0.90, 0.57, 0.32]
    check([(int(tick), float(volume), float(pitch)) for tick, volume, pitch in levels]
          == [(t, v, .772) for t, v in zip([61, 78, 95], expected_levels)], 'Wrong bell envelope')
    result['volumes'] = expected_levels
    result['raceGap'] = result['raceTicks'][uses[6][1]] - result['raceTicks'][uses[5][1]]
    check(result['raceGap'] >= 0, 'Race timestamps reversed')
    ids = re.search(r'PAIR_BEGIN stage=1 players=([\w-]+),([\w-]+) peers=(\S+)', server)
    check(ids and ids[1] != ids[2], 'Missing distinct players')
    result['views'] = {}
    for name, identity in zip(PLAYERS, ids.groups()[:2]):
        log = clients[name]
        check(f'PAIR_CONNECTED stage=1 user={name} uuid={identity}' in log, f'Missing {name}')
        expected = [(cue, who) for cue, who in uses if who == name]
        check(re.findall(r'BELL_USE (\w+) (\w+)', log) == expected, f'Wrong client actions for {name}')
        check(re.findall(r'BELL_ACK (\w+) (\w+)', log) == [('WATCH', name), ('DONE', name)],
              f'Unverified result for {name}')
        hits = re.findall(r'BELL_HIT (\w+) (\w+) (\w+) ([.\d]+) (\w+)', log)
        check([(cue, who) for cue, who, *_ in hits] == expected, f'Missing aim for {name}')
        for cue, _, control, distance, crouch in hits:
            pull = cue in ('PREVIEW', 'REFUSE', 'CONFIRM')
            check(control == ('PULL' if pull else 'TARGET') and 0 < float(distance) <= 4.5
                  and crouch == str(cue in ('REFUSE', 'CONFIRM')).lower(), f'Invalid {name} use on {cue}')
        frames = [tuple(map(int, row)) for row in re.findall(r'BELL_FRAME (\d+) (\d+) (\d+) (\d+) (\d+)', log)]
        check([row[0] for row in frames] == list(range(1, len(frames) + 1)), f'Missing {name} flips')
        # Do not infer a frame per game tick. Repeated client states and skipped countdown values are legal.
        phases = []
        active = []
        for number, ms, phase, left, rolls in frames:
            if not phases or phases[-1] != (phase, rolls):
                phases.append((phase, rolls))
            if phase == 5:
                check(0 < left <= 168, f'Invalid countdown for {name}')
                active.append([number, ms, left])
            else:
                check(left == 0, f'Running clock during idle for {name}')
        check(phases in ([(0, 2), (5, 1), (0, 1), (0, 0)], [(0, 0), (0, 2), (5, 1), (0, 1), (0, 0)]),
              f'Stale or missing presentation for {name}: {phases}')
        result['views'][name] = dict(hits=hits, frames=len(frames), ringing=len(active),
                                     first=active[0], last=active[-1], states=phases)
    if MISSED:
        audit_arrival(server, clients, result, MISSED)
    return result


def main():
    def interrupt(signum, frame):
        raise SystemExit(128 + signum)

    signal.signal(signal.SIGTERM, interrupt)
    launches = json.loads((ROOT / 'build/spindle-pair-test/launches.json').read_text())
    if os.environ.get('BELL_TAPER') == '1':
        launches['Server'].insert(0, '-Dpair.taper=true')
    if MISSED:
        for side in ('Client', 'Server'):
            launches[side].insert(0, f'-Dpair.late={MISSED}')
    RESULTS.mkdir(exist_ok=True, parents=True)
    with tempfile.TemporaryDirectory(prefix='witness-pair-') as folder:
        world = Path(folder)
        result = stage_run(1, world, launches, uuid.uuid4(), Recording(1, world, RESULTS),
                           players=PLAYERS, options=OPTIONS + 'toggleCrouch:false\nfov:0.25\n',
                           results=RESULTS, audit=audit)
    (RESULTS / 'summary.json').write_text(json.dumps(result, indent=2) + '\n')
    print('BELL_PAIR_PASS two clients, one annulment, three strikes, one returned component.')


if __name__ == '__main__':
    main()
