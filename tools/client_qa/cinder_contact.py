"""Use two naturally rolled pickaxe bridges to inspect seating, melt and both strikes."""
import json
import time

from workshops import record_clip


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
    (qa / 'result.json').write_text(json.dumps(dict(
        scope='cinderstamp', route='bridge', takes=takes, **{'pass': True}), indent=2))
