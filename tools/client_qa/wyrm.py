"""Basalt Wyrm. Three uninterrupted Survival casts with native loading and collection."""
import json
import os
import subprocess
import time

from workshops import record_clip


def finish_clip(video, wave, offset):
    # OpenAL updates the WAV header at shutdown. Read only this cast's live stereo PCM.
    if offset and wave.stat().st_size > offset:
        mixed = video.with_suffix('.mixed.mp4')
        subprocess.run(['ffmpeg', '-loglevel', 'error', '-i', str(video),
                        '-skip_initial_bytes', str(offset), '-f', 's16le', '-ar', '48000',
                        '-ac', '2', '-i', str(wave), '-c:v', 'copy', '-c:a', 'aac',
                        '-af', 'apad', '-shortest', '-movflags', '+faststart',
                        '-y', str(mixed)], check=True)
        mixed.replace(video)
    streams = json.loads(subprocess.check_output([
        'ffprobe', '-v', 'error', '-show_entries', 'stream=codec_type,width,height,duration,r_frame_rate',
        '-of', 'json', str(video)]))['streams']
    image = next(s for s in streams if s['codec_type'] == 'video')
    assert (image['width'], image['height'], image['r_frame_rate']) == (1280, 720, '24/1'), streams
    assert float(image['duration']) >= 9, streams
    return streams


