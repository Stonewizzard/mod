"""Run a real dedicated development server and two 26.3 clients on loopback only."""
import argparse
import json
import os
from pathlib import Path
import re
import signal
import socket
import subprocess
import sys
import tempfile
import time
import uuid

ROOT = Path(__file__).resolve().parents[2]
RESULTS = ROOT / 'build/spindle-pair-results'
PLAYERS = ('SpindleA', 'SpindleB')
# Ticks left, shells, marked drills held. All three shutdowns require an empty ground.
EXPECTED = {1: (120, 0, 0), 2: (0, 1, 0), 3: (0, 0, 1)}
OPTIONS = """onboardAccessibility:false
tutorialStep:none
startedCleanly:true
narrator:0
enableVsync:false
fullscreen:false
maxFps:24
pauseOnLostFocus:false
renderDistance:3
simulationDistance:5
"""


def check(ok, reason):
    if not ok:
        raise RuntimeError(reason)


def save_crash_reports(stage, name, folder):
    # Keep the failing native thread and stack. Omit HotSpot's process/environment dump.
    for path in [*folder.glob('hs_err_pid*.log'), *folder.glob('crash-reports/*.txt')]:
        report = path.read_text(errors='replace').split('---------------  P R O C E S S  ---------------', 1)[0]
        dest = RESULTS / f'{stage}-{name}-{path.name}'
        dest.write_text(report)
        print(f'Saved {dest.name}', flush=True)


def arrivals(clients, drop):
    check(str(uuid.UUID(drop)) == drop, f'Invalid drop UUID {drop}')
    result = {}
    for name in PLAYERS:
        prefix = f'PAIR_ARRIVAL drop={drop} '
        rows = [line.split(prefix, 1)[1] for line in clients[name].splitlines() if prefix in line]
        check(len(rows) == 1, f'Expected one {name} arrival for {drop}, got {len(rows)}')
        flags = re.fullmatch(r'sealed=(true|false) target=(true|false)', rows[0])
        check(flags, f'Missing {name} bed state at arrival of {drop}: {rows[0]}')
        result[name] = dict(sealed=flags[1] == 'true', target=flags[2] == 'true')
    return result


def write_summary(path, records):
    path.write_text(json.dumps(records, indent=2) + '\n')
    stale = [(rec['drop'], name) for rec in records if 'drop' in rec
             for name, flags in rec['arrival'].items() if flags['sealed'] or flags['target']]
    check(not stale, f'Bed still occupied at drop arrival: {stale}')


def verify_release(rows, name, drop):
    # A sealed bed must be followed by the real drill on the next presentation.
    sealed = [i for i, row in enumerate(rows) if row['binding'] == 'true']
    marked = [i for i, row in enumerate(rows) if row['item'] == 'true' and row['dropId'] == drop]
    check(sealed and marked and sealed == list(range(sealed[0], marked[0]))
          and all(row['overlap'] == 'false' for row in rows),
          f'{name} had a release gap, overlap or missing presentation for {drop}')


def veto_report(server, clients, shell, drop):
    canceled = re.findall(r'PAIR_VETO ([\w-]+)', server)
    check(len(canceled) == 1 and canceled[0] != drop
          and re.findall(r'PAIR_HIT (\w+)', server) == list(PLAYERS), 'Expected one veto for A and one retry by B')
    result = dict(canceled=canceled[0], frames={})
    for name in PLAYERS:
        client = clients[name]
        check(f'PAIR_ARRIVAL drop={canceled[0]} ' not in client, f'{name} saw the vetoed item')
        bounds = re.findall(rf'PAIR_OBSERVED (SEALED|RESTORED) shell={shell} drills=0 frame=(\d+)', client)
        check([cue for cue, _ in bounds] == ['SEALED', 'RESTORED'], f'Missing {name} rollback')
        first, last = [int(n) for _, n in bounds]
        rows = [dict(field.split('=', 1) for field in line.split('PAIR_FRAME ', 1)[1].split())
                for line in client.splitlines() if 'PAIR_FRAME ' in line]
        window = [row for row in rows if first <= int(row['n']) <= last]
        check(first < last and [int(row['n']) for row in window] == list(range(first, last + 1))
              and all(row['binding'] == 'true' for row in (window[0], window[-1])), f'Incomplete {name} flips')
        empty = []
        for row in window:
            check(row['visible'] == 'true' and row['shells'] == '1' and row['inventory'] == row['drops'] == '0'
                  and row['item'] == 'false' and row['binding'] == row['target'] != row['empty'],
                  f'Invalid {name} veto frame {row}')
            if row['empty'] == 'true':
                empty.append(int(row['n']))
        check(not empty, f'{name} lost the canceled seal on frames {empty}')
        verify_release(rows, name, drop)
        result['frames'][name] = dict(first=first, last=last, empty=empty)
    return result


