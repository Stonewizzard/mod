"""Compare the very same quench before and after a real chunk replacement."""
import time

from workshops import record_clip


def cast(qa, wave, mark, command, expect, capture, wait_for, key, finish_clip, test):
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
        before = expect(wyrmController=start['wyrmController'], **fields)
        remaining = before['shopTicks']
        assert remaining in ((50, 51) if test == 'dry' else (41, 42)), before
        capture(name + '-before', 1.1)
        # A camera turn or a terrain renderer refresh is insufficient here. Verify
        # loss of the client chunk itself and a different controller on the way back.
        command('shop_wyrm', mark='distant')
        expect(wyrmFar=True, wyrmAbsent=True, wyrmFrozen=True)
        time.sleep(.35)
        mark('mould', shopTicks=remaining, **fields)
        after = expect(shopTicks=remaining, **fields)
        assert after['wyrmController'] != before['wyrmController'], after
        capture(name + '-after', 1.6)
        expect(shopTicks=remaining, wyrmController=after['wyrmController'], **fields)
        mark('resume', wyrmFrozen=False, shopPhase=2)
        expect(shopPhase=0, shopTicks=0, wyrmFinished=True, shopDonor=False, shopHot=True,
               shopCold=False, wyrmSpent=True, wyrmHeat=0, wyrmChill=0)
        time.sleep(.7)
    clip = finish_clip(qa / 'captures' / (name + '.mp4'), wave, offset)
    assert any(s['codec_type'] == 'audio' for s in clip)
    key('F1')
    return dict(test=test, remaining=remaining, renderer=start['wyrmRenderer'],
                before=before['wyrmController'], after=after['wyrmController'],
                discardedChunk=True, streams=clip)
