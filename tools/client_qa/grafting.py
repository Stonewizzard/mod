"""CLIENT_QA_SCOPE=grafting. Two native Survival transfers at the same real Engine."""
import json
import time


def run(qa, process, chat, command, expect, capture, wait_for):
    def key(value):
        process('xdotool', 'key', str(value))

    def use():
        time.sleep(.35)
        process('xdotool', 'click', '3')

    def mark(where, **fields):
        command('shop_treatment', mark='graft-' + where)
        return expect(shopScene='graft_' + where, shopKind='GRAFTING', shopFormed=True,
                      shopLayout=0, shopXP=25, **fields)

    key('Escape')
    expect(screen='InGame', windowWidth=1280, windowHeight=720)
    chat('difficulty peaceful')
    chat('time set noon')
    chat('experience add @s 25 points')
    process('xdotool', 'keydown', 'F3', 'key', 'd', 'keyup', 'F3')
    mark('setup', shopPhase=0, graftStance=True, shopTarget=False, shopDonor=False)
    results = []
    for view, slot, choice in [('operator', 1, 9), ('angle', 3, 8)]:
        prefix = 'grafting-' + view + '-'
        hits = {}

        def aim(where, port, **fields):
            state = mark(where, shopPhase=0, shopControl=port, graftStance=True,
                         shopSneak=where == 'confirm', **fields)
            hits[where] = state['graftDistance']
            assert hits[where] <= 4.5, hits
            return state['graftHand']

        key(slot)
        tip = aim('target', 'TARGET', shopHandCount=1, shopTarget=False, shopDonor=False)
        assert len(tip) == 1 and tip[0]['id'] == 'examplemod:aquatic', tip
        use()
        expect(shopHandEmpty=True, graftTarget=tip)
        key(slot + 1)
        bridge = aim('donor', 'DONOR', shopHandCount=1, graftTarget=tip)
        assert [r['id'] for r in bridge] == ['examplemod:mining_speed', 'examplemod:fortune'], bridge
        use()
        loaded = dict(graftTarget=tip, graftDonor=bridge, shopHandEmpty=True)
        aim('select', 'SELECT', shopChoice=8, **loaded)
        if choice == 9:
            use()
            expect(shopChoice=9, **loaded)
            capture(prefix + 'selected', .35)
        aim('review', 'PULL', shopChoice=choice, **loaded)
        use()
        capture(prefix + 'review', .45)
        process('xdotool', 'keydown', 'Shift_L')
        try:
            expect(shopSneak=True)
            aim('confirm', 'PULL', shopChoice=choice, **loaded)
            mark('hold', shopFrozen=True, shopPhase=0, shopControl='PULL')
            use()
            expect(shopSneak=True, shopPhase=5, shopTicks=50, shopChoice=choice, **loaded)
        finally:
            process('xdotool', 'keyup', 'Shift_L')
        expect(shopSneak=False)
        key('F1')
        if view == 'angle':
            mark('wide', shopFrozen=True, shopTicks=50, shopHudHidden=True, **loaded)
            capture('grafting-wide', .75)
        mark(view, shopFrozen=True, shopTicks=50, shopHudHidden=True, **loaded)
        capture(prefix + 'loaded', .75)
        mark('run', shopFrozen=False, shopTps=5, shopPhase=5, **loaded)
        for tick, label in [(7, 'grip'), (20, 'lens'), (32, 'seat'), (42, 'return')]:
            state = wait_for(lambda s: s.get('shopTicks', 50) <= 50 - tick, prefix + label)
            assert state['shopPhase'] == 5 and state['shopChoice'] == choice, state
            assert view != 'operator' or state['graftStance'], state
            capture(prefix + label, 0)
        output = tip + [dict(bridge[choice - 8], qualityScale=.8)]
        expect(shopPhase=0, shopTicks=0, shopTargetCount=1, shopDonorCount=0, graftTarget=output)
        capture(prefix + 'settled')
        mark('back', shopTps=20, graftStance=True)
        key('F1')
        aim('collect', 'TARGET', shopHandEmpty=True, graftTarget=output)
        use()
        expect(shopHandCount=1, graftHand=output, graftActions=1, graftQuality=80,
               shopTarget=False, shopDonor=False, shopXP=25, graftStance=True)
        capture(prefix + 'collected', .35)
        results.append(dict(view=view, hits=hits, choice=choice, before=tip, donor=bridge, after=output))
        print('GRAFTING_PASS', results[-1], flush=True)
    result = {'pass': True, 'scope': 'grafting', 'ticks': 50, 'tps': 5, 'runs': results}
    (qa / 'result.json').write_text(json.dumps(result, indent=2))
