"""Native Survival inputs in the actual trial template. Never write the smith's combat state."""
import json
import time


def run(qa, process, native_chat_command, command, expect, capture, wait_for):
    def mark(name):
        command('vault_' + name)

    def phase(name, tick=0):
        return wait_for(lambda s: s.get('vaultPhase') == name and s['vaultTick'] >= tick, name)

    def key(k):
        process('xdotool', 'key', str(k))

    def use():
        time.sleep(.23)
        process('xdotool', 'click', '3')

    def shot(label):
        capture('vault-' + label, .04)

    def seal():
        mark('seal')
        key(1)
        expect(vaultDoor=True, vaultPhase='DORMANT', vaultCount=1)
        use()
        phase('WAKE')

    key('Escape')
    expect(screen='InGame')
    native_chat_command('time set noon')
    native_chat_command('place template examplemod:smith_vault 0 100 0')
    process('xdotool', 'keydown', 'F3', 'key', 'd', 'keyup', 'F3')
    mark('fixture')
    expect(vaultFloor=True, vaultGround=True, vaultCount=1, vaultPhase='DORMANT')
    time.sleep(1)
    shot('entrance')
    mark('portrait')
    key('F1')
    capture('vault-dormant')
    key('F1')
    seal()
    mark('front')
    key(2)
    phase('BRACE', 5)
    shot('warning')
    process('xdotool', 'keydown', 'a')
    try:
        moved = wait_for(lambda s: abs(s.get('vaultX', 0)) > 1.95, 'walk off the grate', timeout=3)
    finally:
        process('xdotool', 'keyup', 'a')
    assert moved['vaultPhase'] == 'BRACE', moved
    phase('BRACE', 31)
    expect(vaultLit=18)
    shot('raised')
    phase('SLAM')
    shot('impact')
    expect(vaultLife=20, vaultPhase='EXPOSED', vaultDuration=60, vaultVented=False, vaultLit=0)
    shot('cool')
    # Walk diagonally back into melee range from the actual dodge, without a camera mark.
    process('xdotool', 'keydown', 'w', 'keydown', 'd')
    try:
        wait_for(lambda s: s.get('vaultZ', 9) < 4.2, 'walk back to the core', timeout=3)
    finally:
        process('xdotool', 'keyup', 'd', 'keyup', 'w')
    expect(vaultAim=True, vaultGround=True, vaultBlade=True, vaultPhase='EXPOSED')
    process('xdotool', 'click', '1')
    s = wait_for(lambda s: s.get('vaultHealth', 40) < 40, 'accepted ordinary counter')
    shot('counter')
    mark('flank')
    phase('RESET')
    key(9)
    mark('vent')
    expect(vaultEmpty=True, vaultValve=True)
    phase('BRACE')
    use()
    expect(vaultVented=True)
    time.sleep(.27)
    shot('vent')
    mark('side')
    key('F1')
    phase('BRACE', 32)
    shot('side')
    phase('SLAM')
    shot('contact')
    expect(vaultPhase='EXPOSED', vaultDuration=100, vaultVented=True)
    mark('portrait')
    time.sleep(.8)
    shot('open')
    key('F1')
    # Compare positional sound from roughly twelve and two blocks.
    mark('far')
    phase('RESET')
    phase('BRACE', 31)
    shot('far')
    phase('EXPOSED')
    mark('close')
    phase('BRACE', 30)
    shot('near')
    phase('SLAM')
    phase('EXPOSED')
    phase('BRACE', 5)
    mark('retreat')
    expect(vaultPhase='DORMANT', vaultHealth=40, vaultImprints=0, vaultLit=0)
    time.sleep(2.2)
    shot('retreat')
    # Play to a claim, then try the same seal again.
    seal()
    key(2)
    for cycle in range(5):
        mark('flank')
        phase('BRACE')
        phase('EXPOSED')
        mark('center')
        expect(vaultAim=True, vaultGround=True, vaultBlade=True)
        for _ in range(4):
            cur = wait_for(lambda t: 'vaultPhase' in t, 'current phase')
            if cur['vaultPhase'] != 'EXPOSED' or cur['vaultTick'] > 51:
                break
            process('xdotool', 'click', '1')
            time.sleep(.62)
        if wait_for(lambda t: 'vaultPhase' in t, 'next move')['vaultPhase'] == 'DEFEATED':
            break
    expect(vaultPhase='DEFEATED', vaultImprints=1)
    mark('portrait')
    key(3)
    capture('vault-imprint', .9)
    key('F1')
    capture('vault-spent')
    key('F1')
    key(1)
    mark('seal')
    expect(vaultDoor=True)
    use()
    expect(vaultPhase='DEFEATED', vaultImprints=1, vaultCount=1)
    result = dict(scope='vault', passed=True, walkTick=moved['vaultTick'], counterHealth=s['vaultHealth'],
                  basic=60, vented=100, retreatReset=True, imprints=1, victoryCycles=cycle+1)
    (qa/'result.json').write_text(json.dumps(result, indent=2))
    print('VAULT_NATIVE_PASS', result, flush=True)
