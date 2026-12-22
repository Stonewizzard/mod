"""Basalt Wyrm. Three uninterrupted Survival casts with native loading and collection."""
import json
import os
import subprocess
import time

from workshops import record_clip, finish_clip as with_sound


def finish_clip(video, wave, offset):
    # OpenAL updates the WAV header at shutdown. Read only this cast's live stereo PCM.
    if offset and wave.stat().st_size > offset:
        mixed = video.with_suffix('.mixed.mp4')
        subprocess.run(['ffmpeg', '-loglevel', 'error', '-i', str(video),
                        '-skip_initial_bytes', str(offset), '-f', 's16le', '-ar', '48000',
                        '-ac', '2', '-i', str(wave), '-c:v', 'copy', '-c:a', 'aac',
                        '-af', 'apad', '-shortest', '-movflags', '+faststart',
                        '-y', str(mixed)], check=True)
        mixed.replace(video)
    streams = json.loads(subprocess.check_output([
        'ffprobe', '-v', 'error', '-show_entries', 'stream=codec_type,width,height,duration,r_frame_rate',
        '-of', 'json', str(video)]))['streams']
    image = next(s for s in streams if s['codec_type'] == 'video')
    assert (image['width'], image['height'], image['r_frame_rate']) == (1280, 720, '24/1'), streams
    assert float(image['duration']) >= 9, streams
    return streams


