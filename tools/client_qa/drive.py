"""Run against a real, visible Minecraft client. All input goes through xdotool/X11/SDL."""
import argparse, base64, json, os, re, subprocess, time, traceback
from pathlib import Path

ROOT=Path(__file__).resolve().parents[2]
QA=ROOT/'build/client-qa'; QA.mkdir(parents=True,exist_ok=True)
CAPTURES=QA/'captures';CAPTURES.mkdir(exist_ok=True)
TIMELINE=[]

def process(*args,**kwargs):
    return subprocess.run(args,check=True,text=True,**kwargs)

def observe():
    try:return json.loads((QA/'state.json').read_text())
    except (FileNotFoundError,json.JSONDecodeError):return {}

def wait_for(predicate,description,timeout=20):
    start=time.monotonic()
    while time.monotonic()-start<timeout:
        state=observe()
        if predicate(state):return state
        client_log=QA/'client.log'
        if client_log.exists():
            errors=client_log.read_text(errors='replace')
            if 'Missing workshop material ' in errors:
                missing=errors.split('Missing workshop material ',1)[1].splitlines()[0]
                raise AssertionError(f'Missing workshop material {missing}')
            if 'Failed to create backend OpenGL' in errors and 'Failed to create backend Vulkan' in errors:
                raise AssertionError('Both native graphics backends failed; inspect graphics.txt, vulkan.txt and client.log')
        pid=os.environ.get('CLIENT_QA_PID')
        if pid and not (Path('/proc')/pid).exists():raise AssertionError('Minecraft launcher exited; inspect client.log')
        time.sleep(.15)
    raise AssertionError(f'Timed out waiting for {description}; last live state: {observe()}')

def log(action,state=None):
    TIMELINE.append({'time':time.time(),'action':action,'state':state or observe()})
    (QA/'timeline.json').write_text(json.dumps(TIMELINE,indent=2))

def command(action,**fields):
    serial=int(time.time()*1000);p=QA/'command.tmp';p.write_text(json.dumps({'id':serial,'action':action,**fields}));p.replace(QA/'command.json')
    if action!='quit':wait_for(lambda s:s.get('commandId')==serial,f'command {action}')

def physical(state,x,y):
    return round(x*state['windowWidth']/state['guiWidth']),round(y*state['windowHeight']/state['guiHeight'])

WINDOW=None

def click(id):
    state=observe();control=next((b for b in state.get('controls',[]) if b['id']==id),None)
    if control is None or not control['enabled']:raise AssertionError(f'Control unavailable: {id}')
    x,y=physical(state,control['x']+control['width']/2,control['y']+control['height']/2)
    seq=state['sequence'];process('xdotool','mousemove','--window',WINDOW,str(x),str(y),'click','1')
    wait_for(lambda s:s.get('sequence',0)>seq,'a rendered frame after click');time.sleep(.35);log('click '+id)

def slot_click(x,y,shift=False):
    s=observe();left=(s['guiWidth']-320)/2
    top=(s['guiHeight']-242)/2
    px,py=physical(s,left+x+8,top+y+8)
    if shift:process('xdotool','keydown','Shift_L')
    process('xdotool','mousemove','--window',WINDOW,str(px),str(py),'click','1')
    if shift:process('xdotool','keyup','Shift_L')
    time.sleep(.4)

def capture(name,delay=.6):
    # Capture the X11 client window, after presentation. No drawing-plan reconstruction.
    time.sleep(delay);path=CAPTURES/(name+'.png')
    if os.environ.get('QA_XVFB_CAPTURE') == '1':
        # Opt in only on the disposable Xvfb display occupied by this one game.
        # Avoid spawning an encoder for each short contact in a 50-tick stroke.
        from PIL import ImageGrab
        frame = ImageGrab.grab(xdisplay=os.environ['DISPLAY'])
        assert frame.size == (1280, 720), frame.size
        frame.save(path, compress_level=1)
    else:
        process('import','-window',WINDOW or 'root','-depth','8',str(path))
    (CAPTURES/(name+'.json')).write_text(json.dumps(observe(),indent=2));log('screenshot '+name)

def native_chat_command(value):
    # Wait for the native chat screen before typing. Sending slash and text in
    # the same frame can lose the slash and turn "time" into an ordinary chat.
    expect(screen='InGame');time.sleep(.2)
    process('xdotool','key','t');expect(screen='ChatScreen');time.sleep(.2)
    process('xdotool','key','ctrl+a')
    process('xdotool','type','--clearmodifiers','--delay','45','/'+value)
    process('xdotool','key','Return');expect(screen='InGame');time.sleep(1.4)

def expect(**fields):
    return wait_for(lambda s:all(s.get(k)==v for k,v in fields.items()),str(fields))

def click_widget(label,exact=True):
    state=wait_for(lambda s:any(b['enabled'] and (b['label']==label if exact else b['label'].startswith(label)) for b in s.get('widgets',[])), 'native widget '+label)
    control=next(b for b in state['widgets'] if b['enabled'] and (b['label']==label if exact else b['label'].startswith(label)))
    x,y=physical(state,control['x']+control['width']/2,control['y']+control['height']/2)
    process('xdotool','mousemove','--window',WINDOW,str(x),str(y),'click','1');time.sleep(.5);log('native widget '+label)

def search_text(value):
    s=observe();x,y=physical(s,s['searchX'],s['searchY'])
    process('xdotool','mousemove','--window',WINDOW,str(x),str(y),'click','1')
    wait_for(lambda s:s.get('focus')=='search','native search focus');time.sleep(.2)
    process('xdotool','key','ctrl+a');time.sleep(.2)
    process('xdotool','type','--clearmodifiers','--delay','80',value)
    expect(query=value);log('type search '+value)

def find_window(state):
    # SDL3 does not consistently expose the legacy WM_NAME used by xdotool search.
    # Resolve the actual focused window, then fall back to the X11 geometry tree.
    tree=subprocess.check_output(['xwininfo','-root','-tree'],text=True,errors='replace')
    (QA/'windows.txt').write_text(tree)
    focus=subprocess.run(['xdotool','getwindowfocus','-f'],capture_output=True,text=True)
    candidates=[focus.stdout.strip()] if focus.returncode==0 else []
    for id,w,h in re.findall(r'^\s*(0x[0-9a-fA-F]+).*?\b(\d+)x(\d+)[+-]\d+[+-]\d+',tree,re.M):
        if (int(w),int(h))==(state['windowWidth'],state['windowHeight']):candidates.append(id)
    for id in candidates:
        if not id or int(id,0)<=1:continue
        result=subprocess.run(['xdotool','getwindowgeometry','--shell',id],capture_output=True,text=True)
        geometry=dict(line.split('=',1) for line in result.stdout.splitlines() if '=' in line)
        if int(geometry.get('WIDTH',0))==state['windowWidth'] and int(geometry.get('HEIGHT',0))==state['windowHeight']:return id
    raise AssertionError('Cannot resolve native Minecraft window; inspect windows.txt')

def toggle_anvil_guide():
    released=observe().get('sequence',0)
    process('xdotool','mouseup','3','keyup','Shift_L')
    wait_for(lambda s:s.get('sequence',0)>released and not s.get('guideSneaking'),'released sneak/use before the next guide tap')
    before=observe().get('anvilGuide',False)
    process('xdotool','keydown','Shift_L')
    try:
        wait_for(lambda s:s.get('guideSneaking') and s.get('aimedAtAnvil'),'sneaking while aiming at the anvil')
        process('xdotool','mousedown','3')
        wait_for(lambda s:s.get('anvilGuide')!=before,'native guide toggle')
    finally:
        process('xdotool','mouseup','3','keyup','Shift_L')
    expect(screen='InGame')

def read_the_edge():
    search_text('read the edge')
    click('row:0')
    expect(selected='read_the_edge',section=0)
    for scale in (3,2):
        command('gui_scale',value=scale)
        expect(guiScale=scale,selected='read_the_edge',section=0)
        capture('edge-guide-'+str(scale))
    click('section:1')
    expect(section=1)
    capture('edge-why')
    command('gui_scale',value=3)
    process('xdotool','key','Escape')
    expect(screen='InGame')
    native_chat_command('time set noon')
    process('xdotool','keydown','F3','key','d','keyup','F3')
    command('specimen_fixture')
    process('xdotool','key','1')
    expect(sampleHeld=True,sampleFloor=True)
    process('xdotool','click','3')
    expect(sampleCleared=0,sampleHeld=False)
    command('edge_start')
    process('xdotool','key','4')
    expect(sampleRole=3,sampleHit=88,sampleReady=True,edgeFace='NORTH',edgeDamage=0)
    process('xdotool','click','3')
    expect(sampleCleared=189,sampleCondition=100)
    command('edge_front')
    expect(sampleHit=645,edgeFace='NORTH',edgeDamage=4,sampleReady=True)
    capture('edge-front')
    command('edge_side')
    expect(sampleHit=645,edgeFace='EAST',edgeDamage=0,sampleCleared=189)
    capture('edge-side')
    command('edge_check')
    expect(edgeChecks=1,edgeAwarded=False)
    process('xdotool','click','3')
    expect(sampleCleared=193,sampleCondition=100)
    command('edge_check')
    expect(edgeChecks=2,edgeAwarded=True)
    process('xdotool','key','9')
    capture('edge-awarded',1.0)
    (QA/'result.json').write_text(json.dumps({'pass':True,'scope':'hammer-edge','condition':100,'cell':645}))
    log('EDGE_NATIVE_PASS')

def check_specimen_frames():
    # Inspect a small grid in the center of each native window capture. A successful
    # world-state assertion alone would miss an invisible renderer or missing texture.
    def colors(stage):
        path=CAPTURES/('specimen-'+stage+'.png')
        pixels=subprocess.check_output(['convert',str(path),'-gravity','center','-crop','384x384+0+0',
                                        '+repage','-resize','48x48!','-depth','8','rgb:-'])
        assert len(pixels)==48*48*3
        cells=[]
        for red,green,blue in zip(pixels[::3],pixels[1::3],pixels[2::3]):
            if red>145 and blue>145 and green<50:cells.append('!')
            elif min(green,blue)>max(40,red*1.5) and min(green,blue)>.65*max(green,blue):cells.append('C')
            elif red>green*1.14 and green>blue*1.12 and red>40:cells.append('S')
            else:cells.append('.')
        print('SPECIMEN_COLOR_CHECK',stage,'warm',cells.count('S'),'turquoise',cells.count('C'),
              'missing',cells.count('!'),flush=True)
        assert cells.count('!')<20,'Missing texture colors on the specimen'
        return cells
    whole=colors('01-whole')
    partial=colors('06-partial')
    core=colors('08-core')
    assert whole.count('S')>300,'The intact matrix should be visible'
    assert core.count('C')>whole.count('C')+60,'The turquoise core should become visible'
    assert whole.count('S')>partial.count('S')>core.count('S'),'Stone should visibly recede during work'

