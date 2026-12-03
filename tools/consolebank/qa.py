"""Checks a built bank without listening: loop seams (clicks) and tuning at each zone's root.
Usage: python3 -I qa.py bank.sf2"""
import sys, os, json, subprocess
HERE = os.path.dirname(os.path.abspath(__file__)); sys.path.insert(0, HERE)
import numpy as np
from scipy.signal import butter, sosfilt
src = sys.argv[1]
subprocess.run([sys.executable, '-I', os.path.join(HERE, 'sf2read.py'), src], check=True, capture_output=True)
d = json.load(open(os.path.join(__import__('tempfile').gettempdir(), 'sf2parsed.json')))
raw = open(src, 'rb').read(); i = raw.find(b'smpl')
pcm = np.frombuffer(raw[i + 8:i + 8 + d['smpl_bytes']], '<i2').astype(np.float64) / 32768
mtof = lambda m: 440 * 2 ** ((m - 69) / 12)
bad = []


def seam(x, ls, le, rate):
    """High-frequency energy at the loop seam against the loop's own (dB): a click stands out."""
    if le - ls < 64: return 0.0
    lp = x[ls:le]; z = np.concatenate([lp, lp, lp])
    h = np.abs(sosfilt(butter(2, min(6000, rate * 0.35) / (rate / 2), 'high', output='sos'), z))
    j = 2 * len(lp); w = max(8, int(rate * 0.002))
    at = h[j - w:j + w].max(); ref = np.percentile(h[len(lp) + w:j - w], 99.5) + 1e-9
    return float(20 * np.log10(at / ref))


def f0_of(x, rate, guess):
    seg = x[int(0.05 * rate):int(0.05 * rate) + 8192]
    if len(seg) < 4096: return 0
    seg = (seg - seg.mean()) * np.hanning(len(seg)); X = np.abs(np.fft.rfft(seg, 1 << 17)); fr = np.fft.rfftfreq(1 << 17, 1 / rate)
    m = (fr > guess * 2 ** (-1 / 12)) & (fr < guess * 2 ** (1 / 12))
    return fr[np.argmax(np.where(m, X, 0))] if m.any() else 0


seams = []; tune = []
for s in d['samples']:
    x = pcm[s['start']:s['end']]
    if s['le'] > s['ls'] + 8:
        e = seam(x, s['ls'] - s['start'], s['le'] - s['start'], s['rate']); seams.append(e)
        if e > 8: bad.append(('seam', s['name'], round(e, 1)))
    nm = s['name']
    if not nm.startswith('K') and nm[1:4].isdigit() and int(nm[1:4]) < 112 and nm[0] in '01':
        f = f0_of(x, s['rate'], mtof(s['root']))
        if f:
            c = 1200 * np.log2(f / mtof(s['root'])); tune.append(c)
            if abs(c) > 20: bad.append(('tune', nm, round(c)))
print('loops', len(seams), 'seam dB median', round(float(np.median(seams)), 1), 'worst', round(float(max(seams)), 1))
print('tuned', len(tune), 'median |cents|', round(float(np.median(np.abs(tune))), 1))
for b in sorted(bad, key=lambda b: -abs(b[2]))[:45]: print(b)
print(len(bad), 'flagged')
