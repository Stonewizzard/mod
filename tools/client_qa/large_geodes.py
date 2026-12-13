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
        expect(sampleHeld=False, sampleSpan=n, sampleCleared=0,
               sampleGeology=('BASALT', 'ORBIT', 'FROSTBOUND')[n - 1])
    command('sizes_gallery')
    key('F1')
    capture('specimen-sizes', .8)
    key('F1')
    key(4)
    command('sizes_face')
    expect(sampleRole=1, sampleRemote=True, sampleSpan=3, sampleMaterial='ROCK')
    capture('specimen-massive-aim', .55)
    use()
    time.sleep(.6)
    result = expect(sampleSpan=3, sampleCondition=100)
    assert result['sampleCleared'] == 210, result
    key(9)
    key('F1')
    capture('specimen-massive-cut', .6)
    key('F1')
    (qa/'result.json').write_text(json.dumps({
        'pass': True, 'scope': 'workshop_geode_review', 'removed': result['sampleCleared']}))
