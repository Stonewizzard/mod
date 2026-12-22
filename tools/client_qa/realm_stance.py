"""One grounded Survival position for two continuous Far Kingdoms HUD recordings."""
import json
import time

from workshops import finish_clip, record_clip


def run(qa, process, chat, command, expect, capture, wait_for):
    wave = qa / 'realms_willow.wav'
    journal = qa / 'realm-stance.json'
    journal.unlink(missing_ok=True)
    clips = {}
    standing = dict(shopSummit=True, shopHudHidden=False, shopTps=20, shopFrozen=False,
                    shopFormed=True, shopKind='INFLUENCE', shopLayout=0, shopDesign=0, shopXP=25)
    idle = dict(shopPhase=0, shopTicks=0, **standing)
    fresh = dict(shopInfluence='NONE', shopActions=0)

    def report():
        data = json.loads(journal.read_text()) if journal.exists() else {'hits': []}
        assert not data.get('error'), data
        return data

    def mark(where, **wanted):
        command('shop_realms_willow', mark='stance-' + where)
        return expect(shopScene='rw_stance-' + where, **idle, **wanted)

    def aim(where, control, crouched, **wanted):
        return mark(where, shopHit=True, shopSneak=crouched, shopControl=control, **wanted)

    def use(index, action, before):
        # Allow the normal use cooldown to expire. The server records the actual packet and hit.
        time.sleep(.36)
        process('xdotool', 'click', '3')
        wait_for(lambda _: len(report()['hits']) >= index, action + ' on the server')
        hits = report()['hits']
        assert len(hits) == index and hits[-1]['action'] == action, hits
        hit = hits[-1]
        assert hit['control'] == before['shopControl'] and hit['crouched'] == before['shopSneak'], hit
        assert before['shopPick'] == 'BLOCK ' + hit['cell'] and hit['distance'] <= 4.5, hit
        assert hit['xp'] == 25, hit

    process('xdotool', 'key', 'Escape')
    expect(screen='InGame', windowWidth=1280, windowHeight=720)
    chat('difficulty peaceful')
    chat('time set noon')
    chat('experience add @s 25 points')
    process('xdotool', 'keydown', 'F3', 'key', 'd', 'keyup', 'F3')
    mark('setup', shopTarget=False)
    buttons = [('nether', 'LEFT'), ('end', 'RIGHT')]
    for choice, (realm, control) in enumerate(buttons):
        other, wrong = buttons[1 - choice]
        start = 5 * choice
        name = 'realm-stance-' + realm
        result = dict(shopInfluence=realm.upper(), shopActions=1)
        process('xdotool', 'key', str(1 + choice))
        expect(shopHandEmpty=False, **idle, **fresh)
        # Let the last release hint clear while the next item is still in hand.
        time.sleep(2.4)
        with record_clip(qa, name, fps=24):
            offset = wave.stat().st_size
            time.sleep(.55)
            load = aim('target', 'FRAME', False, shopHandEmpty=False, shopTarget=False, **fresh)
            use(start + 1, 'load', load)
            loaded = dict(shopHandEmpty=True, shopTarget=True, **fresh)
            expect(shopChoice=0, **idle, **loaded)
            review = aim(realm, control, False, **loaded)
            use(start + 2, 'preview', review)
            expect(shopChoice=choice, **idle, **loaded)
            capture(name + '-preview', .5)
            process('xdotool', 'keydown', 'Shift_L')
            try:
                expect(shopSneak=True, **idle)
                time.sleep(.25)
                denied = aim(other, wrong, True, shopChoice=choice, **loaded)
                use(start + 3, 'wrong', denied)
                wait_for(lambda s: s.get('shopSwings', 0) > denied['shopSwings'], 'wrong-button swing')
                capture(name + '-denied', .5)
                expect(shopChoice=choice, shopControl=wrong, shopSneak=True, **idle, **loaded)
                confirm = aim(realm, control, True, shopChoice=choice, **loaded)
                use(start + 4, 'confirm', confirm)
                expect(shopPhase=5, shopChoice=choice, shopTarget=True, shopHandEmpty=True, **standing, **result)
            finally:
                process('xdotool', 'keyup', 'Shift_L')
            # The first active server tick looks up from the button to the complete altar.
            expect(shopSneak=False, shopPhase=5, shopChoice=choice, **standing, **result)
            wait_for(lambda s: s.get('shopPhase') == 5 and s.get('shopTicks', 50) <= 22, name + ' influence')
            capture(name + '-active', 0)
            expect(shopTarget=True, shopHandEmpty=True, **idle, **result)
            capture(name + '-settled', .45)
            # The visible realm should persist while the result sits on the plinth,
            # even though the server selector has returned to its default.
            time.sleep(1.3)
            expect(shopTarget=True, shopChoice=0, shopHandEmpty=True, **idle, **result)
            take = aim('collect', 'FRAME', False, shopTarget=True, shopHandEmpty=True, **result)
            use(start + 5, 'collect', take)
            expect(shopTarget=False, shopHandEmpty=False, **idle, **result)
            capture(name + '-returned', .65)
            expect(shopChoice=0, shopTarget=False, **idle, **result)
        audit = report()
        assert audit['ticks'][choice] == 50, audit
        assert audit['inventory'] == ['NETHER', 'END' if choice else 'NONE'], audit
        clip = finish_clip(qa / 'captures' / (name + '.mp4'), wave, offset, duration=50)
        assert any(s['codec_type'] == 'audio' for s in clip['streams']), clip
        clips[name] = clip
    result = dict(scope='realms_willow', route='realm-stance', clips=clips, **report())
    result['pass'] = True
    (qa / 'result.json').write_text(json.dumps(result, indent=2))
    print('REALM_STANCE_NATIVE_PASS', result, flush=True)
