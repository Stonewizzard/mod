"""Opt-in Creaking Heart Bell route. Use native clicks for placement and each Survival operation."""
import json
import os
import subprocess
import time

from workshops import record_clip


def finish_clip(qa, name, offset):
    video = qa / 'captures' / (name + '.mp4')
    wave = qa / 'bell.wav'
    # The OpenAL wave driver appends stereo PCM while the client runs. Its header
    # stays unfinished until shutdown, so read only the bytes written during the shot.
    if offset and wave.stat().st_size > offset:
        mixed = video.with_suffix('.mixed.mp4')
        subprocess.run(['ffmpeg', '-loglevel', 'error', '-i', str(video),
                        '-skip_initial_bytes', str(offset), '-f', 's16le', '-ar', '48000',
                        '-ac', '2', '-i', str(wave), '-c:v', 'copy', '-c:a', 'aac',
                        '-b:a', '192k', '-af', 'apad', '-shortest', '-movflags', '+faststart',
                        '-y', str(mixed)], check=True)
        mixed.replace(video)
    info = json.loads(subprocess.check_output([
        'ffprobe', '-v', 'error', '-show_entries', 'stream=codec_type,width,height,duration',
        '-of', 'json', str(video)]))
    image = next(stream for stream in info['streams'] if stream['codec_type'] == 'video')
    assert image['width'] == 1280 and image['height'] == 720 and float(image['duration']) >= 8.4, info
    return info['streams']


