"""One Survival player, one linked bank, one marked drill. All actions use the native window."""
import json
import os
import time

from workshops import finish_clip, record_clip, SPINDLE_TICKS


def run(qa, process, chat, command, expect, capture, wait_for):
    checkpoints = []

    def key(k):
        process('xdotool', 'key', str(k))

    def mark(where, **fields):
        command('shop_bank_trip', mark=where)
        return expect(tripScene=where, tripReady=True, tripXP=27, **fields)

    def click(button='3'):
        time.sleep(.4)
        process('xdotool', 'click', button)

    def reject(name, **fields):
        before = expect(**fields)['tripSwings']
        click()
        wait_for(lambda s: s.get('tripSwings', 0) > before, name + ' native hand swing')
        capture(name + '-hud', .45)
        expect(**fields)

    def check(name, bank, wear, location='target', loose=0, pulse=0, ticks=0, sealed=False):
        # Require independent agreement between the native client and a fresh server snapshot.
        fields = dict(tripBank=bank, tripLoose=loose, tripPulse=pulse, tripLinked=True,
                      tripTicks=ticks, tripPhase=2 if ticks else 0, tripSealed=sealed,
                      tripShells=int(sealed and not ticks), tripTarget=int(location == 'target'),
                      tripDrops=int(location == 'drop'), tripInventory=int(location == 'inventory'))
        expect(**fields)
        checkpoint = 'check-' + name
        proof = mark(checkpoint, **fields)['tripProof']
        expected = dict(fields, checkpoint=checkpoint, tripReady=True, tripXP=27, wear=wear, exact=True)
        assert proof == expected, (name, proof, expected)
        checkpoints.append(proof)

    key('Escape')
    expect(screen='InGame', windowWidth=1280, windowHeight=720)
    chat('difficulty peaceful')
    chat('time set noon')
    process('xdotool', 'keydown', 'F3', 'key', 'd', 'keyup', 'F3')
    mark('setup', tripInventory=1, tripBank=0, tripLinked=False)
    key(1)
    mark('bank', tripAim='bank', tripHand='rod')
    click()
    check('linked', 0, 23, 'inventory')
    capture('bank-trip-linked', .5)
    key(2)
    mark('bed', tripAim='bed', tripHand='drill')
    click()
    check('loaded', 0, 23)
    key(1)
    mark('button', tripAim='button', tripHand='rod')
    reject('bank-trip-empty', tripAim='button', tripBank=0, tripTicks=0)
    check('empty', 0, 23)

    mark('lantern', tripAim='lantern', tripHand='rod')
    mark('orb', tripFrozen=True, tripAim='lantern', tripLoose=7)
    check('loose', 0, 23, loose=7)
    capture('bank-trip-loose', .6)
    scope = os.environ.get('CLIENT_QA_SCOPE', 'bank_trip')
    wave = qa / (scope + '.wav')
    with record_clip(qa, 'bank-trip', fps=24):
        offset = wave.stat().st_size if wave.is_file() else 0
        expect(tripAim='lantern')
        click()
        check('banked', 7, 23, pulse=24)
        mark('resume', tripFrozen=False)
        expect(tripPulse=0, tripBank=7)
        capture('bank-trip-banked', .25)
        mark('button', tripAim='button', tripHand='rod')
        mark('hold', tripFrozen=True, tripAim='button')
        click()
        check('paid', 3, 7, ticks=SPINDLE_TICKS)
        # The remaining three XP could afford another pass. A retry while busy must cost zero.
        reject('bank-trip-busy', tripAim='button', tripBank=3, tripTicks=SPINDLE_TICKS)
        check('retry', 3, 7, ticks=SPINDLE_TICKS)
        key(3)
        mark('view', tripHand='empty', tripFrozen=True)
        time.sleep(.45)
        mark('resume', tripFrozen=False)
        wait_for(lambda s: s.get('tripPhase') == 2 and s.get('tripTicks', SPINDLE_TICKS) <= 90,
                 'Spindle winding', timeout=60)
        capture('bank-trip-winding', 0)
        wait_for(lambda s: s.get('tripShells') == 1, 'one sealed cocoon', timeout=60)
        check('wrapped', 3, 7, sealed=True)
        balance, damage = 3, 7
        if scope == 'bank_repeat':
            # A right-click on the finished shell explains the remaining wear without opening it.
            mark('shell', tripAim='shell', tripHand='empty')
            click()
            capture('bank-trip-hint', .4)
            check('inspected', 3, 7, sealed=True)
            key(1)
            mark('button', tripAim='button', tripHand='rod')
            mark('hold', tripFrozen=True, tripAim='button')
            click()
            balance, damage = 1, 0
            check('paid-again', balance, damage, ticks=SPINDLE_TICKS, sealed=True)
            key(3)
            mark('view', tripHand='empty', tripFrozen=True)
            mark('resume', tripFrozen=False)
            wait_for(lambda s: s.get('tripPhase') == 2 and s.get('tripTicks', SPINDLE_TICKS) <= 90,
                     'Repeat repair stays sealed in flight', timeout=60)
            expect(tripShells=0, tripSealed=True, tripBank=balance)
            capture('bank-trip-rewinding', 0)
            wait_for(lambda s: s.get('tripShells') == 1, 'one fresh cocoon', timeout=60)
            check('rewrapped', balance, damage, sealed=True)
            key(1)
            mark('button', tripAim='button', tripHand='rod')
            reject('bank-trip-full', tripAim='button', tripShells=1, tripBank=balance, tripTicks=0)
            check('full', balance, damage, sealed=True)
            key(3)
        mark('shell', tripAim='shell', tripHand='empty')
        capture('bank-trip-wrapped', .55)
        click('1')
        check('released', balance, damage, 'drop')
        capture('bank-trip-released', .2)
        process('xdotool', 'keydown', 'w')
        try:
            expect(tripInventory=1, tripDrops=0)
        finally:
            process('xdotool', 'keyup', 'w')
        check('collected', balance, damage, 'inventory')
        # A second empty-hand interaction must find no residual tool in the bed.
        mark('bed', tripAim='bed', tripHand='empty')
        reject('bank-trip-cleared', tripAim='bed', tripInventory=1, tripTarget=0, tripShells=0)
        check('cleared', balance, damage, 'inventory')
        key(2)
        expect(tripHand='drill')
        capture('bank-trip-collected', .7)
    clip = finish_clip(qa / 'captures' / 'bank-trip.mp4', wave, offset, SPINDLE_TICKS)
    result = {'pass': True, 'scope': scope, 'checkpoints': checkpoints, 'clips': {'bank-trip': clip}}
    (qa / 'result.json').write_text(json.dumps(result, indent=2))
    print('BANK_TRIP_NATIVE_PASS', result, flush=True)
