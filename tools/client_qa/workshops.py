"""Check live workshop operations from fixed cameras and through native player inputs."""
from array import array
from contextlib import contextmanager
import json
import os
import subprocess
import time

SPINDLE_TICKS = 180


def finish_clip(video, wave, offset, duration=0, fps=24):
    # OpenAL finalizes the WAV header at shutdown. Use only the PCM recorded during
    # this shot and apply one constant gain to the entire mix, preserving dynamics.
    gain = None
    if offset:
        with wave.open('rb') as stream:
            stream.seek(offset)
            pcm = stream.read()
        peak = max(map(abs, array('h', pcm)), default=0)
        if peak:
            gain = min(128, 17000 / peak)
            mixed = video.with_suffix('.mixed.mp4')
            subprocess.run(['ffmpeg', '-loglevel', 'error', '-i', str(video),
                            '-f', 's16le', '-ar', '48000', '-ac', '2', '-i', 'pipe:0',
                            '-c:v', 'copy', '-c:a', 'aac', '-b:a', '192k',
                            '-af', f'volume={gain},apad', '-shortest', '-movflags', '+faststart',
                            '-y', str(mixed)], input=pcm, check=True)
            mixed.replace(video)
    streams = json.loads(subprocess.check_output([
        'ffprobe', '-v', 'error', '-show_entries', 'stream=codec_type,width,height,duration,r_frame_rate',
        '-of', 'json', str(video)]))['streams']
    image = next(s for s in streams if s['codec_type'] == 'video')
    assert (image['width'], image['height'], image['r_frame_rate']) == (1280, 720, f'{fps}/1'), streams
    assert float(image['duration']) >= duration / 20, streams
    return {'streams': streams, 'gain': gain}


@contextmanager
def record_clip(qa, name='workshop-temple', fps=12):
    """Record the live window during an interaction, without replaying the whole session."""
    video = qa / 'captures' / (name + '.mp4')
    # These routes share this recorder and have no per-shot audio pass.
    scope = os.environ.get('CLIENT_QA_SCOPE')
    wave = qa / f'{scope}.wav' if scope in ('spindle', 'moonfall', 'moon_reentry', 'cinderstamp') else None
    with subprocess.Popen(['ffmpeg', '-loglevel', 'error', '-f', 'x11grab',
                           '-video_size', '1280x720', '-framerate', str(fps), '-i', os.environ['DISPLAY'],
                           '-c:v', 'libx264', '-preset', 'veryfast', '-crf', '21',
                           '-pix_fmt', 'yuv420p', '-movflags', '+faststart', '-y', str(video)],
                          stdin=subprocess.PIPE) as recorder:
        offset = wave.stat().st_size if wave and wave.is_file() else 0
        try:
            yield
        finally:
            recorder.communicate(b'q')
    if recorder.returncode != 0:
        raise RuntimeError('Could not save ' + name)
    if wave and offset:
        finish_clip(video, wave, offset, fps=fps)


def mend(command, expect, role, repeat=False):
    command('shop_spindle_mend')
    expect(shopTool=role, shopWear=0 if repeat else 5, shopPhase=2,
           shopCocoon=repeat, shopShells=0, shopDuration=SPINDLE_TICKS)


def wrapped(expect, role, wear=5):
    expect(shopTool=role, shopWear=wear, shopPhase=0, shopTicks=0, shopDuration=0,
           shopCocoon=True, shopShells=1, shopDrops=0)


def break_shell(command, expect, role, wear=5, punch=None):
    # The repeated repair ends with a real mouse click aimed at the cocoon.
    # Fixed-camera shots use a server-side punch to keep the tool in frame.
    wrapped(expect, role, wear)
    time.sleep(.9)
    if punch:
        expect(shopAimShell=True, shopHandEmpty=True)
        punch()
    else:
        command('shop_spindle_break')
    released = expect(shopTarget=False, shopCocoon=False, shopShells=0, shopPhase=0,
                      shopDrops=1, shopDropCount=1, shopDropTool=role, shopDropWear=wear)
    time.sleep(1.15)
    return released


def clear_drop(command, expect):
    command('shop_spindle_clear')
    expect(shopScene='shop_spindle_clear', shopDrops=0, shopTarget=False)


def gallery_cycle(qa, command, expect, number, letter):
    # Keep the camera fixed while the integrated server runs the operation.
    if number == 9:
        command('shop_spindle_drill')
        expect(shopTool=1, shopWear=21, shopPhase=0)
    with record_clip(qa, f'workshop-live-{number}{letter}'):
        time.sleep(.45)
        if number == 9:
            mend(command, expect, 1)
            break_shell(command, expect, 1)
        else:
            command('shop_gallery_cycle')
            expect(shopScene='shop_gallery_cycle', shopPhase=1 if number == 8 else 5)
            expect(shopPhase=0)
        time.sleep(.25)
    if number == 9:
        clear_drop(command, expect)
    elif number != 8:
        command('shop_gallery_cycle')
        expect(shopTarget=False, shopPhase=0)


