"""Three consecutive treatments of the same part with feet planted and the HUD visible."""
import json
import time

from workshops import finish_clip, record_clip


def run(qa, process, chat, command, expect, capture, wait_for):
    name = 'cinder-stance'
    wave = qa / 'cinder_native.wav'
    takes = []
    stance = dict(reachFacing='SOUTH', reachStance=True, reachError='', shopTps=20, shopFrozen=False,
                  shopXP=25, shopHudHidden=False, shopKind='TRANSFER', shopFormed=True, shopLayout=1, shopDesign=0)

    def key(value):
        process('xdotool', 'key', str(value))

    def use():
        time.sleep(.36)
        process('xdotool', 'click', '3')

    def check(**fields):
        wanted = dict(stance, **fields)

        def ready(state):
            if state.get('reachError'):
                raise AssertionError((name, state))
            return all(state.get(k) == v for k, v in wanted.items())
        return wait_for(ready, str(wanted))

    def mark(where, **fields):
        command('shop_treatment', mark='reach-' + where)
        if not where.startswith('setup-'):
            fields['reachAim'] = where
        return check(shopScene='treatment_reach-' + where, **fields)

    def cycle(index, operation, previous, spare):
        hits = {}

        def sight(where, control, **fields):
            state = mark(where, shopPhase=0, reachRound=index, shopHit=True, shopControl=control,
                         reachLegal=True, shopSneak=where == 'confirm', **fields)
            hits[where] = dict(pick=state['shopPick'], distance=state['reachDistance'],
                               control=state['shopControl'], crouching=state['shopSneak'])
            return state

        key(1 if index == 0 else 2)
        tip = sight('target', 'FRAME', shopHandCount=1, shopTargetCount=0, shopDonorCount=0)['cinderHand']
        assert (tip['part'], tip['quality'], tip['actions']) == ('PICKAXE_LEFT', 80, index), tip
        assert previous is None or previous == tip
        use()
        check(cinderTarget=tip, shopHandCount=0, shopDonorCount=0)
        donor = {}
        if operation != 'annul':
            key(2 if index == 0 else 3)
            donor = sight('cup', 'FRAME', shopHandCount=1, cinderTarget=tip)['cinderHand']
            assert donor and (spare is None or donor == spare)
            use()
        loaded = dict(shopTargetCount=1, shopDonorCount=int(bool(donor)), shopHandCount=0,
                      cinderTarget=tip, cinderDonor=donor)
        choice = check(shopPhase=0, **loaded)['shopChoice']
        if operation == 'upgrade':
            assert choice == 0 and donor['part'] == 'PICKAXE_BRIDGE'
            sight('stud', 'SELECT', shopChoice=0, **loaded)
            for selected in (1, 0):
                use()
                check(shopPhase=0, shopChoice=selected, shopControl='SELECT', reachAim='stud', **loaded)
                time.sleep(.45)
        elif operation == 'annul':
            assert choice == 16
        else:
            assert choice in (8, 9)
        loaded['shopChoice'] = choice
        sight('key', 'PULL', **loaded)
        use()
        time.sleep(.85)
        check(shopPhase=0, shopSneak=False, shopControl='PULL', **loaded)
        process('xdotool', 'keydown', 'Shift_L')
        try:
            check(shopSneak=True)
            sight('confirm', 'PULL', **loaded)
            use()
            active = check(shopPhase=5, shopChoice=choice, shopHandCount=0, cinderDonor=donor)
        finally:
            process('xdotool', 'keyup', 'Shift_L')
        rolls = tip['rolls'].copy()
        if operation == 'upgrade':
            source = donor['rolls'][0]
            assert source['id'] == rolls[0]['id'] == 'examplemod:mining_speed'
            assert (rolls[0]['tierRank'], source['tierRank'], rolls[0]['scaling']) == (6, 3, 'A')
            rolls[0] = dict(rolls[0], value=source['value'], tierRank=source['tierRank'], tierId=source['tierId'])
        elif operation == 'annul':
            remaining, = active['cinderTarget']['rolls']
            assert remaining in rolls and len(rolls) == 2
            rolls = [remaining]
        else:
            source = donor['rolls'][choice - 8]
            assert len(rolls) == 1 and source['id'] != rolls[0]['id']
            rolls.append(dict(source, qualityScale=tip['quality'] / 100))
        output = dict(tip, rolls=rolls, actions=index + 1)
        assert active['cinderTarget'] == (output if choice == 16 else tip)
        watch = mark('watch', shopSneak=False, shopPhase=5, **dict(loaded, cinderTarget=active['cinderTarget']))
        released, framed = watch['reachReleaseTick'], watch['reachFramedTick']
        assert 0 <= released < framed < released + 6 and framed < 50, watch
        done = dict(reachDone=True, reachTicks=50, shopChoice=16, shopTicks=0, shopHandCount=0,
                    shopTargetCount=1, shopDonorCount=0, cinderTarget=output, cinderDonor={})
        check(shopPhase=0, **done)
        time.sleep(.6)
        sight('collect', 'FRAME', **done)
        use()
        end = check(reachCollected=index == 2, reachRound=index + 1, reachTicks=0, shopPhase=0,
                    shopHandCount=1, shopTargetCount=0, shopDonorCount=0, cinderHand=output)
        takes.append(dict(operation=operation, hits=hits, choice=choice, ticks=50, before=tip, donor=donor,
                          releaseTick=released, framedTick=framed,
                          atConfirm=active['cinderTarget'], collected=end['cinderHand'], xp=end['shopXP']))
        print(name, operation, 'passed', flush=True)
        time.sleep(.6)
        return output

    key('Escape')
    expect(screen='InGame', windowWidth=1280, windowHeight=720)
    chat('difficulty peaceful')
    chat('time set noon')
    chat('experience add @s 25 points')
    process('xdotool', 'keydown', 'F3', 'key', 'd', 'keyup', 'F3')
    mark('setup-SOUTH', shopPhase=0, shopTargetCount=0, shopDonorCount=0, reachRound=0)
    with record_clip(qa, name, fps=24):
        offset = wave.stat().st_size
        time.sleep(.7)
        upgraded = cycle(0, 'upgrade', None, None)
        annulled = cycle(1, 'annul', upgraded, None)
        cycle(2, 'extract', annulled, takes[0]['before'])
    media = finish_clip(qa / 'captures' / (name + '.mp4'), wave, offset, 150)
    assert any(s['codec_type'] == 'audio' for s in media['streams'])
    capture(name + '-returned', .1)
    result = dict(scope='cinder_native', route=name, takes=takes, clips={name: media})
    (qa / 'result.json').write_text(json.dumps({'pass': True, **result}, indent=2))
    print('CINDER_STANCE_PASS', flush=True)
