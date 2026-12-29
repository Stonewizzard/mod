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


def run(qa, window, process, chat, command, expect, capture, wait_for, physical):
    import fitting

    assets = Path(__file__).resolve().parents[2] / 'src/main/resources/assets/examplemod'
    live = json.loads((assets / 'pickaxe_live_finishes.json').read_text())
    left = FIRE if FIRE in live['pickaxe_left_tip'] else BRONZE
    right = ICE if ICE in live['pickaxe_right_tip'] else BRONZE
    requested = {s.strip() for s in os.getenv('QA_FINISHES', '').split(',') if s.strip()}
    controls = {(LEFT, left), (RIGHT, right)}
    extras = []
    matched = set()
    for name, item, socket in PARTS:
        for choice in live[item]:
            if choice == BRONZE or (name, choice) in controls:
                continue
            hits = requested & {choice, item + '/' + choice}
            if not requested or hits:
                extras.append((name, choice, socket))
                matched.update(hits)
    assert requested == matched, 'Requested study missing from the QA overlay'
    if len(extras) > 4:
        raise ValueError('Set QA_FINISHES to at most four extra finishes for the available hotbar slots')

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
    for index, (_, target, _) in enumerate(extras, 5):
        prefix = 'appearance-' + target.split(':')[1]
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
        'shortcut': got['creativeFinishes'][8],
    }, indent=2))
    print('CREATIVE_APPEARANCE_PASS', expected, flush=True)
    # Normal-size icon, main hand, contrast and complete native animation cycles.
    def gallery(target, socket, first):
        suffix = target.split(':')[-1]
        both = socket == 'south_outer' and len(live['pickaxe_head_bridge']) > 1
        complete = [left, live['pickaxe_head_bridge'][-1], right, BRONZE, target]
        command('fitting_gallery', slot=socket, finish=target)
        time.sleep(1)
        process('xdotool', 'keydown', 'F3', 'key', 'd', 'keyup', 'F3')
        for side in ('dark', 'light'):
            if side == 'light':
                chat('tp @s ~ ~ ~ 180 0')
                process('xdotool', 'keydown', 'F3', 'key', 'd', 'keyup', 'F3')
            cases = [(1, 'left'), (2, 'right'), (5, 'stock'), (6, 'single'), (7, 'mixed')] if first else []
            if suffix:
                cases.extend([(8, suffix), (9, 'mixed-' + suffix)])
            if both:
                cases = [(k, name) for k, name in cases if k != 6] + [(6, 'both-hardware')]
            for slot, label in cases:
                key(str(slot))
                if both and slot == 6:
                    expect(galleryArt=complete)
                if slot in (8, 9):
                    wait_for(lambda s: target in s.get('galleryArt', [])
                             and len(s['galleryArt']) == (1 if slot == 8 else 5), target)
                capture('fixture-' + side + '-' + label, 1.4)
                if slot in (1, 2, 7):
                    time.sleep(1.8)  # Session recording covers the longest complete cycle.
        tag = '-' + suffix if suffix else ''
        key('e')
        capture('fixture-mixed-inventory' + tag, 1)
        key('Escape')
        expect(screen='InGame')
        # Mount the held fixtures with normal right clicks. No GUI scale or model overrides.
        chat('item replace entity @s hotbar.3 with minecraft:item_frame 3')
        # A wall can be placed farther away than an entity can be clicked in Survival.
        chat('tp @s ~ ~ ~-1 180 2')
        mounts = [(158, 5), (180, 7)] + ([(202, 9)] if suffix else [])
        if both:
            mounts = [(158, 7), (180, 9), (202, 6)]
        for yaw, slot in mounts:
            chat(f'tp @s ~ ~ ~ {yaw} 2')
            key('4')
            time.sleep(.6)
            process('xdotool', 'click', '3')
            expect(frameArt=[])
            key(str(slot))
            state = wait_for(lambda s: len(s.get('galleryArt', [])) == 5, 'Tool before mounting')
            expected = state['galleryArt']
            if slot == 9:
                assert target in expected
            if both and slot == 6:
                assert complete == expected
            time.sleep(.65)
            process('xdotool', 'click', '3')
            expect(frameArt=expected, galleryArt=[])
        chat('tp @s ~ ~ ~-1.1 180 5')
        key('F1')
        capture('fixture-frames' + tag, 1)
        time.sleep(2)
        key('F1')

        if suffix:
            command('fitting_gallery', slot=socket, finish=target, cave=True)
            time.sleep(1.5)
            if first:
                for key_number, label in [('5', 'stock'), ('7', 'mixed')]:
                    key(key_number)
                    capture('fixture-cave-' + label, 1.45)
            for key_number, label in [('8', ''), ('9', 'mixed-')]:
                key(key_number)
                wait_for(lambda s: target in s.get('galleryArt', [])
                         and len(s['galleryArt']) == (1 if key_number == '8' else 5)
                         and s['gallerySky'] == 0 and 0 < s['galleryLight'] <= 8, 'Lit cave and correct held art')
                capture('fixture-cave-' + label + suffix, 1.5)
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
