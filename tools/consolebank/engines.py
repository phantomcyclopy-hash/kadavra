"""Synthesis engines of the Console Bank. Each renders one note (frequency f, n samples, velocity v in 0..1) as raw
sound; the program table (programs.py) picks an engine and its settings, the builder adds the console signature."""
import numpy as np
from scipy.signal import lfilter, sosfilt, butter
from dsp import SR, t, lp, hp, bp, peak, onepole, noise, blsaw, blsquare, additive, exp_decay, conv, rng


# ------------------------------------------------------------------ FM (DX-style pairs)
def fm(f, n, v, p):
    """Pairs of operators: each a carrier (ratio cr) phase-modulated by a modulator (ratio mr) whose index falls from
    i0 (plus vel*iv) to i1 with time constant itau. Optional per-pair t60 (decay baked) and detune."""
    tt = t(n); out = np.zeros(n)
    for q in p['pairs']:
        det = 2 ** (q.get('det', 0) / 1200)
        idx = (q.get('i0', 1) + v * q.get('iv', 0)) * np.exp(-tt / q.get('itau', 0.3)) + q.get('i1', 0)
        fb = q.get('fb', 0)
        mod = np.sin(2 * np.pi * f * q.get('mr', 1) * det * tt)
        if fb:  # cheap self-feedback: add harmonics of the modulator
            mod = np.sin(2 * np.pi * f * q.get('mr', 1) * det * tt + fb * mod)
        x = np.sin(2 * np.pi * f * q.get('cr', 1) * det * tt + idx * mod)
        a = q.get('amp', 1.0)
        if q.get('t60'): a = a * exp_decay(n, q['t60'])
        out += x * a
    return out


# ------------------------------------------------------------------ plucked strings (extended Karplus-Strong)
_bt = t(int(0.25 * SR))
def _body(modes, gain):
    ir = sum(a * np.exp(-_bt / d) * np.sin(2 * np.pi * fr * _bt) for fr, d, a in modes)
    return ir / np.abs(ir).sum() * gain

BODIES = {
    'guitar': _body(((98, .06, 1.0), (204, .04, .7), (282, .03, .5), (410, .02, .35), (560, .015, .2)), 6),
    'bass': _body(((55, .08, 1.0), (110, .05, .6), (180, .03, .3)), 5),
    'upright': _body(((60, .09, 1.0), (120, .06, .7), (240, .03, .4), (380, .02, .2)), 6),
    'banjo': _body(((280, .03, 1.0), (520, .02, .8), (900, .012, .5)), 5),
    'harp': _body(((120, .05, .6), (260, .03, .5), (500, .02, .3)), 3),
    'sitar': _body(((160, .05, .8), (330, .04, .6), (700, .02, .4)), 4),
    'violin': _body(((280, .03, 1.0), (450, .02, .8), (900, .012, .5), (2500, .006, .3)), 4),
}


def _string(f, n, S, t60, beta, bright, exc_kind='tri', noise_amt=0.12):
    P = SR / f - S; N = int(P - 0.5); d = P - N
    if N < 4: N, d = 4, 0.5
    a = (1 - d) / (1 + d)
    g = 10 ** (-3 / (t60 * f))
    den = np.zeros(N + 3); den[0] = 1; den[1] = a
    den[N] -= g * (1 - S) * a; den[N + 1] -= g * ((1 - S) + S * a); den[N + 2] -= g * S
    pos = np.arange(N) / N
    if exc_kind == 'tri':
        exc = np.where(pos < beta, pos / beta, (1 - pos) / (1 - beta))
    else:  # 'hammer': a narrow bump (struck string)
        exc = np.exp(-((pos - beta) / 0.03) ** 2)
    exc = exc - exc.mean() + noise_amt * rng.uniform(-1, 1, N)
    exc = lfilter([bright], [1, -(1 - bright)], exc)
    x = np.zeros(n); x[:N] = exc
    return lfilter([1, a], den, x)


def ks(f, n, v, p):
    m = 12 * np.log2(f / 440) + 69
    S = float(np.clip(p.get('S', 0.22) - (m - 40) * p.get('S_slope', 0.0045), 0.03, 0.5))
    t60 = float(np.clip(p.get('t60', 6.0) - (m - 40) * p.get('t60_slope', 0.09), p.get('t60_min', 0.15), 30))
    bright = float(np.clip(p.get('bright', 0.35) + p.get('bright_v', 0.35) * v, 0.05, 1))
    y = _string(f, n, S, t60, p.get('beta', 0.18), bright, p.get('exc', 'tri'), p.get('noise', 0.12))
    if p.get('double'):  # a second course, detuned (12-string, santur, mandolin-ish)
        y = y + _string(f * 2 ** (p['double'] / 1200), n, S, t60, p.get('beta', 0.18) * 1.1, bright, p.get('exc', 'tri'), p.get('noise', 0.12))
    if p.get('octave'):
        y = y + p['octave'] * _string(f * 2, n, S, t60 * 0.8, p.get('beta', 0.18), bright, p.get('exc', 'tri'))
    if p.get('buzz'):  # bridge buzz (sitar/shamisen): asymmetric soft clip of the string's slope
        k = p['buzz']; y = y + k * np.tanh(6 * np.diff(y, prepend=0) / (np.abs(y).max() + 1e-9))
    if p.get('pickup'):  # magnetic pickup: comb at the pickup position
        k = max(1, int(SR / f * p['pickup'])); y = y - np.r_[np.zeros(k), y[:-k]]
    if p.get('drive'):
        y = np.tanh(p['drive'] * y / (np.abs(y).max() + 1e-9))
    if p.get('body'):
        y = y + p.get('body_mix', 0.55) * conv(y, BODIES[p['body']])
    if p.get('thump'):  # finger/slap transient
        th = noise(int(0.012 * SR)) * np.exp(-np.arange(int(0.012 * SR)) / (0.002 * SR))
        y[:len(th)] += p['thump'] * lp(th, 1500 + 2500 * v) * np.abs(y).max() * 3
    return y


