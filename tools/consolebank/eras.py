"""Console Bank 3 (0.96.0): six new families of the bank's own sounds, all synthesized here (CC0) — Experimental (bank
2), Breakcore (3), Hyperpop (4), Dreamcore (5), Console era (6: pulse and 4-bit waves, a 32 kHz sound chip's dull
interpolation, cheap FM) and Nostalgia (7: tape, toys, old phones and radios) — and four kits (128:3 Breakcore,
128:4 Hyperpop, 128:5 Chip, 128:6 Lo-fi). Programs use the engines of engines.py and the ones below."""
import numpy as np
from scipy.signal import resample_poly
from dsp import SR, t, lp, hp, bp, noise, exp_decay, norm, rng, fade_out
import engines as E
import drums as D
from programs import P, strings_osc

# ------------------------------------------------------------------ engines


def chip(f, n, v, p):
    """A sound chip's voice, drawn 4x over and brought down (the steps stay, the worst aliasing goes): 'pulse' of
    [width], 'wave' a 32-step 4-bit table, 'tri' the stepped triangle, 'lfsr' a short-loop noise pitched at f."""
    os_ = 4; m = n * os_; tt = np.arange(m) / (SR * os_)
    vib = p.get('vib')
    if vib:
        rate, cents, delay = vib
        depth = np.clip((tt - delay) / 0.2, 0, 1) * cents
        ph = np.cumsum(f * 2 ** (depth / 1200 * np.sin(2 * np.pi * rate * tt))) / (SR * os_)
    else:
        ph = f * tt
    kind = p.get('kind', 'pulse')
    if kind == 'pulse':
        x = np.where((ph % 1.0) < p.get('width', 0.5), 1.0, -1.0)
    elif kind in ('wave', 'tri'):
        tab = np.array(p['table'] if kind == 'wave' else list(range(16)) + list(range(15, -1, -1)), float)
        x = (tab[(np.floor((ph % 1.0) * 32)).astype(int) % 32] - 7.5) / 7.5
    else:  # lfsr: 7-bit short loop (period 127), one step per 1/127 of a cycle
        reg = 0x7F; seq = []
        for _ in range(127):
            b = (reg ^ (reg >> 1)) & 1; reg = (reg >> 1) | (b << 6); seq.append(1.0 if reg & 1 else -1.0)
        seq = np.array(seq)
        x = seq[(np.floor((ph % 1.0) * 127)).astype(int) % 127]
    x = x - x.mean()
    return resample_poly(x, 1, os_)


def _warp(x, rate, cents, flutter=0.0):
    """Tape wow (and flutter): x read at a speed moving by [cents] at [rate] Hz."""
    tt = np.arange(len(x)) / SR
    sp = 2 ** ((cents * np.sin(2 * np.pi * rate * tt) + flutter * np.sin(2 * np.pi * 6.0 * tt)) / 1200)
    pos = np.cumsum(sp) - sp[0]
    pos = np.clip(pos, 0, len(x) - 1)
    return np.interp(pos, np.arange(len(x)), x)


def post(f, n, v, p):
    """Another engine ([inner], settings [ip]) through a chain: tape wow ([vib]: rate, cents), a sound chip's sample
    rate and bits ([hz], [bits]), its dull interpolation ([dull]), drive, band limits ([lo], [hi] Hz), hiss."""
    x = getattr(E, p['inner'])(f, n, v, p['ip'])
    if p.get('vib'): x = _warp(x, p['vib'][0], p['vib'][1], p.get('flutter', 0.0))
    if p.get('drive'): x = np.tanh(p['drive'] * x / (np.abs(x).max() + 1e-9))
    if p.get('hz'):
        x = lp(x, p['hz'] * 0.48, 4) if p.get('dull') else x
        step = SR / p['hz']; idx = (np.floor(np.arange(len(x)) / step) * step).astype(int)
        x = x[np.clip(idx, 0, len(x) - 1)]
    if p.get('bits'):
        q = 2 ** (p['bits'] - 1); m = np.abs(x).max() + 1e-9
        x = np.round(x / m * 0.95 * q) / q
    if p.get('hi'): x = lp(x, p['hi'])
    if p.get('lo'): x = hp(x, p['lo'])
    if p.get('hiss'): x = x + p['hiss'] * (np.abs(x).max() + 1e-9) * lp(noise(len(x)), 6000)
    return x


