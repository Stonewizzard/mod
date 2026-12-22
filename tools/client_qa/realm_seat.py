"""Compare two offering silhouettes at the seal and from standing height in both realms."""
import json
import os
import time


def run(qa, process, key, use, mark, expect, rejected, record, realms, clips):
    takes = []
    for choice, (realm, button) in enumerate(realms):
        opposite, other = realms[1 - choice]
        for index, view in enumerate(('level', 'reach')):
            for i, (part, find, item, seed) in enumerate((
                    ('tip', 'PICKAXE_LEFT', 'pickaxe_left_tip', 207950),
                    ('bridge', 'PICKAXE_BRIDGE', 'pickaxe_head_bridge', 57072))):
                slot = 1 + 4 * choice + 2 * index + i
                name = '-'.join((realm, view, part))
                mark('target', shopHit=True, shopTarget=False)
                key(slot)
                start = expect(shopInfluence='NONE', shopActions=0, shopHandEmpty=False, shopTps=20,
                               shopXP=0, realmTarget={})['realmHand']
                assert (start['item'], start['find'], start['seed']) == ('examplemod:' + item, find, seed)
                assert (start['quality'], start['rarity'], start['count']) == (80, 2, 1)
                roll, = start['rolls']
                assert roll['id'] == 'examplemod:mining_speed' and roll['tierRank'] == 6 and roll['scaling'] == 'A'
                use()
                fresh = dict(shopInfluence='NONE', shopActions=0, realmTarget=start, realmHand={})
                expect(shopTarget=True, shopChoice=0, shopHandEmpty=True, **fresh)
                mark(realm, shopControl=button, shopSneak=False)
                use()
                expect(shopChoice=choice, shopPhase=0, **fresh)
                process('xdotool', 'keydown', 'Shift_L')
                try:
                    expect(shopSneak=True)
                    time.sleep(.2)
                    if view == 'level':
                        # The opposite button must not steal the selected realm.
                        mark(opposite, shopControl=other, shopSneak=True)
                        rejected(name + '-opposite', shopChoice=choice, **fresh)
                    mark(realm, shopControl=button, shopSneak=True)
                    mark('hold', shopFrozen=True, shopPhase=0, shopControl=button)
                    use()
                    committed = expect(shopPhase=5, shopTicks=50, shopChoice=choice, realmDuration=50,
                                       shopInfluence=realm.upper(), shopActions=1)['realmTarget']
                finally:
                    process('xdotool', 'keyup', 'Shift_L')
                # A permanent influence rerolls unlocked modifiers. Keep every other field.
                assert committed == dict(start, actions=1, influence=realm.upper(), rolls=committed['rolls'])
                assert all(r['qualityScale'] == .8 for r in committed['rolls'])
                done = dict(shopTarget=True, shopInfluence=realm.upper(), shopActions=1,
                            realmTarget=committed, realmHand={}, shopTps=20, shopXP=0)
                expect(shopSneak=False)
                key('F1')
                mark(view, shopFrozen=True, shopTicks=50)
                record(name, **done)
                if view == 'reach':
                    # A second preview and confirmation cannot change an assigned influence.
                    mark(opposite, shopControl=other, shopSneak=False)
                    rejected(name + '-assigned', **done)
                    process('xdotool', 'keydown', 'Shift_L')
                    try:
                        expect(shopSneak=True)
                        time.sleep(.2)
                        mark(opposite, shopControl=other, shopSneak=True)
                        rejected(name + '-permanent', **done)
                    finally:
                        process('xdotool', 'keyup', 'Shift_L')
                    expect(shopSneak=False)
                mark('target', shopHit=True, shopHandEmpty=True, **done)
                use()
                expect(shopTarget=False, shopHandEmpty=False, realmHand=committed, realmTarget={},
                       shopActions=1, shopInfluence=realm.upper(), shopXP=0)
                takes.append(dict(clip=name, slot=slot, before=start, returned=committed))
                print('REALM_SEAT', name, 'verified', flush=True)
    result = {'pass': True, 'scope': 'realms_willow', 'route': 'seal', 'clips': clips, 'takes': takes}
    seat = os.environ.get('REALM_LIFT', 'original')
    counts = {220: 0, 192: 0}
    for line in (qa / 'client.log').read_text(errors='replace').splitlines():
        if not line.startswith('SEAL_EDGE '):
            continue
        _, tick, x, tilt, size, bottom, top, edges, total = map(float, line.split()[1:])
        assert total - edges == 8 and edges in counts and (x, tilt, size) == (0, 30, 10), line
        baseline = 13.054889 if edges == 220 else 14.408054
        expected = {'original': baseline, 'shallow': baseline + .591946, 'flush': 15}[seat]
        assert abs(bottom - expected) < .0001, line
        if tick > 0:
            counts[int(edges)] += 1
    assert all(counts.values()), counts
    result.update(seat=seat, samples=counts)
    (qa / 'result.json').write_text(json.dumps(result, indent=2))