def gallery(qa, process, command, expect, capture):
    # Use fresh placements and retain the station numbers from earlier reviews.
    # The independent temple tests below still verify saved shrine styles.
    stations = ((1, 'foundry', 'A'), (2, 'still', 'C'), (3, 'bath', 'A'),
                (4, 'unveiler', 'B'), (5, 'transfer', 'A'), (6, 'influence', 'A'),
                (8, 'circle', 'A'), (9, 'cross', 'B'))
    from workshop_builder import DETAILS
    process('xdotool', 'key', 'F1')
    try:
        for number, machine, letter in stations:
            style = 'ABC'.index(letter)
            index = 3 * (number - 1) + style
            for second in (False, True):
                command('shop_gallery', index=index, second=second)
                expect(shopScene=f'gallery_{index}_{str(second).lower()}', shopFormed=True,
                       shopDesign=style, shopLayout={6: 0, 8: 2, 9: 11}.get(number, 1))
                capture(f'workshop-{number}-{machine}-{letter}-{int(second)+1}', .75 if second else 3.1)
                if second:
                    continue
                if number in (3, 4, 8, 9):
                    gallery_cycle(qa, command, expect, number, letter)
                elif number == 6:
                    command('shop_river')
                    expect(shopScene='shop_river', shopFormed=True)
                    time.sleep(.8)
                    with record_clip(qa, 'workshop-realms'):
                        time.sleep(3.3)
            for detail in DETAILS.get(number, ()):
                command('shop_' + detail)
                expect(shopScene='shop_' + detail, shopFormed=True)
                name = 'workshop-detail-' + detail
                capture(name, .9)
                if detail in ('waterfall', 'candle', 'trough', 'ice'):
                    with record_clip(qa, 'workshop-live-' + detail):
                        time.sleep(3)
                if detail in ('clearance', 'waterfall', 'basin', 'lantern', 'spindle',
                              'lens', 'stamp', 'key', 'nether', 'end'):
                    # Check the actual pick after the teleport, with the HUD and outline visible.
                    process('xdotool', 'key', 'F1')
                    try:
                        capture(name + '-hud', .5)
                        if detail == 'clearance':
                            expect(shopClear=True)
                        elif detail in ('waterfall', 'lantern'):
                            expect(shopHit=True)
                        else:
                            port = {'nether': 'LEFT', 'end': 'RIGHT', 'lens': 'SELECT'}.get(detail, 'PULL')
                            expect(shopHit=True, shopControl=port)
                    finally:
                        process('xdotool', 'key', 'F1')
    finally:
        process('xdotool', 'key', 'F1')