def partials(f, n, v, p):
    """Held sines at [ratios] (ratio, amp, slow beat Hz): glassy, inharmonic drones."""
    tt = t(n); x = np.zeros(n)
    for r, a, beat in p['ratios']:
        fr = f * r
        if fr >= SR * 0.45: continue
        x += a * np.sin(2 * np.pi * fr * tt + rng.uniform(0, 6.28)) * (1 - beat[1] * (0.5 + 0.5 * np.sin(2 * np.pi * beat[0] * tt))) if isinstance(beat, tuple) else a * np.sin(2 * np.pi * fr * tt + rng.uniform(0, 6.28))
    return x


def fog(f, n, v, p):
    """Noise through narrow band-passes at the harmonics (or [ratios]) of f: breath, haze, bowed metal."""
    x = noise(n); y = np.zeros(n)
    rs = p.get('ratios') or [h for h in range(1, p.get('harm', 8) + 1)]
    for k, r in enumerate(rs):
        fr = f * r
        if fr >= SR * 0.42: continue
        y += bp(x, fr, p.get('q', 40)) * (p.get('tilt', 0.8) ** k)
    if p.get('tone'): y = y + p['tone'] * np.abs(y).max() * np.sin(2 * np.pi * f * t(n))
    return y


def ring(f, n, v, p):
    """Ring modulation: a sine at f times one at f × [ratio], decaying (struck metal, broken bells)."""
    tt = t(n)
    x = np.sin(2 * np.pi * f * tt) * np.sin(2 * np.pi * f * p.get('ratio', 2.41) * tt)
    x += p.get('dry', 0.3) * np.sin(2 * np.pi * f * tt)
    return x * exp_decay(n, p.get('t60', 2.0))


def chord(f, n, v, p):
    """Another engine played as a chord ([steps] in semitones): rave stabs."""
    return sum(getattr(E, p['inner'])(f * 2 ** (s / 12), n, v, p['ip']) for s in p['steps'])


def grains(f, n, v, p):
    """A haze of short sine grains on the harmonics of f, scattered in time (a granular shimmer, baked)."""
    x = np.zeros(n); g = int(p.get('ms', 60) * SR / 1000); w = np.hanning(g)
    k = int(p.get('density', 120) * n / SR)
    for _ in range(k):
        h = p['harms'][rng.integers(len(p['harms']))]
        fr = f * h * 2 ** (rng.uniform(-1, 1) * p.get('spread', 8) / 1200)
        if fr >= SR * 0.45: continue
        at = rng.integers(0, max(1, n - g))
        x[at:at + g] += w * np.sin(2 * np.pi * fr * np.arange(g) / SR + rng.uniform(0, 6.28)) / h ** 0.5
    return x


for _name, _fn in (('chip', chip), ('post', post), ('partials', partials), ('fog', fog), ('ring', ring), ('chord', chord), ('grains', grains)):
    setattr(E, _name, _fn)

# ------------------------------------------------------------------ programs
SQ = lambda w: dict(kind='pulse', width=w)
WAVE_SOFT = [8, 10, 12, 13, 14, 15, 15, 15, 14, 13, 12, 10, 9, 8, 7, 6, 7, 6, 5, 3, 2, 1, 0, 0, 0, 1, 2, 3, 4, 5, 6, 7]
WAVE_ORGAN = [15, 15, 14, 12, 8, 4, 2, 1, 2, 4, 8, 12, 14, 15, 15, 12, 8, 3, 0, 0, 3, 8, 12, 15, 15, 14, 12, 8, 4, 2, 1, 4]
EP = dict(pairs=[dict(cr=1, mr=1, i0=0.4, iv=2.0, itau=0.35, i1=0.25, amp=0.75, det=1.5), dict(cr=1, mr=14, i0=0.8, iv=2.5, itau=0.045, amp=0.35, det=-1.5, t60=0.9)])
STR = dict(osc=strings_osc(), fc=4.5, q=0.7, vib=(5.0, 10, 0.3))

