"""One native, uninterrupted Survival take per workshop. No time controls or camera cuts."""
import json
import time

from workshops import finish_clip, record_clip


def run(qa, process, chat, command, expect, capture, wait_for):
    wave = qa / 'wash_archive.wav'
    result = dict(scope='wash_archive', route='wash-stance', takes=[], clips={})

    def key(k):
        process('xdotool', 'key', str(k))

    def cycle(bath):
        name = ('bluefall' if bath else 'archive') + '-stance'
        common = dict(shopKind='BATH' if bath else 'UNVEILER', shopLayout=1, shopDesign=0 if bath else 1,
                      shopTps=20, shopFrozen=False, shopHudHidden=False, shopXP=25, shopFormed=True,
                      washStance=True, washError='')
        empty = dict(shopTarget=False, washSeat=0, washHand=1, washInventory=1)
        loaded = dict(shopTarget=True, washSeat=1, washHand=0, washInventory=0)
        hits, moments = [], {}

        def mark(where, **fields):
            command('shop_treatment', mark='stance-' + where)
            return expect(shopScene='treatment_stance-' + where, **common, **fields)

        def click(label, where, control, crouch=False, **fields):
            mark(where, shopSneak=crouch, **fields)
            time.sleep(.36)  # Let crouching and the look packet settle, past the four-tick use cooldown.
            state = expect(shopPhase=0, shopHit=True, shopControl=control, shopSneak=crouch,
                           washLegal=True, **common, **fields)
            capture(name + '-' + label, 0)
            hits.append(dict(action=label, pick=state['shopPick'], control=control,
                             distance=state['washDistance'], crouching=crouch, seconds=elapsed()))
            process('xdotool', 'click', '3')

        def elapsed():
            return round(time.monotonic() - start, 3)

        def action(label, choice, index, before, after):
            port = 'button' if bath else 'stamp'
            click(label + '-review', port, 'PULL', shopChoice=choice, **loaded, **before)
            time.sleep(.4)
            expect(shopPhase=0, shopChoice=choice, washCompleted=index, **common, **loaded, **before)
            process('xdotool', 'keydown', 'Shift_L')
            try:
                expect(shopSneak=True, **common)
                time.sleep(.22)
                click(label + '-confirm', port, 'PULL', True, shopChoice=choice, **loaded, **before)
                expect(shopPhase=5, shopChoice=choice, **common, **loaded, **after)
            finally:
                process('xdotool', 'keyup', 'Shift_L')
            mark('watch', shopSneak=False, shopPhase=5, shopChoice=choice, **loaded, **after)
            for tick in ((20, 31) if bath else ((15, 24) if index == 0 else (15, 32))):
                state = wait_for(lambda s: s.get('shopPhase') == 5 and s.get('washTicks', 0) >= 50*index + tick-1,
                                 name + ' ' + label)
                still = f'{name}-{label}-t{tick}'
                moments[still] = dict(seconds=elapsed(), sampledTick=state['washTicks'] - 50*index,
                                      remaining=state['shopTicks'])
                capture(still, 0)
            expect(shopPhase=0, shopTicks=0, washCompleted=index+1, washTicks=50*(index+1),
                   **common, **loaded, **after)
            time.sleep(.38)

        key(1)
        initial = mark('bath' if bath else 'archive', shopPhase=0, shopQuality=80, shopLocked=False,
                       shopOffers=0 if bath else 3, washActions=0, washTicks=0, **empty)
        rolls = initial['washRolls']
        before = dict(shopQuality=80, washRolls=rolls, washActions=0, shopLocked=False,
                      shopOffers=0 if bath else 3)
        if bath:
            done = dict(before, shopQuality=90, washActions=1)
        else:
            offers = initial['shopArchiveOffers']
            assert len(offers) == 3 and rolls[0]['id'] == 'examplemod:ancient_modifier', initial
            before.update(shopArchiveOffers=offers, shopLockId='')
            revealed = dict(before, shopOffers=0, shopArchiveOffers=[], washActions=1,
                            washRolls=[dict(offers[1], qualityScale=.8), *rolls[1:]])
            done = dict(revealed, shopLocked=True, shopLockId=offers[1]['id'], washActions=2)
        with record_clip(qa, name, fps=24):
            start = time.monotonic()
            offset = wave.stat().st_size
            time.sleep(.55)
            click('place', 'target', 'FRAME', **empty, **before)
            expect(shopPhase=0, shopChoice=0, **common, **loaded, **before)
            capture(name + '-loaded', .5)
            if bath:
                action('restore', 0, 0, before, done)
            else:
                click('lens', 'lens', 'SELECT', shopChoice=0, **loaded, **before)
                expect(shopPhase=0, shopChoice=1, **common, **loaded, **before)
                capture(name + '-selected', .45)
                action('reveal', 1, 0, before, revealed)
                action('lock', 8, 1, revealed, done)
            click('collect', 'collect', 'FRAME', **loaded, **done)
            end = expect(shopPhase=0, washCollected=True, washTicks=50 if bath else 100,
                         **common, **empty, **done)
            capture(name + '-returned', .65)
            time.sleep(.4)
        clip = finish_clip(qa / 'captures' / (name + '.mp4'), wave, offset, end['washTicks'])
        assert any(stream['codec_type'] == 'audio' for stream in clip['streams']), clip
        result['clips'][name] = clip
        labels = ('center', 'left', 'right', 'upper', 'lower')
        result['takes'].append(dict(clip=name, facing='SOUTH', stance=[0, 0, 3], hits=hits, moments=moments,
                                    before=before, returned={k: end[k] for k in done}, inventory=end['washInventory'],
                                    xp=end['shopXP'], ticks=end['washTicks'], cycles=end['washCompleted'],
                                    clearTicks=[dict(zip(labels, values)) for values in end['washClear']]))
        (qa / 'wash-stance-checkpoint.json').write_text(json.dumps(result, indent=2))
        print(name, 'passed', flush=True)

    key('Escape')
    expect(screen='InGame', windowWidth=1280, windowHeight=720)
    for cmd in ('difficulty peaceful', 'time set noon', 'experience add @s 25 points'):
        chat(cmd)
    process('xdotool', 'keydown', 'F3', 'key', 'd', 'keyup', 'F3')
    cycle(True)
    cycle(False)
    (qa / 'result.json').write_text(json.dumps({'pass': True, **result}, indent=2))
    print('WASH_STANCE_PASS', flush=True)
