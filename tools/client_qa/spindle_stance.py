"""Uninterrupted Survival operation from one stance, then walk forward to the drill."""
import json
import time

from workshops import finish_clip, record_clip, SPINDLE_TICKS


def run(qa, process, chat, command, expect, capture, wait_for):
    def key(number):
        process('xdotool', 'key', str(number))

    def click(button='3'):
        time.sleep(.35)
        process('xdotool', 'click', button)

    key('Escape')
    expect(screen='InGame', windowWidth=1280, windowHeight=720)
    chat('difficulty peaceful')
    chat('time set noon')
    chat('experience add @s 47 points')
    process('xdotool', 'keydown', 'F3', 'key', 'd', 'keyup', 'F3')
    wave = qa / 'bank_repeat.wav'
    takes, clips = [], {}
    xp = 47
    for face, tier in [('SOUTH', 1), ('WEST', 2), ('NORTH', 0), ('EAST', 1)]:
        name = 'spindle-stance-' + face.lower()
        conditions = dict(face=face, tier=tier, standing=True, survival=True, tps=20, frozen=False, hud=True)
        hits = {}

        def read(fixed=True, **fields):
            expected = dict(conditions, **fields)
            if fixed:
                expected['stance'] = True

            def matches(snapshot):
                state = snapshot.get('stanceProof', {})
                if state.get('face') == face and state.get('error'):
                    raise AssertionError(state)
                return all(state.get(k) == v for k, v in expected.items())

            return wait_for(matches, f'{name} {expected}', timeout=45)['stanceProof']

        def aim(where, hand):
            command('shop_bank_trip', mark='stance-' + where)
            state = read(aim=where, hand=hand)
            hits[where] = state['distance']
            return state

        key(3)
        command('shop_bank_trip', mark='stance-setup-' + face)
        start = read(xp=xp, bank=0, linked=False, held=1, hand='empty', phase=0, target=0)
        with record_clip(qa, name, fps=24):
            offset = wave.stat().st_size if wave.is_file() else 0
            aim('bank', 'empty')
            click()
            xp -= 10
            read(bank=10, xp=xp, linked=False)
            key(1)
            read(aim='bank', hand='rod')
            click()
            read(bank=10, linked=True, xp=xp)
            key(2)
            aim('bed', 'drill')
            click()
            read(held=0, target=1, hand='empty', bank=10, wear=16)
            capture(name + '-seated', .4)
            key(1)
            aim('button', 'rod')
            capture(name + '-control', .35)
            click()
            # The QA looks back at the bed on the first server tick. No freeze or camera move.
            key(2)
            paid = dict(bank=6, xp=xp, linked=True, target=1, wear=0, held=0, drops=0)
            read(phase=2, watching=True, hand='empty', sealed=False, shells=0, **paid)
            capture(name + '-working', 2.9)
            read(phase=0, watching=True, ticks=SPINDLE_TICKS, sealed=True, shells=1, **paid)
            wrapped = aim('shell', 'empty')
            capture(name + '-wrapped', .5)
            click('1')
            released = read(phase=0, sealed=False, shells=0, target=0, drops=1, held=0, exactDrop=True)
            capture(name + '-released', .3)
            process('xdotool', 'keydown', 'w')
            try:
                end = read(fixed=False, ticks=SPINDLE_TICKS, stance=False, held=1, target=0, drops=0,
                           shells=0, sealed=False, collected=True, bank=6, xp=xp, linked=True)
            finally:
                process('xdotool', 'keyup', 'w')
            capture(name + '-collected', .65)
        clips[name] = finish_clip(qa / 'captures' / (name + '.mp4'), wave, offset, SPINDLE_TICKS)
        takes.append(dict(clip=name, **conditions, distances=hits, tag=start['tag'], ticks=end['ticks'],
                          shell=wrapped['shellId'], drop=released['dropId'], collected=end['collected'],
                          walked=end['walked'], bank=[0, 10, end['bank']], xp=end['xp']))
        print(name, 'passed', takes[-1], flush=True)
    for identity in ('tag', 'shell', 'drop'):
        assert len({t[identity] for t in takes}) == 4, identity
    result = dict(scope='bank_repeat', route='spindle-stance', takes=takes, clips=clips)
    (qa / 'result.json').write_text(json.dumps({'pass': True, **result}, indent=2))
    print('SPINDLE_STANCE_PASS', flush=True)