def run(qa, process, chat, command, expect, capture, wait_for):
    def key(k):
        process('xdotool', 'key', str(k))

    def use():
        time.sleep(.33)
        process('xdotool', 'click', '3')

    def aim(where):
        command('shop_' + where)
        expect(shopScene='shop_' + where, shopHit=True)

    def mark(where, **fields):
        command('shop_wyrm', mark=where)
        expect(shopScene='wyrm_' + where, **fields)

    def load(slot, port, item, count, **fields):
        key(slot)
        aim(port)
        expect(wyrmHand=item, wyrmCount=count, shopPhase=0)
        if first:
            capture('workshop-wyrm-load-' + port + '-' + str(slot) + '-hud', .35)
        use()
        expect(wyrmCount=count-1, shopPhase=0, **fields)

    def recover(slot, port, item, **fields):
        key(slot)
        aim(port)
        expect(shopHandEmpty=True)
        use()
        expect(wyrmHand=item, wyrmCount=1, **fields)
        if first:
            capture('workshop-wyrm-recover-' + port + '-hud', .45)

    def interrupt(name, phase, trigger, minimum):
        # Hold Shift before the window. The normal use() delay would cost seven ticks.
        # With the chain set to one, a single Shift-use closes it, a tap restores it.
        side = 'left' if phase == 1 else 'right'
        cell = 'BLOCK -4, 1, 0' if phase == 1 else 'BLOCK 4, 1, 1'
        running = dict(wyrmHeat=1, wyrmChill=1)
        stopped = dict(wyrmHeat=int(phase != 1), wyrmChill=int(phase != 2))
        journal = []

        def note(label, state):
            assert all(state[k] for k in ('shopFormed', 'shopHot', 'shopCold', 'shopTarget', 'shopDonor')), state
            assert not state['wyrmFinished'] and not state['wyrmSpent'] and state['wyrmConnectors'] == index, state
            assert not state['wyrmFrozen'] and state['shopTps'] == 20 and state['shopHandEmpty'], state
            assert state['shopHit'] and state['shopPick'] == cell, state
            journal.append(dict(event=label, seconds=round(time.monotonic()-start, 3),
                                clock=state['wyrmClock'], phase=state['shopPhase'], left=state['shopTicks'],
                                heat=state['wyrmHeat'], chill=state['wyrmChill'], crouch=state['shopSneak'],
                                pick=state['shopPick']))

        aim('right')
        expect(shopHandEmpty=True, wyrmHeat=0, wyrmChill=0, wyrmFrozen=False, shopSneak=False)
        use()
        expect(wyrmChill=1, shopPhase=0)
        mark('grip_left', shopHit=True, shopPick='BLOCK -4, 1, 0')
        with record_clip(qa, name, fps=24):
            offset = wave.stat().st_size
            start = time.monotonic()
            use()
            expect(shopPhase=1, shopTps=20, wyrmFrozen=False, **running)
            if side == 'right':
                mark('grip_right', shopHit=True, shopPick=cell)
            process('xdotool', 'keydown', 'Shift_L')
            try:
                expect(shopSneak=True, shopHit=True, shopPick=cell)
                window = wait_for(lambda s: s.get('shopPhase') == phase and s.get('shopTicks', 101) <= trigger,
                                  name + ' active stream or immersed cast')
                note('before close', window)
                assert window['shopSneak'] and window['shopTicks'] >= minimum, window
                process('xdotool', 'click', '3')
                closed = expect(shopPhase=phase, shopSneak=True, **stopped)
                note('closed', closed)
                left = closed['shopTicks']
                assert minimum <= left <= trigger, ('missed contact window', name, closed)
            finally:
                process('xdotool', 'keyup', 'Shift_L')
            fixed = dict(shopPhase=phase, shopTicks=left, shopSneak=False, **stopped)
            note('held', expect(shopHit=True, **fixed))
            # Move only the QA camera while the chain is closed. The simulation keeps running.
            key('F1')
            mark('mouth' if phase == 1 else 'mould', shopHudHidden=True, **fixed)
            capture(name + '-held', .45)
            standing = expect(shopHudHidden=True, wyrmFrozen=False, shopTps=20, **fixed)
            # Require actual game time to pass. Stale client snapshots and /tick freeze cannot pass.
            later = wait_for(lambda s: s.get('wyrmClock', 0) >= standing['wyrmClock'] + 40, name + ' live hold')
            assert all(later[k] == v for k, v in fixed.items()), later
            assert later['shopHudHidden'] and not later['wyrmFrozen'] and later['shopTps'] == 20
            capture(name + '-still', 0)
            key('F1')
            mark('grip_' + side, shopHudHidden=False, shopHit=True, shopPick=cell, **fixed)
            note('still held', expect(shopHit=True, **fixed))
            use()
            moved = wait_for(lambda s: s.get('shopPhase') == phase and s.get('shopTicks', 101) < left
                             and all(s.get(k) == v for k, v in running.items()), name + ' resumed')
            note('reopened', moved)
            key('F1')
            mark('mouth' if phase == 1 else 'mould', shopHudHidden=True, wyrmFrozen=False)
            expect(shopPhase=0, shopTicks=0, wyrmFinished=True, shopDonor=False, shopHot=True,
                   shopCold=False, wyrmSpent=True, wyrmHeat=0, wyrmChill=0)
            time.sleep(.7)
        key('F1')
        expect(shopHudHidden=False)
        media = with_sound(qa / 'captures' / (name + '.mp4'), wave, offset, 180 + 40)
        assert any(stream['codec_type'] == 'audio' for stream in media['streams'])
        return dict(clip=media, observations=journal)

    def fixed_pour(name, trigger, pause, restart):
        # Shift-use closes 1 to 0. A standing use opens to 1, a second Shift-use opens to 3.
        # Each cast stays on the same step from early melt through collection readiness.
        cell = 'BLOCK 4, 1, 1'
        rate = 3 if restart else 1
        clean = index == 2
        journal = []

        def note(label, state):
            assert state['shopScene'] == 'wyrm_pour_step' and abs(state['shopAltitude'] - 1) < .01, state
            assert state['shopHit'] and state['shopPick'] == cell and state['shopHandEmpty'], state
            assert state['shopHudHidden'] == clean and not state['wyrmFrozen'] and state['shopTps'] == 20, state
            assert all(state[k] for k in ('shopFormed', 'shopHot', 'shopCold', 'shopTarget', 'shopDonor')), state
            assert not state['wyrmFinished'] and not state['wyrmSpent'] and state['wyrmConnectors'] == index, state
            assert state['shopPhase'] == 2 and state['wyrmHeat'] == 1, state
            journal.append(dict(event=label, seconds=round(time.monotonic()-start, 3),
                                clock=state['wyrmClock'], phase=state['shopPhase'], left=state['shopTicks'],
                                heat=state['wyrmHeat'], chill=state['wyrmChill'], crouch=state['shopSneak'],
                                pick=state['shopPick']))

        aim('right')
        expect(shopHandEmpty=True, wyrmHeat=0, wyrmChill=0, wyrmFrozen=False, shopSneak=False)
        use()
        expect(wyrmChill=1, shopPhase=0)
        mark('grip_left', shopHit=True, shopPick='BLOCK -4, 1, 0')
        with record_clip(qa, name, fps=24):
            offset = wave.stat().st_size
            start = time.monotonic()
            use()
            expect(shopPhase=1, shopTps=20, wyrmFrozen=False, wyrmHeat=1, wyrmChill=1)
            mark('pour_step', shopHit=True, shopPick=cell)
            if clean:
                key('F1')
                expect(shopHudHidden=True)
            process('xdotool', 'keydown', 'Shift_L')
            try:
                expect(shopSneak=True, shopHit=True, shopPick=cell)
                expect(shopPhase=2, wyrmHeat=1, wyrmChill=1, wyrmFrozen=False)
                # Read the same atomically published client state, avoiding the general 150 ms poll.
                deadline = time.monotonic() + 5
                while time.monotonic() < deadline:
                    state = json.loads((qa / 'state.json').read_text())
                    if state.get('shopPhase') == 2 and state['shopTicks'] <= trigger:
                        break
                    time.sleep(.006)
                else:
                    raise AssertionError((name, 'missed trigger', state))
                note('before close', state)
                assert state['shopSneak'] and state['wyrmChill'] == 1, state
                process('xdotool', 'click', '3')
                closed = expect(shopPhase=2, shopSneak=True, wyrmHeat=1, wyrmChill=0)
                note('closed', closed)
                left = closed['shopTicks']
                assert (35 if restart else 54) <= left <= trigger, (name, closed)
                # No camera move, screenshot, menu or key release during the falling tail.
                held = wait_for(lambda s: s.get('wyrmClock', 0) >= closed['wyrmClock'] + pause, name + ' held')
                note('held', held)
                assert held['shopTicks'] == left and held['shopSneak'] and held['wyrmChill'] == 0, held
                if not restart:
                    process('xdotool', 'keyup', 'Shift_L')
                    expect(shopSneak=False, shopHit=True, shopPick=cell, shopTicks=left, wyrmChill=0)
                    time.sleep(.35)
                still = expect(shopSneak=restart, shopHit=True, shopPick=cell, shopTicks=left, wyrmChill=0)
                note('still held', still)
                process('xdotool', 'click', '3')
                moved = wait_for(lambda s: s.get('shopPhase') == 2 and s.get('shopTicks', 101) < left
                                 and s.get('wyrmChill') == rate, name + ' resumed')
                note('reopened', moved)
                assert moved['shopSneak'] == restart, moved
                expect(shopPhase=0, shopTicks=0, wyrmFinished=True, shopDonor=False, shopHot=True,
                       shopCold=False, wyrmSpent=True, wyrmHeat=0, wyrmChill=0)
                time.sleep(.7)
            finally:
                process('xdotool', 'keyup', 'Shift_L')
                if clean:
                    key('F1')
        expect(shopSneak=False, shopHudHidden=False)
        media = with_sound(qa / 'captures' / (name + '.mp4'), wave, offset, 180 + pause - left + left // rate)
        assert any(s['codec_type'] == 'audio' for s in media['streams'])
        return dict(clip=media, observations=journal, trigger=trigger, closedAt=left,
                    reopenedTo=rate, hiddenHud=clean)

    def valve_take(name, rate):
        # Load and recover exactly as on the regular route. The first operator deliberately
        # leaves the cold chain closed, then opens it at the end of a live, level hold.
        journal = []

        def note(label, state):
            assert all(state[k] for k in ('shopFormed', 'shopHot', 'shopCold', 'shopTarget', 'shopDonor'))
            journal.append(dict(event=label, seconds=round(time.monotonic()-start, 3),
                                phase=state['shopPhase'], left=state['shopTicks'],
                                heat=state['wyrmHeat'], chill=state['wyrmChill']))

        aim('right')
        expect(shopHandEmpty=True, wyrmHeat=0, wyrmChill=0)
        for n in range(rate):
            use()
            expect(wyrmChill=n+1, shopPhase=0)
        aim('left')
        mark('hold', wyrmFrozen=True, shopHit=True, shopPhase=0)
        use()
        expect(shopPhase=1, shopTicks=100, wyrmHeat=1, wyrmChill=rate)
        if not rate:
            aim('right')
            expect(shopHit=True, shopTicks=100, wyrmFrozen=True)
        else:
            mark('mould', wyrmFrozen=True, shopTicks=100)
        key('F1')
        expect(shopHudHidden=True)
        capture(name + '-loaded', .5)
        with record_clip(qa, name, fps=24):
            offset = wave.stat().st_size
            start = time.monotonic()
            time.sleep(.6)
            mark('resume', wyrmFrozen=False, shopPhase=1)
            note('moving', expect(shopPhase=1, wyrmHeat=1, wyrmChill=rate, shopTps=20))
            if not rate:
                held = dict(shopPhase=2, shopTicks=80, wyrmChill=0, shopHit=True,
                            shopHandEmpty=True, wyrmFrozen=False, shopTps=20)
                note('valve closed', expect(**held))
                time.sleep(1.5)
                note('still level', expect(**held))
                use()
            note('descending clock', expect(shopPhase=2, wyrmChill=max(1, rate), wyrmFrozen=False))
            expect(shopPhase=0, shopTicks=0, wyrmFinished=True, shopDonor=False, shopHot=True,
                   shopCold=False, wyrmSpent=True, wyrmHeat=0, wyrmChill=0)
            time.sleep(.7)
        key('F1')
        expect(shopHudHidden=False)
        media = with_sound(qa / 'captures' / (name + '.mp4'), wave, offset, 100 + 80 // max(1, rate))
        assert any(stream['codec_type'] == 'audio' for stream in media['streams'])
        return dict(initialChill=rate, clip=media, observations=journal)

    key('Escape')
    expect(screen='InGame', windowWidth=1280, windowHeight=720)
    chat('difficulty peaceful')
    chat('time set noon')
    process('xdotool', 'keydown', 'F3', 'key', 'd', 'keyup', 'F3')
    command('shop_guardian')
    expect(shopScene='shop_guardian', shopKind='FOUNDRY', shopFormed=False)
    mark('stock', wyrmWater=3, wyrmLava=1, wyrmBuckets=0, wyrmConnectors=0)
    key(8)
    aim('gap')
    use()
    expect(shopFormed=True, shopLayout=1, shopDesign=0, shopHandEmpty=True)

    study = os.environ.get('WYRM_STUDY')
    if study:
        assert study in ('wyrm_fixed', 'wyrm_restart'), study
        restart = study == 'wyrm_restart'
        trigger = 48 if restart else 67
    holds = os.environ.get("WYRM_HOLDS") == "1"
    valves = os.environ.get("WYRM_VALVES") == "1"
    clips = {}
    wave = qa / 'wyrm.wav'
    for index, (angle, water) in enumerate((('low', 2), ('mouth', 5), ('mould', 6))):
        first = index == 0
        name = 'workshop-wyrm-' + angle
        load(1, 'hot', 'minecraft:lava_bucket', 1, shopHot=True, wyrmLava=0)
        load(water, 'cold', 'minecraft:water_bucket', 1, shopCold=True, wyrmWater=2-index)
        load(3, 'crucible', 'examplemod:ancient_ingot', 3-index, shopTarget=True)
        load(4, 'crucible', 'minecraft:copper_ingot', 3-index, shopDonor=True)
        key(7 + index)
        if study:
            mode = study.removeprefix('wyrm_') + '-' + str(index + 1)
            pause = 40 if restart else (40, 12, 24)[index]
            take = clips[mode] = fixed_pour('wyrm-' + mode, trigger, pause, restart)
            if restart:
                # Aim for both sides of the 45 → 44 crossing, correcting for input latency.
                stops = {clip['closedAt'] for clip in clips.values()}
                target = 44 if 44 not in stops or 45 in stops else 45
                trigger = max(45, min(50, trigger + target - take['closedAt']))
        elif holds:
            # Remaining ticks for the mouth stream, falling metal, and submerged cast with spray.
            mode, phase, trigger, minimum = [('mouth', 1, 68, 53), ('pour', 2, 67, 54),
                                             ('dip', 2, 43, 31)][index]
            clips[mode] = interrupt('wyrm-hold-' + mode, phase, trigger, minimum)
        elif valves:
            mode, rate = [('closed', 0), ('fast', 3), ('normal', 1)][index]
            clips[mode] = valve_take('wyrm-valve-' + mode, rate)
        else:
            aim('right')
            expect(shopHandEmpty=True, wyrmHeat=0, wyrmChill=0)
            if first:
                capture(name + '-right-hud', .35)
            use()
            expect(wyrmChill=1, shopPhase=0)
            aim('left')
            if first:
                capture(name + '-left-hud', .35)
            mark('hold', wyrmFrozen=True, shopHit=True, shopPhase=0)
            use()
            expect(shopPhase=1, shopTicks=100, wyrmHeat=1, wyrmChill=1)
            key('F1')
            mark(angle, wyrmFrozen=True, shopTicks=100)
            capture(name + '-loaded', .65)
            with record_clip(qa, 'workshop-live-wyrm-' + angle, fps=24):
                offset = wave.stat().st_size if wave.is_file() else 0
                time.sleep(.5)
                mark('resume', wyrmFrozen=False, shopPhase=1)
                # Both real stacks and both buckets must remain locked until the last quench tick.
                for phase, left, label in ((1, 66, 'melt'), (1, 24, 'travel'), (2, 66, 'pour'),
                                           (2, 42, 'dip'), (2, 17, 'return')):
                    state = wait_for(lambda s: s.get('shopPhase') == phase and s.get('shopTicks', 101) <= left,
                                     name + ' ' + label)
                    assert all(state[k] for k in ('shopFormed', 'shopHot', 'shopCold', 'shopTarget', 'shopDonor')), state
                    assert not state['wyrmFinished'] and state['wyrmConnectors'] == index, state
                    capture(name + '-' + label, 0)
                expect(shopPhase=0, shopTicks=0, wyrmFinished=True, shopDonor=False,
                       shopHot=True, shopCold=False, wyrmSpent=True, wyrmHeat=0, wyrmChill=0)
                capture(name + '-done', .75)
            key('F1')
            video = qa / 'captures' / ('workshop-live-wyrm-' + angle + '.mp4')
            clips[angle] = finish_clip(video, wave, offset)
        recover(7 + index, 'result', 'examplemod:forged_connector',
                shopTarget=False, wyrmFinished=False, wyrmConnectors=index+1)
        recover(water, 'cold', 'minecraft:bucket', wyrmColdEmpty=True, wyrmBuckets=index+1)
        recover(1, 'hot', 'minecraft:lava_bucket', shopHot=False, wyrmLava=1)
    expect(wyrmConnectors=3, wyrmBuckets=3, wyrmWater=0, wyrmLava=1, shopTarget=False, shopDonor=False)
    capture('workshop-wyrm-final-inventory-hud', .45)
    result = {'pass': True, 'scope': 'wyrm', 'clips': clips, 'connectors': 3,
              'emptyBuckets': 3, 'lavaBuckets': 1}
    if study:
        result['route'] = study
        if restart:
            result['atContact'] = [k for k, v in clips.items() if v['closedAt'] == 44]
            result['beforeDip'] = [k for k, v in clips.items() if v['closedAt'] == 45]
            result['pass'] = bool(result['atContact'] or result['beforeDip'])
    elif holds:
        result['route'] = 'holds'
    elif valves:
        result['route'] = 'valves'
    (qa / 'result.json').write_text(json.dumps(result, indent=2))
    assert result['pass'], ('no 44/45-tick restart captured', result)
    print('WYRM_NATIVE_PASS', result, flush=True)
