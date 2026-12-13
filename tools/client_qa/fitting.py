"""Native Survival refitting trial. Only the camera, inventory and empty anvil are fixtures."""
import json
import time


def run(qa, process, native_chat_command, command, expect, capture, recovered_strokes=None):
    capture_time = 0.0

    def shot(*args, **kwargs):
        nonlocal capture_time
        started = time.monotonic()
        capture(*args, **kwargs)
        capture_time += time.monotonic() - started

    def elapsed():
        # Automated route time includes camera, input, cooldowns and synchronization.
        return round(time.monotonic() - start - capture_time, 2)

    def hold(key, item):
        process('xdotool', 'key', str(key))
        return expect(fitHeld=item)

    def aim(slot):
        command('fitting_aim', slot=slot)
        expect(fitAim=slot)

    def use():
        process('xdotool', 'click', '3')

    def lay(key, item, slot, count):
        hold(key, item)
        aim(slot)
        use()
        expect(fitHeld='empty', fitInputs=count)

    def strike(count, work):
        time.sleep(.56)  # Eight-tick cooldown between real hammer strokes.
        use()
        expect(fitWear=count, fitBank=17-count, fitWork=work)

    def forge(part, slot):
        # Consume exactly one ingot of each type and collect the resulting fitting natively.
        for index, (key, item, mark) in enumerate(((9, 'iron', 'center'), (3, 'copper', slot)), 1):
            hold(key, item)
            expect(fitHeldCount=5-part)
            aim(mark)
            use()
            expect(fitHeldCount=4-part, fitInputs=index)
        if part == 4:
            shot('fitting-forge-preview', delay=.35)
        hold(6, 'hammer')
        strike(part*2-1, 1)
        strike(part*2, 0)
        seen = expect(fitOutput='forged' + str(part), fitInputs=0, fitIron=True)
        hold(seen['fitEmptyKey'], 'empty')
        aim('center')
        use()
        return expect(fitOutput='empty', fitInputs=0, fitPartCount=part)['fitPartKey' + str(part)]

    def collect(refitted):
        empty = expect(fitOutput='pickaxe', fitInputs=0)['fitEmptyKey']
        hold(empty, 'empty')
        aim('center')
        use()
        seen = expect(fitTools=1, fitOutput='empty', fitInputs=0)
        key = seen['fitToolKey']
        hold(key, 'pickaxe')
        expect(fitFieldTip=True, fitTableTip=refitted, fitIron=True,
               fitFlags='01011' if refitted else '01111')
        if recovered_strokes is not None:
            expect(fitFieldStrokes=recovered_strokes, fitFieldQuality=100)
        if refitted:
            expect(**earned)
        else:
            times['firstToolInHand'] = elapsed()
        command('fitting_hand')
        stage = 'after' if refitted else 'before'
        shot('fitting-tool-' + stage, delay=1.3)
        command('fitting_hand', slot='south_outer')
        time.sleep(.5)
        # First person → over the shoulder → front, keeping the hotbar visible.
        for _ in range(2):
            process('xdotool', 'key', 'F5')
            time.sleep(.4)
        try:
            shot('fitting-front-' + stage)
        finally:
            process('xdotool', 'key', 'F5')
            time.sleep(.4)
        return key

    if recovered_strokes is None:
        process('xdotool', 'key', 'Escape')
        expect(screen='InGame')
        native_chat_command('time set noon')
        command('fitting_fixture')
    else:
        expect(screen='InGame', tipHeld=True)
        command('fitting_fixture', slot='west_inner')
    expect(fitIron=True, fitTier=0, fitExpanded=True, fitInputs=0, fitWear=0, fitBank=17)
    start, capture_time = time.monotonic(), 0.0
    times = {}
    sockets = ('north_inner', 'east_inner', 'south_inner', 'south_outer')
    keys = [forge(part, slot) for part, slot in enumerate(sockets, 1)]
    assert len(set(keys)) == 4, keys
    times['fourFittings'] = elapsed()
    # Wait until initial commands and acquisition notices have cleared the HUD.
    command('fitting_hand')
    hold(1, 'left')
    shot('fitting-field-tip', delay=1.1)
    hold(keys[1], 'forged2')
    shot('fitting-forged-tip', delay=1.1)

    lay(1, 'left', 'west_inner', 1)
    lay(keys[0], 'forged1', 'center', 2)
    lay(keys[1], 'forged2', 'east_inner', 3)
    lay(keys[2], 'forged3', 'south_inner', 4)
    lay(keys[3], 'forged4', 'south_outer', 5)
    aim('center')
    shot('fitting-layout-preview', delay=.35)
    process('xdotool', 'key', 'F1')
    shot('fitting-plate')
    process('xdotool', 'key', 'F1')
    hold(6, 'hammer')
    for n in range(1, 5):
        strike(8+n, n if n < 4 else 0)
    expect(fitOutput='pickaxe', fitInputs=0, fitReturns=0)
    shot('fitting-finished', delay=1.45)
    tool = collect(False)
    print('FITTING_BENCH_SECONDS: native QA time excluding captures, including automation overhead',
          times, flush=True)

    command('fitting_hand', slot='north_outer')
    expect(fitStoneHit=True, fitHeld='pickaxe', fitToolXP=0, fitToolLevel=1)
    shot('fitting-stone-target')
    process('xdotool', 'mousedown', '1')
    try:
        mined = expect(fitStoneGone=True, fitEarned=True)
    finally:
        process('xdotool', 'mouseup', '1')
    earned = {k: mined[k] for k in ('fitToolXP', 'fitToolLevel', 'fitToolDamage')}
    shot('fitting-stone-mined')

    # Replacing the sole ancient head must consume nothing. Remove only the rejected fitting.
    lay(tool, 'pickaxe', 'center', 1)
    lay(7, 'forged0', 'north_inner', 2)
    expect(fitCenter='pickaxe', fitIncoming='forged0')
    hold(6, 'hammer')
    time.sleep(.55)
    use()
    shot('fitting-rejected', delay=.55)
    expect(fitInputs=2, fitIncoming='forged0', fitCenter='pickaxe',
           fitWork=0, fitWear=12, fitBank=5, fitOutput='empty', fitReturns=0)
    hold(expect(fitInputs=2)['fitEmptyKey'], 'empty')
    use()
    expect(fitInputs=1, fitCenter='pickaxe', fitIncoming='empty', fitLeftReturned=1)

    lay(8, 'right', 'north_inner', 2)
    expect(fitCenter='pickaxe', fitIncoming='right')
    shot('fitting-swap-preview', delay=.45)
    hold(6, 'hammer')
    strike(13, 1)
    expect(fitInputs=2, fitReturns=0)
    strike(14, 0)
    seen = expect(fitOutput='pickaxe', fitInputs=0, fitReturns=1, fitTools=0)
    returned = seen['fitReturnKey']
    hold(returned, 'forged2')
    shot('fitting-returned-tip', delay=1)
    tool = collect(True)
    expect(fitTools=1, fitReturns=1, fitBank=3, fitWear=14, fitLeftReturned=1)
    hold(returned, 'forged2')
    process('xdotool', 'key', 'f')
    expect(fitOffhand='forged2')
    hold(tool, 'pickaxe')
    shot('fitting-tool-and-return', delay=1.3)
    print('FITTING_NATIVE_PASS: eight forging, four assembly and two refit strikes, mined stone, '
          'one returned part and both origins present', flush=True)
    (qa / 'result.json').write_text(json.dumps({
        'pass': True, 'scope': 'pickaxe-fitting', 'xpPaid': 14, 'hammerWear': 14,
        'automatedBenchSecondsExcludingCaptures': times, 'earnedStatePreserved': earned,
        'forgingInputs': {'iron': 4, 'copper': 4}, 'offhandIronReference': 1,
        'returns': 1, 'fieldTipPreserved': True, 'tableTipInstalled': True,
    }, indent=2))
