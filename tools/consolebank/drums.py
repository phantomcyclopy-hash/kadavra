"""Percussion of the Console Bank: synthesized drums, effects, and the kits (bank 128) — Console, Bossa, Aero — on the
General MIDI drum map (plus the GS extras 82-87: shaker, jingle bell, bell tree, castanets, surdo)."""
import numpy as np
from dsp import SR, t, lp, hp, bp, noise, exp_decay, norm, onepole, rng, fade_out
import sources as S

ST = 'Idiophones/Struck Idiophones/'
MB = 'Membranophones/Struck Membranophones/'


def _n(s): return int(s * SR)


def mx(*parts):
    """Sum of (gain, signal) parts of different lengths."""
    n = max(len(x) for _, x in parts); out = np.zeros(n)
    for g, x in parts: out[:len(x)] += g * x
    return out


# ------------------------------------------------------------------ synthesized drums
def kick(f_end=52, f_start=130, tau=0.035, t60=0.45, click=0.25, harm=0.0):
    n = _n(t60 * 1.2); tt = t(n)
    fr = f_end + (f_start - f_end) * np.exp(-tt / tau)
    ph = 2 * np.pi * np.cumsum(fr) / SR
    x = np.sin(ph) * exp_decay(n, t60) + harm * np.sin(2 * ph) * exp_decay(n, t60 * 0.5)
    c = lp(noise(_n(0.004)), 3500) * click
    x[:len(c)] += c
    return x


def membrane(f, t60, modes=((1, 1), (1.59, .4), (2.14, .25), (2.65, .15)), glide=0.08, gtau=0.04, stick=0.3, soft=0.5):
    n = _n(t60 * 1.3); tt = t(n); x = np.zeros(n)
    bend = 1 + glide * np.exp(-tt / gtau)
    for k, (r, a) in enumerate(modes):
        ph = 2 * np.pi * np.cumsum(f * r * bend) / SR
        x += a * np.sin(ph) * exp_decay(n, t60 / (1 + 0.6 * k))
    s = lp(noise(_n(0.006)), 1500 + 5000 * (1 - soft)) * np.exp(-np.arange(_n(0.006)) / (0.0015 * SR))
    x[:len(s)] += stick * s
    return x


def rim_click():
    n = _n(0.12); tt = t(n)
    x = np.sin(2 * np.pi * 1750 * tt) * exp_decay(n, 0.035) + 0.6 * np.sin(2 * np.pi * 4010 * tt) * exp_decay(n, 0.02)
    x += 0.8 * np.sin(2 * np.pi * 420 * tt) * exp_decay(n, 0.05)
    c = noise(_n(0.003)); x[:len(c)] += 0.8 * c
    return x


def brush_tap(dark=0.5):
    n = _n(0.35); tt = t(n)
    x = bp(noise(n), 4500 - 1500 * dark, 0.7) * exp_decay(n, 0.18) * 1.5
    x += 0.5 * np.sin(2 * np.pi * 190 * tt) * exp_decay(n, 0.12)
    return x


def brush_swish():
    n = _n(0.7); tt = t(n)
    env = np.minimum(1, tt / 0.16) * np.exp(-np.maximum(0, tt - 0.16) / 0.15)
    x = noise(n) * env
    out = np.zeros(n)
    for i in range(0, n, 256):  # the brush moves: a slowly rising band
        fc = 2200 + 2500 * min(1, i / n * 1.5)
        out[i:i + 256] = bp(x[i:i + 512], fc, 0.6)[:len(out[i:i + 256])]
    return out


def synth_hat(t60=0.06, bright=1.0):
    n = _n(max(0.25, t60 * 1.6)); tt = t(n)
    sq = sum(np.sign(np.sin(2 * np.pi * f * tt)) for f in (205.3, 304.4, 369.6, 522.7, 540.0, 800.0))
    x = hp(bp(sq, 8000, 1.0) + 0.5 * noise(n), 6000 * bright) * exp_decay(n, t60)
    return x


def shimmer_crash(t60=1.4):
    n = _n(t60 * 1.2); tt = t(n)
    x = hp(noise(n), 5000) * exp_decay(n, t60) * 0.7
    for fr, a in ((2637, .25), (3520, .2), (4699, .15), (5274, .12), (7040, .08)):
        x += a * np.sin(2 * np.pi * fr * tt + rng.uniform(0, 6)) * exp_decay(n, t60 * 0.8)
    return x


