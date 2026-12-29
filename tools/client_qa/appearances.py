"""Pull actual Creative entries and then forge and refit a mixed pickaxe with native input."""
import json
import os
import time
from pathlib import Path

LEFT = 'Ancient Pickaxe Left Tip'
RIGHT = 'Ancient Pickaxe Right Tip'
FIRE = 'examplemod:molten_fissure'
ICE = 'examplemod:ice_shard'
BRONZE = 'examplemod:bronze'
PARTS = [
    (LEFT, 'pickaxe_left_tip', 'west_inner'),
    ('Ancient Pickaxe Head Bridge', 'pickaxe_head_bridge', 'center'),
    (RIGHT, 'pickaxe_right_tip', 'east_inner'),
    ('Ancient Tool Connector', 'ancient_tool_connector', 'south_inner'),
    ('Ancient Tool Handle', 'ancient_tool_handle', 'south_outer'),
]


def gallery_plan(live, controls, requested):
    """Reserve the four spare hotbar slots for named candidates or a cross-section of roles."""
    groups = []
    matched = set()
    for name, item, socket in PARTS:
        group = []
        for choice in live[item]:
            if choice == BRONZE or (name, choice) in controls:
                continue
            keys = {choice, item + '/' + choice}
            if not requested or keys & requested:
                group.append((name, choice, socket))
                matched.update(keys & requested)
        groups.append(group)
    if requested != matched:
        raise ValueError(f'Requested study missing from the QA overlay: {sorted(requested - matched)}')
    studies = [study for group in groups for study in group]
    if len(studies) <= 4:
        return studies, []
    if requested:
        raise ValueError('Set QA_FINISHES to at most four extra finishes for the available hotbar slots')

    # Cover the newest choices across sockets first. Always report the other studies.
    from itertools import zip_longest
    ordered = [study for row in zip_longest(*(reversed(g) for g in groups)) for study in row if study]
    by_socket = {socket: item for _, item, socket in PARTS}
    return ordered[:4], [by_socket[socket] + '/' + target for _, target, socket in ordered[4:]]