def report(stage, server, clients, token, veto=False):
    check(f'PAIR_EXACT mark={token} wear=7 xp=27,11' in server, 'Wrong drill or player XP')
    fields = re.search(rf'PAIR_BEGIN stage={stage} players=([\w-]+),([\w-]+) peers=(\S+)', server)
    check(fields and fields[1] != fields[2], 'Missing distinct player identities')
    end = re.search(rf'PAIR_END stage={stage} link=(\S+) bank=3 ticks=(\d+) shells=(\d+) held=(\d+) drops=0', server)
    check(end and tuple(map(int, end.groups()[1:])) == EXPECTED[stage], 'Wrong end state')
    shell = re.search(r'PAIR_SHELL ([\w-]+) id=(\d+)', server)
    result = dict(stage=stage, mark=str(token), wear=7, xp=[27, 11], players=fields.groups()[:2], peers=fields[3], link=end[1], bank=3,
                  ticks=int(end[2]), shells=int(end[3]), held=int(end[4]), drops=0)
    if stage > 1:
        check(shell, 'Missing sealed tool')
        result['shell'] = shell[1]
    if stage == 1:
        check('PAIR_BANKED 7' in server and 'PAIR_USE LOAD SpindleA' in server, 'No deposit or placement')
    if stage == 3:
        drop = re.findall(r'PAIR_DROP ([\w-]+)', server)
        pickup = re.findall(r'PAIR_PICKUP (\w+) ([\w-]+)', server)
        check('PAIR_HIT ' in server and len(drop) == len(pickup) == 1
              and pickup[0][0] in PLAYERS and pickup[0][1] == drop[0], 'Expected one opening and one pickup')
        result.update(winner=pickup[0][0], drop=drop[0], arrival=arrivals(clients, drop[0]))
        if veto:
            result['veto'] = veto_report(server, clients, shell[1], drop[0])
    for name, identity in zip(PLAYERS, result['players']):
        client = clients[name]
        check(f'PAIR_CONNECTED stage={stage} user={name} uuid={identity}' in client, f'Wrong client {name}')
        if stage == 1:
            for action in ('LINK', 'LOOSE', 'MEND'):
                check(f'PAIR_USE {action} {name}' in server and f'PAIR_ACTION {action}' in client,
                      f'Missing {name} {action}')
        if stage == 2:
            check('PAIR_OBSERVED PAUSED shell=- drills=0' in client, f'{name} missed paused tool')
        if stage > 1:
            check(f'PAIR_OBSERVED SEALED shell={shell[1]} drills=0' in client, f'{name} saw wrong shell')
        if stage == 3:
            check(client.count(f'PAIR_SENT shell={shell[1]} id={shell[2]}') == 1
                  and server.count(f'PAIR_USE ATTACK {name}') == int(not veto or name == PLAYERS[1]),
                  f'Missing {name} attack or wrong number of ordered uses')
            count = int(name == result['winner'])
            check(f'PAIR_OBSERVED PICKED shell=- drills={count}' in client, f'Wrong client inventory {name}')
    return result


# Still times relative to client observations. Negative offsets show the pre-input hold.
SHOTS = {
    1: [('LINK', .15), ('LOAD', .18), ('LOOSE', .2), ('MEND', .16), ('LIFT', 1.4)],
    2: [('PAUSED', -.18), ('WRAP', 2.2), ('SEALED', .12)],
    3: [('SEALED', -.18), ('DROP', .25), ('PICKED', .35)],
}


