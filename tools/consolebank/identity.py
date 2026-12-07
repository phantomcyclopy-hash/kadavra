"""Which presets of a new bank still play, at full velocity, exactly the samples of an older one (0.82.0).
Usage: python3 -I identity.py old.sf2 new.sf2
Pairs each preset's zones by root (the loudest velocity layer of the new bank) and compares the sample data, loop points
and rate. Prints the presets that differ: they should be exactly the ones meant to change."""
import sys, json, re, subprocess, hashlib
HERE = __import__('os').path.dirname(__import__('os').path.abspath(__file__)); sys.path.insert(0, HERE)
import numpy as np
def load(p):
    subprocess.run([sys.executable, '-I', __import__('os').path.join(HERE, 'sf2read.py'), p], check=True, capture_output=True)
    d = json.load(open(__import__('os').path.join(__import__('tempfile').gettempdir(), 'sf2parsed.json'))); raw = open(p, 'rb').read(); i = raw.find(b'smpl')
    pcm = np.frombuffer(raw[i + 8:i + 8 + d['smpl_bytes']], '<i2')
    out = {}
    for s in d['samples']:
        m = re.match(r'(.*?)v(\d)$', s['name']) if not s['name'].startswith('K') else None
        lay = int(m.group(2)) if m else 0
        key = (s['name'][:4], s['root']) if not s['name'].startswith('K') else (s['name'], 0)
        h = hashlib.md5(pcm[s['start']:s['end']].tobytes()).hexdigest() + f"|{s['ls']-s['start']}|{s['le']-s['start']}|{s['rate']}"
        if key not in out or lay > out[key][0]: out[key] = (lay, h)
    return {k: v[1] for k, v in out.items()}
a = load(sys.argv[1]); b = load(sys.argv[2])
# group by preset prefix (bank+prog = first 4 chars; kits K..)
from collections import defaultdict
pre = lambda n: n[0][:4] if not n[0].startswith('K') else n[0].split('_')[0]
diff = defaultdict(int); tot = defaultdict(int)
for n, h in a.items():
    tot[pre(n)] += 1
    if b.get(n) != h: diff[pre(n)] += 1
print('presets compared', len(tot), 'differing', len(diff))
print('differing (preset, zones):', sorted(diff.items()))
