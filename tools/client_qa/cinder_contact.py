"""Use two naturally rolled pickaxe bridges to inspect seating, melt and both strikes."""
import json
import math
import os
import time

from workshops import record_clip


def check_edges(qa):
    counts = dict.fromkeys(('bed', 'cup', 'bed_idle', 'cup_idle', 'tipping', 'flow', 'first', 'second', 'return'), 0)
    for line in (qa / 'client.log').read_text(errors='replace').splitlines():
        if not line.startswith('PRESS_EDGE '):
            continue
        _, tick, x, tilt, size, bottom, top, vertices, total = map(float, line.split()[1:])
        assert vertices > 0 and total - vertices == 8, line
        assert math.isfinite(bottom) and math.isfinite(top) and top > bottom, line
        part, level = ('bed', 16) if x == 0 else ('cup', 29)
        assert abs(bottom - level) < .0001, line
        counts[part + ('_idle' if tick < 0 else '')] += 1
        if part == 'bed' and 30 < tilt < 90:
            if 8 < tick < 19:
                counts['tipping'] += 1
            if 44 < tick < 50:
                counts['return'] += 1
        if part == 'bed' and 19 <= tick <= 44:
            assert abs(tilt - 90) < .001 and abs(top - 16.625) < .0001, line
            if 29 <= tick <= 30:
                counts['first'] += 1
            if 38 <= tick <= 40:
                counts['second'] += 1
        if part == 'cup' and 9 <= tick <= 10.5:
            assert top > 31, line
            counts['flow'] += 1
    assert all(counts.values()), counts
    return counts


def run(qa, use, command, expect, capture, wait_for):
    takes = []
    for slot, angle, view, rate, samples in (
            (1, 'wide', 'view', 20, (10, 27, 38)),
            (3, 'anvil', 'oblique', 10, (7, 19, 29, 38, 47)),
            (5, 'cup', 'side', 10, (4, 9, 14)),
            (7, 'press', 'view', 20, (20, 29, 38))):
        name = 'cinder-bridge-' + angle
        use('shop_target', slot)
        inserted = expect(shopTargetCount=1, shopHandEmpty=True, shopGrade='A', shopTier=6)
        use('shop_cup', slot + 1)
        before = expect(shopTargetCount=1, shopDonorCount=1, shopHandEmpty=True, shopChoice=0)
        target, donor = before['cinderTarget'], before['cinderDonor']
        assert target == inserted['cinderTarget'] and not inserted['cinderDonor']
        for part, seed, quality, rank in ((target, 57072, 80, 6), (donor, 79447, 70, 3)):
            assert part['find'] == 'PICKAXE_BRIDGE' and part['item'] == 'examplemod:pickaxe_head_bridge'
            assert (part['count'], part['seed'], part['rarity'], part['quality']) == (1, seed, 2, quality)
            roll, = part['rolls']
            assert roll['id'] == 'examplemod:mining_speed' and roll['qualityScale'] == quality / 100
            assert roll['tierRank'] == rank
        old, = target['rolls']
        source, = donor['rolls']
        assert source['value'] > old['value'] and source['scaling'] != old['scaling']
        # Only raw strength and tier move. The recipient keeps its own scaling, quality and provenance.
        upgraded = dict(old, **{k: source[k] for k in ('value', 'tierId', 'tierRank')})
        expected = dict(target, rolls=[upgraded])
        camera = 'shop_cinder_' + view
        command(camera)
        loaded = dict(shopTargetCount=1, shopDonorCount=1, shopChoice=0, shopHandEmpty=True,
                      cinderTarget=target, cinderDonor=donor, cinderHand={}, shopTps=rate)
        expect(shopScene=camera, shopHudHidden=True, shopPhase=0, **loaded)
        capture(name + '-rest', .85)
        moments = {}
        with record_clip(qa, name, fps=24) as clip:
            start = time.monotonic()
            time.sleep(.8)
            # Same server preview and crouch-confirm as the standard fixed-camera route.
            command('shop_cinder_confirm')
            expect(shopScene='shop_cinder_confirm', shopPhase=5, cinderDuration=50, **loaded)
            for tick in samples:
                step = wait_for(lambda s: s.get('shopPhase') == 5 and s.get('cinderElapsed', 0) >= tick - 1,
                                name + ' at ' + str(tick))
                assert all(step[k] == v for k, v in loaded.items()) and step['shopTicks'] + step['cinderElapsed'] == 50
                moments[tick] = dict(seconds=round(time.monotonic()-start, 4), elapsed=step['cinderElapsed'])
            done = dict(shopPhase=0, shopTicks=0, shopTargetCount=1, shopDonorCount=0, shopHandEmpty=True,
                        shopChoice=16, shopGrade='A', shopTier=3, cinderTarget=expected, cinderDonor={})
            expect(**done)
            time.sleep(.95)
        expect(**done)
        capture(name + '-restored', .35)
        use('shop_target')
        expect(shopTargetCount=0, shopDonorCount=0, shopHandCount=1, shopHandRolls=1,
               cinderHand=expected, cinderTarget={}, cinderDonor={})
        assert any(s['codec_type'] == 'audio' and s['channels'] == 2 for s in clip['streams'])
        takes.append(dict(clip=name, tps=rate, moments=moments, input=target, donor=donor,
                          returned=expected, media=clip))
        print(name, 'verified', flush=True)
    result = {'pass': True, 'scope': 'cinderstamp', 'route': 'bridge', 'takes': takes}
    if os.environ.get('CINDER_SEATED') == '1':
        result['contacts'] = check_edges(qa)
    (qa / 'result.json').write_text(json.dumps(result, indent=2))