ERAS = {
    2: ('Experimental', {
        0: ('Glass Drone', P('partials', dict(ratios=[(1, 1, (0.3, 0.3)), (2.76, 0.5, (0.47, 0.5)), (5.4, 0.25, (0.71, 0.6)), (8.93, 0.12, (1.1, 0.6))], chorus=True), roots=(36, 96, 18), L=1.2, ls=0.15, attack=0.4, release=2.0)),
        1: ('Spectral Fog', P('fog', dict(harm=10, q=60, tilt=0.82, chorus=True), roots=(36, 96, 18), L=1.0, ls=0.1, attack=0.25, release=1.5, gain_db=2)),
        2: ('Circuit Bent', P('post', dict(inner='fm', ip=dict(pairs=[dict(cr=1, mr=3.01, i0=6, iv=4, itau=0.5, i1=3, fb=1.4, amp=1)]), hz=11025, bits=6), roots=(36, 96, 18), L=0.6, ls=0.12, release=0.2)),
        3: ('Ring Bell', P('ring', dict(ratio=2.41, t60=2.5, dry=0.25), roots=(48, 96, 12), kind='decay', L=0.9, hold=0.2, t60=(4, 2), release=1.2)),
        4: ('Bowed Metal', P('fog', dict(ratios=[1, 2.32, 4.25, 6.63, 9.38], q=90, tilt=0.75, tone=0.15, chorus=True), roots=(36, 96, 18), L=1.0, ls=0.15, attack=0.5, release=2.0, gain_db=2)),
        5: ('Granular Haze', P('grains', dict(harms=[1, 2, 3, 4, 6, 8], ms=70, density=160, spread=10, chorus=True), roots=(36, 96, 18), L=1.0, ls=0.1, attack=0.3, release=1.8)),
        6: ('Tape Choir', P('post', dict(inner='voice', ip=dict(vowel='o', voices=3, spread=10, tilt=0.6), vib=(1.25, 18, 0), hi=6000), roots=(43, 84, 12), L=1.0, ls=0.12, attack=0.3, release=1.2)),
        7: ('Detuned Organ', P('organ', dict(bars=(0, 0, 8, 6, 0, 4, 0, 0, 2), chorus=0.6), roots=(36, 96, 18), L=0.6, ls=0.08, release=0.25)),
        8: ('Feedback Pad', P('sub', dict(osc=[dict(wave='saw', voices=3, spread=9)], fc=2.2, q=6.0, drive=1.6), roots=(36, 96, 18), L=0.9, ls=0.1, attack=0.3, release=1.4)),
        9: ('Alien Pluck', P('ks', dict(S=0.12, t60=2.5, beta=0.3, bright=0.7, buzz=0.3, pickup=0.2, drive=2.5), roots=(36, 96, 12), kind='decay', L=0.8, hold=0.1, t60=(3, 1.2), release=0.3)),
    }),
    3: ('Breakcore', {
        0: ('Reese Bass', P('sub', dict(osc=[dict(wave='saw', voices=2, spread=16), dict(wave='sine', oct=-1, amp=0.6)], fc=6, q=0.9, drive=1.8), roots=(24, 72, 12), L=1.0, ls=0.08, release=0.15, gain_db=1)),
        1: ('Hoover', P('sub', dict(osc=[dict(wave='saw', voices=5, spread=32), dict(wave='sq', oct=-1, width=0.25, amp=0.6)], fc=7, q=0.8, vib=(5.5, 22, 0)), roots=(36, 84, 12), L=1.0, ls=0.1, release=0.3)),
        2: ('Rave Stab', P('chord', dict(inner='sub', ip=dict(osc=[dict(wave='saw', voices=2, spread=12)], fc=9, fc_env=2, fc_tau=0.08, q=1.2), steps=(0, 3, 7, 12)), roots=(48, 84, 12), kind='decay', L=0.7, hold=0.12, t60=(1.2, 0.8), release=0.2)),
        3: ('Gabber Lead', P('sub', dict(osc=[dict(wave='saw', voices=2, spread=8)], fc=12, q=1.0, drive=6.0), roots=(36, 96, 18), L=0.6, ls=0.08, release=0.1, gain_db=-2)),
        4: ('Jungle Sub', P('sub', dict(osc=[dict(wave='sine'), dict(wave='tri', amp=0.25)], drive=1.3), roots=(24, 60, 12), L=0.5, ls=0.06, release=0.12, gain_db=2)),
        5: ('Acid Line', P('sub', dict(osc=[dict(wave='saw')], fc=1.5, fc_env=10, fc_tau=0.09, q=7.0, drive=2.0), roots=(24, 72, 12), kind='decay', L=0.6, hold=0.15, t60=(1.0, 0.6), release=0.1)),
        6: ('Break Bell', P('fm', dict(pairs=[dict(cr=1, mr=3.5, i0=3, iv=3, itau=0.1, i1=0.4, amp=1)]), roots=(48, 96, 12), kind='decay', L=0.8, hold=0.15, t60=(3, 1.5), release=0.8)),
        7: ('Static Pad', P('post', dict(inner='fog', ip=dict(harm=6, q=12, tilt=0.85), hz=16000, bits=7, chorus=True), roots=(36, 96, 18), L=1.0, ls=0.1, attack=0.2, release=1.0)),
    }),
    4: ('Hyperpop', {
        0: ('Supersaw', P('sub', dict(osc=[dict(wave='saw', voices=7, spread=28)], fc=14, q=0.7), roots=(36, 96, 12), L=1.0, ls=0.06, release=0.35)),
        1: ('Bubble Pluck', P('fm', dict(pairs=[dict(cr=1, mr=2, i0=3.5, iv=2, itau=0.03, i1=0.1, amp=1)]), roots=(48, 108, 12), kind='decay', L=0.5, hold=0.06, t60=(0.9, 0.5), release=0.15)),
        2: ('Vox Chop', P('voice', dict(vowel='a', shift=1.25, voices=1, tilt=0.35, vib=(5.5, 8, 0.4)), roots=(48, 84, 12), kind='decay', L=0.6, hold=0.18, t60=(1.4, 1.0), release=0.15)),
        3: ('Boom Bass', P('sub', dict(osc=[dict(wave='sine')], drive=2.4, decay_t60=2.5), roots=(24, 60, 12), kind='decay', L=0.8, hold=0.25, t60=(2.6, 1.6), release=0.25, gain_db=2)),
        4: ('Sparkle Bell', P('fm', dict(pairs=[dict(cr=1, mr=3.5, i0=1.6, iv=2, itau=0.2, amp=0.8), dict(cr=4, mr=1, i0=0.4, itau=0.1, amp=0.25, t60=0.6)]), roots=(60, 108, 12), kind='decay', L=0.8, hold=0.2, t60=(3, 2), release=1.2)),
        5: ('Pump Pad', P('sub', dict(osc=[dict(wave='saw', voices=4, spread=18), dict(wave='sine', oct=1, amp=0.3)], fc=5, q=0.8, trem=(2.2222, 0.75)), roots=(36, 96, 18), L=1.0, ls=0.06, release=0.4)),
        6: ('Pitched Lead', P('sub', dict(osc=[dict(wave='sq', width=0.3, voices=2, spread=10)], fc=10, q=1.0, vib=(6.0, 28, 0)), roots=(48, 96, 12), L=1.0, ls=0.1, release=0.2)),
        7: ('Plastic Keys', P('fm', dict(pairs=[dict(cr=1, mr=1, i0=1.0, iv=2, itau=0.2, i1=0.3, amp=0.8), dict(cr=2, mr=7, i0=1.2, iv=2, itau=0.04, amp=0.3, t60=0.5)]), roots=(36, 96, 12), kind='decay', L=0.8, hold=0.15, t60=(4, 1.8), release=0.4)),
    }),
    5: ('Dreamcore', {
        0: ('Liminal Pad', P('sub', dict(osc=[dict(wave='saw', voices=3, spread=8)], fc=2.5, q=0.7, vib=(1.25, 12, 0)), roots=(36, 96, 18), L=1.2, ls=0.1, attack=0.6, release=2.0)),
        1: ('Pool Room', P('partials', dict(ratios=[(1, 1, (0.4, 0.2)), (2, 0.35, (0.6, 0.3)), (3, 0.12, (0.9, 0.4)), (4.01, 0.08, (1.3, 0.4))], chorus=True), roots=(36, 96, 18), L=1.2, ls=0.15, attack=0.5, release=2.5)),
        2: ('Mall Choir', P('voice', dict(vowel='o', voices=4, spread=12, tilt=0.7), roots=(43, 84, 12), L=1.0, ls=0.15, attack=0.35, release=1.5)),
        3: ('Underwater Keys', P('post', dict(inner='fm', ip=EP, hi=1800, vib=(1.25, 10, 0)), roots=(36, 96, 12), kind='decay', L=1.0, hold=0.2, t60=(6, 2.5), release=1.0)),
        4: ('Music Box Dream', P('post', dict(inner='modal', ip=dict(modes=[(1, 1, 2.0), (3.0, 0.4, 0.8), (6.2, 0.15, 0.3)], strike=0.1, hard=0.3), vib=(1.25, 15, 0), hi=7000), roots=(60, 108, 12), kind='decay', L=0.9, hold=0.15, t60=(3, 1.8), release=1.5)),
        5: ('Distant Strings', P('post', dict(inner='sub', ip=STR, hi=3500, chorus=True), roots=(36, 96, 18), L=1.0, ls=0.15, attack=0.5, release=1.5)),
        6: ('Glow Bell', P('modal', dict(modes=[(1, 1, 3.0), (2.76, 0.3, 1.2), (5.4, 0.1, 0.5)], strike=0.05, hard=0.2), roots=(60, 108, 12), kind='decay', L=0.9, hold=0.25, t60=(4, 2.5), release=2.0)),
        7: ('Sleep Flute', P('sub', dict(osc=[dict(wave='sine'), dict(wave='tri', amp=0.15)], breath=0.08, vib=(1.25, 9, 0)), roots=(55, 96, 12), L=1.0, ls=0.1, attack=0.15, release=0.8)),
    }),
    6: ('Console era', {
        0: ('Pulse 12%', P('chip', dict(SQ(0.125)), roots=(36, 96, 12), L=0.3, ls=0.05, release=0.05, bright=None, gain_db=-4)),
        1: ('Pulse 25%', P('chip', dict(SQ(0.25)), roots=(36, 96, 12), L=0.3, ls=0.05, release=0.05, bright=None, gain_db=-4)),
        2: ('Pulse 50%', P('chip', dict(SQ(0.5)), roots=(36, 96, 12), L=0.3, ls=0.05, release=0.05, bright=None, gain_db=-4)),
        3: ('Wave Bass', P('chip', dict(kind='wave', table=WAVE_SOFT), roots=(24, 72, 12), L=0.3, ls=0.05, release=0.05, gain_db=-1)),
        4: ('Wave Organ', P('chip', dict(kind='wave', table=WAVE_ORGAN), roots=(36, 96, 12), L=0.3, ls=0.05, release=0.05, gain_db=-3)),
        5: ('Tri Bass', P('chip', dict(kind='tri'), roots=(24, 72, 12), L=0.3, ls=0.05, release=0.05)),
        6: ('Metal Noise', P('chip', dict(kind='lfsr'), roots=(36, 96, 12), L=0.3, ls=0.05, release=0.08, gain_db=-5)),
        7: ('Arcade Lead', P('chip', dict(SQ(0.25), vib=(6.0, 25, 0)), roots=(48, 96, 12), L=1.0, ls=0.2, release=0.08, gain_db=-4)),
        8: ('Disc Piano', P('post', dict(inner='fm', ip=EP, hz=18900, dull=True, bits=12), roots=(36, 96, 12), kind='decay', L=1.0, hold=0.18, t60=(6, 2.2), release=0.5)),
        9: ('Disc Strings', P('post', dict(inner='sub', ip=STR, hz=22050, dull=True, bits=12, chorus=True), roots=(36, 96, 18), L=1.0, ls=0.2, attack=0.15, release=0.8)),
        10: ('Disc Choir', P('post', dict(inner='voice', ip=dict(vowel='a', voices=3, spread=12, tilt=0.55), hz=22050, dull=True, bits=12, chorus=True), roots=(43, 84, 12), L=1.0, ls=0.15, attack=0.2, release=1.0)),
        11: ('FM Chip Bass', P('post', dict(inner='fm', ip=dict(pairs=[dict(cr=1, mr=1, i0=2.5, iv=2, itau=0.12, i1=0.8, fb=0.8, amp=1)]), hz=26000, bits=9), roots=(24, 72, 12), kind='decay', L=0.6, hold=0.2, t60=(2.5, 1.2), release=0.1)),
        12: ('FM Chip Brass', P('post', dict(inner='fm', ip=dict(pairs=[dict(cr=1, mr=1, i0=1.5, iv=2.5, itau=0.25, i1=1.8, amp=1)]), hz=26000, bits=9), roots=(36, 96, 12), L=0.6, ls=0.15, attack=0.03, release=0.15)),
        13: ('Handheld Bell', P('chip', dict(kind='wave', table=WAVE_SOFT, decay=True), roots=(60, 108, 12), kind='decay', L=0.5, hold=0.05, t60=(1.5, 0.8), release=0.3, gain_db=-2)),
    }),
    7: ('Nostalgia', {
        0: ('Toy Piano', P('modal', dict(modes=[(1, 1, 1.6), (3.92, 0.3, 0.5), (9.2, 0.12, 0.2)], strike=0.3, hard=0.6), roots=(60, 108, 12), kind='decay', L=0.8, hold=0.1, t60=(2.0, 1.2), release=0.5)),
        1: ('Cassette Keys', P('post', dict(inner='fm', ip=EP, vib=(1.25, 14, 0), flutter=4, hi=6000, hiss=0.01), roots=(36, 96, 12), kind='decay', L=1.0, hold=0.2, t60=(6, 2.2), release=0.6)),
        2: ('VHS Strings', P('post', dict(inner='sub', ip=STR, vib=(1.25, 16, 0), flutter=3, hi=5000), roots=(36, 96, 18), L=1.0, ls=0.15, attack=0.3, release=1.2)),
        3: ('Ringtone', P('fm', dict(pairs=[dict(cr=1, mr=2, i0=0.6, itau=10, i1=0.6, amp=1)]), roots=(60, 96, 12), L=0.4, ls=0.05, release=0.05, gain_db=-3)),
        4: ('Sunday Organ', P('post', dict(inner='organ', ip=dict(bars=(0, 0, 8, 4, 0, 2, 0, 0, 0), chorus=0.3), vib=(1.25, 8, 0), hi=5000), roots=(36, 96, 18), L=1.0, ls=0.1, attack=0.05, release=0.4)),
        5: ('Old Radio Voice', P('post', dict(inner='voice', ip=dict(vowel='e', voices=2, spread=8, tilt=0.5), lo=350, hi=3200, hz=12000, bits=10, chorus=True), roots=(43, 84, 12), L=1.0, ls=0.12, attack=0.1, release=0.6)),
        6: ('Lullaby Bell', P('fm', dict(pairs=[dict(cr=1, mr=3, i0=0.8, iv=1, itau=0.3, amp=0.8)]), roots=(60, 108, 12), kind='decay', L=0.8, hold=0.25, t60=(4, 2.5), release=1.5)),
        7: ('Cartoon Whistle', P('sub', dict(osc=[dict(wave='sine')], breath=0.04, breath_at=1.0, vib=(5.5, 35, 0)), roots=(60, 96, 12), L=1.0, ls=0.15, attack=0.04, release=0.2)),
    }),
}

