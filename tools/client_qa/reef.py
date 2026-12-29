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
                        sampleFinds=2 if n == 3 else 1, sampleDeposit='ORBIT' if moon else 'BASALT')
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
    tall = shell == 'stormglass'
    size = 'sizes_small' if tall else 'sizes_massive'
    prefix = 'recover-' if shell == 'reef' else shell + '-recover-'

    def key(number):
        process('xdotool', 'key', str(number))

    def use():
        process('xdotool', 'click', '3')

    def clean(label):
        key('F1')
        capture(prefix + label, 1.2)
        key('F1')

    def pack():
        key(3)
        command('sizes_rest')
        expect(reefSelected=3, sampleMaterial='ROCK')
        time.sleep(.6)
        process('xdotool', 'keydown', 'Shift_L')
        try:
            ready = expect(sampleSneak=True, sampleMaterial='ROCK')
            if tall:
                assert ready['sampleRemote'], ready
                capture(prefix + 'upper-root')
            time.sleep(.35)
            use()
            expect(reefLive=False, sampleHeld=True)
        finally:
            process('xdotool', 'keyup', 'Shift_L')
        command(size)
        expect(sampleFloor=True, sampleHeld=True, sampleSneak=False)
        capture(prefix + 'packed')
        use()
        if tall:
            expect(sampleWidth=16, sampleHeight=32, sampleHigh=2, sampleHeld=False,
                   sampleCleared=count, reefClaim0=False, reefSeed0=seeds[0], reefScore0=100)
        else:
            expect(sampleWidth=48, sampleHeld=False, sampleCleared=count, reefClaim0=True,
                   reefClaim1=False, reefSeed0=seeds[0], reefSeed1=seeds[1],
                   reefScore0=96, reefScore1=100)
        command('sizes_eye')
        clean('replaced')

    steps = []
    receipts = []
    lenses = []
    if not in_game:
        key('Escape')
        expect(screen='InGame')
        native_chat_command('time set noon')
        process('xdotool', 'keydown', 'F3', 'key', 'd', 'keyup', 'F3')
    command('sizes_stormglass' if tall else 'sizes_moon_recover' if shell == 'moonstone' else 'sizes_recover')
    key(1)
    command(size)
    expect(sampleHeld=True, sampleFloor=True, reefSelected=1)
    time.sleep(.5)
    use()
    study = expect(sampleWidth=16 if tall else 48, sampleCleared=0, sampleFinds=1 if tall else 2,
                   sampleHeight=32 if tall else 48, sampleHigh=2 if tall else 3, sampleHeld=False)
    seeds = [study['reefSeed' + str(n)] for n in range(study['sampleFinds'])]
    assert len(set(seeds)) == len(seeds)
    if tall:
        for angle in ('eye', 'side', 'back', 'crown'):
            command('sizes_' + angle)
            clean(angle)
    command('sizes_eye')
    clean('intact')
    count = turn = 0
    for index in range(len(seeds)):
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
                                 reefQuality=96 if not tall and index == 0 else 100)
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
                if tall:
                    assert slot == 7 and aimed['sampleRemote'] and aimed['samplePulse'], aimed
                capture(prefix + ('lightning' if tall else 'first-star' if shell == 'moonstone' else 'first-brush'))
            use()
            count += removed
            result = expect(sampleCleared=count, **({'reefScore0': 100} if tall else {'reefScore1': 100}))
            if damage:
                assert result['reefScore0'] == 96, result
                capture(prefix + 'damaged')
            steps.append(dict(index=index, slot=slot, cell=aimed['sampleHit'],
                              side=aimed['sampleFace'], preview=removed, total=count,
                              scores=[result['reefScore' + str(n)] for n in range(len(seeds))]))
            (qa / 'recovery-steps.json').write_text(json.dumps(steps, indent=2))
            if tall and turn == 1:
                pack()
        else:
            raise AssertionError('Reached the 300-stroke limit on find ' + str(index))
        if not tall and index == 0:
            expect(reefLive=True, reefClaim0=True, reefClaim1=False, reefReady1=False)
            pack()
    expect(reefLive=False, reefReceipt=len(seeds) - 1)
    (qa / 'result.json').write_text(json.dumps({
        'scope': shell + '-recovery', 'pass': True, 'assisted_camera': True,
        'strokes': len(steps), 'cells': count, 'finds': receipts,
        'packed_and_replaced': True, 'lens_checks': lenses}, indent=2))


