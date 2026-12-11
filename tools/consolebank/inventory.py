"""F10.E (0.80.0): the inventory of a built Console Bank — every preset with where its sound comes from, its licence, its
zones, velocity layers, loops, sample rates and size, and the quality measured without listening (loop seams, tuning,
level, brightness). Writes a JSON (the baseline later versions are compared with) and a Markdown table.

Usage: python3 -I inventory.py bank.sf2 out.json out.md"""
import sys, os, json, subprocess, tempfile
HERE = os.path.dirname(os.path.abspath(__file__)); sys.path.insert(0, HERE)
import numpy as np
from scipy.signal import butter, sosfilt
import programs, drums

src, out_json, out_md = sys.argv[1], sys.argv[2], sys.argv[3]
subprocess.run([sys.executable, '-I', os.path.join(HERE, 'sf2read.py'), src], check=True, capture_output=True)
d = json.load(open(os.path.join(tempfile.gettempdir(), 'sf2parsed.json')))
raw = open(src, 'rb').read(); i = raw.find(b'smpl')
pcm = np.frombuffer(raw[i + 8:i + 8 + d['smpl_bytes']], '<i2').astype(np.float64) / 32768
mtof = lambda m: 440 * 2 ** ((m - 69) / 12)

GM_FAMILIES = ['Piano', 'Chromatic percussion', 'Organ', 'Guitar', 'Bass', 'Strings', 'Ensemble', 'Brass', 'Reed', 'Pipe',
               'Synth lead', 'Synth pad', 'Synth effects', 'Ethnic', 'Percussive', 'Sound effects']

def origin(bank, prog):
    """Where a preset's sound comes from, and its licence."""
    if bank == 128:
        if prog >= 3: return ('kit: synthesized', 'CC0 (own synthesis)')
        return ('kit: synthesized + VCSL percussion', 'CC0 (own synthesis; VCSL CC0)')
    if bank >= 2:     # Console Bank 3 (eras.py): all synthesized
        import eras
        return ('synthesized: %s' % eras.ERAS[bank][1][prog][1]['eng'], 'CC0 (own synthesis)')
    table = programs.GM if bank == 0 else programs.EXTRA
    p = table.get(prog)
    if p is None: return ('—', '—')
    if isinstance(p, tuple): p = p[1]                   # bank 1: (name, settings)
    while p.get('share') is not None: p = programs.GM[p['share']]
    e = p['eng']
    if e == 'piano': return ('Salamander Grand Piano V3 (recorded)', 'CC-BY 3.0, Alexander Holm (credited)')
    if e == 'vcsl': return ('VCSL %s (recorded)' % p['p'].get('src', '?'), 'CC0 1.0, Versilian Studios')
    if e == 'vsco': return ('VSCO 2 CE %s (recorded)' % p['p'].get('src', '?'), 'CC0 1.0, Versilian Studios')
    return ('synthesized: %s' % e, 'CC0 (own synthesis)')


def seam(x, ls, le, rate):
    if le - ls < 64: return None
    lp = x[ls:le]; z = np.concatenate([lp, lp, lp])
    h = np.abs(sosfilt(butter(2, min(6000, rate * 0.35) / (rate / 2), 'high', output='sos'), z))
    j = 2 * len(lp); w = max(8, int(rate * 0.002))
    at = h[j - w:j + w].max()
    return float(20 * np.log10((at + 1e-12) / (np.percentile(h[len(lp) + w:j - w], 99.5) + 1e-9)))


def cents(x, rate, root):
    seg = x[int(0.05 * rate):int(0.05 * rate) + 8192]
    if len(seg) < 4096: return None
    g = mtof(root)
    seg = (seg - seg.mean()) * np.hanning(len(seg)); X = np.abs(np.fft.rfft(seg, 1 << 17)); fr = np.fft.rfftfreq(1 << 17, 1 / rate)
    m = (fr > g * 2 ** (-1 / 12)) & (fr < g * 2 ** (1 / 12))
    if not m.any() or X[m].max() < 1e-6: return None
    return float(1200 * np.log2(fr[np.argmax(np.where(m, X, 0))] / g))


