"""Publish a few actual window captures through text logs for connector-based inspection.
All captures, live state, action history and video also remain in the Actions artifact.
"""
from pathlib import Path
import base64,json
root=Path('build/client-qa')
for diagnostic in ('graphics.txt','vulkan.txt'):
    path=root/diagnostic
    if path.exists():print('CLIENT_QA_DIAGNOSTIC '+diagnostic+'\n'+path.read_text(errors='replace')[:16000])
for path in Path('run/visual-qa/crash-reports').glob('*.txt'):
    print('NATIVE_CLIENT_CRASH '+path.name+'\n'+path.read_text(errors='replace')[:24000])
    (root/path.name).write_bytes(path.read_bytes())
log=root/'client.log'
if log.exists():
    lines=log.read_text(errors='replace').splitlines();selected=set()
    for i,line in enumerate(lines):
        if any(word in line for word in ('Exception','Caused by:','FATAL','CLIENT_VISUAL_QA','Rendering screen')):
            selected.update(range(max(0,i-3),min(len(lines),i+25)))
    print('CLIENT_QA_RUNTIME_DIAGNOSTICS\n'+'\n'.join(lines[i] for i in sorted(selected)))
print('CLIENT_QA_RESULT', (root/'result.json').read_text() if (root/'result.json').exists() else 'No result')
print('CLIENT_QA_CAPTURES',len(list((root/'captures').glob('*.png'))),'PNG files in the workflow artifact; binary image payloads are not embedded in logs.')

# Temporary review previews for the draft's Amber regression.
import subprocess
for path in sorted((root / 'captures').glob('regional-amber-*.png')):
    preview = subprocess.check_output(['convert', str(path), '-resize', '800x450>', '-quality', '87', 'jpeg:-'])
    data = base64.b64encode(preview).decode('ascii')
    for i in range(0, len(data), 4096):
        print('AMBER_PREVIEW', path.stem, i, data[i:i + 4096])
