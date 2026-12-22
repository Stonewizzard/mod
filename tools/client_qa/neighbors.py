"""Exercise adjacent Survival repairs from one Willow deposit, including a funded repeat."""
import json
import os
import time

from workshops import finish_clip, record_clip, SPINDLE_TICKS


def repeat_draws(qa):
    # Read the actual submit branches. Only the drill, only its second active pass.
    frames = []
    for line in (qa / 'client.log').read_text(errors='replace').splitlines():
        if 'NEIGHBOR_REPEAT ' in line:
            tick, cover, y, target, silk, bare = line.split('NEIGHBOR_REPEAT ')[1].split()
            assert float(cover) == 1 and (target, silk, bare) == ('true', 'true', 'false'), line
            frames.append((float(tick), float(y)))
    # The hammer close-up temporarily puts the drill outside the camera.
    assert any(t < 10 and y == 18.75 for t, y in frames), frames[:5]
    assert any(22 <= t <= 65 and y > 23 for t, y in frames), frames[:5]
    assert any(t >= 160 and y == 18.75 for t, y in frames), frames[-5:]
    return dict(frames=len(frames), first=frames[0], last=frames[-1], peakY=max(y for t, y in frames),
                cover=1, silkDraws=len(frames), bareDraws=0)


def run(qa, process, chat, command, expect, capture, wait_for):
    funded = os.environ.get('BANK_FUNDED') == '1'
    steady = funded and os.environ.get('BANK_STEADY') == '1'
    hammer_wear = 4 if funded else 12
    checkpoints = []

    def key(k):
        process('xdotool', 'key', str(k))

    def mark(where, **fields):
        command('shop_bank_trip', mark=where)
        return expect(tripScene=where, tripReady=True, tripXP=27, tripSurvival=True, **fields)

    def aim(where, hand, hud=True):
        return mark(where, tripAim=where, tripHand=hand, tripHud=hud)

    def click(button='3'):
        time.sleep(.4)
        process('xdotool', 'click', button)

    def check(name, bank, drill, hammer, *, loose=0, pulse=0, repeat=False, rate=20, **view):
        # Each pair names the expected wear and location. A positive integer
        # is a frozen repair clock. Live clocks can move between the two reads.
        common = dict(tripReady=True, tripRate=rate, tripXP=27, tripLinked=True,
                      tripBank=bank, tripLoose=loose, tripPulse=pulse, tripShells=0)
        server = dict(survival=True)
        if funded and drill[0] == 0:
            server['originalSealAlive'] = False
        for tool, (wear, location) in [('drill', drill), ('hammer', hammer)]:
            sealed = location == 'sealed'
            running = location == 'running' or isinstance(location, int)
            common['tripShells'] += int(sealed)
            common[tool + 'Shells'] = int(sealed)
            # A second pass carries the binding but has no attackable entity.
            common[tool + 'Sealed'] = sealed or (repeat and tool == 'drill')
            common[tool + 'Phase'] = 2 if running else 0
            if location != 'running':
                common[tool + 'Ticks'] = location if running else 0
            common[tool + 'Target'] = int(running or sealed or location == 'bed')
            common[tool + 'Inventory'] = int(location == 'inventory')
            common[tool + 'Drops'] = int(location == 'drop')
            server[tool + 'Owner'] = True
            server[tool + 'Exact'] = True
            server[tool + 'Wear'] = wear
        client = expect(**common, **view)
        checkpoint = 'check-' + name
        proof = mark(checkpoint, **view)['tripProof']
        for k, v in dict(common, **server, checkpoint=checkpoint).items():
            assert proof.get(k) == v, (name, k, v, proof)
        if funded:
            for tool in ('drill', 'hammer'):
                if common[tool + 'Shells']:
                    assert proof[tool + 'ShellId'] == client[tool + 'ShellId'], (name, proof)
        checkpoints.append(proof)
        return proof

    def recover(tool, suffix, dropped, returned, *, active=False):
        aim('shell' + suffix, 'empty', hud=not active)
        click('1')
        released = check('released-' + tool, 0, *dropped, repeat=active)
        capture('neighbors-released-' + tool, .2)
        process('xdotool', 'keydown', 'w')
        try:
            expect(**{tool + 'Inventory': 1, tool + 'Drops': 0})
        finally:
            process('xdotool', 'keyup', 'w')
        collected = check('collected-' + tool, 0, *returned, repeat=active)
        assert released['south'] > collected['south'], (released, collected)
        return collected

    def hold_control():
        # Straight on to the button, with the knot and both hands inside the same view.
        mark('wide-control', tripFrozen=True, tripHand='rod', tripAim='button')
        key('F1')
        expect(tripHud=False, tripAim='button', drillTicks=SPINDLE_TICKS)
        time.sleep(.6)

    def busy_click():
        # No camera changes, tick steps or scripted calls into the workshop during the pull.
        event = wait_for(lambda s: s.get('tripAim') == 'button' and 0 < s.get('drillTicks', 0) <= 159,
                         'right control during the first sweep', timeout=40)
        process('xdotool', 'click', '3')
        wait_for(lambda s: s.get('tripSwings', 0) > event['tripSwings'], 'native drill retry')

    def early_pull(wave):
        mark('slow', tripRate=5, tripFrozen=True)
        hold_control()
        with record_clip(qa, 'neighbors-pull', fps=24):
            offset = wave.stat().st_size if wave.is_file() else 0
            time.sleep(.5)
            mark('resume', tripFrozen=False, tripHud=False)
            busy_click()
            check('pull-retry', 3, (7, 'running'), (4, 'bed'), rate=5, tripHud=False)
            wait_for(lambda s: 0 < s.get('drillTicks', 0) <= 148, 'second sweep')
            mark('close-pull', tripHud=False, tripRate=5)
            capture('neighbors-close-pull', .8)
            wait_for(lambda s: 0 < s.get('drillTicks', 0) <= 130, 'third sweep')
        mark('normal', tripRate=20)
        key('F1')
        return finish_clip(qa / 'captures' / 'neighbors-pull.mp4', wave, offset, 180)

    def funded_repeat():
        # Keep the first binding intact while starting the four-wear hammer next door.
        wave = qa / 'bank_trip.wav'
        if steady:
            pull = early_pull(wave)
        else:
            mark('drill-view', tripFrozen=True)
            mark('resume', tripFrozen=False)
        initial = check('initial-seal', 3, (7, 'sealed'), (4, 'bed'))
        old = initial['drillShellId']
        aim('button-hammer', 'rod')
        mark('hold', tripFrozen=True, tripAim='button-hammer')
        click()
        hammer = check('paid-hammer', 2, (7, 'sealed'), (0, SPINDLE_TICKS), tripFrozen=True)
        # The bank can still pay for the drill. A busy hammer must leave those two XP alone.
        before = expect(tripAim='button-hammer')['tripSwings']
        click()
        wait_for(lambda s: s.get('tripSwings', 0) > before, 'native hammer retry')
        retry = check('hammer-retry', 2, (7, 'sealed'), (0, SPINDLE_TICKS), tripFrozen=True)
        assert old == hammer['drillShellId'] == retry['drillShellId'] and retry['originalSealAlive'], retry

        lead = mark('advance', tripFrozen=True)['tripLead']
        assert lead in (112, 113), lead
        remaining = SPINDLE_TICKS - lead
        expect(hammerTicks=remaining)
        aim('button', 'rod')
        capture('neighbors-funded-control', .35)
        click()
        paid = check('paid-repeat', 0, (0, SPINDLE_TICKS), (0, remaining), repeat=True, tripFrozen=True)
        assert paid['time'] - hammer['time'] == lead, (paid, hammer)
        if steady:
            hold_control()
        else:
            key(4)
            mark('view', tripHand='empty', tripFrozen=True)
            key('F1')
            expect(tripHud=False, drillTicks=SPINDLE_TICKS, hammerTicks=remaining)
            time.sleep(.6)

        name = 'neighbors-steady' if steady else 'neighbors-funded'
        with record_clip(qa, name, fps=24):
            offset = wave.stat().st_size if wave.is_file() else 0
            time.sleep(.5)
            mark('resume', tripFrozen=False, tripHud=False)
            if steady:
                busy_click()
            wait_for(lambda s: 0 < s.get('drillTicks', 0) <= 146, 'lift wrapped drill', timeout=60)
            moving = check('repeat-lift', 0, (0, 'running'), (0, 'running'), repeat=True, tripHud=False)
            assert 0 < moving['hammerTicks'] == moving['drillTicks'] - lead, moving
            capture('neighbors-funded-lift', 0)
            sealed = check('hammer-seal', 0, (0, 'running'), (0, 'sealed'), repeat=True, tripHud=False)
            assert 0 < sealed['drillTicks'] <= lead, sealed
            steps = [moving, sealed]
            if not steady:
                steps.append(recover('hammer', '-hammer', ((0, 'running'), (0, 'drop')),
                                     ((0, 'running'), (0, 'inventory')), active=True))
                mark('drill-view', tripHud=False, drillPhase=2, tripFrozen=False)
                capture('neighbors-funded-return', .25)
            for step in steps:
                assert step['time'] - paid['time'] + step['drillTicks'] == SPINDLE_TICKS, step
            final = check('new-seal', 0, (0, 'sealed'), (0, 'sealed' if steady else 'inventory'), tripHud=False)
            if steady:
                assert final['hammerShellId'] == sealed['hammerShellId'], final
            assert len({old, sealed['hammerShellId'], final['drillShellId']}) == 3, (initial, sealed, final)
            capture('neighbors-funded-landing', .55)
            time.sleep(.45)
        clip = finish_clip(qa / 'captures' / (name + '.mp4'), wave, offset, SPINDLE_TICKS)
        key('F1')
        if steady:
            key(4)
            recover('hammer', '-hammer', ((0, 'sealed'), (0, 'drop')), ((0, 'sealed'), (0, 'inventory')))
        recover('drill', '', ((0, 'drop'), (0, 'inventory')), ((0, 'inventory'), (0, 'inventory')))
        mark('view', tripHud=True)
        capture('neighbors-funded-recovered', .6)
        if steady:
            from neighbors_steady import read_study
            report(name, lead, clip, pull=pull, draws=read_study(qa))
        else:
            report(name, lead, clip, draws=repeat_draws(qa))

    def report(name, lead, clip, *, pull=None, **extra):
        result = {'pass': True, 'scope': 'bank_trip', 'route': name, 'lead': lead,
                  'checkpoints': checkpoints, 'clips': {name: clip}, **extra}
        if pull is not None:
            result['clips']['neighbors-pull'] = pull
        (qa / 'result.json').write_text(json.dumps(result, indent=2))
        print('BANK_NEIGHBORS_NATIVE_PASS', result, flush=True)

    key('Escape')
    expect(screen='InGame', windowWidth=1280, windowHeight=720)
    chat('difficulty peaceful')
    chat('time set noon')
    process('xdotool', 'keydown', 'F3', 'key', 'd', 'keyup', 'F3')
    mark('setup', drillInventory=1, hammerInventory=1, tripBank=0, tripLinked=False)
    key(1)
    aim('bank', 'rod')
    click()
    carried = (23, 'inventory'), (hammer_wear, 'inventory')
    check('linked', 0, *carried)
    aim('lantern', 'rod')
    mark('orb', tripFrozen=True, tripAim='lantern', tripLoose=7)
    check('loose', 0, *carried, loose=7)
    click()
    check('banked', 7, *carried, pulse=24)
    mark('resume', tripFrozen=False)
    expect(tripPulse=0)
    capture('neighbors-banked', .3)

    key(2)
    aim('bed', 'drill')
    click()
    check('loaded-drill', 7, (23, 'bed'), (hammer_wear, 'inventory'))
    key(3)
    aim('bed-hammer', 'hammer')
    click()
    check('loaded-both', 7, (23, 'bed'), (hammer_wear, 'bed'))
    key(1)
    aim('button', 'rod')
    mark('hold', tripFrozen=True, tripAim='button')
    click()
    first = check('paid-drill', 3, (7, SPINDLE_TICKS), (hammer_wear, 'bed'), tripFrozen=True)
    if funded:
        return funded_repeat()
    lead = mark('advance', tripFrozen=True)['tripLead']
    assert lead in (36, 37), lead
    remaining = SPINDLE_TICKS - lead
    expect(drillTicks=remaining)
    aim('button-hammer', 'rod')
    click()
    both = check('paid-hammer', 0, (7, remaining), (0, SPINDLE_TICKS), tripFrozen=True)
    assert both['time'] - first['time'] == lead, (first, both)
    key(4)
    mark('view', tripHand='empty', tripFrozen=True)
    key('F1')
    expect(tripHud=False, drillTicks=remaining, hammerTicks=SPINDLE_TICKS)
    time.sleep(.6)

    wave = qa / 'bank_trip.wav'
    with record_clip(qa, 'neighbors', fps=24):
        # The payment chimes precede this shot. Keep any live mix, including a quiet yard.
        offset = wave.stat().st_size if wave.is_file() else 0
        time.sleep(.5)
        mark('resume', tripFrozen=False, tripHud=False)
        wait_for(lambda s: 0 < s.get('hammerTicks', 0) <= 110, 'simultaneous wrapping', timeout=60)
        moving = check('winding', 0, (7, 'running'), (0, 'running'), tripHud=False, tripFrozen=False)
        assert 0 < moving['drillTicks'] == moving['hammerTicks'] - lead, moving
        capture('neighbors-winding', 0)
        wait_for(lambda s: s.get('tripShells') == 1, 'first cocoon', timeout=60)
        one = check('first-seal', 0, (7, 'sealed'), (0, 'running'), tripHud=False, tripFrozen=False)
        assert 0 < one['hammerTicks'] <= lead, one
        assert one['time'] - both['time'] + one['hammerTicks'] == SPINDLE_TICKS, one
        capture('neighbors-first-seal', 0)
        check('two-seals', 0, (7, 'sealed'), (0, 'sealed'), tripHud=False, tripFrozen=False)
        capture('neighbors-two-seals', .6)
        time.sleep(.45)
    clip = finish_clip(qa / 'captures' / 'neighbors.mp4', wave, offset, SPINDLE_TICKS)
    key('F1')
    key(1)
    # The drill could accept a second pass for 2 XP. The linked bank is empty.
    before = aim('button', 'rod')['tripSwings']
    click()
    wait_for(lambda s: s.get('tripSwings', 0) > before, 'native repeat attempt')
    capture('neighbors-empty-bank', .45)
    check('denied', 0, (7, 'sealed'), (0, 'sealed'), tripAim='button')

    key(4)
    recover('hammer', '-hammer', ((7, 'sealed'), (0, 'drop')), ((7, 'sealed'), (0, 'inventory')))
    recover('drill', '', ((7, 'drop'), (0, 'inventory')), ((7, 'inventory'), (0, 'inventory')))
    mark('view', tripHud=True)
    capture('neighbors-recovered', .6)
    report('neighbors', lead, clip)
