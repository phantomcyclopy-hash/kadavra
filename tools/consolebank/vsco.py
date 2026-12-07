"""Console Bank 2 (0.82.0): recorded orchestral sources from VSCO 2 Community Edition (Versilian Studios Chamber
Orchestra 2, CE — CC0 1.0, https://github.com/sgossner/VSCO-2-CE), read at the console rate.

Each source is a folder of the repository (or several, for an ensemble across the keyboard). The file names give the note
and a dynamic (v1, v2…, or p / f); the names' octave convention varies between instruments, so each folder's octave is
measured on its recordings (the fundamental found at the named pitch class, one octave or another). A source's dynamics
are its velocity layers: the softest and the loudest recorded (two layers), or more when asked.

Path: VSCO_DIR (the repository, sparse-checked-out folders are enough)."""
import os, re, glob, functools
import numpy as np
from dsp import SR
from sources import read_wav, trim_start, NRE, NOTE

VSCO = os.environ.get('VSCO_DIR', '/tmp/vsco')

# name: list of (folder, lowest key it covers, highest key it covers) — an ensemble is several folders across the keys
SOURCES = {
    'violin': [('Strings/Solo Violin/Arco Vib', 0, 127)],
    'viola': [('Strings/Viola Section/susvib', 0, 127)],
    'cello': [('Strings/Cello Section/susvib', 0, 127)],
    'contrabass': [('Strings/Solo Contrabass/SusVib', 0, 127)],
    'strings': [('Strings/Solo Contrabass/SusVib', 0, 39), ('Strings/Cello Section/susvib', 40, 54),
                ('Strings/Viola Section/susvib', 55, 62), ('Strings/Violin Section/susVib', 63, 127)],
    'tremolo': [('Strings/Solo Contrabass/Trem', 0, 39), ('Strings/Cello Section/trem', 40, 54),
                ('Strings/Viola Section/trem', 55, 62), ('Strings/Violin Section/Trem', 63, 127)],
    'pizzicato': [('Strings/Solo Contrabass/Pizz', 0, 39), ('Strings/Cello Section/pizzT', 40, 54),
                  ('Strings/Viola Section/pizz', 55, 62), ('Strings/Violin Section/Pizz', 63, 127)],
    'spiccato': [('Strings/Violin Section/Spic', 0, 127)],
    'upright': [('Keys/Upright Piano', 0, 127)],
    'trumpet': [('Brass/Trumpet/sus', 0, 127)],
    'muted_trumpet': [('Brass/Trumpet/straightM-sus', 0, 127)],
    'trombone': [('Brass/Tenor Trombone/sus', 0, 127)],
    'tuba': [('Brass/Tuba/sus', 0, 127)],
    'horn': [('Brass/F Horn/sus', 0, 127)],
    'brass': [('Brass/Tuba/sus', 0, 39), ('Brass/Tenor Trombone/sus', 40, 57), ('Brass/F Horn/sus', 58, 66), ('Brass/Trumpet/sus', 67, 127)],
    'flute': [('Woodwinds/Flute/susvib', 0, 127)],
    'piccolo': [('Woodwinds/Piccolo/Sus', 0, 127)],
    'oboe': [('Woodwinds/Oboe/Vib', 0, 127)],
    'clarinet': [('Woodwinds/Clarinet/susLong', 0, 127)],
    'bassoon': [('Woodwinds/Bassoon/vib', 0, 127)],
}

DYN_WORDS = {'pp': 1, 'p': 2, 'mp': 3, 'mf': 4, 'f': 5, 'ff': 6}
VRE = re.compile(r'_v(\d)(?:_|\.|$)')
DRE = re.compile(r'_(pp|p|mp|mf|f|ff)(?:_|\.|$)')
RRE = re.compile(r'(?:_rr|_RR|_)(\d)(?:_[A-Za-z]+)?\.wav$')


def dynamic_of(name):
    m = VRE.search(name)
    if m: return int(m.group(1))
    m = DRE.search(name)
    return DYN_WORDS[m.group(1)] if m else 1


def _pc_midi(name):
    """The named note as (pitch class, midi by the scientific convention C4 = 60)."""
    m = NRE.search(name)
    if not m: return None
    return NOTE[m.group(1)], 12 * (int(m.group(2)) + 1) + NOTE[m.group(1)]


def _spectrum(x):
    a = int(0.06 * SR); seg = x[a:a + 16384]
    if len(seg) < 4096: seg = x[:16384]
    seg = (seg - seg.mean()) * np.hanning(len(seg)); X = np.abs(np.fft.rfft(seg, 65536)); fr = np.fft.rfftfreq(65536, 1 / SR)
    return fr, X


def _peak(fr, X, f, semis=0.5):
    m = (fr > f * 2 ** (-semis / 12)) & (fr < f * 2 ** (semis / 12))
    if not m.any(): return None, 0.0
    i = np.argmax(np.where(m, X, 0)); return fr[i], X[i]


def _f0(x):
    """The fundamental (Hz) by autocorrelation over a steady stretch (from 0.1 s), between 25 Hz and 2.5 kHz."""
    a = int(0.1 * SR); seg = x[a:a + 8192]
    if len(seg) < 4096: seg = x[:8192]
    seg = seg - seg.mean()
    ac = np.correlate(seg, seg, 'full')[len(seg) - 1:]
    l0, l1 = int(SR / 2500), min(int(SR / 25), len(ac) - 2)
    if l1 <= l0 + 2: return None
    # the first lag whose correlation is close to the best: the true period, not a multiple of it
    best = ac[l0:l1].max()
    if best <= 0: return None
    for k in range(l0 + 1, l1 - 1):
        if ac[k] >= 0.9 * best and ac[k] >= ac[k - 1] and ac[k] >= ac[k + 1]:
            y0, y1, y2 = ac[k - 1], ac[k], ac[k + 1]
            k = k + 0.5 * (y0 - y2) / (y0 - 2 * y1 + y2 + 1e-12)
            return SR / k
    return None