# the handheld bell: a decaying wave voice
_chip0 = chip
def _chip(f, n, v, p):
    x = _chip0(f, n, v, p)
    return x * exp_decay(n, 1.2) if p.get('decay') else x
E.chip = _chip

# ------------------------------------------------------------------ kits (bank 128, programs 3–6), all synthesized
_n = D._n


def snare(tone=190, t60=0.16, noise_t60=0.2, bright=2000, tone_amt=0.5):
    nn = _n(max(t60, noise_t60) * 1.3)
    return D.mx((1, hp(noise(nn), bright) * exp_decay(nn, noise_t60)), (tone_amt, D.membrane(tone, t60, stick=0.5, soft=0.2)))


def clap(n_hits=3, gap=0.011, t60=0.18):
    parts = []
    for k in range(n_hits + 1):
        last = k == n_hits; nn = _n(t60 if last else 0.02)
        parts.append((1 if not last else 1.2, np.pad(bp(noise(nn), 1300, 1.2) * exp_decay(nn, t60 if last else 0.015), (_n(gap * k), 0))))
    return D.mx(*parts)


def _crush(x, hz, bits):
    step = SR / hz; idx = (np.floor(np.arange(len(x)) / step) * step).astype(int)
    y = x[np.clip(idx, 0, len(x) - 1)]
    q = 2 ** (bits - 1); m = np.abs(y).max() + 1e-9
    return np.round(y / m * 0.95 * q) / q


