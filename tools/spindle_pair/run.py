"""Run a real dedicated development server and two 26.3 clients on loopback only."""
import json
import os
from pathlib import Path
import re
import signal
import socket
import subprocess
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


def report(stage, server, clients, token):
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
        result.update(winner=pickup[0][0], drop=drop[0])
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
                  and server.count(f'PAIR_USE ATTACK {name}') == 1, f'Missing {name} attack or ordered use')
            count = int(name == result['winner'])
            check(f'PAIR_OBSERVED PICKED shell=- drills={count}' in client, f'Wrong client inventory {name}')
    return result


def stage_run(stage, world, launches, token):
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
        args.extend(launches['Server' if server else 'Client'])
        if not server:
            (folder / 'options.txt').write_text(OPTIONS)
            args += ['--username', name, '--offlineDeveloperMode', '--width', '640', '--height', '360',
                     '--quickPlayMultiplayer', f'127.0.0.1:{port}']
        logs[name] = RESULTS / f'{stage}-{name}.log'
        with logs[name].open('wb') as output:
            children[name] = subprocess.Popen(args, cwd=folder, env=env, stdin=subprocess.DEVNULL, stdout=output,
                                              stderr=subprocess.STDOUT, start_new_session=True)
        print(f'Stage {stage} started {name} PID {children[name].pid}', flush=True)

    def read(name):
        return logs[name].read_text(errors='replace')

    def wait_until(complete, deadline):
        end = time.monotonic() + deadline
        while not complete():
            refusal = re.search(r'ServerLoginPacketListenerImpl\]: .*?lost connection: .*', read('server'))
            if refusal:
                raise RuntimeError(refusal.group())
            for name, proc in children.items():
                code = proc.poll()
                check(code is None, f'{name} exited with status {code} before completing stage {stage}')
            check(time.monotonic() < end, f'Timeout in stage {stage}')
            time.sleep(1)

    try:
        launch('server')
        wait_until(lambda: f'PAIR_LISTENING {stage}' in read('server'), 300)
        # Avoid concurrent native library extraction. Both players stay connected for the trial.
        first, second = PLAYERS
        launch(first)
        wait_until(lambda: f'PAIR_CONNECTED stage={stage} user={first} ' in read(first), 300)
        launch(second)
        wait_until(lambda: f'PAIR_END stage={stage} ' in read('server'), 420)
        check(children['server'].wait(timeout=100) == 0, 'Unclean dedicated shutdown')
        for name in PLAYERS:
            check(children[name].wait(timeout=75) == 0, f'Unclean client exit for {name}')
        result = report(stage, read('server'), {name: read(name) for name in PLAYERS}, token)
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


def main():
    def interrupt(signum, frame):
        raise SystemExit(128 + signum)

    signal.signal(signal.SIGTERM, interrupt)
    launches = json.loads((ROOT / 'build/spindle-pair-test/launches.json').read_text())
    RESULTS.mkdir(exist_ok=True, parents=True)
    (RESULTS / 'summary.json').unlink(missing_ok=True)
    with tempfile.TemporaryDirectory(prefix='spindle-pair-') as folder:
        token = uuid.uuid4()
        records = [stage_run(stage, Path(folder), launches, token) for stage in EXPECTED]
        for key in ('link', 'players'):
            check(len({record[key] for record in records}) == 1, f'{key} changed across restarts')
        check(records[1]['shell'] != records[2]['shell'], 'Expected a rebuilt hitbox for the saved seal')
    (RESULTS / 'summary.json').write_text(json.dumps(records, indent=2) + '\n')
    print('SPINDLE_PAIR_PASS: two clients, two restarts, one bank debit, one marked drill picked up.')


if __name__ == '__main__':
    main()
