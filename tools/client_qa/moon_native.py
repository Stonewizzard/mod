"""Record Moonfall from the Survival player's crosshair, including both pull sounds."""
import json
import time

from workshops import finish_clip, record_clip


def run(qa, process, chat, command, expect, capture, wait_for):
    wave = qa / 'moon_native.wav'
    clips = {}

    def use():
        time.sleep(.35)
        process('xdotool', 'click', '3')

    def aim(where, slot=None):
        if slot:
            process('xdotool', 'key', str(slot))
        command(where)
        return expect(shopScene=where, shopHit=True, shopSummit=True, shopSneak=False, shopHudHidden=False)

    def operation(name, where, phase, ticks, before, after):
        # The press dispatches frame cells by position. Keep the same cell at both eye heights.
        view = aim(where)
        aimed = dict(shopHit=True, shopPick=view['shopPick'], shopScene=where, shopHudHidden=False,
                     shopTps=20, shopHandEmpty=True, shopXP=xp)
        expect(shopPhase=0, shopTicks=0, **aimed, **before)
        with record_clip(qa, name, fps=24):
            offset = wave.stat().st_size
            use()
            capture(name + '-preview-hud', .55)
            expect(shopSneak=False, shopPhase=0, shopTicks=0, **aimed, **before)
            process('xdotool', 'keydown', 'Shift_L')
            try:
                time.sleep(.35)
                expect(shopSneak=True, shopPhase=0, **aimed, **before)
                use()
                start = expect(shopPhase=phase, shopSneak=True, shopXP=xp, **before)
                assert 0 < start['shopTicks'] <= ticks, start
            finally:
                process('xdotool', 'keyup', 'Shift_L')
            expect(shopPhase=phase, shopSneak=False, **before)
            capture(name + '-confirmed-hud', .12)
            # The donor rises during extraction. The second bead strikes at infusion tick 42.
            at = 18 if phase == 3 else 40
            wait_for(lambda s: s.get('shopPhase') == phase and s['shopTicks'] <= ticks - at, name)
            capture(name + '-contact-hud', 0)
            expect(shopPhase=phase, shopXP=xp, **before)
            end = expect(shopPhase=0, shopTicks=0, shopHandEmpty=True, shopXP=xp, **after)
            capture(name + '-settled-hud', .95)
        clip = finish_clip(qa / 'captures' / (name + '.mp4'), wave, offset, ticks)
        assert clip['gain'] and any(s['codec_type'] == 'audio' for s in clip['streams']), clip
        clips[name] = dict(clip, pick=view['shopPick'], phase=phase, ticks=ticks,
                           tankBefore=start['shopTank'], tankAfter=end['shopTank'])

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
    xp = built['shopXP']
    assert xp >= 25, built

    aim('shop_press_donor', 5)
    expect(shopHandGrade='D')
    use()
    expect(shopDonor=True, shopHandEmpty=True)
    operation('moon-native-distill', 'shop_press_donor', 3, 80,
              dict(shopTank=0, shopDonor=True, shopTarget=False),
              dict(shopTank=3, shopDonor=False, shopTarget=False))

    aim('shop_press_target', 6)
    expect(shopHandGrade='A')
    use()
    expect(shopTarget=True, shopHandEmpty=True, shopGrade='A', shopChoice=0)
    aim('shop_press_dial')
    for choice in (1, 0):
        use()
        expect(shopChoice=choice, shopTank=3, shopPhase=0, shopGrade='A')
    target = dict(shopDonor=False, shopTarget=True, shopTier=6)
    operation('moon-native-infuse', 'shop_pull', 4, 60,
              dict(target, shopTank=3, shopGrade='A', shopChoice=0),
              dict(target, shopTank=0, shopGrade='S'))

    aim('shop_press_target')
    use()
    got = expect(shopPhase=0, shopTank=0, shopTarget=False, shopDonor=False,
                 shopHandEmpty=False, shopHandGrade='S', shopXP=xp)
    capture('moon-native-returned-hud', .5)
    result = dict(scope='moon_native', clips=clips, targetCollected=got['shopHandGrade'], xp=got['shopXP'])
    result['pass'] = True
    (qa / 'result.json').write_text(json.dumps(result, indent=2))
    print('MOON_NATIVE_PASS', result, flush=True)