def spindle(qa, key, chat, command, expect, capture, wait_for, prepared, process,
            quick=False, contact=False, tiers=False, tier_video=False):
    if not prepared:
        # Match the Builder gallery's normal-speed camera on the same superflat grass.
        chat('gamemode spectator')
        chat('tp @s 60.5 ~4 8 180 14')
        command('shop_gallery', index=25, second=False)
        expect(shopScene='gallery_25_false', shopFormed=True, shopLayout=11, shopDesign=1)
        key('F1')
        try:
            time.sleep(3.1)
            gallery_cycle(qa, command, expect, 9, 'B')
        finally:
            key('F1')

    def film(angle, tools, fps):
        def snapshot(tick, label):
            # Account for state polling and window presentation, especially at 20 TPS.
            remaining = SPINDLE_TICKS - tick + (2 if angle == 'view' else 1)
            wait_for(lambda s: s.get('shopPhase') == 2 and 0 < s.get('shopTicks', 0) <= remaining,
                     label)
            capture('workshop-' + label, .035)

        command('shop_spindle_' + angle)
        expect(shopScene='shop_spindle_' + angle, shopFormed=True)
        for role, tool in enumerate(tools, 1):
            command('shop_spindle_' + tool)
            expect(shopTool=role, shopWear=21, shopPhase=0)
            name = f'spindle-{tool}-{angle}'
            detail = angle in ('low', 'profile')
            if detail:
                expect(shopTps=10, shopHudHidden=True, shopTarget=True, shopCocoon=False, shopShells=0)
                # Let the previous shell's particles clear the bed before judging contact.
                capture('workshop-' + name + '-seated', 4)
            with record_clip(qa, 'workshop-live-' + name, fps):
                time.sleep(.55)
                mend(command, expect, role)
                if detail:
                    snapshot(22, name + '-lift')
                if tool == 'drill':
                    snapshot(46, 'spindle-pull-' + angle)
                snapshot(77, name)
                if detail:
                    # The hooks transfer their load from the bare shaft to the binding around tick 94.
                    snapshot(94, name + '-binding')
                expect(shopTool=role, shopWear=5, shopPhase=2)
                if tool == 'drill':
                    snapshot(110, 'spindle-wrap-' + angle)
                    if angle == 'front':
                        snapshot(158, 'spindle-landing')
                if detail or tool == 'drill':
                    wrapped(expect, role)
                    label = name + '-landed' if detail else 'spindle-shell-' + angle
                    capture('workshop-' + label, .12)
                break_shell(command, expect, role)
            clear_drop(command, expect)

    def tier_pickup(role, tier, name):
        # Both hooks stay visible from the close front camera. Keep the whole repair at 20 TPS.
        with record_clip(qa, 'workshop-live-' + name, 24):
            time.sleep(.55)
            mend(command, expect, role)
            # The bridge polls every few ticks. Check the actual phase and keep the video
            # rolling through the handoff instead of pausing for an exact keyframe.
            for tick, label in ((10, 'grip'), (20, 'lift')):
                state = wait_for(lambda s: s.get('shopPhase') == 2 and
                                 0 < s.get('shopTicks', 0) <= SPINDLE_TICKS - tick, name + '-' + label)
                assert SPINDLE_TICKS - state['shopTicks'] <= tick + 10, state
                assert state['shopTool'] == role and state['shopToolTier'] == tier and state['shopWear'] == 5, state
                assert state['shopTps'] == 20 and not state['shopCocoon'] and not state['shopDrops'], state
                capture(f'workshop-{name}-{label}', .035)
            wrapped(expect, role)
            expect(shopToolTier=tier, shopCocoon=True)
            released = break_shell(command, expect, role)
            assert released['shopDropTier'] == tier, released
            capture('workshop-' + name + '-released', 0)
        clear_drop(command, expect)

    def tier_checks():
        idle = dict(shopFormed=True, shopHudHidden=True, shopTps=20, shopPhase=0, shopTicks=0,
                    shopCocoon=False, shopShells=0, shopDrops=0)

        def camera(angle, loaded=False):
            scene = 'shop_spindle_' + angle
            command(scene)
            expect(shopScene=scene, shopTarget=loaded, **idle)

        camera('profile' if tiers else 'front')
        for tier, grade in enumerate(('precision', 'resonant'), 1):
            for role, tool in enumerate(('drill', 'brush', 'hammer'), 1):
                command('shop_spindle_' + tool, spindleTier=tier)
                expect(shopTarget=True, shopTool=role, shopToolTier=tier, shopWear=21, **idle)
                name = f'spindle-{grade}-{tool}'
                if tiers:
                    capture('workshop-' + name + '-profile-seated', 4)
                if not tier_video:
                    # Retrieve the unwrapped tool with an empty hand at TARGET.
                    command('shop_gallery_cycle')
                    expect(shopScene='shop_gallery_cycle', shopTarget=False, shopTool=0, **idle)
                    continue
                if tiers:
                    camera('front', loaded=True)
                # Settle the camera or clear the previous release's particles.
                time.sleep(.45 if tiers else 2)
                tier_pickup(role, tier, name + '-front')
                if tiers:
                    camera('profile')

    def repeat_repair():
        command('shop_spindle_collect')
        expect(shopScene='shop_spindle_collect', shopFormed=True, shopHandEmpty=True)
        command('shop_spindle_drill')
        expect(shopTool=1, shopWear=21, shopPhase=0)
        mend(command, expect, 1)
        wrapped(expect, 1)
        expect(shopAimShell=True)
        with record_clip(qa, 'workshop-live-spindle-repeat', 24):
            time.sleep(1)
            mend(command, expect, 1, repeat=True)
            break_shell(command, expect, 1, wear=0, punch=lambda: process('xdotool', 'click', '1'))
            capture('workshop-spindle-released', .04)
        clear_drop(command, expect)

    key('F1')
    try:
        film('view', ('drill',), 24)
        # Slow only the disposable world's clock for the contact checks.
        chat('tick rate 10')
        try:
            tools = ('drill',) if quick else ('drill', 'brush', 'hammer')
            for angle in ('front', 'side'):
                film(angle, tools, 12)
            if contact:
                for angle in ('low', 'profile'):
                    film(angle, tools, 12)
        finally:
            chat('tick rate 20')
        if tiers or tier_video:
            tier_checks()
        if not quick:
            repeat_repair()
    finally:
        key('F1')