def cents_partials(x, rate, root):
    """0.82.0: the same question asked of the first six partials — the median of the strongest three, each found within
    ±60 cents of where it belongs and placed between FFT bins. A weak fundamental (a low piano or string note) or a lone
    noisy peak no longer decides: [cents] reads those as ±99, this reads the note."""
    a = int(0.08 * rate); seg = x[a:a + 32768]
    if len(seg) < 8192: seg = x[:32768]
    if len(seg) < 4096: return None
    g = mtof(root); N = 1 << 19; hz = rate / N
    seg = (seg - seg.mean()) * np.hanning(len(seg)); X = np.abs(np.fft.rfft(seg, N))
    got = []
    for k in range(1, 7):
        t = g * k
        if t > rate * 0.45: break
        lo, hi = int(t * 2 ** (-0.6 / 12) / hz), int(t * 2 ** (0.6 / 12) / hz) + 1
        i = lo + int(np.argmax(X[lo:hi])); fi = float(i)
        if 0 < i < len(X) - 1:
            y0, y1, y2 = np.log(X[i - 1] + 1e-12), np.log(X[i] + 1e-12), np.log(X[i + 1] + 1e-12)
            fi = i + 0.5 * (y0 - y2) / (y0 - 2 * y1 + y2 - 1e-12)
        got.append((X[i], 1200 * np.log2(fi * hz / t)))
    if not got or max(g_[0] for g_ in got) < 1e-6: return None
    got.sort(key=lambda g_: -g_[0])
    return float(np.median([g_[1] for g_ in got[:3]]))


def centroid(x, rate, root):
    """Spectral centroid of the first 0.3 s relative to the note (×f0): the brightness the bank is matched on."""
    seg = x[:int(0.3 * rate)]
    if len(seg) < 1024: return None
    X = np.abs(np.fft.rfft(seg * np.hanning(len(seg)))); fr = np.fft.rfftfreq(len(seg), 1 / rate)
    return float((X * fr).sum() / (X.sum() + 1e-12) / mtof(root))


def rms_db(x, rate):
    seg = x[:int(0.4 * rate)]
    return float(20 * np.log10(np.sqrt(np.mean(seg ** 2)) + 1e-12)) if len(seg) else None


samples = d['samples']
sinfo = {}
for k, s in enumerate(samples):
    x = pcm[s['start']:s['end']]
    looped = s['le'] > s['ls'] + 8
    sinfo[k] = dict(
        bytes=2 * (s['end'] - s['start']), rate=s['rate'], looped=looped,
        seam=seam(x, s['ls'] - s['start'], s['le'] - s['start'], s['rate']) if looped else None,
        cents=cents(x, s['rate'], s['root']) if s['root'] < 128 else None,
        cents_p=cents_partials(x, s['rate'], s['root']) if s['root'] < 128 else None,
        bright=centroid(x, s['rate'], s['root']) if s['root'] < 128 else None,
        level=rms_db(x, s['rate']))

inst_samples = []
for ins in d['instruments']:
    # (the parsed JSON keys generators by their number as text)
    ks = [z['53'] for z in ins['zones'] if '53' in z]      # sampleID
    vels = {tuple(z.get('44', (0, 127))) for z in ins['zones'] if '53' in z}
    inst_samples.append((ks, vels))

