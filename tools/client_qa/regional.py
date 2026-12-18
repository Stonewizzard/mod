"""Exercise all three deposits with Survival inputs and compare exact previews with actual cuts."""
import base64
import json
import os
import subprocess
import time


def run(qa, process, native_chat_command, command, expect, capture, wait_for, *, in_game=False):
    def key(k):
        process('xdotool', 'key', str(k))

    def use():
        time.sleep(.31)
        process('xdotool', 'click', '3')

    def clean(label):
        key('F1')
        capture('regional-' + label, .36)
        key('F1')

    def cindercoil(prepared, released):
        # Change the selected slot while sliding, then retry with the same animal
        # and the same stack. Only the real player click can start an attempt.
        command('regional_coil')
        key(7)
        photos = []

        def photo(label, frame, phase, hold=0, *, paid=False, cursor=False):
            fungus = 1 if paid else 2
            cells = released if paid else prepared
            aim = dict(fieldFace='WEST', fieldHit=11 * 16 + 8 * 256) if cursor else {}
            s = expect(coilFrame=frame, coilPhase=phase, coilHold=hold, coilFungus=fungus,
                       broodMain=0 if label == 'interrupted' else fungus, broodOff=0,
                       broodPlantable=True, fieldCondition=100, fieldCuts=len(cells), **aim)
            assert set(s['fieldCutCells']) == cells, label
            capture('cindercoil-' + label, .55)
            if label in ('hook', 'squeeze', 'vent', 'uncurl'):
                clean('cindercoil-' + label)
            record = dict(label=label, frame=frame, phase=phase, hold=hold,
                          x=round(s['coilX'], 4), fungus=fungus, cuts=len(cells))
            photos.append(record)
            print('CINDERCOIL_FRAME', record, flush=True)
            return record['x']

        photo('before', 0, 'IDLE')
        command('regional_coil_aim')
        photo('cursor', 0, 'IDLE', cursor=True)
        use()
        expect(coilFrame=1, coilPhase='APPROACH')
        command('regional_coil_wide')
        photo('approach', 1, 'APPROACH')
        key(9)
        expect(fieldHeld='empty', coilFungus=2)
        command('regional_resume')
        photo('interrupted', 2, 'IDLE')
        command('regional_coil_aim')
        key(7)
        photo('retry-cursor', 2, 'IDLE', cursor=True)
        command('regional_resume')
        use()
        expect(coilFrame=3, coilPhase='APPROACH')
        command('regional_coil_wide')
        photo('retry', 3, 'APPROACH')
        command('regional_coil_close')
        for frame, label, ticks in ((4, 'hook', 10), (5, 'squeeze', 35), (6, 'before-payment', 43)):
            command('regional_resume')
            photo(label, frame, 'CONTACT', ticks)
        command('regional_resume')
        photo('vent', 7, 'RETURN', paid=True)
        command('regional_coil_wide')
        command('regional_resume')
        photo('uncurl', 8, 'RETURN', paid=True)
        command('regional_resume')
        home = photo('return', 9, 'IDLE', paid=True)
        # The retried slide goes home to its own start, half a block from spawn.
        assert abs(home + 2.5) < .03, photos
        command('regional_coil_done')
        key(9)
        expect(fieldHeld='empty', broodMain=0, broodPlantable=False)
        print('CINDERCOIL_PASS', len(released), flush=True)
        return photos

    if not in_game:
        key('Escape')
    expect(screen='InGame')
    native_chat_command('time set noon')
    process('xdotool', 'keydown', 'F3', 'key', 'd', 'keyup', 'F3')
    command('regional_fixture')
    expect(fieldHeld='find')
    tests = [('desert', 5, 2), ('eroded', 4, 1), ('wooded', 5, 2)]
    for number, (name, _, _) in enumerate(tests, 1):
        key(number)
        command('regional_' + name)
        expect(fieldHeld='find', fieldFloor=True)
        use()
        expect(fieldHeld='empty', fieldVariant=name.upper(), fieldCuts=0, fieldCondition=100)
    command('regional_gallery')
    clean('intact')
    counts = {}
    for name, slot, role in tests:
        command('regional_' + name)
        expect(fieldVariant=name.upper())
        command('regional_view')
        clean(name)
        if name == 'eroded':
            command('regional_tower')
            key(slot)
            expect(fieldRole=1, fieldReady=True, fieldPreview=9)
            capture('regional-spire', .33)
            use()
            expect(fieldCuts=9, fieldCondition=100)
            counts['tower'] = 9
            time.sleep(3.4)  # Clear the previous stroke feedback before sighting the lane.
        command('regional_face')
        key(slot)
        s = expect(fieldRole=role, fieldVariant=name.upper(), fieldReady=True, fieldRisk=0)
        if name == 'eroded':
            s = wait_for(lambda t: t.get('fieldPreview', 0) > 9, 'deeper seam between spires')
        assert s['fieldPreview'] > 0, s
        capture('regional-' + name + '-aim', .3)
        use()
        counts[name] = s['fieldPreview']
        expect(fieldCuts=counts[name] + (9 if name == "eroded" else 0), fieldCondition=100)
        key(9)
        command('regional_view')
        clean(name + '-open')
    command('regional_face')
    key(6)
    s = expect(fieldLock=True, fieldPull=True, fieldRole=3, fieldPreview=0, fieldReady=True)
    use()
    capture('regional-refusal')
    expect(fieldLock=True, fieldReady=True, fieldCondition=100, fieldCuts=counts['wooded'])
    command('regional_gallery')
    clean('worked')
    command('regional_place')
    # Allow the new iron ingot's recipe and advancement toasts to clear first.
    time.sleep(7)
    process('xdotool', 'keydown', 'F3', 'key', 'd', 'keyup', 'F3')
    shells = ['excavation_specimen', 'hardened_geode', 'banded_geode',
              'spired_geode', 'rippled_geode', 'mossy_geode']
    names = []
    for number, model in enumerate(shells, 1):
        key(number)
        held = expect(fieldHeld='find', fieldModel='examplemod:' + model)
        names.append(held['fieldName'])
        capture('geode-' + model, .5)
    assert len(set(names)) == 6 and all(name.endswith('Ancient Geode') for name in names), names
    key('f')
    key(8)
    expect(fieldModel='minecraft:iron_ingot')
    capture('geode-iron', .6)
    groups = [
        ('salt', 'shale', 'mica'),
        ('faulted', 'frostbound', 'riverbed'),
        ('amber', 'basalt', 'cinder'),
        ('whispering', 'brood', 'mirror'),
        ('orbit', 'void', 'starfall'),
        ('reeded', 'coral', 'honeycomb'),
        ('tufa', 'dripstone', 'bog'),
        ('petrified', 'fulgurite', 'lodestone'),
        ('mycelial',),
    ]
    for group, trio in enumerate(groups, 1):
        command('regional_batch')
        for number, (name, position) in enumerate(zip(trio, ['left', 'center', 'right']), 1):
            key(number)
            command('regional_' + position)
            held = expect(fieldHeld='find', fieldModel='examplemod:' + name + '_geode', fieldFloor=True)
            names.append(held['fieldName'])
            use()
            expect(fieldVariant=name.upper(), fieldCuts=0, fieldCondition=100)
        command('regional_trio' if len(trio) == 3 else 'regional_view')
        clean('trio-' + str(group))
        key(1)
        expect(fieldModel='examplemod:' + trio[0] + '_geode')
        if group in (1, 3, 6):
            capture('regional-held-' + str(group))
        if group == 2:
            command('regional_center')
            command('regional_face')
            key(4)
            s = expect(fieldRole=1, fieldVariant='FROSTBOUND', fieldReady=True, fieldRisk=0)
            assert s['fieldPreview'] > 50, s
            capture('regional-frost-aim')
            use()
            counts['frostbound'] = s['fieldPreview']
            expect(fieldCuts=counts['frostbound'], fieldCondition=100)
            command('regional_view')
            clean('frost-vent')
            time.sleep(3.4)
            command('regional_left')
            key(6)
            total = 0
            for side, hit in [('north', 7 + 15 * 16 + 4 * 256), ('south', 8 + 15 * 16 + 11 * 256)]:
                command('regional_fault_' + side)
                s = expect(fieldRole=3, fieldVariant='FAULTED', fieldReady=True, fieldFace='UP',
                           fieldHit=hit, fieldRisk=0, fieldCuts=total)
                expected = (514, 518, 522) if side == 'north' else (459,)
                assert s['fieldPreview'] in expected, s
                capture('regional-fault-' + side, .4)
                counts['fault-' + side] = s['fieldPreview']
                total += s['fieldPreview']
                use()
                expect(fieldCuts=total, fieldCondition=100)
                time.sleep(3.4)
            key(9)
            expect(fieldHeld='empty')
            command('regional_view')
            clean('fault-open')
            command('regional_right')
            state = expect(fieldVariant='RIVERBED', fieldCuts=0, fieldCondition=100)
            clean('river-before')
            key(5)
            river = {'pose': state['fieldPose'], 'targets': {}}
            east = state['fieldPose'] == 'UPRIGHT'
            wide, point = (13, 2) if east else (2, 13)
            total = 0
            for label, x, z, y, cells in [('point', point, 1, 12, 62),
                                          ('wide', wide, 1, 12, 190),
                                          ('next', wide, 9, 14, 418)]:
                side = 'east' if x == 13 else 'west'
                command('regional_river_' + ('next_' if label == 'next' else '') + side)
                s = expect(fieldRole=2, fieldVariant='RIVERBED', fieldReady=True, fieldFace='UP',
                           fieldHit=x + y * 16 + z * 256, fieldRisk=0, fieldCuts=total,
                           fieldPreview=cells)
                river['targets'][label] = {'hit': s['fieldHit'], 'preview': s['fieldPreview'],
                                           'cutsBefore': s['fieldCuts']}
                capture('regional-river-' + label, .4)
                if label == 'point':
                    continue
                use()
                total += cells
                expect(fieldCuts=total, fieldCondition=100)
                counts['river-' + label] = cells
                time.sleep(3.4)
            key(9)
            expect(fieldHeld='empty')
            command('regional_view')
            clean('river-open')
        if group == 3:
            command('regional_left')
            masks = {}

            def brush_amber(order, prefix):
                route = {}
                key(9)
                expect(fieldHeld='empty', fieldVariant='AMBER', fieldCuts=0, fieldCondition=100)
                command('regional_top')
                clean(prefix + 'before')
                command('regional_view')
                clean(prefix + 'before-view')
                for index, side in enumerate(order):
                    hit = 2035 if side == 'w' else 2043
                    key(5)
                    command('regional_resin_' + side)
                    s = expect(fieldRole=2, fieldVariant='AMBER', fieldReady=True, fieldFace='UP',
                               fieldHit=hit, fieldRisk=0, fieldCuts=index * 60, fieldPreview=60)
                    capture('regional-' + prefix + side + '-aim', .4)
                    before = set(s['fieldCutCells'])
                    preview = set(s['fieldPreviewCells'])
                    assert len(preview) == 60 and before.isdisjoint(preview), s
                    # The chamfer removes both end rows from the upper ridge only.
                    columns = (3, 4) if side == 'w' else (11, 12)
                    expected_band = {x + 16 * y + 256 * z for x in columns for y in (14, 15)
                                     for z in (range(16) if y == 14 else range(1, 15))}
                    assert preview == expected_band, (side, preview ^ expected_band)
                    use()
                    after = expect(fieldVariant='AMBER', fieldCuts=(index + 1) * 60, fieldCondition=100)
                    assert set(after['fieldCutCells']) == before | preview, (s, after)
                    if index == 0:
                        capture('regional-' + prefix + side + '-hint', .12)
                    if side in masks:
                        assert masks[side] == preview, (side, order, preview)
                    masks[side] = preview
                    route[side] = [hit, s['fieldPreview'], after['fieldCuts']]
                    key(9)
                    expect(fieldHeld='empty')
                    command('regional_top')
                    clean(prefix + side + '-top')
                    command('regional_view')
                    clean(prefix + side + '-view')
                print('AMBER_ORDER', order, route, flush=True)
                return route

            amber = brush_amber('we', 'amber-')
            def expected_release(state):
                # Each placement rolls its own interior. Peel only this specimen's
                # rock in the top four rows or the ends of the two brushed bands.
                result = set(state['fieldCutCells'])
                for cell in state['sapRock']:
                    x, y, z = cell % 16, cell // 16 % 16, cell // 256
                    if y >= 12 or (x in (3, 4, 11, 12) and (z <= 2 or z >= 13)):
                        result.add(cell)
                assert len(result) > 120
                return result

            # Run the first order at normal speed for the session video.
            command('regional_continuous')
            key(7)
            first_mask = expected_release(expect(sapFrame=-1, sapHoney=2, fieldName='Honeycomb', fieldCuts=120))
            key('f')
            expect(fieldHeld='empty', sapOffhand=2)
            time.sleep(.5)
            use()
            command('regional_wide')
            key('F1')
            live = wait_for(lambda s: s.get('sapOffhand') == 1 and s.get('fieldCuts', 0) > 120
                            and not s.get('sapFlying') and s.get('sapPull') == 0
                            and abs(s.get('sapX', 0) - 2.5) < .02, 'Sapwing paid and back on the log')
            assert set(live['fieldCutCells']) == first_mask and live['fieldCondition'] == 100, live
            capture('sapwing-continuous-return', .3)
            key('F1')
            key('f')
            expect(sapHoney=1, sapOffhand=0)
            command('regional_done')
            print('SAPWING_CONTINUOUS', live['fieldCuts'], live['fieldCondition'], flush=True)
            key(1)
            command('regional_amber_reset')
            expect(fieldHeld='find', fieldModel='examplemod:amber_geode', fieldFloor=True)
            use()
            expect(fieldVariant='AMBER', fieldCuts=0, fieldCondition=100)
            amber_reverse = brush_amber('ew', 'amber-reverse-')
            print('AMBER_ROUTE', amber, amber_reverse, flush=True)
            command('regional_sapwing')
            key(7)
            start = expect(sapFrame=0, sapHoney=2, fieldName='Honeycomb', fieldCuts=120)
            retry_mask = expected_release(start)
            assert start.get('fieldHit', -1) >= 0, start
            capture('sapwing-invite-cursor', .6)
            use()
            trip = []

            def photo(frame, label, pull, *, wide=False, paid=False):
                s = expect(sapFrame=frame, sapPull=pull, sapHoney=1 if paid else 2, fieldCondition=100)
                assert set(s['fieldCutCells']) == (retry_mask if paid else set(start['fieldCutCells'])), label
                command('regional_wide' if wide else 'regional_threads' if paid else 'regional_close')
                key('F1')
                capture('sapwing-' + label, .55)
                key('F1')
                if frame in (2, 5, 6):
                    command('regional_threads')
                    key('F1')
                    capture('sapwing-' + label + '-high', .45)
                    key('F1')
                trip.append([label, frame, pull, s['fieldCuts'], s['sapHoney']])
                print('SAPWING_FRAME', trip[-1], flush=True)

            photo(1, 'before-interruption', 7)
            key(9)
            expect(fieldHeld='empty')
            command('regional_resume')
            photo(2, 'interrupted', 0)
            command('regional_resume')
            photo(3, 'reset', 0, wide=True)
            command('regional_sapwing_aim')
            key(7)
            expect(fieldName='Honeycomb', fieldCuts=120)
            capture('sapwing-retry-cursor', .45)
            command('regional_resume')
            use()
            photo(4, 'retry', 0, wide=True)
            command('regional_resume')
            photo(5, 'west-pull', 4)
            command('regional_resume')
            photo(6, 'east-pull', 9)
            command('regional_resume')
            photo(7, 'release', 10, paid=True)
            command('regional_resume')
            photo(8, 'return', 0, wide=True, paid=True)
            assert trip[-1][3] == trip[-2][3] == len(retry_mask), trip
            print('SAPWING_PASS', trip, flush=True)
            command('regional_done')
            key(9)
            command('regional_right')
            expect(fieldVariant='CINDER', fieldCuts=0, fieldCondition=100)
            command('regional_view')
            clean('cinder-before')
            total = 0
            cinder = {}
            for stage, slot, role, x, y, cells in [('rim', 6, 3, 2, 15, 120),
                                                   ('floor', 4, 1, 6, 12, 126),
                                                   ('cooled', 6, 3, 13, 15, 246)]:
                key(slot)
                command('regional_cinder_' + stage)
                s = expect(fieldRole=role, fieldVariant='CINDER', fieldReady=True, fieldFace='UP',
                           fieldHit=x + y * 16 + 8 * 256, fieldRisk=0, fieldCuts=total,
                           fieldPreview=cells)
                cinder[stage] = {'hit': s['fieldHit'], 'preview': s['fieldPreview'],
                                 'cutsBefore': total}
                capture('regional-cinder-' + stage, .4)
                use()
                total += cells
                expect(fieldCuts=total, fieldCondition=100)
                counts['cinder-' + stage] = cells
                time.sleep(3.4)
                key(9)
                expect(fieldHeld='empty')
                command('regional_view')
                clean('cinder-after-' + stage)
        if group in (4, 7, 8):
            time.sleep(3.4)  # Clear the third specimen's placement hint before the cursor view.
        if group == 4:
            command('regional_center')
            command('regional_brood_stripe')
            key(4)
            expect(fieldRole=1, fieldVariant='BROOD', fieldReady=True, fieldPreview=0,
                   fieldHit=9 + 12 * 16 + 3 * 256, fieldFace='UP', fieldRisk=0, fieldCuts=0)
            capture('regional-brood-stripe', .4)
            use()
            capture('regional-brood-stripe-response', .5)
            expect(fieldVariant='BROOD', fieldCuts=0, fieldCondition=100, fieldReady=True)
            time.sleep(3.4)
            brood = {}
            # The two Creative routes keep their no-helper refusals and shortcuts.
            # Drill a third, independently rolled shell for the live Survival invitation.
            for opened, x, prefix in (('west', 0, 'brood'), ('east', 15, 'brood-east-first'),
                                      ('west', 0, 'brood-live')):
                if prefix != 'brood':
                    command('regional_brood_reset')
                    key(2)
                    expect(fieldHeld='find', fieldModel='examplemod:brood_geode', fieldFloor=True)
                    use()
                    expect(fieldVariant='BROOD', fieldCuts=0, fieldCondition=100)
                    time.sleep(3.4)
                    key(4)
                command('regional_top')
                s = expect(fieldRole=1, fieldVariant='BROOD', fieldReady=True, fieldPreview=16,
                           fieldHit=8 + 12 * 16 + 8 * 256, fieldFace='UP', fieldRisk=0, fieldCuts=0)
                capture('regional-' + prefix + '-center', .4)
                center = set(s['fieldPreviewCells'])
                use()
                drilled = expect(fieldVariant='BROOD', fieldCuts=16, fieldCondition=100)
                assert set(drilled['fieldCutCells']) == center
                counts['brood'] = len(center)
                capture('regional-' + prefix + '-drilled', .5)
                key(9)
                expect(fieldHeld='empty')
                command('regional_view')
                capture('regional-' + prefix + '-ready')
                command('regional_brood_' + opened)
                expect(fieldHeld='empty', fieldVariant='BROOD', fieldFace=opened.upper(),
                       fieldHit=x + 11 * 16 + 8 * 256, fieldCuts=16, fieldCondition=100)
                capture('regional-' + prefix + '-closed-lip', .4)
                use()
                capture('regional-' + prefix + '-center-only', .5)
                refused = expect(fieldVariant='BROOD', fieldCuts=16, fieldCondition=100)
                assert set(refused['fieldCutCells']) == center
                time.sleep(3.4)
                command('regional_brood_mouth' if x == 0 else 'regional_brood_mouth_east')
                key(4)
                s = expect(fieldVariant='BROOD', fieldRole=1, fieldFace=opened.upper(), fieldReady=True,
                           fieldHit=x + 12 * 16 + 8 * 256, fieldPreview=48, fieldRisk=0, fieldCuts=16)
                capture('regional-' + prefix + '-mouth', .4)
                prepared = center | set(s['fieldPreviewCells'])
                use()
                after = expect(fieldVariant='BROOD', fieldCuts=64, fieldCondition=100)
                assert set(after['fieldCutCells']) == prepared
                counts['brood' + opened.title()] = s['fieldPreview']
                # Preserve the find and lower core. Each sample has its own rock mask.
                expected = prepared.copy()
                for cell in after['broodRock']:
                    cx, cy, cz = cell % 16, cell // 16 % 16, cell // 256
                    if cy >= 12 or (cy >= 4 and (cx < 2 or cx >= 14 or cz < 2 or cz >= 14)):
                        expected.add(cell)
                assert len(expected) > 416
                key(9)
                time.sleep(3.4)  # Let the drill prompt expire before testing the sealed side.
                command('regional_view')
                capture('regional-' + prefix + '-prepared', .5)
                if prefix == 'brood-live':
                    coil = cindercoil(prepared, expected)
                    continue
                command('regional_offer_' + opened)
                if opened == 'west':
                    key(7)
                offer = dict(fieldVariant='BROOD', fieldFace=opened.upper(), fieldCuts=64,
                             fieldHit=x + 11 * 16 + 8 * 256, fieldCondition=100, broodPlantable=True, broodCooldown=False,
                             broodMain=2 if x == 0 else 0, broodOff=0 if x == 0 else 2,
                             fieldHeld='tool' if x == 0 else 'empty')
                before_offer = expect(**offer)
                assert set(before_offer['fieldCutCells']) == prepared
                capture('regional-' + prefix + '-offer', .5)
                use()
                expect(**offer)
                capture('regional-' + prefix + '-refused', .65)
                refused = expect(**offer)
                assert set(refused['fieldCutCells']) == prepared
                print('BROOD_OFFER', opened, offer, 'unchanged cells', len(prepared), flush=True)
                command('regional_offer_clear')
                key(9)
                expect(fieldHeld='empty', broodMain=0, broodOff=0, broodPlantable=False)
                time.sleep(3.4)
                closed = 'east' if opened == 'west' else 'west'
                for side, edge in ((closed, 15 - x), (opened, x)):
                    command('regional_brood_' + side)
                    expect(fieldHeld='empty', fieldVariant='BROOD', fieldFace=side.upper(),
                           fieldHit=edge + 11 * 16 + 8 * 256, fieldCuts=64, fieldCondition=100)
                    capture('regional-' + prefix + '-' + side, .4)
                    use()
                    if side == closed:
                        capture('regional-' + prefix + '-wrong-side', .5)
                        refused = expect(fieldVariant='BROOD', fieldCuts=64, fieldCondition=100)
                        assert set(refused['fieldCutCells']) == prepared
                released = expect(fieldVariant='BROOD', fieldCuts=len(expected), fieldCondition=100)
                assert set(released['fieldCutCells']) == expected
                brood[opened] = {'closed': closed, 'offer': offer, 'prepared': sorted(prepared), 'released': sorted(expected)}
                print('BROOD_CREATIVE_' + opened.upper(), len(expected), flush=True)
                command('regional_view')
                clean(prefix + '-open')
        if group == 5:
            command('regional_left')
            command('regional_top')
            clean('orbit-top')
            command('regional_right')
            command('regional_top')
            targets = [('north', 8, 4), ('west', 4, 11), ('east', 11, 11)]
            starts = {}
            expected_sizes = {1272: 43, 3060: 31, 3067: 31}
            reference_masks = {}
            for offset, (first, _, _) in enumerate(targets):
                prefix = 'star-' if not offset else f'star-first-{first}-'
                if offset:
                    command('regional_star_reset')
                    key(3)
                    expect(fieldHeld='find', fieldModel='examplemod:starfall_geode', fieldFloor=True)
                    use()
                    expect(fieldVariant='STARFALL', fieldCuts=0, fieldCondition=100, starArrival='none')
                    time.sleep(3.4)
                    command('regional_top')
                clean(prefix + 'before')
                key(6)
                cuts = set()
                starfall = []
                for side, x, z in targets[offset:] + targets[:offset]:
                    command('regional_star_' + side)
                    hit = x + 15 * 16 + z * 256
                    aim = expect(fieldVariant='STARFALL', fieldRole=3, fieldReady=True, fieldFace='UP',
                                 fieldHit=hit, fieldRisk=0, fieldCuts=len(cuts),
                                 starArrival=first if cuts else 'none')
                    mask = set(aim['fieldPreviewCells'])
                    assert mask.isdisjoint(cuts) and hit in mask and len(mask) == aim['fieldPreview'], aim
                    assert len(mask) == expected_sizes[hit], (first, hit, len(mask))
                    if offset:
                        assert mask == reference_masks[hit], (first, hit, mask ^ reference_masks[hit])
                    else:
                        reference_masks[hit] = mask
                    if len(starfall) == 2:
                        command('regional_arc_' + first)
                        clean(prefix + 'approach-before')
                        command('regional_star_' + side)
                        expect(fieldHit=hit, fieldFace='UP', fieldCuts=len(cuts), starArrival=first)
                    capture('regional-' + prefix + side, .4)
                    use()
                    cuts.update(mask)
                    after = expect(fieldVariant='STARFALL', fieldCuts=len(cuts), fieldCondition=100,
                                   starArrival=first, fieldHit=hit - 3 * 16)
                    assert set(after['fieldCutCells']) == cuts, after
                    starfall.append({'hit': hit, 'cells': sorted(mask), 'arrival': after['starArrival']})
                    capture('regional-' + prefix + side + '-after', .5)
                key(9)
                command('regional_top')
                expect(fieldHeld='empty', fieldVariant='STARFALL', fieldCuts=len(cuts), starArrival=first)
                clean(prefix + 'ready')
                settled = expect(fieldHeld='empty', fieldVariant='STARFALL', fieldCuts=105,
                                 fieldCondition=100, starArrival=first)
                assert set(settled['fieldCutCells']) == cuts, (first, settled)
                assert len(cuts) == 105, (first, len(cuts))
                if offset:
                    assert cuts == reference, first
                else:
                    reference = cuts.copy()
                command('regional_arc_' + first)
                clean(prefix + 'approach')
                command('regional_top')
                starts[first] = starfall
                print('STARFALL_PREPARED', [(s['hit'], len(s['cells']), s['arrival']) for s in starfall], flush=True)
            counts['starfall'] = len(reference)

            # Replace the third sample with an ambiguous pre-arrival save.
            command('regional_star_legacy')
            key(3)
            expect(fieldHeld='find', fieldFloor=True)
            use()
            expect(fieldVariant='STARFALL', fieldCuts=105, starArrival='none')
            key(9)
            command('regional_top')
            clean('star-legacy')
            controls = []

            def roof(label, arrival, hit, blocked=False):
                state = expect(fieldHeld='empty', fieldVariant='STARFALL', fieldFace='UP',
                               fieldHit=hit, fieldCuts=105, fieldCondition=100,
                               starArrival=arrival, starBlocked=blocked)
                assert set(state['fieldCutCells']) == reference, label
                capture('regional-star-' + label, .5)
                controls.append([label, arrival, hit, blocked])
                return state

            pad = 8 + 12 * 16 + 8 * 256
            command('regional_star_north')
            roof('choose', 'none', 1224)
            use()
            roof('chosen', 'north', 1224)
            command('regional_star_block')
            command('regional_top')
            roof('pad', 'north', pad, True)
            use()
            time.sleep(.6)
            roof('blocked', 'north', pad, True)
            command('regional_star_west')
            roof('redirect', 'north', 3012, True)
            use()
            roof('redirected', 'west', 3012, True)
            command('regional_top')
            ready = roof('confirm', 'west', pad, True)
            released = reference | {i for i in ready['starRock']
                                    if i % 16 in (0, 15) or i // 256 in (0, 15) or i // 16 % 16 >= 9}
            assert len(released) > len(reference)
            use()
            for stage in ('released', 'repeat'):
                after = expect(fieldVariant='STARFALL', fieldCondition=100, fieldCuts=len(released),
                               starArrival='none', starBlocked=True)
                assert set(after['fieldCutCells']) == released, stage
                capture('regional-star-' + stage, .5)
                if stage == 'released':
                    use()
                    time.sleep(.6)
            command('regional_star_clear')
            expect(starBlocked=False)
            star_release = len(released)
            print('STARFALL_CONTROLS', controls, 'released', star_release, flush=True)
        if group == 6:
            command('regional_left')
            command('regional_stalk')
            key(4)
            s = expect(fieldRole=1, fieldVariant='REEDED', fieldReady=True, fieldRisk=0)
            assert s['fieldPreview'] > 120, s
            use()
            counts['reeded'] = s['fieldPreview']
            expect(fieldCuts=counts['reeded'], fieldCondition=100)
            clean('reeded-open')
        if 'dripstone' in trio:
            command('regional_center')
            command('regional_lip')
            key(6)
            expect(fieldVariant='DRIPSTONE', fieldRole=3, fieldHit=3 + 15 * 16 + 3 * 256,
                   fieldFace='UP', fieldPreview=0, fieldRisk=0, fieldReady=True)
            capture('regional-dripstone-lip', .4)
            use()
            capture('regional-dripstone-refusal', .5)
            expect(fieldCuts=0, fieldCondition=100, fieldReady=True)
            for view, eye in (('stand', 162), ('ground', 62)):
                command('regional_' + view)
                s = expect(fieldVariant='DRIPSTONE', fieldRole=3, fieldHit=3 + 13 * 16 + 3 * 256,
                           fieldFace='NORTH', fieldEyeY=eye, fieldRisk=0, fieldReady=True, fieldCuts=0)
                assert s['fieldPreview'] == 142, s
                capture('regional-dripstone-' + view, .4)
            use()
            counts['dripstone'] = s['fieldPreview']
            expect(fieldCuts=counts['dripstone'], fieldCondition=100)
            key(9)
            expect(fieldHeld='empty')
            command('regional_view')
            clean('dripstone-open')
        if 'mycelial' in trio:
            command('regional_left')
            command('regional_view')
            clean('mycelial-before')
            command('regional_spores')
            key(5)
            s = expect(fieldRole=2, fieldVariant='MYCELIAL', fieldFace='NORTH', fieldHit=4 + 9 * 16,
                       fieldReady=True, fieldRisk=0, fieldCuts=0)
            assert s['fieldPreview'] == 207, s
            counts['mycelial'] = s['fieldPreview']
            capture('regional-mycelial-aim', .4)
            use()
            expect(fieldCuts=counts['mycelial'], fieldCondition=100)
            key(9)
            expect(fieldHeld='empty')
            command('regional_view')
            clean('mycelial-open')
            total = counts['mycelial']
            pose = s['fieldPose']
            stump = {'FLAT': 175, 'UPRIGHT': 183, 'DIAGONAL': 179}[pose]
            mycelial = {'pose': pose, 'intact': {'hit': s['fieldHit'], 'preview': total}}
            for stage, role, face, x, y, z, size in (
                ('nick_north', 1, 'NORTH', 11, 13, 1, 1),
                ('clipped', 2, 'NORTH', 11, 9, 0, 12),
                ('nick_east', 1, 'EAST', 14, 13, 4, 1),
                ('stump', 2, 'UP', 11, 15, 4, stump),
            ):
                command('regional_' + stage)
                key(role + 3)
                s = expect(fieldRole=role, fieldVariant='MYCELIAL', fieldFace=face,
                           fieldHit=x + y * 16 + z * 256, fieldReady=True, fieldRisk=0, fieldCuts=total)
                preview = s['fieldPreview']
                assert preview == size, s
                capture('regional-mycelial-' + stage + '-aim', .4)
                use()
                total += preview
                expect(fieldCuts=total, fieldCondition=100)
                mycelial[stage] = {'hit': s['fieldHit'], 'preview': preview, 'cuts': total}
                key(9)
                expect(fieldHeld='empty')
                command('regional_view')
                clean('mycelial-' + stage + '-after')
            print('MYCELIAL_ROUTE', mycelial, flush=True)
            key(2)
            command('regional_center')
            expect(fieldHeld='find', fieldModel='examplemod:lichen_geode', fieldFloor=True)
            use()
            expect(fieldVariant='SHALE', fieldCuts=0, fieldCondition=100)
            lichen = {}
            total = 0
            # Two layers on stepped shale. Rows 16 and 17 use the extended grid addresses.
            for stage, hit, cells in [('nw', 4386, 63), ('ne', 762, 63),
                                      ('sw', 4514, 63), ('se', 2810, 63),
                                      ('west', 4227, 126), ('east', 2283, 126)]:
                key(5)
                command('regional_lichen_' + stage)
                s = expect(fieldRole=2, fieldVariant='SHALE', fieldFace='UP', fieldHit=hit,
                           fieldReady=True, fieldRisk=0, fieldCuts=total, fieldPreview=cells)
                if stage in ('west', 'east'):
                    capture('regional-lichen-' + stage + '-aim', .4)
                use()
                total += cells
                after = expect(fieldCuts=total, fieldCondition=100)
                lichen[stage] = {'hit': s['fieldHit'], 'preview': s['fieldPreview'],
                                 'cuts': after['fieldCuts']}
                counts['lichen-' + stage] = s['fieldPreview']
                if stage in ('se', 'west', 'east'):
                    key(9)
                    expect(fieldHeld='empty')
                    command('regional_top')
                    clean('lichen-after-' + stage)
                    time.sleep(3.4)
            print('LICHEN_ROUTE', lichen, flush=True)
            key(2)
            command('regional_rosin')
            command('regional_center')
            expect(fieldHeld='find', fieldModel='examplemod:rosin_geode', fieldFloor=True)
            use()
            expect(fieldVariant='PETRIFIED', fieldCuts=0, fieldCondition=100)
            rosin = {}
            total = 0
            for stage, hit, cells, face in (
                    ('resin_w', 4467, 126, 'UP'), ('resin_e', 4475, 126, 'UP'),
                    ('lichen_nw', 754, 63, 'UP'), ('lichen_ne', 4138, 63, 'UP'),
                    ('lichen_sw', 4258, 63, 'UP'), ('lichen_se', 4266, 63, 'UP'),
                    ('rosin_high', 1488, 192, 'WEST'), ('rosin_low', 165, 192, 'NORTH')):
                drill = face != 'UP'
                key(4 if drill else 5)
                command('regional_' + stage)
                s = expect(fieldVariant='PETRIFIED', fieldPose='FLAT', fieldFace=face,
                           fieldRole=1 if drill else 2, fieldHit=hit, fieldPreview=cells,
                           fieldReady=True, fieldRisk=0, fieldCuts=total)
                show = drill or stage == 'lichen_se'
                if show:
                    capture('regional-rosin-' + stage + '-aim', .4)
                use()
                total += s['fieldPreview']
                expect(fieldCuts=total, fieldCondition=100)
                rosin[stage] = {'hit': s['fieldHit'], 'preview': s['fieldPreview'], 'cuts': total}
                if show:
                    key(9)
                    expect(fieldHeld='empty')
                    command('regional_rosin_view')
                    time.sleep(1.2)
                    clean('rosin-after-' + stage)
                    time.sleep(2.5)
            print('ROSIN_ROUTE', rosin, flush=True)
            def bog_route(name, layers):
                key(2)
                command('regional_' + name)
                expect(fieldHeld='find', fieldModel='examplemod:' + name + '_geode', fieldFloor=True)
                use()
                expect(fieldVariant='BOG', fieldPose='FLAT', fieldCuts=0, fieldCondition=100)
                route = {}
                prefix = 'regional-' + name + '-'
                total = 0

                def stroke(stage, before):
                    nonlocal total
                    use()
                    if stage == 'roof':
                        capture(prefix + 'refusal', .5)
                    elif stage.startswith('fork_') and not before['fieldPreview']:
                        capture(prefix + stage + '-refusal', .5)
                    total += before['fieldPreview']
                    after = expect(fieldVariant='BOG', fieldCondition=100, fieldCuts=total)
                    assert set(after['fieldCutCells']) == (
                        set(before['fieldCutCells']) | set(before['fieldPreviewCells'])), (before, after)
                    route[stage] = {'hit': before['fieldHit'], 'preview': before['fieldPreview'],
                                    'cuts': after['fieldCuts'], 'condition': after['fieldCondition']}

                def views(opened):
                    key(9)
                    expect(fieldHeld='empty')
                    # The drained north wall exposes row 8 one voxel farther back.
                    for view, face, eye, hit in (
                            ('south', 'SOUTH', 62, 3976), ('rear_high', 'SOUTH', 162, 3976),
                            ('west', 'WEST', 62, 2176), ('east', 'EAST', 62, 2191),
                            ('north', 'NORTH', 62, 392 if opened else 136), ('top', 'UP', 310, 2248)):
                        command('regional_top' if view == 'top' else 'regional_truffle_' + view)
                        expect(fieldVariant='BOG', fieldFace=face, fieldEyeY=eye, fieldHit=hit,
                               fieldCuts=total, fieldCondition=100)
                        clean(name + ('-open-' if opened else '-') + view)

                def reed_view(label):
                    key(9)
                    expect(fieldHeld='empty')
                    command('regional_top')
                    expect(fieldCuts=total, fieldFace='UP')
                    clean(name + '-' + label)

                for stage, view, role, hit, cells in layers:
                    if name == 'saltmarsh' and stage == 'east':
                        reed_view('last-strip')
                    if stage == 'fork_w':
                        for angle, eye in [('south', 62), ('rear_high', 162)]:
                            key(9)
                            command('regional_truffle_' + angle)
                            expect(fieldHeld='empty', fieldEyeY=eye, fieldFace='SOUTH', fieldCuts=504)
                            clean('sundew-reeds-' + angle)
                        reed_view('reeds')
                    key(3 + role)
                    command('regional_' + view)
                    s = expect(fieldVariant='BOG', fieldRole=role, fieldFace='UP', fieldHit=hit,
                               fieldReady=True, fieldRisk=0, fieldCuts=total, fieldPreview=cells)
                    if stage.startswith('fork_'):
                        time.sleep(3.4)
                        capture(prefix + stage + '-aim', .4)
                    elif stage == layers[-1][0]:
                        time.sleep(3.4)
                        capture(prefix + ('last-spore' if role == 2 else 'last-stalk'), .4)
                    stroke(stage, s)
                    if stage == 'fork_w':
                        reed_view('after-west')
                if layers:
                    capture(prefix + 'transition', .5)
                views(False)
                key(4)
                roof, roof_hit = {'saltmarsh': ('river_next_east', 2541),
                                  'sundew': ('lichen_east', 2267)}.get(name, ('truffle_roof', 504))
                command('regional_' + roof)
                s = expect(fieldVariant='BOG', fieldRole=1, fieldFace='UP', fieldHit=roof_hit,
                           fieldReady=True, fieldRisk=0, fieldCuts=total, fieldPreview=0)
                capture(prefix + 'roof', .4)
                stroke('roof', s)
                time.sleep(3.4)
                for view, eye in [('drain_high', 162), ('drain', 62)]:
                    command('regional_truffle_' + view)
                    s = expect(fieldVariant='BOG', fieldRole=1, fieldFace='NORTH', fieldEyeY=eye,
                               fieldHit=40, fieldReady=True, fieldRisk=0, fieldCuts=total, fieldPreview=56)
                    assert set(s['fieldPreviewCells']) == {
                        x + y * 16 for x in range(6, 10) for y in range(1, 15)}, s
                    capture(prefix + view + '-aim', .4)
                stroke('drain', s)
                capture(prefix + 'drained', .5)
                views(True)
                print(name.upper() + '_ROUTE', route, flush=True)
                return route

            truffle = bog_route('truffle', [
                (stage, 'lichen_' + stage, 2, hit, 63)
                for stage, hit in [('nw', 754), ('ne', 762), ('sw', 2802), ('se', 2794)]])
            bog = bog_route('bog', [])
            saltmarsh = bog_route('saltmarsh', [
                ('salt', 'top', 2, 2280, 252), ('west', 'lichen_nw', 1, 754, 62),
                ('inner_west', 'stalk', 1, 1509, 64), ('inner_east', 'lichen_se', 1, 2794, 64),
                ('east', 'river_next_east', 1, 2557, 62)])
            # The original comparison build must miss both fork positions, then use all four singles.
            original = os.getenv('SUNDEW_ORIGINAL') == '1'
            pair = 0 if original else 126
            sundew_layers = [
                ('amber_w', 'resin_w', 2, 4467, 126), ('amber_e', 'resin_e', 2, 4219, 126),
                ('fan_n', 'fan_n', 2, 4371, 126), ('fan_s', 'fan_s', 2, 4587, 126),
                ('fork_w', 'lichen_west', 1, 2291, pair), ('fork_e', 'lichen_east', 1, 2283, pair)]
            if original:
                sundew_layers.extend([
                    ('west', 'lichen_nw', 1, 754, 62), ('inner_west', 'stalk', 1, 1509, 64),
                    ('inner_east', 'lichen_se', 1, 2794, 64), ('east', 'river_next_east', 1, 2557, 62)])
            sundew = bog_route('sundew', sundew_layers)
        if 'fulgurite' in trio:
            command('regional_center')
            command('regional_fork')
            key(6)
            s = expect(fieldRole=3, fieldVariant='FULGURITE', fieldFace='NORTH', fieldHit=8 + 10 * 16,
                       fieldReady=True, fieldRisk=0, fieldCuts=0)
            assert s['fieldPreview'] == 34, s
            counts['fulgurite'] = s['fieldPreview']
            capture('regional-fulgurite-aim', .4)
            use()
            expect(fieldCuts=counts['fulgurite'], fieldCondition=100)
            key(9)
            expect(fieldHeld='empty')
            clean('fulgurite-open')
    assert len(set(names)) == 31 and all(name.endswith('Ancient Geode') for name in names), names
    (qa / 'result.json').write_text(json.dumps({
        'scope': 'regional', 'pass': True, 'shells': names, 'river': river, 'cinder': cinder, 'amber': amber,
        'starfall': starts['north'], 'starfallStarts': starts, 'starfallControls': controls,
        'starfallReleaseCuts': star_release,
        'cindercoil': coil, 'broodCreative': brood, 'sapwing': trip,
        'amberReverse': amber_reverse, 'amberCells': {k: sorted(v) for k, v in masks.items()},
        'mycelial': mycelial, 'lichen': lichen, 'rosin': rosin, 'previewEqualsRemoval': counts,
        'truffle': truffle, 'bog': bog, 'saltmarsh': saltmarsh, 'sundew': sundew,
        'condition': 100, 'refusalFree': True,
    }, indent=2))
    print('REGIONAL_NATIVE_PASS', counts, flush=True)

    # A single compact comparison for reviewers who cannot open the full Actions ZIP.
    if os.environ.get('GITHUB_ACTIONS') == 'true':
        stages = ('legacy', 'choose', 'chosen', 'pad', 'blocked', 'redirect', 'redirected', 'confirm', 'released', 'repeat')
        paths = [str(qa / 'captures' / f'regional-star-{stage}.png') for stage in stages]
        sheet = subprocess.check_output([
            'montage', *paths, '-tile', '2x5', '-geometry', '576x324+1+1',
            '-background', 'black', '-quality', '88', 'jpg:-'])
        data = base64.b64encode(sheet).decode('ascii')
        for offset in range(0, len(data), 2048):
            print('STARFALL_CONTROLS_PREVIEW', offset, data[offset:offset + 2048])
        # Temporary original frames for draft review without ZIP extraction.
        report = json.loads((qa / 'result.json').read_text())
        print('STARFALL_RESULT', json.dumps({k: v for k, v in report.items() if k.startswith('starfall')}))
        for stage, path in zip(stages, paths):
            with open(path, 'rb') as frame:
                data = base64.b64encode(frame.read()).decode('ascii')
            for offset in range(0, len(data), 4096):
                print('STARFALL_PNG', stage, offset, data[offset:offset + 4096])
        stars = [str(qa / 'captures' / f'regional-star-{stage}.png')
                 for stage in ('before', 'north', 'north-after', 'west', 'west-after', 'east', 'east-after', 'ready')]
        sheet = subprocess.check_output([
            'montage', *stars, '-tile', '2x4', '-geometry', '448x252+1+1',
            '-background', 'black', '-quality', '82', 'jpg:-'])
        data = base64.b64encode(sheet).decode('ascii')
        for offset in range(0, len(data), 2048):
            print('STARFALL_PREVIEW', offset, data[offset:offset + 2048])
        for first in ('west', 'east'):
            order = ('west', 'east', 'north') if first == 'west' else ('east', 'north', 'west')
            stages = ['before', *(name for side in order for name in (side, side + '-after')), 'ready']
            paths = [str(qa / 'captures' / f'regional-star-first-{first}-{stage}.png') for stage in stages]
            sheet = subprocess.check_output([
                'montage', *paths, '-tile', '2x4', '-geometry', '448x252+1+1',
                '-background', 'black', '-quality', '82', 'jpg:-'])
            data = base64.b64encode(sheet).decode('ascii')
            for offset in range(0, len(data), 2048):
                print(f'STARFALL_{first.upper()}_PREVIEW', offset, data[offset:offset + 2048])
        approaches = [str(qa / 'captures' / f'regional-star-{prefix}approach{suffix}.png')
                      for prefix in ('', 'first-west-', 'first-east-') for suffix in ('-before', '')]
        sheet = subprocess.check_output([
            'montage', *approaches, '-tile', '2x3', '-geometry', '576x324+1+1',
            '-background', 'black', '-quality', '88', 'jpg:-'])
        data = base64.b64encode(sheet).decode('ascii')
        for offset in range(0, len(data), 2048):
            print('STARFALL_ARCS', offset, data[offset:offset + 2048])
        # Compare the same top view after the hint fades, in north, west, east order.
        roofs = [str(qa / 'captures' / f'regional-star-{prefix}ready.png')
                 for prefix in ('', 'first-west-', 'first-east-')]
        strip = subprocess.check_output([
            'convert', *roofs, '-gravity', 'center', '-crop', '40%x40%+0+0', '+repage',
            '+append', '-quality', '92', 'jpg:-'])
        data = base64.b64encode(strip).decode('ascii')
        for offset in range(0, len(data), 2048):
            print('STARFALL_ROOFS', offset, data[offset:offset + 2048])
        frames = [str(qa / 'captures' / f'cindercoil-{stage}.png')
                  for stage in ('before', 'cursor', 'interrupted', 'retry', 'hook', 'squeeze',
                                'before-payment', 'vent', 'uncurl', 'return')]
        preview = subprocess.check_output([
            'montage', *frames, '-tile', '2x5', '-geometry', '448x252+1+1',
            '-background', 'black', '-quality', '78', 'jpg:-'])
        encoded = base64.b64encode(preview).decode('ascii')
        for offset in range(0, len(encoded), 2048):
            print('BROOD_PREVIEW', offset, encoded[offset:offset + 2048])
