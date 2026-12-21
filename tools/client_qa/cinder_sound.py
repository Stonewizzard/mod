"""Compare only the two contacts in three identical Cinderstamp upgrades."""
from array import array
import json
import re
import time

from workshops import finish_clip, record_clip


def run(qa, process, native_chat_command, command, expect, wait_for):
    wave = qa / 'cinder_sound.wav'
    shots = []
    shared_peak = 0

    def use(where, slot=None):
        if slot:
            process('xdotool', 'key', str(slot))
        command(where)
        expect(shopScene=where, shopHit=True, shopHandCount=int(slot is not None))
        time.sleep(.7)
        process('xdotool', 'click', '3')
        expect(shopHandEmpty=slot is not None)

    process('xdotool', 'key', 'Escape')
    expect(screen='InGame')
    native_chat_command('time set noon')
    command('shop_cinder')
    expect(shopScene='shop_cinder', shopKind='TRANSFER', shopFormed=True, shopLayout=1, shopDesign=0)
    process('xdotool', 'key', 'F1')
    try:
        for slot, mode in ((1, 'current'), (3, 'restrained'), (5, 'heavier')):
            name = f'cinder-sound-{mode}-20tps'
            use('shop_target', slot)
            expect(shopTargetCount=1, shopTier=6, shopGrade='A', shopHandEmpty=True)
            use('shop_cup', slot + 1)
            expect(shopDonorCount=1, shopHandEmpty=True)
            command('shop_cinder_view')
            base = dict(shopHudHidden=True, shopTps=20, shopTargetCount=1, shopHandEmpty=True,
                        shopGrade='A', shopRolls=2)
            loaded = dict(base, shopDonorCount=1, shopChoice=0, shopTier=6)
            expect(shopScene='shop_cinder_view', shopPhase=0, **loaded)
            time.sleep(1)
            # The scope is deliberately absent from record_clip's per-shot normalization list.
            with record_clip(qa, name, fps=24):
                start = wave.stat().st_size
                assert start > 44, 'OpenAL recorder did not start'
                time.sleep(.8)
                command('shop_cinder_confirm')
                expect(shopScene='shop_cinder_confirm', shopPhase=5, **loaded)
                expect(shopPhase=0, shopTicks=0, shopChoice=16, shopDonorCount=0, shopTier=3, **base)
                time.sleep(2.15)  # keep the same natural completion chime and tail in every take
            end = wave.stat().st_size
            with wave.open('rb') as stream:
                stream.seek(start)
                pcm = stream.read(end - start)
            assert len(pcm) >= 5 * 48000 * 4, 'Short OpenAL recording'
            peak = max(map(abs, array('h', pcm)))
            assert 0 < peak < 32767, 'Silent or clipped game audio'
            shared_peak = max(shared_peak, peak)
            use('shop_target')
            expect(shopTargetCount=0, shopDonorCount=0, shopHandCount=1, shopHandRolls=2, shopHandGrade='A')
            shots.append(dict(clip=name, slot=slot, start=start, end=end, peak=peak))
    finally:
        process('xdotool', 'key', 'F1')

    def contacts():
        log = (qa / 'client.log').read_text(errors='replace')
        return [list(map(int, match)) for match in re.findall(r'CINDER_CONTACT (\d+) (\d+) (\d+)', log)]

    wait_for(lambda _: len(contacts()) >= 6, 'six server-observed contacts')
    events = contacts()
    assert [(s, t) for s, t, _ in events] == [(s, t) for s in (1, 3, 5) for t in (29, 38)], events
    for i, shot in enumerate(shots):
        ticks = [e[2] for e in events[2*i:2*i+2]]
        assert ticks[1] - ticks[0] == 9, ticks
        shot['gameTicks'] = ticks
        video = qa / 'captures' / (shot['clip'] + '.mp4')
        result = finish_clip(video, wave, shot['start'], duration=100, fps=24,
                             end=shot['end'], shared_peak=shared_peak)
        assert any(s['codec_type'] == 'audio' for s in result['streams'])
        shot.update(result)
    assert len({s['gain'] for s in shots}) == 1
    (qa / 'result.json').write_text(json.dumps(dict(
        scope='cinder_sound', contactTicks=[29, 38], tier='T6 to T3', clips=shots,
        **{'pass': True}), indent=2))
