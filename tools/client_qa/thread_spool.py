"""Record a real walk and a private Thread Spool trail with and without an anvil."""
import json
import time

from mill import Workshop


def run(qa, process, native_chat_command, command, expect, capture, wait_for):
    w = Workshop(process, command, expect, capture, wait_for)

    def view(name):
        command('thread_' + name)
        time.sleep(.38)

    def shift_use():
        process('xdotool', 'keydown', 'Shift_L')
        try:
            w.use()
            time.sleep(.25)
        finally:
            process('xdotool', 'keyup', 'Shift_L')
        time.sleep(.25)

    def swap_to_offhand():
        w.key('5')
        expect(threadMain=True)
        w.key('f')
        expect(threadOff=True, threadMain=False)
        w.hold(1, 'rod')

    def walk():
        w.key('5')
        expect(threadOff=True, runeHeld='empty')
        w.key('f')
        expect(threadMain=True, threadOff=False)
        view('start')
        expect(threadX=-5, threadZ=-9, threadGround=True)
        for key, x, z in [('w', -5, -5), ('a', -1, -5), ('w', -1, -2), ('d', -5, -2)]:
            process('xdotool', 'keydown', key)
            try:
                expect(threadX=x, threadZ=z)
                time.sleep(.32)  # Come to rest against the wall before the next turn.
            finally:
                process('xdotool', 'keyup', key)
            time.sleep(.22)
        view('face')
        expect(threadSteps=15, threadTurns=3, threadGround=True)

    def trail(wallet):
        w.use()
        expect(runeWallet=wallet, linkedXP=0, otherXP=0)
        return wait_for(lambda s: s.get('threadRemaining', 0) > 0
                        and s.get('threadStitches', 0) > 0, 'private stitches delivered')

    w.key('Escape')
    expect(screen='InGame')
    native_chat_command('time set noon')
    view('fixture')
    expect(runeWallet=6, linkedXP=0, otherXP=0, threadBound=False)
    swap_to_offhand()
    view('bank')
    expect(runeAim='first')
    w.use()
    expect(rodChoice='first')
    view('air')
    w.use()
    expect(threadBound=True)
    capture('thread-link', .25)
    walk()
    shift_use()
    capture('thread-price', .15)
    w.use()
    capture('thread-empty-bank', .35)
    expect(threadRemaining=0, threadStitches=0, linkedXP=0, runeWallet=6)
    view('fund')
    expect(linkedXP=2)
    capture('thread-fork-before')
    paid = trail(6)
    capture('thread-unwind', .08)
    w.key('F1')
    capture('thread-fork', .95)
    capture('thread-stitches', .65)
    w.key('F1')
    w.use()
    expect(linkedXP=0, runeWallet=6)
    wait_for(lambda s: s.get('threadRemaining') == 0, '20 second trail expiry', timeout=40)
    capture('thread-expired', 1.6)

    # Clear the rod in air, then use it again with the same spool in the offhand.
    view('air')
    w.hold(1, 'rod')
    shift_use()
    expect(rodChoice='none')
    swap_to_offhand()
    w.use()
    expect(threadBound=False)
    capture('thread-unlink', .25)
    walk()
    carried = trail(4)
    capture('thread-carried')
    (qa / 'result.json').write_text(json.dumps({
        'scope': 'thread_spool', 'pass': True, 'steps': 15, 'turns': 3,
        'paidBank': 2, 'paidCarried': 2, 'otherBank': 0, 'emptyBankRefused': True,
        'bankStitchesAtCheck': paid['threadStitches'],
        'carriedStitchesAtCheck': carried['threadStitches'],
        'expiryObserved': True, 'secondClientObserved': False,
    }, indent=2))
    print('THREAD_SPOOL_NATIVE_PASS', flush=True)