def gabber_kick():
    return np.tanh(6 * norm(D.kick(55, 220, 0.03, 0.7, 0.3, 0.3)))


def chip_kick():
    n = _n(0.25); tt = t(n); f = 40 + 220 * np.exp(-tt / 0.03)
    return np.where((np.cumsum(f) / SR) % 1.0 < 0.5, 1.0, -1.0) * exp_decay(n, 0.2)


def chip_noise(t60=0.15, period=127, rate=9000):
    n = _n(t60 * 1.4)
    x = chip(rate / period, n, 1, dict(kind='lfsr'))
    return x * exp_decay(n, t60)


def chip_tom(f):
    n = _n(0.3); tt = t(n); fr = f * (1 + 0.8 * np.exp(-tt / 0.05))
    tab = np.array(list(range(16)) + list(range(15, -1, -1)), float)
    return (tab[(np.floor((np.cumsum(fr) / SR % 1.0) * 32)).astype(int) % 32] - 7.5) / 7.5 * exp_decay(n, 0.25)


def kit_breakcore():
    k = {
        35: (gabber_kick(), -3), 36: (D.kick(50, 160, 0.025, 0.35, 0.4, 0.2), 0),
        37: (D.mx((1, hp(noise(_n(0.05)), 3000) * exp_decay(_n(0.05), 0.03))), -6),
        38: (snare(200, 0.12, 0.18, 1800, 0.6), 0), 40: (snare(230, 0.08, 0.1, 2500, 0.4), -2),
        39: (clap(), -3),
        42: (D.synth_hat(0.04, 1.2), -6), 44: (D.synth_hat(0.025, 1.0), -7), 46: (D.synth_hat(0.35, 1.2), -7),
        49: (D.shimmer_crash(1.0), -8), 57: (D.shimmer_crash(0.7), -8), 51: (D.glass(3700, 0.6), -12), 59: (D.glass(3300, 0.8), -12),
        53: (D.glass(2800, 0.9), -10), 55: (D.shimmer_crash(0.4), -9),
    }
    for key, f in ((41, 90), (43, 110), (45, 135), (47, 160), (48, 190), (50, 225)):
        k[key] = (D.membrane(f, 0.35, stick=0.6, soft=0.2), -3)
    return k


