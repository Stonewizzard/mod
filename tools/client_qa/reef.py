"""Native Survival placement and brush. Camera positions are supplied by a disposable fixture."""
import json
import time


def run(qa, process, native_chat_command, command, expect, capture):
    def key(k):
        process('xdotool', 'key', str(k))

    def use():
        time.sleep(.45)
        process('xdotool', 'click', '3')

    def view(action, filename):
        command('sizes_' + action)
        key('F1')
        capture('reef-' + filename, .72)
        key('F1')

    key('Escape')
    expect(screen='InGame')
    native_chat_command('time set noon')
    process('xdotool', 'keydown', 'F3', 'key', 'd', 'keyup', 'F3')
    command('sizes_reef')
    expect(sampleHeld=True)
    capture('reef-held', 5)
    widths = []
    for n, name in enumerate(('small', 'big', 'massive'), 1):
        key(n)
        command('sizes_' + name)
        expect(sampleHeld=True, sampleFloor=True)
        use()
        placed = expect(sampleHeld=False, sampleSpan=n, sampleWidth=n * 16, sampleCleared=0,
                        sampleFinds=2 if n == 3 else 1)
        widths.append(placed['sampleWidth'])
        for angle in ('eye', 'side', 'back', 'crown'):
            view(angle, name + '-' + angle)
    view('gallery', 'all-sizes')
    key(5)
    command('sizes_fan')
    hit = expect(sampleRole=2, sampleFan=1, sampleFace='NORTH', sampleReady=True)
    assert hit['samplePreview'] > 0, hit
    capture('reef-massive-brush')
    use()
    cleared = expect(sampleCleared=hit['samplePreview'], sampleCondition=100)
    key(9)
    view('eye', 'massive-open')
    (qa / 'result.json').write_text(json.dumps({
        'scope': 'reef', 'pass': True, 'widths': widths, 'aim': hit['sampleHit'],
        'preview': hit['samplePreview'], 'removed': cleared['sampleCleared'],
        'score': cleared['sampleCondition']}, indent=2))
