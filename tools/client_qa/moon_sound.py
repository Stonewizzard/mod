"""Compare three real Moonfall splashes with the ordinary Survival infusion."""
from array import array
import json
import re
import time

from workshops import finish_clip, record_clip


def run(qa, process, chat, command, expect, capture, wait_for):
    wave = qa / 'moon_sound.wav'
    shots = []

    def use():
        time.sleep(.35)
        process('xdotool', 'click', '3')

    def aim(where, slot=None):
        if slot:
            process('xdotool', 'key', str(slot))
        command(where)
        return expect(shopScene=where, shopHit=True, shopSummit=True, shopSneak=False, shopHudHidden=False)

    def operate(view, phase, before, after, clip=None):
        # Moonfall dispatches by frame cell. Both eye heights must hit that exact cell.
        aimed = dict(shopHit=True, shopPick=view['shopPick'], shopScene=view['shopScene'],
                     shopHudHidden=False, shopHandEmpty=True, **same)
        expect(shopPhase=0, shopTicks=0, **aimed, **before)
        use()
        if clip:
            capture(clip + '-preview-hud', .55)
        expect(shopSneak=False, shopPhase=0, shopTicks=0, **aimed, **before)
        process('xdotool', 'keydown', 'Shift_L')
        try:
            time.sleep(.35)
            expect(shopSneak=True, shopPhase=0, **aimed, **before)
            use()
            start = expect(shopPhase=phase, shopSneak=True, **same, **before)
            assert 0 < start['shopTicks'] <= (60 if phase == 4 else 80), start
        finally:
            process('xdotool', 'keyup', 'Shift_L')
        expect(shopPhase=phase, shopSneak=False, **same, **before)
        if clip:
            capture(clip + '-confirmed-hud', .12)
            wait_for(lambda s: s.get('shopPhase') == phase and s['shopTicks'] <= 20, clip)
            expect(shopPhase=phase, **same, **before)
        expect(shopPhase=0, shopTicks=0, shopHandEmpty=True, **same, **after)

    process('xdotool', 'key', 'Escape')
    expect(screen='InGame', windowWidth=1280, windowHeight=720)
    chat('difficulty peaceful')
    chat('time set noon')
    chat('experience add @s 25 points')
    process('xdotool', 'keydown', 'F3', 'key', 'd', 'keyup', 'F3')
    command('shop_press')
    expect(shopScene='shop_press', shopFormed=False, shopKind='STILL')
    aim('shop_press_gap', 8)
    use()
    built = expect(shopFormed=True, shopHandEmpty=True, shopLayout=1, shopDesign=2, shopTank=0,
                   shopTarget=False, shopDonor=False, shopTps=20)
    assert built['shopXP'] >= 25, built
    same = dict(moonController=built['moonController'], shopTps=20, shopXP=built['shopXP'])
    for mode, donor, target in (('current', 5, 6), ('restrained', 1, 2)):
        name = f'moon-sound-{mode}-20tps'
        if target == 2:
            # This fixture restocks two hotbar slots. The previous result remains in slot 6.
            command('shop_moon_full')
            expect(shopScene='shop_moon_full', shopTank=0, shopTarget=False, shopDonor=False, **same)
        aim('shop_press_donor', donor)
        expect(shopHandGrade='D')
        use()
        expect(shopDonor=True, shopHandEmpty=True)
        operate(aim('shop_press_donor'), 3, dict(shopTank=0, shopDonor=True, shopTarget=False),
                dict(shopTank=3, shopDonor=False, shopTarget=False))
        aim('shop_press_target', target)
        expect(shopHandGrade='A')
        use()
        expect(shopTarget=True, shopHandEmpty=True, shopGrade='A', shopChoice=0)
        aim('shop_press_dial')
        for choice in (1, 0):
            use()
            expect(shopChoice=choice, shopTank=3, shopPhase=0, shopGrade='A')
        tip = dict(shopDonor=False, shopTarget=True, shopTier=6, moonSecondGrade='B')
        view = aim('shop_pull')
        time.sleep(4)  # let the previous distillation chime finish outside both recordings
        with record_clip(qa, name, fps=24):
            offset = wave.stat().st_size
            assert offset > 44, 'OpenAL recorder did not start'
            operate(view, 4, dict(tip, shopTank=3, shopGrade='A', shopChoice=0),
                    dict(tip, shopTank=0, shopGrade='S'), name)
            time.sleep(2)
        end = wave.stat().st_size
        with wave.open('rb') as stream:
            stream.seek(offset)
            pcm = stream.read(end - offset)
        assert len(pcm) >= 5 * 48000 * 4, 'Short OpenAL recording'
        peak = max(map(abs, array('h', pcm)))
        assert 0 < peak < 32767, 'Silent or clipped game audio'
        aim('shop_press_target')
        use()
        expect(shopTank=0, shopTarget=False, shopDonor=False, shopHandGrade='S', moonSecondGrade='B', **same)
        shots.append(dict(clip=name, slot=target, pick=view['shopPick'], start=offset, end=end, peak=peak))

    def contacts():
        log = (qa / 'client.log').read_text(errors='replace')
        return [list(map(int, match)) for match in re.findall(r'MOON_CONTACT (\d+) (\d+) (\d+)', log)]

    wait_for(lambda _: len(contacts()) >= 6, 'six server-observed Moonfall splashes')
    events = contacts()
    ticks = [35, 42, 49]
    assert [(s, t) for s, t, _ in events] == [(s, t) for s in (6, 2) for t in ticks], events
    assert shots[0]['pick'] == shots[1]['pick'], shots
    shared_peak = max(s['peak'] for s in shots)
    for i, shot in enumerate(shots):
        times = [e[2] for e in events[3*i:3*i+3]]
        assert times == [times[0], times[0] + 7, times[0] + 14], times
        shot['gameTicks'] = times
        video = qa / 'captures' / (shot['clip'] + '.mp4')
        result = finish_clip(video, wave, shot['start'], duration=100, fps=24,
                             end=shot['end'], shared_peak=shared_peak)
        assert any(s['codec_type'] == 'audio' for s in result['streams'])
        shot.update(result)
    assert shots[0]['gain'] == shots[1]['gain'] and shots[0]['gain']
    (qa / 'result.json').write_text(json.dumps(dict(
        scope='moon_sound', contactTicks=ticks, grade='A to S', tier=6, secondary='B',
        tank=[0, 3, 0, 3, 0], xp=built['shopXP'], clips=shots, **{'pass': True}), indent=2))