def glass(f=2093, t60=1.2, partials=((1, 1), (2.76, .45), (5.40, .25), (8.93, .1))):
    n = _n(t60 * 1.2); tt = t(n); x = np.zeros(n)
    for r, a in partials:
        x += a * np.sin(2 * np.pi * f * r * tt) * exp_decay(n, t60 / r ** 0.5)
    c = hp(noise(_n(0.003)), 6000); x[:len(c)] += 0.3 * c
    return x


def drop(f=900, t60=0.22, glide=1.3, gtau=0.035, up=True):
    """A water drop: a sine whose pitch rises (or falls) fast, soft and round."""
    n = _n(t60 * 1.4); tt = t(n)
    if up:  # a drop rises: from 55% of f to f, quickly
        fr = f * (1 - 0.45 * np.exp(-tt / gtau))
    else:
        fr = f * (1 + glide * np.exp(-tt / gtau))
    x = np.sin(2 * np.pi * np.cumsum(fr) / SR) * exp_decay(n, t60)
    return x * np.minimum(1, tt / 0.002)


def bubble(f=600, n_bub=1, spread=0.05):
    out = np.zeros(_n(0.4))
    for k in range(n_bub):
        d = drop(f * (1 + 0.35 * rng.standard_normal() * (n_bub > 1)), 0.08 + 0.05 * rng.random())
        o = int(k * spread * SR * (0.6 + 0.8 * rng.random()))
        out[o:o + len(d)] += d[:len(out) - o] * (1 - 0.15 * k)
    return out


def whistle(long=False):
    n = _n(0.7 if long else 0.18); tt = t(n)
    fr = 2400 * (1 + 0.02 * np.sin(2 * np.pi * 28 * tt))
    x = np.sin(2 * np.pi * np.cumsum(fr) / SR) + 0.15 * bp(noise(n), 2400, 3)
    return fade_out(x * np.minimum(1, tt / 0.01), 0.04)


def cuica(open_=True):
    n = _n(0.35); tt = t(n)
    f = (380 if open_ else 520) * (1 + (0.5 if open_ else -0.3) * (1 - np.exp(-tt / 0.06)))
    src = np.zeros(n); ph = np.cumsum(f) / SR
    for h in range(1, 12): src += np.sin(2 * np.pi * h * ph) / h ** 1.3
    x = bp(src, 900, 1.5) + 0.5 * bp(src, 1800, 3)
    return x * np.minimum(1, tt / 0.01) * exp_decay(n, 0.25)


def castanets():
    n = _n(0.15); x = np.zeros(n)
    for o in (0, _n(0.018)):
        c = bp(noise(_n(0.02)), 2800, 2) * exp_decay(_n(0.02), 0.012)
        x[o:o + len(c)] += c
    return x


