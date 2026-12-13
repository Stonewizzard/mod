"""Revive one Rootsnout on moss, then pay it once per visible pull in native Survival."""
import json
import time


def run(qa, process, native_chat_command, command, expect, capture, wait_for):
    def view(action):
        command('rootsnout_' + action)

    def key(k):
        process('xdotool', 'key', str(k))

    def use():
        time.sleep(.31)
        process('xdotool', 'click', '3')

    key('Escape')
    expect(screen='InGame')
    native_chat_command('time set noon')
    process("xdotool", "keydown", "F3", "key", "d", "keyup", "F3")
    view('fixture')
    key(8)
    view('moss')
    expect(snoutFossilHeld=True, snoutFossils=1, snoutMossAim=True, snoutCount=0, snoutRoots=2)
    capture('rootsnout-01-fossil', .4)
    use()
    expect(fieldHeld='empty', snoutMoss=True, snoutFossils=0, snoutCount=1)
    view('helper')
    helper = expect(snoutAligned=True, snoutTick=0, snoutCount=1)['snoutId']
    capture('rootsnout-02-revival', .15)
    key('F1')
    capture('rootsnout-03-idle', .4)
    key('F1')

    def moving(first, last, raised, roots, overhead):
        def phase(state):
            tick = state.get('snoutTick', 0)
            if tick > last:
                raise AssertionError(f'Missed pull ticks {first}–{last} at {tick}')
            if tick < first or state.get('snoutOverhead') != overhead:
                return False
            assert state['snoutId'] == helper and state['snoutAligned'], state
            assert state['snoutRaised'] == raised and state['snoutRoots'] == roots, state
            assert state['fieldCuts'] == 35 and state['fieldCondition'] == 100, state
            assert state['fieldLock'] and state['fieldPull'], state
            return True
        return wait_for(phase, f'live pull between ticks {first} and {last}')['snoutTick']

    results = {}
    for index, label in enumerate(('ground', 'pedestal')):
        prefix = 'rootsnout-' + label + '-'
        roots = 2 - index
        raised = index == 1
        view(label)
        key(3)
        expect(snoutHeight=index, fieldHeld='find', fieldFloor=True, snoutId=helper,
               snoutAligned=True, snoutRoots=roots, snoutTick=0)
        use()
        expect(fieldHeld='empty', fieldVariant='WOODED', fieldCuts=0, fieldCondition=100,
               fieldLock=True, fieldPull=False)
        view('face')
        key(5)
        expect(fieldRole=2, fieldReady=True, fieldRisk=0, fieldPreview=35)
        capture(prefix + 'brush', .3)
        use()
        before = expect(fieldLock=True, fieldPull=True, fieldCuts=35, fieldCondition=100,
                        snoutKnot='BRAID', snoutRoots=roots)
        view('offer')
        key(7)
        wait_for(lambda s: s.get('fieldHeld') == 'roots' and s.get('fieldReady')
                 and s.get('fieldHit', -1) >= 0, 'roots aimed at a visible specimen face')
        capture(prefix + 'offer', .3)
        key('F1')
        use()
        expect(snoutRaised=raised, snoutId=helper, fieldPull=True)
        wait_for(lambda s: s.get('snoutTick', 0) > 0, 'Rootsnout begins bracing')
        # Alternate the contact angle so both views can be captured without pausing a pull.
        view('side')
        brace = moving(8, 25, raised, roots, False)
        capture(prefix + 'brace', .01)
        grip = moving(28, 39, raised, roots, False)
        capture(prefix + 'contact', .01)
        expect(snoutRoots=roots - 1, fieldLock=False, fieldPull=False, snoutKnot='ROCK')
        capture(prefix + 'release', .01)
        after = expect(snoutCount=1, snoutId=helper, snoutAligned=True, snoutTick=0,
                       snoutRoots=roots - 1, snoutFossils=0, snoutMoss=True,
                       fieldVariant='WOODED', fieldCuts=35, fieldCondition=100,
                       fieldLock=False, fieldPull=False, snoutKnot='ROCK')
        for field in ('snoutMask', 'snoutPose', 'snoutMaterials'):
            assert before[field] == after[field], f'{label} changed {field}'
        view('open')
        capture(prefix + 'unlocked', .4)
        key('F1')
        results[label] = {
            'braceTick': brace, 'gripTick': grip, 'overhead': False,
            'rootsSpent': before['snoutRoots'] - after['snoutRoots'],
            'condition': after['fieldCondition'], 'cuts': after['fieldCuts'],
            'sameMask': True, 'onlyBraidReleased': True,
        }
    (qa / 'result.json').write_text(json.dumps({
        'scope': 'rootsnout', 'pass': True, 'fossilsSpent': 1, 'revivedHelper': helper,
        'helperPositionedForCamera': True, 'pulls': results
    }, indent=2))
    print('ROOTSNOUT_NATIVE_PASS', results, flush=True)
