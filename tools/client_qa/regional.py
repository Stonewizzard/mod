"""Exercise all three deposits with Survival inputs and compare exact previews with actual cuts."""
import json
import time


def run(qa, process, native_chat_command, command, expect, capture, wait_for):
    def key(k):
        process('xdotool', 'key', str(k))

    def use():
        time.sleep(.31)
        process('xdotool', 'click', '3')

    def clean(label):
        key('F1')
        capture('regional-' + label, .36)
        key('F1')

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
    (qa / 'result.json').write_text(json.dumps({
        'scope': 'regional', 'pass': True, 'shells': names, 'previewEqualsRemoval': counts,
        'condition': 100, 'refusalFree': True,
    }, indent=2))
    print('REGIONAL_NATIVE_PASS', counts, flush=True)
