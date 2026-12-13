"""Drive a normal Survival player in the supplied two-anvil workshop."""
import json
import time


class Workshop:
    def __init__(self, process, command, expect, capture, wait_for):
        self.process = process
        self.command = command
        self.expect = expect
        self.capture = capture
        self.wait = wait_for

    def key(self, key):
        self.process('xdotool', 'key', str(key))

    def use(self):
        time.sleep(.27)
        self.process('xdotool', 'click', '3')

    def view(self, name):
        self.command('mill_' + name)
        time.sleep(.32)

    def hold(self, number, kind):
        self.key(number)
        self.expect(runeHeld=kind)

    def choose(self, second=False):
        self.hold(1, 'rod')
        self.view('second' if second else 'bank')
        dest = 'second' if second else 'first'
        self.expect(runeAim=dest)
        self.use()
        self.expect(rodChoice=dest)

    def bind(self):
        self.choose()
        self.view('face')
        self.expect(runeAim='mill')
        self.use()
        self.expect(millBound=True)

    def load(self, count):
        self.view('face')
        self.expect(runeAim='mill')
        self.hold(2, 'lapis')
        self.use()
        self.expect(millLoaded=True, runeLapis=count)

    def start(self):
        self.hold(9, 'empty')
        self.expect(runeAim='mill')
        self.use()
        self.expect(millActive=True)

    def fund(self):
        self.bind()
        self.load(1)
        self.start()
        self.expect(millActive=False, millLoaded=False, linkedXP=8, otherXP=0)


def run(qa, process, native_chat_command, command, expect, capture, wait_for):
    w = Workshop(process, command, expect, capture, wait_for)
    w.key('Escape')
    expect(screen='InGame')
    native_chat_command('time set noon')
    w.view('fixture')
    expect(rodChoice='none', linkedXP=0, otherXP=0, runeLapis=2, millBound=False)
    w.key('F1')
    capture('mill-bay')
    w.key('F1')
    w.choose(second=True)
    capture('mill-second')
    w.choose()
    capture('mill-bank')
    w.view('face')
    expect(runeAim='mill')
    w.use()
    expect(millBound=True)
    capture('mill-link')
    w.load(1)
    capture('mill-offer')
    w.start()
    w.key('F1')
    w.view('near')
    wait_for(lambda s: 16 <= s.get('millTicks', -1) < 47, 'jaw approach')
    capture('mill-approach', .01)
    wait_for(lambda s: 36 <= s.get('millTicks', -1) <= 50, 'contact')
    capture('mill-contact', .01)
    expect(linkedXP=8, otherXP=0, millLoaded=False)
    capture('mill-release', .01)
    expect(millActive=False)
    w.key('F1')
    w.view('bank')
    w.hold(1, 'rod')
    expect(runeAim='first')
    w.use()
    capture('mill-paid')
    command('mill_filled')
    expect(linkedXP=250)
    w.load(0)
    w.hold(9, 'empty')
    w.use()
    capture('mill-full')
    expect(linkedXP=250, otherXP=0, millLoaded=True, millActive=False, runeWallet=0)
    (qa / 'result.json').write_text(json.dumps({
        'scope': 'mill', 'pass': True, 'paidLapis': 1, 'credited': 8, 'otherBank': 0,
        'fullBankRetainedLapis': True, 'manualFixtureFill': 242}, indent=2))
    print('MILL_NATIVE_PASS', flush=True)
