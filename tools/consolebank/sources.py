"""Recorded sources, all freely licensed, read at the console rate:
- Salamander Grand Piano V3 (Alexander Holm, CC-BY 3.0): the piano programs. Credit is kept in the bank's INFO and docs.
- VCSL, Versilian Community Sample Library (Sam Gossner and contributors, CC0 1.0): mallets, harp, harpsichord, kalimba,
  tenor sax, timpani and the kits' acoustic percussion.
Paths come from the environment: SALAMANDER_DIR (decoded .f32 at 32 kHz, see README) and VCSL_DIR (the repository)."""
import os, re, glob, wave, subprocess, functools
import numpy as np
from dsp import SR, resample_to

SAL = os.environ.get('SALAMANDER_DIR', '/tmp/proto/pno')
VCSL = os.environ.get('VCSL_DIR', '/tmp/vcsl/repo')
NOTE = {'C': 0, 'C#': 1, 'D': 2, 'D#': 3, 'E': 4, 'F': 5, 'F#': 6, 'G': 7, 'G#': 8, 'A': 9, 'A#': 10, 'B': 11}
NRE = re.compile(r'(?<![A-Za-z])([A-G]#?)(-?\d)(?![\d])')


def midi_of(name):
    m = NRE.search(name)
    return 12 * (int(m.group(2)) + 1) + NOTE[m.group(1)] if m else None


@functools.lru_cache(maxsize=None)
def read_wav(path):
    """Mono float at SR (24-bit and 16-bit PCM)."""
    with wave.open(path, 'rb') as w:
        ch, sw, sr, n = w.getnchannels(), w.getsampwidth(), w.getframerate(), w.getnframes()
        raw = w.readframes(n)
    if sw == 2:
        x = np.frombuffer(raw, '<i2').astype(np.float64) / 32768
    elif sw == 3:
        b = np.frombuffer(raw, np.uint8).reshape(-1, 3)
        v = (b[:, 0].astype(np.int32) | (b[:, 1].astype(np.int32) << 8) | (b[:, 2].astype(np.int32) << 16))
        v = np.where(v >= 1 << 23, v - (1 << 24), v)
        x = v.astype(np.float64) / (1 << 23)
    elif sw == 4:
        x = np.frombuffer(raw, '<i4').astype(np.float64) / 2 ** 31
    else:
        raise ValueError(path)
    x = x.reshape(-1, ch).mean(1)
    return resample_to(x, sr)


def trim_start(x, thresh=0.02):
    k = np.argmax(np.abs(x) > thresh * np.abs(x).max())
    return x[max(0, k - int(0.002 * SR)):]


def _unused_detect_f0(x, lo=40, hi=2500):
    """Fundamental by autocorrelation on a stable stretch (used to correct the tuning of recorded notes)."""
    a = int(0.08 * SR); seg = x[a:a + 4096]
    if len(seg) < 2048: seg = x[:4096]
    seg = seg - seg.mean()
    ac = np.correlate(seg, seg, 'full')[len(seg) - 1:]
    l0, l1 = int(SR / hi), min(int(SR / lo), len(ac) - 2)
    k = l0 + np.argmax(ac[l0:l1])
    if 0 < k < len(ac) - 1:
        y0, y1, y2 = ac[k - 1], ac[k], ac[k + 1]
        k = k + 0.5 * (y0 - y2) / (y0 - 2 * y1 + y2 + 1e-12)
    return SR / k


# (pattern, octave offset of the names): VCSL names most instruments with C3 = middle C (+12), the harp with C4.
PITCHED = {
    'vibes': ('Idiophones/Struck Idiophones/Vibraphone/Soft Mallets/*_v2_rr1_*.wav', 12),
    'marimba': ('Idiophones/Struck Idiophones/Marimba/*_med_01.wav', 12),
    'xylo': ('Idiophones/Struck Idiophones/Xylophone/Soft Mallets/*_pp_01_far.wav', 12),
    'glock': ('Idiophones/Struck Idiophones/Glockenspiel/glock_medium_*.wav', 12),
    'chimes': ('Idiophones/Struck Idiophones/Tubular Bells 1/chimes_*_p*_rr*.wav', 12),
    'harp': ('Chordophones/Composite Chordophones/Concert Harp/KSHarp_*_mf*.wav', 0),
    'kalimba': ('Idiophones/Plucked Idiophones/Kalimba, Kenya/*_vl3_rr*.wav', 12),
    'harpsichord': ('Chordophones/Zithers/Harpsichord, Flemish/Sustains/Low/HarpsiRH_Low_Far_*_rr1.wav', 12),
    'sax': ('Aerophones/Reed Aerophones/Tenor Saxophone/Non-Vibrato/*_vl2_rr1.wav', 12),
    'agogo': ('Idiophones/Struck Idiophones/Agogo Bells/Agogo_*_v2_rr1_Mid.wav', None),
    'woodblock': ('Idiophones/Struck Idiophones/Woodblock/wood_click_mp*.wav', None),
    'timpani': ('Membranophones/Struck Membranophones/Timpani 1/Hit/Timpani*_Hit_v3_rr1_Sum.wav', None),
}


