"""Validate the first drawn quench poses after real client chunk replacements."""
import json
from pathlib import Path

base = Path('build/client-qa')
log = (base / 'client.log').read_text(errors='replace').splitlines()
shots = json.loads((base / 'result.json').read_text())['clips']
fresh = [i for i, s in enumerate(log) if s.startswith('WYRM_CLOCK ') and ' last=0.0 ' in s]
assert len(fresh) == len(shots) == 3, fresh
for start, mode in zip(fresh, ('wet', 'dry', 'flow')):
    shot = next(v for v in shots.values() if v['test'] == mode)
    left = shot['onReturn']
    assert shot['remaining'] - left == 6 and shot['before'] != shot['after'], shot
    held, running = 0, 0
    previous = 80 - left
    for line in log[start + 1:]:
        if not line.startswith('WYRM_DRAW '):
            continue
        row = dict(pair.split('=', 1) for pair in line.split()[1:])
        if not left - 8 <= int(row['ticks']) <= left:
            break
        # Only the first cast had a stopped valve after the original impact.
        assert float(row['pause']) == (32 if mode == 'wet' else 0), (mode, line)
        pose = 80 * float(row['progress'])
        if row['frozen'] == 'true':
            assert not running and abs(pose - (80 - left)) < .001, line
            held += 1
        else:
            running += 1
        assert pose + .001 >= previous, (mode, previous, line)
        previous = pose
    assert held and running and previous > 80 - left, (mode, held, running, previous)
    print('Quench after six ticks away', mode, left, held, running, previous)
