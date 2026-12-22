"""One continuous Survival take. X11 drives movement, slots and clicks. QA steers the view."""
import json
import time

from workshops import finish_clip, record_clip, SPINDLE_TICKS


def run(qa, process, chat, command, expect, capture, wait_for):
    checkpoints = []

    def key(k):
        process('xdotool', 'key', str(k))

    def click(button='3'):
        process('xdotool', 'click', button)

    def mark(where):
        command('shop_bank_trip', mark=where)

    def read(name, bank, wear, location='inventory', *, hand, aim=None, loose=0, phase=0,
             sealed=False, **client):
        common = dict(tripReady=True, tripLinked=True, tripXP=27, tripBank=bank, tripLoose=loose,
                      tripPhase=phase, tripSealed=sealed, tripShells=int(sealed),
                      tripInventory=int(location == 'inventory'), tripTarget=int(location == 'bed'),
                      tripDrops=int(location == 'drop'))
        view = dict(screen='InGame', walkHud=True, walkRate=20, tripFrozen=False, walkSurvival=True,
                    tripHand=hand, **common, **client)
        if aim:
            view.update(tripAim=aim, walkInReach=True)
        server = dict(exact=True, wear=wear, turning=False, **common)

        def matches(state):
            proof = state.get('walkProof') or {}
            if 'error' in proof:
                raise AssertionError((name, proof))
            return (all(state.get(k) == v for k, v in view.items())
                    and all(proof.get(k) == v for k, v in server.items()))

        state = wait_for(matches, name, timeout=45)
        proof = state['walkProof']
        checkpoints.append(dict(checkpoint=name, **proof, hand=hand, x=state['walkX'], z=state['walkZ'],
                                aim=aim, reach=state.get('walkReach')))
        return proof

    def cross_aisle():
        # Leave room for input latency and coast. The next aim uses the actual resting position.
        process('xdotool', 'keydown', 'd')
        try:
            wait_for(lambda s: s.get('walkX', -7) >= -1, 'walk east to Spindle Hollow')
        finally:
            process('xdotool', 'keyup', 'd')
        for attempt in range(3):
            time.sleep(.25)
            x = expect(walkStill=True)['walkX']
            if abs(x) <= .75:
                return
            if attempt < 2:
                direction = 'a' if x > 0 else 'd'
                process('xdotool', 'keydown', direction, 'sleep', str(abs(x) / 4.3), 'keyup', direction)
        raise AssertionError(('Missed the center aisle', x))

    key('Escape')
    expect(screen='InGame', windowWidth=1280, windowHeight=720)
    chat('difficulty peaceful')
    chat('time set noon')
    process('xdotool', 'keydown', 'F3', 'key', 'd', 'keyup', 'F3')
    mark('setup-walk')
    expect(tripScene='setup-walk', tripReady=True, tripLinked=False, tripInventory=1, tripBank=0)
    key(1)
    mark('bank')
    expect(tripScene='bank', tripAim='bank', tripHand='rod')
    time.sleep(.4)
    click()
    expect(tripLinked=True, tripBank=0, tripXP=27)
    mark('lantern')
    expect(tripScene='lantern', tripAim='lantern')
    time.sleep(1.5)
    mark('walk-start')
    read('linked', 0, 23, hand='rod', aim='lantern', tripScene='walk-start')

    wave = qa / 'bank_trip.wav'
    with record_clip(qa, 'bank-walk', fps=24):
        offset = wave.stat().st_size
        time.sleep(.7)
        mark('walk-orb')
        read('loose', 0, 23, hand='rod', aim='lantern', loose=7)
        click()
        banked = read('banked', 7, 23, hand='rod', tripPulse=0)
        assert banked['willowTicks'] == 24, banked
        capture('bank-walk-banked', .25)
        key(2)
        cross_aisle()
        mark('walk-bed')
        arrived = read('arrived', 7, 23, hand='drill', aim='bed', tripScene='walk-bed')
        assert 6 <= arrived['east'] <= 8, arrived
        time.sleep(.3)
        click()
        read('loaded', 7, 23, 'bed', hand='empty')
        capture('bank-walk-seated', .5)
        key(1)
        mark('walk-button')
        read('control', 7, 23, 'bed', hand='rod', aim='button', tripScene='walk-button')
        capture('bank-walk-control', .3)
        click()
        key(2)
        read('paid', 3, 7, 'bed', hand='empty', phase=2, walkWatching=True)
        capture('bank-walk-winding', 2.6)
        wrapped = read('wrapped', 3, 7, 'bed', hand='empty', sealed=True, walkWatching=True)
        assert wrapped['repairTicks'] == SPINDLE_TICKS, wrapped
        mark('walk-shell')
        read('punch', 3, 7, 'bed', hand='empty', aim='shell', sealed=True, tripScene='walk-shell')
        capture('bank-walk-wrapped', .4)
        click('1')
        read('released', 3, 7, 'drop', hand='empty')
        capture('bank-walk-released', .35)
        process('xdotool', 'keydown', 'w')
        try:
            end = read('collected', 3, 7, hand='drill')
        finally:
            process('xdotool', 'keyup', 'w')
        assert end['collected'] and end['north'] > 0, end
        # The dropped drill draws the player very close to the legs. Step back
        # with the drill in hand, keeping native movement and the HUD on screen.
        process('xdotool', 'keydown', 's')
        try:
            wait_for(lambda s: s.get('walkZ', 0) >= 2.8, 'step back into the aisle')
        finally:
            process('xdotool', 'keyup', 's')
        expect(walkStill=True)
        mark('walk-result')
        final = read('result', 3, 7, hand='drill', tripScene='walk-result', walkWatching=True, walkStill=True)
        assert final['collected'] and end['north'] - final['north'] > 1.2, final
        capture('bank-walk-collected', .55)
        time.sleep(.95)
        mark('walk-finish')
    clip = finish_clip(qa / 'captures' / 'bank-walk.mp4', wave, offset, SPINDLE_TICKS + 24)
    assert clip['gain'] and any(s['codec_type'] == 'audio' for s in clip['streams']), clip
    result = {'pass': True, 'scope': 'bank_trip', 'route': 'bank-walk',
              'checkpoints': checkpoints, 'clips': {'bank-walk': clip}}
    (qa / 'result.json').write_text(json.dumps(result, indent=2))
    print('BANK_WALK_NATIVE_PASS', end, clip, flush=True)
