"""Four Survival transfers. GRAFT_SURVIVAL=1 builds with a Rune of Transfer instead of the Creative item."""
import json
import os
import time


def prepare_frame(chat):
    # Relative to graft-place, stage only the loose construction blocks, facing south.
    # Leave the rune socket at ~ ~ ~-4 empty. No formed blocks or saved data are supplied.
    for command in (
        'fill ~-4 ~ ~-5 ~3 ~1 ~-3 examplemod:runestone',
        'fill ~-3 ~ ~-6 ~2 ~1 ~-6 examplemod:runestone',
        'fill ~-1 ~ ~-3 ~ ~1 ~-3 air',
        'fill ~-1 ~1 ~-6 ~ ~1 ~-4 air',
        'setblock ~ ~ ~-4 air',
        'fill ~-1 ~1 ~-5 ~ ~1 ~-5 examplemod:runic_sluice[axis=x]',
        'setblock ~-3 ~1 ~-3 examplemod:runic_dial[facing=south]',
        'setblock ~2 ~1 ~-3 examplemod:runic_valve[facing=south]',
        'setblock ~-3 ~1 ~-4 examplemod:runic_intake[facing=south]',
        'fill ~-3 ~2 ~-5 ~-2 ~2 ~-5 examplemod:runestone',
        'fill ~1 ~2 ~-5 ~2 ~2 ~-5 examplemod:runestone',
        'setblock ~-3 ~2 ~-4 examplemod:runeglass',
        'setblock ~2 ~2 ~-4 examplemod:runeglass',
        'fill ~-2 ~3 ~-6 ~1 ~3 ~-5 examplemod:runestone',
        'fill ~-1 ~3 ~-6 ~ ~3 ~-6 air',
        'fill ~-1 ~3 ~-5 ~ ~4 ~-5 examplemod:runeglass',
        'fill ~-2 ~4 ~-6 ~1 ~4 ~-6 examplemod:runestone',
    ):
        chat(command)
    chat('gamemode survival')
    chat('give @s[gamemode=survival] examplemod:transfer_rune')
    # At 22 degrees the player hits the floor through the central gap, 4.32 blocks away.
    chat('tp @s ~ ~ ~ 180 22')