def run(qa, process, native_chat_command, command, expect, capture, wait_for, prepared=False, spindle_only=False):
    def key(k):
        process('xdotool', 'key', str(k))

    def aim(where):
        command('shop_' + where)
        expect(shopScene='shop_' + where, shopHit=True)

    def use():
        time.sleep(.33)
        process('xdotool', 'click', '3')

    def confirm():
        use()
        process('xdotool', 'keydown', 'Shift_L')
        try:
            expect(shopSneak=True, shopHit=True)
            use()
        finally:
            process('xdotool', 'keyup', 'Shift_L')
        expect(shopSneak=False)

    def view(where, label, phase=None):
        command('shop_' + where)
        expect(shopScene='shop_' + where, shopFormed=True)
        key('F1')
        try:
            if phase:
                wait_for(lambda s: s.get('shopPhase') == phase and s.get('shopTicks', 0) <= 46,
                         'active ' + label)
            capture('workshop-' + label, .26 if phase else .63)
            if phase:
                expect(shopPhase=phase)
        finally:
            key('F1')

    if not prepared:
        key('Escape')
        expect(screen='InGame')
        native_chat_command('time set noon')
    quick = spindle_only and os.environ.get('SPINDLE_QUICK') == '1'
    contact = spindle_only and os.environ.get('SPINDLE_CONTACT') == '1'
    tiers = spindle_only and os.environ.get('SPINDLE_TIERS') == '1'
    tier_video = spindle_only and os.environ.get('SPINDLE_TIER_VIDEO') == '1'
    spindle(qa, key, native_chat_command, command, expect, capture, wait_for, prepared, process,
            quick, contact, tiers, tier_video)
    if spindle_only:
        (qa/'result.json').write_text(json.dumps({'pass': True, 'scope': 'spindle', 'quick': quick,
                                                  'contact': contact, 'tiers': tiers, 'tierVideo': tier_video,
                                                  'repairTicks': SPINDLE_TICKS}))
        return
    process('xdotool', 'keydown', 'F3', 'key', 'd', 'keyup', 'F3')
    if prepared:
        command('shop_spindle_walk')
        key(1)
        expect(shopScene='shop_spindle_walk', shopFormed=True, shopLayout=11, shopDesign=1,
               shopHandEmpty=False, shopAtBed=False)
        with record_clip(qa, 'workshop-live-approach'):
            time.sleep(.4)
            process('xdotool', 'keydown', 'w')
            try:
                expect(shopAtBed=True)
            finally:
                process('xdotool', 'keyup', 'w')
            expect(shopHit=True, shopAtBed=True)
            use()
            expect(shopTarget=True, shopHandEmpty=True, shopAtBed=True)
            capture('workshop-spindle-bed', .4)
            use()
            expect(shopHandEmpty=False, shopTarget=False)
        command('shop_temple')
        expect(shopScene='shop_temple', shopFormed=True, shopLayout=1, shopDesign=1)
        key('F1')
        capture('workshop-temple-1', 3.1)
        command('shop_temple_side')
        expect(shopScene='shop_temple_side')
        capture('workshop-temple-2', .75)
        key('F1')
        command('shop_stairs')
        key(1)
        expect(shopScene='shop_stairs', shopHandEmpty=False, shopAltitude=-5)
        with record_clip(qa):
            capture('workshop-temple-base', .4)
            process('xdotool', 'keydown', 'w')
            try:
                expect(shopSummit=True)
            finally:
                process('xdotool', 'keyup', 'w')
            aim('temple_target')
            capture('workshop-temple-landing', .3)
            key('F1')
            use()
            expect(shopTarget=True, shopHandEmpty=True, shopCorrupt=True, shopPhase=5, shopXP=350)
            command('shop_temple_view')
            capture('workshop-temple-loaded', .08)
            for ticks, label in ((39, 'roots'), (24, 'bloom'), (10, 'release')):
                wait_for(lambda s: s.get('shopTicks', 0) <= ticks, label)
                capture('workshop-temple-'+label, .035)
            expect(shopPhase=0, shopCorrupt=True)
            capture('workshop-temple-finished', .4)
            key('F1')
            aim('temple_target')
            use()
            expect(shopCollected=True, shopTarget=False)
        # Exercise the two saved summit styles, then return to First Scream for the night shot.
        for repeat, (style, design) in enumerate([(0, 'sun'), (2, 'fault')], 1):
            command('shop_temple_' + design)
            expect(shopDesign=style, shopFormed=True)
            key(2 + repeat)
            aim('temple_target')
            key('F1')
            with record_clip(qa, 'workshop-live-' + design):
                use()
                expect(shopTarget=True, shopHandEmpty=True, shopCorrupt=True, shopPhase=5, shopXP=350-100*repeat)
                command('shop_temple_view')
                wait_for(lambda s: s.get('shopTicks', 0) <= 27, design)
                capture('workshop-' + design + '-active', .04)
                expect(shopPhase=0, shopCorrupt=True)
                time.sleep(.4)
            key('F1')
            aim('temple_target')
            use()
            expect(shopCollected=True, shopTarget=False)
        command('shop_temple_scream')
        expect(shopDesign=1, shopFormed=True)
        # Repeat at night. Only move the camera away after the player places the offering.
        native_chat_command('time set midnight')
        key(2)
        aim('temple_target')
        key('F1')
        with record_clip(qa, 'workshop-temple-night'):
            use()
            expect(shopTarget=True, shopHandEmpty=True, shopCorrupt=True, shopPhase=5, shopXP=50)
            command('shop_temple_pulse')
            expect(shopScene='shop_temple_pulse')
            for ticks, label in ((41, 'stairlight'), (28, 'heartlight')):
                wait_for(lambda s: s.get('shopTicks', 0) <= ticks, label)
                capture('workshop-temple-'+label, .04)
            expect(shopPhase=0, shopCorrupt=True)
            capture('workshop-temple-night', .5)
        key('F1')
        native_chat_command('time set noon')
    command('shop_guardian')
    expect(shopScene='shop_guardian', shopFormed=False, shopKind='FOUNDRY')
    key('F1')
    capture('workshop-guardian-frame', 1)
    key('F1')
    key(8)
    aim('gap')
    use()
    expect(shopFormed=True, shopLayout=1, shopHandEmpty=True)
    view('casting', 'guardian-formed')
    for slot, (place, flag) in enumerate((('hot', 'Hot'), ('cold', 'Cold'),
                                          ('crucible', 'Target'), ('crucible', 'Donor')), 1):
        key(slot)
        aim(place)
        if slot == 3:
            capture('workshop-detail-cup', .45)
        use()
        expect(shopHandEmpty=True, **{'shop'+flag: True})
    view('casting', 'guardian-loaded')
    # Preset cold, then start heat so we can record one continuous cycle.
    aim('right')
    use()
    aim('left')
    use()
    expect(shopPhase=1)
    command('shop_casting')
    expect(shopScene='shop_casting')
    key('F1')
    with record_clip(qa, 'workshop-live-foundry'):
        for phase, ticks, label in [(1, 65, 'melt'), (1, 20, 'carry'), (2, 67, 'pour'), (2, 41, 'dip')]:
            wait_for(lambda s: s.get('shopPhase') == phase and s.get('shopTicks', 0) <= ticks, label)
            capture('workshop-guardian-'+label, .1)
            expect(shopPhase=phase)
        expect(shopPhase=0, shopTarget=True, shopDonor=False, shopCold=False)
        capture('workshop-guardian-done', .45)
    key('F1')
    aim('result')
    use()
    expect(shopConnector=True, shopTarget=False)
    key(8)
    aim('cold')
    use()
    expect(shopHandEmpty=False)
    key(9)
    aim('hot')
    use()
    expect(shopHot=False, shopHandEmpty=False)

    command('shop_press')
    expect(shopScene='shop_press', shopFormed=False, shopKind='STILL')
    key('F1')
    capture('workshop-press-frame', .9)
    key('F1')
    key(8)
    aim('press_gap')
    use()
    expect(shopFormed=True, shopHandEmpty=True, shopLayout=1, shopDesign=2)
    view('press_view', 'press-built')
    view('moon_arc', 'detail-moon-empty')
    view('moon_back', 'detail-moon-back')
    # The studio wall is directly behind the rear camera. Reject an occluded view.
    rear = qa / 'captures/workshop-detail-moon-back.png'
    brightness = subprocess.check_output(['convert', str(rear), '-format', '%[fx:mean]', 'info:'])
    assert float(brightness) > .15, 'Moonfall rear camera blocked'
    key(5)
    aim('press_donor')
    use()
    expect(shopDonor=True, shopHandEmpty=True)
    view('press_view', 'press-loaded')
    aim('press_donor')
    confirm()
    expect(shopPhase=3)
    command('shop_press_view')
    expect(shopScene='shop_press_view')
    key('F1')
    with record_clip(qa, 'workshop-live-moonfall'):
        for ticks, label in [(54, 'seal'), (39, 'flow'), (19, 'lift')]:
            wait_for(lambda s: s.get('shopPhase') == 3 and s.get('shopTicks', 0) <= ticks, label)
            capture('workshop-press-' + label, .08)
            expect(shopPhase=3)
        expect(shopPhase=0, shopTank=3, shopDonor=False)
        capture('workshop-press-filled', .4)
    key('F1')
    view('moon_lights', 'detail-moon-three')
    view('moonfall', 'detail-moon-front')
    key(6)
    aim('press_target')
    use()
    expect(shopHandEmpty=True, shopTarget=True, shopGrade='A')
    aim('press_dial')
    expect(shopChoice=0)
    use()
    expect(shopChoice=1)
    use()
    expect(shopChoice=0)
    aim('pull')
    capture('workshop-detail-grip')
    confirm()
    expect(shopPhase=4)
    view('press_view', 'press-infusion', 4)
    expect(shopPhase=0, shopGrade='S', shopTank=0, shopTarget=True)
    view('press_view', 'press-done')
    aim('press_target')
    use()
    expect(shopHandEmpty=False, shopTarget=False)
    # Fill all twelve sockets through the same donor port, including the upper turn.
    for slot in range(1, 5):
        key(slot)
        aim('press_donor')
        use()
        expect(shopDonor=True, shopHandEmpty=True)
        confirm()
        expect(shopPhase=3)
        expect(shopPhase=0, shopTank=3 * slot, shopDonor=False)
    view('moon_arc', 'detail-moon-full')
    view('crescent', 'detail-moon-charged')
    native_chat_command('time set midnight')
    view('moonfall', 'detail-moon-night')
    native_chat_command('time set noon')
    # Transfer the just-infused target to the forge and verify the grade survives.
    for style, (scene, name, grade) in enumerate([('transfer', 'cinderstamp', 'S'),
                                                  ('brassworks', 'brassworks', 'A'),
                                                  ('wraith', 'wraith', 'A')]):
        command('shop_' + scene)
        expect(shopScene='shop_' + scene, shopDesign=style, shopFormed=True)
        key(6)
        aim('target')
        use()
        expect(shopTarget=True, shopGrade=grade, shopTier=6, shopHandEmpty=True)
        key(7)
        aim('cup')
        use()
        expect(shopDonor=True, shopHandEmpty=True)
        aim('transfer_pull')
        confirm()
        expect(shopPhase=5)
        command('shop_spill')
        expect(shopScene='shop_spill', shopFormed=True)
        key('F1')
        with record_clip(qa, 'workshop-live-' + name):
            capture('workshop-' + name + '-active', .68)
            expect(shopPhase=0, shopDonor=False, shopGrade=grade, shopTier=3)
            time.sleep(.3)
        key('F1')
        aim('target')
        use()
        expect(shopTarget=False, shopHandEmpty=False)
    (qa/'result.json').write_text(json.dumps({
        'pass': True, 'scope': 'workshops', 'connector': 1, 'grade': 'A to S',
        'distillate': 3, 'tier': 'T6 to T3', 'walkedToSpindle': prepared, 'templeClimbed': prepared, 'shrineStyles': 3 if prepared else 0, 'layouts': 9, 'gallery': prepared, 'ironPress': 'A to S', 'guardianConnector': 1}))


