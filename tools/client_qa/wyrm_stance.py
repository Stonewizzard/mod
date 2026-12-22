"""One south-facing Basalt Wyrm cast. Every use is a real click from the same Survival stance."""
import json
import time

from workshops import finish_clip, record_clip


def run(qa, process, native_chat_command, command, expect, capture, wait_for):
    name = 'workshop-live-wyrm-stance'
    wave = qa / 'wyrm.wav'
    journal = []
    standing = dict(screen='InGame', shopTps=20, shopHudHidden=False, shopSneak=False,
                    shopKind='FOUNDRY', wyrmStanding=True, wyrmFrozen=False, wyrmError='')

    def key(slot):
        process('xdotool', 'key', str(slot))

    def sight(where, **fields):
        mark = 'stance-' + where
        command('shop_wyrm', mark=mark)
        return expect(shopScene='wyrm_' + mark, **standing, **fields)

    def snapshot(state):
        return {k: state[k] for k in (
            'sequence', 'wyrmHand', 'wyrmCount', 'wyrmLava', 'wyrmWater', 'wyrmBuckets', 'wyrmConnectors',
            'shopFormed', 'shopHot', 'shopCold', 'shopTarget', 'shopDonor', 'wyrmHeat', 'wyrmChill',
            'shopPhase', 'shopTicks', 'wyrmCastTicks', 'wyrmSpent', 'wyrmFinished')}

    def click(slot, where, held=None, **after):
        key(slot)
        before = dict(shopPhase=0, shopHit=True, wyrmAtMark=True, wyrmLegal=True,
                      shopFormed=where != 'gap', wyrmCount=int(held is not None))
        if held:
            before['wyrmHand'] = held
        if where == 'gap':
            before['wyrmFace'] = 'UP'
        sight(where, **before)
        # Hold the control in view, then sample the actual crosshair immediately before use.
        if where in ('gap', 'right', 'left', 'result'):
            capture(name + '-' + where, .35)
        else:
            time.sleep(.35)
        state = expect(**standing, **before)
        point = [state['wyrm' + axis] for axis in 'XYZ']
        row = dict(action=where, slot=slot, pick=state['shopPick'], face=state['wyrmFace'],
                   xyz=point, distance=state['wyrmDistance'], before=snapshot(state))
        process('xdotool', 'click', '3')
        done = expect(**standing, shopFormed=True, **after)
        row['after'] = snapshot(done)
        journal.append(row)
        return done

    key('Escape')
    expect(screen='InGame', windowWidth=1280, windowHeight=720)
    native_chat_command('difficulty peaceful')
    native_chat_command('time set noon')
    process('xdotool', 'keydown', 'F3', 'key', 'd', 'keyup', 'F3')
    command('shop_guardian')
    expect(shopScene='shop_guardian', shopKind='FOUNDRY', shopFormed=False)
    sight('setup', shopFormed=False, wyrmLava=1, wyrmWater=1, wyrmBuckets=0, wyrmConnectors=0)
    key(8)
    with record_clip(qa, name, fps=24):
        offset = wave.stat().st_size
        time.sleep(.55)
        click(8, 'gap', 'examplemod:runestone', shopLayout=1, shopDesign=0, shopHandEmpty=True)
        click(1, 'hot', 'minecraft:lava_bucket', shopHot=True, shopHandEmpty=True, wyrmLava=0)
        click(2, 'cold', 'minecraft:water_bucket', shopCold=True, shopHandEmpty=True, wyrmWater=0)
        click(3, 'ancient', 'examplemod:ancient_ingot', shopTarget=True, shopHandEmpty=True)
        click(4, 'copper', 'minecraft:copper_ingot', shopDonor=True, shopHandEmpty=True)
        loaded = dict(shopHot=True, shopCold=True, shopTarget=True, shopDonor=True, wyrmChill=1)
        click(7, 'right', shopPhase=0, wyrmHeat=0, **loaded)
        click(7, 'left', shopPhase=1, wyrmHeat=1, **loaded)
        # The server journal checks all 180 active ticks even between client updates.
        quench = expect(shopPhase=2, wyrmHeat=1, **loaded, **standing)
        done = expect(shopPhase=0, shopTicks=0, wyrmCastTicks=180, wyrmFinished=True, shopDonor=False,
                      shopHot=True, shopCold=False, wyrmSpent=True, wyrmHeat=0, wyrmChill=0, **standing)
        click(7, 'result', wyrmHand='examplemod:forged_connector', shopTarget=False,
              wyrmFinished=False, wyrmCount=1, wyrmConnectors=1, wyrmSpent=True)
        click(2, 'bucket', wyrmHand='minecraft:bucket', wyrmCount=1, wyrmColdEmpty=True, wyrmBuckets=1)
        end = click(1, 'lava', wyrmHand='minecraft:lava_bucket', wyrmCount=1, wyrmCollected=True,
                    shopHot=False, wyrmWater=0, wyrmLava=1, wyrmBuckets=1, wyrmConnectors=1)
        capture(name + '-returned', .75)
    clip = finish_clip(qa / 'captures' / (name + '.mp4'), wave, offset, duration=180)
    assert any(stream['codec_type'] == 'audio' for stream in clip['streams']), clip
    result = dict(scope='wyrm', route='stance', clip=name, media=clip, facing='SOUTH',
                  stance=[0, 0, -32], units='model pixels', tps=20, serverTicks=end['wyrmCastTicks'],
                  quench=snapshot(quench), finished=snapshot(done), clicks=journal)
    (qa / 'result.json').write_text(json.dumps({'pass': True, **result}, indent=2))
    print('WYRM_STANCE_PASS', len(journal), 'uses in one take', flush=True)
