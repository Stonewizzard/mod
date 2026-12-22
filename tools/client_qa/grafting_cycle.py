"""Film the usual Fortune matrix, or one matching Mining Speed take with GRAFTING_SPEED=1."""
import json
import os
import time

from workshops import finish_clip, record_clip


def run(qa, process, chat, command, expect, capture, wait_for, window, physical):
    wave = qa / 'cinder_native.wav'
    clips, takes = {}, []
    speed_run = os.environ.get('GRAFTING_SPEED') == '1'
    support = os.environ.get('GRAFTING_SUPPORT') == '1'
    utility = os.environ.get('GRAFTING_UTILITY', '')
    target_part, donor_part = {
        '': ('PICKAXE_LEFT', 'PICKAXE_BRIDGE'),
        'handle': ('TOOL_HANDLE', 'TOOL_CONNECTOR'),
        'connector': ('TOOL_CONNECTOR', 'TOOL_HANDLE'),
    }[utility]
    choice = 8 if speed_run else 9
    show_roll = os.environ.get('GRAFTING_LABEL') == '1'
    hover = os.environ.get('GRAFTING_HOVER') == '1'  # One arm-front, on the selected fixture.
    base = dict(reachFacing='SOUTH', reachError='', shopKind='TRANSFER', shopLayout=1,
                shopDesign=0, shopXP=25, shopFormed=True)
    stance = dict(base, reachStance=True, shopTps=20, shopFrozen=False, shopHudHidden=False)

    def key(value):
        process('xdotool', 'key', str(value))

    def use():
        time.sleep(.36)
        process('xdotool', 'click', '3')

    def mark(where, **wanted):
        command('shop_treatment', mark='reach-' + where)
        return expect(shopScene='treatment_reach-' + where, **wanted)

    def tooltip(name, slot, held):
        # In 26.3 recovered pieces show all their lore on ordinary hover.
        check = dict(stance, shopPhase=0, shopSneak=False, shopHandCount=1, cinderHand=held)
        expect(screen='InGame', **check)
        with record_clip(qa, name, fps=24):
            time.sleep(.35)
            key('e')
            ui = expect(screen='InventoryScreen', **check)
            try:
                # InventoryScreen places the recipe-book button at left + 104, even when open.
                button, = [b for b in ui['widgets'] if b['enabled'] and b['width'] == 20
                           and b['height'] == 18 and b['y'] == ui['guiHeight'] // 2 - 22]
                x = button['x'] - 104 + 8 + 18 * slot + 8
                y = (ui['guiHeight'] - 166) // 2 + 84 + 58 + 8
                # Move the X11 pointer from the center into the selected hotbar slot. No click.
                for step in range(1, 9):
                    px, py = physical(ui, x + (ui['guiWidth'] / 2 - x) * (8 - step) / 8,
                                      y + (ui['guiHeight'] / 2 - y) * (8 - step) / 8)
                    process('xdotool', 'mousemove', '--window', window, str(px), str(py))
                    time.sleep(.04)
                capture(name, .55)
                snap = json.loads((qa / 'captures' / (name + '.json')).read_text())
                assert snap['screen'] == 'InventoryScreen' and snap['cinderHand'] == held, snap
                time.sleep(.75)
            finally:
                key('Escape')
            expect(screen='InGame', **check)
            time.sleep(.25)
        # Native pointer is in the screen recording. The PNG retains the unobscured tooltip.
        media = finish_clip(qa / 'captures' / (name + '.mp4'), wave, offset=0)
        result.setdefault('hovers', {})[name] = media

    def take(model, view):
        name = 'grafting-' + model + '-' + view + ('-speed' if speed_run else '')
        rate = {'grip': 5, 'seat': 5, 'side': 10, 'donor': 5, 'recipient': 5,
                'cup': 10, 'stop': 10}.get(view, 20)
        hits, stills = {}, {}
        mark('setup-SOUTH', shopPhase=0, shopTargetCount=0, shopDonorCount=0, **stance)

        def sight(where, control, **fields):
            s = mark(where, shopPhase=0, shopHit=True, reachLegal=True, shopControl=control,
                     shopSneak=where == 'confirm', **stance, **fields)
            hits[where] = dict(pick=s['shopPick'], distance=s['reachDistance'],
                               control=control, crouching=s['shopSneak'])
            return s

        key(1)
        tip = sight('target', 'FRAME', shopHandCount=1)['cinderHand']
        kept, = tip['rolls']
        assert (tip['part'], tip['quality'], tip['actions']) == (target_part, 80, 0), tip
        if utility:
            assert kept == dict(id='examplemod:reinforced', value=.08, qualityScale=.8,
                                scaling='A', tierId='t5', tierRank=5), kept
        elif speed_run:
            assert kept == dict(id='examplemod:fortune', value=.5, qualityScale=.8,
                                scaling='B', tierId='t4', tierRank=4), kept
        else:
            assert (kept['id'], kept['tierRank'], kept['scaling']) == ('examplemod:mining_speed', 6, 'A')
        if hover:
            tooltip(name + '-tip', 0, tip)
            sight('target', 'FRAME', shopHandCount=1, cinderHand=tip)
        use()
        expect(cinderTarget=tip, shopHandCount=0, shopDonorCount=0, **stance)
        key(2)
        bridge = sight('cup', 'FRAME', shopHandCount=1, cinderTarget=tip)['cinderHand']
        assert (bridge['part'], bridge['quality'], bridge['actions']) == (donor_part, 70, 0), bridge
        first, second = bridge['rolls']
        if utility:
            assert first == dict(id='examplemod:reinforced', value=.32, qualityScale=.7,
                                 scaling='D', tierId='t3', tierRank=3), first
            assert second == dict(id='examplemod:mending_boost', value=.55, qualityScale=.7,
                                  scaling='S', tierId='t2', tierRank=2), second
        else:
            assert (second['id'], second['tierRank'], second['scaling']) == ('examplemod:fortune', 2, 'S')
            if speed_run:
                assert first == dict(id='examplemod:mining_speed', value=.5, qualityScale=.7,
                                     scaling='D', tierId='t3', tierRank=3), first
        source = bridge['rolls'][choice - 8]
        if hover:
            tooltip(name + '-donor', 1, bridge)
            sight('cup', 'FRAME', shopHandCount=1, cinderHand=bridge, cinderTarget=tip)
        use()
        loaded = dict(shopTargetCount=1, shopDonorCount=1, cinderTarget=tip, cinderDonor=bridge, shopHandCount=0)
        selected = dict(loaded, shopChoice=choice)
        sight('stud', 'SELECT', shopChoice=0, **loaded)
        use()
        expect(shopPhase=0, shopControl='SELECT', **selected, **stance)
        sight('key', 'PULL', **selected)
        use()
        if view == 'front':
            capture(name + '-review', .4)
            if speed_run:
                review = json.loads((qa / 'captures' / (name + '-review.json')).read_text())
                assert all(review[k] == v for k, v in dict(selected, shopControl='PULL', shopSneak=False,
                                                           shopPhase=0, shopHudHidden=False).items()), review
        else:
            time.sleep(.4)
        expect(shopPhase=0, shopSneak=False, **selected, **stance)
        process('xdotool', 'keydown', 'Shift_L')
        try:
            expect(shopSneak=True, **stance)
            sight('confirm', 'PULL', **selected)
            frozen = dict(stance, shopFrozen=True)
            mark('freeze', shopPhase=0, shopSneak=True, **selected, **frozen)
            use()
            expect(shopSneak=True, shopPhase=5, shopTicks=50, reachTicks=0, **selected, **frozen)
        finally:
            process('xdotool', 'keyup', 'Shift_L')
        expect(shopSneak=False, shopPhase=5, shopTicks=50, **selected, **frozen)

        output = dict(tip, rolls=[kept, dict(source, qualityScale=.8)], actions=1)
        done = dict(reachDone=True, reachTicks=50, shopChoice=16, shopTicks=0, shopHandCount=0,
                    shopTargetCount=1, shopDonorCount=0, cinderTarget=output, cinderDonor={})
        camera = dict(base, reachStance=view == 'operator', shopHudHidden=not show_roll, shopTps=rate)
        if not show_roll:
            key('F1')
        try:
            expect(shopHudHidden=not show_roll, shopFrozen=True, shopTicks=50)
            mark(model + '-' + view, shopFrozen=True, shopPhase=5, shopTicks=50,
                 reachTicks=0, **selected, **camera)
            time.sleep(.55)
            if support:
                capture(name + '-rest', 0)
            with record_clip(qa, name, fps=24):
                start = time.monotonic()
                offset = wave.stat().st_size
                time.sleep(.52)
                release = time.monotonic()
                mark('run', shopFrozen=False, shopPhase=5, **selected, **camera)
                # Allow for the 150 ms polling interval. The PNG sidecar samples after capture.
                moments = [('grip', 7), ('lens', 20)] if view in ('grip', 'angle') else [
                        ('lens', 20), ('seat', 32)]
                # Leave enough time to capture the PNGs while the recipe runs.
                # The normal-speed front already has the lens and landing marks.
                if support and view != 'front':
                    moments = ([('grip', 6), ('draw', 10), ('emptied', 15)] if view in ('donor', 'cup')
                               else [('lower', 28), ('seat', 31), ('release', 36), ('home', 42)])
                for label, tick in moments:
                    threshold = tick - (1 if rate == 20 else 0)
                    state = wait_for(lambda s: s.get('reachTicks', 0) >= threshold, name + ' ' + label)
                    assert state['shopPhase'] == 5 and not state['reachError'], state
                    assert all(state[k] == v for k, v in camera.items()), state
                    shot = name + '-' + label
                    seconds = time.monotonic() - start
                    capture(shot, 0)
                    stills[label] = dict(capture=shot, targetTick=tick, seconds=round(seconds, 3),
                                         reachTicks=state['reachTicks'], remaining=state['shopTicks'])
                expect(shopPhase=0, shopFrozen=False, **done, **camera)
                settled = time.monotonic()
                time.sleep(.85)
            media = finish_clip(qa / 'captures' / (name + '.mp4'), wave, offset, 50 * 20 / rate)
            assert any(s['codec_type'] == 'audio' for s in media['streams']), media
            clips[name] = media
            mark('back', shopPhase=0, **done, **dict(stance, shopHudHidden=not show_roll))
        finally:
            if not show_roll:
                key('F1')
        sight('collect', 'FRAME', **done)
        use()
        end = expect(reachCollected=True, reachTicks=50, shopPhase=0, shopHandCount=1,
                     shopTargetCount=0, shopDonorCount=0, cinderHand=output, **stance)
        if view == 'front':
            capture(name + '-returned', .45)
            if speed_run:
                receipt = json.loads((qa / 'captures' / (name + '-returned.json')).read_text())
                assert receipt['reachCollected'] and receipt['cinderHand'] == output, receipt
        if hover:
            tooltip(name + '-result', 1, output)
        takes.append(dict(clip=name, model=model, view=view, facing='SOUTH', hits=hits, choice=choice,
                          before=tip, donor=bridge, returned=end['cinderHand'], xp=end['shopXP'],
                          ticks=end['reachTicks'], tps=rate, releaseSeconds=round(release - start, 3),
                          completionSeconds=round(settled - start, 3), stills=stills))

    key('Escape')
    expect(screen='InGame', windowWidth=1280, windowHeight=720)
    chat('difficulty peaceful')
    chat('time set noon')
    chat('experience add @s 25 points')
    process('xdotool', 'keydown', 'F3', 'key', 'd', 'keyup', 'F3')
    result = dict(scope='cinder_native', route='grafting-cycle', takes=takes, clips=clips)
    if utility:
        result.update(recipient=utility, seatHandle=os.environ.get('GRAFTING_SEAT_HANDLE') == '1',
                      crosswise=os.environ.get('GRAFTING_CROSSWISE') == '1')
    for model in ('rail', 'arm'):
        views = ('front', 'angle', 'grip', 'seat', 'standing')
        if model == 'arm':
            views += ('side',)
        if support:
            views = ('donor', 'recipient', 'cup', 'stop') if model == 'arm' else ()
            if utility and model == 'arm':
                views += ('front',)
        elif show_roll:
            views = ('operator', 'front') if model == 'arm' else ()
        for view in views:
            if not show_roll and (speed_run or hover) and (model, view) != ('arm', 'front'):
                continue
            take(model, view)
            print(takes[-1]['clip'], 'passed', flush=True)
            # drive.py writes its own result on failure. Preserve every completed take.
            (qa / 'grafting-cycle-checkpoint.json').write_text(json.dumps(result, indent=2))
    (qa / 'result.json').write_text(json.dumps({'pass': True, **result}, indent=2))
    print('GRAFTING_CYCLE_PASS', flush=True)