def _spectrum(x):
    a = int(0.03 * SR); seg = x[a:a + 16384]
    seg = seg * np.hanning(len(seg)); X = np.abs(np.fft.rfft(seg, 65536)); fr = np.fft.rfftfreq(65536, 1 / SR)
    return fr, X


def _peak_near(fr, X, f, semis=0.6):
    m = (fr > f * 2 ** (-semis / 12)) & (fr < f * 2 ** (semis / 12))
    if not m.any(): return None, 0.0
    i = np.argmax(np.where(m, X, 0)); return fr[i], X[i]


@functools.lru_cache(maxsize=None)
def catalog(src):
    """(root midi, tuning correction in cents, path) of the recorded notes of [src]: the root from the file name, the
    correction measured on the fundamental (or the 2nd harmonic when the fundamental is weak)."""
    pat, off = PITCHED[src]
    out = []
    for path in sorted(glob.glob(os.path.join(VCSL, pat))):
        x = trim_start(read_wav(path)); fr, X = _spectrum(x)
        if off is None:  # unpitched names (agogo, woodblock, timpani): the strongest partial is the root
            pk = fr[np.argmax(X * (fr > 60))]
            mm = 69 + 12 * np.log2(pk / 440); m = int(round(mm)); cents = (mm - m) * 100
        else:
            m = midi_of(os.path.basename(path)) + off; f = 440 * 2 ** ((m - 69) / 12)
            pf, e = _peak_near(fr, X, f)
            if e < X.max() * 0.01:
                pf2, e2 = _peak_near(fr, X, 2 * f)
                pf = pf2 / 2 if pf2 and e2 > e else pf
            cents = 1200 * np.log2(pf / f) if pf else 0.0
        if abs(cents) > 40: cents = 0.0
        if all(o[0] != m for o in out): out.append((m, float(cents), path))
    return out


def vcsl_note(src, root, seconds):
    """The recorded note nearest [root], shifted to [root] exactly (tuned by its measurement), [seconds] long."""
    cat = catalog(src)
    if not cat: raise FileNotFoundError(src)
    m, cents, path = min(cat, key=lambda c: abs(c[0] - root))
    x = trim_start(read_wav(path))
    ratio = 2 ** ((root - m) / 12 - cents / 1200)
    idx = np.arange(0, len(x) - 1, ratio)
    y = np.interp(idx, np.arange(len(x)), x)[:int(seconds * SR)]
    return y


def vcsl_file(pattern, seconds=None, index=0):
    files = sorted(glob.glob(os.path.join(VCSL, pattern)))
    if not files: raise FileNotFoundError(pattern)
    x = trim_start(read_wav(files[min(index, len(files) - 1)]))
    return x[:int(seconds * SR)] if seconds else x


SAL_NAMES = {0: 'C', 3: 'D#', 6: 'F#', 9: 'A'}


def piano_note(root, seconds, layer=10):
    """Salamander's sample nearest [root] (sampled in minor thirds), shifted to [root]."""
    best = None
    for p in glob.glob(os.path.join(SAL, f'*v{layer}.f32')):
        b = os.path.basename(p)[:-4]; nm = b.split('v')[0]
        pc = nm.rstrip('0123456789'); octv = int(nm[len(pc):])
        m = 12 * (octv + 1) + {v: k for k, v in SAL_NAMES.items()}[pc]
        if best is None or abs(m - root) < abs(best[0] - root): best = (m, p)
    m, p = best
    x = trim_start(np.fromfile(p, '<f4').astype(np.float64), 0.01)
    ratio = 2 ** ((root - m) / 12)
    y = np.interp(np.arange(0, len(x) - 1, ratio), np.arange(len(x)), x)
    return y[:int(seconds * SR)]