def cinderstamp(qa, process, native_chat_command, command, expect, capture, wait_for):
    """Keep one forge and run the same upgrade, annulment and extraction as WorkshopProcessTests."""
    clips = []

    def use(where, slot=None):
        if slot:
            process('xdotool', 'key', str(slot))
        command(where)
        expect(shopScene=where, shopHit=True, shopHandCount=int(slot is not None))
        # Allow for the four-tick use cooldown, even during the half-speed takes.
        time.sleep(.7)
        process('xdotool', 'click', '3')
        # Keep the crosshair on the socket until the server acknowledges the click.
        expect(shopHandEmpty=slot is not None)

    def take(operation, view, tps, tick, choice, before, after):
        name = f'cinderstamp-{operation}-{tps}tps'
        camera = 'shop_cinder_' + view
        command(camera)
        loaded = dict(shopTargetCount=1, shopDonorCount=int(choice != 16), shopChoice=choice)
        expect(shopScene=camera, shopHudHidden=True, shopTps=tps, shopPhase=0, shopRolls=before,
               shopHandEmpty=True, **loaded)
        time.sleep(.5)
        with record_clip(qa, name, fps=24):
            time.sleep(.8)
            command('shop_cinder_confirm')
            # Annulment commits immediately. Donor operations keep both original stacks until idle.
            active = dict(shopPhase=5, shopRolls=after if choice == 16 else before, **loaded)
            expect(shopScene='shop_cinder_confirm', **active)
            remaining = 50 - tick + (2 if tps == 20 else 1)  # Allow for polling and presentation.
            wait_for(lambda s: s.get('shopPhase') == 5 and s['shopTicks'] <= remaining, name)
            capture(name, .025)
            expect(**active)
            result = dict(shopTier=3, shopGrade='A') if choice == 0 else {}
            expect(shopPhase=0, shopTicks=0, shopTargetCount=1, shopDonorCount=0, shopChoice=16,
                   shopRolls=after, **result)
            time.sleep(.85)
        use('shop_target')
        expect(shopTargetCount=0, shopDonorCount=0, shopHandCount=1, shopHandRolls=after)
        clips.append(dict(clip=name, choice=choice, rollsCollected=after))
        print(f'{name} complete', flush=True)

    process('xdotool', 'key', 'Escape')
    expect(screen='InGame')
    native_chat_command('time set noon')
    command('shop_cinder')
    expect(shopScene='shop_cinder', shopKind='TRANSFER', shopFormed=True, shopLayout=1, shopDesign=0)
    process('xdotool', 'key', 'F1')
    try:
        for slot, view, tick in ((1, 'view', 18), (3, 'oblique', 30), (5, 'side', 39)):
            use('shop_target', slot)
            expect(shopTargetCount=1, shopTier=6, shopGrade='A', shopHandEmpty=True)
            use('shop_cup', slot + 1)
            expect(shopDonorCount=1, shopHandEmpty=True)
            take('upgrade' if slot == 1 else view, view, 20 if slot == 1 else 10, tick, 0, 2, 2)
        use('shop_target', 6)
        take('annul', 'view', 20, 21, 16, 2, 1)
        use('shop_target', 6)
        expect(shopTargetCount=1, shopRolls=1, shopHandEmpty=True)
        use('shop_cup', 7)
        # Which modifier was randomly removed determines the matching donor index.
        choice = expect(shopDonorCount=1, shopHandEmpty=True)['shopChoice']
        if choice not in (8, 9):
            raise AssertionError(f'Expected an extraction, got choice {choice}')
        take('extract', 'view', 20, 38, choice, 1, 2)
    finally:
        process('xdotool', 'key', 'F1')
    (qa / 'result.json').write_text(json.dumps({
        'pass': True, 'scope': 'cinderstamp', 'tier': 'T6 to T3', 'takes': clips}, indent=2))


