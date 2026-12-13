"""Record a real walk and a private Thread Spool trail with and without an anvil."""
import json
import subprocess
import time

from mill import Workshop


def visible_stitches(qa):
    """Count newly turquoise pixels in native, stationary, HUD-free fork captures."""
    def pixels(name):
        image = qa / 'captures' / (name + '.png')
        return subprocess.check_output(['convert', str(image), '-resize', '480x', '-depth', '8', 'rgb:-'])

    before = pixels('thread-fork-before')
    counts = []
    for name in ('thread-fork', 'thread-stitches'):
        shown = pixels(name)
        assert len(shown) == len(before), 'Capture dimensions changed'
        counts.append(sum(1 for i in range(0, len(shown), 3)
                          if shown[i+1] > max(48, shown[i]+22, before[i+1]+14)
                          and shown[i+2] > shown[i]+10))
    if max(counts) < 10:
        raise AssertionError(f'No visible turquoise stitches in Minimal particles: {counts}')
    return counts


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
    expect(runeWallet=6, linkedXP=0, otherXP=0, threadBound=False, threadParticles="MINIMAL")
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
    w.key('F1')
    capture('thread-fork-before')
    w.key('F1')
    paid = trail(6)
    capture('thread-unwind', .08)
    w.key('F1')
    capture('thread-fork', .95)
    capture('thread-stitches', .65)
    w.key('F1')
    expect(threadOverlay=True)
    counts = visible_stitches(qa)
    w.use()
    expect(linkedXP=0, runeWallet=6)
    wait_for(lambda s: s.get('threadRemaining') == 0, '20 second trail expiry', timeout=40)
    capture('thread-expired', 1.6)
    expect(threadOverlay=False)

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
        'particles': 'MINIMAL', 'newTurquoisePixelsAt480px': counts,
        'overlayObserved': True, 'expiryObserved': True, 'secondClientObserved': False,
    }, indent=2))
    print('THREAD_SPOOL_NATIVE_PASS', flush=True)