def series_report(server, clients, token, releases):
    marks = re.findall(r'PAIR_EXACT mark=(\S+) wear=7 xp=27,11', server)
    shells = re.findall(r'PAIR_SHELL ([\w-]+) id=(\d+)', server)
    drops = re.findall(r'PAIR_DROP ([\w-]+)', server)
    pickups = re.findall(r'PAIR_PICKUP (\w+) ([\w-]+)', server)
    check(marks == [f'{token}-{i+1}' for i in range(releases)] and server.count('PAIR_BANKED 7') == releases
          and f'bank={3 * releases} ticks=0 shells=0 held={releases} drops=0' in server, 'Wrong repair series')
    check(len({s for s, _ in shells}) == len(shells) == len(set(drops)) == len(drops) == releases
          and [d for _, d in pickups] == drops, 'Expected distinct shells, drops and matching pickups')
    records = [dict(mark=m, shell=s, drop=d, winner=w, arrival=arrivals(clients, d), frames={})
               for m, (s, _), (w, d) in zip(marks, shells, pickups)]
    for name, client in clients.items():
        check(re.findall(r'PAIR_SENT shell=([\w-]+) id=(\d+)', client) == shells
              and server.count(f'PAIR_USE ATTACK {name}') == releases, f'Missing {name} attack or ordered use')
        for i, record in enumerate(records, 1):
            rows = [row for row in client.splitlines() if 'PAIR_FRAME ' in row and f' round={i} ' in row]
            verify_release([dict(field.split('=', 1) for field in r.split('PAIR_FRAME ', 1)[1].split())
                            for r in rows], name, record['drop'])
            record['frames'][name] = dict(total=len(rows), sealed=sum('binding=true' in r for r in rows),
                marked=sum(f"dropId={record['drop']} marked=true" in r and 'item=true' in r for r in rows),
                overlap=sum('overlap=true' in r for r in rows))
    return records


def loading_report(server, clients, records, start):
    def times(log, event):
        found = re.findall(rf'PAIR_{event} round=(\d+) ms=(\d+)', log)
        check([int(i) for i, _ in found] == list(range(1, len(records) + 1)), f'Incomplete {event} markers')
        return [int(ms) - start for _, ms in found]

    placed = times(clients[PLAYERS[0]], 'PLACE')
    seated = times(server, 'SEATED')
    for i, record in enumerate(records, 1):
        sample = record['loading'] = dict(useMs=placed[i - 1], serverSeatMs=seated[i - 1], views={})
        for name, log in clients.items():
            lines = [line.split('PAIR_LOAD_FRAME ', 1)[1] for line in log.splitlines()
                     if f'PAIR_LOAD_FRAME round={i} ' in line]
            rows = [dict(field.split('=', 1) for field in line.split()) for line in lines]
            check([int(r['n']) for r in rows] == list(range(1, len(rows) + 1)), f'Missing {name} loading frame')
            flags = ('handVisible', 'bedVisible', 'held', 'shown', 'target')
            check(all(r[key] in ('true', 'false') for r in rows for key in flags), f'Invalid {name} loading state')
            # Discard the initial slot change. Require the same four stable frames at each end as the clients.
            states = [(r['handVisible'] == r['bedVisible'] == 'true', r['held'] == 'true',
                       r['shown'] == 'true', r['target'] == 'true') for r in rows]
            ready = (True, True, True, False)
            first = next((j for j in range(len(rows)) if states[j:j + 4] == [ready] * 4), None)
            check(first is not None and states[-4:] == [(True, False, False, True)] * 4,
                  f'Incomplete {name} placement in round {i}')
            view = sample['views'][name] = dict(first=first + 1, last=len(rows), unseen=[], heldBoth=[], heldNeither=[],
                                                shownBoth=[], shownNeither=[], flipsMs=[])
            for row, (seen, held, shown, bed) in zip(rows[first:], states[first:]):
                frame = int(row['n'])
                view['flipsMs'].append(int(row['flipMs']) - start)
                if not seen:
                    view['unseen'].append(frame)
                    continue
                # A lowered hand can still have a render model after the selected stack is gone.
                for key, hand in (('held', held), ('shown', shown)):
                    if hand == bed:
                        view[key + ('Both' if hand else 'Neither')].append(frame)


