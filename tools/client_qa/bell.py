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
    contact = os.environ.get('BELL_CONTACT') == '1'
    angles = ['front', 'side'] + (['tip', 'bridge'] if contact else [])
    for slot, angle in enumerate(angles, 1):
        key(slot)
        mark('stump', shopControl='TARGET', bellHandRolls=2, shopTarget=False)
        if slot == 1:
            capture('bell-stump-hud')
        use()
        seat = 'BRIDGE' if angle == 'bridge' else 'TIP'
        loaded = expect(shopHandEmpty=True, bellTargetRolls=2, shopPhase=0, bellSeat=seat)
        surface = 6.54 if seat == 'BRIDGE' else 6.1
        assert abs(loaded['bellBottom'] - surface) < .0001, loaded
        if slot == 1:
            capture('bell-loaded-hud')
        mark('stone', shopControl='PULL', shopSneak=False)
        use()
        if slot == 1:
            capture('bell-preview-hud', .5)
        # Confirm with the crouched player, then frame the shot before the clock starts.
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
        if angle in ('tip', 'bridge'):
            prefix = 'bell-' + angle + '-'
            for view in ('trim', 'rail', 'origin'):
                mark(view, bellFrozen=True, shopTicks=168, bellSeat=seat)
                capture(prefix + view, .75)
            # Use vanilla /tick step for the rise. Both full-length clips run at normal speed.
            for ticks, label in ((135, 'start'), (132, 'rise'), (129, 'clear')):
                mark(label, bellFrozen=True, shopPhase=5, bellSeat=seat)
                # Running stations sync on even game ticks, so the client can trail by one.
                wait_for(lambda s: s.get('shopTicks') in (ticks, ticks + 1), prefix + label)
                capture(prefix + label, .35)
            mark('resume', bellFrozen=False, shopPhase=5, shopTps=20)
            expect(shopPhase=0, shopTicks=0, bellTargetRolls=1, bellSeat=seat)
        else:
            mark(angle, bellFrozen=True, shopTicks=168)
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
                expect(shopPhase=0, shopTicks=0, shopTarget=True, bellTargetRolls=1, bellSeat=seat)
                capture('bell-' + angle + '-settled', .8)
            clips[name] = finish_clip(qa, name, offset)
        key('F1')
        mark('stump', shopControl='TARGET', shopHandEmpty=True)
        use()
        expect(shopTarget=False, bellHandRolls=1)
        capture('bell-retrieved-' + angle, .35)
    result = {'pass': True, 'scope': 'bell', 'ticks': 168, 'clips': clips, 'angles': angles}
    (qa / 'result.json').write_text(json.dumps(result, indent=2))
    print('BELL_NATIVE_PASS', result, flush=True)
