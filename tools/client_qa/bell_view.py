"""Place a Creative Bell, then record one grounded, uninterrupted Survival annulment."""
import json
import os
import time

from workshops import finish_clip, record_clip


def run(qa, process, chat, command, expect, capture, wait_for):
    view = os.environ['BELL_VIEW']
    if view not in ('south', 'east'):
        raise ValueError(view)
    front = view.upper()
    name = 'bell-view-' + view
    hits = {}
    fixed = dict(screen='InGame', bellView=front, bellFeet=True, bellHud=True)
    creative = dict(fixed, bellMode='CREATIVE', bellItem='examplemod:creaking_heart_bell')
    formed = dict(shopKind='BELL', shopFormed=True, shopLayout=0, shopDesign=0, bellFacing=front,
                  shopTps=20, bellFrozen=False)
    survival = dict(fixed, **formed, bellMode='SURVIVAL', shopXP=23)

    def mark(step):
        command('shop_bell', mark='view-' + step)

    def use():
        process('xdotool', 'click', '3')

    def read(label, *, held, after=0, turning=False, **fields):
        def ready(state):
            proof = state.get('bellProof') or {}
            if 'error' in proof:
                raise AssertionError((label, proof))
            return (proof.get('held') == held and proof['ticks'] >= after
                    and (turning or not proof['turning'])
                    and all(state.get(k) == v for k, v in survival.items())
                    and all(state.get(k) == v for k, v in fields.items()))

        return wait_for(ready, name + ' ' + label, timeout=40)

    def sight(step, control, *, held=0, rolls=2, ticks=0):
        mark(step)
        view_fields = dict(shopScene='bell_view-' + step, shopHit=True, shopControl=control,
                           bellAimed=True, bellLegal=True, shopPhase=0,
                           shopSneak=step == 'confirm', shopHandEmpty=held == 0,
                           bellHandRolls=rolls if held else 0, bellTargetRolls=0 if held else rolls)
        read(step, held=held, after=ticks, **view_fields)
        capture(name + '-' + step, .36)
        state = read(step, held=held, after=ticks, **view_fields)
        hits[step] = dict(distance=state['bellReach'], cell=state['shopPick'],
                          control=control, crouching=state['shopSneak'])

    process('xdotool', 'key', 'Escape')
    expect(screen='InGame', windowWidth=1280, windowHeight=720)
    chat('difficulty peaceful')
    chat('time set noon')
    chat('experience add @s 23 points')
    chat('give @s examplemod:creaking_heart_bell')
    process('xdotool', 'key', '1')
    process('xdotool', 'keydown', 'F3', 'key', 'd', 'keyup', 'F3')
    mark(view)
    expect(**creative)
    mark('floor')
    floor = expect(**creative, bellFloor=True, bellAimed=True, bellLegal=True)
    hits['placement'] = dict(distance=floor['bellReach'], face='UP', creative=True)
    capture(name + '-placement', .4)
    use()
    expect(**creative, **formed)
    capture(name + '-placed', .65)

    # The only mode change and supply happen before recording. Same feet as placement.
    mark('parts')
    read('supplied', held=1, bellAimed=True, shopPhase=0, shopTarget=False, bellHandRolls=2)
    wave = qa / 'bell.wav'
    with record_clip(qa, name, fps=24):
        offset = wave.stat().st_size
        time.sleep(.6)
        sight('stump', 'TARGET', held=1)
        use()
        seated = dict(shopTarget=True, bellTargetRolls=2, shopPhase=0, shopChoice=16, shopHandEmpty=True)
        read('seated', held=0, **seated)
        capture(name + '-seated', .45)
        sight('stone', 'PULL')
        use()
        capture(name + '-review', .65)
        read('review', held=0, shopSneak=False, shopControl='PULL', **seated)
        process('xdotool', 'keydown', 'Shift_L')
        try:
            read('crouched', held=0, shopSneak=True, **seated)
            sight('confirm', 'PULL')
            use()
            ringing = dict(shopPhase=5, bellDuration=168, bellTargetRolls=1, shopHandEmpty=True)
            read('confirmed', held=0, after=1, turning=True, **ringing)
        finally:
            process('xdotool', 'keyup', 'Shift_L')
        # The observer turns toward the bell on the first active server tick.
        # Captures sample the live take. The server records exact strike ticks.
        for tick, label in ((28, 'lift'), (58, 'swing'), (90, 'return')):
            read(label, held=0, after=tick, bellAimed=True, shopSneak=False, **ringing)
            capture(name + '-' + label, 0)
        read('settled', held=0, after=168, shopPhase=0, shopTicks=0, bellDuration=0,
             shopTarget=True, bellTargetRolls=1)
        capture(name + '-settled', .7)
        sight('collect', 'TARGET', rolls=1, ticks=168)
        use()
        end = read('collected', held=1, after=168, shopTarget=False, bellHandRolls=1, shopPhase=0)
        proof = end['bellProof']
        assert proof['collected'] and proof['ticks'] == 168 and proof['peals'] == [61, 78, 95], proof
        capture(name + '-returned', .65)
    clip = finish_clip(qa / 'captures' / (name + '.mp4'), wave, offset, duration=168)
    assert any(s['codec_type'] == 'audio' and s['channels'] == 2 for s in clip['streams']), clip
    result = dict(scope='bell', route='player-view', facing=front, clip=name, media=clip, hits=hits,
                  tps=20, xp=end['shopXP'], **proof)
    (qa / 'result.json').write_text(json.dumps({'pass': True, **result}, indent=2))
    print('BELL_VIEW_PASS', result, flush=True)
