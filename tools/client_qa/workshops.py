"""Check live workshop operations from fixed cameras and through native player inputs."""
from contextlib import contextmanager
import json
import os
import subprocess
import time


@contextmanager
def record_clip(qa, name='workshop-temple', fps=12):
    """Record the live window during an interaction, without replaying the whole session."""
    video = qa / 'captures' / (name + '.mp4')
    with subprocess.Popen(['ffmpeg', '-loglevel', 'error', '-f', 'x11grab',
                           '-video_size', '1280x720', '-framerate', str(fps), '-i', os.environ['DISPLAY'],
                           '-c:v', 'libx264', '-preset', 'veryfast', '-crf', '21',
                           '-pix_fmt', 'yuv420p', '-movflags', '+faststart', '-y', str(video)],
                          stdin=subprocess.PIPE) as recorder:
        try:
            yield
        finally:
            recorder.communicate(b'q')
    if recorder.returncode != 0:
        raise RuntimeError('Could not save ' + name)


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
                    # Keep the camera fixed while the integrated server runs the operation.
                    with record_clip(qa, f'workshop-live-{number}{letter}'):
                        time.sleep(.45)
                        command('shop_gallery_cycle')
                        expect(shopScene='shop_gallery_cycle', shopPhase={8: 1, 9: 2}.get(number, 5))
                        expect(shopPhase=0)
                        time.sleep(.25)
                    if number != 8:
                        command('shop_gallery_cycle')
                        expect(shopTarget=False, shopPhase=0)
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


def run(qa, process, native_chat_command, command, expect, capture, wait_for, prepared=False):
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
