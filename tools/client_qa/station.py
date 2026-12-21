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
    view('pack')
    expect(stationOccupied=36)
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
    # A full inventory must leave the sealed stack in the generated barrel.
    process('xdotool', 'keydown', 'Shift_L')
    try:
        process('xdotool', 'click', '1')
        time.sleep(.65)
        expect(stationOccupied=36, stationStudies=1, stationTaken=False, stationCursorEmpty=True)
    finally:
        process('xdotool', 'keyup', 'Shift_L')
    key(2)
    expect(stationTaken=True, stationStudies=0)
    key('Escape')
    expect(screen='InGame', stationAim=True)
    use()
    expect(stationStudies=0, stationBrushes=1, stationTaken=True)
    key('Escape')
    expect(screen='InGame')
    key(2)
    expect(stationSelected=True, stationTaken=True, stationCursorEmpty=True)
    view('bench')
    expect(fieldHeld='find', fieldFloor=True)
    use()
    # The first block packet can carry a new block entity's empty, plain default.
    # Wait for its sealed study before accepting the condition and regional identity.
    deposit = 'ERODED' if s['stationBiome'] == 'minecraft:eroded_badlands' else 'PLAIN'
    s = expect(fieldHeld='empty', fieldCuts=0, fieldCondition=100, fieldLock=False, stationFix=fix,
               fieldVariant=deposit)
    command('specimen_detail')
    time.sleep(.7)
    clean('study')
    s = expect(fieldCondition=100, fieldVariant=deposit, fieldCuts=0, fieldLock=False)
    assert s['stationClear'] == 30 and s['stationSupported'] > 0, s
    result = {k: v for k, v in s.items() if k.startswith('station') or k.startswith('field')}
    for key_name in ('stationCuts', 'fieldCuts', 'fieldHeld', 'stationOccupied', 'stationTips', 'stationRestored',
                     'stationUnloaded', 'stationStickContact', 'stationTotalTips', 'stationDropped', 'stationLeft',
                     'stationComplete', 'stationStick'):
        result.pop(key_name, None)
    result.update(scope='station', walkedSideStairs=True, passed=True, rareStudy=True, reopenedWithoutRefill=True)
    result.update(finish_study(qa, process, command, expect, capture, wait_for, key, use, clean, fix))
    (qa / 'result.json').write_text(json.dumps(result, indent=2))
    print('STATION_NATIVE_PASS', result, flush=True)


def finish_study(qa, process, command, expect, capture, wait_for, key, use, clean, fix):
    """Work the actual barrel find, including a trip far enough to unload the display."""
    from workshops import record_clip

    def tool(n):
        key(n)
        expect(sampleRole={3: 1, 4: 3, 5: 2}.get(n, 0))

    tool(6)  # A stick cannot cut the cover.
    expect(stationStick=True, stationStickContact=False)
    command('specimen_face')
    wait_for(lambda s: s.get('sampleHit', -1) >= 0 and s.get('stationCuts') == 0
             and s.get('stationCondition') == 100, 'stick aimed at intact study')
    use()
    capture('station-wrong-tool', .45)
    expect(stationStickContact=True, stationCuts=0, stationCondition=100)
    cleared = 0
    for count in range(1, 241):
        command('specimen_next')
        slot = wait_for(lambda s: s.get('sampleSlot'), 'center a visible cut')['sampleSlot']
        tool(slot)
        expect(sampleReady=True, sampleSlot=slot)
        use()
        s = wait_for(lambda q: q.get('stationCuts', 0) > cleared, 'native stroke removes cover')
        cleared = s['stationCuts']
        assert s['stationCondition'] == 100, s
        if count == 1 or count % 20 == 0:
            print(f'Excavation {count} strokes, {cleared} cells cleared', flush=True)
        if count == 1:
            capture('station-first-cut', .45)
            command('station_leave')
            for _ in range(40):
                time.sleep(1)
                command('station_probe_load')
                time.sleep(.3)
                s = expect(stationFix=fix)
                if s.get('stationUnloaded'):
                    break
            else:
                raise AssertionError('Display chunk remained loaded after departure')
            command('station_return')
            s = expect(stationCuts=cleared, stationCondition=100, stationFix=fix, stationUnloaded=True)
            command('station_verify_restore')
            s = expect(stationRestored=True, stationCuts=cleared, stationCondition=100)
            capture('station-resumed')
        if s['stationComplete']:
            break
    else:
        raise AssertionError('Station study never completed')
    key(2)
    expect(sampleRole=0, fieldHeld='empty', stationTips=0)
    for mark in ('tip_detail', 'tip_oblique'):
        command(mark)
        expect(sampleProgress=100, stationCondition=100)
        time.sleep(.6)
        clean(mark)
    command('tip_pickup')
    time.sleep(.85)
    wave = qa.parents[1] / 'run/visual-qa/station.wav'
    with record_clip(qa, 'station-claim'):
        offset = wave.stat().st_size if wave.is_file() else 0
        time.sleep(.45)
        process('xdotool', 'keydown', 'Shift_L')
        try:
            expect(sampleSneak=True)
            use()
            s = expect(tipHeld=True, stationTips=1, stationMatches=True, stationStrokes=count,
                       stationOccupied=36, stationFix=fix)
            use()  # Retry from the same full hotbar.
            time.sleep(.6)
            command('station_verify_pickup')
            s = expect(tipHeld=True, stationTips=1, stationMatches=True, stationLeft=0,
                       stationTotalTips=1, stationDropped=0, stationRestored=True)
        finally:
            process('xdotool', 'keyup', 'Shift_L')
    expect(sampleSneak=False)
    capture('station-tip')
    if offset and wave.stat().st_size > offset:
        import subprocess
        clip = qa / 'captures' / 'station-claim.mp4'
        mixed = clip.with_suffix('.mixed.mp4')
        subprocess.run(['ffmpeg', '-loglevel', 'error', '-i', str(clip), '-skip_initial_bytes', str(offset),
                        '-f', 's16le', '-ar', '48000', '-ac', '2', '-i', str(wave),
                        '-c:v', 'copy', '-c:a', 'aac', '-af', 'apad', '-shortest',
                        '-movflags', '+faststart', '-y', str(mixed)], check=True)
        mixed.replace(clip)
    return dict(stationStrokes=count, stationCutCells=cleared, stationMatches=s['stationMatches'],
                stationTips=s['stationTips'], stationUnloaded=s['stationUnloaded'],
                stationOccupied=s['stationOccupied'], stationWrongToolRefused=s['stationStickContact'],
                stationRestored=s['stationRestored'], stationTotalTips=s['stationTotalTips'],
                stationDropped=s['stationDropped'], stationLeft=s['stationLeft'])
