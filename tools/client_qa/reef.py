"""Native Survival placement and brush. Camera positions are supplied by a disposable fixture."""
import json
import time


def run(qa, process, native_chat_command, command, expect, capture, shell='reef'):
    moon = shell == 'moonstone'

    def key(k):
        process('xdotool', 'key', str(k))

    def use():
        time.sleep(.45)
        process('xdotool', 'click', '3')

    def view(action, filename):
        command('sizes_' + action)
        key('F1')
        capture(shell + '-' + filename, 1.25)
        key('F1')

    key('Escape')
    expect(screen='InGame')
    native_chat_command('time set noon')
    process('xdotool', 'keydown', 'F3', 'key', 'd', 'keyup', 'F3')
    command('sizes_' + shell)
    expect(sampleHeld=True)
    capture(shell + '-held', 8)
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
    key(7 if moon else 5)
    command('sizes_fan')
    hit = expect(sampleRole=3 if moon else 2, sampleFace='NORTH', sampleReady=True)
    assert hit['samplePulse'] if moon else hit['sampleFan'] == 1, hit
    assert hit['samplePreview'] > 0, hit
    capture('moonstone-massive-star' if moon else 'reef-massive-brush')
    use()
    cleared = expect(sampleCleared=hit['samplePreview'], sampleCondition=100)
    extra = []
    if moon:
        count = cleared['sampleCleared']
        for stage in ('star-2', 'star-3', 'orbit'):
            command('sizes_moon_contact')
            tap = expect(sampleSlot=7, sampleRole=3, samplePulse=True, sampleFace='UP',
                         sampleReady=True, sampleCondition=100, sampleCleared=count)
            assert tap['samplePreview'] > 0 and not tap['hammerRisk'], tap
            capture('moonstone-' + stage)
            use()
            count += tap['samplePreview']
            result = expect(sampleCleared=count, sampleCondition=100)
            extra.append(dict(stage=stage, cell=tap['sampleHit'],
                              preview=tap['samplePreview'], total=result['sampleCleared']))
    key(9)
    view('eye', 'massive-open')
    (qa / 'result.json').write_text(json.dumps({
        'scope': shell, 'pass': True, 'widths': widths, 'aim': hit['sampleHit'],
        'preview': hit['samplePreview'], 'removed': cleared['sampleCleared'],
        'score': cleared['sampleCondition'], 'follow_up_strikes': extra}, indent=2))


def recover(qa, process, native_chat_command, command, expect, capture, wait_for, in_game=False, shell='reef'):
    """Automated choice of ray. Every stroke and reward goes through real mouse input."""
    prefix = 'recover-' if shell == 'reef' else shell + '-recover-'

    def key(number):
        process('xdotool', 'key', str(number))

    def use():
        process('xdotool', 'click', '3')

    def clean(label):
        key('F1')
        capture(prefix + label, 1.2)
        key('F1')

    steps = []
    receipts = []
    lenses = []
    if not in_game:
        key('Escape')
        expect(screen='InGame')
        native_chat_command('time set noon')
        process('xdotool', 'keydown', 'F3', 'key', 'd', 'keyup', 'F3')
    command('sizes_moon_recover' if shell == 'moonstone' else 'sizes_recover')
    key(1)
    command('sizes_massive')
    expect(sampleHeld=True, sampleFloor=True, reefSelected=1)
    time.sleep(.5)
    use()
    study = expect(sampleWidth=48, sampleCleared=0, sampleFinds=2, sampleHeld=False)
    seeds = [study['reefSeed0'], study['reefSeed1']]
    assert seeds[0] != seeds[1], study
    command('sizes_eye')
    clean('intact')
    count = turn = 0
    for index in range(2):
        for _ in range(300):
            command('sizes_next' + str(index))
            turn += 1
            pick = wait_for(lambda s: s.get('reefTurn') == turn and 'sampleSlot' in s,
                            'camera aligned to proposed live cell and face')
            slot = pick['sampleSlot']
            if pick['reefSelected'] != slot:
                key(slot)
            aimed = expect(reefTurn=turn, reefSelected=slot, sampleSlot=slot, sampleReady=True)
            if slot == 8:
                visible = aimed['sampleGrains']
                assert 1 <= visible <= 12 and aimed['sampleMaterial'] == 'BRONZE', aimed
                use()
                capture(prefix + 'lens-' + str(index), .7)
                expect(sampleCleared=count, sampleGrains=visible)
                lenses.append(dict(index=index, visible=visible, side=aimed['sampleFace']))
                continue
            if slot in (3, 9):
                assert aimed['reefReady' + str(index)] and aimed['sampleMaterial'] == 'BRONZE', aimed
                clean('exposed-' + str(index))
                capture(prefix + 'lift-' + str(index))
                use()
                receipt = expect(reefReceipt=index, reefRecoveredSeed=seeds[index], reefGeode=shell,
                                 reefQuality=96 if index == 0 else 100)
                capture(prefix + 'held-' + str(index), 1.2)
                receipts.append(dict(index=index, seed=receipt['reefRecoveredSeed'],
                                     quality=receipt['reefQuality']))
                break
            removed = aimed['samplePreview']
            assert removed > 0 and aimed['sampleCleared'] == count, aimed
            damage = slot == 7 and aimed['sampleMaterial'] == 'DUST'
            if damage:
                capture(prefix + 'red-hammer')
            if turn == 1:
                capture(prefix + ('first-star' if shell == 'moonstone' else 'first-brush'))
            use()
            count += removed
            result = expect(sampleCleared=count, reefScore1=100)
            if damage:
                assert result['reefScore0'] == 96, result
                capture(prefix + 'damaged')
            steps.append(dict(index=index, slot=slot, cell=aimed['sampleHit'],
                              side=aimed['sampleFace'], preview=removed, total=count,
                              scores=[result['reefScore0'], result['reefScore1']]))
            (qa / 'recovery-steps.json').write_text(json.dumps(steps, indent=2))
        else:
            raise AssertionError('Reached the 300-stroke limit on find ' + str(index))
        if index == 0:
            expect(reefLive=True, reefClaim0=True, reefClaim1=False, reefReady1=False)
            key(3)
            command('sizes_rest')
            expect(reefSelected=3, sampleMaterial='ROCK')
            time.sleep(.6)
            process('xdotool', 'keydown', 'Shift_L')
            try:
                expect(sampleSneak=True, sampleMaterial='ROCK')
                time.sleep(.35)
                use()
                expect(reefLive=False, sampleHeld=True)
            finally:
                process('xdotool', 'keyup', 'Shift_L')
            command('sizes_massive')
            expect(sampleFloor=True, sampleHeld=True, sampleSneak=False)
            capture(prefix + 'packed')
            use()
            expect(sampleWidth=48, sampleHeld=False, sampleCleared=count, reefClaim0=True,
                   reefClaim1=False, reefSeed0=seeds[0], reefSeed1=seeds[1],
                   reefScore0=96, reefScore1=100)
            command('sizes_eye')
            clean('replaced')
    expect(reefLive=False, reefReceipt=1)
    (qa / 'result.json').write_text(json.dumps({
        'scope': shell + '-recovery', 'pass': True, 'assisted_camera': True,
        'strokes': len(steps), 'cells': count, 'finds': receipts,
        'packed_and_replaced': True, 'lens_checks': lenses}, indent=2))
