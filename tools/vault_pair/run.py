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

ROOT = Path(__file__).resolve().parents[2]
RESULTS = ROOT / 'build/vault-pair-results'
OWNERS = ('VaultOwner', 'VaultVisitor')
EXPECTED = {
    1: ('DORMANT', 40, 0, 'BRACE', 40, 18, 0),
    2: ('DORMANT', 40, 0, 'DEFEATED', 1, 0, 1),
    3: ('DEFEATED', 1, 1, 'DEFEATED', 1, 0, 1),
}
# Offset from the first client-side observation of each phase, in seconds.
SHOTS = {1: [('BRACE', .85)], 2: [('BRACE', 1.75), ('EXPOSED', .95), ('DEFEATED', .45)],
         3: [('DEFEATED', 1.3)]}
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


def report(stage, server, clients):
    fields = re.search(rf'PAIR_BEGIN stage={stage} smith=([\w-]+) owner=([\w-]+) visitor=([\w-]+) peers=([^ ]+) phase=(\w+) hp=(\d+) lit=0 rewards=(\d+),0', server)
    check(fields, 'Missing identity or initial state')
    smith, owner, visitor, peers, phase, hp, reward = fields.groups()
    check(owner != visitor, 'Mixed developer profiles')
    first, life, before, last, end_life, lit, after = EXPECTED[stage]
    check((phase, int(hp), int(reward)) == (first, life, before), 'Wrong initial phase, life or inventory')
    end = f'PAIR_END stage={stage} phase={last} hp={end_life} lit={lit} seals=2 rewards={after},0 drops=0'
    check(server.count(end) == 1, 'Missing end-state proof')
    for name, identity in zip(OWNERS, (owner, visitor)):
        check(f'PAIR_CONNECTED stage={stage} user={name} uuid={identity}' in clients[name], f'No matching client {name}')
        check(f'PAIR_SEAL {name} ' in server and 'PAIR_USED_SEAL ' in clients[name], f'No seal interaction from {name}')
    if stage == 2:
        check('PAIR_VISITOR_REJECTED hp=40' in server, 'Missing blocked attack')
        for name in OWNERS:
            check(f'PAIR_ATTACK {name} ' in server and 'PAIR_SWING ' in clients[name], f'Missing attack from {name}')
    return {'stage': stage, 'smith': smith, 'owner': owner, 'visitor': visitor, 'peers': peers,
            'before': first, 'after': last, 'lit': lit, 'imprints': [after, 0], 'drops': 0}


def stage_run(stage, world, launches, record=False):
    recording = None
    if record:
        sys.path.insert(0, str(ROOT / 'tools'))
        from pair_qa.recording import Recording
        recording = Recording(stage, world, RESULTS)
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
                f'-Djava.io.tmpdir={temp}', f'-Djna.tmpdir={temp}', f'-Dorg.lwjgl.system.SharedLibraryExtractPath={temp}/lwjgl',
                f'-XX:ErrorFile={folder}/hs_err_pid%p.log']
        if recording and not server:
            args.append('-Dpair.record=true')
            if name == OWNERS[0]:
                recording.owner_audio(env)
        args.extend(launches['Server' if server else 'Client'])
        if not server:
            (folder / 'options.txt').write_text(OPTIONS + ('fov:0.35\n' if recording else ''))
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
        owner, visitor = OWNERS
        launch(owner)
        wait_until(lambda _: f'PAIR_CONNECTED stage={stage} user={owner} ' in read(owner), 300)
        launch(visitor)
        if recording:
            wait_until(lambda _: all(ready.with_suffix(s).exists() for s in ('.owner', '.visitor')), 300)
            recording.start()
            ready.with_suffix('.recording').touch()
        wait_until(lambda recent: f'PAIR_END stage={stage} ' in recent, 420, .05 if recording else 1)
        if recording:
            recording.stop()
        check(children['server'].wait(timeout=100) == 0, 'Unclean dedicated shutdown')
        for name in OWNERS:
            check(children[name].wait(timeout=75) == 0, f'Unclean client exit for {name}')
        result = report(stage, read('server'), {name: read(name) for name in OWNERS})
        if recording:
            recording.export(read(owner), SHOTS[stage])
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
    def interrupt(signum, frame):
        raise SystemExit(128 + signum)

    signal.signal(signal.SIGTERM, interrupt)
    parser = argparse.ArgumentParser()
    parser.add_argument('--record', action='store_true', help='Record both games on a dedicated 1280x720 Xvfb display')
    args = parser.parse_args()
    launches = json.loads((ROOT / 'build/vault-pair-test/launches.json').read_text())
    RESULTS.mkdir(exist_ok=True, parents=True)
    (RESULTS / 'summary.json').unlink(missing_ok=True)
    with tempfile.TemporaryDirectory(prefix='vault-pair-') as folder:
        records = [stage_run(stage, Path(folder), launches, args.record) for stage in EXPECTED]
        for key in ('smith', 'owner', 'visitor'):
            check(len({record[key] for record in records}) == 1, f'{key} identity changed across restarts')
    (RESULTS / 'summary.json').write_text(json.dumps(records, indent=2) + '\n')
    print('VAULT_PAIR_PASS: two clients, two restarts, one owner imprint, zero visitor imprints or dropped copies.')


if __name__ == '__main__':
    main()
