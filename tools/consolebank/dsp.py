"""Small DSP kit for the Console Bank generator: everything at SR (32 kHz, the console rate), float64 mono."""
import numpy as np
from scipy.signal import butter, lfilter, sosfilt, resample_poly, fftconvolve

SR = 32000
rng = np.random.default_rng(2026)


def mtof(m):
    return 440.0 * 2 ** ((m - 69) / 12)


def t(n):
    return np.arange(n) / SR


def lp(x, fc, order=2):
    fc = min(fc, SR * 0.45)
    return sosfilt(butter(order, fc / (SR / 2), output='sos'), x)


def hp(x, fc, order=2):
    return sosfilt(butter(order, max(fc, 5) / (SR / 2), 'high', output='sos'), x)


def bp(x, f, q):
    """Constant-peak band-pass (RBJ)."""
    w = 2 * np.pi * min(f, SR * 0.45) / SR
    a = np.sin(w) / (2 * q)
    b0, b2 = a, -a
    a0, a1, a2 = 1 + a, -2 * np.cos(w), 1 - a
    return lfilter([b0 / a0, 0, b2 / a0], [1, a1 / a0, a2 / a0], x)


def peak(x, f, q, db):
    """Peaking EQ (RBJ)."""
    A = 10 ** (db / 40); w = 2 * np.pi * min(f, SR * 0.45) / SR; al = np.sin(w) / (2 * q)
    b = [1 + al * A, -2 * np.cos(w), 1 - al * A]; a = [1 + al / A, -2 * np.cos(w), 1 - al / A]
    return lfilter(np.array(b) / a[0], np.array(a) / a[0], x)


def onepole(x, a):
    """y = (1-a) x + a y[-1] (a in 0..1: higher is darker)."""
    return lfilter([1 - a], [1, -a], x)


def norm(x, peak_=0.977):
    m = np.abs(x).max()
    return x * (peak_ / m) if m > 0 else x


def fade_in(x, s):
    n = min(len(x), max(1, int(s * SR)))
    x = x.copy(); x[:n] *= np.linspace(0, 1, n) ** 2
    return x


def fade_out(x, s):
    n = min(len(x), max(1, int(s * SR)))
    x = x.copy(); x[-n:] *= np.linspace(1, 0, n) ** 2
    return x


def env_adsr(n, a=0.002, d=0.1, s=1.0, curve=5.0):
    tt = t(n)
    e = np.where(tt < a, tt / max(a, 1e-6), s + (1 - s) * np.exp(-curve * (tt - a) / max(d, 1e-6)))
    return e


def exp_decay(n, t60):
    return np.exp(-6.9078 * t(n) / max(t60, 1e-4))


def saw(ph):
    return 2 * (ph % 1.0) - 1


def blsaw(f, n, phase=0.0, harmonics=None):
    """Band-limited saw by additive synthesis (only below the console's Nyquist)."""
    k = int(min(harmonics or 999, (SR * 0.45) // max(f, 1)))
    tt = t(n); x = np.zeros(n)
    for h in range(1, k + 1):
        x += np.sin(2 * np.pi * h * f * tt + h * phase) / h
    return x * 0.6


def blsquare(f, n, phase=0.0, width=0.5, harmonics=None):
    """Band-limited pulse of [width] by additive synthesis."""
    k = int(min(harmonics or 999, (SR * 0.45) // max(f, 1)))
    tt = t(n); x = np.zeros(n)
    for h in range(1, k + 1):
        c = np.sin(np.pi * h * width) / h
        x += c * np.cos(2 * np.pi * h * f * tt + h * phase)
    return x * 0.9


def additive(f, n, amps, vib=None, phases=None):
    """Sum of harmonics h*f with amplitudes [amps] (index 0 = fundamental); vib: (rate, cents) baked vibrato."""
    tt = t(n)
    if vib:
        dev = 2 ** (vib[1] / 1200 * np.sin(2 * np.pi * vib[0] * tt)) - 1
        ph = 2 * np.pi * f * np.cumsum(1 + dev) / SR
    else:
        ph = 2 * np.pi * f * tt
    x = np.zeros(n)
    for h, a in enumerate(amps, 1):
        if a and h * f < SR * 0.45:
            x += a * np.sin(h * ph + (phases[h - 1] if phases else 0))
    return x


def noise(n):
    return rng.uniform(-1, 1, n)


def centroid_rel(x, f0):
    n = min(len(x), 8192)
    X = np.abs(np.fft.rfft(x[:n] * np.hanning(n))) ** 2; fr = np.fft.rfftfreq(n, 1 / SR)
    return float((X * fr).sum() / (X.sum() + 1e-20)) / f0


def match_brightness(x, f0, target_rel, lo=200.0):
    """The console low-pass: the cutoff (bisected) that brings the sound's spectral centroid to [target_rel] x f0.
    Only ever darkens; a sound already darker than the target is returned as it is."""
    if target_rel is None or centroid_rel(x, f0) <= target_rel:
        return x
    a, b = lo, SR * 0.45
    for _ in range(18):
        c = np.sqrt(a * b)
        if centroid_rel(lp(x, c), f0) > target_rel: b = c
        else: a = c
    return lp(x, np.sqrt(a * b))


def find_loop(x, ls_hint, le_hint, f0=None, search=0.02, rate=None):
    """Loop points near the hints whose waveforms match best (period-aligned when f0 is known)."""
    rate = rate or SR
    ls = int(ls_hint * rate) if isinstance(ls_hint, float) else ls_hint
    le = int(le_hint * rate) if isinstance(le_hint, float) else le_hint
    le = min(le, len(x) - 1)
    if f0:
        P = rate / f0
        k = max(1, round((le - ls) / P))
        while k > 1 and ls + int(round(k * P)) + 2 >= len(x): k -= 1
        L = int(round(k * P))
        best, bl = None, L
        for dl in range(-2, 3):
            LL = L + dl
            if ls + LL >= len(x): continue
            w = 256
            a = x[ls:ls + w]; b = x[ls + LL:ls + LL + w]
            if len(b) < w: continue
            e = np.sum((a - b) ** 2)
            if best is None or e < best: best, bl = e, LL
        le = ls + bl
    return ls, min(le, len(x))


def crossfade_loop(x, ls, le, xf=None):
    """Makes the loop [ls, le) seamless: the end of the loop is blended into what comes just before its start, so
    jumping from le back to ls continues the waveform. Returns the sample cut at le (plus nothing after)."""
    L = le - ls
    xf = int(min(xf or L // 2, ls, L // 2))
    y = x[:le].copy()
    if xf > 8:
        w = np.sin(np.linspace(0, np.pi / 2, xf)) ** 2
        y[le - xf:le] = x[le - xf:le] * (1 - w) + x[ls - xf:ls] * w
    return y


def resample_to(x, sr_in, sr_out=SR):
    if sr_in == sr_out: return x
    from math import gcd
    g = gcd(int(sr_in), int(sr_out))
    return resample_poly(x, sr_out // g, int(sr_in) // g)


def conv(x, ir):
    return fftconvolve(x, ir)[:len(x)]
