"""One lapis, six actual barrel marks and nine paid-or-refused stylus requests."""
import json
import time

from mill import Workshop


def run(qa, process, native_chat_command, command, expect, capture, wait_for):
    w = Workshop(process, command, expect, capture, wait_for)

    def view(name, aim=None):
        command('dispatch_' + name)
        if aim:
            expect(dispatchAim=aim, screen='InGame')
        time.sleep(.3)

    def clean(name):
        w.key('F1')
        try:
            capture('dispatch-' + name)
        finally:
            w.key('F1')

    reads = []

    def audit(delivered):
        command('dispatch_audit')
        state = expect(dispatchRead=len(reads)+1, dispatchSent=delivered, dispatchLeft=9-delivered,
                       dispatchBank=8-delivered, dispatchOther=0, linkedXP=8-delivered, otherXP=0,
                       dispatchMarks=6, dispatchBound=True, runeWallet=25, runeLapis=1)
        reads.append([state['dispatchSent'], state['dispatchLeft'], state['dispatchBank']])

    w.key('Escape')
    expect(screen='InGame')
    native_chat_command('time set noon')
    w.view('fixture')
    expect(rodChoice='none', linkedXP=0, otherXP=0, runeLapis=2, millBound=False)
    w.fund()
    view('fixture', 'north')
    expect(dispatchMarks=0, dispatchCovered=False, runeWallet=25)
    clean('bare')
    w.hold(4, 'other')
    expect(dispatchStylus=True)
    w.use()
    expect(dispatchMarks=1, dispatchBound=False)
    capture('dispatch-etched')
    clean('arrow')
    w.hold(1, 'rod')
    expect(rodChoice='first', dispatchAim='north')
    w.use()
    expect(dispatchBound=True, linkedXP=8)
    capture('dispatch-linked')
    clean('bound')

    w.hold(4, 'other')
    expect(dispatchStylus=True)
    for count, side in enumerate(('east', 'west', 'up', 'down', 'south'), 2):
        view(side, side)
        w.use()
        expect(dispatchMarks=count, dispatchBound=True, linkedXP=8)
    for angle in ('front', 'back'):
        view(angle)
        clean('six-' + angle)

    # Sneak-place the ordinary receiver against the arrow, just as in Survival.
    view('place', 'north')
    w.hold(5, 'other')
    expect(dispatchFloor=True, dispatchBarrel=True, dispatchCovered=False)
    process('xdotool', 'keydown', 'Shift_L')
    try:
        expect(dispatchSneak=True, dispatchAim='north')
        w.use()
        expect(dispatchCovered=True, runeHeld='empty')
    finally:
        process('xdotool', 'keyup', 'Shift_L')
    expect(dispatchSneak=False)
    audit(0)
    view('pair')
    clean('covered')

    w.hold(4, 'other')
    view('rim', 'rim')
    expect(dispatchStylus=True, dispatchAim='rim')
    clean('rim')
    for sent in range(1, 9):
        expect(dispatchAim='rim', dispatchStylus=True)
        w.use()
        expect(linkedXP=8-sent)
        audit(sent)
        if sent in (1, 8):
            capture('dispatch-paid-' + str(sent), .2)
    # A ninth shard and a well-funded personal wallet remain. Neither may be used.
    expect(dispatchAim='rim', dispatchStylus=True)
    w.use()
    capture('dispatch-empty-bank', .45)
    audit(8)
    w.hold(9, 'empty')
    view('receiver', 'receiver')
    w.use()
    expect(dispatchCount=8)
    capture('dispatch-received')
    w.key('Escape')
    expect(screen='InGame', dispatchMarks=6, linkedXP=0, otherXP=0, runeWallet=25)
    (qa / 'result.json').write_text(json.dumps({
        'scope': 'dispatch', 'pass': True, 'etched': 6, 'paidLapis': 1, 'credited': 8,
        'sent': 8, 'ninthRefused': True, 'walletPreserved': 25,
        'columns': ['delivered', 'sourceRemaining', 'bankXP'], 'serverAudits': reads,
    }, indent=2))
    print('DISPATCH_NATIVE_PASS', reads, flush=True)
