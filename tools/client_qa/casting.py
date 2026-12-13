"""Native placement, heating, pour, dry rejection, refill, quench and collection."""
import json
import time


def run(qa, process, native_chat_command, command, expect, capture, wait_for):
    def key(value):
        process('xdotool', 'key', str(value))

    def use(slot, item, aim='bench'):
        key(slot)
        expect(castHeld=item, castAim=aim, screen='InGame')
        time.sleep(.24)
        process('xdotool', 'click', '3')

    def view(action):
        command('casting_' + action)
        time.sleep(.38)

    def phase(name, tick=0):
        return wait_for(lambda s: s.get('castStage') == name and s.get('castTicks', -1) >= tick,
                        f'{name} after {tick} ticks')

    key('Escape')
    expect(screen='InGame')
    native_chat_command('time set noon')
    view('fixture')
    use(1, 'bench', 'floor')
    expect(castStage='EMPTY', castWater=0, castLava=True)
    view('wide')
    key('F1')
    capture('casting-bay')
    view('close')
    capture('casting-idle')
    key('F1')
    use(2, 'ancient')
    expect(castStage='LOADING', castAncient=0)
    capture('casting-load')
    use(3, 'copper')
    expect(castStage='HEATING', castCopper=0)
    key('F1')
    phase('HEATING', 60)
    capture('casting-heat', .03)
    phase('MOLTEN')
    capture('casting-molten', 1.05)
    # Check that the cup and latch read once the final heating flame dissipates.
    view('lip')
    expect(castStage='MOLTEN')
    capture('casting-lip')
    view('angle')
    key('F1')
    use(9, 'empty')
    phase('POURING')
    key('F1')
    phase('POURING', 18)
    capture('casting-pour', .05)
    phase('CAST')
    capture('casting-seam', .15)
    key('F1')
    use(9, 'empty')
    time.sleep(.42)
    expect(castStage='CAST', castWater=0, castOutput=0)
    capture('casting-dry', .1)
    view('water')
    use(4, 'water', 'water')
    expect(castStage='CAST', castWater=3, castBucket=1)
    view('close')
    use(9, 'empty')
    expect(castStage='QUENCHING', castWater=2, castLava=True)
    key('F1')
    phase('QUENCHING', 24)
    capture('casting-steam', .04)
    phase('READY')
    capture('casting-ready', .25)
    key('F1')
    use(9, 'empty')
    done = expect(castStage='EMPTY', castOutput=1, castAncient=0, castCopper=0,
                  castWater=2, castBucket=1, castLava=True)
    key(done['castKey'])
    expect(castHeld='connector')
    view('hand')
    capture('casting-collected')
    result = dict(scope='casting-bench', ancientIngots=1, copper=1, waterLevels=1,
                  lavaRetained=True, dryQuenchRejected=True, connectors=done['castOutput'])
    result['pass'] = True
    print('CASTING_NATIVE_PASS', result, flush=True)
    (qa / 'result.json').write_text(json.dumps(result, indent=2))