# ------------------------------------------------------------------ subtractive (oscillators, filter, vibrato)
def _osc(kind, f, n, width=0.5, phase=0.0, harm=None):
    if kind == 'saw': return blsaw(f, n, phase, harm)
    if kind == 'sq': return blsquare(f, n, phase, width, harm)
    if kind == 'tri':
        return additive(f, n, [((-1) ** (h // 2)) / h ** 2 if h % 2 else 0 for h in range(1, int(SR * 0.45 // f) + 1)] or [1]) * 0.8
    return np.sin(2 * np.pi * f * t(n) + phase)


def _vibrato_phase(f, n, vib):
    """Instantaneous phase (cycles) with vibrato (rate Hz, cents, delay s)."""
    tt = t(n)
    if not vib: return f * tt
    rate, cents, delay = vib
    depth = np.clip((tt - delay) / 0.25, 0, 1) * cents
    return f * np.cumsum(2 ** (depth / 1200 * np.sin(2 * np.pi * rate * tt))) / SR


def _wave_from_phase(kind, ph, f, width=0.5):
    """Band-limited waveforms from a phase track (cycles), by summing harmonics."""
    k = int((SR * 0.45) // max(f * 1.03, 1))
    x = np.zeros(len(ph)); w = 2 * np.pi * ph
    if kind == 'sine': return np.sin(w)
    for h in range(1, k + 1):
        if kind == 'saw': x += np.sin(h * w) / h
        elif kind == 'sq': x += np.sin(np.pi * h * width) / h * np.cos(h * w)
        elif kind == 'tri' and h % 2: x += ((-1) ** (h // 2)) / h ** 2 * np.sin(h * w)
    return x * (0.6 if kind == 'saw' else 0.9)


def _tv_lowpass(x, fc_track, q=0.707, block=64):
    """Time-varying 2-pole low-pass: coefficients updated every [block] samples, state carried over."""
    y = np.zeros_like(x); zi = np.zeros((1, 2))
    for i in range(0, len(x), block):
        fc = float(np.clip(fc_track[min(i, len(fc_track) - 1)], 30, SR * 0.45))
        w = 2 * np.pi * fc / SR; al = np.sin(w) / (2 * q); c = np.cos(w)
        b = np.array([(1 - c) / 2, 1 - c, (1 - c) / 2]) / (1 + al); a = np.array([1, -2 * c / (1 + al), (1 - al) / (1 + al)])
        sos = np.r_[b, a][None, :]
        y[i:i + block], zi = sosfilt(sos, x[i:i + block], zi=zi)
    return y


def sub(f, n, v, p):
    tt = t(n); x = np.zeros(n)
    for o in p['osc']:
        voices = o.get('voices', 1); spread = o.get('spread', 0)
        for k in range(voices):
            c = (k - (voices - 1) / 2) / max(1, (voices - 1) / 2) * spread if voices > 1 else 0
            ff = f * 2 ** (o.get('oct', 0) + (o.get('det', 0) + c) / 1200)
            ph = _vibrato_phase(ff, n, p.get('vib')) + rng.uniform(0, 1)
            x += o.get('amp', 1) / np.sqrt(voices) * _wave_from_phase(o.get('wave', 'saw'), ph, ff, o.get('width', 0.5))
    if p.get('breath'):  # breath: band-passed noise around a multiple of f
        b = bp(noise(n), f * p.get('breath_at', 2.0), 2.0) * p['breath']
        x += b * (1 + 2 * np.exp(-tt / 0.06))
    if p.get('fc') is not None:
        base = p['fc'] * (f if p.get('fc_rel', True) else 1)
        env = 1 + (p.get('fc_env', 0) * (0.5 + 0.5 * v)) * np.exp(-tt / p.get('fc_tau', 0.2))
        x = _tv_lowpass(x, base * env, p.get('q', 0.8))
    for fr, q, db in p.get('formants', []):
        x = peak(x, fr, q, db)
    if p.get('drive'):
        x = np.tanh(p['drive'] * x / (np.abs(x).max() + 1e-9))
    if p.get('trem'):  # amplitude tremolo (rate, depth): baked, the loop keeps whole cycles
        x *= 1 - p['trem'][1] * (0.5 + 0.5 * np.sin(2 * np.pi * p['trem'][0] * tt))
    if p.get('chiff'):
        ch = noise(int(0.05 * SR)) * np.exp(-np.arange(int(0.05 * SR)) / (0.01 * SR))
        x[:len(ch)] += p['chiff'] * bp(ch, min(f * 4, 9000), 1.5) * np.abs(x).max() * 4
    if p.get('decay_t60'):
        x *= p.get('sus', 0.0) + (1 - p.get('sus', 0.0)) * exp_decay(n, p['decay_t60'])
    return x


# ------------------------------------------------------------------ additive organ (drawbars)
DRAWBAR = (0.5, 1.5, 1, 2, 3, 4, 5, 6, 8)  # 16' 5 1/3' 8' 4' 2 2/3' 2' 1 3/5' 1 1/3' 1'


def organ(f, n, v, p):
    tt = t(n); x = np.zeros(n)
    for ratio, level in zip(DRAWBAR, p['bars']):
        if level and f * ratio < SR * 0.45:
            x += (level / 8) * np.sin(2 * np.pi * f * ratio * tt + rng.uniform(0, 6.28))
    if p.get('perc'):  # percussion on the 2nd or 3rd harmonic, decaying
        x += p['perc'][1] * np.sin(2 * np.pi * f * p['perc'][0] * tt) * np.exp(-tt / 0.2)
    if p.get('click'):
        ck = noise(int(0.004 * SR)); x[:len(ck)] += p['click'] * lp(ck, 3000)
    if p.get('drive'):
        x = np.tanh(p['drive'] * x / (np.abs(x).max() + 1e-9))
    if p.get('chorus'):  # a second, slightly detuned rank (church organ celeste, rock leslie hint)
        x += p['chorus'] * additive(f * 2 ** (4 / 1200), n, [1, .5, .3])
    return x


# ------------------------------------------------------------------ voices (formants)
VOWELS = {
    'a': ((800, 6, 12), (1150, 8, 9), (2900, 10, 4), (3900, 12, 2)),
    'o': ((450, 6, 12), (800, 8, 8), (2830, 10, 2)),
    'u': ((325, 6, 12), (700, 8, 5), (2530, 10, 0)),
    'e': ((400, 6, 10), (1600, 8, 8), (2700, 10, 5)),
    'i': ((270, 6, 10), (2300, 8, 8), (3000, 10, 5)),
}


def voice(f, n, v, p):
    tt = t(n); x = np.zeros(n); voices = p.get('voices', 1)
    for k in range(voices):
        c = (k - (voices - 1) / 2) * p.get('spread', 0) / max(1, (voices - 1) / 2) if voices > 1 else 0
        ff = f * 2 ** (c / 1200)
        vib = p.get('vib', (5.2, 18, 0.15))
        vib = (vib[0] * (1 + 0.07 * (k - voices / 2)), vib[1], vib[2])
        ph = _vibrato_phase(ff, n, vib) + rng.uniform(0, 1)
        g = _wave_from_phase('saw', ph, ff)
        x += onepole(g, p.get('tilt', 0.5)) / np.sqrt(voices)
    y = np.zeros(n)
    for fr, q, db in VOWELS[p.get('vowel', 'a')]:
        y += bp(x, fr * p.get('shift', 1.0), q) * 10 ** (db / 20)
    y += 0.08 * x
    if p.get('breath'):
        y += p['breath'] * bp(noise(n), 2500, 0.8) * np.abs(y).max()
    return y


# ------------------------------------------------------------------ modal (bars, bells, membranes)
def modal(f, n, v, p):
    """Partials (ratio, amp, t60) excited by a short strike; [hard] brightens the strike with velocity."""
    tt = t(n); x = np.zeros(n)
    hard = p.get('hard', 0.5) + 0.5 * v
    for r, a, t60 in p['modes']:
        fr = f * r
        if fr >= SR * 0.45: continue
        aa = a * (hard ** (np.log2(max(r, 1)) * p.get('tilt', 1.0)))
        x += aa * np.sin(2 * np.pi * fr * tt + rng.uniform(0, 6.28) * p.get('rand_phase', 0)) * exp_decay(n, t60 * p.get('t60_scale', 1.0))
    if p.get('strike'):
        s = noise(int(0.01 * SR)) * np.exp(-np.arange(int(0.01 * SR)) / (0.0015 * SR))
        x[:len(s)] += p['strike'] * lp(s, 2000 + 6000 * hard) * np.abs(x).max()
    if p.get('attack'):
        x *= np.minimum(1, tt / p['attack'])
    if p.get('glide'):  # pitch drop (water drops, toms): re-render with a falling frequency
        g0, gtau = p['glide']
        ph = np.cumsum(f * (1 + g0 * np.exp(-tt / gtau))) / SR
        x = np.sin(2 * np.pi * ph) * exp_decay(n, p['modes'][0][2])
    return x
