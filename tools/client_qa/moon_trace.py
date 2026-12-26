"""Check the first rendered two-measure pose after the hidden handoff."""
from pathlib import Path
import json
import math
import os
import re

base = Path('build/client-qa')
run = json.loads((base / 'result.json').read_text())
log = (base / 'client.log').read_text(errors='replace')
before = os.environ.get('MOON_BEFORE') == '1'
holds = [tuple(map(int, match)) for match in re.findall(
    r'MOON_MATCH hold=(\d+) time=(\d+) tank=(\d+) remaining=(\d+) choice=(-?\d+)', log)]
assert [(i, tank, ticks) for i, _, tank, ticks, _ in holds] == [
    (0, 5, 24), (1, 2, 0), (2, 2, 24), (3, 2, 22), (4, 0, 0)], holds
rows = []
for line in log.splitlines():
    if 'MOON_DRAW ' not in line:
        continue
    controller, phase, left, units, time, partial, advance, view, impact, frozen = line.split('MOON_DRAW ')[1].split()
    if int(controller) == run['controller']:
        rows.append(dict(phase=int(phase), left=int(left), units=int(units), tick=int(time), partial=float(partial),
                         advance=float(advance), pose=float(view), impact=float(impact), frozen=frozen == 'true'))
(base / 'poses.json').write_text(json.dumps(rows, indent=2))
# An idle render or a different counter would mask the bug. Require adjacent extracts
# from the same still, even though an entire offscreen operation lies between them.
index = next(i for i, r in enumerate(rows) if r['phase'] == 4 and r['units'] == -2)
prev, back = rows[index - 1], rows[index]
assert prev['phase'] == 4 and prev['units'] == -3 and prev['left'] == back['left'] == 24, (prev, back)
assert prev['frozen'] and back['frozen'] and back['tick'] > prev['tick'] + 30, (prev, back)
land = next(r for r in rows[index:] if r['left'] == 22 and r['frozen'])
result = dict(original=before, last=prev, back=back, landing=land, server=holds)
print('MOON_RETURN', result, flush=True)
(base / 'landing.json').write_text(json.dumps(result, indent=2))
want = 2 if before else 0
assert math.isclose(back['advance'], want, abs_tol=.001), result
assert math.isclose(back['pose'], 36 + want, abs_tol=.001), result
assert abs(back['impact'] - int(before)) < .001 and land['impact'] > .8, result
if not before:
    for left, impact in ((24, 0), (22, 1)):
        held = [r for r in rows[index:] if r['frozen'] and r['left'] == left and r['units'] == -2]
        assert len(held) > 1
        for pose in held:
            assert abs(pose['pose'] - (60 - left)) < .001 and abs(pose['impact'] - impact) < .001, pose

    # The frozen partial can survive one frame into a live tick. Check both
    # releases so a landing cannot flash, back up midair and hit a second time.
    for old, new in zip(rows[index:], rows[index + 1:]):
        if old['units'] == new['units'] == -2 and old['left'] in (24, 22):
            assert old['pose'] <= new['pose'] + .001, (old, new)

    for old, new in zip(rows, rows[1:]):
        if (old['phase'] == new['phase'] and old['units'] == new['units']
                and old['left'] >= new['left'] and not new['frozen']):
            assert old['pose'] <= new['pose'] + .001, (old, new)