def previews(qa, process):
    # Keep the original full-colour PNGs with the video. The smaller workflow preview
    # artifact has a 32 MiB review limit. Preserve both angles and the details at native resolution.
    originals = qa / 'full-size'
    originals.mkdir(exist_ok=True)
    for shot in sorted((qa / 'captures').glob('workshop-*.png')):
        if (shot.name.endswith(('-1.png', '-2.png')) or
                shot.name.startswith('workshop-detail-') or shot.name in (
                'workshop-temple-bloom.png', 'workshop-temple-roots.png',
                'workshop-temple-release.png', 'workshop-temple-loaded.png',
                'workshop-temple-stairlight.png', 'workshop-temple-heartlight.png', 'workshop-temple-night.png')):
            continue
        original = shot.replace(originals / shot.name)
        process('convert', str(original), '-resize', '800x450', '+dither', '-colors', '256',
                'PNG8:' + str(shot))


def moon_reentry(qa, use, command, expect, capture, wait_for):
    """Miss idle on a single loaded controller between a three- and a two-measure infusion."""
    name = 'moonfall-reentry'
    # Two bridge donors supply six. A third bridge as target takes one for D to C.
    for slot, bank in ((1, 0), (2, 3)):
        use('shop_press_donor', slot)
        expect(shopHandEmpty=True, shopDonor=True, shopTank=bank)
        command('shop_moon_confirm')
        expect(shopPhase=3, shopTank=bank)
        expect(shopPhase=0, shopTank=bank + 3, shopDonor=False)
    use('shop_press_target', 3)
    expect(shopHandEmpty=True, shopTarget=True, shopGrade='D')
    command('shop_moon_confirm')
    expect(shopPhase=4, shopTank=6)
    expect(shopPhase=0, shopTank=5, shopGrade='C')
    use('shop_press_target')
    expect(shopTarget=False, shopHandGrade='C')

    command('shop_moon_slow')
    expect(shopScene='shop_moon_slow', shopTps=10)
    use('shop_press_target', 9)
    expect(shopHandEmpty=True, shopTarget=True, shopChoice=0, shopGrade='A', moonSecondGrade='B')
    command('shop_moon_pool')
    start = expect(shopScene='shop_moon_pool', moonVisible=True, shopPhase=0, shopTank=5)
    same = dict(moonController=start['moonController'], moonRenderer=start['moonRenderer'],
                shopTps=10, shopHudHidden=True, shopFormed=True, shopTarget=True, shopTier=6)
    second = dict(same, shopChoice=1, shopGrade='S', moonSecondGrade='B', shopTank=2)
    with record_clip(qa, name, fps=24):
        time.sleep(.6)
        command('shop_moon_confirm')
        expect(shopPhase=4, shopChoice=0, shopTank=5, moonVisible=True, **same)
        wait_for(lambda s: s.get('shopPhase') == 4 and s['shopTicks'] <= 26, 'first infusion')
        capture(name + '-three', 0)
        command('shop_moon_away')
        expect(shopScene='shop_moon_away', moonVisible=False, shopPhase=4, shopTank=5, **same)
        expect(moonVisible=False, shopPhase=0, **second)
        capture(name + '-idle-away', .2)
        # The same tip now offers only Fortune B to A. Start it without turning towards the still.
        command('shop_moon_confirm')
        expect(moonVisible=False, shopPhase=4, **second)
        command('shop_moon_pool')
        back = expect(shopScene='shop_moon_pool', moonVisible=True, shopPhase=4, **second)
        assert back['shopTicks'] > 43, 'Return before tick 17, when a stale third measure would leave'
        capture(name + '-back', 0)
        wait_for(lambda s: s.get('shopPhase') == 4 and s['shopTicks'] <= 22, 'two-measure landing')
        capture(name + '-two', 0)
        expect(moonVisible=True, shopPhase=4, **second)
        expect(moonVisible=True, shopPhase=0, shopTank=0, shopGrade='S', moonSecondGrade='A', **same)
        capture(name + '-empty', .7)
    use('shop_press_target')
    expect(shopTarget=False, shopHandGrade='S', moonSecondGrade='A', shopTank=0)
    (qa / 'result.json').write_text(json.dumps({
        'pass': True, 'scope': 'moon_reentry', 'tank': [0, 3, 6, 5, 2, 0],
        'ticksRemainingOnReturn': back['shopTicks'], 'gradesCollected': ['S', 'A']}, indent=2))


