"""Real Survival inputs and fixed 50-tick shots for Bluefall and the Cartographer's Archive."""
import json
import subprocess
import time

from workshops import record_clip


def finish_clip(video, wave, offset):
    # OpenAL finalizes its WAV header only at shutdown. Read this shot's live PCM.
    if offset and wave.stat().st_size > offset:
        mixed = video.with_suffix('.mixed.mp4')
        subprocess.run(['ffmpeg', '-loglevel', 'error', '-i', str(video),
                        '-skip_initial_bytes', str(offset), '-f', 's16le', '-ar', '48000',
                        '-ac', '2', '-i', str(wave), '-c:v', 'copy', '-c:a', 'aac',
                        '-b:a', '192k', '-af', 'apad', '-shortest', '-movflags', '+faststart',
                        '-y', str(mixed)], check=True)
        mixed.replace(video)
    streams = json.loads(subprocess.check_output([
        'ffprobe', '-v', 'error', '-show_entries', 'stream=codec_type,width,height,duration,r_frame_rate',
        '-of', 'json', str(video)]))['streams']
    image = next(s for s in streams if s['codec_type'] == 'video')
    assert (image['width'], image['height'], image['r_frame_rate']) == (1280, 720, '24/1'), streams
    assert float(image['duration']) >= 2.5, streams
    return streams


def run(qa, process, chat, command, expect, capture, wait_for):
    def key(k):
        process('xdotool', 'key', str(k))

    def use():
        time.sleep(.33)
        process('xdotool', 'click', '3')

    def mark(where, **fields):
        command('shop_treatment', mark=where)
        expect(shopScene='treatment_' + where, shopFormed=True, **fields)

    def cycle(name, angle, choice, **result):
        bath = name == 'bluefall'
        mark('button' if bath else 'stamp', shopControl='PULL', shopSneak=False, shopChoice=choice)
        use()
        if angle == 'front':
            capture(name + '-preview-hud', .45)
        process('xdotool', 'keydown', 'Shift_L')
        try:
            expect(shopSneak=True)
            if bath:
                mark('crouch', shopSneak=True, shopControl='PULL')
            # Freeze before confirmation so moving the camera costs no animation ticks.
            mark('hold', shopFrozen=True, shopPhase=0, shopControl='PULL')
            use()
            expect(shopPhase=5, shopTicks=50, shopChoice=choice, **result)
        finally:
            process('xdotool', 'keyup', 'Shift_L')
        expect(shopSneak=False)
        key('F1')
        mark(angle, shopFrozen=True, shopTicks=50)
        shot = name + '-' + angle
        capture(shot + '-loaded', .65)
        wave = qa / 'wash_archive.wav'
        with record_clip(qa, shot, fps=24):
            offset = wave.stat().st_size if wave.is_file() else 0
            time.sleep(.45)
            mark('resume', shopFrozen=False, shopPhase=5)
            for tick in ((8, 15, 28, 36) if bath else (15, 25, 34)):
                wait_for(lambda s: s.get('shopPhase') == 5 and s.get('shopTicks', 50) <= 50 - tick,
                         shot + ' tick ' + str(tick))
                capture(f'{shot}-t{tick}', 0)
            expect(shopPhase=0, shopTicks=0, shopTarget=True, **result)
            capture(shot + '-settled', .7)
        key('F1')
        clips[shot] = finish_clip(qa / 'captures' / (shot + '.mp4'), wave, offset)

    key('Escape')
    expect(screen='InGame', windowWidth=1280, windowHeight=720)
    chat('difficulty peaceful')
    chat('time set noon')
    process('xdotool', 'keydown', 'F3', 'key', 'd', 'keyup', 'F3')
    clips = {}
    for scene, kind, design in [('bath', 'BATH', 0), ('archive', 'UNVEILER', 1)]:
        mark(scene, shopKind=kind, shopLayout=1, shopDesign=design)
        for slot, angle in enumerate(('front', 'detail'), 1):
            mark('target', shopHit=True, shopTarget=False)
            key(slot)
            expect(shopQuality=80, shopLocked=False, shopHandEmpty=False)
            if slot == 1:
                capture(scene + '-placement-hud', 1.3)
            use()
            expect(shopTarget=True, shopHandEmpty=True, shopChoice=0)
            if kind == 'BATH':
                cycle('bluefall', angle, 0, shopQuality=90)
            else:
                mark('lens', shopControl='SELECT', shopOffers=3)
                use()
                expect(shopChoice=1)
                if slot == 1:
                    capture('archive-lens-hud', .4)
                cycle('archive-reveal', angle, 1, shopOffers=0, shopLocked=False)
                cycle('archive-lock', angle, 8, shopOffers=0, shopLocked=True)
            mark('target', shopHit=True, shopHandEmpty=True)
            use()
            expect(shopTarget=False, shopHandEmpty=False, shopQuality=90 if design == 0 else 80,
                   shopLocked=design == 1, shopOffers=0)
    result = {'pass': True, 'scope': 'wash_archive', 'ticks': 50, 'clips': clips}
    (qa / 'result.json').write_text(json.dumps(result, indent=2))
    print('WASH_ARCHIVE_NATIVE_PASS', result, flush=True)
