"""Place three carried samples and drill a remote section using only native input."""
import json
import time


def run(qa, process, native_chat_command, command, expect, capture):
    def key(k):
        process('xdotool', 'key', str(k))

    def use():
        time.sleep(.34)
        process('xdotool', 'click', '3')

    key('Escape')
    expect(screen='InGame')
    native_chat_command('time set noon')
    process('xdotool', 'keydown', 'F3', 'key', 'd', 'keyup', 'F3')
    command('sizes_setup')
    expect(sampleHeld=True)
    for n, name in enumerate(('small', 'big', 'massive'), 1):
        key(n)
        command('sizes_' + name)
        expect(sampleHeld=True, sampleFloor=True)
        use()
        expect(sampleHeld=False, sampleSpan=n, sampleCleared=0, sampleHeight=16+n)
    command('sizes_gallery')
    key('F1')
    capture('specimen-sizes', .8)
    key('F1')
    def detail(name):
        key(9)
        command('sizes_detail')
        key('F1')
        capture('specimen-' + name, .65)
        key('F1')

    detail('layered-frost')
    cuts = 0
    for i in range(4):
        key(4)
        command('sizes_face')
        s = expect(sampleRole=1, sampleRemote=True, sampleSpan=3, sampleReady=True, sampleMaterial='ROCK')
        assert s['sampleVent'] > 0, s
        if i == 0:
            capture('specimen-layered-aim', .4)
        cuts += s['sampleVent']
        use()
        expect(sampleCleared=cuts, sampleCondition=100)
        if i == 0:
            detail('layered-cut')
    detail('layered-whispering')
    (qa/'result.json').write_text(json.dumps({
        'pass': True, 'scope': 'layered_sizes', 'removed': cuts, 'condition': 100}))
