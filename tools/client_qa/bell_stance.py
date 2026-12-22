"""One continuous HUD take per facing. After setup only the player's gaze and native controls change."""
import json
import time

from workshops import finish_clip, record_clip


def run(qa, process, chat, command, expect, capture, wait_for):
    takes = []
    clips = {}
    wave = qa / 'bell.wav'

    def use():
        time.sleep(.36)
        process('xdotool', 'click', '3')

    process('xdotool', 'key', 'Escape')
    expect(screen='InGame', windowWidth=1280, windowHeight=720)
    chat('difficulty peaceful')
    chat('time set noon')
    chat('experience add @s 25 points')
    chat('give @s examplemod:creaking_heart_bell')
    process('xdotool', 'key', '1')
    command('shop_bell', mark='place')
    expect(bellPlacement=True)
    process('xdotool', 'keydown', 'F3', 'key', 'd', 'keyup', 'F3')
    capture('bell-stance-placement')
    use()
    expect(shopKind='BELL', bellFacing='SOUTH', shopFormed=True, shopLayout=0, shopDesign=0)

    def cycle(facing):
        name = 'bell-stance-' + facing.lower()
        hits = {}
        fixed = dict(bellFacing=facing, bellGrounded=True, bellFrozen=False, bellError='',
                     shopFormed=True, shopKind='BELL', shopLayout=0, shopDesign=0, shopDonor=False,
                     shopHudHidden=False, shopXP=25, shopTps=20, screen='InGame')

        def check(**fields):
            wanted = dict(fixed, **fields)

            def ready(state):
                if state.get('bellError'):
                    raise AssertionError((name, state))
                return all(state.get(k) == v for k, v in wanted.items())
            return wait_for(ready, str(wanted))

        def mark(where, **fields):
            command('shop_bell', mark='stance-' + where)
            return check(shopScene='bell_stance-' + where, **fields)

        def sight(where, control, **fields):
            state = mark(where, shopPhase=0, shopHit=True, shopControl=control, bellLegal=True,
                         shopSneak=where == 'confirm', **fields)
            hits[where] = dict(pick=state['shopPick'], distance=state['bellDistance'],
                               control=control, crouching=state['shopSneak'])
            return state

        mark('setup-' + facing, shopPhase=0, bellElapsed=0, shopTarget=False, bellHandRolls=2)
        before = sight('stump', 'TARGET', shopTarget=False, bellHandRolls=2)['bellHand']
        assert (before['part'], before['quality'], before['actions']) == ('PICKAXE_LEFT', 80, 0)
        assert len(before['rolls']) == 2
        loaded = dict(shopTarget=True, bellTarget=before, shopHandEmpty=True, shopChoice=16, bellElapsed=0)
        with record_clip(qa, name, fps=24):
            offset = wave.stat().st_size
            time.sleep(.7)
            use()
            check(shopPhase=0, **loaded)
            time.sleep(.45)
            sight('preview', 'PULL', **loaded)
            use()
            if facing == 'SOUTH':
                capture(name + '-review', .4)
            time.sleep(.8)
            check(shopPhase=0, shopSneak=False, **loaded)
            process('xdotool', 'keydown', 'Shift_L')
            try:
                check(shopSneak=True, **loaded)
                sight('confirm', 'PULL', **loaded)
                use()
                active = check(shopPhase=5, bellDuration=168, shopChoice=16, bellTargetRolls=1,
                               shopHandEmpty=True, shopTarget=True)
            finally:
                process('xdotool', 'keyup', 'Shift_L')
            output = active['bellTarget']
            remaining, = output['rolls']
            assert remaining in before['rolls'] and output == dict(before, actions=1, rolls=[remaining])
            mark('watch', shopSneak=False, shopPhase=5, bellTarget=output, shopHandEmpty=True)
            settled = dict(bellDone=True, bellElapsed=168, bellStrikes=[61, 78, 95], shopTicks=0,
                           bellDuration=0, shopHandEmpty=True, bellTarget=output)
            check(shopPhase=0, **settled)
            time.sleep(.5)
            sight('collect', 'TARGET', **settled)
            use()
            end = check(bellCollected=True, bellElapsed=168, shopPhase=0, shopTarget=False,
                        bellTarget={}, bellHand=output, bellHandRolls=1, shopSneak=False)
            time.sleep(.85)
        clip = finish_clip(qa / 'captures' / (name + '.mp4'), wave, offset, duration=168, fps=24)
        assert any(s['codec_type'] == 'audio' for s in clip['streams']), clip
        clips[name] = clip
        takes.append(dict(clip=name, facing=facing, stance=[32, 0, -69], stanceUnits='sixteenths',
                          placement='Creative click' if facing == 'SOUTH' else 'WorkshopPattern.build',
                          hits=hits, before=before, atConfirm=output, returned=end['bellHand'],
                          xp=end['shopXP'], ticks=end['bellElapsed'], strikes=end['bellStrikes']))
        print(name, 'passed', flush=True)

    for facing in ('SOUTH', 'WEST', 'NORTH', 'EAST'):
        cycle(facing)
    result = dict(scope='bell', route='bell-stance', takes=takes, clips=clips)
    (qa / 'result.json').write_text(json.dumps({'pass': True, **result}, indent=2))
    print('BELL_STANCE_PASS', flush=True)