def run(qa, process, chat, command, expect, capture, wait_for):
    def key(k):
        process('xdotool', 'key', str(k))

    def use():
        time.sleep(.33)
        process('xdotool', 'click', '3')

    def mark(where, **fields):
        command('shop_bell', mark=where)
        expect(shopScene='bell_' + where, shopFormed=True, **fields)

    key('Escape')
    expect(screen='InGame', windowWidth=1280, windowHeight=720)
    chat('difficulty peaceful')
    chat('time set noon')
    chat('give @s examplemod:creaking_heart_bell')
    key(1)
    command('shop_bell', mark='place')
    expect(bellPlacement=True)
    process('xdotool', 'keydown', 'F3', 'key', 'd', 'keyup', 'F3')
    capture('bell-placement-hud')
    use()
    expect(shopKind='BELL', shopFormed=True, shopLayout=0, shopDesign=0, bellFacing='SOUTH')
    key('F1')
    for angle in ('front', 'back', 'ground'):
        mark(angle)
        capture('bell-' + angle, 2.5 if angle == 'front' else .85)
    key('F1')
    mark('parts')
    clips = {}
    inspect = os.environ.get('BELL_STUMP') == '1'
    shots = ('trim-tip', 'trim-bridge', 'rail-tip', 'rail-bridge', 'reach-tip', 'reach-bridge') if inspect else ('front', 'side')
    rune = os.environ.get('BELL_RUNE', '')
    if inspect and rune:
        shots = ('origin-tip', 'origin-bridge', 'reach-tip', 'reach-bridge')
    checks = {}
    for slot, angle in enumerate(shots, 1):
        key(slot)
        mark('stump', shopControl='TARGET', bellHandRolls=2, shopTarget=False)
        if inspect:
            before = expect(shopXP=0, shopTps=20, stumpSeat={})['stumpHeld']
            assert before['item'] == ('examplemod:pickaxe_left_tip' if slot % 2 else 'examplemod:pickaxe_head_bridge')
            assert before['count'] == 1 and before['actions'] == 0 and len(before['rolls']) == 2
        if slot == 1:
            capture('bell-stump-hud')
        use()
        expect(shopHandEmpty=True, bellTargetRolls=2, shopPhase=0)
        if inspect:
            expect(stumpSeat=before, stumpHeld={})
        if slot == 1:
            capture('bell-loaded-hud')
        mark('stone', shopControl='PULL', shopSneak=False)
        use()
        if slot == 1:
            capture('bell-preview-hud', .5)
        # Pause world simulation just for the camera move. Confirm with the actual
        # crouched player, then run continuously from tick 168 until idle.
        mark('hold', bellFrozen=True, shopPhase=0, bellTargetRolls=2)
        process('xdotool', 'keydown', 'Shift_L')
        try:
            expect(shopSneak=True, shopControl='PULL')
            use()
            expect(shopPhase=5, shopTicks=168, bellDuration=168, bellTargetRolls=1)
        finally:
            process('xdotool', 'keyup', 'Shift_L')
        expect(shopSneak=False)
        key('F1')
        mark(angle, bellFrozen=True, shopTicks=168)
        if inspect:
            after = expect(stumpHeld={}, shopXP=0, shopTps=5 if angle.startswith('origin-') else 20)['stumpSeat']
            single, = after['rolls']
            assert single in before['rolls'] and after == dict(before, rolls=[single], actions=1)
        capture('bell-' + angle + '-loaded', .8)
        name = 'bell-live-' + angle
        with record_clip(qa, name, fps=24):
            wave = qa / 'bell.wav'
            offset = wave.stat().st_size if wave.is_file() else 0
            time.sleep(.5)
            mark('resume', bellFrozen=False, shopPhase=5)
            for ticks, label in ((140, 'lift'), (108, 'strike'), (90, 'return')):
                wait_for(lambda s: s.get('shopPhase') == 5 and s.get('shopTicks', 168) <= ticks, label)
                capture('bell-' + angle + '-' + label, 0)
            if angle.startswith('origin-'):
                wait_for(lambda s: s.get('shopPhase') == 0, 'complete at 5 TPS', timeout=45)
            expect(shopPhase=0, shopTicks=0, shopTarget=True, bellTargetRolls=1)
            capture('bell-' + angle + '-settled', .8)
        key('F1')
        mark('stump', shopControl='TARGET', shopHandEmpty=True)
        use()
        expect(shopTarget=False, bellHandRolls=1)
        if inspect:
            expect(stumpSeat={}, stumpHeld=after, shopXP=0)
            checks[angle] = dict(input=before, returned=after)
        capture('bell-retrieved-' + angle, .35)
        clips[name] = finish_clip(qa, name, offset)
    result = {'pass': True, 'scope': 'bell', 'ticks': 168, 'clips': clips}
    if inspect:
        contact = os.environ.get('BELL_CONTACT') == '1'
        expected = {220: (6.1, -19.954148), 192: (6.54, -19.320908)} if contact else {
            220: (6.476295, -19.116491), 192: (8.391406, -17.509522)}
        active = {220: 0, 192: 0}
        for line in (qa / 'client.log').read_text(errors='replace').splitlines():
            if not line.startswith('STUMP_EDGE '):
                continue
            _, progress, bottom, _, vertices, z = map(float, line.split()[1:])
            height, depth = expected[vertices]
            assert abs(bottom - height) < .0001 and abs(z - depth) < .0001, line
            if progress > 0:
                active[int(vertices)] += 1
        assert all(active.values()), active
        result.update(route='stump', parts=checks, contact=contact, active=active, rune=rune)
        if rune:
            origins = []
            for line in (qa / 'client.log').read_text(errors='replace').splitlines():
                if not line.startswith('RUNE_START '):
                    continue
                _, v, x, y, z = map(float, line.split()[1:])
                delta = 20 * (v + 1.44)

                def ease(duration):
                    t = min(1, max(0, delta / duration))
                    return t * t * (3 - 2 * t)

                expected_z = -16.25 - 1.8 * ease(12)
                if rune == 'lift':
                    expected_z += .75 * (1 - ease(6))
                assert abs(z - expected_z) < .0001 and abs(y - (14.6 + 7.9 * ease(12))) < .0001, line
                origins.append(delta)
            assert min(origins) < 1 and max(origins) > 10
            result.update(runeSamples=len(origins))
    (qa / 'result.json').write_text(json.dumps(result, indent=2))
    print('BELL_NATIVE_PASS', result, flush=True)
