"""Continuous Survival takes from floor level and the right-hand step."""
import json
import time

from workshops import finish_clip, record_clip


def run(part, qa, process, chat, command, expect, capture, wait_for):
    item, offer = {'bridge': ('examplemod:pickaxe_head_bridge', 1),
                   'handle': ('examplemod:ancient_tool_handle', 2)}[part]
    wave = qa / 'wash_archive.wav'
    result = dict(scope='wash_archive', route='component-contact', part=part, item=item,
                  slot=0, tps=20, takes=[], clips={})

    def key(k):
        process('xdotool', 'key', str(k))

    def take(bath, step):
        view = 'step' if step else 'hud'
        name = ('bluefall' if bath else 'archive') + '-' + part + '-' + view
        common = dict(shopKind='BATH' if bath else 'UNVEILER', shopLayout=1, shopDesign=0 if bath else 1,
                      shopTps=20, shopFrozen=False, shopHudHidden=step, shopXP=25, shopFormed=True,
                      contactStance=True, contactError='', contactItem=item, contactSlot=0, shopAmount=1)
        held = dict(shopTarget=False, shopHandEmpty=False, contactInventory=1)
        loaded = dict(shopTarget=True, shopHandEmpty=True, contactInventory=0)
        hits, moments = [], {}

        def mark(where, **fields):
            command('shop_treatment', mark='contact-' + where)
            return expect(shopScene='treatment_contact-' + where, **common, **fields)

        def elapsed():
            return round(time.monotonic() - start, 3)

        def click(label, where, control, crouch=False, **fields):
            mark(where, shopSneak=crouch, **fields)
            # Let the player's look packet settle and the four-tick use cooldown expire.
            time.sleep(.36)
            state = expect(shopPhase=0, shopHit=True, shopControl=control, shopSneak=crouch,
                           contactLegal=True, **common, **fields)
            capture(name + '-' + label, 0)
            hits.append(dict(action=label, pick=state['shopPick'], control=control, choice=state['shopChoice'],
                             distance=state['contactDistance'], crouching=crouch, seconds=elapsed()))
            process('xdotool', 'click', '3')

        def select(label, first, code, component):
            for choice in range(first, code):
                click(f'{label}-lens-{choice}', 'lens', 'SELECT', shopChoice=choice, **loaded, **component)
                expect(shopPhase=0, shopChoice=choice+1, **common, **loaded, **component)
            if first != code:
                capture(name + '-' + label + '-selected', .45)

        def action(label, choice, index, before, after):
            port = 'button' if bath else 'stamp'
            click(label + '-review', port, 'PULL', shopChoice=choice, **loaded, **before)
            time.sleep(.4)
            expect(shopPhase=0, shopChoice=choice, contactCompleted=index, **common, **loaded, **before)
            process('xdotool', 'keydown', 'Shift_L')
            try:
                expect(shopSneak=True, **common)
                time.sleep(.22)
                click(label + '-confirm', port, 'PULL', True, shopChoice=choice, **loaded, **before)
                expect(shopPhase=5, shopChoice=choice, **common, **loaded, **after)
            finally:
                process('xdotool', 'keyup', 'Shift_L')
            mark('watch', shopSneak=False, shopPhase=5, shopChoice=choice, **loaded, **after)
            for tick in ((20, 31) if bath else (15, 24 if index == 0 else 32)):
                state = wait_for(lambda s: s.get('shopPhase') == 5 and s.get('contactTicks', 0) >= 50*index + tick-1,
                                 name + ' ' + label)
                still = f'{name}-{label}-t{tick}'
                moments[still] = dict(seconds=elapsed(), sampledTick=state['contactTicks'] - 50*index,
                                      remaining=state['shopTicks'])
                capture(still, 0)
            expect(shopPhase=0, shopTicks=0, contactCompleted=index+1, contactTicks=50*(index+1),
                   **common, **loaded, **after)
            time.sleep(.38)

        key(1)
        initial = mark('setup-' + ('bath-' if bath else 'archive-') + view, shopPhase=0, shopQuality=80,
                       shopLocked=False, shopOffers=3, shopLockId='', shopActions=0, contactTicks=0, **held)
        rolls, offers = initial['shopArchiveRolls'], initial['shopArchiveOffers']
        hidden, = [i for i, roll in enumerate(rolls) if roll['id'] == 'examplemod:ancient_modifier']
        assert len(offers) == 3 and len(rolls) >= 3, initial
        before = dict(shopQuality=80, shopArchiveRolls=rolls, shopArchiveOffers=offers, shopActions=0,
                      shopLocked=False, shopLockId='', shopOffers=3)
        if bath:
            # The bath must not consume or reroll the part's three saved choices.
            done = dict(before, shopQuality=90, shopActions=1)
        else:
            # Reveal uses the saved offer index. Lock uses the index of the replaced roll.
            applied = rolls.copy()
            applied[hidden] = dict(offers[offer], qualityScale=initial['shopQuality']/100)
            revealed = dict(before, shopOffers=0, shopArchiveOffers=[], shopActions=1, shopArchiveRolls=applied)
            done = dict(revealed, shopLocked=True, shopLockId=applied[hidden]['id'], shopActions=2)
        mark('target', **held, **before)
        with record_clip(qa, name, fps=24):
            start = time.monotonic()
            offset = wave.stat().st_size
            time.sleep(.55)
            click('place', 'target', 'FRAME', **held, **before)
            expect(shopPhase=0, shopChoice=0, **common, **loaded, **before)
            capture(name + '-loaded', .5)
            if bath:
                action('restore', 0, 0, before, done)
            else:
                select('reveal', 0, offer, before)
                action('reveal', offer, 0, before, revealed)
                select('lock', 8, 8 + hidden, revealed)
                action('lock', 8 + hidden, 1, revealed, done)
            click('collect', 'target', 'FRAME', shopChoice=0, **loaded, **done)
            end = expect(shopPhase=0, contactCollected=True, contactTicks=50 if bath else 100,
                         **common, **held, **done)
            capture(name + '-returned', .65)
            time.sleep(.4)
        clip = finish_clip(qa / 'captures' / (name + '.mp4'), wave, offset, end['contactTicks'])
        assert any(stream['codec_type'] == 'audio' for stream in clip['streams']), clip
        result['clips'][name] = clip
        result['takes'].append(dict(clip=name, facing='SOUTH', stance=[1.5, 1, 2] if step else [0, 0, 3],
                                    hud=not step, hits=hits, moments=moments, before=before, hiddenIndex=hidden,
                                    returned={k: end[k] for k in done}, inventory=end['contactInventory'],
                                    xp=end['shopXP'], ticks=end['contactTicks'], cycles=end['contactCompleted']))
        (qa / 'contact-checkpoint.json').write_text(json.dumps(result, indent=2))
        print(name, 'passed', flush=True)

    key('Escape')
    expect(screen='InGame', windowWidth=1280, windowHeight=720)
    for cmd in ('difficulty peaceful', 'time set noon', 'experience add @s 25 points'):
        chat(cmd)
    process('xdotool', 'keydown', 'F3', 'key', 'd', 'keyup', 'F3')
    for step in (False, True):
        if step:
            key('F1')
            expect(shopHudHidden=True)
        take(True, step)
        take(False, step)
    key('F1')
    expect(shopHudHidden=False)
    (qa / 'result.json').write_text(json.dumps({'pass': True, **result}, indent=2))
    print('TREATMENT_CONTACT_PASS', part, flush=True)