def run(qa, process, chat, command, expect, capture, wait_for):
    def key(k):
        process('xdotool', 'key', str(k))

    def use():
        time.sleep(.33)
        process('xdotool', 'click', '3')

    def aim(where):
        command('shop_' + where)
        expect(shopScene='shop_' + where, shopHit=True)

    def mark(where, **fields):
        command('shop_wyrm', mark=where)
        expect(shopScene='wyrm_' + where, **fields)

    def load(slot, port, item, count, **fields):
        key(slot)
        aim(port)
        expect(wyrmHand=item, wyrmCount=count, shopPhase=0)
        if first:
            capture('workshop-wyrm-load-' + port + '-' + str(slot) + '-hud', .35)
        use()
        expect(wyrmCount=count-1, shopPhase=0, **fields)

    def recover(slot, port, item, **fields):
        key(slot)
        aim(port)
        expect(shopHandEmpty=True)
        use()
        expect(wyrmHand=item, wyrmCount=1, **fields)
        if first:
            capture('workshop-wyrm-recover-' + port + '-hud', .45)

    def return_to_tray(view, wet):
        name = 'wyrm-return-' + ('wet-' if wet else 'dry-') + view
        log = []
        def note(label, state):
            assert state['shopTps'] == 20 and not state['wyrmFrozen'], state
            assert state['shopFormed'] and state['shopHudHidden'], state
            assert all(state[k] == initial[k] for k in ('wyrmRenderer', 'wyrmController')), state
            log.append(dict(event=label, seconds=round(time.monotonic()-start, 3),
                            tick=state['wyrmClock'], remaining=state['shopTicks'],
                            chill=state['wyrmChill'], visible=state['wyrmVisible']))

        mark(view, wyrmFrozen=True, shopTicks=100)
        initial = expect(wyrmVisible=True, shopHudHidden=True, shopPhase=1)
        with record_clip(qa, name, fps=24):
            offset = wave.stat().st_size
            start = time.monotonic()
            time.sleep(.45)
            mark('resume', wyrmFrozen=False, shopPhase=1)
            # The heat and cold controls were set to one by native Survival clicks.
            trigger = 44 if wet else 59
            wait_for(lambda s: s.get('shopPhase') == 2 and s['shopTicks'] <= trigger, name + ' dip')
            mark('brake', wyrmVisible=True, wyrmChill=0, shopPhase=2)
            stopped = expect(wyrmChill=0, shopPhase=2, wyrmVisible=True)
            note('closed', stopped)
            left = stopped['shopTicks']
            assert (34 <= left <= 44 if wet else 47 <= left <= 59), stopped
            # On a wet stop the first splash must have died out before the cut.
            settled = wait_for(lambda s: s.get('wyrmClock', 0) >= stopped['wyrmClock'] + 35, name + ' settled')
            note('settled', settled)
            assert settled['shopTicks'] == left
            mark('away', wyrmVisible=False, shopTicks=left)
            hidden = expect(wyrmVisible=False, shopTicks=left, wyrmChill=0)
            note('away', hidden)
            waiting = wait_for(lambda s: s.get('wyrmClock', 0) >= hidden['wyrmClock'] + 43, name + ' hidden')
            note('still away', waiting)
            assert not waiting['wyrmVisible'] and waiting['shopTicks'] == left
            mark('turn' if view == 'mould' else 'return_low', wyrmVisible=True, wyrmChill=1)
            returned = wait_for(lambda s: s.get('wyrmVisible') and s['shopPhase'] == 2
                                and s['shopTicks'] < left and s['wyrmChill'] == 1, name + ' return')
            note('reopened', returned)
            expect(shopPhase=0, shopTicks=0, wyrmFinished=True, shopDonor=False,
                   shopHot=True, shopCold=False, wyrmSpent=True, wyrmHeat=0, wyrmChill=0)
            time.sleep(.7)
        streams = finish_clip(qa / 'captures' / (name + '.mp4'), wave, offset)
        assert any(s['codec_type'] == 'audio' for s in streams)
        key('F1')
        return dict(view=view, wet=wet, closedAt=left, observations=log, streams=streams)

    key('Escape')
    expect(screen='InGame', windowWidth=1280, windowHeight=720)
    chat('difficulty peaceful')
    chat('time set noon')
    process('xdotool', 'keydown', 'F3', 'key', 'd', 'keyup', 'F3')
    command('shop_guardian')
    expect(shopScene='shop_guardian', shopKind='FOUNDRY', shopFormed=False)
    mark('stock', wyrmWater=3, wyrmLava=1, wyrmBuckets=0, wyrmConnectors=0)
    key(8)
    aim('gap')
    use()
    expect(shopFormed=True, shopLayout=1, shopDesign=0, shopHandEmpty=True)

    clips = {}
    wave = qa / 'wyrm.wav'
    for index, (angle, water) in enumerate((('low', 2), ('mouth', 5), ('mould', 6))):
        first = index == 0
        name = 'workshop-wyrm-' + angle
        load(1, 'hot', 'minecraft:lava_bucket', 1, shopHot=True, wyrmLava=0)
        load(water, 'cold', 'minecraft:water_bucket', 1, shopCold=True, wyrmWater=2-index)
        load(3, 'crucible', 'examplemod:ancient_ingot', 3-index, shopTarget=True)
        load(4, 'crucible', 'minecraft:copper_ingot', 3-index, shopDonor=True)
        key(7 + index)
        aim('right')
        expect(shopHandEmpty=True, wyrmHeat=0, wyrmChill=0)
        if first:
            capture(name + '-right-hud', .35)
        use()
        expect(wyrmChill=1, shopPhase=0)
        aim('left')
        if first:
            capture(name + '-left-hud', .35)
        mark('hold', wyrmFrozen=True, shopHit=True, shopPhase=0)
        use()
        expect(shopPhase=1, shopTicks=100, wyrmHeat=1, wyrmChill=1)
        key('F1')
        if os.environ.get('WYRM_RELOAD') == '1':
            import wyrm_reload
            clips[angle] = wyrm_reload.cast(qa, wave, mark, command, expect, capture, wait_for, key,
                                            finish_clip, ('wet', 'dry', 'flow')[index])
        elif os.environ.get('WYRM_RETURN') == '1':
            clips[angle] = return_to_tray('low' if index == 2 else 'mould', index != 1)
        else:
            mark(angle, wyrmFrozen=True, shopTicks=100)
            capture(name + '-loaded', .65)
            with record_clip(qa, 'workshop-live-wyrm-' + angle, fps=24):
                offset = wave.stat().st_size if wave.is_file() else 0
                time.sleep(.5)
                mark('resume', wyrmFrozen=False, shopPhase=1)
                # Both real stacks and both buckets must remain locked until the last quench tick.
                for phase, left, label in ((1, 66, 'melt'), (1, 24, 'travel'), (2, 66, 'pour'),
                                           (2, 42, 'dip'), (2, 17, 'return')):
                    state = wait_for(lambda s: s.get('shopPhase') == phase and s.get('shopTicks', 101) <= left,
                                     name + ' ' + label)
                    assert all(state[k] for k in ('shopFormed', 'shopHot', 'shopCold', 'shopTarget', 'shopDonor')), state
                    assert not state['wyrmFinished'] and state['wyrmConnectors'] == index, state
                    capture(name + '-' + label, 0)
                expect(shopPhase=0, shopTicks=0, wyrmFinished=True, shopDonor=False,
                       shopHot=True, shopCold=False, wyrmSpent=True, wyrmHeat=0, wyrmChill=0)
                capture(name + '-done', .75)
            key('F1')
            video = qa / 'captures' / ('workshop-live-wyrm-' + angle + '.mp4')
            clips[angle] = finish_clip(video, wave, offset)
        recover(7 + index, 'result', 'examplemod:forged_connector',
                shopTarget=False, wyrmFinished=False, wyrmConnectors=index+1)
        recover(water, 'cold', 'minecraft:bucket', wyrmColdEmpty=True, wyrmBuckets=index+1)
        recover(1, 'hot', 'minecraft:lava_bucket', shopHot=False, wyrmLava=1)
    expect(wyrmConnectors=3, wyrmBuckets=3, wyrmWater=0, wyrmLava=1, shopTarget=False, shopDonor=False)
    capture('workshop-wyrm-final-inventory-hud', .45)
    result = {'pass': True, 'scope': 'wyrm', 'clips': clips, 'connectors': 3,
              'emptyBuckets': 3, 'lavaBuckets': 1}
    (qa / 'result.json').write_text(json.dumps(result, indent=2))
    print('WYRM_NATIVE_PASS', result, flush=True)
