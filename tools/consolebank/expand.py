"""Builds Console Bank 3 from Bank 2: every preset of Bank 2 kept sample for sample (read back with sf2load), and the
new families of eras.py added — banks 2–7 and the kits 128:3–6. Usage:
python3 -I expand.py bank2.sf2 out.sf2 [report.json] [--only 2,3]"""
import os, sys, json, time
HERE = os.path.dirname(os.path.abspath(__file__)); sys.path.insert(0, HERE)
import numpy as np
import build as B
import eras
from dsp import SR, hp, norm
from sf2write import GEN, tc
from sf2load import load
import drums as D


def kits(sf, report):
    made = {}
    for prog, (name, fn) in eras.KITS.items():
        k = fn(); zones = []
        for key in sorted(k):
            x, gain = k[key]
            x = norm(hp(np.asarray(x, dtype=float), 20))
            h = hash(x[:2000].tobytes())
            if h not in made:
                rate = B.drum_rate(x)
                xs = x if rate == SR else B.downsample(x, 0, 0, rate)[0]
                made[h] = sf.add_sample(f'K{prog}_{key}', xs, 0, 0, rate, key)
            atten = max(0.0, B.st_peak_db(x, SR) - (B.TARGET_DB + 6) - gain)
            g = [(GEN['keyRange'], (key, key)), (GEN['release'], tc(2.0)), (GEN['attenuation'], int(round(atten * 10)))]
            if key in D.EXCLUSIVE: g.append((GEN['exclusive'], D.EXCLUSIVE[key]))
            g.append((GEN['sampleID'], made[h]))
            zones.append(g)
        ii = sf.add_instrument(name, zones)
        sf.add_preset(name, 128, prog, ii)
        report.append(dict(bank=128, prog=prog, name=name, zones=len(zones)))


def main():
    src, out = sys.argv[1], sys.argv[2]
    rep_path = sys.argv[3] if len(sys.argv) > 3 and not sys.argv[3].startswith('--') else None
    only = None
    if '--only' in sys.argv: only = {int(x) for x in sys.argv[sys.argv.index('--only') + 1].split(',')}
    sf, info = load(src)
    kept = len(sf.presets)
    eras.rng_seed = None
    import dsp; dsp.rng = np.random.default_rng(3033)
    for m in (eras, __import__('engines'), D): m.rng = dsp.rng
    shared = {}; report = []; t0 = time.time()
    for bank, (family, progs) in eras.ERAS.items():
        if only is not None and bank not in only: continue
        for prog, (name, spec) in progs.items():
            B.program(bank, sf, prog, spec, name, shared, report)
            print(f'{bank}:{prog:3d} {family:12s} {name:16s} {time.time() - t0:6.1f}s', flush=True)
    if only is None or 128 in only:
        kits(sf, report)
    info = dict(info)
    info['ICRD'] = time.strftime('%Y-%m-%d')
    info['ICMT'] = ('Kadavra Console Bank 3: Bank 2 (General MIDI with velocity layers, orchestral recordings, Kadavra voices in bank 1, '
                    'kits 128:0-2) and six families of its own: Experimental (2), Breakcore (3), Hyperpop (4), Dreamcore (5), '
                    'Console era (6), Nostalgia (7); kits 128:3 Breakcore, 128:4 Hyperpop, 128:5 Chip, 128:6 Lo-fi. Built by tools/consolebank.')
    size = sf.write(out, info)
    print('kept', kept, 'presets; now', len(sf.presets), '| samples', len(sf.samples), '| file MB', round(os.path.getsize(out) / 1e6, 2))
    if rep_path: json.dump(report, open(rep_path, 'w'), indent=1)


if __name__ == '__main__':
    main()
