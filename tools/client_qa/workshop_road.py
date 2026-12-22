"""Follow one pickaxe head bridge from the bath through a final, locked Bell annulment."""
import json
import time

from workshops import finish_clip, record_clip


def run(qa, process, chat, command, expect, capture, wait_for):
    name = 'workshop-road'
    wave = qa / 'wash_archive.wav'
    hits, checkpoints, moments = [], [], {}
    issued = 0
    stable = dict(roadItem="examplemod:pickaxe_head_bridge", roadSlot=0,
                  screen='InGame', roadHud=True, roadSurvival=True, shopTps=20, shopFrozen=False,
                  shopFormed=True, shopXP=25, shopAmount=1)

    def key(k):
        process('xdotool', 'key', str(k))

    def mark(where):
        nonlocal issued
        issued += 1
        command('shop_treatment', mark='road-' + where)

    def read(label, held, *, proof=None, **fields):
        def ready(s):
            p = s.get('roadProof') or {}
            if p.get('error'):
                raise AssertionError((label, p))
            return (p.get("command") == issued and p.get('held') == held and p.get('seat') == 1 - held and p.get('drops') == 0
                    and s.get('shopTarget') == (held == 0) and s.get('shopHandEmpty') == (held == 0)
                    and all(s.get(k) == v for k, v in stable.items())
                    and all(s.get(k) == v for k, v in fields.items())
                    and all(p.get(k) == v for k, v in (proof or {}).items()))

        return wait_for(ready, label, timeout=40)

    def snapshot(label, state):
        checkpoints.append(dict(label=label, seconds=elapsed(), station=state['roadStation'],
                                x=state['roadX'], z=state['roadZ'], quality=state['shopQuality'],
                                rolls=state['shopArchiveRolls'], lock=state['shopLockId'],
                                actions=state['shopActions'], proof=state['roadProof']))
        (qa / 'road-checkpoints.json').write_text(json.dumps(checkpoints, indent=2))

    def elapsed():
        return round(time.monotonic() - start, 3)

    def turn(where, held, **fields):
        mark(where)
        # For a click use Minecraft's actual ray hit, including the change in eye
        # height when crouching. Only the walking heading must match an exact vector.
        if where == 'north':
            fields['roadAimed'] = True
        return read(where, held, proof=dict(mark=where, turning=False), roadStill=True, **fields)

    def move(axis, goal, tolerance):
        # Face north, strafe east with D. Check real motion after key release and coast.
        for _ in range(5):
            gap = goal - read(axis, 1, roadStill=True)[axis]
            if abs(gap) <= tolerance:
                return
            positive, negative = ('d', 'a') if axis == 'roadX' else ('s', 'w')
            direction = positive if gap > 0 else negative
            process('xdotool', 'keydown', direction)
            try:
                if abs(gap) > 3:
                    sign = 1 if gap > 0 else -1
                    wait_for(lambda s: axis in s and sign*(goal - s[axis]) <= 1.05, axis + ' crossing')
                else:
                    time.sleep(max(.05, abs(gap)/4.3))
            finally:
                process('xdotool', 'keyup', direction)
            time.sleep(.35)
        state = read(axis + ' final stance', 1, roadStill=True)
        assert abs(state[axis] - goal) <= tolerance, state

    def walk(station, x, z, item):
        turn('north', 1, shopPhase=0, **item)
        move('roadX', x, .47)
        move('roadZ', z, .24)
        mark(station)
        here = read('arrived at ' + station, 1, roadStation=station, roadStill=True,
                    proof=dict(mark=station, turning=False), shopPhase=0, **item)
        assert abs(here['roadX'] - x) <= .5 and abs(here['roadZ'] - z) <= .25
        snapshot(station + '-arrive', here)

    def click(label, point, port, held, item, *, crouch=False, **fields):
        aimed = dict(shopPhase=0, shopHit=True, shopControl=port, roadLegal=True, shopSneak=crouch,
                     **item, **fields)
        turn(point, held, **aimed)
        time.sleep(.32)
        state = read(label, held, roadStill=True, proof=dict(mark=point, turning=False), **aimed)
        assert state['roadReach'] <= 4.5, state
        hits.append(dict(label=label, station=state['roadStation'], point=point, control=port,
                         cell=state['shopPick'], reach=state['roadReach'],
                         crouching=crouch, choice=state['shopChoice'], seconds=elapsed()))
        process('xdotool', 'click', '3')

    def place(station, item, code):
        click(station + '-seat', 'target', 'TARGET' if station == 'bell' else 'FRAME', 1, item)
        placed = read(station + ' seated', 0, shopChoice=code, shopPhase=0, **item)
        snapshot(station + '-seated', placed)
        capture(name + '-' + station + '-seat', .4)

    def collect(station, item):
        click(station + '-collect', 'target', 'TARGET' if station == 'bell' else 'FRAME', 0, item)
        back = read(station + ' returned', 1, shopPhase=0, **item)
        snapshot(station + '-return', back)
        capture(name + '-' + station + '-return', .45)

    def select(label, item, first, last):
        for choice in range(first, last):
            click(f'{label}-lens-{choice}', 'lens', 'SELECT', 0, item, shopChoice=choice)
            read('selected', 0, shopChoice=choice+1, shopPhase=0, **item)
        capture(name + '-' + label + '-selected', .36)

    def perform(index, label, point, code, old, new):
        click(label + '-review', point, 'PULL', 0, old, shopChoice=code)
        capture(name + '-' + label + '-review', .55)
        read(label + ' review', 0, proof=dict(cycles=index, ticks=50*index), shopChoice=code,
             shopPhase=0, **old)
        process('xdotool', 'keydown', 'Shift_L')
        try:
            expect(shopSneak=True)
            time.sleep(.22)
            click(label + '-confirm', point, 'PULL', 0, old, crouch=True, shopChoice=code)
            committed = read(label + ' confirmed', 0, shopPhase=5, shopChoice=code, **new)
        finally:
            process('xdotool', 'keyup', 'Shift_L')
        if label == 'bell':
            # Normal random annulment. Identify the actual unlocked roll lost
            # and require the other two rolls, their order and their values.
            prior = old['shopArchiveRolls']
            kept = committed['shopArchiveRolls']
            removed, = [roll for i, roll in enumerate(prior) if prior[:i] + prior[i+1:] == kept]
            assert removed['id'] != old['shopLockId'] and old['shopLockId'] in [r['id'] for r in kept]
            new['shopArchiveRolls'] = kept
        snapshot(label + '-confirmed', committed)
        for sample in {'wash': (22, 33), 'reveal': (16, 25), 'lock': (16, 34), 'bell': (55, 78, 95)}[label]:
            state = wait_for(lambda s: s.get('shopPhase') == 5
                             and s.get('roadProof', {}).get('ticks', 0) >= index*50 + sample
                             and s.get('roadAimed') and not s.get('shopSneak'), label + ' contact')
            shot = f'{name}-{label}-{sample}'
            moments[shot] = dict(seconds=elapsed(), at=state['roadProof']['ticks'] - index*50,
                                 remaining=state['shopTicks'])
            capture(shot, 0)
        ticks = 318 if index == 3 else (index + 1)*50
        settled = read(label + ' done', 0, proof=dict(cycles=index + 1, ticks=ticks),
                       shopPhase=0, shopTicks=0, **new)
        snapshot(label + '-settled', settled)
        time.sleep(.42)

    key('Escape')
    expect(screen='InGame', windowWidth=1280, windowHeight=720)
    for cmd in ('difficulty peaceful', 'time set noon', 'experience add @s 25 points'):
        chat(cmd)
    process('xdotool', 'keydown', 'F3', 'key', 'd', 'keyup', 'F3')
    key(1)
    mark('setup')
    expect(shopScene='treatment_road-setup', shopSummit=True, shopFormed=True, shopQuality=80)
    time.sleep(.65)
    expect(shopSummit=True, shopTps=20, shopHandEmpty=False)
    mark('begin')
    first = read('initial bridge', 1, roadStation='bath', roadStill=True, shopQuality=80,
                 shopLocked=False, shopActions=0, shopOffers=3, shopPhase=0)
    rolls, offers = first['shopArchiveRolls'], first['shopArchiveOffers']
    hidden, = [i for i, r in enumerate(rolls) if r['id'] == 'examplemod:ancient_modifier']
    assert len(rolls) == len(offers) == 3
    initial = dict(shopQuality=80, shopArchiveRolls=rolls, shopArchiveOffers=offers,
                   shopActions=0, shopLockId='', shopLocked=False, shopOffers=3)
    clean = dict(initial, shopQuality=90, shopActions=1)
    selected = rolls.copy()
    selected[hidden] = dict(offers[1], qualityScale=.9)
    visible = dict(clean, shopActions=2, shopArchiveRolls=selected, shopArchiveOffers=[], shopOffers=0)
    locked = dict(visible, shopActions=3, shopLocked=True, shopLockId=selected[hidden]['id'])
    final = {k: v for k, v in dict(locked, shopActions=4).items() if k != 'shopArchiveRolls'}

    with record_clip(qa, name, fps=24):
        offset = wave.stat().st_size
        start = time.monotonic()
        snapshot('begin', first)
        time.sleep(.5)
        place('bath', initial, 0)
        perform(0, 'wash', 'button', 0, initial, clean)
        collect('bath', clean)
        walk('archive', 10, 3, clean)
        place('archive', clean, 0)
        select('reveal', clean, 0, 1)
        perform(1, 'reveal', 'stamp', 1, clean, visible)
        select('lock', visible, 8, 8 + hidden)
        perform(2, 'lock', 'stamp', 8 + hidden, visible, locked)
        collect('archive', locked)
        walk('bell', 21.5, 4, locked)
        place('bell', locked, 16)
        perform(3, 'bell', 'stone', 16, locked, final)
        collect('bell', final)
        mark('finish')
        end = read('finished', 1, proof=dict(ticks=318, cycles=4, finished=True),
                   shopTarget=False, shopPhase=0, **final)
        proof = end['roadProof']
        assert proof['peals'] == [61, 78, 95] and proof['id'] == first['roadProof']['id']
        assert len(hits) == len(proof['clicks']) == 17
        for aimed, tap in zip(hits, proof['clicks']):
            assert (tap['mark'], tap['port'], tap['station'], tap['sneak'], tap['choice']) == (
                aimed['point'], aimed['control'], aimed['station'], aimed['crouching'], aimed['choice']), tap
            assert 0 < tap['reach'] <= 4.5 and abs(tap['reach'] - aimed['reach']) < .05, tap
        snapshot('complete', end)
        time.sleep(.7)

    clip = finish_clip(qa / 'captures' / (name + '.mp4'), wave, offset, duration=318)
    assert any(s['codec_type'] == 'audio' and s['channels'] == 2 for s in clip['streams']), clip
    result = dict(scope='wash_archive', route=name, tps=20, xp=end['shopXP'], checkpoints=checkpoints,
                  hits=hits, moments=moments, clip=clip, final=final)
    (qa / 'result.json').write_text(json.dumps({'pass': True, **result}, indent=2))
    print('WORKSHOP_ROAD_PASS', len(hits), end['roadProof'], flush=True)