def stage_run(stage, world, launches, token, recording=None, releases=1, veto=False, observe_loading=False):
    logs = {}
    children = {}
    ready = world / f'armed-{stage}'
    server_dir = world / 'server'
    server_dir.mkdir(exist_ok=True)
    with socket.socket() as probe:
        probe.bind(('127.0.0.1', 0))
        port = probe.getsockname()[1]
    # Rewrite the complete private config on every boot. No existing installation or public listener.
    (server_dir / 'server.properties').write_text(f"""server-ip=127.0.0.1
server-port={port}
online-mode=false
white-list=true
enforce-whitelist=true
enforce-secure-profile=false
enable-rcon=false
enable-query=false
enable-status=false
management-server-enabled=false
max-players=2
level-name=trial
level-type=minecraft:flat
generate-structures=false
spawn-protection=0
gamemode=survival
difficulty=peaceful
view-distance=3
simulation-distance=3
""")
    if stage > 1:
        check((server_dir / 'trial/level.dat').is_file(), 'Missing saved world')

    def launch(name):
        server = name == 'server'
        folder = world / name
        folder.mkdir(exist_ok=True)
        temp = folder / f'tmp-{stage}'
        temp.mkdir()
        env = dict(os.environ, TMPDIR=str(temp), XDG_CACHE_HOME=str(temp / 'cache'))
        args = ['java', '-Xmx2304m', '-XX:ActiveProcessorCount=2', f'-Dpair.stage={stage}', f'-Dpair.ready={ready}',
                f'-Dpair.token={token}',
                f'-Djava.io.tmpdir={temp}', f'-Djna.tmpdir={temp}', f'-Dorg.lwjgl.system.SharedLibraryExtractPath={temp}/lwjgl',
                f'-XX:ErrorFile={folder}/hs_err_pid%p.log']
        if releases > 1:
            args.append(f'-Dpair.releases={releases}')
        if observe_loading:
            args.append('-Dpair.observeLoad=true')
        if veto:
            args.append('-Dpair.veto=true')
        if recording and not server:
            args.append('-Dpair.record=true')
            if name == PLAYERS[0]:
                recording.owner_audio(env)
        args.extend(launches['Server' if server else 'Client'])
        if not server:
            (folder / 'options.txt').write_text(OPTIONS + ('soundCategory_music:0.0\n' if recording else ''))
            args += ['--username', name, '--offlineDeveloperMode', '--width', '640', '--height', '360',
                     '--quickPlayMultiplayer', f'127.0.0.1:{port}']
        logs[name] = RESULTS / f'{stage}-{name}.log'
        with logs[name].open('wb') as output:
            children[name] = subprocess.Popen(args, cwd=folder, env=env, stdin=subprocess.DEVNULL, stdout=output,
                                              stderr=subprocess.STDOUT, start_new_session=True)
        print(f'Stage {stage} started {name} PID {children[name].pid}', flush=True)

    def read(name):
        return logs[name].read_text(errors='replace')

    def wait_until(complete, deadline, interval=1):
        end = time.monotonic() + deadline
        while True:
            with logs['server'].open('rb') as log:
                log.seek(max(0, log.seek(0, os.SEEK_END) - 65536))
                recent = log.read().decode(errors='replace')
            if complete(recent):
                return
            refusal = re.search(r'ServerLoginPacketListenerImpl\]: .*?lost connection: .*', recent)
            if refusal:
                raise RuntimeError(refusal.group())
            for name, proc in children.items():
                code = proc.poll()
                check(code is None, f'{name} exited with status {code} before completing stage {stage}')
            check(time.monotonic() < end, f'Timeout in stage {stage}')
            time.sleep(interval)

    try:
        launch('server')
        wait_until(lambda recent: f'PAIR_LISTENING {stage}' in recent, 300)
        # Avoid concurrent native library extraction. Both players stay connected for the trial.
        first, second = PLAYERS
        launch(first)
        wait_until(lambda _: f'PAIR_CONNECTED stage={stage} user={first} ' in read(first), 300)
        launch(second)
        if recording:
            wait_until(lambda _: all(ready.with_suffix('.window.' + name).exists() for name in PLAYERS), 300, .1)
            recording.start()
            ready.with_suffix('.recording').touch()
        wait_until(lambda recent: f'PAIR_END stage={stage} ' in recent, 420, .05 if recording else 1)
        if recording:
            recording.stop()
        check(children['server'].wait(timeout=100) == 0, 'Unclean dedicated shutdown')
        for name in PLAYERS:
            check(children[name].wait(timeout=75) == 0, f'Unclean client exit for {name}')
        clients = {name: read(name) for name in PLAYERS}
        result = (series_report(read('server'), clients, token, releases) if releases > 1
                  else report(stage, read('server'), clients, token, veto))
        if recording:
            if stage == 3 or releases > 1:
                (RESULTS / f'{stage}-capture-start-ms.txt').write_text(f'{round(recording.started * 1000)}\n')
            recording.export(read(first), SHOTS[stage])
            if observe_loading:
                loading_report(read('server'), clients, result, round(recording.started * 1000))
        print(json.dumps(result), flush=True)
        return result
    except BaseException:
        for name in logs:
            print(name, *read(name).splitlines()[-35:], sep='\n', flush=True)
        raise
    finally:
        for proc in children.values():
            if proc.poll() is None:
                proc.terminate()
        for proc in children.values():
            try:
                proc.wait(timeout=20)
            except subprocess.TimeoutExpired:
                proc.kill()
                proc.wait()
        for name in logs:
            save_crash_reports(stage, name, world / name)
        if recording:
            recording.stop()


