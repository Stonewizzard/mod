"""Native input checks for Far Kingdoms and Soul Willow on a disposable Superflat world."""
import json
import time

from workshops import finish_clip, record_clip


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
                frame = wait_for(lambda s: s.get('shopPhase') == phase and s.get('shopTicks', duration) <= duration - tick,
                                 shot + ' tick ' + str(tick))
                if not willow:
                    assert all(frame.get(k) == v for k, v in result.items()), (shot, tick, frame)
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
    import os
    swap = os.environ.get('QA_ARRAY_SWAP')
    if swap in ('1', 'both'):
        mark('willow', shopKind='ARRAY', shopLayout=2, shopDesign=0, shopBank=0)
        key(1)
        mark('bank', shopBankHit=True, shopRod=True)
        use()
        expect(shopBound=True, shopBank=0)
        mark('lantern-front', shopHit=True)
        mark('orb', shopFrozen=True, shopLoose=3, shopHit=True)
        wave = qa / 'realms_willow.wav'
        for spider in ([True, False] if swap == 'both' else [True]):
            if not spider:
                mark('swap-bed', shopHit=True, shopPhase=0)
                key(2)
                expect(shopHandEmpty=False, shopRod=False)
                use()
                expect(shopTool=1, shopWear=11, shopHandEmpty=True)
                key(1)
                mark('swap-button', shopHit=True, shopControl='PULL', shopBound=True)
                mark('hold', shopFrozen=True, shopHit=True, shopBank=3)
            name = 'swap-spindle' if spider else 'swap-willow'
            ticks, phase, rate = (24, 1, 5) if spider else (180, 2, 20)
            state = dict(shopBank=3 if spider else 0, shopLoose=0, shopXP=0, shopTarget=not spider,
                         shopTool=0 if spider else 1, shopWear=0)
            with record_clip(qa, name, fps=24):
                offset = wave.stat().st_size
                time.sleep(.5)
                use()
                expect(shopFrozen=True, shopPhase=phase, shopDuration=ticks, shopTicks=ticks, **state)
                capture(name + '-paid', .25)
                key('F1')
                state.update(shopLayout=11 if spider else 2, shopDesign=int(spider), shopTps=rate)
                if spider:
                    state.update(shopCocoon=False, shopShells=0, shopDrops=0, shopAimShell=False)
                mark(name, shopFrozen=True, shopHudHidden=True, shopTicks=ticks, shopPhase=phase, **state)
                capture(name + '-start', .5)
                mark('resume', shopFrozen=False, shopPhase=phase, **state)
                for left in ((17, 9, 5) if spider else (134, 68, 25)):
                    wait_for(lambda s: s.get('shopPhase') == phase and s.get('shopTicks', ticks) <= left, name)
                    capture(f'{name}-under-{left}', 0)
                expect(shopTicks=0, shopPhase=0, **state)
                capture(name + '-idle', .6)
            key('F1')
            clips[name] = finish_clip(qa / 'captures' / (name + '.mp4'), wave, offset, ticks*20/rate)
        result = dict(scope='array_swap', clips=clips, bank=[0, 3, 0] if swap == 'both' else [0, 3])
        (qa / 'result.json').write_text(json.dumps({'pass': True, **result}, indent=2))
        print('ARRAY_SWAP_PASS', result, flush=True)
        return
    seat = os.environ.get('REALM_SEAT') == '1'
    mark('realm-seat' if seat else 'realms', shopKind='INFLUENCE', shopLayout=0, shopDesign=0)
    angles = ('level', 'level', 'reach', 'reach') if seat else ('front', 'detail')
    realms = [('nether', 'LEFT'), ('end', 'RIGHT')]
    for choice, (realm, button) in enumerate(realms):
        for slot, angle in enumerate(angles, 1 + len(angles) * choice):
            bridge = seat and slot % 2 == 0
            shot = f'{realm}-{angle}'
            if seat:
                shot += '-bridge' if bridge else '-tip'
            check_button = angle in ('front', 'level')
            part = dict(realmItem='pickaxe_head_bridge' if bridge else 'pickaxe_left_tip', realmCount=1, shopXP=0)
            mark('target', shopHit=True, shopTarget=False)
            key(slot)
            start = expect(shopInfluence='NONE', shopActions=0, shopHandEmpty=False, realmLift=0, **part)
            if slot == 1:
                capture('realms-placement-hud', 1.25)
            use()
            loaded = dict(shopTarget=True, shopHandEmpty=True, realmLift=.591946, **part)
            fresh = dict(shopInfluence='NONE', shopActions=0, realmRolls=start['realmRolls'], **loaded)
            expect(shopChoice=0, **fresh)
            mark(realm, shopControl=button, shopSneak=False)
            use()
            expect(shopChoice=choice, shopPhase=0, **fresh)
            label = shot if seat else realm
            if check_button:
                capture(label + '-preview-hud', .5)
            process('xdotool', 'keydown', 'Shift_L')
            try:
                expect(shopSneak=True)
                time.sleep(.2)
                if check_button:
                    opposite, other = realms[1 - choice]
                    mark(opposite, shopControl=other, shopSneak=True)
                    rejected(label + '-wrong-button', shopChoice=choice, **fresh)
                # Re-aim at crouching eye height before confirming the original preview.
                mark(realm, shopControl=button, shopSneak=True)
                mark('hold', shopFrozen=True, shopPhase=0, shopControl=button)
                use()
                committed = expect(shopPhase=5, shopTicks=50, shopChoice=choice,
                                   shopInfluence=realm.upper(), shopActions=1, **loaded)
            finally:
                process('xdotool', 'keyup', 'Shift_L')
            expect(shopSneak=False)
            key('F1')
            mark(angle, shopFrozen=True, shopTicks=50)
            result = dict(shopInfluence=realm.upper(), shopActions=1, realmRolls=committed['realmRolls'])
            record(shot, **loaded, **result)
            mark('target', shopHit=True, shopHandEmpty=True)
            use()
            expect(shopTarget=False, shopHandEmpty=False, realmLift=0, **part, **result)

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
