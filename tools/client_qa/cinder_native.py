"""Operate the linked Cinderstamp controls as a Survival player, including both confirmation clicks."""
from contextlib import contextmanager
import json
import os
import time

from workshops import finish_clip, record_clip


def run(qa, process, chat, command, expect, capture, wait_for):
    clips, takes = {}, []
    wave = qa / 'cinder_native.wav'

    def key(value):
        process('xdotool', 'key', str(value))

    def use():
        time.sleep(.36)  # All input runs at 20 TPS, outside the four-tick use cooldown.
        process('xdotool', 'click', '3')

    def aim(where, **wanted):
        command('shop_' + where)
        return expect(shopScene='shop_' + where, shopFormed=True, shopHit=True, shopSneak=False,
                      shopFrozen=False, shopTps=20, shopPhase=0, **wanted)

    def mark(where, **wanted):
        command('shop_treatment', mark=where)
        return expect(shopScene='treatment_' + where, shopFormed=True, **wanted)

    @contextmanager
    def record(name):
        with record_clip(qa, name, fps=24):
            offset = wave.stat().st_size
            time.sleep(.52)
            yield
        streams = finish_clip(qa / 'captures' / (name + '.mp4'), wave, offset)['streams']
        assert any(s['codec_type'] == 'audio' for s in streams), streams
        clips[name] = streams

    def load(port, slot, expected=None):
        key(slot)
        held = aim(port, shopHandCount=1, shopDonorCount=0, shopTargetCount=int(port == 'cup'))['cinderHand']
        assert held and (expected is None or held == expected), (port, held, expected)
        use()
        expect(shopTargetCount=1, shopDonorCount=int(port == 'cup'), shopHandCount=0,
               **{'cinderTarget' if port == 'target' else 'cinderDonor': held})
        return held

    def confirm(name, loaded):
        aim('transfer_pull', shopControl='PULL', shopHudHidden=False, **loaded)
        # Keep the live action bar and both chain sounds, separately from the uninterrupted press shot.
        with record(name + '-hud'):
            use()
            capture(name + '-preview-hud', .55)
            expect(shopPhase=0, shopControl='PULL', shopSneak=False, **loaded)
            process('xdotool', 'keydown', 'Shift_L')
            try:
                expect(shopSneak=True, shopHit=True, shopControl='PULL')
                mark('hold', shopFrozen=True, shopControl='PULL', shopPhase=0, **loaded)
                use()
                confirmed = expect(shopSneak=True, shopPhase=5, shopTicks=50, shopFrozen=True,
                                   shopChoice=loaded['shopChoice'], shopControl='PULL')
                capture(name + '-confirmed-hud', .65)
                time.sleep(.55)
            finally:
                process('xdotool', 'keyup', 'Shift_L')
            expect(shopSneak=False, shopTicks=50, shopFrozen=True)
        return confirmed

    def film(name, view, active, done):
        key('F1')
        try:
            # The side camera inherits the rate set by the oblique camera.
            if view == 'side':
                command('shop_cinder_oblique')
                expect(shopScene='shop_cinder_oblique', shopTps=10, shopFrozen=True, shopTicks=50)
            command('shop_cinder_' + view)
            expect(shopScene='shop_cinder_' + view, shopTps=20 if view == 'view' else 10,
                   shopHudHidden=True, shopFrozen=True, shopPhase=5, shopTicks=50, **active)
            capture(name + '-loaded', .6)
            with record(name):
                mark('resume', shopFrozen=False, shopPhase=5, **active)
                # The recording is continuous. PNG labels describe the firing sequence, not exact frames.
                moments = [('split', 20)] if active['shopChoice'] == 16 else [
                    ('feed', 18), ('first', 28), ('second', 37)]
                for label, tick in moments:
                    wait_for(lambda s: s.get('shopPhase') == 5 and s['shopTicks'] <= 50 - tick,
                             name + ' ' + label)
                    capture(name + '-' + label, 0)
                    expect(shopPhase=5, **active)
                expect(shopPhase=0, shopTicks=0, shopChoice=16, shopTargetCount=1, shopDonorCount=0,
                       shopHandCount=0, cinderTarget=done, cinderDonor={}, shopXP=xp)
                capture(name + '-settled', .7)
            if view != 'view':
                command('shop_cinder_view')
                expect(shopScene='shop_cinder_view', shopTps=20)
        finally:
            key('F1')
        aim('target', shopTargetCount=1, shopHandCount=0, cinderTarget=done, shopHudHidden=False)
        use()
        return expect(shopTargetCount=0, shopDonorCount=0, shopHandCount=1, cinderHand=done, shopXP=xp)

    def take(operation, view, tip, donor, choice):
        name = 'cinder-native-' + operation + '-' + ('front' if view == 'view' else view)
        loaded = dict(shopTargetCount=1, shopDonorCount=int(bool(donor)), shopHandCount=0,
                      cinderTarget=tip, cinderDonor=donor, shopChoice=choice, shopXP=xp)
        if operation == 'upgrade' and view == 'view':
            mark('cinder-stud', shopPhase=0, shopControl='SELECT', shopHit=True, **loaded)
            for selected in (1, 0):
                use()
                expect(shopPhase=0, shopControl='SELECT', **dict(loaded, shopChoice=selected))
                if selected == 1:
                    capture('cinder-native-selector-hud', .45)
        confirmed = confirm(name, loaded)
        rolls = tip['rolls'].copy()
        if operation == 'upgrade':
            source = donor['rolls'][0]
            assert source['id'] == rolls[0]['id'] == 'examplemod:mining_speed'
            assert (rolls[0]['tierRank'], source['tierRank'], rolls[0]['scaling']) == (6, 3, 'A')
            rolls[0] = dict(rolls[0], value=source['value'], tierRank=source['tierRank'], tierId=source['tierId'])
        elif operation == 'annul':
            remaining, = confirmed['cinderTarget']['rolls']
            assert remaining in rolls and len(rolls) == 2
            rolls = [remaining]
        else:
            assert choice in (8, 9) and len(rolls) == 1
            source = donor['rolls'][choice - 8]
            assert source['id'] != rolls[0]['id']
            rolls.append(dict(source, qualityScale=tip['quality'] / 100))
        done = dict(tip, rolls=rolls, actions=tip['actions'] + 1)
        # Only annulment commits at confirmation. Both inputs for the other recipes persist to tick 50.
        active = dict(loaded, cinderTarget=done if choice == 16 else tip)
        expect(shopFrozen=True, shopPhase=5, shopTicks=50, **active)
        returned = film(name, view, active, done)
        takes.append(dict(clip=name, choice=choice, before=tip, donor=donor, atConfirm=active['cinderTarget'],
                          collected=returned['cinderHand'], xp=returned['shopXP']))
        print(name, 'passed', flush=True)
        return returned['cinderHand']

    key('Escape')
    expect(screen='InGame', windowWidth=1280, windowHeight=720)
    chat('difficulty peaceful')
    chat('time set noon')
    chat('experience add @s 25 points')
    process('xdotool', 'keydown', 'F3', 'key', 'd', 'keyup', 'F3')
    if os.environ.get('CINDER_REACH') == '1':
        # Exercise the exact bridge choice from the two Grafting Engine studies without freezing the press.
        def cycle(facing):
            name = 'grafting-reach-' + facing.lower()
            stance = dict(reachFacing=facing, reachStance=True, reachError='', shopTps=20, shopFrozen=False,
                          shopXP=25, shopHudHidden=False, shopKind='TRANSFER', shopLayout=1, shopDesign=0)
            mark('reach-setup-' + facing, shopPhase=0, shopTargetCount=0, shopDonorCount=0, **stance)
            hits = {}

            def sight(where, **fields):
                state = mark('reach-' + where, shopPhase=0, shopHit=True, reachLegal=True,
                             shopSneak=where == 'confirm', **stance, **fields)
                hits[where] = dict(pick=state['shopPick'], distance=state['reachDistance'],
                                   control=state['shopControl'], crouching=state['shopSneak'])
                return state

            key(1)
            with record(name):
                tip = sight('target', shopHandCount=1)['cinderHand']
                speed, = tip['rolls']
                assert (tip['part'], tip['quality'], tip['actions']) == ('PICKAXE_LEFT', 80, 0), tip
                assert (speed['id'], speed['tierRank'], speed['scaling']) == ('examplemod:mining_speed', 6, 'A')
                use()
                expect(cinderTarget=tip, shopHandCount=0, shopDonorCount=0, **stance)
                key(2)
                bridge = sight('cup', shopHandCount=1, cinderTarget=tip)['cinderHand']
                assert (bridge['part'], bridge['quality'], bridge['actions']) == ('PICKAXE_BRIDGE', 70, 0)
                _, fortune = bridge['rolls']
                assert (fortune['id'], fortune['tierRank'], fortune['scaling']) == ('examplemod:fortune', 2, 'S')
                use()
                loaded = dict(shopTargetCount=1, shopDonorCount=1, cinderTarget=tip, cinderDonor=bridge, shopHandCount=0)
                sight('stud', shopControl='SELECT', shopChoice=0, **loaded)
                use()
                expect(shopPhase=0, shopChoice=9, shopControl='SELECT', **loaded, **stance)
                capture(name + '-fortune', .35)
                sight('key', shopControl='PULL', shopChoice=9, **loaded)
                use()
                capture(name + '-review', .4)
                expect(shopPhase=0, shopChoice=9, shopSneak=False, **loaded, **stance)
                process('xdotool', 'keydown', 'Shift_L')
                try:
                    expect(shopSneak=True, **stance)
                    sight('confirm', shopControl='PULL', shopChoice=9, **loaded)
                    use()
                    expect(shopPhase=5, shopChoice=9, **loaded, **stance)
                finally:
                    process('xdotool', 'keyup', 'Shift_L')
                mark('reach-watch', shopSneak=False, shopPhase=5, shopChoice=9, **loaded, **stance)
                capture(name + '-active', .7)
                output = dict(tip, rolls=[speed, dict(fortune, qualityScale=.8)], actions=1)
                done = dict(reachDone=True, reachTicks=50, shopChoice=16, shopTicks=0, shopHandCount=0,
                            shopTargetCount=1, shopDonorCount=0, cinderTarget=output, cinderDonor={})
                expect(shopPhase=0, **done, **stance)
                sight('collect', **done)
                use()
                end = expect(reachCollected=True, reachTicks=50, shopPhase=0, shopHandCount=1,
                             shopTargetCount=0, shopDonorCount=0, cinderHand=output, **stance)
                capture(name + '-returned', .45)
            takes.append(dict(facing=facing, hits=hits, before=tip, donor=bridge, choice=9, clip=name,
                              ticks=end['reachTicks'], returned=end['cinderHand']))
            print(name, 'passed', flush=True)

        for facing in ('SOUTH', 'WEST', 'NORTH', 'EAST'):
            cycle(facing)
        result = dict(scope='cinder_native', route='grafting-reach', takes=takes, clips=clips)
        (qa / 'result.json').write_text(json.dumps({'pass': True, **result}, indent=2))
        print('GRAFTING_REACH_PASS', flush=True)
        return
    command('shop_cinder')
    xp = expect(shopScene='shop_cinder', shopKind='TRANSFER', shopLayout=1, shopDesign=0,
                shopFormed=True, shopFrozen=False, shopTps=20, shopXP=25)['shopXP']
    for slot, view in ((1, 'view'), (3, 'oblique'), (5, 'side')):
        fresh = load('target', slot)
        bridge = load('cup', slot + 1)
        assert (fresh['part'], fresh['quality'], fresh['actions']) == ('PICKAXE_LEFT', 80, 0)
        assert (bridge['part'], bridge['quality'], bridge['actions']) == ('PICKAXE_BRIDGE', 70, 0)
        upgraded = take('upgrade', view, fresh, bridge, 0)
    # The final upgraded tip was collected into the now empty sixth hotbar slot.
    load('target', 6, upgraded)
    annulled = take('annul', 'view', upgraded, {}, 16)
    load('target', 6, annulled)
    spare = load('cup', 7, fresh)
    choice = expect(shopDonorCount=1, shopTargetCount=1, shopHandCount=0)['shopChoice']
    assert choice in (8, 9), choice
    take('extract', 'view', annulled, spare, choice)
    result = dict(scope='cinder_native', ticks=50, takes=takes, clips=clips)
    (qa / 'result.json').write_text(json.dumps({'pass': True, **result}, indent=2))
    print('CINDER_NATIVE_PASS', flush=True)
