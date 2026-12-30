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

# The compact specimen artifact carries center crops of the native captures.
# Keep the untouched frames and complete per-contact record in the full QA archive.
gallery = root / 'geode-gallery.json'
if gallery.is_file():
    import subprocess
    for src in sorted((root / 'captures').glob('geode-[0-9][0-9]-*.png')):
        subprocess.run(['convert', str(src), '-gravity', 'center', '-crop', '800x720+0+0',
                        '+repage', '-resize', '640x576', '-dither', 'None', '-colors', '256',
                        str(src.with_name('specimen-' + src.name))], check=True)
    result = root / 'result.json'
    record = json.loads(result.read_text()) if result.is_file() else {}
    if record.get('scope') != 'geode-gallery':
        record['gallery'] = json.loads(gallery.read_text())
        result.write_text(json.dumps(record, indent=2))