rows = []
for p in d['presets']:
    ks, vels = [], set()
    for z in p['zones']:
        if '41' in z:                                      # instrument
            a, v = inst_samples[z['41']]; ks += a; vels |= v
    ks = sorted(set(ks))
    si = [sinfo[k] for k in ks]
    seams = [x['seam'] for x in si if x['seam'] is not None]
    cs = [abs(x['cents']) for x in si if x['cents'] is not None]
    cp = [abs(x['cents_p']) for x in si if x['cents_p'] is not None]
    br = [x['bright'] for x in si if x['bright'] is not None]
    lv = [x['level'] for x in si if x['level'] is not None]
    src_, lic = origin(p['bank'], p['prog'])
    rows.append(dict(
        bank=p['bank'], prog=p['prog'], name=p['name'],
        family=('Kit' if p['bank'] == 128 else ('Own voice' if p['bank'] == 1 else (__import__('eras').ERAS[p['bank']][0] if p['bank'] >= 2 else GM_FAMILIES[p['prog'] // 8]))),
        source=src_, licence=lic, samples=len(ks), velocity_layers=max(1, len(vels)),
        looped=sum(1 for x in si if x['looped']), rates=sorted({x['rate'] for x in si}),
        kb=round(sum(x['bytes'] for x in si) / 1024, 1),
        seam_worst_db=round(max(seams), 1) if seams else None,
        tune_worst_cents=round(max(cs), 1) if cs else None,
        tune_partials_worst_cents=round(max(cp), 1) if cp else None,
        bright_median=round(float(np.median(br)), 2) if br else None,
        level_median_db=round(float(np.median(lv)), 1) if lv else None))
rows.sort(key=lambda r: (r['bank'], r['prog']))

summary = dict(
    file=os.path.basename(src), mb=round(len(raw) / 1e6, 2), presets=len(rows), samples=len(samples),
    sample_mb=round(d['smpl_bytes'] / 1e6, 2),
    multi_velocity=[r['name'] for r in rows if r['velocity_layers'] > 1],
    recorded=sum(1 for r in rows if 'recorded' in r['source']),
    seam_median_db=round(float(np.median([x['seam'] for x in sinfo.values() if x['seam'] is not None])), 1),
    seam_worst_db=round(float(max(x['seam'] for x in sinfo.values() if x['seam'] is not None)), 1),
    tune_median_cents=round(float(np.median([abs(x['cents']) for x in sinfo.values() if x['cents'] is not None])), 1),
    by_family_kb={}, flagged_seam=[], flagged_tune=[])
# each sample counted once per family (presets that share samples, like the pianos, do not count them twice)
fam = {}
for p, r in zip(sorted(d['presets'], key=lambda p: (p['bank'], p['prog'])), rows):
    ks = set()
    for z in p['zones']:
        if '41' in z: ks |= set(inst_samples[z['41']][0])
    fam.setdefault(r['family'], set()).update(ks)
for k, v in fam.items(): summary['by_family_kb'][k] = round(sum(sinfo[x]['bytes'] for x in v) / 1024, 1)
summary['flagged_seam'] = ['%d:%d %s (%s dB)' % (r['bank'], r['prog'], r['name'], r['seam_worst_db']) for r in rows if (r['seam_worst_db'] or 0) > 6]
# tuning means something only for pitched, harmonic sounds: not the kits, sound effects, synth effects, percussive programs,
# bells, timpani or bubbles (their measured "pitch" is a partial)
UNPITCHED = {(0, 14), (0, 47), (1, 102)}
def pitched(r): return r['bank'] != 128 and r['family'] not in ('Percussive', 'Sound effects', 'Synth effects') and (r['bank'], r['prog']) not in UNPITCHED
summary['flagged_tune'] = ['%d:%d %s (%s cents)' % (r['bank'], r['prog'], r['name'], r['tune_worst_cents']) for r in rows if pitched(r) and (r['tune_worst_cents'] or 0) > 20]
summary['flagged_tune_partials'] = ['%d:%d %s (%s cents)' % (r['bank'], r['prog'], r['name'], r['tune_partials_worst_cents']) for r in rows if pitched(r) and (r['tune_partials_worst_cents'] or 0) > 20]
summary['pitched_tune_partials_median_cents'] = round(float(np.median([r['tune_partials_worst_cents'] for r in rows if pitched(r) and r['tune_partials_worst_cents'] is not None])), 1)
summary['pitched_tune_median_cents'] = round(float(np.median([r['tune_worst_cents'] for r in rows if pitched(r) and r['tune_worst_cents'] is not None])), 1)
json.dump(dict(summary=summary, presets=rows), open(out_json, 'w'), indent=1)

def f(v): return '—' if v is None else str(v)
with open(out_md, 'w') as o:
    o.write('| Bank:prog | Name | Family | Source | Licence | Samples | Vel. layers | Looped | Rates (Hz) | KB | Worst seam dB | Worst tune ¢ | Worst tune ¢ (partials) | Brightness ×f0 | Level dB |\n')
    o.write('|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|\n')
    for r in rows:
        o.write('| %d:%d | %s | %s | %s | %s | %d | %d | %d | %s | %s | %s | %s | %s | %s | %s |\n' % (
            r['bank'], r['prog'], r['name'], r['family'], r['source'], r['licence'], r['samples'], r['velocity_layers'], r['looped'],
            ', '.join(str(x) for x in r['rates']), r['kb'], f(r['seam_worst_db']), f(r['tune_worst_cents']), f(r['tune_partials_worst_cents']), f(r['bright_median']), f(r['level_median_db'])))
print(json.dumps(summary, indent=1))
