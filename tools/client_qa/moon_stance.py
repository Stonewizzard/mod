"""One continuous Survival take from a single grounded Moonfall stance."""
import json
import os
import time

from workshops import finish_clip, record_clip


def run(qa, process, chat, command, expect, capture, wait_for):
    assert os.environ.get('MOON_STANCE') == '1'
    clean = os.environ.get('MOON_STANCE_CLEAN') == '1'
    name = 'moon-stance-clean' if clean else 'moon-stance-hud'
    wave = qa / 'moon_native.wav'
    clicks = []
    locked = dict(shopSummit=True, moonStanding=True, moonError='', shopTps=20)
    tip = dict(moonFirst='examplemod:mining_speed', moonFirstTier=6, moonSecond='examplemod:fortune',
               moonSecondTier=4, moonSecondGrade='B')

    def check(**fields):
        return expect(**locked, **fields)

    def look(where, slot=None):
        if slot:
            process('xdotool', 'key', str(slot))
        command(where)
        return check(shopScene=where, shopSneak=False, moonAimed=True, shopHudHidden=False)

    def click(where, label, sneak=False):
        time.sleep(.35)
        state = check(shopScene=where, shopSneak=sneak, shopHit=True, moonLegal=True, shopHudHidden=False)
        distance = state['moonDistance']
        assert 0 < distance <= 4.5
        clicks.append(dict(action=label, pick=state['shopPick'], sneak=sneak, distance=distance,
                           tick=state['moonObserved'], tank=state['shopTank']))
        process('xdotool', 'click', '3')

    def operate(label, control, watch, phase, ticks, before, after):
        check(shopPhase=0, shopTicks=0, shopHandEmpty=True, **before)
        click(control, label + '-preview')
        capture(name + '-' + label + '-preview', .6)
        check(shopSneak=False, shopPhase=0, shopTicks=0, shopHandEmpty=True, **before)
        process('xdotool', 'keydown', 'Shift_L')
        try:
            check(shopSneak=True, shopPhase=0, shopHandEmpty=True, **before)
            click(control, label + '-confirm', sneak=True)
            assert clicks[-1]['pick'] == clicks[-2]['pick']
            first = check(shopPhase=phase, shopSneak=True, **before)
            assert 0 < first['shopTicks'] <= ticks, first
        finally:
            process('xdotool', 'keyup', 'Shift_L')
        check(shopSneak=False, shopPhase=phase, **before)
        look(watch)
        capture(name + '-' + label + '-confirmed', .08)
        if clean:
            process('xdotool', 'key', 'F1')
        try:
            check(shopPhase=phase, shopHudHidden=clean, **before)
            at = 37 if phase == 3 else 40
            wait_for(lambda s: s.get('shopPhase') == phase and s['shopTicks'] <= ticks - at, label)
            capture(name + '-' + label + '-contact', 0)
            check(shopPhase=phase, shopHudHidden=clean, **before)
            check(shopPhase=0, shopTicks=0, shopHandEmpty=True, **after)
        finally:
            if clean:
                process('xdotool', 'key', 'F1')
        check(shopHudHidden=False)
        capture(name + '-' + label + '-settled', .55)

    process('xdotool', 'key', 'Escape')
    expect(screen='InGame', windowWidth=1280, windowHeight=720)
    chat('difficulty peaceful')
    chat('time set noon')
    chat('experience add @s 25 points')
    process('xdotool', 'keydown', 'F3', 'key', 'd', 'keyup', 'F3')
    command('shop_press')
    check(shopScene='shop_press', shopKind='STILL', shopFormed=False)
    time.sleep(.6)
    look('shop_press_gap', 8)
    click('shop_press_gap', 'build')
    built = check(shopFormed=True, shopHandEmpty=True, shopLayout=1, shopDesign=2,
                  shopTank=0, shopTarget=False, shopDonor=False)
    assert built['shopXP'] >= 25, built
    locked.update(shopXP=built['shopXP'], shopFormed=True, moonController=built['moonController'])
    look('shop_press_view')
    time.sleep(4)  # let the initial recipe notification clear
    with record_clip(qa, name, fps=24):
        offset = wave.stat().st_size
        assert offset > 44
        time.sleep(.75)
        look('shop_press_donor', 5)
        check(shopHandGrade='D', moonSecondGrade='S')
        click('shop_press_donor', 'donor')
        check(shopDonor=True, shopHandEmpty=True)
        operate('distill', 'shop_press_donor', 'shop_press_view', 3, 80,
                dict(shopTank=0, shopDonor=True, shopTarget=False),
                dict(shopTank=3, shopDonor=False, shopTarget=False))

        look('shop_press_target', 6)
        check(shopHandGrade='A', moonFirstGrade='A', **tip)
        click('shop_press_target', 'seat')
        check(shopTarget=True, shopHandEmpty=True, shopGrade='A', shopChoice=0, **tip)
        look('shop_press_dial')
        for choice in (1, 0):
            click('shop_press_dial', 'select-' + str(choice))
            check(shopChoice=choice, shopTank=3, shopPhase=0, shopGrade='A', **tip)
        look('shop_pull')
        loaded = dict(tip, shopDonor=False, shopTarget=True, shopTier=6)
        operate('infuse', 'shop_pull', 'shop_moon_pool', 4, 60,
                dict(loaded, shopTank=3, shopGrade='A', shopChoice=0),
                dict(loaded, shopTank=0, shopGrade='S'))

        look('shop_press_target')
        click('shop_press_target', 'collect')
        got = check(shopPhase=0, shopTicks=0, shopTank=0, shopTarget=False, shopDonor=False,
                    shopHandEmpty=False, shopHandGrade='S', moonFirstGrade='S', **tip)
        capture(name + '-collected', .9)
        final = check(shopTank=0, shopHandGrade='S', moonFirstGrade='S', **tip)

    assert final['moonObserved'] >= 140, final
    clip = finish_clip(qa / 'captures' / (name + '.mp4'), wave, offset, duration=140)
    assert clip['gain'] and any(s['codec_type'] == 'audio' for s in clip['streams']), clip
    result = dict(scope='moon_native', stationary=True, clips={name: clip}, continuousHud=not clean,
                  observedTicks=final['moonObserved'], clicks=clicks, maxReach=max(c['distance'] for c in clicks),
                  tank=[0, 3, got['shopTank']], targetCollected=got['shopHandGrade'], xp=got['shopXP'],
                  firstTier=got['moonFirstTier'], secondGrade=got['moonSecondGrade'], secondTier=got['moonSecondTier'])
    result['pass'] = True
    (qa / 'result.json').write_text(json.dumps(result, indent=2))
    print('MOON_STANCE_PASS', result, flush=True)