def run(qa, window, process, chat, command, expect, capture, wait_for, physical):
    import fitting

    assets = Path(__file__).resolve().parents[2] / 'src/main/resources/assets/examplemod'
    live = json.loads((assets / 'pickaxe_live_finishes.json').read_text())
    left = FIRE if FIRE in live['pickaxe_left_tip'] else BRONZE
    right = ICE if ICE in live['pickaxe_right_tip'] else BRONZE
    requested = {s.strip() for s in os.getenv('QA_FINISHES', '').split(',') if s.strip()}
    extras, omitted = gallery_plan(live, {(LEFT, left), (RIGHT, right)}, requested)
    if omitted:
        print('Additional QA_FINISHES for separate runs', omitted, flush=True)

    def tag_for(target, socket):
        tag = target.split(':')[-1]
        if sum(t == target for _, t, _ in extras) > 1:
            return socket + '-' + tag
        return tag

    def key(name):
        process('xdotool', 'key', name)

    def point(state, dx, dy, *actions):
        x, y = physical(state, (state['guiWidth'] - 195) // 2 + dx, (state['guiHeight'] - 136) // 2 + dy)
        process('xdotool', 'mousemove', '--window', window, str(x), str(y), *actions)

    key('Escape')
    expect(screen='InGame')
    chat('clear @s')  # Disposable fixture world, empty hotbar and cursor.
    command('operator_items', enabled=False)
    key('e')
    state = wait_for(lambda s: 'creativeContents' in s, 'Creative')
    for tab in ('Ingredients', 'Ancient Discoveries', 'Search Items'):
        for name, _, _ in PARTS:
            assert state['creativeContents'][tab].count(name) == 1, (name, tab)
    tab = state['creativeTabs']['Ingredients']
    point(state, tab['column'] * 27 + 13, -15 if tab['top'] else 149, 'click', '1')
    time.sleep(.45)
    # The mod appends its entries to vanilla Ingredients. Scroll the real grid to the end.
    point(state, 90, 54, 'click', '--repeat', '48', '--delay', '80', '5')
    state = wait_for(lambda s: LEFT in s.get('creativeGrid', []) and RIGHT in s['creativeGrid'],
                     'The actual Ingredients entries')
    expected = []
    draws = [(LEFT, left), (RIGHT, right), (LEFT, BRONZE), (RIGHT, BRONZE)]
    draws.extend((name, target) for name, target, _ in extras)
    for slot, (name, target) in enumerate(draws):
        idx = state['creativeGrid'].index(name)
        for attempt in range(60):
            point(state, 17 + 18 * (idx % 9), 26 + 18 * (idx // 9), 'click', '1')
            cursor = wait_for(lambda s: s.get('creativeCursorArt'), 'Art on first mouse grab')
            seen = cursor['creativeCursorArt']
            point(state, 17 + slot * 18, 120, 'click', '1')
            wait_for(lambda s: not s.get('creativeCursorArt') and s.get('creativeFinishes', [])[slot] == seen,
                     'Transferred cursor art')
            if seen == target:
                expected.append(seen)
                break
            # Clear this draw on a catalog cell before taking a fresh copy.
            point(state, 17 + slot * 18, 120, 'click', '1')
            point(state, 17 + 18 * (idx % 9), 26 + 18 * (idx // 9), 'click', '1')
            wait_for(lambda s: not s.get('creativeCursorArt') and not s['creativeFinishes'][slot], 'Free slot')
        else:
            raise AssertionError(f'No {target} after 60 real draws')
    idx = state['creativeGrid'].index(LEFT)
    point(state, 17 + 18 * (idx % 9), 26 + 18 * (idx // 9))
    time.sleep(.25)
    key('9')
    got = wait_for(lambda s: s.get('creativeFinishes', [''] * 9)[8], 'Hotbar shortcut server response')
    assert got['creativeFinishes'][:len(expected)] == expected
    process('xdotool', 'mousemove', '--window', window, '5', '5')
    capture('appearance-ingredients')
    key('Escape')
    expect(screen='InGame')
    chat('item replace entity @s weapon.offhand with minecraft:iron_ingot')
    chat('time set noon')
    chat('tp @s ~ ~ ~ 0 28')
    process('xdotool', 'keydown', 'F3', 'key', 'd', 'keyup', 'F3')
    for i, name in enumerate(('left', 'right', 'bronze-left', 'bronze-right'), 1):
        key(str(i))
        capture('appearance-' + name, 1.1)
    for index, (_, target, socket) in enumerate(extras, 5):
        prefix = 'appearance-' + tag_for(target, socket)
        key(str(index))
        capture(prefix, 1.1)
        key('f')
        key('1')
        capture(prefix + '-offhand', 1.1)
        key(str(index))
        time.sleep(.65)
        key('f')
        time.sleep(.5)
        key('q')
        capture(prefix + '-drop', 1.2)
        capture(prefix + '-drop-turned', .72)  # A broadside and the extrusion during normal rotation.
        # Keep independent dropped profiles readable as the item entities rotate.
        chat('tp @s ~4 ~ ~ 0 28')
        process('xdotool', 'keydown', 'F3', 'key', 'd', 'keyup', 'F3')
    key('1')
    time.sleep(.65)
    key('f')
    key('2')
    capture('appearance-pair', 1.15)
    key('q')
    capture('appearance-drop', .82)
    (qa / 'creative-appearance-result.json').write_text(json.dumps({
        'pass': True, 'scope': 'Native Ingredients grabs, hand, shortcut and drop', 'finishes': expected,
        'shortcut': got['creativeFinishes'][8], 'omittedFromDefaultPlan': omitted,
    }, indent=2))
    print('CREATIVE_APPEARANCE_PASS', expected, flush=True)

    def gallery(target, socket, first):
        suffix = tag_for(target, socket)
        bridge = live['pickaxe_head_bridge'][-1]
        handle = live['ancient_tool_handle'][-1]
        collar = socket == 'south_inner'
        tooth = socket == 'east_inner'
        both = socket in ('south_outer', 'south_inner') and bridge != BRONZE
        mixed = [left, BRONZE, right, BRONZE, BRONZE]
        checks = {
            1: ('left', [left]), 2: ('right', [right]), 5: ('stock', [BRONZE] * 5),
            6: ('single', [left] + [BRONZE] * 4), 7: ('mixed', mixed),
        }
        cases = [1, 2, 5, 6, 7] if first else []
        if target:
            fitted = mixed.copy()
            fitted[next(i for i, part in enumerate(PARTS) if part[2] == socket)] = target
            checks[8] = (suffix, [target])
            checks[9] = ('mixed-' + suffix, fitted)
            cases.extend([8, 9])
        if collar:
            checks[3] = ('stock-connector', [BRONZE, BRONZE, BRONZE, target, BRONZE])
            cases.append(3)
            if both and handle != BRONZE:
                checks[4] = ('bridge-connector', [left, bridge, right, target, BRONZE])
                cases.append(4)
        if both:
            checks[6] = (('complete-connector', [left, bridge, right, target, handle]) if collar else
                         ('both-hardware', [left, bridge, right, BRONZE, target]))
            if 6 not in cases:
                cases.append(6)

        if tooth:
            checks[3] = ('stock-' + suffix, [BRONZE, BRONZE, target, BRONZE, BRONZE])
            cases.append(3)
            if bridge != BRONZE:
                checks[6] = ('complete-' + suffix, [left, bridge, target, BRONZE, handle])
                if 6 not in cases:
                    cases.append(6)
                if handle != BRONZE:
                    checks[4] = ('bridge-' + suffix, [left, bridge, target, BRONZE, BRONZE])
                    cases.append(4)

        def held_pose(slot, side):
            key(str(slot))
            label, expected = checks[slot]
            equipped = expect(gallerySlot=slot, galleryArt=expected)
            if slot in (3, 4, 6) and sum(s == socket for _, _, s in extras) > 1 and not tooth:
                label += '-' + suffix
            name = 'fixture-' + side + '-' + label

            def raised(state):
                return (state.get('galleryTick', -1) >= equipped['galleryTick'] + 30
                        and state.get('gallerySlot') == slot and state['galleryArt'] == expected
                        and state.get('gallerySettledFrames', 0) >= 4)

            # The active stack can change before the visible arm does. Keep transitional
            # screenshots for inspection, but only accept the post-capture pose if raised.
            for attempt in range(4):
                wait_for(raised, 'Settled main hand with ' + label)
                capture(name, .03)
                path = qa / 'captures' / name
                state = json.loads(path.with_suffix('.json').read_text())
                if raised(state):
                    if side == 'cave':
                        assert state['gallerySky'] == 0 and 0 < state['galleryLight'] <= 8
                    return
                for ext in ('.png', '.json'):
                    path.with_suffix(ext).rename(path.with_name(f'{name}-equipping-{attempt}{ext}'))
            raise AssertionError('Unstable held pose for ' + name)

        chat('time set noon')
        command('fitting_gallery', slot=socket, finish=target)
        time.sleep(1)
        process('xdotool', 'keydown', 'F3', 'key', 'd', 'keyup', 'F3')
        for side in ('dark', 'light'):
            if side == 'light':
                chat('tp @s ~ ~ ~ 180 0')
                process('xdotool', 'keydown', 'F3', 'key', 'd', 'keyup', 'F3')
            for slot in cases:
                held_pose(slot, side)
                if slot in (1, 2, 7):
                    time.sleep(1.8)  # Session recording covers the longest complete cycle.
        tag = '-' + suffix if suffix else ''
        key('e')
        capture('fixture-mixed-inventory' + tag, 1)
        key('Escape')
        expect(screen='InGame')
        # Mount the held fixtures with normal right clicks. Move within entity reach first.
        chat('item replace entity @s hotbar.3 with minecraft:item_frame 3')
        chat('tp @s ~ ~ ~-1 180 2')
        mounts = [5, 7] + ([9] if suffix else [])
        if both:
            mounts = [7, 9, 6]
        if collar:
            mounts = [3, 9, 6 if both else 7]
        shown = []
        if tooth:
            mounts = [3, 9, 6 if bridge != BRONZE else 7]
        for yaw, slot in zip((158, 180, 202), mounts):
            chat(f'tp @s ~ ~ ~ {yaw} 2')
            key('4')
            expect(gallerySlot=4)
            time.sleep(.6)
            process('xdotool', 'click', '3')
            expect(frameArt=[])
            key(str(slot))
            name, expected = checks[slot]
            expect(gallerySlot=slot, galleryArt=expected)
            time.sleep(.65)
            process('xdotool', 'click', '3')
            measured = expect(frameArt=expected, galleryArt=[])
            shown.append({'label': name, 'frameArt': measured['frameArt']})
        chat('tp @s ~ ~ ~-1.1 180 5')
        key('F1')
        capture('fixture-frames' + tag, 1)
        (qa / ('mounted' + tag + '.json')).write_text(json.dumps(shown, indent=2))
        time.sleep(2)
        key('F1')

        if tooth:
            chat('execute as @e[type=minecraft:item_frame,distance=..6] run data merge entity @s {Invisible:1b}')
            expect(galleryQuartz=3)
            process('xdotool', 'keydown', 'F3', 'key', 'd', 'keyup', 'F3')
            key('F1')
            capture('fixture-quartz' + tag, 1.2)
            key('F1')

        if suffix:
            command('fitting_gallery', slot=socket, finish=target, cave=True)
            time.sleep(1.5)
            dark_cases = ([5, 7] if first else []) + [8, 9]
            if collar or tooth:
                dark_cases.extend(slot for slot in (3, 4, 6) if slot in cases)
            for slot in dark_cases:
                held_pose(slot, 'cave')

    if extras:
        for index, (_, target, socket) in enumerate(extras):
            gallery(target, socket, index == 0)
    else:
        gallery('', 'center', True)
    fitting.run(qa, process, chat, command, expect, capture, in_game=True, expected_tips=(left, right))
    key('f')
    capture('appearance-mixed-offhand', 1.5)
    key('f')
    key('e')
    capture('appearance-refit-inventory', 1)
    key('Escape')
    expect(screen='InGame')