def moonfall(qa, process, native_chat_command, command, expect, capture, wait_for):
    """Record the whole operation at playing distance first, then check contact at half speed."""
    balances = []
    rates = []

    def use(where, slot=None):
        if slot:
            process('xdotool', 'key', str(slot))
        command(where)
        expect(shopScene=where, shopHit=True)
        time.sleep(.5)
        process('xdotool', 'click', '3')

    def take(view, phase, camera, ticks, loaded, finished):
        name = 'moonfall-' + ('distill' if phase == 3 else 'infuse') + '-' + view
        tps = 20 if view in ('20tps', 'night') else 10
        command(camera)
        expect(shopScene=camera, shopHudHidden=True, shopTps=tps, shopPhase=0, **loaded)
        time.sleep(.5)
        with record_clip(qa, name, fps=24):
            time.sleep(.8)
            command('shop_moon_confirm')
            expect(shopScene='shop_moon_confirm', shopPhase=phase, **loaded)
            wait_for(lambda s: s.get('shopPhase') == phase and s['shopTicks'] <= ticks, name)
            capture(name, .025)
            expect(shopPhase=phase, **loaded)
            result = expect(shopPhase=0, shopTicks=0, shopHudHidden=True, **finished)
            balances.append(result['shopTank'])
            time.sleep(1)
        print(f'{name} complete', flush=True)

    process('xdotool', 'key', 'Escape')
    expect(screen='InGame')
    native_chat_command('time set noon')
    command('shop_press')
    expect(shopScene='shop_press', shopFormed=False, shopKind='STILL')
    use('shop_press_gap', 8)
    formed = expect(shopFormed=True, shopHandEmpty=True, shopLayout=1, shopDesign=2)
    balances.append(formed['shopTank'])
    process('xdotool', 'key', 'F1')
    try:
        if os.environ.get('CLIENT_QA_SCOPE') == 'moon_reentry':
            return moon_reentry(qa, use, command, expect, capture, wait_for)
        for view, setup, donor, target, tray, pool in (
                ('20tps', None, 5, 6, 'shop_press_view', 'shop_press_view'),
                ('10tps', 'shop_moon_slow', 1, 9, 'shop_moon_tray', 'shop_moon_pool'),
                ('contact', 'shop_moon_contact', 2, 8, 'shop_moon_lens', 'shop_moon_drop'),
                ('night', 'shop_moon_full', 1, 2, 'shop_moonfall', 'shop_moonfall')):
            if setup:
                command(setup)
                expect(shopScene=setup, shopTps=20 if view == 'night' else 10)
            empty = expect(shopTank=0, shopDonor=False, shopTarget=False)
            rates.append(empty['shopTps'])
            bank = 0
            if view == 'night':
                # Fill the lower nine sockets through the donor port first.
                for slot in (3, 4, 7):
                    use('shop_press_donor', slot)
                    expect(shopDonor=True, shopHandEmpty=True)
                    command('shop_moon_confirm')
                    expect(shopPhase=3, shopTank=bank)
                    bank += 3
                    stored = expect(shopPhase=0, shopTank=bank, shopDonor=False)
                    balances.append(stored['shopTank'])
                process('xdotool', 'key', 'F1')
                native_chat_command('time set midnight')
                process('xdotool', 'key', 'F1')
            use('shop_press_donor', donor)
            expect(shopHandEmpty=True, shopDonor=True)
            take(view, 3, tray, 64 if view == 'contact' else 28,
                 dict(shopTank=bank, shopDonor=True, shopTarget=False),
                 dict(shopTank=bank+3, shopDonor=False, shopTarget=False))
            use('shop_press_target', target)
            expect(shopHandEmpty=True, shopTarget=True, shopGrade='A', shopChoice=0)
            take(view, 4, pool, 8 if view == 'contact' else 31,
                 dict(shopTank=bank+3, shopDonor=False, shopTarget=True, shopGrade='A'),
                 dict(shopTank=bank, shopDonor=False, shopTarget=True, shopGrade='S', shopTier=6))
            use('shop_press_target')
            expect(shopHandGrade='S', shopTarget=False, shopTank=bank)
    finally:
        process('xdotool', 'key', 'F1')
    (qa / 'result.json').write_text(json.dumps({
        'pass': True, 'scope': 'moonfall', 'tps': rates, 'tank': balances,
        'donorConsumed': True, 'targetCollected': 'S', 'grade': 'A to S'}, indent=2))
