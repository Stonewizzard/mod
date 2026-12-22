"""Real Survival inputs and fixed 50-tick shots for Bluefall and the Cartographer's Archive."""
import json
import os
import subprocess
import time

from workshops import record_clip


def finish_clip(video, wave, offset):
    # OpenAL finalizes its WAV header only at shutdown. Read this shot's live PCM.
    if offset and wave.stat().st_size > offset:
        mixed = video.with_suffix('.mixed.mp4')
        subprocess.run(['ffmpeg', '-loglevel', 'error', '-i', str(video),
                        '-skip_initial_bytes', str(offset), '-f', 's16le', '-ar', '48000',
                        '-ac', '2', '-i', str(wave), '-c:v', 'copy', '-c:a', 'aac',
                        '-b:a', '192k', '-af', 'apad', '-shortest', '-movflags', '+faststart',
                        '-y', str(mixed)], check=True)
        mixed.replace(video)
    streams = json.loads(subprocess.check_output([
        'ffprobe', '-v', 'error', '-show_entries', 'stream=codec_type,width,height,duration,r_frame_rate',
        '-of', 'json', str(video)]))['streams']
    image = next(s for s in streams if s['codec_type'] == 'video')
    assert (image['width'], image['height'], image['r_frame_rate']) == (1280, 720, '24/1'), streams
    assert float(image['duration']) >= 2.5, streams
    return streams


