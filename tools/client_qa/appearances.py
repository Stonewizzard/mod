"""Pull actual Creative entries and then forge and refit a mixed pickaxe with native input."""
import json
import time

LEFT = 'Ancient Pickaxe Left Tip'
RIGHT = 'Ancient Pickaxe Right Tip'
FIRE = 'examplemod:molten_fissure'
ICE = 'examplemod:ice_shard'
BRONZE = 'examplemod:bronze'


def run(qa, window, process, chat, command, expect, capture, wait_for, physical):
    import fitting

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
        for name in (LEFT, RIGHT):
            assert state['creativeContents'][tab].count(name) == 1, (name, tab)
    tab = state['creativeTabs']['Ingredients']
    point(state, tab['column'] * 27 + 13, -15 if tab['top'] else 149, 'click', '1')
    time.sleep(.45)
    # The mod appends its entries to vanilla Ingredients. Scroll the real grid to the end.
    point(state, 90, 54, 'click', '--repeat', '48', '--delay', '80', '5')
    state = wait_for(lambda s: LEFT in s.get('creativeGrid', []) and RIGHT in s['creativeGrid'],
                     'The actual Ingredients entries')
    expected = []
    for slot, (name, target) in enumerate(((LEFT, FIRE), (RIGHT, ICE), (LEFT, BRONZE), (RIGHT, BRONZE))):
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
    key('5')
    got = wait_for(lambda s: s.get('creativeFinishes', [''] * 9)[4], 'Hotbar shortcut server response')
    assert got['creativeFinishes'][:4] == expected
    process('xdotool', 'mousemove', '--window', window, '5', '5')
    capture('appearance-ingredients')
    key('Escape')
    expect(screen='InGame')
    chat('item replace entity @s weapon.offhand with minecraft:iron_ingot')
    chat('time set noon')
    chat('tp @s ~ ~ ~ 0 28')
    process('xdotool', 'keydown', 'F3', 'key', 'd', 'keyup', 'F3')
    for i, name in enumerate(('molten', 'ice', 'bronze-left', 'bronze-right'), 1):
        key(str(i))
        capture('appearance-' + name, 1.1)
    key('1')
    time.sleep(.65)
    key('f')
    key('2')
    capture('appearance-pair', 1.15)
    key('q')
    capture('appearance-drop', .82)
    (qa / 'creative-appearance-result.json').write_text(json.dumps({
        'pass': True, 'scope': 'Native Ingredients grabs, hand, shortcut and drop', 'finishes': expected,
        'shortcut': got['creativeFinishes'][4],
    }, indent=2))
    print('CREATIVE_APPEARANCE_PASS', expected, flush=True)
    # Normal-size icon, main hand, contrast and complete native animation cycles.
    command('fitting_gallery')
    time.sleep(1)
    process('xdotool', 'keydown', 'F3', 'key', 'd', 'keyup', 'F3')
    for side in ('dark', 'light'):
        if side == 'light':
            chat('tp @s ~ ~ ~ 180 0')
            process('xdotool', 'keydown', 'F3', 'key', 'd', 'keyup', 'F3')
        for slot, label in [(1, 'molten'), (2, 'ice'), (5, 'stock'), (6, 'single'), (7, 'mixed')]:
            key(str(slot))
            capture('fixture-' + side + '-' + label, 1.4)
            if slot in (1, 2, 7):
                time.sleep(1.8)  # Session recording covers the longest complete cycle.
    key('e')
    capture('fixture-mixed-inventory', 1)
    key('Escape')
    expect(screen='InGame')
    fitting.run(qa, process, chat, command, expect, capture, in_game=True)
    key('f')
    capture('appearance-mixed-offhand', 1.5)
    key('f')
    key('e')
    capture('appearance-refit-inventory', 1)
    key('Escape')
    expect(screen='InGame')