def kit_hyperpop():
    k = {
        35: (D.kick(42, 120, 0.06, 1.4, 0.05), 0), 36: (np.tanh(2.5 * norm(D.kick(45, 140, 0.05, 1.0, 0.15))), 0),
        37: (D.glass(3520, 0.08), -6),
        38: (D.mx((1, clap(2, 0.008, 0.12)), (0.6, snare(260, 0.06, 0.1, 3000, 0.3))), -1), 40: (clap(4, 0.01, 0.25), -2),
        39: (clap(), -2),
        42: (D.synth_hat(0.03, 1.6), -5), 44: (D.synth_hat(0.02, 1.4), -6), 46: (D.synth_hat(0.3, 1.6), -6),
        49: (D.shimmer_crash(1.4), -8), 57: (D.shimmer_crash(1.0), -8), 51: (D.glass(4186, 0.5), -12), 59: (D.glass(3951, 0.7), -12),
        53: (D.glass(3136, 1.0), -10), 55: (D.shimmer_crash(0.5), -9),
        60: (D.bubble(1100), -6), 61: (D.bubble(800), -6), 76: (D.drop(1800, 0.12), -6), 77: (D.drop(1300, 0.15), -6),
    }
    for key, f in ((41, 55), (43, 62), (45, 70), (47, 78), (48, 88), (50, 98)):   # booming toms
        k[key] = (D.kick(f, f * 1.6, 0.04, 0.6, 0.02), -3)
    return k


