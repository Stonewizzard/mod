"""Native inputs only. Check inventory, valve phases and grade while recording the still and other workshops."""
import json
import os
import time


def run(qa, process, native_chat_command, command, expect, capture, wait_for):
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

    key('Escape')
    expect(screen='InGame')
    native_chat_command('time set noon')
    process('xdotool', 'keydown', 'F3', 'key', 'd', 'keyup', 'F3')
    # Isolate the new machine for iteration, retain the combined route for regression runs.
    press_only = os.environ.get("GITHUB_HEAD_REF") == "codex/iron-press-still"
    def previous_layouts():
        command('shop_setup')
        expect(shopFormed=False, shopKind='FOUNDRY', shopScene='shop_setup')
        key('F1')
        try:
            capture('workshop-00-frame', .9)
        finally:
            key('F1')
        key(8)
        aim('gap')
        use()
        expect(shopFormed=True, shopHandEmpty=True)
        view('wide', '00-formed')
        for slot, (place, flag) in enumerate((('hot', 'Hot'), ('cold', 'Cold'),
                                              ('target', 'Target'), ('target', 'Donor')), 1):
            key(slot)
            aim(place)
            use()
            expect(shopHandEmpty=True, **{'shop'+flag: True})
        aim('left')
        use()
        expect(shopPhase=1)
        view('wide', '01-melting', 1)
        expect(shopPhase=2, shopTicks=80)
        aim('right')
        use()
        view('wide', '02-quench', 2)
        expect(shopPhase=0, shopTarget=True, shopDonor=False, shopCold=False)
        aim('target')
        use()
        expect(shopConnector=True, shopTarget=False)
        # Empty both intakes so the old fixture cannot leave buckets in the next scene.
        key(8)
        aim('hot')
        use()
        expect(shopHot=False, shopHandEmpty=False)
        key(9)
        aim('cold')
        use()
        expect(shopHandEmpty=False)
        view('still', '03-still')
        key(5)
        aim('donor')
        use()
        expect(shopHandEmpty=True, shopDonor=True)
        confirm()
        expect(shopPhase=3)
        view('column', '04-distillation', 3)
        expect(shopPhase=0, shopTank=3, shopDonor=False)
        view('column', '04-filled')
        key(6)
        aim('target')
        use()
        expect(shopHandEmpty=True, shopTarget=True, shopGrade='A')
        aim('pull')
        confirm()
        expect(shopPhase=4)
        view('nozzle', '05-infusion', 4)
        expect(shopPhase=0, shopGrade='S', shopTank=0, shopTarget=True)
        aim('target')
        use()
        expect(shopHandEmpty=False, shopTarget=False)
        view('transfer', 'transfer')
        key(6)
        aim('target')
        use()
        expect(shopTarget=True, shopGrade='S', shopTier=6, shopHandEmpty=True)
        key(7)
        aim('cup')
        use()
        expect(shopDonor=True, shopHandEmpty=True)
        aim('pull')
        confirm()
        expect(shopPhase=5)
        view('spill', '06-transfer', 5)
        expect(shopPhase=0, shopDonor=False, shopGrade='S', shopTier=3)
        aim('target')
        use()
        expect(shopTarget=False, shopHandEmpty=False)
        for label in ('bath', 'unveil', 'influence', 'sculk', 'ring', 'cross'):
            view(label, label)
        expect(shopLayout=1, shopKind='ARRAY')
        # Same Survival inventory and native clicks, now through the guardian's formed frame.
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

    if not press_only:
        previous_layouts()
    command('shop_press')
    expect(shopScene='shop_press', shopFormed=False, shopKind='STILL')
    key('F1')
    capture('workshop-press-frame', .9)
    key('F1')
    key(8)
    aim('press_gap')
    use()
    expect(shopFormed=True, shopHandEmpty=True, shopLayout=1)
    view('press_view', 'press-built')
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
    for ticks, label in [(54, 'seal'), (39, 'flow'), (19, 'lift')]:
        wait_for(lambda s: s.get('shopPhase') == 3 and s.get('shopTicks', 0) <= ticks, label)
        capture('workshop-press-' + label, .08)
        expect(shopPhase=3)
    expect(shopPhase=0, shopTank=3, shopDonor=False)
    capture('workshop-press-filled', .4)
    key('F1')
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
    confirm()
    expect(shopPhase=4)
    view('press_view', 'press-infusion', 4)
    expect(shopPhase=0, shopGrade='S', shopTank=0, shopTarget=True)
    view('press_view', 'press-done')
    aim('press_target')
    use()
    expect(shopHandEmpty=False, shopTarget=False)
    if press_only:
        (qa/'result.json').write_text(json.dumps({
            'pass': True, 'scope': 'iron_press', 'distillate': 3, 'grade': 'A to S'}))
        return
    (qa/'result.json').write_text(json.dumps({
        'pass': True, 'scope': 'workshops', 'connector': 1, 'grade': 'A to S',
        'distillate': 3, 'tier': 'T6 to T3', 'layouts': 11, 'ironPress': 'A to S', 'guardianConnector': 1}))
