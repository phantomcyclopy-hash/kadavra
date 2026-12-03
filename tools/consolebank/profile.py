"""Measures a reference SoundFont, per preset, into reference_profile.json: only numbers (envelope times, loop use,
sample rates and lengths, brightness, attack) — no audio is kept. The Console Bank is designed against these numbers.
Usage: python3 profile.py reference.sf2"""
import json, struct, subprocess, sys, os
import numpy as np
HERE = os.path.dirname(os.path.abspath(__file__))
subprocess.run([sys.executable, '-I', os.path.join(HERE, 'sf2read.py'), sys.argv[1]], check=True)
d = json.load(open(os.path.join(__import__('tempfile').gettempdir(), 'sf2parsed.json')))
raw = open(sys.argv[1], 'rb').read(); i = raw.find(b'smpl')
pcm = np.frombuffer(raw[i + 8:i + 8 + d['smpl_bytes']], dtype='<i2').astype(np.float32) / 32768
tc = lambda v: round(2 ** (v / 1200), 4)
DEF = {33: -12000, 34: -12000, 35: -12000, 36: -12000, 37: 0, 38: -12000, 48: 0, 54: 0}

def split(zones, key):
    g = {}
    if zones and key not in zones[0]: g = zones[0]; zones = zones[1:]
    return g, zones

def measure(s):
    x = pcm[s['start']:s['end']]; r = s['rate']
    if len(x) < 256: return None
    n = min(len(x), 8192); X = np.abs(np.fft.rfft(x[:n] * np.hanning(n))) ** 2; fr = np.fft.rfftfreq(n, 1 / r)
    env = np.abs(x); pk = env.max() + 1e-9
    return dict(centroid=float((X * fr).sum() / X.sum()), rolloff95=float(fr[np.searchsorted(np.cumsum(X) / X.sum(), 0.95)]),
                attack_ms=float(np.argmax(env > 0.9 * pk) / r * 1000), seconds=len(x) / r, rate=r, root=s['root'],
                loop=s['le'] > s['ls'] + 8, loop_cycles=(s['le'] - s['ls']) / r * 440 * 2 ** ((s['root'] - 69) / 12) if s['le'] > s['ls'] + 8 else 0)

out = []
for p in sorted(d['presets'], key=lambda p: (p['bank'], p['prog'])):
    pg, pz = split(p['zones'], '41')
    zones = []
    for z in pz:
        ins = d['instruments'][z['41']]
        ig, iz = split(ins['zones'], '53')
        for zz in iz:
            g = dict(DEF); g.update({int(k): v for k, v in ig.items()}); g.update({int(k): v for k, v in zz.items()})
            for k, v in list(pg.items()) + list(z.items()):
                k = int(k)
                if k in (43, 44, 41): continue
                if isinstance(v, int) and k in g and isinstance(g[k], int): g[k] += v
            s = d['samples'][zz['53']]; m = measure(s)
            if m is None: continue
            kr = zz.get('43', [0, 127])
            zones.append(dict(keys=list(kr), attack=tc(g[34]), hold=tc(g[35]), decay=tc(g[36]), sustain_db=g[37] / 10,
                              release=tc(g[38]), atten_db=g[48] / 10, loop_mode=g[54] & 3, **m))
    if not zones: continue
    mid = min(zones, key=lambda z: abs(z['root'] - 60))
    med = lambda k: float(np.median([z[k] for z in zones]))
    out.append(dict(bank=p['bank'], prog=p['prog'], name=p['name'], zones=len(zones),
                    attack=mid['attack'], hold=mid['hold'], decay=mid['decay'], sustain_db=mid['sustain_db'], release=mid['release'],
                    looped=any(z['loop'] and z['loop_mode'] in (1, 3) for z in zones), rate=int(med('rate')), seconds=round(med('seconds'), 3),
                    centroid=round(mid['centroid']), rolloff95=round(mid['rolloff95']), attack_ms=round(mid['attack_ms'], 1),
                    centroid_rel=round(mid['centroid'] / (440 * 2 ** ((mid['root'] - 69) / 12)), 2),
                    key_lo=min(z['keys'][0] for z in zones), key_hi=max(z['keys'][1] for z in zones),
                    drum_keys={str(z['keys'][0]): dict(centroid=round(z['centroid']), seconds=round(z['seconds'], 3), attack_ms=round(z['attack_ms'], 1))
                               for z in zones} if p['bank'] == 128 else None))
json.dump(out, open(os.path.join(HERE, 'reference_profile.json'), 'w'), indent=1)
print(len(out), 'presets profiled')
