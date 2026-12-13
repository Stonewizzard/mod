"""Native Survival refitting trial. Only the camera, inventory and empty anvil are fixtures."""
import json
import time


def run(qa, process, native_chat_command, command, expect, capture):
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
        expect(fitWear=count, fitBank=9-count, fitWork=work)

    def collect(refitted):
        empty = expect(fitOutput='pickaxe', fitInputs=0)['fitEmptyKey']
        hold(empty, 'empty')
        aim('center')
        use()
        seen = expect(fitTools=1, fitOutput='empty', fitInputs=0)
        key = seen['fitToolKey']
        hold(key, 'pickaxe')
        expect(fitFieldTip=True, fitTableTip=refitted, fitFlags='01011' if refitted else '01111')
        command('fitting_hand')
        capture('fitting-tool-' + ('after' if refitted else 'before'), delay=1.3)
        return key

    process('xdotool', 'key', 'Escape')
    expect(screen='InGame')
    native_chat_command('time set noon')
    command('fitting_fixture')
    expect(fitIron=True, fitTier=0, fitExpanded=True, fitInputs=0, fitWear=0, fitBank=9)
    hold(1, 'left')
    capture('fitting-field-tip', delay=1.1)
    hold(3, 'forged2')
    capture('fitting-forged-tip', delay=1.1)

    lay(1, 'left', 'west_inner', 1)
    lay(2, 'forged1', 'center', 2)
    lay(3, 'forged2', 'east_inner', 3)
    lay(4, 'forged3', 'south_inner', 4)
    lay(5, 'forged4', 'south_outer', 5)
    aim('center')
    capture('fitting-layout-preview', delay=.35)
    process('xdotool', 'key', 'F1')
    capture('fitting-plate')
    process('xdotool', 'key', 'F1')
    hold(6, 'hammer')
    for n in range(1, 5):
        strike(n, n if n < 4 else 0)
    expect(fitOutput='pickaxe', fitInputs=0, fitReturns=0)
    capture('fitting-finished')
    tool = collect(False)

    # Replacing the sole ancient head must consume nothing. Remove only the rejected fitting.
    lay(tool, 'pickaxe', 'center', 1)
    lay(7, 'forged0', 'north_inner', 2)
    expect(fitCenter='pickaxe', fitIncoming='forged0')
    hold(6, 'hammer')
    time.sleep(.55)
    use()
    capture('fitting-rejected', delay=.55)
    expect(fitInputs=2, fitIncoming='forged0', fitCenter='pickaxe',
           fitWork=0, fitWear=4, fitBank=5, fitOutput='empty', fitReturns=0)
    hold(9, 'empty')
    use()
    expect(fitInputs=1, fitCenter='pickaxe', fitIncoming='empty', fitLeftReturned=1)

    lay(8, 'right', 'north_inner', 2)
    expect(fitCenter='pickaxe', fitIncoming='right')
    capture('fitting-swap-preview', delay=.45)
    hold(6, 'hammer')
    strike(5, 1)
    expect(fitInputs=2, fitReturns=0)
    strike(6, 0)
    seen = expect(fitOutput='pickaxe', fitInputs=0, fitReturns=1, fitTools=0)
    returned = seen['fitReturnKey']
    hold(returned, 'forged2')
    capture('fitting-returned-tip', delay=1)
    tool = collect(True)
    expect(fitTools=1, fitReturns=1, fitBank=3, fitWear=6, fitLeftReturned=1)
    hold(returned, 'forged2')
    process('xdotool', 'key', 'f')
    expect(fitOffhand='forged2')
    hold(tool, 'pickaxe')
    capture('fitting-tool-and-return', delay=1.3)
    print('FITTING_NATIVE_PASS: four assembly and two refit strikes, rejected last tip, '
          'one returned part and both origins present', flush=True)
    (qa / 'result.json').write_text(json.dumps({
        'pass': True, 'scope': 'pickaxe-fitting', 'xpPaid': 6, 'hammerWear': 6,
        'returns': 1, 'fieldTipPreserved': True, 'tableTipInstalled': True,
    }, indent=2))