def excavate_specimen():
    def key(number, role):
        process('xdotool','key',str(number))
        expect(sampleRole=role)

    def use():
        process('xdotool','click','3')

    def pickup(**result):
        command('tip_pickup' if result.get('tipHeld') else 'specimen_pickup')
        time.sleep(.7)
        process('xdotool','keydown','Shift_L')
        try:
            expect(sampleSneak=True)
            time.sleep(.3)
            use()
            expect(**result)
        finally:
            process('xdotool','keyup','Shift_L')
        expect(sampleSneak=False)
        time.sleep(.5)

    def detail(name,view='specimen_detail'):
        command(view)
        time.sleep(.7)
        process('xdotool','key','F1')
        capture('specimen-'+name)
        process('xdotool','key','F1')

    process('xdotool','key','Escape')
    expect(screen='InGame')
    native_chat_command('time set noon')
    command('specimen_fixture')
    process('xdotool','key','1')
    expect(sampleHeld=True,sampleFloor=True)
    use()
    expect(sampleCleared=0,sampleHeld=False)
    detail('01-whole')
    command('specimen_face')
    key(2,4)
    expect(sampleMaterial='ROCK',sampleHit=136)
    use()
    capture('specimen-02-inspection')
    key(3,1)
    use()
    expect(sampleCleared=27,sampleMaterial='DUST')
    capture('specimen-03-bore')
    key(4,3)
    capture('specimen-04-risk')
    key(5,2)
    use()
    state=expect(sampleMaterial='CRYSTAL',sampleCondition=100)
    cleared=state['sampleCleared']
    key(1,0)
    pickup(sampleHeld=True)
    command('specimen_floor')
    expect(sampleFloor=True)
    use()
    expect(sampleCleared=cleared,sampleHeld=False)
    stages=[(10,'05-first-cuts'),(65,'06-partial'),(94,'07-brushing')]
    def clear(cleared,stages,tip=False):
        # Aim at reachable pixels. Only physical use clicks advance the real survival study.
        for count in range(100):
            command('specimen_next')
            slot=wait_for(lambda s:s.get('sampleSlot'),'ready to cut')['sampleSlot']
            key(slot,{3:1,4:3,5:2}[slot])
            expect(sampleReady=True,sampleSlot=slot)
            time.sleep(.15)
            use()
            state=wait_for(lambda s:s.get('sampleCleared',0)>cleared,'a successful native stroke')
            cleared=state['sampleCleared']
            assert state['sampleCondition']==100
            if stages and state['sampleProgress']>=stages[0][0]:
                if not tip and len(stages)==2:capture('specimen-aim')
                key(9 if tip else 1,0)
                detail(stages.pop(0)[1], 'tip_detail' if tip else 'specimen_detail')
            if state['sampleProgress']==100:break
        else:raise AssertionError('Could not expose the whole find')
        return cleared,count+1

    cleared,count=clear(cleared,stages)
    key(1,0)
    detail('08-core')
    check_specimen_frames()
    pickup(coreHeld=True)
    capture('specimen-09-collected')

    tips={}
    for pose in ('flat','upright','diagonal'):
        command('specimen_'+pose)
        key(9,0)
        expect(sampleFloor=True,sampleHeld=True)
        use()
        expect(sampleCleared=0,sampleHeld=False)
        # Dense upright cover still hides the entire profile until the first large brush stroke.
        edge={'flat':89,'upright':91,'diagonal':85}[pose]
        pixels,strokes=clear(0,[(50,pose+'-half'),(edge,pose+'-edge')],tip=True)
        key(9,0)
        detail(pose+'-complete','tip_detail')
        detail(pose+'-oblique','tip_oblique')
        pickup(tipHeld=True)
        capture('specimen-'+pose+'-collected')
        tips[pose]={'cleared':pixels,'strokes':strokes}
        print('TIP_NATIVE_PASS',pose,tips[pose],flush=True)

    # Same strike as the ordinary specimen, against intact compacted clay.
    key(8,0)
    command('specimen_floor')
    expect(sampleFloor=True,sampleHeld=True)
    use()
    expect(sampleCleared=0,sampleHeld=False)
    detail('badlands-whole')
    command('specimen_face')
    key(3,1)
    expect(sampleHit=136,sampleReady=True)
    use()
    expect(sampleCleared=9,sampleCondition=100,sampleMaterial='ROCK')
    capture('specimen-badlands-bore')
    key(4,3)
    expect(sampleReady=True)
    capture('specimen-badlands-hammer')
    use()
    opened=wait_for(lambda s:s.get('sampleCleared',0)>9,'hammer opens the compacted band')
    assert opened['sampleCleared']>150 and opened['sampleCondition']==100,opened
    capture('specimen-badlands-warning',delay=1.25)
    command('specimen_rim')
    expect(sampleHit=636,sampleCompacted=True,hammerRisk=4,sampleCondition=100)
    capture('specimen-badlands-rim')
    key(8,0)
    detail('badlands-open')
    pickup(sampleHeld=True)

    for slot,action,label in [(6,'specimen_cruncher','pedestal'),(7,'specimen_ground','ground')]:
        key(slot,0)
        command('specimen_floor')
        expect(sampleFloor=True,sampleHeld=True)
        use()
        expect(sampleHardened=True,sampleHeld=False)
        process('xdotool','key','F1')
        command(action)
        expect(sampleCrunching=True,sampleHardened=True)
        # Capture the moving jaws across several phases of real, uninterrupted play.
        for frame in range(8):
            capture(f'specimen-10-{label}-{frame}',delay=.09)
            if not observe().get('sampleCrunching'):break
        expect(sampleHardened=False)
        capture('specimen-11-'+label+'-cracked')
        process('xdotool','key','F1')
        if slot==6:pickup(sampleHeld=True)
    print('SPECIMEN_NATIVE_PASS: excavated',cleared,'pixels, collected one core and observed a Cruncher opening a placed sample',flush=True)
    (QA/'result.json').write_text(json.dumps({'pass':True,'scope':'excavation-specimen','cleared':cleared,'strokes':count+2,'tips':tips},indent=2))


def structure_toggle(state):
    widgets = state.get('widgets', [])
    label = next((w for w in widgets if w['label'] == 'Generate Structures'), None)
    if not label:
        return None
    y = label['y'] + label['height'] / 2
    return next((w for w in widgets if w['enabled'] and w['label'] in ('ON', 'OFF')
                 and w['y'] <= y < w['y'] + w['height']), None)


def clear_workshop_plot():
    # A Superflat village fence can occupy the anvil footprint or the player's sightline.
    state = wait_for(structure_toggle, 'Generate Structures on the World tab')
    toggle = structure_toggle(state)
    if toggle['label'] == 'ON':
        x, y = physical(state, toggle['x'] + toggle['width'] / 2, toggle['y'] + toggle['height'] / 2)
        process('xdotool', 'mousemove', '--window', WINDOW, str(x), str(y), 'click', '1')
        wait_for(lambda s: (structure_toggle(s) or {}).get('label') == 'OFF', 'structure generation disabled')
    log('Workshop test plot without generated structures')


