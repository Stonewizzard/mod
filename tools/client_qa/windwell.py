"""Ride a real Windwell with one mill payment. All interactions use the native Survival client."""
import json

from mill import Workshop


def run(qa, process, native_chat_command, command, expect, capture, wait_for):
    w = Workshop(process, command, expect, capture, wait_for)
    w.key('Escape')
    expect(screen='InGame')
    native_chat_command('time set noon')
    command('windwell_fixture')
    expect(windBound=False, windReady=False, linkedXP=0, otherXP=0, runeWallet=0, runeLapis=2)
    w.key('F1')
    capture('windwell-01-workshop')
    w.key('F1')

    w.choose()
    command('windwell_face')
    expect(windAim=True, runeHeld='rod', rodChoice='first')
    w.use()
    expect(windBound=True, windReady=True, linkedXP=0)
    capture('windwell-02-linked')

    def board(balance):
        w.hold(9, 'empty')
        command('windwell_board')
        return expect(windGrounded=True, windBoarded=True, windAim=True, windReady=True,
                      windActive=False, linkedXP=balance, otherXP=0, runeWallet=0)

    # Observe for a complete lift duration. A client-side delay cannot masquerade as a refusal.
    empty = board(0)
    w.use()
    capture('windwell-03-empty', .25)

    def refused(state):
        if 'windClock' not in state:
            return False
        assert not state['windActive'] and state['windBoarded'] and state['windGrounded'], state
        assert state['linkedXP'] == state['otherXP'] == state['runeWallet'] == 0, state
        return state['windClock'] >= empty['windClock'] + 50

    wait_for(refused, 'empty bank refuses the lift')
    w.fund()
    expect(runeLapis=1, linkedXP=8, otherXP=0, runeWallet=0)
    board(8)
    w.key('F5')
    w.key('F1')
    capture('windwell-04-boarded', .35)
    expect(windAim=True, windBoarded=True, windGrounded=True)
    w.use()
    expect(windRoute=True, windActive=True, windBoarded=True, windGrounded=True, linkedXP=8)
    command('windwell_tilt')

    def charging(minimum):
        def ready(state):
            if 'windTicks' not in state or state.get('windPitch', 90) > 0:
                return False
            assert state['windActive'] and state['windRoute'] and state['windBoarded'], state
            assert state['windGrounded'] and state['linkedXP'] == 8, state
            assert state['otherXP'] == state['runeWallet'] == 0, state
            return state['windTicks'] >= minimum
        return wait_for(ready, f'live updraft after tick {minimum}')['windTicks']

    opening = charging(8)
    capture('windwell-05-updraft', .01)
    crest = charging(max(25, opening + 1))
    capture('windwell-06-crest', .01)
    landed = expect(windLanded=True, windGrounded=True, windBoarded=False, windActive=False,
                    linkedXP=4, otherXP=0, runeWallet=0, runeLapis=1)
    capture('windwell-07-landing', .01)
    w.key('F5')
    capture('windwell-08-balcony', .3)
    w.key('F1')
    capture('windwell-09-payment', .1)
    w.key('F5')
    # Check the settled position as well as the initial arrival packet.
    wait_for(lambda s: s.get('windClock', 0) >= landed['windClock'] + 20, 'one second after landing')
    final = expect(windLanded=True, windGrounded=True, windActive=False,
                   linkedXP=4, otherXP=0, runeWallet=0, runeLapis=1)
    # Return the camera to the pad and ride again in first person.
    board(4)
    w.use()
    expect(windActive=True, windBoarded=True, linkedXP=4)
    command('windwell_tilt')
    wait_for(lambda s: 15 <= s.get('windTicks', 0) < 40, 'first person charge')
    capture('windwell-10-rider', .01)
    expect(windLanded=True, windGrounded=True, windActive=False,
           linkedXP=0, otherXP=0, runeWallet=0, runeLapis=1)
    capture('windwell-11-spent', .2)
    # Independently pay through Survival's normal empty-hand deposit.
    native_chat_command('xp add @s 4 points')
    w.view('bank')
    expect(runeWallet=4, runeAim='first', runeHeld='empty')
    w.use()
    expect(runeWallet=0, linkedXP=4, otherXP=0)
    capture('windwell-12-deposit')
    board(4)
    w.use()
    expect(windActive=True, windBoarded=True, linkedXP=4)
    wait_for(lambda s: 10 <= s.get('windTicks', 0) < 40, 'direction marker')
    capture('windwell-13-direction', .01)
    expect(windLanded=True, windGrounded=True, windActive=False,
           linkedXP=0, otherXP=0, runeWallet=0, runeLapis=1)
    capture('windwell-14-manual', .2)
    (qa / 'result.json').write_text(json.dumps({
        'scope': 'windwell', 'pass': True, 'emptyRefused': True,
        'lapisUsed': 2 - final['runeLapis'], 'credited': 8, 'perLift': 8 - final['linkedXP'], 'millLifts': 2, 'manualDeposit': 4, 'manualLifts': 1, 'finalBalance': 0,
        'otherBank': final['otherXP'], 'wallet': final['runeWallet'],
        'updraftTicks': [opening, crest], 'rise': final['windRise'], 'landing': 'east'
    }, indent=2))
    print('WINDWELL_NATIVE_PASS', flush=True)