def run(qa, process, chat, command, expect, capture, wait_for):
    if part := os.environ.get('TREATMENT_PART'):
        import treatment_probe
        return treatment_probe.run(part, qa, process, chat, command, expect, capture, wait_for)

    def key(k):
        process('xdotool', 'key', str(k))

    def use():
        time.sleep(.33)
        process('xdotool', 'click', '3')

    def mark(where, **fields):
        command('shop_treatment', mark=where)
        expect(shopScene='treatment_' + where, shopFormed=True, **fields)

    def cycle(name, angle, choice, before=None, **result):
        bath = name == 'bluefall'
        mark('button' if bath else 'stamp', shopControl='PULL', shopSneak=False, shopChoice=choice)
        use()
        if angle == 'front':
            capture(name + '-preview-hud', .45)
        process('xdotool', 'keydown', 'Shift_L')
        try:
            expect(shopSneak=True)
            if bath:
                mark('crouch', shopSneak=True, shopControl='PULL')
            # Freeze before confirmation so moving the camera costs no animation ticks.
            mark('hold', shopFrozen=True, shopPhase=0, shopControl='PULL', **(before or {}))
            use()
            expect(shopPhase=5, shopTicks=50, shopChoice=choice, **result)
            if before:
                expect(shopRevealAfterLock=name == 'archive-reveal-after-lock')
        finally:
            process('xdotool', 'keyup', 'Shift_L')
        expect(shopSneak=False)
        key('F1')
        mark(angle, shopFrozen=True, shopTicks=50)
        shot = name + '-' + angle
        capture(shot + '-loaded', .65)
        wave = qa / 'wash_archive.wav'
        with record_clip(qa, shot, fps=24):
            offset = wave.stat().st_size if wave.is_file() else 0
            time.sleep(.45)
            mark('resume', shopFrozen=False, shopPhase=5)
            for tick in ((8, 15, 28, 36) if bath else (15, 25, 34)):
                wait_for(lambda s: s.get('shopPhase') == 5 and s.get('shopTicks', 50) <= 50 - tick,
                         shot + ' tick ' + str(tick))
                capture(f'{shot}-t{tick}', 0)
            expect(shopPhase=0, shopTicks=0, shopTarget=True, **result)
            capture(shot + '-settled', .7)
        key('F1')
        clips[shot] = finish_clip(qa / 'captures' / (shot + '.mp4'), wave, offset)

    key('Escape')
    expect(screen='InGame', windowWidth=1280, windowHeight=720)
    chat('difficulty peaceful')
    chat('time set noon')
    process('xdotool', 'keydown', 'F3', 'key', 'd', 'keyup', 'F3')
    clips = {}
    for scene, kind, design in [('bath', 'BATH', 0), ('archive', 'UNVEILER', 1)]:
        mark(scene, shopKind=kind, shopLayout=1, shopDesign=design)
        for slot, angle in enumerate(('front', 'detail'), 1):
            mark('target', shopHit=True, shopTarget=False)
            key(slot)
            expect(shopQuality=80, shopLocked=False, shopHandEmpty=False)
            if slot == 1:
                capture(scene + '-placement-hud', 1.3)
            use()
            expect(shopTarget=True, shopHandEmpty=True, shopChoice=0)
            if kind == 'BATH':
                cycle('bluefall', angle, 0, shopQuality=90)
            else:
                mark('lens', shopControl='SELECT', shopOffers=3)
                use()
                expect(shopChoice=1)
                if slot == 1:
                    capture('archive-lens-hud', .4)
                cycle('archive-reveal', angle, 1, shopOffers=0, shopLocked=False)
                cycle('archive-lock', angle, 8, shopOffers=0, shopLocked=True)
            mark('target', shopHit=True, shopHandEmpty=True)
            use()
            expect(shopTarget=False, shopHandEmpty=False, shopQuality=90 if design == 0 else 80,
                   shopLocked=design == 1, shopOffers=0)

    # New parts and nonzero XP make accidental charges visible in the reverse order.
    xp = expect(shopPhase=0)['shopXP'] + 25
    chat('experience add @s 25 points')
    expect(shopXP=xp)
    process('xdotool', 'keydown', 'F3', 'key', 'd', 'keyup', 'F3')
    mark('archive', shopKind='UNVEILER', shopLayout=1, shopDesign=1)
    lock_first = {}
    for slot, angle in enumerate(('front', 'detail'), 1):
        mark('target', shopHit=True, shopTarget=False)
        key(slot)
        common = dict(shopQuality=80, shopAmount=1, shopXP=xp)
        part = expect(shopHandEmpty=False, shopOffers=3, shopLocked=False, shopActions=0, **common)
        rolls, offers = part['shopArchiveRolls'], part['shopArchiveOffers']
        hidden, = [i for i, roll in enumerate(rolls) if roll['id'] == 'examplemod:ancient_modifier']
        visible = 1 if hidden == 0 else 0
        saved = dict(common, shopArchiveRolls=rolls, shopArchiveOffers=offers, shopOffers=3)
        fresh = dict(saved, shopActions=0, shopLocked=False, shopLockId='')
        locked = dict(saved, shopActions=1, shopLocked=True, shopLockId=rolls[visible]['id'])
        use()
        expect(shopTarget=True, shopHandEmpty=True, shopChoice=0, **fresh)
        mark('lens', shopControl='SELECT')
        # The lens lists the three saved offers before the first visible modifier.
        for choice in (1, 2, 8 + visible):
            use()
            expect(shopChoice=choice, shopPhase=0, **fresh)
        cycle('archive-lock-first', angle, 8 + visible, before=fresh, **locked)

        mark('lens', shopControl='SELECT', shopChoice=0, **locked)
        use()
        expect(shopChoice=1, shopPhase=0, **locked)
        # Only the hidden roll changes. Preserve value, scaling and tier of the second offer.
        revealed = rolls.copy()
        revealed[hidden] = dict(offers[1], qualityScale=part['shopQuality'] / 100)
        done = dict(locked, shopArchiveRolls=revealed, shopArchiveOffers=[], shopOffers=0, shopActions=2)
        cycle('archive-reveal-after-lock', angle, 1, before=locked, **done)
        mark('target', shopHit=True, shopHandEmpty=True, shopRevealAfterLock=False, shopChoice=0, **done)
        use()
        returned = expect(shopTarget=False, shopHandEmpty=False, **done)
        lock_first[angle] = dict(locked=returned['shopLockId'], offerIndex=1, offer=offers[1],
                                 applied=returned['shopArchiveRolls'][hidden], actions=returned['shopActions'],
                                 xpBefore=xp, xpAfter=returned['shopXP'])
    result = {'pass': True, 'scope': 'wash_archive', 'ticks': 50, 'clips': clips, 'lockFirst': lock_first}
    if os.environ.get('ARCHIVE_ENDPOINTS') == '1':
        # Same marks and real clicks as the middle offer, with a fresh tip per angle.
        def select_endpoint(angle, first, code, state):
            mark('lens', shopControl='SELECT', shopChoice=first, shopPhase=0, **state)
            for choice in range(first, code + 1):
                if choice != first:
                    use()
                    expect(shopChoice=choice, shopControl='SELECT', shopPhase=0, **state)
                if angle == 'front' and (choice != first or code == first):
                    capture(f'archive-lens-{choice}-hud', .4)

        endpoints = result['archiveEndpoints'] = {}
        for index in (0, 2):
            mark('archive', shopKind='UNVEILER', shopLayout=1, shopDesign=1)
            lock = 8 + index
            for slot, angle in enumerate(('front', 'detail'), 1):
                mark('target', shopHit=True, shopTarget=False)
                key(slot)
                common = dict(shopQuality=80, shopAmount=1, shopXP=xp)
                part = expect(shopHandEmpty=False, shopOffers=3, shopLocked=False, shopActions=0, **common)
                rolls, offers = part['shopArchiveRolls'], part['shopArchiveOffers']
                hidden, = [i for i, r in enumerate(rolls) if r['id'] == 'examplemod:ancient_modifier']
                assert len(rolls) >= 3 and len(offers) == 3, part
                fresh = dict(common, shopArchiveRolls=rolls, shopArchiveOffers=offers, shopOffers=3,
                             shopActions=0, shopLocked=False, shopLockId='')
                use()
                expect(shopTarget=True, shopHandEmpty=True, shopChoice=0, **fresh)

                # An offer replaces the hidden roll. A lock addresses the resulting roll list.
                revealed = rolls.copy()
                revealed[hidden] = dict(offers[index], qualityScale=part['shopQuality'] / 100)
                shown = dict(fresh, shopArchiveRolls=revealed, shopArchiveOffers=[], shopOffers=0, shopActions=1)
                select_endpoint(angle, 0, index, fresh)
                cycle(f'archive-reveal-{index}', angle, index, before=fresh, **shown)
                done = dict(shown, shopLocked=True, shopLockId=revealed[index]['id'], shopActions=2)
                select_endpoint(angle, 8, lock, shown)
                cycle(f'archive-lock-{lock}', angle, lock, before=shown, **done)

                mark('target', shopHit=True, shopHandEmpty=True, shopChoice=0, shopRevealAfterLock=False, **done)
                use()
                returned = expect(shopTarget=False, shopHandEmpty=False, **done)
                endpoints[f'{index}-{angle}'] = dict(
                    offerIndex=index, offer=offers[index], hiddenIndex=hidden, originalRolls=rolls,
                    applied=returned['shopArchiveRolls'][hidden], returnedRolls=returned['shopArchiveRolls'],
                    lockChoice=lock, locked=returned['shopLockId'], actions=returned['shopActions'],
                    quality=returned['shopQuality'], amount=returned['shopAmount'], xpBefore=xp, xpAfter=returned['shopXP'])
    (qa / 'result.json').write_text(json.dumps(result, indent=2))
    print('WASH_ARCHIVE_NATIVE_PASS', result, flush=True)