def kit_chip():
    k = {
        35: (chip_kick(), -1), 36: (chip_kick(), 0), 37: (chip_noise(0.03, 93, 20000), -6),
        38: (D.mx((1, chip_noise(0.14, 127, 12000)), (0.5, chip_tom(180)[:_n(0.1)])), -1), 40: (chip_noise(0.2, 127, 9000), -2),
        39: (chip_noise(0.1, 93, 15000), -3),
        42: (hp(chip_noise(0.03, 93, 30000), 4000), -6), 44: (hp(chip_noise(0.02, 93, 30000), 4000), -7), 46: (hp(chip_noise(0.25, 127, 30000), 3000), -7),
        49: (hp(chip_noise(1.0, 127, 25000), 2000), -9), 57: (hp(chip_noise(0.8, 127, 22000), 2000), -9), 51: (hp(chip_noise(0.5, 93, 28000), 5000), -12),
        59: (hp(chip_noise(0.6, 93, 26000), 5000), -12), 53: (chip(1760, _n(0.4), 1, SQ(0.25)) * exp_decay(_n(0.4), 0.35), -12), 55: (hp(chip_noise(0.4, 127, 25000), 2500), -9),
    }
    for key, f in ((41, 90), (43, 110), (45, 135), (47, 160), (48, 190), (50, 225)):
        k[key] = (chip_tom(f), -3)
    return k


def kit_lofi():
    base = kit_breakcore()
    k = {key: (lp(_crush(norm(x), 11025, 9), 5500), g - 1) for key, (x, g) in base.items()}
    k[36] = (lp(_crush(norm(D.kick(48, 110, 0.04, 0.45, 0.1)), 11025, 9), 4000), 0)
    k[35] = (lp(_crush(norm(D.kick(44, 95, 0.05, 0.5, 0.05)), 11025, 9), 3500), -1)
    k[38] = (lp(_crush(norm(snare(180, 0.1, 0.16, 1500, 0.5)), 11025, 9), 5000), 0)
    k[42] = (lp(_crush(norm(D.synth_hat(0.04, 0.8)), 11025, 9), 6000), -10)
    return k


KITS = {3: ('Breakcore Kit', kit_breakcore), 4: ('Hyperpop Kit', kit_hyperpop), 5: ('Chip Kit', kit_chip), 6: ('Lo-fi Kit', kit_lofi)}