# ------------------------------------------------------------------ effects (programs 102, 119-127 and bank 1)
def fx(kind, f=440.0):
    if kind == 'drops':  # echo drops: a drop and its fading echoes
        n = _n(1.8); x = np.zeros(n)
        for k, (dt, a) in enumerate(((0, 1), (0.28, .45), (0.56, .2), (0.84, .09))):
            d = drop(f * 1.0, 0.25); o = _n(dt); x[o:o + len(d)] += a * d[:n - o]
        return x
    if kind == 'bubbles':
        return bubble(f, 3, 0.05)
    if kind == 'revcym':
        return shimmer_crash(1.6)[::-1]
    if kind == 'fret':
        n = _n(0.35); tt = t(n)
        fr = 1800 + 1500 * tt / 0.35
        return bp(noise(n), 3000, 1.2) * np.sin(np.pi * tt / 0.35) ** 2 * (1 + 0.5 * np.sin(2 * np.pi * np.cumsum(fr) / SR))
    if kind == 'breath':
        n = _n(0.8); tt = t(n)
        return bp(noise(n), 1400, 0.8) * np.sin(np.pi * tt / 0.8) ** 1.5
    if kind == 'sea':
        n = _n(4.0); tt = t(n)
        return lp(noise(n), 1800) * (0.35 + 0.65 * np.sin(np.pi * tt / 4.0) ** 2)
    if kind == 'bird':
        n = _n(1.0); x = np.zeros(n)
        for o in (0.0, 0.18, 0.42):
            m = _n(0.11); tt = t(m)
            fr = f * 4 * (1 + 0.4 * np.sin(2 * np.pi * 26 * tt)) * (1 + 0.3 * tt / 0.11)
            x[_n(o):_n(o) + m] += np.sin(2 * np.pi * np.cumsum(fr) / SR) * np.sin(np.pi * tt / 0.11)
        return x
    if kind == 'bell_ring':
        # 0.82.0: a telephone's ring — two small steel gongs struck in turn by the ringer's clapper, each 20 times a second;
        # inharmonic bell partials ring between the strikes. Periodic after its start: it loops over whole strikes.
        from scipy.signal import lfilter
        n = _n(0.84); x = np.zeros(n)
        for g, (base, phase) in enumerate(((1.45, 0.0), (1.71, 0.025))):
            imp = np.zeros(n)
            for k in range(int(0.84 * 20) + 1):
                o = _n(phase + k / 20)
                if o < n: imp[o] = 1.0 if k else 0.7
            for ratio, amp, t60 in ((1, 1.0, 0.7), (2.32, 0.55, 0.4), (4.25, 0.28, 0.25), (6.63, 0.12, 0.15)):
                fr = f * base * ratio
                if fr > SR * 0.45: continue
                r = np.exp(-6.9 / (t60 * SR)); w = 2 * np.pi * fr / SR
                x += amp * lfilter([np.sin(w)], [1, -2 * r * np.cos(w), r * r], imp)
            # the clapper's tick
            tick = hp(noise(_n(0.004)), 2500) * exp_decay(_n(0.004), 0.001) * 0.6
            for k in range(int(0.84 * 20) + 1):
                o = _n(phase + k / 20)
                if o + len(tick) < n: x[o:o + len(tick)] += tick
        return x
    if kind == 'phone_chirp':
        # the Console Bank 1's "Telephone", kept as Console Chirp: two tones under a 20 Hz warble, now smooth and held
        # (no cadence), so it loops
        n = _n(0.84); tt = t(n)
        gate = 0.5 - 0.5 * np.cos(2 * np.pi * 20 * tt)
        return (np.sin(2 * np.pi * 440 * tt) + np.sin(2 * np.pi * 480 * tt)) * gate
    if kind == 'phone':
        n = _n(2.2); tt = t(n)
        ring = (np.sin(2 * np.pi * 440 * tt) + np.sin(2 * np.pi * 480 * tt)) * (np.sin(2 * np.pi * 20 * tt) > 0)
        return ring * ((tt % 1.1) < 0.8)
    if kind == 'heli':
        n = _n(1.6); tt = t(n)
        return lp(noise(n), 600) * (0.3 + 0.7 * (np.sin(2 * np.pi * 12.5 * tt) > 0.3)) + 0.5 * np.sin(2 * np.pi * 50 * tt)
    if kind == 'applause':
        n = _n(3.0); x = np.zeros(n)
        for k in range(260):
            o = rng.integers(0, n - _n(0.03)); c = bp(noise(_n(0.03)), 1200 + 1600 * rng.random(), 1.2) * exp_decay(_n(0.03), 0.015)
            x[o:o + len(c)] += c * rng.uniform(0.3, 1)
        return x
    if kind == 'shot':
        n = _n(1.2); x = lp(noise(n) * exp_decay(n, 0.35), 3000)
        k = kick(40, 120, 0.02, 0.5, 0)[:n]; x[:len(k)] += 0.8 * k
        return x
    raise ValueError(kind)


# ------------------------------------------------------------------ the kits
def _vc(pattern, seconds, index=0, gain=1.0, pitch=0.0):
    x = S.vcsl_file(pattern, None, index)
    if pitch:
        r = 2 ** (pitch / 12); x = np.interp(np.arange(0, len(x) - 1, r), np.arange(len(x)), x)
    x = x[:_n(seconds)]
    return fade_out(x, min(0.05, seconds / 4)) * gain


import functools


