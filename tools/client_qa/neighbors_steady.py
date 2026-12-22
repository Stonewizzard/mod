"""Numeric evidence from the native busy-click runs. A reversal is an observation, never a prerequisite."""
import json
from math import hypot

POSE = ('ms gameTime partial remaining rate frozen repeat eyeX eyeY eyeZ '
        'tick cover toolY spin target silk bare knotX knotY leftX leftY rightX rightY').split()
BUSY = 'ms gameTime remaining repeat wear'.split()


def read_study(qa):
    traces = {'pull': dict(frames=[], clicks=[]), 'repeat': dict(frames=[], clicks=[])}
    for line in (qa / 'client.log').read_text(errors='replace').splitlines():
        if 'STEADY_POSE ' in line:
            key, fields, tag = 'frames', POSE, 'STEADY_POSE '
        elif 'STEADY_BUSY ' in line:
            key, fields, tag = 'clicks', BUSY, 'STEADY_BUSY '
        else:
            continue
        values = [None if s == '-' else json.loads(s) for s in line.split(tag)[1].split()]
        row = dict(zip(fields, values, strict=True))
        traces['repeat' if row['repeat'] else 'pull'][key].append(row)

    (qa / 'captures' / 'neighbors-poses.json').write_text(json.dumps(traces, indent=2))
    summary = {}
    for name, study in traces.items():
        repeat = name == 'repeat'
        rate = 20 if repeat else 5
        clicks = study['clicks']
        frames = [f for f in study['frames'] if f['rate'] == rate and not f['frozen']]
        assert clicks and all(0 < c['remaining'] < 180 and c['wear'] == (0 if repeat else 7)
                              for c in clicks), clicks
        assert frames[0]['ms'] <= clicks[0]['ms'] <= frames[-1]['ms'], clicks
        assert any(f['knotX'] is not None and f['toolY'] > 23 for f in frames)
        backward = []
        for a, b in zip(frames, frames[1:]):
            if b['tick'] >= a['tick'] - .0001:
                continue
            undo = dict(ms=b['ms'], afterClickMs=b['ms'] - clicks[0]['ms'],
                        before=a['tick'], after=b['tick'], spin=b['spin'] - a['spin'])
            if a['knotX'] is not None and b['knotX'] is not None:
                undo['knotDistance'] = hypot(b['knotX'] - a['knotX'], b['knotY'] - a['knotY'])
            backward.append(undo)
        if repeat:
            assert all(f['target'] and f['cover'] == 1 and f['silk'] and not f['bare'] for f in study['frames'])
            assert any(f['tick'] < 10 and f['toolY'] == 18.75 for f in frames)
            assert any(f['tick'] >= 160 and f['toolY'] == 18.75 for f in frames)
        summary[name] = dict(clicks=clicks, frames=len(frames), backward=backward,
                             held=sum(a['tick'] == b['tick'] for a, b in zip(frames, frames[1:])),
                             bareDraws=sum(f['bare'] for f in frames))
    return summary
