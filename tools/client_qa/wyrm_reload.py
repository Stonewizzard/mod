"""Compare the very same quench before and after a real chunk replacement."""
import os
import time

from workshops import record_clip


def cast(qa, wave, mark, command, expect, capture, wait_for, key, finish_clip, test):
    moving = os.environ.get('WYRM_GAP') == '1'
    name = 'wyrm-reload-' + test
    mark('mould', wyrmFrozen=True, shopTicks=100)
    mark('reload_' + test, wyrmFrozen=True, shopTicks=100)
    start = expect(wyrmVisible=True, shopHudHidden=True, shopPhase=1)
    fields = dict(shopPhase=2, shopFormed=True, wyrmFrozen=True, shopHot=True, shopCold=True,
                  shopDonor=True, shopTarget=True, shopHudHidden=True, wyrmChill=1, wyrmVisible=True,
                  wyrmRenderer=start['wyrmRenderer'], shopTps=20)
    with record_clip(qa, name, fps=24):
        offset = wave.stat().st_size
        time.sleep(.4)
        mark('resume', wyrmFrozen=False, shopPhase=1)
        if test == 'wet':
            # At 43 remaining, water contact at 44 has already happened.
            stopped = expect(shopPhase=2, shopTicks=43, wyrmChill=0, wyrmFrozen=False)
            assert stopped['wyrmController'] == start['wyrmController']
        # The freeze packet can arrive one frame before the even-tick controller
        # update. Require both at once before choosing the comparison frame.
        valid = (50, 51) if test == 'dry' else (41, 42)
        before = wait_for(lambda s: s.get('shopTicks') in valid
                          and s.get('wyrmController') == start['wyrmController']
                          and all(s.get(k) == v for k, v in fields.items()),
                          f'{test} frozen server snapshot at {valid}')
        remaining = before['shopTicks']
        capture(name + '-before', 1.1)
        # A camera turn or a terrain renderer refresh is insufficient here. Verify
        # loss of the client chunk itself and a different controller on the way back.
        if moving:
            mark('anchor', shopTicks=remaining, **fields)
        command('shop_wyrm', mark='distant')
        expect(wyrmFar=True, wyrmAbsent=True, wyrmFrozen=True)
        left = remaining
        if moving:
            command('shop_wyrm', mark='step')
            expect(wyrmFar=True, wyrmAbsent=True, wyrmFrozen=True, wyrmAdvanced=6)
            left -= 6
        time.sleep(.35)
        mark('mould', shopTicks=left, **fields)
        after = expect(shopTicks=left, **fields)
        assert after['wyrmController'] != before['wyrmController'], after
        capture(name + '-after', 1.6)
        expect(shopTicks=left, wyrmController=after['wyrmController'], **fields)
        if moving:
            mark('release', shopTicks=left, **fields)
        mark('resume', wyrmFrozen=False, shopPhase=2)
        expect(shopPhase=0, shopTicks=0, wyrmFinished=True, shopDonor=False, shopHot=True,
               shopCold=False, wyrmSpent=True, wyrmHeat=0, wyrmChill=0)
        time.sleep(.7)
    clip = finish_clip(qa / 'captures' / (name + '.mp4'), wave, offset)
    assert any(s['codec_type'] == 'audio' for s in clip)
    key('F1')
    return dict(test=test, remaining=remaining, renderer=start['wyrmRenderer'],
                before=before['wyrmController'], after=after['wyrmController'],
                discardedChunk=True, onReturn=left, streams=clip)