def _octave_shift(x, midi):
    """How many octaves (−1, 0, +1) the recorded note is from the named one, by its measured fundamental."""
    f = _f0(x)
    if not f: return None
    k = round((69 + 12 * np.log2(f / 440) - midi) / 12)
    return k if -1 <= k <= 1 else None


def _cents(x, midi):
    """How far (cents) the recording sits from [midi]: the strongest three of its first six partials, each found
    within ±60 cents of where it belongs and placed between FFT bins, agree on it (their median) — a lone partial,
    a weak fundamental or a low note's coarse bins cannot pull it off."""
    a = int(0.08 * SR); seg = x[a:a + 32768]
    if len(seg) < 8192: seg = x[:32768]
    seg = (seg - seg.mean()) * np.hanning(len(seg)); N = 1 << 19
    X = np.abs(np.fft.rfft(seg, N)); hz = SR / N; f = 440 * 2 ** ((midi - 69) / 12)
    got = []
    for k in range(1, 7):
        t = f * k
        if t > SR * 0.45: break
        lo, hi = int(t * 2 ** (-0.6 / 12) / hz), int(t * 2 ** (0.6 / 12) / hz) + 1
        i = lo + int(np.argmax(X[lo:hi]))
        if 0 < i < len(X) - 1:
            y0, y1, y2 = np.log(X[i - 1] + 1e-12), np.log(X[i] + 1e-12), np.log(X[i + 1] + 1e-12)
            i = i + 0.5 * (y0 - y2) / (y0 - 2 * y1 + y2 - 1e-12)
        got.append((X[int(round(i))], 1200 * np.log2(i * hz / t)))
    if not got: return 0.0
    got.sort(key=lambda g: -g[0]); c = float(np.median([g[1] for g in got[:3]]))
    return c if abs(c) <= 60 else 0.0


@functools.lru_cache(maxsize=None)
def _folder(folder):
    """{dynamic: [(midi, cents, path)]} of a folder, the first round-robin of each note, its octave measured."""
    files = sorted(glob.glob(os.path.join(VSCO, folder, '*.wav')))
    if not files: raise FileNotFoundError(os.path.join(VSCO, folder))
    named = []; d_keyed = {}   # files whose note comes from a mapping chart, not a name: never relabelled
    for p in files:
        b = os.path.basename(p)
        up = re.match(r'Player_dyn(\d)_rr(\d)_(\d+)\.wav$', b)
        if up:   # the upright piano: numbered samples, one every two keys from A0 (its MappingChart.txt)
            named.append((21 + 2 * int(up.group(3)), int(up.group(1)), int(up.group(2)), p)); d_keyed[p] = True; continue
        pm = _pc_midi(b)
        if pm is None: continue
        rr = RRE.search(b); rr = int(rr.group(1)) if rr else 1
        named.append((pm[1], dynamic_of(b), rr, p))
    # the folder's octave: the commonest shift over its notes (the measured fundamental against the name)
    shifts = [k for k in (_octave_shift(trim_start(read_wav(p)), m) for m, _, rr, p in named if rr == 1) if k is not None]
    shift = (max(set(shifts), key=shifts.count) if shifts else 0) * 12
    out = {}
    for m, d, rr, p in sorted(named, key=lambda n: n[2]):
        m2 = m + shift
        lst = out.setdefault(d, [])
        if any(o[0] == m2 for o in lst): continue
        x = trim_start(read_wav(p)); c = _cents(x, m2)
        if (abs(c) > 12 or c == 0.0) and not d_keyed.get(p):
            # a file named a semitone off (the clarinet's "F#5" plays F5): the neighbour it fits clearly better, if free
            for m3 in (m2 - 1, m2 + 1):
                c3 = _cents(x, m3)
                if c3 != 0.0 and abs(c3) < 12 and abs(c3) < abs(c) - 10 and not any(o[0] == m3 for o in lst):
                    m2, c = m3, c3; break
        if any(o[0] == m2 for o in lst): continue
        lst.append((m2, c, p))
    return {d: sorted(v) for d, v in out.items()}


def layers(src, n=2):
    """How many velocity layers a source gives (up to [n]): as many as the folder with the fewest dynamics has."""
    return max(1, min([n] + [len(_folder(f)) for f, _, _ in SOURCES[src]]))


def note(src, root, seconds, layer=0, n=2):
    """The recorded note of [src] nearest [root] (from the folder covering [root]) in velocity layer [layer] of [n] —
    0 its softest dynamic, n−1 its loudest, spread between — shifted to [root] exactly, [seconds] long."""
    folders = SOURCES[src]
    folder = next((f for f, lo, hi in folders if lo <= root <= hi), folders[-1][0])
    by = _folder(folder)
    ds = sorted(by)
    d = ds[round(layer * (len(ds) - 1) / max(1, n - 1))] if n > 1 else ds[-1]
    m, cents, path = min(by[d], key=lambda c: abs(c[0] - root))
    x = trim_start(read_wav(path), 0.01)
    ratio = 2 ** ((root - m) / 12 - cents / 1200)
    y = np.interp(np.arange(0, len(x) - 1, ratio), np.arange(len(x)), x)
    return y[:int(seconds * SR)]


def roots(src):
    """Every recorded note of a source (all its folders, in their key ranges): the roots worth sampling."""
    rs = set()
    for folder, lo, hi in SOURCES[src]:
        by = _folder(folder)
        for d in by:
            rs |= {m for m, _, _ in by[d] if lo <= m <= hi}
    return sorted(rs)
