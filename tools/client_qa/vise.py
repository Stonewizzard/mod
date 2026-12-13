"""Two player-operated transfers in one physical Strength Vise."""
import json
import time


def run(qa, process, native_chat_command, command, expect, capture, wait_for, window):
    def key(value):
        process('xdotool', 'key', str(value))

    def hold(number, kind):
        key(number)
        expect(viseHeld=kind)

    def use():
        # The client applies a short use cooldown even when nothing in the hand changes.
        time.sleep(.29)
        process('xdotool', 'click', '3')

    def crouch_use():
        process('xdotool', 'keydown', 'Shift_L')
        try:
            expect(viseSneak=True, viseHit=True)
            use()
        finally:
            process('xdotool', 'keyup', 'Shift_L')
        expect(viseSneak=False)

    def seat(number, kind, side):
        hold(number, kind)
        command('vise_' + side)
        expect(viseAim=side)
        use()
        expect(viseHeld='empty', viseTarget='target',
               viseDonor='donor' if side == 'cup' else 'empty')

    def inspect(label):
        command('vise_near')
        expect(viseView='near')
        key('F1')
        try:
            capture('vise-' + label)
        finally:
            key('F1')

    def collar():
        command('vise_collar')
        expect(viseView='collar', viseAim='collar', viseSneak=False)

    def pour(view, result, wear):
        hold(4, 'hammer')
        if wear == 1:
            capture('vise-cost', delay=.45)
            use()
            capture('vise-no-confirmation', delay=.5)
            expect(viseWear=0, viseTarget='target', viseDonor='donor', viseSelection=0, viseTick=-1)
        key('F1')
        try:
            crouch_use()
            expect(viseWear=wear)
            command('vise_' + view)
            expect(viseView=view)
            # Use the actual synchronized start tick. The monitor polls at about 3-tick intervals.
            snapshots = []
            for tick, stage in ((8, 'start'), (16, 'flow'), (27, 'finish')):
                state = wait_for(
                    lambda s: s.get('viseTick', -1) >= tick
                    or (s.get('viseTick') == -1 and s.get('viseTarget') == result),
                    'server-driven pour ' + stage)
                if state['viseTick'] < 0:
                    break
                if stage == 'start' and state['viseTick'] >= 13:
                    continue
                name = 'vise-' + view + '-' + stage
                capture(name, delay=0)
                snapshots.append((name, state['viseTick']))
            assert any(8 <= tick <= 35 for _, tick in snapshots), snapshots
            print('VISE_NATIVE_FRAMES', snapshots, flush=True)
            expect(viseTarget=result, viseDonor='empty', viseWear=wear, viseTick=-1)
            capture('vise-' + view + '-result')
        finally:
            key('F1')
        return snapshots

    key('Escape')
    expect(screen='InGame')
    native_chat_command('time set noon')
    time.sleep(3)
    command('vise_fixture')
    hold(1, 'vise')
    expect(viseFloor=True, viseTips=2, viseBridges=2)
    use()
    expect(viseNorth=True, viseTarget='empty', viseDonor='empty', viseWear=0)
    inspect('initial')

    frames = []
    for run, (view, result) in enumerate((('near', 'speed'), ('far', 'fortune'))):
        seat(2 + run*4, 'target', 'target')
        if run == 0:
            inspect('clamped')
        seat(3 + run*4, 'donor', 'cup')
        expect(viseTips=1, viseBridges=1-run, viseSelection=-1)
        if run == 0:
            inspect('loaded')
        collar()
        use()
        expect(viseSelection=0)
        if run == 1:
            use()
            expect(viseSelection=1)
        capture('vise-preview-' + result, delay=.38)
        if run == 0:
            hold(5, 'field')
            use()
            capture('vise-wrong-hammer', delay=.45)
            expect(viseFieldWear=0, viseWear=0, viseTarget='target', viseDonor='donor',
                   viseSelection=0, viseTick=-1)
        if run == 1:
            # Confirm the destruction warning remains legible at minimum GUI width.
            process('xdotool', 'windowsize', window, '960', '720')
            expect(windowWidth=960, guiWidth=320, viseSelection=1)
            capture('vise-preview-small', delay=.25)
            process('xdotool', 'windowsize', window, '1280', '720')
            expect(windowWidth=1280, guiWidth=427)
        frames.extend(pour(view, result, run + 1))

        # A completed target must be returned exactly once by a real sneak-use.
        collar()
        hold(expect(viseTarget=result)['viseKey_empty'], 'empty')
        crouch_use()
        state = expect(viseTarget='empty', viseDonor='empty', viseTips=2,
                       viseBridges=1-run, viseWear=run+1)
        hold(state['viseKey_' + result], result)
        capture('vise-collected-' + result, delay=1.1)

    state = expect(viseTips=2, viseBridges=0, viseWear=2, viseFieldWear=0)
    assert 'viseKey_speed' in state and 'viseKey_fortune' in state, state
    print('VISE_NATIVE_PASS: rejected field hammer, two selected pours, two preserved tips',
          flush=True)
    (qa / 'result.json').write_text(json.dumps({
        'pass': True, 'scope': 'strength-vise', 'hammerWear': 2,
        'tips': 2, 'donorsConsumed': 2, 'captureStartTicks': frames,
    }, indent=2))
