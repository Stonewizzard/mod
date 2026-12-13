"""Native Survey Stand route. Use real player input and read the same pin data as the renderer."""
import json
import time


def run(qa, process, native_chat_command, command, expect, capture):
    def key(name):
        process('xdotool', 'key', str(name))

    def use():
        process('xdotool', 'click', '3')

    def inspect(label):
        time.sleep(.8)
        key('F1')
        capture('survey-' + label)
        key('F1')

    key('Escape')
    expect(screen='InGame')
    native_chat_command('time set noon')
    command('survey_fixture')
    key(1)
    expect(surveyHand='stand', surveyTarget=-1, surveySide='UP')
    use()
    expect(surveyHand='empty', surveyActive=False, surveyFace='NORTH')
    command('survey_north')
    expect(surveyTarget=0, surveySide='NORTH')
    use()
    capture('survey-no-sample')
    expect(surveyActive=False)

    command('survey_top')
    key(2)
    expect(surveyTarget=0, surveySide='UP', surveyHand='sample')
    use()
    expect(surveyHand='empty', surveyCleared=0, surveyActive=False)
    command('survey_north')
    expect(surveyTarget=0, surveySide='NORTH')
    inspect('parked')
    use()
    expect(surveyActive=True, surveyPin=3, surveyEdge=3, surveyCleared=0)
    inspect('full')
    command('survey_drill')
    key(3)
    expect(surveyHand='tool', surveyHit=136, surveySide='NORTH')
    use()
    expect(surveyCleared=9, surveyCondition=100, surveyPin=2)
    key(1)
    command('survey_north')
    expect(surveyTarget=0, surveySide='NORTH', surveyHand='empty')
    inspect('cut')
    command('survey_overview')
    inspect('overview')
    command('survey_east')
    expect(surveyTarget=0, surveySide='EAST')
    use()
    expect(surveyFace='EAST', surveyActive=True, surveyPin=3, surveyCleared=9)
    inspect('east')
    command('survey_north')
    expect(surveyTarget=0, surveySide='NORTH')
    use()
    expect(surveyFace='NORTH', surveyActive=True, surveyPin=2, surveyCleared=9)
    # Follow the lower middle pins with two more strokes on that exact column.
    command('survey_drill')
    key(3)
    for cleared, depth in [(18, 1), (27, 0)]:
        expect(surveyHand='tool', surveySide='NORTH', surveyTarget=1, surveyReady=True)
        time.sleep(.2)
        use()
        expect(surveyCleared=cleared, surveyCondition=100, surveyPin=depth)
    key(1)
    command('survey_north')
    expect(surveyHand='empty', surveyTarget=0, surveySide='NORTH')
    inspect('clear')
    command('survey_pickup')
    time.sleep(.8)
    process('xdotool', 'keydown', 'Shift_L')
    try:
        expect(surveySneak=True, surveyTarget=1)
        time.sleep(.3)
        use()
        expect(surveyHand='sample', surveyActive=False, surveyPin=0)
    finally:
        process('xdotool', 'keyup', 'Shift_L')
    command('survey_north')
    inspect('empty')
    print('SURVEY_NATIVE_PASS: two sides, live drill cut and retraction after pickup', flush=True)
    (qa / 'result.json').write_text(json.dumps({'pass': True, 'scope': 'survey-stand'}, indent=2))
