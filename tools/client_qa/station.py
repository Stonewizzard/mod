"""Default terrain, real pyramid loot roll, manual chart, native barrel take and placement."""
import json
import os
import time


def run(qa, process, native_chat_command, command, expect, capture, wait_for):
    def key(k):
        process('xdotool', 'key', str(k))

    def use():
        time.sleep(.36)
        process('xdotool', 'click', '3')

    def view(name):
        command('station_' + name)
        time.sleep(.55)

    def clean(name):
        key('F1')
        capture('station-' + name)
        key('F1')

    key('Escape')
    expect(screen='InGame')
    native_chat_command('time set noon')
    native_chat_command('weather clear')
    process('xdotool', 'keydown', 'F3', 'key', 'd', 'keyup', 'F3')
    view('fixture')
    key(1)
    expect(stationSeed=int(os.environ.get('SURVEY_QA_SEED', '20261213')), stationChart=True, stationReady=True)
    time.sleep(3)
    use()
    s = wait_for(lambda state: 'stationFix' in state, 'manual chart locates a station', timeout=90)
    fix = s['stationFix']
    capture('station-bearing', .35)
    view('region')
    time.sleep(4)
    for _ in range(12):
        view('probe')
        s = wait_for(lambda t: t.get('stationFix') == fix, 'unchanged chart')
        if 'stationMarker' in s:
            break
        time.sleep(1.5)
    else:
        capture('station-missing')
        raise AssertionError('No intact marked station with sealed barrel ' + fix)
    print('STATION_TERRAIN', s['stationMarker'], s['stationBiome'], s['stationClear'], s['stationSupported'], flush=True)
    view('vista')
    time.sleep(3)
    clean('vista')
    view('side')
    clean('side')
    view('foot')
    wait_for(lambda q: q.get('stationWalking') and q.get('stationX', 0) > 11 and q['stationY'] <= 1.1,
             'standing on the lowest side stair')
    process('xdotool', 'keydown', 'w')
    try:
        wait_for(lambda q: q.get('stationX', 15) < 7.85, 'walk uphill to the hammer stamp', timeout=4)
    finally:
        process('xdotool', 'keyup', 'w')
    wait_for(lambda q: q.get('stationWalking') and 4.1 < q['stationX'] < 8 and abs(q['stationY']-4) < .01,
             'reach the landing without flight')
    for action in ('approach', 'stairs'):
        view(action)
        expect(stationChart=True, stationReady=True, stationFix=fix)
        use()
        expect(stationReady=False, stationFix=fix)
        capture('station-' + action, .38)
        clean(action + '-clear')
    key(9)
    view('cache')
    expect(stationAim=True)
    clean('cache')
    use()
    s = expect(stationRare=True, stationStudies=1, stationBrushes=1)
    slot = s['stationSlot']
    px = round(((s['guiWidth']-176)//2 + 16 + 18*(slot % 9)) * s['windowWidth']/s['guiWidth'])
    py = round(((s['guiHeight']-168)//2 + 26 + 18*(slot // 9)) * s['windowHeight']/s['guiHeight'])
    process('xdotool', 'mousemove', str(px), str(py))
    capture('station-reward')
    key(2)
    expect(stationTaken=True, stationStudies=0)
    key('Escape')
    expect(screen='InGame', stationAim=True)
    use()
    expect(stationStudies=0, stationBrushes=1, stationTaken=True)
    key('Escape')
    expect(screen='InGame')
    key(2)
    view('home')
    expect(fieldHeld='find', fieldFloor=True)
    use()
    # The first block packet can carry a new block entity's empty, plain default.
    # Wait for its sealed study before accepting the condition and regional identity.
    deposit = 'ERODED' if s['stationBiome'] == 'minecraft:eroded_badlands' else 'PLAIN'
    s = expect(fieldHeld='empty', fieldCuts=0, fieldCondition=100, fieldLock=False, stationFix=fix,
               fieldVariant=deposit)
    view('exhibit')
    clean('study')
    s = expect(fieldCondition=100, fieldVariant=deposit, fieldCuts=0, fieldLock=False)
    assert s['stationClear'] == 30 and s['stationSupported'] > 0, s
    result = {k: v for k, v in s.items() if k.startswith('station') or k.startswith('field')}
    result.update(scope='station', walkedSideStairs=True, passed=True, rareStudy=True, reopenedWithoutRefill=True)
    (qa / 'result.json').write_text(json.dumps(result, indent=2))
    print('STATION_NATIVE_PASS', result, flush=True)