def run(qa, process, chat, command, expect, capture, wait_for):
    survival = os.environ.get('GRAFT_SURVIVAL') == '1'
    layout = 2 if survival else 0

    def key(value):
        process('xdotool', 'key', str(value))

    def use():
        time.sleep(.35)
        process('xdotool', 'click', '3')

    def mark(where, **fields):
        command('shop_treatment', mark='graft-' + where)
        return expect(shopScene='graft_' + where, shopKind='GRAFTING', shopFormed=True,
                      shopLayout=layout, shopXP=25, **fields)

    key('Escape')
    expect(screen='InGame', windowWidth=1280, windowHeight=720)
    chat('difficulty peaceful')
    chat('time set noon')
    chat('experience add @s 25 points')
    if not survival:
        chat('give @s examplemod:grafting_engine')
    key(1)
    command('shop_treatment', mark='graft-place')
    expect(graftPlacement=True)
    if survival:
        prepare_frame(chat)
        process('xdotool', 'keydown', 'F3', 'key', 'd', 'keyup', 'F3')
    capture('grafting-place')
    use()
    expect(shopKind='GRAFTING', shopFormed=True, shopLayout=layout, shopHandEmpty=survival)
    if survival:
        capture('grafting-survival-formed', 1.75)
    process('xdotool', 'keydown', 'F3', 'key', 'd', 'keyup', 'F3')
    preview = not survival and os.environ.get('TEST_COMPONENT') == '1'
    if preview:
        capture('test-component-placed')
        chat('give @s examplemod:universal_test_component')
        key(2)
        process('xdotool', 'keydown', 'F3', 'key', 'd', 'keyup', 'F3')
        for seat in ('target', 'donor'):
            mark(seat, shopControl=seat.upper(), shopHandCount=1, shopPhase=0)
            if seat == 'target':
                mark('hold', shopFrozen=True, shopControl='TARGET')
            use()
            expect(shopPhase=5, shopChoice=8, shopTarget=True, shopDonor=True, shopHandCount=1)
            if seat == 'target':
                mark('operator', shopTicks=50, shopFrozen=True)
                # Finish each step before the next command replaces its remaining ticks.
                mark('grip', shopFrozen=True)
                wait_for(lambda s: s.get('shopTicks') in (43, 44), 'grip')
                capture('test-component-grip')
                mark('lens', shopFrozen=True)
                wait_for(lambda s: s.get('shopTicks') in (30, 31), 'mid-cycle')
                capture('test-component-target')
                mark('normal', shopFrozen=False, shopTps=20)
            else:
                expect(shopFrozen=False, shopTps=20)
            expect(shopTicks=0, shopPhase=0, shopTarget=False, shopDonor=False, shopXP=25, shopHandCount=1)
        capture('test-component-cleared')
        print('TEST_COMPONENT_PASS: Both Creative rails cleared. Testing real work on the same Engine.', flush=True)

    mark('setup', shopPhase=0, graftStance=True, shopTarget=False, shopDonor=False)
    results = []
    for view, slot, choice, recipient, donor in [
        ('operator', 1, 9, 'PICKAXE_LEFT', 'PICKAXE_BRIDGE'),
        ('angle', 3, 8, 'PICKAXE_LEFT', 'PICKAXE_BRIDGE'),
        ('give', 5, 9, 'TOOL_CONNECTOR', 'TOOL_HANDLE'),
        ('take', 7, 9, 'TOOL_HANDLE', 'TOOL_CONNECTOR'),
    ]:
        utility = view in ('give', 'take')
        prefix = 'grafting-' + view + '-'
        hits = {}

        def aim(where, port, **fields):
            state = mark(where, shopPhase=0, shopControl=port, graftStance=True,
                         shopSneak=where == 'confirm', **fields)
            hits[where] = state['graftDistance']
            assert hits[where] <= 4.5, hits
            return state

        key(slot)
        before = aim('target', 'TARGET', shopHandCount=1, shopTarget=False, shopDonor=False,
                     graftItem=recipient, graftQuality=80, graftActions=0)
        tip = before['graftHand']
        assert len(tip) == 1 and tip[0]['id'] == ('examplemod:reinforced' if utility else 'examplemod:aquatic'), tip
        use()
        expect(shopHandEmpty=True, graftTarget=tip)
        key(slot + 1)
        bridge = aim('donor', 'DONOR', shopHandCount=1, graftTarget=tip, graftItem=donor)['graftHand']
        ids = ['reinforced', 'mending_boost'] if utility else ['mining_speed', 'fortune']
        assert [r['id'] for r in bridge] == ['examplemod:' + i for i in ids], bridge
        use()
        loaded = dict(graftTarget=tip, graftDonor=bridge, shopHandEmpty=True)
        aim('select', 'SELECT', shopChoice=9 if utility else 8, **loaded)
        if choice == 9:
            use()
            expect(shopChoice=9, **loaded)
            if not utility:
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
        frames = [(7, 'grip'), (20, 'lens'), (32, 'seat'), (42, 'return')]
        if utility:
            for tick, label in frames:
                mark(label, shopFrozen=True, shopPhase=5, shopChoice=choice, **loaded)
                # Running stations sync on even game ticks, so the client can trail by one.
                wait_for(lambda s: s.get('shopTicks') in (50 - tick, 51 - tick), prefix + label)
                capture(prefix + label, .35)
            mark('normal', shopFrozen=False, shopTps=20)
        elif view == 'operator':
            mark('run', shopFrozen=False, shopTps=5, shopPhase=5, **loaded)
            for tick, label in frames:
                state = wait_for(lambda s: s.get('shopTicks', 50) <= 50 - tick, prefix + label)
                assert state['shopPhase'] == 5 and state['shopChoice'] == choice and state['graftStance'], state
                capture(prefix + label, 0)
        else:
            mark('normal', shopFrozen=False, shopTps=20, shopPhase=5, **loaded)
        output = tip + [dict(bridge[choice - 8], qualityScale=.8)]
        expect(shopPhase=0, shopTicks=0, shopTargetCount=1, shopDonorCount=0, graftTarget=output)
        capture(prefix + 'settled')
        mark('back', shopTps=20, graftStance=True)
        key('F1')
        aim('collect', 'TARGET', shopHandEmpty=True, graftTarget=output)
        use()
        expect(shopHandCount=1, graftHand=output, graftActions=1, graftQuality=80,
               graftItem=recipient, graftSeed=before['graftSeed'],
               shopTarget=False, shopDonor=False, shopXP=25, graftStance=True)
        capture(prefix + 'collected', .35)
        results.append(dict(view=view, hits=hits, choice=choice, before=tip, donor=bridge, after=output,
                            recipient=recipient, source=donor, seed=before['graftSeed'],
                            tps=5 if view == 'operator' else 20, stepped=utility))
        print('GRAFTING_PASS', results[-1], flush=True)
    result = {'pass': True, 'scope': 'grafting', 'layout': layout, 'ticks': 50, 'runs': results}
    if preview:
        result['creativePreviews'] = ['target', 'donor']
    (qa / 'result.json').write_text(json.dumps(result, indent=2))
