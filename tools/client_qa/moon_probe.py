"""Hold equal Moonfall countdowns across a hidden change of infusion."""
import json
import time

from workshops import record_clip


def run(qa, use, command, expect, capture, same, second):
    name = 'moonfall-match'
    first = dict(same, shopChoice=0, shopGrade='A', moonSecondGrade='B', shopTank=5)
    final = dict(same, shopGrade='S', moonSecondGrade='A', shopTank=0)
    shots = {}

    def hold(label, batch, left, visible=True):
        fields = dict(batch, moonVisible=visible, moonFrozen=True, shopTicks=left,
                      shopPhase=4 if left else 0)
        expect(**fields)
        capture(name + '-' + label, .8)
        # Check the actual state saved with the window image, including the received countdown.
        state = json.loads((qa / 'captures' / (name + '-' + label + '.json')).read_text())
        assert all(state.get(k) == v for k, v in fields.items()), state
        shots[label] = {k: state[k] for k in ('moonClock', 'moonVisible', 'shopTicks', 'shopTank', 'shopChoice')}

    # Reuse the visual bridge's tick controls. Only the test build adds the moon_match mark.
    command('shop_treatment', mark='moon_match')
    expect(shopScene='treatment_moon_match', moonFrozen=False, moonVisible=True, shopPhase=0, **first)
    # finish_clip measures minimum duration in 20 Hz ticks. Both 60-tick runs are at 10 Hz.
    with record_clip(qa, name, fps=24, duration=240) as clip:
        time.sleep(.6)
        command('shop_moon_confirm')
        expect(moonVisible=True, moonFrozen=False, shopPhase=4, **first)
        hold('three', first, 24)
        command('shop_moon_away')
        expect(shopScene='shop_moon_away', moonVisible=False, moonFrozen=True, shopTicks=24, **first)
        command('shop_treatment', mark='resume')
        expect(moonVisible=False, moonFrozen=False, shopPhase=4, **first)
        hold('idle-away', second, 0, False)

        command('shop_treatment', mark='resume')
        expect(moonVisible=False, moonFrozen=False, shopPhase=0, **second)
        command('shop_moon_confirm')
        expect(moonVisible=False, moonFrozen=False, shopPhase=4, **second)
        expect(moonVisible=False, moonFrozen=True, shopPhase=4, shopTicks=24, **second)
        command('shop_moon_pool')
        # The client can present partial tick 1 during a freeze. At 24 remaining
        # that places a fresh view at tick 37, one tick before the landing.
        expect(shopScene='shop_moon_pool', moonVisible=True, moonFrozen=True, shopTicks=24, **second)
        hold('back', second, 24)
        command('shop_treatment', mark='resume')
        hold('two', second, 22)
        command('shop_treatment', mark='resume')
        expect(moonVisible=True, moonFrozen=False, shopPhase=4, **second)
        hold('empty', final, 0)

    assert clip.get('gain') and any(s['codec_type'] == 'audio' and s['channels'] == 2
                                    for s in clip['streams']), clip
    command('shop_treatment', mark='resume')
    expect(moonFrozen=False, shopPhase=0, **final)
    use('shop_press_target')
    expect(shopTarget=False, shopHandGrade='S', moonSecondGrade='A', shopTank=0)
    (qa / 'result.json').write_text(json.dumps({
        'pass': True, 'scope': 'moon_reentry', 'tank': [0, 3, 6, 5, 2, 0],
        'ticksRemainingOnReturn': shots['back']['shopTicks'], 'gradesCollected': ['S', 'A'],
        'controller': same['moonController'], 'renderer': same['moonRenderer'],
        'holds': shots, 'clip': clip}, indent=2))