def pick(qa, process, native_chat_command, command, expect, capture, wait_for):
    """Place and cut in Survival. Pick a satellite in Creative and place the fresh template."""
    process('xdotool', 'key', 'Escape')
    expect(screen='InGame')
    native_chat_command('time set noon')
    rows = []
    for shell, setup in (('stormglass', 'stormglass'), ('reef', 'recover'), ('moonstone', 'moon_recover')):
        tall = shell == 'stormglass'
        command('sizes_' + setup)
        process('xdotool', 'key', '1')
        command('sizes_small' if tall else 'sizes_massive')
        expect(geodeCreative=False, sampleHeld=True, sampleFloor=True, geodeTemplate=True)
        process('xdotool', 'click', '3')
        span = 1 if tall else 3
        height = 32 if tall else 48
        first = expect(sampleHeld=False, sampleCleared=0, sampleSpan=span, sampleHeight=height)
        command('sizes_next0')
        shot = wait_for(lambda s: s.get('reefTurn') == 1 and 'sampleSlot' in s, 'first contact')
        process('xdotool', 'key', str(shot['sampleSlot']))
        aimed = expect(reefTurn=1, reefSelected=shot['sampleSlot'], sampleReady=True)
        count = aimed['samplePreview']
        assert count > 0
        process('xdotool', 'click', '3')
        expect(sampleCleared=count)
        command('sizes_rest')
        process('xdotool', 'key', '1')
        expect(reefSelected=1, sampleRemote=True, sampleHeld=False, rimGround=True)
        native_chat_command('gamemode creative')
        expect(geodeCreative=True, sampleRemote=True, sampleHeld=False, sampleCleared=count)
        process('xdotool', 'click', '2')
        picked = expect(sampleRemote=True, sampleHeld=True, geodeTemplate=True, sampleCleared=count)
        assert picked['reefSeed0'] == first['reefSeed0']
        capture('pick-' + shell, .6)
        command('sizes_big' if tall else 'sizes_small')
        expect(sampleFloor=True, geodeTemplate=True, reefLive=False)
        process('xdotool', 'click', '3')
        placed = expect(sampleCleared=0, sampleSpan=span, sampleHeight=height, reefScore0=100)
        assert placed['reefSeed0'] != first['reefSeed0']
        rows.append(dict(form=shell, before=first['reefSeed0'], after=placed['reefSeed0'], cuts=count))
        command('sizes_eye')
        capture('pick-new-' + shell)
    (qa / 'result.json').write_text(json.dumps({'scope': 'geode-pick', 'pass': True, 'rows': rows}, indent=2))


def grounded(qa, process, native_chat_command, command, expect, capture, wait_for, in_game=False):
    """Place, open from the floor, jump once and finish from the low rim. Only aim is assisted."""
    def feet(s):
        assert s['rimGround'] and not s['rimFlight'], s
        return [s['rimX'], s['rimY'], s['rimZ']]

    def use():
        process('xdotool', 'click', '3')

    def hop():
        command('sizes_jump')
        wait_for(lambda s: s.get('rimGround') and abs((s.get('rimYaw', 180) + 180) % 360 - 180) < .1, 'face low rim')
        capture('rim-jump', .4)
        try:
            process('xdotool', 'keydown', 'w', 'keydown', 'space')
            time.sleep(.38)
        finally:
            process('xdotool', 'keyup', 'space', 'keyup', 'w')
        wait_for(lambda s: s.get('rimGround') and s.get('rimY', 0) > .5, 'stand on rim')
        time.sleep(.85)
        landed = expect(rimFlight=False, rimGround=True)
        assert .5 < landed['rimY'] <= 1.25 and landed['rimZ'] > start[2], landed
        capture('rim-landed')
        return feet(expect(rimGround=True, rimFlight=False))

    if not in_game:
        process('xdotool', 'key', 'Escape')
        expect(screen='InGame')
        native_chat_command('time set noon')
        process('xdotool', 'keydown', 'F3', 'key', 'd', 'keyup', 'F3')
    command('sizes_grounded')
    process('xdotool', 'key', '1')
    floor = expect(sampleHeld=True, sampleFloor=True, rimGround=True, rimFlight=False)
    start = stance = feet(floor)
    assert start == [23.5 / 16, 0, -.875], start
    capture('rim-floor', 4)
    use()
    expect(sampleWidth=48, sampleCleared=0, sampleHeld=False, sampleFinds=2)
    count = 0
    steps = []
    for turn in range(1, 19):
        if turn == 11:
            stance = hop()
        command('sizes_contact')
        pick = wait_for(lambda s: s.get('reefTurn') == turn and 'sampleSlot' in s, 'turn in place')
        slot = pick['sampleSlot']
        if pick['reefSelected'] != slot:
            process('xdotool', 'key', str(slot))
        aimed = expect(reefTurn=turn, reefSelected=slot, sampleSlot=slot, sampleReady=True,
                       rimFlight=False, rimGround=True, sampleFace='NORTH' if turn <= 10 else 'UP')
        distance = aimed['rimDistance']
        assert 0 < distance <= 4.5 and feet(aimed) == stance, aimed
        removed = aimed['samplePreview']
        assert removed > 0 and aimed['sampleCleared'] == count, aimed
        if turn in (1, 7, 11, 12, 17):
            capture('rim-contact-' + str(turn))
        use()
        count += removed
        expect(sampleCleared=count, reefScore0=100, reefScore1=100)
        steps.append(dict(tool_slot=slot, cell=aimed['sampleHit'], side=aimed['sampleFace'],
                          distance=distance, preview=removed, total=count, feet=stance))
        if turn == 10:
            capture('rim-before-jump', .4)
    assert [d['tool_slot'] for d in steps[:10]] == [5] * 6 + [7] * 4
    assert sorted(d['tool_slot'] for d in steps[10:]) == [6] * 4 + [7] * 4
    capture('rim-open')
    assert feet(expect(rimFlight=False, rimGround=True)) == stance
    (qa / 'result.json').write_text(json.dumps({
        'scope': 'reef-grounded', 'pass': True, 'assisted_aim': True, 'flight': False,
        'floor': start, 'landing': stance, 'steps': steps}, indent=2))