def main():
    global RESULTS
    def interrupt(signum, frame):
        raise SystemExit(128 + signum)

    signal.signal(signal.SIGTERM, interrupt)
    parser = argparse.ArgumentParser()
    parser.add_argument('--record', action='store_true', help='Capture both clients on a dedicated Xvfb display')
    parser.add_argument('--repeat-releases', action='store_true', help='Record four full races in one boot')
    parser.add_argument('--observe-loading', action='store_true', help='Watch A place each drill during --repeat-releases')
    parser.add_argument('--veto', action='store_true', help='Cancel A’s opening, observe both clients, then retry with B')
    args = parser.parse_args()
    if args.veto:
        if args.repeat_releases:
            parser.error('--veto requires the three-boot trial')
        RESULTS = RESULTS / 'veto'
    if args.observe_loading and not args.repeat_releases:
        parser.error('--observe-loading requires --repeat-releases')
    if args.repeat_releases:
        RESULTS = RESULTS / ('loading' if args.observe_loading else 'fresh')
    record = args.record or args.repeat_releases
    if record:
        sys.path.insert(0, str(ROOT / 'tools'))
        from pair_qa.recording import Recording
    launches = json.loads((ROOT / 'build/spindle-pair-test/launches.json').read_text())
    RESULTS.mkdir(exist_ok=True, parents=True)
    summary = RESULTS / ('release-series.json' if args.repeat_releases else 'summary.json')
    summary.unlink(missing_ok=True)
    with tempfile.TemporaryDirectory(prefix='spindle-pair-') as folder:
        token = uuid.uuid4()
        if args.repeat_releases:
            records = stage_run(1, Path(folder), launches, token, Recording(1, Path(folder), RESULTS),
                                releases=4, observe_loading=args.observe_loading)
            write_summary(summary, records)
            views = [view for rec in records for view in rec['frames'].values()]
            covered = sum(bool(view['sealed'] and view['marked']) for view in views)
            overlaps = sum(view['overlap'] for view in views)
            print(f'SPINDLE_SERIES_COMPLETE sampled_views={covered}/{len(views)} overlap_frames={overlaps}')
            return
        records = []
        for stage in EXPECTED:
            recording = Recording(stage, Path(folder), RESULTS) if record else None
            records.append(stage_run(stage, Path(folder), launches, token, recording, veto=args.veto and stage == 3))
        for key in ('link', 'players'):
            check(len({record[key] for record in records}) == 1, f'{key} changed across restarts')
        check(records[1]['shell'] != records[2]['shell'], 'Expected a rebuilt hitbox for the saved seal')
    write_summary(summary, records)
    if args.veto:
        for name, window in records[-1]['veto']['frames'].items():
            print(f"SPINDLE_VETO {name} empty_frames={len(window['empty'])} frames={window['empty']}")
    print('SPINDLE_PAIR_PASS: two clients, two restarts, one bank debit, one marked drill picked up.')


if __name__ == '__main__':
    main()