@functools.lru_cache(maxsize=None)
def latin():
    """Acoustic hand percussion shared by every kit (keys 54-87)."""
    return {
        54: (_vc(ST + 'Tambourine 1/Tamb1_Hit_v2_rr1_Mid.wav', 0.6), -6),
        56: (_vc(ST + 'Cowbells/Cowbell1_Normal_v2_rr1_Mid.wav', 0.5), -8),
        58: (_vc(ST + 'Vibraslap/Legacy/vibraslap_rr1.wav', 1.2), -8),
        60: (_vc(MB + 'Bongos/BongoH_Hit1_v2_rr1_Mid.wav', 0.5), -4),
        61: (_vc(MB + 'Bongos/BongoL_Hit1_v2_rr1_Mid.wav', 0.6), -4),
        62: (_vc(MB + 'Conga/Quinto_HitFM1_v1_rr1_Sum.wav', 0.4), -4),
        63: (_vc(MB + 'Conga/Conga_HitN_v2_rr1_Sum.wav', 0.7), -4),
        64: (_vc(MB + 'Conga/Tumba_HitN_v2_rr1_Sum.wav', 0.8), -4),
        65: (membrane(420, 0.35, ((1, 1), (1.5, .6), (2.03, .4), (3.1, .3)), 0.02, 0.02, 0.8, 0.1), -6),
        66: (membrane(300, 0.4, ((1, 1), (1.5, .6), (2.03, .4), (3.1, .3)), 0.02, 0.02, 0.8, 0.1), -6),
        67: (_vc(ST + 'Agogo Bells/Agogo_High_v2_rr1_Mid.wav', 0.5), -7),
        68: (_vc(ST + 'Agogo Bells/Agogo_Low_v2_rr1_Mid.wav', 0.6), -7),
        69: (_vc(ST + 'Cabasa/Cabasa1_Hit_rr1_Mid.wav', 0.3), -6),
        70: (_vc(ST + 'Shaker, Large/LShaker_Hit_rr1_Mid.wav', 0.3), -6),
        71: (whistle(False), -12), 72: (whistle(True), -12),
        73: (_vc(ST + 'Guiro/Guiro_Hit_rr1_Mid.wav', 0.3), -6),
        74: (_vc(ST + 'Guiro/Guiro_Med_rr1_Mid.wav', 0.7), -6),
        75: (_vc(ST + 'Claves/Claves1_Hit_v2_rr1_Mid.wav', 0.3), -6),
        76: (_vc(ST + 'Woodblock/wood_click_mp.wav', 0.3, pitch=2), -6),
        77: (_vc(ST + 'Woodblock/wood_click_mp.wav', 0.3, pitch=-3), -6),
        78: (cuica(False), -8), 79: (cuica(True), -8),
        80: (_vc(ST + 'Triangles/Triangle3_HitM_v1_rr1_Mid.wav', 0.3), -10),
        81: (_vc(ST + 'Triangles/Triangle3_Hit_v1_rr1_Mid.wav', 1.6), -10),
        82: (_vc(ST + 'Shaker, Small/Mid_ShakerDouble_Down_rr1.wav', 0.4), -6),
        83: (_vc(ST + 'Sleigh Bells/Sleighbells_Hit_rr1_Mid.wav', 0.8), -10),
        84: (_vc(ST + 'Mark Trees/Legacy/windchimes_desc1.wav', 1.5), -10),
        85: (castanets(), -8),
        86: (membrane(58, 0.25, stick=0.4, soft=0.8, glide=0.05), -2),
        87: (membrane(58, 1.1, stick=0.4, soft=0.8, glide=0.05), -2),
    }


@functools.lru_cache(maxsize=None)
def _console():
    k = dict(latin())
    k.update({
        35: (kick(48, 110, 0.04, 0.5, 0.15), 0), 36: (kick(52, 130, 0.035, 0.42, 0.25), 0),
        37: (rim_click(), -4),
        38: (_vc(MB + 'Snare Drum, Modern 1/Snare2_HitSN_v5_rr1_Mid.wav', 0.6), 0),
        39: (_vc(ST + 'Claps/Clap_rr1.wav', 0.5), -4),
        40: (_vc(MB + 'Snare Drum, Modern 1/Snare2_HitSN_v7_rr1_Mid.wav', 0.6), -1),
        42: (_vc(ST + 'Hi-Hat Cymbal/HiHat_HitC_v2_rr1_Mid.wav', 0.3), -7),
        44: (_vc(ST + 'Hi-Hat Cymbal/HiHat_Close_rr1_Mid.wav', 0.3), -8),
        46: (_vc(ST + 'Hi-Hat Cymbal/HiHat_HitO_rr1_Mid.wav', 1.2), -8),
        49: (_vc(ST + 'Suspended Cymbal 1/susCymb1_hit_stick_mp1.wav', 1.2), -7),
        51: (_vc(ST + 'Suspended Cymbal 2/susCymb2_hit_stick_pp1.wav', 1.2), -9),
        52: (_vc(ST + 'Suspended Cymbal 2/susCymb2_hit_stick_mf1.wav', 1.6, pitch=2), -9),
        53: (_vc(ST + 'Suspended Cymbal 1/susCymb1_hit_bell_mf1.wav', 1.4), -9),
        55: (_vc(ST + 'Suspended Cymbal 2/susCymb2_hit_stick_mp1.wav', 1.0, pitch=5), -9),
        57: (_vc(ST + 'Suspended Cymbal 2/susCymb2_hit_stick_mf1.wav', 1.5), -7),
        59: (_vc(ST + 'Suspended Cymbal 1/susCymb1_hit_stick_pp1.wav', 1.2), -9),
    })
    for key, semi in ((41, -9), (43, -7), (45, -5), (47, -3), (48, -1), (50, 1)):
        k[key] = (_vc(MB + 'Tom 1/Stick/TomH_HitS_v3_rr1_Mid.wav', 0.8, pitch=semi), -3)
    return k


