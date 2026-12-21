"""Native input checks for Far Kingdoms and Soul Willow on a disposable Superflat world."""
from array import array
import json
import subprocess
import time

from workshops import record_clip


def finish_clip(video, wave, offset, duration):
    # OpenAL finalizes the WAV header at shutdown. Use only the PCM recorded during
    # this shot and apply one constant gain to the entire mix, preserving dynamics.
    gain = None
    if offset:
        with wave.open('rb') as stream:
            stream.seek(offset)
            pcm = stream.read()
        peak = max(map(abs, array('h', pcm)), default=0)
        if peak:
            gain = min(128, 17000 / peak)
            mixed = video.with_suffix('.mixed.mp4')
            subprocess.run(['ffmpeg', '-loglevel', 'error', '-i', str(video),
                            '-f', 's16le', '-ar', '48000', '-ac', '2', '-i', 'pipe:0',
                            '-c:v', 'copy', '-c:a', 'aac', '-b:a', '192k',
                            '-af', f'volume={gain},apad', '-shortest', '-movflags', '+faststart',
                            '-y', str(mixed)], input=pcm, check=True)
            mixed.replace(video)
    streams = json.loads(subprocess.check_output([
        'ffprobe', '-v', 'error', '-show_entries', 'stream=codec_type,width,height,duration,r_frame_rate',
        '-of', 'json', str(video)]))['streams']
    image = next(s for s in streams if s['codec_type'] == 'video')
    assert (image['width'], image['height'], image['r_frame_rate']) == (1280, 720, '24/1'), streams
    assert float(image['duration']) >= duration / 20, streams
    return {'streams': streams, 'gain': gain}


def run(qa, process, chat, command, expect, capture, wait_for):
    def key(k):
        process('xdotool', 'key', str(k))

    def use():
        time.sleep(.33)
        process('xdotool', 'click', '3')

    def mark(where, **fields):
        command('shop_realms_willow', mark=where)
        return expect(shopScene='rw_' + where, shopFormed=True, **fields)

    def rejected(name, **unchanged):
        before = expect(shopHit=True, shopPhase=0, **unchanged)['shopSwings']
        use()
        wait_for(lambda s: s.get('shopSwings', 0) > before, name + ' native hand swing')
        capture(name + '-hud', .42)
        expect(shopPhase=0, shopTicks=0, **unchanged)

    def record(shot, willow=False, **result):
        phase, duration = (1, 24) if willow else (5, 50)
        wave = qa / 'realms_willow.wav'
        capture(shot + '-ready', .55)
        with record_clip(qa, shot, fps=24):
            offset = wave.stat().st_size if wave.is_file() else 0
            time.sleep(.45)
            if willow:
                # The lantern is in reach from both recording angles. Include the actual
                # click and its chime, and check that the transfer commits before the pulse.
                use()
                expect(shopPhase=phase, shopTicks=duration, **result)
            mark('resume', shopFrozen=False, shopPhase=phase)
            # Allow for the polling interval and the time to present the native frame.
            for tick in ((2, 10, 17) if willow else (14, 30, 39)):
                wait_for(lambda s: s.get('shopPhase') == phase and s.get('shopTicks', duration) <= duration - tick,
                         shot + ' tick ' + str(tick))
                capture(f'{shot}-t{tick}', 0)
            expect(shopPhase=0, shopTicks=0, **result)
            capture(shot + '-settled', .75)
        key('F1')
        clips[shot] = finish_clip(qa / 'captures' / (shot + '.mp4'), wave, offset, duration)

    key('Escape')
    expect(screen='InGame', windowWidth=1280, windowHeight=720)
    chat('difficulty peaceful')
    chat('time set noon')
    process('xdotool', 'keydown', 'F3', 'key', 'd', 'keyup', 'F3')
    clips = {}
    mark('realms', shopKind='INFLUENCE', shopLayout=0, shopDesign=0)
    realms = [('nether', 'LEFT'), ('end', 'RIGHT')]
    for choice, (realm, button) in enumerate(realms):
        for slot, angle in enumerate(('front', 'detail'), 1 + 2 * choice):
            mark('target', shopHit=True, shopTarget=False)
            key(slot)
            expect(shopInfluence='NONE', shopActions=0, shopHandEmpty=False)
            if slot == 1:
                capture('realms-placement-hud', 1.25)
            use()
            expect(shopTarget=True, shopHandEmpty=True, shopChoice=0)
            mark(realm, shopControl=button, shopSneak=False)
            use()
            expect(shopChoice=choice, shopPhase=0, shopInfluence='NONE')
            if angle == 'front':
                capture(realm + '-preview-hud', .5)
            process('xdotool', 'keydown', 'Shift_L')
            try:
                expect(shopSneak=True)
                time.sleep(.2)
                if angle == 'front':
                    opposite, other = realms[1 - choice]
                    mark(opposite, shopControl=other, shopSneak=True)
                    rejected(realm + '-wrong-button', shopChoice=choice, shopInfluence='NONE', shopActions=0)
                # Re-aim at crouching eye height before confirming the original preview.
                mark(realm, shopControl=button, shopSneak=True)
                mark('hold', shopFrozen=True, shopPhase=0, shopControl=button)
                use()
                expect(shopPhase=5, shopTicks=50, shopChoice=choice, shopInfluence=realm.upper(), shopActions=1)
            finally:
                process('xdotool', 'keyup', 'Shift_L')
            expect(shopSneak=False)
            key('F1')
            mark(angle, shopFrozen=True, shopTicks=50)
            record(realm + '-' + angle, shopTarget=True, shopInfluence=realm.upper(), shopActions=1)
            mark('target', shopHit=True, shopHandEmpty=True)
            use()
            expect(shopTarget=False, shopHandEmpty=False, shopInfluence=realm.upper(), shopActions=1)

    mark('willow', shopKind='ARRAY', shopLayout=2, shopDesign=0, shopBank=0)
    mark('lantern-front', shopHit=True)
    key(1)
    expect(shopRod=True, shopBound=False, shopXP=0)
    mark('orb', shopFrozen=True, shopLoose=3)
    rejected('willow-unlinked', shopBound=False, shopBank=0, shopLoose=3, shopXP=0)
    mark('bank', shopBankHit=True, shopBank=0)
    use()
    expect(shopBound=True, shopBank=0, shopLoose=3)
    capture('willow-linked-hud', .45)
    for before, angle in [(0, 'front'), (3, 'detail')]:
        mark('lantern-' + angle, shopHit=True, shopBound=True, shopBank=before)
        if before:
            mark('orb', shopFrozen=True, shopLoose=3)
        expect(shopHit=True, shopLoose=3, shopFrozen=True)
        capture('willow-' + angle + '-hud', .5)
        key('F1')
        record('willow-' + angle, willow=True, shopBank=before + 3, shopLoose=0, shopXP=0)
        capture('willow-' + angle + '-banked-hud', .15)
    rejected('willow-empty', shopBank=6, shopLoose=0, shopXP=0)
    result = {'pass': True, 'scope': 'realms_willow', 'bank': [0, 3, 6], 'clips': clips}
    (qa / 'result.json').write_text(json.dumps(result, indent=2))
    print('REALMS_WILLOW_NATIVE_PASS', result, flush=True)
