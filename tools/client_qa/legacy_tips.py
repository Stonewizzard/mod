"""Native placement of six pre-exposed v1 specimens. This is an appearance check only."""
import json
import time


def run(qa, process, command, expect, capture, wait_for, controls, in_game=False):
    def key(k):
        process('xdotool', 'key', str(k))

    def clean(name):
        key('F1')
        capture('legacy-' + name, 1.5)
        key('F1')

    if not in_game:
        key('Escape')
        expect(screen='InGame')
    command('sizes_legacy_bronze' if controls else 'sizes_legacy')
    rows = []
    for slot in range(1, 7):
        pose = ('FLAT', 'UPRIGHT', 'DIAGONAL')[(slot - 1) % 3]
        key(slot)
        command('sizes_legacy_' + str(slot))
        held = expect(sampleHeld=True, sampleFloor=True)
        finish = held['legacyFinish']
        alternate = not controls and slot < 4
        assert (finish != 'examplemod:bronze') == alternate, held
        time.sleep(.45)
        process('xdotool', 'click', '3')
        placed = expect(sampleHeld=False, sampleWidth=16, legacyPose=pose, legacyComplete=True,
                        sampleCondition=100)
        command('sizes_legacy_eye')
        hit = wait_for(lambda s: s.get('legacyPose') == pose and 'legacyArt' in s,
                       'the exposed legacy blade')
        assert (hit['legacyArt'] >= 0) == alternate, hit
        label = pose.lower() + '-' + str(slot)
        clean(label)
        rows.append(dict(slot=slot, pose=pose, finish=finish, cell=hit['sampleHit'],
                         removed=placed['sampleCleared'], projected=hit['legacyArt']))
    command('sizes_legacy_rows')
    clean('rows')
    (qa / 'result.json').write_text(json.dumps({
        'scope': 'legacy-bronze' if controls else 'legacy-tips', 'pass': True,
        'pre_exposed': True, 'placed': rows}, indent=2))