def kit_console(): return dict(_console())


def kit_bossa():
    k = kit_console()
    k.update({
        35: (kick(46, 85, 0.05, 0.35, 0.05), -6), 36: (kick(50, 95, 0.045, 0.3, 0.08), -6),
        37: (rim_click(), 0),
        38: (brush_tap(0.4), -3), 40: (brush_swish(), -5), 39: (brush_tap(0.7), -4),
        82: (_vc(ST + 'Shaker, Small/Mid_ShakerDouble_Down_rr1.wav', 0.4), -4),
        42: (lp(_vc(ST + 'Hi-Hat Cymbal/HiHat_HitC_v1_rr1_Mid.wav', 0.3), 7000), -6),
        46: (lp(_vc(ST + 'Hi-Hat Cymbal/HiHat_HitLoose_rr1_Mid.wav', 0.9), 7000), -10),
        51: (lp(_vc(ST + 'Suspended Cymbal 2/susCymb2_hit_stick_pp1.wav', 1.2), 6000), -10),
        54: (mx((0.7, _vc(ST + 'Tambourine 1/Tamb1_Hit_v1_rr1_Mid.wav', 0.5)), (1, _vc(MB + 'Frame Drum/HDrumS_Hit_v2_rr1_Sum.wav', 0.5))), -5),
    })
    for key, f in ((41, 70), (43, 82), (45, 98), (47, 115), (48, 132), (50, 150)):  # soft felt toms, surdo-like below
        k[key] = (membrane(f, 0.5, stick=0.2, soft=0.85, glide=0.04), -3)
    return k


def kit_aero():
    k = kit_console()
    k.update({
        35: (kick(55, 160, 0.02, 0.5, 0.05, 0.15), 0), 36: (kick(58, 180, 0.018, 0.45, 0.08, 0.2), 0),
        37: (glass(3136, 0.15), -8),
        38: (mx((1, norm(hp(noise(_n(0.25)), 1800) * exp_decay(_n(0.25), 0.12))), (0.8, norm(drop(330, 0.12))), (0.3, glass(2349, 0.2))), -5),
        39: (mx((1, _vc(ST + 'Claps/Clap_rr2.wav', 0.5)), (0.2, glass(2794, 0.3))), -4),
        40: (mx((1, norm(hp(noise(_n(0.3)), 2500) * exp_decay(_n(0.3), 0.14))), (0.5, glass(2637, 0.25))), -6),
        42: (synth_hat(0.05), -6), 44: (synth_hat(0.035, 0.8), -7), 46: (synth_hat(0.45), -7),
        49: (shimmer_crash(1.1), -9), 57: (shimmer_crash(1.3), -9), 55: (shimmer_crash(0.6), -10),
        51: (glass(2093, 1.0), -12), 59: (glass(1760, 1.2), -12), 53: (glass(2637, 1.4), -11),
        60: (bubble(900), -6), 61: (bubble(650), -6), 75: (glass(3520, 0.12), -9),
        76: (drop(1400, 0.15), -6), 77: (drop(1000, 0.18), -6),
        67: (glass(1568, 0.5), -10), 68: (glass(1175, 0.6), -10),
        84: (mx(*[(1, np.pad(glass(2093 * 2 ** (i / 5), 0.8), (_n(0.06 * i), 0))) for i in range(8)]), -12),
    })
    for key, f in ((41, 300), (43, 380), (45, 470), (47, 580), (48, 700), (50, 860)):  # water-drop toms
        k[key] = (drop(f, 0.3), -4)
    return k


EXCLUSIVE = {42: 1, 44: 1, 46: 1, 71: 2, 72: 2, 73: 3, 74: 3, 78: 4, 79: 4, 80: 5, 81: 5, 86: 6, 87: 6}
KITS = {0: ('Console Kit', kit_console), 1: ('Bossa Kit', kit_bossa), 2: ('Aero Kit', kit_aero)}
ALIASES = {40: 1}  # 128:40 "Brushes" plays the Bossa kit
