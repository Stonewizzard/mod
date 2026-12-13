"""Exercise a Tier 6 Collection collar via Survival clicks and audit both inventories."""
import json
import time

from mill import Workshop


def run(qa, process, native_chat_command, command, expect, capture, wait_for):
    w = Workshop(process, command, expect, capture, wait_for)

    def stand(name, target):
        command('collar_' + name)
        expect(collarAim=target, collarGround=True, collarSneak=False)

    def sneak_use(target):
        process('xdotool', 'keydown', 'Shift_L')
        try:
            expect(collarAim=target, collarSneak=True, collarGround=True)
            w.use()
        finally:
            process('xdotool', 'keyup', 'Shift_L')
        expect(collarSneak=False)

    checks = []

    def audit(stage, bank, output, chest):
        command('collar_audit')
        state = expect(collarAudit=len(checks) + 1, serverBank=bank, serverOutput=output,
                       serverChest=chest, serverWallet=48, collarXP=bank, collarOutput=output)
        checks.append({'stage': stage, 'bank': state['serverBank'], 'output': state['serverOutput'],
                       'chest': state['serverChest'], 'wallet': state['serverWallet']})

    def pulse(name, refused):
        wait_for(lambda s: 0 < s.get('collarPulse', 0) <= 27 and s.get('collarStarved') == refused,
                 name + ' pulse')
        capture('collar-' + name, .01)

    w.key('Escape')
    expect(screen='InGame')
    native_chat_command('time set noon')
    process('xdotool', 'keydown', 'F3', 'key', 'd', 'keyup', 'F3')
    command('collar_fixture')
    w.key(1)
    expect(collarTier=6, collarHeld=True, collarMarked=False, collarXP=0, collarOutput=0)
    w.key('F1')
    capture('collar-workshop', 2.2)
    w.key('F1')

    stand('chest', 'chest')
    sneak_use('chest')
    expect(collarHeld=True, collarMarked=True)
    capture('collar-marked')
    stand('rune', 'rune')
    capture('collar-socket')
    sneak_use('rune')
    expect(collarBound=True, collarEmpty=True, collarPulse=0)
    capture('collar-fitted')

    # Supply the finished stack only once normal automatic collection has been paused.
    command('collar_queue')
    expect(collarOutput=3)
    stand('face', 'collar')
    w.use()
    expect(collarStarved=True, collarHeat=0)
    capture('collar-refused', .15)
    expect(collarPulse=0)

    # Repeat without the HUD so the entire recoil can be observed close up.
    w.key('F1')
    command('collar_near')
    expect(collarAim='collar', collarGround=False)
    capture('collar-rest')
    w.use()
    pulse('recoil', True)
    w.key('F1')
    expect(collarPulse=0)
    audit('refused', 0, 3, 0)

    stand('face', 'collar')
    command('collar_fund')
    expect(collarXP=40)
    w.use()
    capture('collar-quote', .4)
    audit('preview', 40, 3, 0)
    expect(collarPulse=0, collarHeat=0)
    w.key('F1')
    sneak_use('collar')
    pulse('send', False)
    w.key('F1')
    expect(collarXP=8, collarOutput=0, collarHeat=1, collarStarved=False)
    capture('collar-sent', .1)
    expect(collarPulse=0)
    audit('confirmed', 8, 0, 3)

    w.key('F1')
    command('collar_wide')
    capture('collar-route')
    w.key('F1')
    stand('chest', 'chest')
    w.use()
    expect(collarChestSlot=3)
    capture('collar-delivered')
    w.key('Escape')
    expect(screen='InGame')
    stand('face', 'collar')
    w.key(2)
    expect(collarEmpty=False)
    process('xdotool', 'mousedown', '1')
    try:
        expect(collarRemoved=True)
    finally:
        process('xdotool', 'mouseup', '1')
    stand('rune', 'rune')
    audit('removed', 8, 0, 3)
    capture('collar-removed')
    (qa / 'result.json').write_text(json.dumps({
        'scope': 'collar', 'pass': True, 'checks': checks,
        'fixtureBankDeposit': 40, 'bankCost': 32, 'chestSlotIron': 3}, indent=2))
    print('COLLAR_NATIVE_PASS', flush=True)