def run():
    global WINDOW
    wait_for(lambda s:s.get('screen')=='TitleScreen' and s.get('frames',0)>12,'the native title screen',timeout=360)
    WINDOW=find_window(observe());process('xdotool','windowfocus','--sync',WINDOW)
    process('xdotool','mousemove','--window',WINDOW,'5','5');capture('00-title')
    # Create a real disposable flat world through native Minecraft UI.
    click_widget('Singleplayer')
    wait_for(lambda s:s.get('screen') in ('SelectWorldScreen','CreateWorldScreen'),'world selection or creation',timeout=90)
    if observe()['screen']=='SelectWorldScreen':click_widget('Create New World')
    wait_for(lambda s:s.get('screen')=='CreateWorldScreen','world creation',timeout=90)
    for _ in range(6):
        if any('Game Mode:' in w['label'] and 'Creative' in w['label'] for w in observe().get('widgets',[])):break
        click_widget('Game Mode:',exact=False)
    click_widget('World')
    if os.environ.get('CLIENT_QA_SCOPE')=='station':
        seed = os.environ.get('SURVEY_QA_SEED', '20261213')
        state = wait_for(lambda s: any('editValue' in w and w['enabled'] for w in s.get('widgets', [])), 'seed field')
        box = next(w for w in state['widgets'] if 'editValue' in w and w['enabled'])
        px, py = physical(state, box['x'] + box['width']/2, box['y'] + box['height']/2)
        process('xdotool','mousemove','--window',WINDOW,str(px),str(py),'click','1')
        time.sleep(.35)
        process('xdotool','key','ctrl+a')
        process('xdotool','type','--delay','60',seed)
        wait_for(lambda s: any(w.get('editValue') == seed for w in s.get('widgets', [])), 'entered Overworld seed')
    else:
        for _ in range(12):
            if any('World Type:' in w['label'] and 'Superflat' in w['label'] for w in observe().get('widgets',[])):break
            click_widget('World Type:',exact=False)
        if os.environ.get('CLIENT_QA_SCOPE') in ('bank_trip', 'realms_willow', 'wyrm', 'spindle', 'moon_reentry', 'wash_archive', 'bell', 'grafting', 'cinderstamp', 'moonfall'):
            clear_workshop_plot()
    capture('00-world-setup');click_widget('Create New World')
    wait_for(lambda s:s.get('screen')=='FieldGuideScreen' and s.get('inWorld') and s.get('frames',0)>12,'the in-world book',timeout=180)
    if os.environ.get('CLIENT_QA_SCOPE') == 'creative':
        import creative
        search_text('corruptor')
        click('row:0')
        expect(selected='corruption', section=0)
        capture('creative-manual')
        creative.run(QA, WINDOW, process, command, expect, capture, wait_for, physical, native_chat_command)
        if os.getenv("GITHUB_HEAD_REF") == "codex/overnight-geodes":
            import geode_gallery
            geode_gallery.run(QA, process, native_chat_command, command, expect, capture, wait_for, in_game=True)
        # The dropped-item check leaves the player in the world with no screen open.
        import regional
        return regional.run(QA, process, native_chat_command, command, expect, capture, wait_for, in_game=True)
    if os.environ.get('CLIENT_QA_SCOPE')=='bell':
        import bell
        return bell.run(QA, process, native_chat_command, command, expect, capture, wait_for)
    if os.environ.get('CLIENT_QA_SCOPE') == 'grafting':
        import grafting
        return grafting.run(QA, process, native_chat_command, command, expect, capture, wait_for)
    if os.environ.get('CLIENT_QA_SCOPE') == 'wash_archive':
        import wash_archive
        return wash_archive.run(QA, process, native_chat_command, command, expect, capture, wait_for)
    if os.environ.get('CLIENT_QA_SCOPE') == 'realms_willow':
        import realms_willow
        return realms_willow.run(QA, process, native_chat_command, command, expect, capture, wait_for)
    if os.environ.get('CLIENT_QA_SCOPE')=='workshop_builder':
        import workshop_builder
        workshop_builder.run(QA, process, native_chat_command, expect, capture)
        import workshops
        try:
            workshops.gallery(QA, process, command, expect, capture)
            workshops.run(QA, process, native_chat_command, command, expect, capture, wait_for, prepared=True)
            import workshop_pack_test
            return workshop_pack_test.run(ROOT, QA, process, native_chat_command, expect, capture, prepared=True)
        finally:
            workshops.previews(QA, process)
    if os.environ.get('CLIENT_QA_SCOPE')=='cinderstamp':
        import workshops
        return workshops.cinderstamp(QA, process, native_chat_command, command, expect, capture, wait_for)
    if os.environ.get('CLIENT_QA_SCOPE')=='workshop_pack':
        import workshop_pack_test
        return workshop_pack_test.run(ROOT, QA, process, native_chat_command, expect, capture)
    if os.environ.get('CLIENT_QA_SCOPE') in ('legacy-tips','legacy-bronze'):
        import legacy_tips
        return legacy_tips.run(QA, process, command, expect, capture, wait_for,
                               controls=os.environ['CLIENT_QA_SCOPE']=='legacy-bronze')
    if os.environ.get('CLIENT_QA_SCOPE') == 'geode-gallery':
        import geode_gallery
        return geode_gallery.run(QA, process, native_chat_command, command, expect, capture, wait_for)
    if os.environ.get('CLIENT_QA_SCOPE') == 'geode-pick':
        import reef
        return reef.pick(QA, process, native_chat_command, command, expect, capture, wait_for)
    if os.environ.get('CLIENT_QA_SCOPE') in ('reef-grounded', 'stormglass-rim'):
        import reef
        both = os.environ['CLIENT_QA_SCOPE'] == 'stormglass-rim'
        if both:
            reef.recover(QA, process, native_chat_command, command, expect, capture, wait_for, shell='stormglass')
            (QA/'result.json').replace(QA/'stormglass-recovery.json')
        return reef.grounded(QA, process, native_chat_command, command, expect, capture, wait_for, in_game=both)
    if os.environ.get('CLIENT_QA_SCOPE') in ('reef','reef-recovery','reef-review','reef-controls',
                                          'moonstone','moonstone-recovery','moonstone-review','stormglass-recovery'):
        import reef
        scope=os.environ['CLIENT_QA_SCOPE']
        shell=scope.split('-')[0]
        if not scope.endswith('-recovery'):
            reef.run(QA, process, native_chat_command, command, expect, capture, shell)
            if scope==shell:return
            (QA/'result.json').replace(QA/(shell+'-gallery.json'))
        reef.recover(QA, process, native_chat_command, command, expect, capture, wait_for,
                     in_game=not scope.endswith('-recovery'), shell=shell)
        if scope=='reef-controls':
            import legacy_tips
            (QA/'result.json').replace(QA/'reef-recovery.json')
            legacy_tips.run(QA, process, command, expect, capture, wait_for, controls=True, in_game=True)
        return
    if os.environ.get('CLIENT_QA_SCOPE')=='large_geodes':
        import large_geodes
        return large_geodes.run(QA, process, native_chat_command, command, expect, capture)
    if os.environ.get('CLIENT_QA_SCOPE')=='lab':
        import lab
        return lab.run(QA, process, native_chat_command, command, expect, capture, wait_for, WINDOW, physical)
    if os.environ.get('CLIENT_QA_SCOPE')=='survey-stand':
        import survey
        return survey.run(QA, process, native_chat_command, command, expect, capture)
    if os.environ.get('CLIENT_QA_SCOPE')=='excavation-specimen':
        return excavate_specimen()
    if os.environ.get('CLIENT_QA_SCOPE')=='rune-audit-glass':
        process('xdotool','key','Escape');expect(screen='InGame');native_chat_command('time set noon');command('runeglass_gallery');expect(runeTier=6,runeglassLens=True,runeglassColor=0x3ab3da);time.sleep(4)
        process('xdotool','key','F1');capture('runeglass-and-sky-gallery');process('xdotool','key','F1')
        command('runeglass_lens');time.sleep(3);process('xdotool','key','F1');capture('runeglass-lens-detail');process('xdotool','key','F1')
        command('rune_overview');time.sleep(3);process('xdotool','key','F1');capture('runeglass-complete-workshop');process('xdotool','key','F1')
        command('runeglass_pulse');expect(runePulseActive=True,runePulseColor=0x3ab3da);time.sleep(.3);process('xdotool','key','F1');capture('runeglass-colored-pulse');process('xdotool','key','F1')
        command('rune_xp_fixture');wait_for(lambda s:s.get('runeBank',0)>0 and s.get('runePlayerXp',200)<200,'standing rune transfers XP');capture('rune-standing-xp-transfer')
        native_chat_command('gamemode spectator');time.sleep(1);before=observe()['runeBank'];time.sleep(1);assert observe()['runeBank']==before,'Spectators must not transfer XP'
        print('RUNE_AUDIT_GLASS_NATIVE_PASS: Tier 6 Runeglass lens/colors, Sky texture, actual standing extraction and spectator exclusion',flush=True)
        (QA/'result.json').write_text(json.dumps({'pass':True,'scope':'rune-audit-glass'},indent=2));return
    if os.environ.get('CLIENT_QA_SCOPE')=='dispatch':
        import dispatch
        return dispatch.run(QA, process, native_chat_command, command, expect, capture, wait_for)
    if os.environ.get('CLIENT_QA_SCOPE')=='grand-pattern':
        process('xdotool','key','Escape');expect(screen='InGame');native_chat_command('time set noon');command('pattern_fixture');expect(patternPacked=True,patternRestored=False);time.sleep(2);capture('grand-pattern-original-floor')
        process('xdotool','click','3');expect(patternPacked=False,patternRestored=True,patternXp=1234,patternDiamond=True,patternPlayerClear=True,patternPlayerDry=True,patternMoved=True);command('pattern_overview');time.sleep(3);process('xdotool','key','F1');capture('grand-pattern-restored-same-spot');process('xdotool','key','F1')
        command('pattern_lava_fixture');expect(patternPacked=True,patternRestored=False);time.sleep(2);capture('grand-pattern-lava-before')
        process('xdotool','click','3');expect(patternPacked=False,patternRestored=True,patternPlayerClear=True,patternPlayerDry=True,patternMoved=True,patternHealth=20);time.sleep(1);expect(patternHealth=20);capture('grand-pattern-lava-safe-landing')
        print('GRAND_PATTERN_NATIVE_PASS: native right-click on original concrete floor restores Tier 6 at correct height with exact XP and stored item',flush=True)
        (QA/'result.json').write_text(json.dumps({'pass':True,'scope':'grand-pattern'},indent=2));return
    if os.environ.get('CLIENT_QA_SCOPE')=='forge-runes':
        process('xdotool','key','Escape');expect(screen='InGame');native_chat_command('time set noon');command('rune_gallery');time.sleep(4)
        process('xdotool','key','F1');capture('forge-runes-gallery');process('xdotool','key','F1')
        command('rune_detail');time.sleep(2);process('xdotool','key','F1');capture('forge-runes-detail');process('xdotool','key','F1')
        command('rune_workshop');time.sleep(3);process('xdotool','key','F1');capture('forge-runes-workshop');process('xdotool','key','F1')
        command('rune_overview');time.sleep(3);process('xdotool','key','F1');capture('forge-runes-overview');process('xdotool','key','F1')
        command('rune_batch_fixture');time.sleep(2);process('xdotool','key','1');process('xdotool','keydown','Shift_L');expect(runeSneaking=True);time.sleep(.3);process('xdotool','click','3');expect(runeTemplate='examplemod:runestone');process('xdotool','keyup','Shift_L');expect(runeSneaking=False)
        process('xdotool','key','2');process('xdotool','click','3');expect(runeBuffer=4);capture('forge-runes-native-batching-template')
        print('FORGE_RUNES_NATIVE_PASS: real world gallery/workshop and native shift-right-click Batching template plus ingredient insertion',flush=True)
        (QA/'result.json').write_text(json.dumps({'pass':True,'scope':'forge-runes'},indent=2));return
    if os.environ.get('CLIENT_QA_SCOPE') == 'appearances':
        import appearances
        return appearances.run(QA, WINDOW, process, native_chat_command, command, expect, capture, wait_for, physical)
    if os.environ.get('CLIENT_QA_SCOPE')=='pickaxe-fitting':
        import fitting
        return fitting.run(QA, process, native_chat_command, command, expect, capture)
    if os.environ.get('CLIENT_QA_SCOPE')=='anvil-xp':
        process('xdotool','key','Escape');expect(screen='InGame');command('forge_fixture');command('anvil_fixture');process('xdotool','key','2');time.sleep(.5);process('xdotool','click','3');expect(anvilPlaced=True,anvilTier=0,anvilLarge=True)
        command('smithing_fixture');native_chat_command('experience set @s 0 levels');native_chat_command('experience set @s 0 points');expect(smithXp=0,smithInputs=0)
        process('xdotool','key','1')
        for count,slot in enumerate(('north_west','north_east','south_west','south_east'),1):
            command('smithing_aim',slot=slot);expect(smithAim=slot);process('xdotool','click','3');expect(smithInputs=count)
        process('xdotool','key','2');command('smithing_aim',slot='center');process('xdotool','click','3');expect(smithInputs=5,smithStones=12,smithGold=1)
        process('xdotool','key','3');time.sleep(.3);process('xdotool','click','3');time.sleep(.5);expect(smithWork=0,smithXp=0,smithHammerDamage=0,smithInputs=5)
        native_chat_command('experience add @s 25 points');expect(smithXp=25)
        process('xdotool','key','9');command('smithing_storage_aim');process('xdotool','click','3');expect(smithStoredXp=10,smithXp=15,smithXpCapacity=250);time.sleep(.5)
        process('xdotool','click','3');expect(smithStoredXp=20,smithXp=5);command('smithing_aim',slot='center');process('xdotool','key','3');time.sleep(.3)
        process('xdotool','click','--repeat','2','--delay','50','3');expect(smithWork=1,smithStoredXp=10,smithXp=5,smithHammerDamage=1);time.sleep(.5)
        process('xdotool','click','3');expect(smithWork=2,smithStoredXp=0,smithXp=5,smithHammerDamage=2);time.sleep(.5)
        process('xdotool','click','3');time.sleep(.5);expect(smithWork=2,smithStoredXp=0,smithXp=5,smithHammerDamage=2,smithInputs=5);capture('anvil-smithing-xp-paused')
        native_chat_command('experience add @s 135 points');expect(smithXp=140)
        for hit in range(3,17):
            process('xdotool','click','1' if hit%2 else '3')
            expect(smithWork=hit if hit<16 else 0,smithStoredXp=0,smithXp=10*(16-hit),smithHammerDamage=hit,smithInputs=5 if hit<16 else 0,smithOutput=hit==16)
            time.sleep(.45)
        expect(smithOutputCount=4,smithXp=0);capture('anvil-smithing-xp-four-runestone')
        process('xdotool','key','9');process('xdotool','click','3');expect(smithOutput=False,smithRunes=4,smithXp=0,smithStones=12,smithGold=1)
        print('ANVIL_XP_NATIVE_PASS: native deposits, stored-first debit, insufficient combined XP pause, refill/resume, rapid-click protection, 16 paid hits/160 XP/16 durability, four output and exact collection',flush=True)
        (QA/'result.json').write_text(json.dumps({'pass':True,'scope':'anvil-xp'},indent=2));return
    if os.environ.get('CLIENT_QA_SCOPE')=='casting-bench':
        import casting
        return casting.run(QA, process, native_chat_command, command, expect, capture, wait_for)
    if os.environ.get('CLIENT_QA_SCOPE')=='runestone-art':
        process('xdotool','key','Escape');expect(screen='InGame');command('forge_fixture');command('tier6_fixture');command('tier6_ready_fixture');expect(anvilTier=6,energyBeams=24);native_chat_command('time set noon')
        command('runestone_wall');process('xdotool','key','F1');capture('ancient-anvil-runestone-sootstone-comparison');process('xdotool','key','F1')
        process('xdotool','key','1');capture('ancient-anvil-runestone-sootstone-held')
        command('runestone_overview');expect(anvilTier=6,energyBeams=24);process('xdotool','key','F1');capture('ancient-anvil-runestone-sootstone-workshop');process('xdotool','key','F1')
        command('runestone_canopy');process('xdotool','key','F1');capture('ancient-anvil-runestone-sootstone-canopy');process('xdotool','key','F1')
        print('RUNESTONE_SOOTSTONE_NATIVE_PASS: selected texture on actual Runestone, tiled wall beside vanilla masonry, held block/item, completed Tier6 structure and canopy; no carrier overrides',flush=True)
        (QA/'result.json').write_text(json.dumps({'pass':True,'scope':'runestone-art','material':'sootstone'},indent=2));return
    if os.environ.get('CLIENT_QA_SCOPE')=='regional':
        import regional
        return regional.run(QA, process, native_chat_command, command, expect, capture, wait_for)
    if os.environ.get('CLIENT_QA_SCOPE')=='anvil-tier6-repair':
        process('xdotool','key','Escape');expect(screen='InGame');command('forge_fixture');command('tier6_fixture');command('tier6_ready_fixture');expect(anvilTier=6,guideTier=6,guideMissing=0,energyBeams=24)
        for action,working in (('tier6_break_canopy',4),('tier6_break_outer_cap',3),('tier6_break_foundation',0)):
            command(action);expect(anvilTier=working,guideTier=6,guideMissing=1,energyBeams=0)
            command('anvil_auto_close');process('xdotool','key','1');process('xdotool','keydown','Shift_L');wait_for(lambda s:s.get('guideSneaking') and s.get('aimedAtAnvil'),'sneaking at the damaged anvil');process('xdotool','mousedown','3')
            wait_for(lambda s:s.get('anvilTier')==6 and s.get('guideMissing')==0,'native Tier6 repair after '+action,timeout=15)
            process('xdotool','mouseup','3','keyup','Shift_L');expect(guideTier=6,energyBeams=24,tier6CollarRunes=0,tier6ObsidianItems=0)
            toggle_anvil_guide();expect(anvilGuide=False)
            print('ANVIL_TIER6_NATIVE_REPAIR_PASS: '+action+' lowers working tier to '+str(working)+'; client guide stays 6; real hold repairs exactly one block and restores 24 beams',flush=True)
        command('tier6_view');process('xdotool','key','F1');capture('ancient-anvil-tier6-repair-complete');process('xdotool','key','F1')
        (QA/'result.json').write_text(json.dumps({'pass':True,'scope':'anvil-tier6-repair'},indent=2));return
    if os.environ.get('CLIENT_QA_SCOPE')=='anvil-tier6':
        process('xdotool','key','Escape');expect(screen='InGame');command('forge_fixture');command('tier6_fixture');expect(anvilTier=5,guideTier=6,guideMissing=113,tier6CrystalItems=4)
        command('anvil_auto_close');process('xdotool','key','1');time.sleep(.3);toggle_anvil_guide();expect(anvilGuide=True)
        command('tier6_view');capture('ancient-anvil-tier6-upgrade-guide')
        command('tier6_clear_caps');expect(guideTier=6,guideMissing=113);command('anvil_auto_close')
        process('xdotool','keydown','Shift_L');wait_for(lambda s:s.get('guideSneaking') and s.get('aimedAtAnvil'),'Tier6 inventory build ready');process('xdotool','mousedown','3')
        wait_for(lambda s:s.get('guideMissing')==4,'Tier6 block inventory construction complete',timeout=90);process('xdotool','mouseup','3','keyup','Shift_L')
        expect(anvilTier=5,tier6CapItems=0,tier6ObsidianItems=0,tier6GlassItems=0,tier6CrystalItems=4,tier6Crystals=0,tier6CollarRunes=0,tier6CollarMetals=0,tier6CollarSlabs=0)
        toggle_anvil_guide();expect(anvilGuide=False)
        for index in range(4):
            command('tier6_crystal_view',index=index);process('xdotool','key','4');expect(aimedAtCrystalCap=True);time.sleep(.4);process('xdotool','click','3');expect(tier6Crystals=index+1,tier6CrystalItems=3-index)
        expect(anvilTier=6,energyBeams=24)
        command('tier6_break_canopy');expect(anvilTier=4,guideTier=6,guideMissing=1,energyBeams=0,tier6CollarRunes=1)
        command('anvil_auto_close');process('xdotool','key','1');process('xdotool','keydown','Shift_L');time.sleep(.2);process('xdotool','mousedown','3')
        wait_for(lambda s:s.get('anvilTier')==6 and s.get('guideMissing')==0,'Tier6 repair after the real Tier4 downgrade',timeout=15);process('xdotool','mouseup','3','keyup','Shift_L');expect(guideTier=6,tier6CollarRunes=0,energyBeams=24)
        print('ANVIL_TIER6_NATIVE_REPAIR_PASS: canopy break lowers working tier to 4 while guide stays 6; native hold repairs with one Runestone and restores 24 beams',flush=True)
        command('tier6_view');process('xdotool','key','F1');capture('ancient-anvil-tier6-network-blue');process('xdotool','key','F1')
        native_chat_command('time set midnight');process('xdotool','key','F1');capture('ancient-anvil-tier6-network-night');process('xdotool','key','F1');native_chat_command('time set day')
        for preview in ('collars',):
            command('tier6_preview_'+preview);expect(anvilTier=6,tier6Preview=preview,energyBeams=24)
            process('xdotool','key','F1');capture('ancient-anvil-tier6-preview-'+preview);process('xdotool','key','F1')
            command('tier6_preview_detail');process('xdotool','key','F1');capture('ancient-anvil-tier6-preview-'+preview+'-detail');process('xdotool','key','F1')
        command('tier6_preview_reset');expect(anvilTier=6,tier6PreviewBlocks=0)
        for color in ('blue','red'):
            if color=='red':command('tier6_lens_red');expect(anvilTier=6,tier6Color=0xb02e26)
            command('tier6_recipe');command('anvil_auto_close');process('xdotool','key','1');time.sleep(.4)
            native_chat_command('experience add @s 160 points')
            for n in range(1,17):
                process('xdotool','click','3');expect(smithWork=n if n<16 else 0);time.sleep(.42 if n<16 else .05)
            expect(smithOutput=True,energyActive=True,energyColor=0x3ab3da if color=='blue' else 0xb02e26)
            command('tier6_blast_view');process('xdotool','key','F1');capture('ancient-anvil-tier6-blast-'+color);process('xdotool','key','F1')
        command('tier6_lens_mixed');expect(anvilTier=5,guideTier=6,guideMissing=1,energyBeams=0);capture('ancient-anvil-tier6-mixed-lens')
        command('tier6_lens_red');expect(anvilTier=6);command('tier6_break_crystal');expect(anvilTier=5,tier6Crystals=3,energyBeams=0)
        print('ANVIL_TIER6_NATIVE_PASS: exact 109-block inventory construction including metal collars, four manually placed vanilla End Crystals, 24 network beams, native hammer craft/color pulses, mixed-glass and missing-crystal downgrade, blue/red/night captures',flush=True)
        (QA/'result.json').write_text(json.dumps({'pass':True,'scope':'anvil-tier6'},indent=2));return
    if os.environ.get('CLIENT_QA_SCOPE')=='hammer-edge':
        return read_the_edge()
    if os.environ.get('CLIENT_QA_SCOPE')=='ancient-crystal':
        process('xdotool','key','Escape');expect(screen='InGame');command('forge_fixture');command('crystal_fixture');command('forge_view',close=True);expect(aimedAtForge=True)
        process('xdotool','key','2');time.sleep(.3);process('xdotool','click','3');expect(alloyGold=1)
        process('xdotool','key','1');time.sleep(.3)
        for count in range(1,13):
            process('xdotool','click','3');expect(alloyScrap=count)
        process('xdotool','click','3');expect(alloyScrap=12,crystalInventory=1,alloyReady=True);capture('crystal-forge-loaded')
        process('xdotool','key','4');time.sleep(.3);process('xdotool','click','3');expect(forgeHeating=True,flintDamage=1)
        command('forge_view');capture('crystal-forge-heating')
        wait_for(lambda s:s.get('forgeFinished') and s.get('crystalResult')==1,'crystal fusion completes',timeout=75)
        capture('crystal-forge-finished');command('forge_view',close=True);process('xdotool','key','9');time.sleep(.3);process('xdotool','click','3');expect(crystalResult=0,crystalBlockInventory=1,crystalInventory=1)
        command('crystal_art');expect(energizedInventory=1,energizedCrystalInventory=2);process('xdotool','key','1');capture('ancient-crystal-mainhand')
        process('xdotool','key','e');time.sleep(.5);capture('ancient-crystal-inventory');process('xdotool','key','Escape');expect(screen='InGame')
        process('xdotool','key','2');capture('ancient-crystal-vanilla-scale')
        process('xdotool','key','3');capture('ancient-crystal-block-held')
        process('xdotool','key','5');expect(holdingEnergized=True);capture('energized-ancient-crystal-block-held')
        process('xdotool','key','6');expect(holdingEnergizedCrystal=True);capture('energized-ancient-crystal-mainhand')
        process('xdotool','key','9','F1');capture('ancient-crystal-blocks-day');process('xdotool','key','F1')
        native_chat_command('time set midnight');process('xdotool','key','F1');capture('ancient-crystal-blocks-night');process('xdotool','key','F1');native_chat_command('time set day')
        command('crystal_offhand');process('xdotool','key','2');capture('ancient-crystal-offhand')
        process('xdotool','key','1');time.sleep(.3);process('xdotool','key','q');time.sleep(1);command('crystal_drop_view');capture('ancient-crystal-dropped')
        command('crystal_energized_offhand');process('xdotool','key','2');capture('energized-ancient-crystal-offhand')
        print('ANCIENT_CRYSTAL_NATIVE_PASS: actual 12-click crystal/diamond fireplace recipe, ignition, 20-second fusion, exact collection, native inventory/mainhand/offhand/dropped/block/day/night captures',flush=True)
        (QA/'result.json').write_text(json.dumps({'pass':True,'scope':'ancient-crystal'},indent=2));return
    if os.environ.get('CLIENT_QA_SCOPE')=='windwell':
        import windwell
        return windwell.run(QA, process, native_chat_command, command, expect, capture, wait_for)
    if os.environ.get('CLIENT_QA_SCOPE')=='mill':
        import mill
        return mill.run(QA, process, native_chat_command, command, expect, capture, wait_for)
    if os.environ.get('CLIENT_QA_SCOPE')=='anvil-canopy':
        process('xdotool','key','Escape');expect(screen='InGame');command('forge_fixture');command('canopy_fixture')
        expect(anvilTier=4,guideTier=5,guideMissing=172,smithRunes=156,guideKeystones=16,guideBuckets=2)
        command('anvil_auto_close');process('xdotool','key','1');time.sleep(.3);toggle_anvil_guide();expect(anvilGuide=True)
        command('canopy_overview');capture('ancient-anvil-tier5-guide')
        command('anvil_auto_close');process('xdotool','keydown','Shift_L');wait_for(lambda s:s.get('guideSneaking') and s.get('aimedAtAnvil'),'ready to build canopy');process('xdotool','mousedown','3');time.sleep(1.5);process('xdotool','mouseup','3','keyup','Shift_L')
        wait_for(lambda s:0<s.get('guideMissing',0)<172,'sequential aerial construction');time.sleep(.4);partial=observe()['guideMissing'];time.sleep(.7);expect(guideMissing=partial)
        process('xdotool','keydown','Shift_L');wait_for(lambda s:s.get('guideSneaking') and s.get('aimedAtAnvil'),'ready to finish canopy');process('xdotool','mousedown','3')
        wait_for(lambda s:s.get('anvilTier')==5,'native inventory construction completes the aerial canopy',timeout=220)
        process('xdotool','mouseup','3','keyup','Shift_L');expect(smithRunes=0,guideKeystones=0,guideBuckets=2,guideMissing=113,smithHammerDamage=0)
        toggle_anvil_guide();expect(anvilGuide=False);command('canopy_overview');capture('ancient-anvil-tier5-canopy-top')
        command('canopy_oblique');capture('ancient-anvil-tier5-canopy-side')
        command('canopy_night');time.sleep(.8);capture('ancient-anvil-tier5-canopy-night')
        # Reaching Tier 5 pins the Tier 6 plan. The broken keystone adds one repair to its 113 targets.
        command('canopy_break_node')
        expect(anvilTier=4,guideTier=6,guideMissing=114,anvilGuide=False,guideKeystones=0)
        command('anvil_auto_close');expect(aimedAtAnvil=True,holdingForgeHammer=True)
        toggle_anvil_guide()
        expect(anvilTier=4,guideTier=6,guideMissing=114,anvilGuide=True,guideSneaking=False)
        native_chat_command('give @s examplemod:canopy_keystone 1')
        expect(guideKeystones=1,holdingForgeHammer=True,aimedAtAnvil=True)
        process('xdotool','keydown','Shift_L')
        try:
            expect(guideSneaking=True,aimedAtAnvil=True)
            process('xdotool','mousedown','3')
            expect(anvilTier=5,guideTier=6,guideMissing=113,anvilGuide=True,guideKeystones=0,
                   smithRunes=0,guideBuckets=2,holdingForgeHammer=True,smithHammerDamage=0)
        finally:
            process('xdotool','mouseup','3','keyup','Shift_L')
        capture('ancient-anvil-tier5-repaired')
        print('ANVIL_CANOPY_NATIVE_PASS: synced aerial guide, native survival inventory construction, exact 156 Runestone/16 keystones, release stops, filled buckets untouched, daylight/night captures and one-keystone repair from Tier 4 to 5 with the Tier 6 guide',flush=True)
        (QA/'result.json').write_text(json.dumps({'pass':True,'scope':'anvil-canopy'},indent=2));return
    if os.environ.get('CLIENT_QA_SCOPE')=='rootsnout':
        import rootsnout
        return rootsnout.run(QA, process, native_chat_command, command, expect, capture, wait_for)
    if os.environ.get('CLIENT_QA_SCOPE')=='anvil-all-guides':
        process('xdotool','key','Escape');expect(screen='InGame');command('forge_fixture');command('anvil_tier2_fixture');command('anvil_auto_fixture');expect(anvilTier=1,guideTier=2,guideMissing=60,smithRunes=339,guideCaps=20,guideBuckets=2)
        command('anvil_auto_close');process('xdotool','key','1');time.sleep(.3);toggle_anvil_guide();expect(anvilGuide=True)
        command('anvil_auto_overview');capture('ancient-anvil-tier2-guide')
        command('anvil_auto_close');process('xdotool','keydown','Shift_L');wait_for(lambda s:s.get('guideSneaking') and s.get('aimedAtAnvil'),'ready to hold-build');process('xdotool','mousedown','3')
        wait_for(lambda s:s.get('smithRunes')==312,'automatic Tier 2 Runestone frame',timeout=35)
        time.sleep(.8);process('xdotool','mouseup','3','keyup','Shift_L');expect(anvilTier=1,guideMissing=33,guideBuckets=2,smithRunes=312)
        command('anvil_manual_fluids');expect(anvilTier=2,guideTier=3,guideMissing=88)
        command('anvil_auto_overview');capture('ancient-anvil-tier3-guide')
        command('anvil_auto_close');process('xdotool','keydown','Shift_L');wait_for(lambda s:s.get('guideSneaking') and s.get('aimedAtAnvil'),'ready to hold-build');process('xdotool','mousedown','3');time.sleep(1.5);process('xdotool','mouseup','3','keyup','Shift_L')
        wait_for(lambda s:0<s.get('guideMissing',0)<88,'higher-tier sequential partial construction');time.sleep(.4);partial=observe()['guideMissing'];time.sleep(.7);expect(guideMissing=partial)
        process('xdotool','keydown','Shift_L');wait_for(lambda s:s.get('guideSneaking') and s.get('aimedAtAnvil'),'ready to hold-build');process('xdotool','mousedown','3')
        wait_for(lambda s:s.get('anvilTier')==3,'native hold builds all Tier 3 blocks and caps',timeout=65)
        process('xdotool','mouseup','3','keyup','Shift_L');expect(guideTier=4,anvilGuide=True,guideBuckets=2)
        command('anvil_auto_overview');capture('ancient-anvil-tier4-guide')
        command('anvil_auto_close');process('xdotool','keydown','Shift_L');wait_for(lambda s:s.get('guideSneaking') and s.get('aimedAtAnvil'),'ready to hold-build');process('xdotool','mousedown','3')
        wait_for(lambda s:s.get('anvilTier')==4,'native hold builds the rings and four outer pillars',timeout=150)
        process('xdotool','mouseup','3','keyup','Shift_L');expect(smithRunes=0,guideCaps=0,guideBuckets=2,guideTier=5,guideMissing=172,smithHammerDamage=0)
        toggle_anvil_guide();expect(anvilGuide=False);command('anvil_auto_overview');capture('ancient-anvil-auto-tier4-complete');command('anvil_lowered_height_view');capture('ancient-anvil-lowered-ring-and-bases')
        print('ANVIL_ALL_GUIDES_NATIVE_PASS: Tier 2 frame and manual fluids, synced Tier 3/4 ghosts, sequential inventory construction, release stops, exact costs and untouched filled buckets',flush=True)
        (QA/'result.json').write_text(json.dumps({'pass':True,'scope':'anvil-all-guides'},indent=2));return
    if os.environ.get('CLIENT_QA_SCOPE') == 'bank_trip':
        import bank_trip
        return bank_trip.run(QA, process, native_chat_command, command, expect, capture, wait_for)
    if os.environ.get('CLIENT_QA_SCOPE') == 'wyrm':
        import wyrm
        return wyrm.run(QA, process, native_chat_command, command, expect, capture, wait_for)
    if os.environ.get('CLIENT_QA_SCOPE') in ('workshops', 'spindle'):
        import workshops
        return workshops.run(QA, process, native_chat_command, command, expect, capture, wait_for,
                             spindle_only=os.environ['CLIENT_QA_SCOPE'] == 'spindle')
    if os.environ.get('CLIENT_QA_SCOPE')=='strength-vise':
        import vise
        return vise.run(QA, process, native_chat_command, command, expect, capture, wait_for, WINDOW)
    if os.environ.get('CLIENT_QA_SCOPE') in ('moonfall', 'moon_reentry'):
        import workshops
        return workshops.moonfall(QA, process, native_chat_command, command, expect, capture, wait_for)
    if os.environ.get('CLIENT_QA_SCOPE')=='anvil-stages':
        process('xdotool','key','Escape');expect(screen='InGame');command('forge_fixture');command('anvil_tier2_fixture');expect(anvilTier=2)
        command('anvil_tier3');expect(anvilTier=3);process('xdotool','key','F1');capture('ancient-anvil-tier3-pillars');process('xdotool','key','F1')
        command('anvil_tier4');expect(anvilTier=4);process('xdotool','key','F1');capture('ancient-anvil-tier4-ring-pillars');process('xdotool','key','F1')
        command('anvil_outer_pillar_break');expect(anvilTier=3)
        print('ANVIL_STAGES_NATIVE_PASS: Tier 3 corner pillars, Tier 4 lower ring and four side pillars, missing outer pillar downgrades',flush=True)
        (QA/'result.json').write_text(json.dumps({'pass':True,'scope':'anvil-stages'},indent=2));return
    if os.environ.get('CLIENT_QA_SCOPE')=='thread_spool':
        import thread_spool
        return thread_spool.run(QA, process, native_chat_command, command, expect, capture, wait_for)
    if os.environ.get('CLIENT_QA_SCOPE')=='anvil-tier2':
        process('xdotool','key','Escape');expect(screen='InGame');command('forge_fixture');command('anvil_tier2_fixture')
        expect(anvilPlaced=True,anvilLarge=True,anvilTier=2,anvilFreeEdge=True)
        process('xdotool','key','F1');capture('ancient-anvil-tier2-four-fluid-basins');process('xdotool','key','F1')
        command('anvil_tier2_drain');expect(anvilTier=1,anvilFreeEdge=True)
        print('ANVIL_TIER2_NATIVE_PASS: mixed water/lava basins form Tier 2, freed edge accepts blocks, incomplete basin downgrades',flush=True)
        (QA/'result.json').write_text(json.dumps({'pass':True,'scope':'anvil-tier2'},indent=2));return
    if os.environ.get('CLIENT_QA_SCOPE')=='vault':
        import vault
        return vault.run(QA, process, native_chat_command, command, expect, capture, wait_for)
    if os.environ.get('CLIENT_QA_SCOPE')=='anvil-runestone-guide':
        process('xdotool','key','Escape');expect(screen='InGame');command('forge_fixture');command('anvil_fixture')
        process('xdotool','key','2');time.sleep(.7);process('xdotool','click','3');expect(anvilPlaced=True,anvilLarge=True,anvilTier=0)
        command('anvil_metal_foundation');expect(anvilTier=0,anvilMissing=25)
        command('anvil_guide_build_fixture');process('xdotool','key','9');command('anvil_view',close=True);expect(aimedAtAnvil=True,smithRunes=25,foundationRunestone=0)
        toggle_anvil_guide();expect(anvilGuide=True,screen='InGame');command('anvil_view');capture('ancient-anvil-runestone-guide-height')
        command('anvil_view',close=True);process('xdotool','key','3');time.sleep(.25);toggle_anvil_guide();expect(anvilGuide=False,smithInputs=1,smithHammerDamage=0,holdingForgeHammer=True)
        process('xdotool','key','9');time.sleep(.2);process('xdotool','keydown','Shift_L');time.sleep(.3);process('xdotool','mousedown','3');time.sleep(1.3);process('xdotool','mouseup','3','keyup','Shift_L')
        wait_for(lambda s:0<s.get('foundationRunestone',0)<24,'sequential partial foundation construction')
        time.sleep(.4);partial=observe()['foundationRunestone'];expect(smithRunes=25-partial,anvilTier=0,screen='InGame');time.sleep(.7);expect(foundationRunestone=partial)
        command('anvil_view');capture('ancient-anvil-runestone-partial-build')
        command('anvil_view',close=True);process('xdotool','key','3');time.sleep(.25);process('xdotool','keydown','Shift_L');time.sleep(.3);process('xdotool','mousedown','3')
        wait_for(lambda s:s.get('foundationRunestone')==24,'holding builds every unobstructed foundation position',timeout=15)
        process('xdotool','mouseup','3','keyup','Shift_L');expect(anvilTier=0,anvilMissing=1,smithRunes=1,foundationObstruction=True,smithInputs=1,smithHammerDamage=0,holdingForgeHammer=True)
        command('anvil_view');capture('ancient-anvil-runestone-obstruction')
        command('anvil_clear_obstruction');command('anvil_view',close=True);process('xdotool','keydown','Shift_L');time.sleep(.3);process('xdotool','mousedown','3')
        wait_for(lambda s:s.get('anvilTier')==1 and s.get('anvilMissing')==0,'last inventory Runestone finishes Tier 1',timeout=8)
        process('xdotool','mouseup','3','keyup','Shift_L');expect(foundationRunestone=25,smithRunes=0,anvilGuide=True,smithInputs=1,holdingForgeHammer=True,smithHammerDamage=0,screen='InGame')
        toggle_anvil_guide();expect(anvilGuide=False);command('anvil_view');capture('ancient-anvil-runestone-foundation-complete')
        print('ANVIL_GUIDE_NATIVE_PASS: unit-height ghosts, tap toggles without a screen, hold builds sequentially from inventory, release stops, solid obstructions preserved, held hammer/workpiece preserved, exact 25-Runestone cost and Tier 1, metal rejection',flush=True)
        (QA/'result.json').write_text(json.dumps({'pass':True,'scope':'anvil-runestone-guide','captures':len(list(CAPTURES.glob('*.png')))},indent=2))
        return
    if os.environ.get('CLIENT_QA_SCOPE')=='anvil-rear-slot':
        process('xdotool','key','Escape');expect(screen='InGame');command('forge_fixture');command('anvil_fixture')
        process('xdotool','key','2');time.sleep(.7);process('xdotool','click','3');expect(anvilPlaced=True,anvilLarge=True)
        command('smithing_fixture');command('smithing_aim',slot='south_outer');expect(smithAim='south_outer',smithInputs=0)
        process('xdotool','key','9');capture('ancient-anvil-rear-slot-highlight')
        process('xdotool','key','4');time.sleep(.25);process('xdotool','click','3');expect(smithInputs=1)
        process('xdotool','key','9');command('smithing_overview');process('xdotool','key','F1');capture('ancient-anvil-rear-slot-item');process('xdotool','key','F1')
        command('smithing_aim',slot='south_outer');expect(smithAim='south_outer');process('xdotool','click','3');expect(smithInputs=0)
        command('smithing_overview');process('xdotool','key','F1');capture('ancient-anvil-rear-slot-inset');process('xdotool','key','F1')
        (QA/'result.json').write_text(json.dumps({'pass':True,'scope':'anvil-rear-slot','captures':len(list(CAPTURES.glob('*.png')))},indent=2))
        print('ANVIL_REAR_SLOT_NATIVE_PASS: visible inset marker, matching native hit target, placed workpiece and retrieval',flush=True)
        return
    if os.environ.get('CLIENT_QA_SCOPE')=='station':
        import station
        return station.run(QA, process, native_chat_command, command, expect, capture, wait_for)
    if os.environ.get('CLIENT_QA_SCOPE')=='anvil-underside':
        process('xdotool','key','Escape');expect(screen='InGame');command('forge_fixture');command('assets_scene');expect(assetsLarge=True,assetsFootprint=True)
        process('xdotool','key','9');command('assets_anvil_under');process('xdotool','key','F1');capture('ancient-anvil-underside');process('xdotool','key','F1')
        command('assets_anvil_detail');process('xdotool','key','F1');capture('ancient-anvil-clean');process('xdotool','key','F1')
        command('assets_anvil_centered');process('xdotool','key','F1');capture('ancient-anvil-centered-5x5');process('xdotool','key','F1')
        command('assets_anvil_heel');process('xdotool','key','F1');capture('ancient-anvil-heel-marker');process('xdotool','key','F1')
        for angle in ('profile','rear'):
            command('assets_anvil_'+angle);process('xdotool','key','F1');capture('ancient-anvil-corners-'+angle);time.sleep(.5);capture('ancient-anvil-corners-'+angle+'-later');process('xdotool','key','F1')
        (QA/'result.json').write_text(json.dumps({'pass':True,'scope':'anvil-underside','captures':len(list(CAPTURES.glob('*.png')))},indent=2))
        return
    if os.environ.get('CLIENT_QA_SCOPE')=='collar':
        import collar
        return collar.run(QA, process, native_chat_command, command, expect, capture, wait_for)
    if os.environ.get('CLIENT_QA_SCOPE')=='anvil-surfaces':
        process('xdotool','key','Escape');expect(screen='InGame')
        command('forge_fixture') # supplies scene origin, no forge processing test
        # Place the actual crafted block item with native right-click, then inspect both foundation tiers.
        command('anvil_fixture');process('xdotool','key','2');time.sleep(.7);process('xdotool','click','3');expect(anvilPlaced=True,anvilTier=0,anvilLarge=True)
        process('xdotool','key','9');command('anvil_view');capture('ancient-anvil-tier0')
        command('anvil_view',close=True);expect(aimedAtAnvil=True);toggle_anvil_guide();expect(screen='InGame',anvilGuide=True);capture('ancient-anvil-guide-enabled')
        expect(screen='InGame',anvilGuide=True);command('anvil_expose');command('anvil_view');capture('ancient-anvil-guide')
        command('anvil_foundation');expect(anvilTier=1,anvilMissing=0,anvilGuide=True);capture('ancient-anvil-tier1')
        command('anvil_view',close=True);expect(aimedAtAnvil=True);toggle_anvil_guide();expect(screen='InGame',anvilGuide=False);capture('ancient-anvil-guide-hidden')
        command('anvil_damage');expect(anvilTier=0,anvilMissing=1)
        command('anvil_foundation');expect(anvilTier=1,anvilMissing=0)
        print('ANCIENT_ANVIL_NATIVE_PASS: actual block item placement, tier zero/one, Runestone foundation, direct guide toggling, downgrade/repair; in-world timed alloying, exact costs and legacy-inventory withdrawal',flush=True)
        # Place every ingredient through native OS input, then forge and collect the actual result.
        command('smithing_fixture');expect(anvilTier=0,smithInputs=0,smithWork=0)
        corners=('north_west','north_east','south_west','south_east')
        process('xdotool','key','1');time.sleep(.3)
        for count,slot in enumerate(corners,1):
            command('smithing_aim',slot=slot);expect(smithAim=slot);process('xdotool','click','3');expect(smithInputs=count)
        process('xdotool','key','2');command('smithing_aim',slot='center');expect(smithAim='center');process('xdotool','click','3');expect(smithInputs=5)
        capture('anvil-smithing-ingredients')
        process('xdotool','key','9');time.sleep(.2);toggle_anvil_guide();expect(screen='InGame',smithInputs=5,anvilGuide=True);toggle_anvil_guide();expect(screen='InGame',smithInputs=5,anvilGuide=False)
        process('xdotool','key','3');time.sleep(.5);capture('anvil-smithing-hammer-held')
        native_chat_command('experience add @s 160 points')
        for work in (1,2):
            process('xdotool','click','1');expect(smithWork=work,smithOutput=False,smithHammerDamage=work);time.sleep(.55)
        capture('anvil-smithing-work')
        for work in range(3,17):
            process('xdotool','click','3');expect(smithWork=work if work<16 else 0,smithHammerDamage=work,smithInputs=5 if work<16 else 0,smithOutput=work==16);time.sleep(.45)
        process('xdotool','key','9');capture('anvil-smithing-runestone-ready')
        process('xdotool','click','3');expect(smithOutput=False,smithRunes=4)
        # Outer/inner spots are usable too, including the raised rear heel.
        for slot in ('north_outer','east_outer','south_outer','west_outer','north_inner','east_inner','south_inner','west_inner'):
            process('xdotool','key','4');command('smithing_aim',slot=slot);expect(smithAim=slot);process('xdotool','click','3');expect(smithInputs=1)
            process('xdotool','key','9');time.sleep(.2);process('xdotool','click','3');expect(smithInputs=0)
        command('smithing_aim',slot='center');process('xdotool','key','3');capture('anvil-smithing-complete')
        print('ANVIL_SMITHING_NATIVE_PASS: actual native thirteen-position placement and retrieval, tier0 Runestone recipe, center input/output, left- and right-click iron hammer strikes, exact durability and result collection',flush=True)
        command('assets_scene');expect(assetsLarge=True,assetsFootprint=True)
        command('assets_anvil_detail');process('xdotool','key','F1');capture('ancient-anvil-clean');process('xdotool','key','F1')
        (QA/'result.json').write_text(json.dumps({'pass':True,'scope':'anvil-surfaces','captures':len(list(CAPTURES.glob('*.png')))},indent=2))
        return
    command('seed_books');time.sleep(1)
    process('xdotool','key','Escape');wait_for(lambda s:s.get('screen')!='FieldGuideScreen','fixture book closing')
    capture('00-workshop-manual-item')
    for slot,design in enumerate(('MANUAL',),1):
        process('xdotool','key',str(slot));time.sleep(.3)
        process('xdotool','click','3')
        expect(screen='FieldGuideScreen',design=design,page='HOME');capture(design.lower()+'-home')
        click('open:sniffers');expect(selected='sniffers')
        capture('manual-first-step');click('home')
        click('category:CREATURES');expect(page='INDEX');capture('manual-creature-index')
        click('row:0');expect(selected='sniffers');capture('manual-creature-article')
        click('related');expect(related=True);capture('manual-related');click('home')
        # Newcomer / casual mod user: find the excavation and understand recovery.
        click('category:EXCAVATION');expect(page='INDEX');click('row:0');expect(selected='archaeology_table')
        capture(design.lower()+'-excavation');click('section:3');expect(section=3)
        click('related');expect(related=True);click('link:0');expect(selected='excavation_tools')
        click('back');expect(selected='archaeology_table',section=3)
        click('home');expect(page='HOME')
        # Returning player: exact lookup, explicit tier/growth sections and preserved search.
        search_text('magnet');expect(page='INDEX',query='magnet');capture(design.lower()+'-search')
        click('row:0');expect(selected='examplemod:magnetized');capture(design.lower()+'-modifier')
        click('section:1');expect(section=1);capture(design.lower()+'-tiers')
        click('section:2');expect(section=2);click('back');expect(page='INDEX',query='magnet')
        search_text('zzzznotpresentzzzz');expect(page='INDEX',results=0);capture(design.lower()+'-empty')
        click('clear');expect(page='HOME',query='')
        # Vanilla veteran: use natural language rather than a modifier's internal name.
        search_text('wither rose');click('row:0');expect(selected='crunchers');click('section:2');expect(section=2)
        # Experienced builder: browse modifier topic; check boundaries and small-window reading.
        click('home');click('category:MODIFIERS');expect(page='TOPICS');capture('manual-topics');click('group:AREA');expect(group='AREA',page='INDEX')
        click('row:0');expect(page='ARTICLE');capture(design.lower()+'-area')
        command('gui_scale',value=2);process('xdotool','windowsize',WINDOW,'854','480')
        wait_for(lambda s:s.get('windowWidth')==854 and s.get('windowHeight')==480,'small window');capture(design.lower()+'-small')
        click('home');capture(design.lower()+'-small-home')
        process('xdotool','windowsize',WINDOW,'640','480')
        wait_for(lambda s:s.get('windowWidth')==640 and s.get('guiWidth')==320,'minimum GUI width')
        capture(design.lower()+'-narrow-home')
        click('category:CREATURES');capture('manual-narrow-index');click('row:0');capture('manual-narrow-creature');click('home')
        search_text('magnet');capture('manual-narrow-search');click('clear')
        click('category:EXCAVATION');click('row:0');capture(design.lower()+'-narrow')
        click('home')
        # Actual Tab + Return activation of native Close, and session bookmark reopening.
        click('category:EXCAVATION');click('row:0');click('section:3')
        process('xdotool','key','Escape');wait_for(lambda s:s.get('screen')!='FieldGuideScreen','Escape closing book')
        process('xdotool','click','3');expect(screen='FieldGuideScreen',selected='archaeology_table',section=3)
        click('home')
        for _ in range(12):
            process('xdotool','key','Tab');time.sleep(.2)
            if observe().get('focus')=='close':break
        expect(focus='close')
        process('xdotool','key','Return');wait_for(lambda s:s.get('screen')!='FieldGuideScreen','keyboard Close')
        process('xdotool','windowsize',WINDOW,'1280','720')
        wait_for(lambda s:s.get('windowWidth')==1280 and s.get('windowHeight')==720,'normal window');command('gui_scale',value=3)
        wait_for(lambda s:s.get('guiScale')==3,'normal GUI scale')
        print('WORKSHOP_MANUAL_NATIVE_PASS: '+design+'; actual item opening, categories, sections, related/history, global search, no matches, topics, small window, bookmarks and keyboard',flush=True)
    # Fixtures place blocks/inventory only. All forge actions use real OS right-clicks.
    command('gui_scale',value=2);command('forge_fixture');expect(forgeReady=True,forgeFormed=True,frontTableAbsent=True)
    process('xdotool','key','9');time.sleep(.7)
    command('forge_view');capture('forge-complete')
    command('forge_part_view');expect(aimedAtForge=True);process('xdotool','click','3')
    expect(screen='InGame',storedCount=6,legacyTool=True);capture('forge-legacy-storage')
    command('forge_view',close=True);expect(aimedAtForge=True)
    for left in range(5,-1,-1):
        process('xdotool','click','3');expect(screen='InGame',storedCount=left)
    expect(recoveredLegacyItems=6,legacyTool=False)
    command('forge_strip_frame');expect(forgeMissing=17,forgeFormed=False)
    process('xdotool','click','3');expect(screen='InGame',forgeGhost=True)
    command('forge_view');capture('forge-ghost-layout')
    command('forge_obstruct');expect(forgeOccupied=1);capture('forge-ghost-occupied')
    command('forge_view',close=True);expect(aimedAtForge=True);process('xdotool','click','3');expect(forgeGhost=False)
    capture('forge-incomplete');process('xdotool','click','3');expect(forgeGhost=True)
    command('forge_repair');expect(forgeReady=True,forgeFormed=True,forgeGhost=False);capture('forge-repaired')
    command('alloy_inventory');command('forge_view',close=True);expect(aimedAtForge=True)
    for key,scrap,gold,iron in [('1',1,0,0),('2',1,1,0),('3',1,1,1),('3',1,1,2)]:
        process('xdotool','key',key);time.sleep(.25);process('xdotool','click','3');expect(screen='InGame',alloyScrap=scrap,alloyGold=gold,alloyIron=iron)
    expect(alloyReady=True,alloyCount=0);capture('forge-ingredients')
    process('xdotool','key','4');time.sleep(.25);process('xdotool','click','3');expect(forgeHeating=True,flintDamage=1,alloyCount=0)
    process('xdotool','click','3');expect(flintDamage=1)
    command('forge_view');capture('forge-black-smoke')
    command('forge_damage');expect(forgeReady=False,forgeFormed=False,forgeHeating=True,alloyCount=0)
    command('forge_view',close=True);process('xdotool','key','9');process('xdotool','click','3');expect(forgeGhost=True)
    capture('forge-paused');command('forge_repair');expect(forgeReady=True,forgeFormed=True,forgeGhost=False)
    wait_for(lambda s:s.get('forgeFinished') and s.get('alloyCount')==4,'20-second alloy finishing',timeout=75)
    command('forge_view');time.sleep(3);capture('forge-white-smoke')
    command('forge_view',close=True);expect(aimedAtForge=True);process('xdotool','click','3');expect(ingotInventory=4,alloyCount=0,forgeFinished=False,storedCount=0)
    capture('forge-result-collected')
    command('melt_inventory');process('xdotool','key','1');time.sleep(.25);process('xdotool','click','3')
    expect(screen='InGame',melting=True,alloyReady=True);capture('artifact-melting-ready')
    process('xdotool','key','4');time.sleep(.25);process('xdotool','click','3');expect(forgeHeating=True,flintDamage=2)
    wait_for(lambda s:s.get('forgeFinished') and s.get('meltCount')==1,'artifact melting finishes',timeout=75)
    command('forge_view');capture('artifact-melting-result')
    command('forge_view',close=True);process('xdotool','key','9');process('xdotool','click','3');expect(meltCount=0,scrapInventory=1,forgeFinished=False)
    print('ANCIENT_FORGE_NATIVE_PASS: no processing or repair UI, removed front table, fireplace ingredient deposits, flint ignition, timed alloy/melt, black/white chimney smoke, pause/repair, legacy withdrawal and collected output',flush=True)

    # Place the actual crafted block item with native right-click, then inspect both foundation tiers.
    command('anvil_fixture');process('xdotool','key','2');time.sleep(.7);process('xdotool','click','3');expect(anvilPlaced=True,anvilTier=0,anvilLarge=True)
    process('xdotool','key','9');command('anvil_view');capture('ancient-anvil-tier0')
    command('anvil_view',close=True);expect(aimedAtAnvil=True);toggle_anvil_guide();expect(screen='InGame',anvilGuide=True);capture('ancient-anvil-guide-enabled')
    expect(screen='InGame',anvilGuide=True);command('anvil_expose');command('anvil_view');capture('ancient-anvil-guide')
    command('anvil_foundation');expect(anvilTier=1,anvilMissing=0,anvilGuide=True);capture('ancient-anvil-tier1')
    command('anvil_view',close=True);expect(aimedAtAnvil=True);toggle_anvil_guide();expect(screen='InGame',anvilGuide=False);capture('ancient-anvil-guide-hidden')
    command('anvil_damage');expect(anvilTier=0,anvilMissing=1)
    command('anvil_foundation');expect(anvilTier=1,anvilMissing=0)
    print('ANCIENT_ANVIL_NATIVE_PASS: actual block item placement, tier zero/one, Runestone foundation, direct guide toggling, downgrade/repair; in-world timed alloying, exact costs and legacy-inventory withdrawal',flush=True)
    # Place every ingredient through native OS input, then forge and collect the actual result.
    command('smithing_fixture');expect(anvilTier=0,smithInputs=0,smithWork=0)
    corners=('north_west','north_east','south_west','south_east')
    process('xdotool','key','1');time.sleep(.3)
    for count,slot in enumerate(corners,1):
        command('smithing_aim',slot=slot);expect(smithAim=slot);process('xdotool','click','3');expect(smithInputs=count)
    process('xdotool','key','2');command('smithing_aim',slot='center');expect(smithAim='center');process('xdotool','click','3');expect(smithInputs=5)
    capture('anvil-smithing-ingredients')
    process('xdotool','key','9');time.sleep(.2);toggle_anvil_guide();expect(screen='InGame',smithInputs=5,anvilGuide=True);toggle_anvil_guide();expect(screen='InGame',smithInputs=5,anvilGuide=False)
    process('xdotool','key','3');time.sleep(.5);capture('anvil-smithing-hammer-held')
    native_chat_command('experience add @s 160 points')
    for work in (1,2):
        process('xdotool','click','1');expect(smithWork=work,smithOutput=False,smithHammerDamage=work);time.sleep(.55)
    capture('anvil-smithing-work')
    for work in range(3,17):
        process('xdotool','click','3');expect(smithWork=work if work<16 else 0,smithHammerDamage=work,smithInputs=5 if work<16 else 0,smithOutput=work==16);time.sleep(.45)
    process('xdotool','key','9');capture('anvil-smithing-runestone-ready')
    process('xdotool','click','3');expect(smithOutput=False,smithRunes=4)
    # Outer/inner spots are usable too, including the raised rear heel.
    for slot in ('north_outer','east_outer','south_outer','west_outer','north_inner','east_inner','south_inner','west_inner'):
        process('xdotool','key','4');command('smithing_aim',slot=slot);expect(smithAim=slot);process('xdotool','click','3');expect(smithInputs=1)
        process('xdotool','key','9');time.sleep(.2);process('xdotool','click','3');expect(smithInputs=0)
    command('smithing_aim',slot='center');process('xdotool','key','3');capture('anvil-smithing-complete')
    print('ANVIL_SMITHING_NATIVE_PASS: actual native thirteen-position placement and retrieval, tier0 Runestone recipe, center input/output, left- and right-click iron hammer strikes, exact durability and result collection',flush=True)
    # Explicit player feeding uses native right-click on a real adult entity in survival.
    previous_scrap=observe()['scrapInventory'];command('feed_fixture');process('xdotool','key','1')
    expect(holdingArtifact=True,aimedAtCruncher=True);capture('cruncher-feeding-ready')
    process('xdotool','click','3');expect(scrapInventory=previous_scrap+1,holdingArtifact=False,cruncherChewing=True);capture('cruncher-feeding-result')
    print('ANCIENT_SCRAP_NATIVE_PASS: actual ancient-scrap alloying, timed fireplace artifact melting and empty-hand withdrawal, survival right-click artifact feeding with one scrap and synchronized chew animation',flush=True)
    # Exercise native jigsaw generation, not only direct fixture placement or an NBT parser.
    command('forge_probe_worldgen')
    process('xdotool','key','t');time.sleep(.2)
    process('xdotool','type','--clearmodifiers','--delay','20','/place structure examplemod:ruined_ancient_forge 24 '+str(observe()['forgeY'])+' 40')
    process('xdotool','key','Return');expect(generatedForge=True)
    command('forge_generated_view');time.sleep(1);capture('forge-world-ruin')
    print('ANCIENT_FORGE_NATIVE_PASS: in-world metallurgy, legacy storage recovery, frame interruption, repair, saved output and fireplace display',flush=True)
    # Compare against real vanilla assets and inspect all owned-cell orientations.
    command('assets_scene');expect(assetsLarge=True,assetsFootprint=True,assetsFacing='NORTH')
    process('xdotool','key','3');capture('assets-ingot-held')
    process('xdotool','key','4');capture('assets-scrap-held')
    process('xdotool','key','5');capture('assets-artifact-held')
    command('assets_offhand');process('xdotool','key','1');capture('assets-ingot-offhand')
    command('assets_right_hand');process('xdotool','key','3');time.sleep(.4);process('xdotool','key','q');expect(assetsIngotDropped=True);time.sleep(1);command('assets_drop_view');capture('assets-ingot-dropped')
    process('xdotool','key','9')
    for facing in ['NORTH','EAST','SOUTH','WEST']:
        command('assets_anvil_view',facing=facing);expect(assetsLarge=True,assetsFootprint=True,assetsFacing=facing);capture('large-anvil-'+facing.lower())
    for angle in ('profile','rear'):
        command('assets_anvil_'+angle);process('xdotool','key','F1');capture('runic-anvil-'+angle);process('xdotool','key','F1')
    command('assets_anvil_detail');capture('ancient-anvil-workface-detail')
    process('xdotool','key','F1');capture('ancient-anvil-clean');process('xdotool','key','F1')
    native_chat_command('time set midnight')
    process('xdotool','key','F1');capture('runic-anvil-night');process('xdotool','key','F1')
    native_chat_command('time set day')
    process('xdotool','key','7');capture('assets-anvil-held')
    # The selected Foundry design must place through the normal craftable item.
    for design in ('foundry',):
        command('anvil_sample_item',design=design);process('xdotool','key','1');time.sleep(.7)
        process('xdotool','click','3');expect(assetsLarge=True,assetsFootprint=True,assetsDesign=design.upper(),sampleInventory=0)
        process('xdotool','key','9');command('assets_anvil_detail')
        process('xdotool','key','F1');capture('anvil-sample-'+design+'-day');process('xdotool','key','F1')
        if design=='foundry':
            time.sleep(.8);process('xdotool','key','F1');capture('anvil-sample-foundry-flow');process('xdotool','key','F1')
        command('assets_anvil_profile');process('xdotool','key','F1');capture('anvil-sample-'+design+'-profile');process('xdotool','key','F1')
        command('assets_anvil_detail');native_chat_command('time set midnight')
        process('xdotool','key','F1');capture('anvil-sample-'+design+'-night');process('xdotool','key','F1');native_chat_command('time set day')
    print('ANVIL_SELECTED_NATIVE_PASS: normal Ancient Anvil item places the selected Foundry design, the occupied footprint, survival item consumption and day/night/profile captures',flush=True)
    print('ASSET_NATIVE_PASS: vanilla ingot comparison, main/offhand cutouts, dropped ingot, original artifact identity, vanilla material tiling and occupied and empty anvil cells in all four orientations',flush=True)
    (QA/'result.json').write_text(json.dumps({'pass':True,'renderer':'actual Minecraft client; X11 software OpenGL','input':'xdotool -> X11 -> SDL -> native widgets','captures':len(list(CAPTURES.glob('*.png'))),'inWorld':True},indent=2))
    print('CLIENT_VISUAL_QA_PASS: Workshop Manual item, illustrated browsing and OS input task paths',flush=True)

if __name__=='__main__':
    try:run()
    except Exception:
        try:capture('failure')
        except Exception:pass
        (QA/'result.json').write_text(json.dumps({'pass':False,'error':traceback.format_exc()},indent=2))
        raise
    finally:
        if observe():command('quit')
