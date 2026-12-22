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
PROFILE = os.environ.get('BELL_RETURN', 'strict')
APPROACH = PROFILE == 'approach'
check(PROFILE in ('strict', 'listener', 'timed', 'nearby', 'approach'), 'Invalid BELL_RETURN')
MISSED = int(os.environ.get('BELL_LATE', '0'))
check(MISSED in (0, 1, 2), 'BELL_LATE must be 0, 1 or 2')
SHORT = bool(MISSED) and os.environ.get('BELL_SHORT') == '1'
check(not APPROACH or MISSED and not SHORT, 'Approach requires BELL_LATE=1 or 2 and the normal view distance')
RESULTS = ROOT / 'build/bell-pair-results'
if MISSED:
    RESULTS = RESULTS / (f'late-{MISSED}' + ('-short' if SHORT else '-approach' if APPROACH else ''))
USES = [('LOAD', A), ('PREVIEW', A), ('REFUSE', B), ('CONFIRM', A), ('BUSY', B)]


def audit_arrival(server, clients, result, missed):
    returning = 61 + 17 * (missed - 1)
    next_hit = returning + 17
    travel = re.findall(r'BELL_TRAVEL (OUT|IN) (\d+) (\d+)', server)
    check([(s, int(t)) for s, t, _ in travel] == [('OUT', result['busyAt']), ('IN', returning)]
          and result['busyAt'] < 61, 'Wrong departure or return')
    ranges = re.findall(r'BELL_RANGE (\d+) (\w+) (\d+) (\w+) (\w+) (\w+) (\w+)', server)
    check([(int(t), near == 'true') for t, near, *_ in ranges]
          == [(t, i >= missed) for i, t in enumerate(result['strikes'])], 'B was in the wrong range')
    hits = [int(row[2]) for row in ranges]
    log = clients[B]

    def one(pattern, source=log):
        found = re.findall(pattern, source)
        check(len(found) == 1, f'Expected one {pattern}, got {found}')
        return found[0]

    gone = int(one(r'BELL_GONE (\d+)'))
    check(gone <= hits[0], 'Missing off-site frame before strike one')
    home, fade, priority = one(r'BELL_AT_HOME (\d+) fade=([\d.]+) priority=(\w+)')
    check((float(fade), priority) == ((0, 'NEARBY') if PROFILE == 'nearby' else (.75, 'NONE')),
          f'Unexpected client graphics settings {fade} {priority}')
    journey = re.findall(r'BELL_JOURNEY view=(\d+) blocks=(\d+)', log)
    if APPROACH or SHORT or journey:
        check(journey == [('2', '66') if SHORT else ('3', '80')], 'Wrong view distance or travel')
    controller, current, fresh = one(r'BELL_CONTROLLER (\d+) (\d+) (\w+)')
    mesh, visibility = one(r'BELL_MESH (\d+) ([\d.]+)')
    moved = int(travel[1][2])
    check(hits[missed-1] <= moved <= hits[missed], 'Wrong return time')
    if APPROACH:
        check('BELL_SENT ' not in server and 'BELL_CACHE ' not in log and fresh == 'false'
              and int(current) >= returning - 1, 'Expected the same live controller')
        tracked = [(int(ms), int(t)) for ms, t in re.findall(r'BELL_TRACKED (\d+) (\d+)', log)]
        check(len(tracked) >= 2 and gone <= tracked[0][0] <= tracked[-1][0] <= int(home)
              and tracked[-1][1] <= int(current)
              and all(a[1] < b[1] for a, b in zip(tracked, tracked[1:])), 'No live updates while offscreen')
        distances = [(int(t), float(d), float(r)) for t, d, r in re.findall(
            r'BELL_DISTANCE (\d+) (\S+) (\S+)', server)]
        check([t for t, _, _ in distances] == result['strikes']
              and all((d < r) == (i >= missed) and ranges[i][4] == 'true'
                      for i, (_, d, r) in enumerate(distances)), 'Wrong tracked hearing boundary')
    else:
        sent_tick, sent = map(int, one(r'BELL_SENT (\d+) (\d+)', server))
        cache = int(one(r'BELL_CACHE (\d+)'))
        check(returning <= sent_tick <= next_hit and int(current) >= returning and fresh == 'true',
              'Wrong return snapshot')
    swings = []
    for n, ms, left, drawn, angle, tongue in re.findall(
            r'BELL_SWING (\d+) (\d+) (\d+) (\S+) (\S+) (\S+)', log):
        swings.append((int(n), int(ms), int(left), float(drawn), float(angle), float(tongue)))
    check(swings and hits[missed-1] < swings[0][1], 'No fresh presented swing after departure')
    active = [(int(n), int(left)) for n, ms, left in re.findall(
        r'BELL_FRAME (\d+) (\d+) 5 (\d+) 1', log) if int(ms) > gone]
    check([(s[0], s[2]) for s in swings] == active, 'Missing presented Bell frames on return')
    check(all(returning - int(APPROACH) <= 168 - left and 168 - left - .001 <= drawn <= 170 - left + .001
              for _, _, left, drawn, _, _ in swings)
          and all(b[2] <= a[2] for a, b in zip(swings, swings[1:])), 'Rewound or stale countdown')

    def moving(rows):
        return len(rows) >= 2 and any(abs(s[4] - rows[0][4]) > .01 for s in rows)

    # Never count a pre-strike snapshot toward the two moving frames, even on a tracked return.
    eligible = [s for s in swings if 168 - s[2] >= returning and s[3] < next_hit]
    before = [s for s in eligible if s[1] <= hits[missed]]
    check(moving([s for s in swings if s[3] < 133]), 'No two moving shell poses during the swing')
    strict = all(row[3] == 'true' for row in ranges) and moving(before)
    milestones = dict(atHome=int(home), controller=int(controller), mesh=int(mesh),
                      firstFlip=swings[0][1], nextStrike=hits[missed])
    if not APPROACH:
        milestones.update(sent=sent, chunk=cache)
    result['arrival'] = dict(profile=PROFILE, fade=float(fade), priority=priority, missed=missed,
                             departed=result['busyAt'], absentMs=gone, returnAt=returning,
                             firstSwing=swings[0], beforeNext=len(before), strikeMs=hits, strictPass=strict,
                             firstMeshVisibility=float(visibility), returnMs=moved,
                             delaysMs={k: t - moved for k, t in milestones.items()})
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
        if name == B:
            check(APPROACH or cache <= received[0][0], 'Bell sound arrived before client chunk delivery')
            # The two render-thread events are ordered within B's own log. Count a pose only
            # when its matching frame was presented before local sound handling began.
            pre = log.partition('BELL_RECEIVE ')[0]
            presented = {int(n) for n in re.findall(r'BELL_FRAME (\d+) ', pre)}
            by_receive = [s for s in eligible if s[0] in presented and s[1] <= received[0][0]]
            by_play = [s for s in eligible if s[1] < starts[0]]
            arrival = result['arrival']
            arrival.update(journey=journey, beforeReceive=len(by_receive), beforePlayback=len(by_play),
                           listenerPass=all(row[3] == 'true' for row in ranges) and moving(by_receive))
            if APPROACH:
                # Use only B's own ordered presentation and sound events for the warm control.
                arrival.update(approachPass=moving(by_receive), trackedAway=tracked,
                               firstControllerTick=int(current), tickDistanceRange=distances)
            arrival['delaysMs'].update(secondFlip=swings[1][1] - moved,
                                       firstReceive=received[0][0] - moved, firstStart=starts[0] - moved)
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
            if APPROACH:
                launches[side].insert(0, '-Dpair.approach=true')
            if SHORT:
                launches[side].insert(0, '-Dpair.short=true')
    options = OPTIONS + 'toggleCrouch:false\nfov:0.25\n'
    if SHORT:
        options = options.replace('renderDistance:3\n', 'renderDistance:2\n')
        print('BELL_SHORT client view 2, travel 66 blocks, full controller unload required', flush=True)
    if MISSED:
        print(f'BELL_RETURN profile={PROFILE} settings=' + ('fade=0 priority=NEARBY' if PROFILE == 'nearby'
                                                           else 'default fade=.75 priority=NONE'), flush=True)
        if PROFILE == 'nearby':
            options += 'chunkSectionFadeInTime:0.0\nprioritizeChunkUpdates:2\n'
    RESULTS.mkdir(exist_ok=True, parents=True)
    with tempfile.TemporaryDirectory(prefix='witness-pair-') as folder:
        world = Path(folder)
        result = stage_run(1, world, launches, uuid.uuid4(), Recording(1, world, RESULTS),
                           players=PLAYERS, options=options,
                           results=RESULTS, audit=audit)
    (RESULTS / 'summary.json').write_text(json.dumps(result, indent=2) + '\n')
    if MISSED:
        # Keep the entire capture and timing report even when the strict visual deadline failed.
        print(f"BELL_RETURN profile={PROFILE} strictPass={result['arrival']['strictPass']}")
        if APPROACH:
            check(result['arrival']['approachPass'], 'Missing live motion before B received the next strike')
        elif PROFILE == 'listener':
            check(result['arrival']['listenerPass'], 'Missing motion before B received the next strike')
        elif PROFILE != 'timed':
            check(result['arrival']['strictPass'], 'B did not present two moving frames before the next strike')
    print('BELL_PAIR_PASS two clients, one annulment, three strikes, one returned component.')


if __name__ == '__main__':
    main()
