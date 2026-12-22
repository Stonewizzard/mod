"""Run two overlapping Survival repairs from one Willow deposit, then collect in reverse."""
import json
import time

from workshops import finish_clip, record_clip, SPINDLE_TICKS


def run(qa, process, chat, command, expect, capture, wait_for):
    checkpoints = []

    def key(k):
        process('xdotool', 'key', str(k))

    def mark(where, **fields):
        command('shop_bank_trip', mark=where)
        return expect(tripScene=where, tripReady=True, tripXP=27, tripSurvival=True, **fields)

    def aim(where, hand):
        return mark(where, tripAim=where, tripHand=hand, tripHud=True)

    def click(button='3'):
        time.sleep(.4)
        process('xdotool', 'click', button)

    def check(name, bank, drill, hammer, *, loose=0, pulse=0, **view):
        # Each pair names the expected wear and location. A positive integer
        # is a frozen repair clock. Live clocks can move between the two reads.
        common = dict(tripReady=True, tripRate=20, tripXP=27, tripLinked=True,
                      tripBank=bank, tripLoose=loose, tripPulse=pulse, tripShells=0)
        server = dict(survival=True)
        for tool, (wear, location) in [('drill', drill), ('hammer', hammer)]:
            sealed = location == 'sealed'
            running = location == 'running' or isinstance(location, int)
            common['tripShells'] += int(sealed)
            common[tool + 'Shells'] = int(sealed)
            common[tool + 'Sealed'] = sealed
            common[tool + 'Phase'] = 2 if running else 0
            if location != 'running':
                common[tool + 'Ticks'] = location if running else 0
            common[tool + 'Target'] = int(running or sealed or location == 'bed')
            common[tool + 'Inventory'] = int(location == 'inventory')
            common[tool + 'Drops'] = int(location == 'drop')
            server[tool + 'Owner'] = True
            server[tool + 'Exact'] = True
            server[tool + 'Wear'] = wear
        expect(**common, **view)
        checkpoint = 'check-' + name
        proof = mark(checkpoint, **view)['tripProof']
        for k, v in dict(common, **server, checkpoint=checkpoint).items():
            assert proof.get(k) == v, (name, k, v, proof)
        checkpoints.append(proof)
        return proof

    key('Escape')
    expect(screen='InGame', windowWidth=1280, windowHeight=720)
    chat('difficulty peaceful')
    chat('time set noon')
    process('xdotool', 'keydown', 'F3', 'key', 'd', 'keyup', 'F3')
    mark('setup', drillInventory=1, hammerInventory=1, tripBank=0, tripLinked=False)
    key(1)
    aim('bank', 'rod')
    click()
    carried = (23, 'inventory'), (12, 'inventory')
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
    check('loaded-drill', 7, (23, 'bed'), (12, 'inventory'))
    key(3)
    aim('bed-hammer', 'hammer')
    click()
    check('loaded-both', 7, (23, 'bed'), (12, 'bed'))
    key(1)
    aim('button', 'rod')
    mark('hold', tripFrozen=True, tripAim='button')
    click()
    first = check('paid-drill', 3, (7, SPINDLE_TICKS), (12, 'bed'), tripFrozen=True)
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

    def recover(tool, suffix, dropped, returned):
        aim('shell' + suffix, 'empty')
        click('1')
        released = check('released-' + tool, 0, *dropped)
        capture('neighbors-released-' + tool, .2)
        process('xdotool', 'keydown', 'w')
        try:
            expect(**{tool + 'Inventory': 1, tool + 'Drops': 0})
        finally:
            process('xdotool', 'keyup', 'w')
        collected = check('collected-' + tool, 0, *returned)
        assert released['south'] > collected['south'], (released, collected)

    key(4)
    recover('hammer', '-hammer', ((7, 'sealed'), (0, 'drop')), ((7, 'sealed'), (0, 'inventory')))
    recover('drill', '', ((7, 'drop'), (0, 'inventory')), ((7, 'inventory'), (0, 'inventory')))
    mark('view', tripHud=True)
    capture('neighbors-recovered', .6)
    result = {'pass': True, 'scope': 'bank_trip', 'route': 'neighbors', 'lead': lead,
              'checkpoints': checkpoints, 'clips': {'neighbors': clip}}
    (qa / 'result.json').write_text(json.dumps(result, indent=2))
    print('BANK_NEIGHBORS_NATIVE_PASS', result, flush=True)
