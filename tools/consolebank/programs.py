"""The 128 General MIDI programs of the Console Bank (bank 0) and its own variations (bank 1), as engine settings.
The sound aims at the console identity measured in reference_profile.json: round, soft, warm, short loops, hot level.

Fields: eng (engine), p (its settings), roots (lo, hi, every: the notes sampled), kind ('sus' held and looped,
'decay' plucked/struck: natural start, then flattened and looped while the envelope decays, 'oneshot'), L (seconds
rendered), ls (loop start, 'sus'), hold (seconds of natural decay kept, 'decay'), t60 (decay to -60 dB at C2 and at C6,
'decay'), attack/release (envelope), bright (x the reference's brightness; 1 = same, lower = rounder), vel (render
velocity), share (reuse another program's samples), tunes (layered detuned copies, cents)."""

def P(eng, p=None, **kw):
    d = dict(eng=eng, p=p or {}, roots=(36, 96, 12), kind='sus', L=1.0, ls=0.3, hold=0.12, t60=(4.0, 1.5),
             attack=0.002, release=None, bright=0.92, vel=0.7, share=None, tunes=None, gain_db=0.0)
    d.update(kw)
    if d['kind'] == 'decay' and 'gain_db' not in kw: d['gain_db'] = -2.0
    return d

EP_TINE = dict(pairs=[dict(cr=1, mr=1, i0=0.4, iv=2.0, itau=0.35, i1=0.25, amp=0.75, det=1.5),
                      dict(cr=1, mr=14, i0=0.8, iv=2.5, itau=0.045, amp=0.35, det=-1.5, t60=0.9)])
EP_DX = dict(pairs=[dict(cr=1, mr=1, i0=0.8, iv=1.8, itau=0.5, i1=0.6, amp=0.7, det=3),
                    dict(cr=1, mr=14, i0=1.5, iv=3.0, itau=0.06, amp=0.45, det=-3, t60=1.2),
                    dict(cr=2, mr=1, i0=0.3, iv=0.5, itau=0.2, amp=0.15)])

def strings_osc(voices=5, spread=14, oct2=False):
    o = [dict(wave='saw', voices=voices, spread=spread)]
    if oct2: o.append(dict(wave='saw', oct=-1, voices=3, spread=10, amp=0.5))
    return o

BOWED_FORMANTS = [(280, 2, 6), (450, 3, 3), (900, 3, 4), (2500, 2, 2)]

GM = {
    # ---------------- piano
    0: P('piano', roots=(21, 108, 6), kind='oneshot', release=1.0, bright=None, gain_db=-1),
    1: P('piano', share=0, release=1.0, bright=None, gain_db=-1),
    2: P('fm', dict(pairs=[dict(cr=1, mr=1, i0=0.6, iv=1.4, itau=0.4, i1=0.4, amp=0.8), dict(cr=1, mr=2, i0=0.5, iv=1.5, itau=0.12, amp=0.4)]),
         roots=(24, 108, 12), kind='decay', L=0.9, hold=0.15, t60=(7, 2.0)),
    3: P('piano', share=0, tunes=(-14, 14), release=1.0, bright=None, gain_db=-4),
    4: P('fm', EP_TINE, roots=(28, 100, 16), kind='decay', L=1.0, hold=0.18, t60=(7, 2.2), release=0.6, bright=0.95),
    5: P('fm', EP_DX, roots=(28, 100, 16), kind='decay', L=1.0, hold=0.18, t60=(6, 2.0), release=0.6),
    6: P('vcsl', dict(src='harpsichord'), roots=(29, 89, 12), kind='decay', L=1.1, hold=0.25, t60=(6, 2.0), release=0.3),
    7: P('ks', dict(S=0.06, t60=3.5, beta=0.05, bright=0.6, pickup=0.12), roots=(36, 96, 12), kind='decay', L=0.8, hold=0.1, t60=(3.5, 1.2), release=0.15),
    # ---------------- chromatic percussion
    8: P('modal', dict(modes=[(1, 1, 2.4), (4.0, 0.25, 0.6), (10.0, 0.05, 0.2)], strike=0.15, hard=0.4), roots=(60, 108, 12), kind='decay', L=0.8, hold=0.1, t60=(3, 1.5)),
    9: P('vcsl', dict(src='glock'), roots=(72, 108, 12), kind='decay', L=1.0, hold=0.3, t60=(3, 2), release=1.5),
    10: P('modal', dict(modes=[(1, 1, 2.0), (2.0, 0.08, 0.8), (5.4, 0.22, 0.35), (11.2, 0.06, 0.12)], strike=0.08, hard=0.45), roots=(60, 108, 12), kind='decay', L=0.7, hold=0.08, t60=(2.6, 1.4), bright=0.9),
    11: P('vcsl', dict(src='vibes'), roots=(53, 89, 12), kind='decay', L=1.2, hold=0.3, t60=(5, 3), release=1.2),
    12: P('vcsl', dict(src='marimba'), roots=(36, 96, 12), kind='decay', L=0.7, hold=0.25, t60=(1.4, 0.6), release=0.6, gain_db=1.0),
    13: P('vcsl', dict(src='xylo'), roots=(65, 108, 12), kind='decay', L=0.5, hold=0.15, t60=(0.9, 0.4), release=0.4),
    14: P('vcsl', dict(src='chimes'), roots=(60, 77, 12), kind='decay', L=1.6, hold=0.6, t60=(8, 5), release=2.0),
    15: P('ks', dict(S=0.08, t60=4, beta=0.12, bright=0.7, exc='hammer', double=5), roots=(48, 96, 12), kind='decay', L=0.9, hold=0.15, t60=(4, 1.6)),
    # ---------------- organ
    16: P('organ', dict(bars=[8, 8, 8, 0, 0, 0, 0, 0, 0], click=0.3), roots=(36, 96, 12), L=0.6, ls=0.15, release=0.08),
    17: P('organ', dict(bars=[8, 8, 8, 0, 0, 0, 0, 0, 0], perc=(3, 0.6), click=0.3), roots=(36, 96, 12), L=0.8, ls=0.45, release=0.08),
    18: P('organ', dict(bars=[8, 8, 8, 8, 0, 4, 0, 0, 6], drive=1.6, click=0.4), roots=(36, 96, 12), L=0.6, ls=0.15, release=0.1),
    19: P('organ', dict(bars=[6, 0, 8, 7, 4, 6, 0, 3, 4], chorus=0.35), roots=(24, 96, 12), L=1.2, ls=0.3, attack=0.06, release=0.5, bright=0.85),
    20: P('sub', dict(osc=[dict(wave='sq', width=0.18)], fc=6, q=0.7, formants=[(1200, 2, 3)]), roots=(36, 96, 12), L=0.8, ls=0.2, attack=0.03, release=0.15),
    21: P('sub', dict(osc=[dict(wave='sq', width=0.3), dict(wave='sq', width=0.3, det=11), dict(wave='sq', width=0.3, det=-9, amp=0.6)], fc=7, formants=[(1500, 2, 4)]), roots=(41, 89, 12), L=1.3, ls=0.3, attack=0.03, release=0.15),
    22: P('sub', dict(osc=[dict(wave='sq', width=0.4)], fc=5, formants=[(1800, 3, 6), (900, 2, 3)], vib=(5.5, 10, 0.3), breath=0.08), roots=(60, 96, 12), L=1.2, ls=0.35, attack=0.02, release=0.12, bright=0.85),
    23: P('sub', dict(osc=[dict(wave='sq', width=0.25), dict(wave='sq', width=0.25, det=4, amp=0.7)], fc=4, formants=[(1100, 2, 4)]), roots=(41, 89, 12), L=1.2, ls=0.3, attack=0.05, release=0.15),
    # ---------------- guitar
    24: P('ks', dict(S=0.22, t60=6.0, t60_slope=0.09, t60_min=2.4, beta=0.18, body='guitar'), roots=(40, 88, 12), kind='decay', L=1.0, hold=0.3, t60=(4.5, 2.2), release=0.35),
    25: P('ks', dict(S=0.1, t60=7, beta=0.14, bright=0.5, body='guitar', body_mix=0.4, double=3), roots=(40, 88, 12), kind='decay', L=1.0, hold=0.3, t60=(5, 2.2), release=0.35),
    26: P('ks', dict(S=0.3, t60=5, beta=0.22, bright=0.3, pickup=0.25), roots=(40, 88, 12), kind='decay', L=0.9, hold=0.2, t60=(4, 1.8), release=0.3),
    27: P('ks', dict(S=0.14, t60=6, beta=0.15, bright=0.5, pickup=0.1), roots=(40, 88, 12), kind='decay', L=0.9, hold=0.2, t60=(4.5, 2.0), release=0.3),
    28: P('ks', dict(S=0.4, t60=0.35, t60_slope=0.002, t60_min=0.12, beta=0.2, bright=0.35, pickup=0.15), roots=(40, 88, 12), kind='decay', L=0.5, hold=0.12, t60=(0.4, 0.25), release=0.1),
    29: P('ks', dict(S=0.1, t60=12, beta=0.15, bright=0.55, pickup=0.12, drive=4, body='guitar', body_mix=0.2), roots=(40, 88, 12), kind='sus', L=1.2, ls=0.5, release=0.2, bright=0.8),
    30: P('ks', dict(S=0.08, t60=14, beta=0.12, bright=0.6, pickup=0.1, drive=12, octave=0.3), roots=(40, 88, 12), kind='sus', L=1.2, ls=0.5, release=0.2, bright=0.6),
    31: P('modal', dict(modes=[(1, 1, 3.0), (2, 0.12, 1.5), (3, 0.04, 0.8)], strike=0.05, hard=0.3), roots=(52, 100, 12), kind='decay', L=0.6, hold=0.08, t60=(3, 1.6)),
    # ---------------- bass
    32: P('ks', dict(S=0.32, t60=3.0, t60_slope=0.03, beta=0.25, bright=0.25, bright_v=0.2, body='upright', body_mix=0.8, thump=0.25), roots=(28, 64, 12), kind='decay', L=1.0, hold=0.25, t60=(2.4, 1.5), release=0.2),
    33: P('ks', dict(S=0.25, t60=5, beta=0.2, bright=0.3, pickup=0.2, thump=0.15), roots=(28, 64, 12), kind='decay', L=1.0, hold=0.25, t60=(5, 3), release=0.15),
    34: P('ks', dict(S=0.12, t60=5, beta=0.1, bright=0.6, pickup=0.12, thump=0.3), roots=(28, 64, 12), kind='decay', L=1.0, hold=0.2, t60=(4.5, 2.5), release=0.12),
    35: P('ks', dict(S=0.35, t60=7, beta=0.25, bright=0.25, pickup=0.25), roots=(28, 64, 12), kind='decay', L=1.0, hold=0.3, t60=(6, 3.5), attack=0.012, release=0.2),
    36: P('ks', dict(S=0.06, t60=4, beta=0.06, bright=0.85, pickup=0.08, thump=0.6), roots=(28, 64, 12), kind='decay', L=0.9, hold=0.15, t60=(3.5, 2), release=0.12, bright=1.0),
    37: P('ks', dict(S=0.05, t60=3.5, beta=0.05, bright=0.95, pickup=0.06, thump=0.8), roots=(28, 64, 12), kind='decay', L=0.9, hold=0.15, t60=(3, 1.8), release=0.1, bright=1.0),
    38: P('sub', dict(osc=[dict(wave='saw'), dict(wave='sq', oct=-1, amp=0.5)], fc=3, fc_env=5, fc_tau=0.12, q=1.2), roots=(24, 72, 12), L=0.9, ls=0.4, release=0.1),
    39: P('sub', dict(osc=[dict(wave='sq', width=0.35), dict(wave='saw', det=7, amp=0.6)], fc=4, fc_env=3, fc_tau=0.2, q=1.0), roots=(24, 72, 12), L=0.9, ls=0.4, release=0.1),
    # ---------------- strings
    40: P('sub', dict(osc=[dict(wave='saw')], vib=(5.6, 16, 0.2), fc=7, formants=BOWED_FORMANTS + [(3200, 3, 3)], breath=0.02, breath_at=6), roots=(55, 100, 12), L=1.6, ls=0.5, attack=0.08, release=0.3, bright=0.85),
    41: P('sub', dict(osc=[dict(wave='saw')], vib=(5.3, 15, 0.2), fc=6, formants=[(220, 2, 6), (380, 3, 3), (750, 3, 4), (2000, 2, 2)], breath=0.02, breath_at=6), roots=(48, 89, 12), L=1.6, ls=0.5, attack=0.09, release=0.3, bright=0.85),
    42: P('sub', dict(osc=[dict(wave='saw')], vib=(5.0, 14, 0.2), fc=7, formants=[(110, 2, 4), (250, 2, 5), (600, 3, 3), (1500, 2, 2)], breath=0.02, breath_at=6), roots=(36, 77, 12), L=1.6, ls=0.5, attack=0.1, release=0.35, bright=0.85),
    43: P('sub', dict(osc=[dict(wave='saw')], vib=(4.8, 10, 0.25), fc=8, formants=[(70, 2, 4), (180, 2, 5), (450, 3, 3)]), roots=(28, 60, 12), L=1.6, ls=0.5, attack=0.12, release=0.35, bright=0.9),
    44: P('sub', dict(osc=strings_osc(5, 12), fc=6, formants=BOWED_FORMANTS, trem=(12, 0.7)), roots=(36, 96, 12), L=1.5, ls=0.5, attack=0.03, release=0.4),
    45: P('ks', dict(S=0.4, t60=0.9, t60_slope=0.008, t60_min=0.3, beta=0.22, bright=0.3, body='violin', body_mix=0.8), roots=(36, 96, 12), kind='decay', L=0.6, hold=0.1, t60=(0.9, 0.5), release=0.25),
    46: P('vcsl', dict(src='harp'), roots=(24, 103, 12), kind='decay', L=1.4, hold=0.4, t60=(7, 2.5), release=1.0),
    47: P('vcsl', dict(src='timpani'), roots=(36, 60, 12), kind='decay', L=1.6, hold=0.5, t60=(3, 2.0), release=1.0, bright=None),
    # ---------------- ensemble
    48: P('sub', dict(osc=strings_osc(7, 16, True), fc=5, formants=BOWED_FORMANTS, vib=(5.2, 6, 0.2)), roots=(36, 96, 12), L=2.0, ls=0.6, attack=0.18, release=0.6),
    49: P('sub', dict(osc=strings_osc(7, 20, True), fc=4, formants=BOWED_FORMANTS, vib=(4.8, 5, 0.3)), roots=(36, 96, 12), L=2.0, ls=0.7, attack=0.45, release=0.9, bright=0.85),
    50: P('sub', dict(osc=[dict(wave='saw', voices=5, spread=22)], fc=5, fc_env=1.0, fc_tau=0.5), roots=(36, 96, 12), L=2.0, ls=0.6, attack=0.12, release=0.6),
    51: P('sub', dict(osc=[dict(wave='sq', width=0.3, voices=4, spread=18), dict(wave='saw', voices=3, spread=10, amp=0.6)], fc=3.5), roots=(36, 96, 12), L=2.0, ls=0.6, attack=0.4, release=0.9, bright=None),
    52: P('voice', dict(vowel='a', voices=5, spread=14, tilt=0.6), roots=(48, 84, 12), L=2.0, ls=0.6, attack=0.15, release=0.6),
    53: P('voice', dict(vowel='u', voices=5, spread=12, tilt=0.75), roots=(48, 84, 12), L=2.0, ls=0.6, attack=0.18, release=0.6, bright=0.9),
    54: P('voice', dict(vowel='o', voices=2, spread=8, tilt=0.45, breath=0.03), roots=(48, 84, 12), L=1.6, ls=0.5, attack=0.08, release=0.5),
    55: P('sub', dict(osc=[dict(wave='saw', voices=3, spread=12), dict(wave='saw', oct=1, voices=2, spread=10, amp=0.6), dict(wave='sq', oct=-1, amp=0.5)], fc=8, fc_env=2, fc_tau=0.08, decay_t60=0.5, sus=0.0), roots=(36, 84, 12), kind='oneshot', L=0.8),
    # ---------------- brass
    56: P('sub', dict(osc=[dict(wave='saw')], fc=4, fc_env=2.2, fc_tau=0.08, q=0.9, vib=(5.4, 8, 0.35), formants=[(1300, 2, 5)]), roots=(52, 88, 12), L=1.2, ls=0.45, attack=0.025, release=0.12),
    57: P('sub', dict(osc=[dict(wave='saw')], fc=3, fc_env=2.0, fc_tau=0.1, q=0.9, vib=(5.0, 6, 0.4), formants=[(600, 2, 5)]), roots=(40, 76, 12), L=1.2, ls=0.45, attack=0.03, release=0.15),
    58: P('sub', dict(osc=[dict(wave='saw')], fc=2.5, fc_env=1.5, fc_tau=0.12, q=0.8, formants=[(250, 2, 5)]), roots=(28, 64, 12), L=1.2, ls=0.45, attack=0.04, release=0.15),
    59: P('sub', dict(osc=[dict(wave='saw')], fc=6, fc_env=1.0, fc_tau=0.1, formants=[(1600, 4, 10), (3200, 3, 4)], vib=(5.5, 6, 0.4)), roots=(52, 88, 12), L=1.2, ls=0.45, attack=0.02, release=0.1),
    60: P('sub', dict(osc=[dict(wave='saw')], fc=1.8, fc_env=1.2, fc_tau=0.15, q=0.8, vib=(5.0, 5, 0.4), formants=[(400, 2, 4)]), roots=(41, 77, 12), L=1.4, ls=0.5, attack=0.05, release=0.25),
    61: P('sub', dict(osc=[dict(wave='saw', voices=4, spread=10)], fc=3.5, fc_env=2.0, fc_tau=0.1, formants=[(1100, 2, 4)]), roots=(40, 88, 12), L=1.5, ls=0.5, attack=0.035, release=0.18),
    62: P('sub', dict(osc=[dict(wave='saw', voices=3, spread=9)], fc=3, fc_env=4, fc_tau=0.18, q=1.3), roots=(36, 96, 12), L=1.2, ls=0.5, attack=0.01, release=0.15),
    63: P('sub', dict(osc=[dict(wave='saw', voices=2, spread=12), dict(wave='sq', width=0.4, amp=0.6)], fc=2.5, fc_env=5, fc_tau=0.25, q=1.5), roots=(36, 96, 12), L=1.2, ls=0.5, attack=0.02, release=0.2),
    # ---------------- reed
    64: P('vcsl', dict(src='sax', transpose=0), roots=(60, 96, 12), L=1.3, ls=0.45, attack=0.02, release=0.12),
    65: P('vcsl', dict(src='sax'), roots=(48, 84, 12), L=1.3, ls=0.45, attack=0.02, release=0.12),
    66: P('vcsl', dict(src='sax'), roots=(40, 76, 12), L=1.3, ls=0.45, attack=0.02, release=0.12),
    67: P('vcsl', dict(src='sax'), roots=(33, 69, 12), L=1.3, ls=0.45, attack=0.03, release=0.15, bright=0.85),
    68: P('sub', dict(osc=[dict(wave='sq', width=0.2)], fc=5, formants=[(1100, 3, 10), (2700, 3, 4)], vib=(5.2, 8, 0.3), breath=0.03, breath_at=3), roots=(58, 94, 12), L=1.2, ls=0.45, attack=0.03, release=0.1),
    69: P('sub', dict(osc=[dict(wave='sq', width=0.22)], fc=4, formants=[(900, 3, 9), (2300, 3, 3)], vib=(5.0, 7, 0.3), breath=0.03, breath_at=3), roots=(52, 84, 12), L=1.2, ls=0.45, attack=0.03, release=0.1),
    70: P('sub', dict(osc=[dict(wave='sq', width=0.2)], fc=4, formants=[(480, 3, 9), (1200, 3, 4)], vib=(4.8, 5, 0.35)), roots=(34, 72, 12), L=1.2, ls=0.45, attack=0.04, release=0.1),
    71: P('sub', dict(osc=[dict(wave='sq', width=0.5)], fc=3.5, formants=[(1500, 2, 3)], vib=(5.0, 4, 0.4), breath=0.04, breath_at=2), roots=(50, 91, 12), L=1.2, ls=0.45, attack=0.03, release=0.1),
    # ---------------- pipe (soft and breathy: flute family by additive harmonics + breath)
    72: P('sub', dict(osc=[dict(wave='sine'), dict(wave='sine', oct=1, amp=0.12)], vib=(5.6, 12, 0.25), breath=0.07, breath_at=3, chiff=0.3), roots=(74, 108, 12), L=1.2, ls=0.4, attack=0.03, release=0.12),
    73: P('sub', dict(osc=[dict(wave='sine'), dict(wave='sine', oct=1, amp=0.2), dict(wave='tri', amp=0.15)], vib=(5.2, 14, 0.3), breath=0.09, breath_at=3, chiff=0.35), roots=(60, 96, 12), L=1.4, ls=0.45, attack=0.04, release=0.15),
    74: P('sub', dict(osc=[dict(wave='sine'), dict(wave='sine', oct=1, amp=0.3), dict(wave='tri', amp=0.25)], breath=0.05, breath_at=3, chiff=0.5), roots=(60, 96, 12), L=1.0, ls=0.35, attack=0.02, release=0.08),
    75: P('sub', dict(osc=[dict(wave='sine'), dict(wave='sine', oct=1, amp=0.08)], vib=(5.0, 10, 0.4), breath=0.16, breath_at=2, chiff=0.9), roots=(60, 96, 12), L=1.4, ls=0.45, attack=0.03, release=0.25),
    76: P('sub', dict(osc=[dict(wave='sine')], breath=0.35, breath_at=1.0, chiff=0.4), roots=(60, 96, 12), L=1.4, ls=0.45, attack=0.06, release=0.25),
    77: P('sub', dict(osc=[dict(wave='sine'), dict(wave='sine', oct=1, amp=0.15)], vib=(4.5, 18, 0.35), breath=0.22, breath_at=2, chiff=0.7), roots=(55, 91, 12), L=1.4, ls=0.5, attack=0.05, release=0.2),
    78: P('sub', dict(osc=[dict(wave='sine')], vib=(6.0, 14, 0.15)), roots=(72, 108, 12), L=0.9, ls=0.3, attack=0.02, release=0.08, bright=None),
    79: P('sub', dict(osc=[dict(wave='sine'), dict(wave='sine', oct=1, amp=0.05), dict(wave='sine', oct=1.585, amp=0.03)], vib=(5.5, 9, 0.3), breath=0.04, breath_at=1.5), roots=(60, 96, 12), L=1.1, ls=0.4, attack=0.03, release=0.12, bright=None),
    # ---------------- lead (round, never harsh)
    80: P('sub', dict(osc=[dict(wave='sq')], fc=6), roots=(36, 96, 12), L=0.6, ls=0.15, release=0.06),
    81: P('sub', dict(osc=[dict(wave='saw'), dict(wave='saw', det=6, amp=0.7)], fc=7), roots=(36, 96, 12), L=1.0, ls=0.3, release=0.06),
    82: P('sub', dict(osc=[dict(wave='sine'), dict(wave='sq', oct=1, amp=0.15)], vib=(5.5, 10, 0.2), breath=0.08, breath_at=2, chiff=0.3), roots=(48, 96, 12), L=1.0, ls=0.35, attack=0.02, release=0.2),
    83: P('sub', dict(osc=[dict(wave='sq', width=0.3), dict(wave='sine', oct=1, amp=0.3)], fc=6, chiff=0.9), roots=(48, 96, 12), L=0.8, ls=0.3, release=0.1),
    84: P('sub', dict(osc=[dict(wave='saw'), dict(wave='sq', det=5, amp=0.6)], fc=6, drive=3, decay_t60=3, sus=0.5), roots=(40, 88, 12), L=1.2, ls=0.5, release=0.15, bright=0.8),
    85: P('voice', dict(vowel='e', voices=1, tilt=0.4, vib=(5.5, 14, 0.2)), roots=(48, 84, 12), L=1.2, ls=0.4, attack=0.03, release=0.3),
    86: P('sub', dict(osc=[dict(wave='saw'), dict(wave='saw', det=702, amp=0.8)], fc=6), roots=(36, 96, 12), L=0.8, ls=0.25, release=0.08),
    87: P('sub', dict(osc=[dict(wave='saw'), dict(wave='sq', oct=-1, amp=0.7)], fc=5, fc_env=2, fc_tau=0.1), roots=(36, 84, 12), L=0.8, ls=0.3, release=0.08),
    # ---------------- pad (Frutiger Aero lives here: glassy, airy, wet-looking)
    88: P('fm', dict(pairs=[dict(cr=1, mr=3.5, i0=1.2, iv=1.0, itau=0.3, i1=0.15, amp=0.6, t60=2.5), dict(cr=1, mr=1, i0=0.2, i1=0.4, itau=1.0, amp=0.5, det=6), dict(cr=1, mr=1, i0=0.2, i1=0.4, itau=1.0, amp=0.5, det=-6)]), roots=(36, 96, 12), L=2.0, ls=0.9, attack=0.01, release=1.2),
    89: P('sub', dict(osc=[dict(wave='saw', voices=5, spread=18)], fc=2.5, vib=(0.4, 6, 0)), roots=(36, 96, 12), L=2.5, ls=0.6, attack=0.35, release=1.2),
    90: P('sub', dict(osc=[dict(wave='saw', voices=4, spread=14), dict(wave='sq', width=0.4, amp=0.5)], fc=4, fc_env=2, fc_tau=0.25, decay_t60=4, sus=0.4), roots=(36, 96, 12), L=2.0, ls=0.8, attack=0.01, release=0.8),
    91: P('voice', dict(vowel='o', voices=6, spread=18, tilt=0.7), roots=(48, 84, 12), L=2.5, ls=0.8, attack=0.4, release=1.2, bright=0.85),
    92: P('sub', dict(osc=[dict(wave='sine', voices=3, spread=8), dict(wave='sine', oct=1, voices=2, spread=6, amp=0.35), dict(wave='sine', oct=1.585, amp=0.12)]), roots=(36, 96, 12), L=2.2, ls=0.7, attack=0.45, release=1.2, bright=None),
    93: P('fm', dict(pairs=[dict(cr=1, mr=1.41, i0=1.5, i1=1.0, itau=1.0, amp=0.6, det=5), dict(cr=1, mr=3.73, i0=0.8, i1=0.5, itau=0.8, amp=0.4, det=-5)]), roots=(36, 96, 12), L=2.2, ls=0.8, attack=0.25, release=1.2),
    94: P('voice', dict(vowel='u', voices=4, spread=14, tilt=0.8, breath=0.05), roots=(48, 84, 12), L=2.4, ls=0.8, attack=0.5, release=1.5, bright=None),
    95: P('sub', dict(osc=[dict(wave='saw', voices=5, spread=16)], fc=3, vib=(0.5, 4, 0)), roots=(36, 96, 12), L=2.4, ls=0.4, attack=0.6, release=1.5, bright=None, sweep=True),
    # ---------------- effects
    96: P('fm', dict(pairs=[dict(cr=1, mr=3.0, i0=2.0, iv=1, itau=0.08, i1=0.1, amp=0.7, t60=1.2), dict(cr=2, mr=7.0, i0=1.0, itau=0.05, amp=0.3, t60=0.5), dict(cr=1, mr=1, i0=0.1, i1=0.3, itau=1, amp=0.3, det=7)]), roots=(48, 96, 12), L=1.6, ls=0.9, release=1.5),
    97: P('sub', dict(osc=[dict(wave='saw', voices=4, spread=12), dict(wave='sine', oct=1, voices=2, spread=8, amp=0.4)], fc=3, vib=(0.3, 5, 0)), roots=(36, 96, 12), L=2.4, ls=0.8, attack=0.3, release=1.5),
    98: P('modal', dict(modes=[(1, 1, 3.5), (2.76, 0.5, 2.0), (5.40, 0.3, 1.2), (8.93, 0.15, 0.7), (13.3, 0.06, 0.4)], strike=0.08, hard=0.6), roots=(60, 108, 12), kind='decay', L=1.0, hold=0.2, t60=(4, 2.5), release=1.5, bright=1.0),
    99: P('ks', dict(S=0.15, t60=8, beta=0.2, bright=0.45, body='guitar', body_mix=0.3, double=7), roots=(40, 88, 12), kind='decay', L=1.4, hold=0.4, t60=(6, 3), release=1.5),
    100: P('sub', dict(osc=[dict(wave='saw', voices=4, spread=10), dict(wave='sine', oct=2, voices=2, spread=12, amp=0.25)], fc=6), roots=(36, 96, 12), L=2.0, ls=0.6, attack=0.08, release=1.4),
    101: P('voice', dict(vowel='i', voices=3, spread=30, tilt=0.5, vib=(3.0, 40, 0.1)), roots=(36, 84, 12), L=2.4, ls=0.7, attack=0.6, release=1.5),
    102: P('drops', {}, roots=(48, 96, 12), kind='oneshot', L=1.8, release=1.5),
    103: P('fm', dict(pairs=[dict(cr=1, mr=2, i0=1.5, iv=1, itau=0.15, i1=0.3, amp=0.6, t60=3), dict(cr=1, mr=1, i0=0.1, i1=0.5, itau=1, amp=0.5, det=5), dict(cr=3, mr=1, i0=0.1, itau=1, amp=0.15, t60=1.5)]), roots=(48, 96, 12), L=2.0, ls=1.0, release=1.5),
    # ---------------- ethnic
    104: P('ks', dict(S=0.06, t60=6, beta=0.1, bright=0.7, buzz=0.5, body='sitar'), roots=(48, 84, 12), kind='decay', L=1.2, hold=0.4, t60=(5, 2.5), release=0.5, bright=0.85),
    105: P('ks', dict(S=0.05, t60=1.5, t60_slope=0.01, beta=0.08, bright=0.8, body='banjo', body_mix=0.8), roots=(48, 84, 12), kind='decay', L=0.7, hold=0.12, t60=(1.6, 0.8), release=0.2),
    106: P('ks', dict(S=0.07, t60=1.6, t60_slope=0.01, beta=0.06, bright=0.85, buzz=0.3, body='banjo', body_mix=0.4), roots=(48, 84, 12), kind='decay', L=0.7, hold=0.12, t60=(1.6, 0.8), release=0.2),
    107: P('ks', dict(S=0.1, t60=3, beta=0.1, bright=0.6, body='harp', body_mix=0.5), roots=(48, 96, 12), kind='decay', L=0.9, hold=0.15, t60=(3, 1.5), release=0.4),
    108: P('vcsl', dict(src='kalimba'), roots=(48, 84, 12), kind='decay', L=0.8, hold=0.25, t60=(2.0, 1.0), release=0.6, gain_db=2.0),
    109: P('sub', dict(osc=[dict(wave='sq', width=0.15), dict(wave='saw', oct=-1, amp=0.4)], fc=8, formants=[(1600, 3, 6)], drive=1.3), roots=(60, 84, 12), L=1.0, ls=0.3, attack=0.02, release=0.1),
    110: P('sub', dict(osc=[dict(wave='saw')], vib=(6.0, 18, 0.15), fc=8, formants=BOWED_FORMANTS + [(3000, 3, 4)], breath=0.03, breath_at=6), roots=(55, 100, 12), L=1.4, ls=0.5, attack=0.04, release=0.2),
    111: P('sub', dict(osc=[dict(wave='sq', width=0.15)], fc=7, formants=[(1300, 4, 10), (2900, 3, 5)], vib=(6.0, 12, 0.2)), roots=(60, 96, 12), L=1.2, ls=0.45, attack=0.02, release=0.1),
    # ---------------- percussive
    112: P('modal', dict(modes=[(1, 1, 2.2), (2.76, 0.4, 1.0), (5.4, 0.2, 0.5)], strike=0.1, hard=0.7), roots=(72, 108, 12), kind='decay', L=0.8, hold=0.15, t60=(2.5, 1.5), release=1.2),
    113: P('vcsl', dict(src='agogo'), roots=(60, 84, 12), kind='decay', L=0.6, hold=0.2, t60=(1.0, 0.8), release=0.5, bright=None),
    114: P('modal', dict(modes=[(1, 1, 1.6), (2, 0.55, 1.1), (3, 0.25, 0.7), (4.02, 0.12, 0.5), (2.46, 0.06, 0.4)], strike=0.05, hard=0.5, attack=0.004), roots=(48, 96, 12), kind='decay', L=0.9, hold=0.15, t60=(1.8, 1.0), release=0.8),
    115: P('vcsl', dict(src='woodblock'), roots=(60, 84, 24), kind='oneshot', L=0.35, release=0.3, bright=None),
    116: P('modal', dict(modes=[(1, 1, 0.9), (1.59, 0.4, 0.4), (2.14, 0.25, 0.25), (2.65, 0.15, 0.15)], strike=0.4, hard=0.4, glide=(0.15, 0.05)), roots=(36, 60, 12), kind='oneshot', L=1.0, release=0.8),
    117: P('modal', dict(modes=[(1, 1, 0.6), (1.59, 0.35, 0.3), (2.14, 0.2, 0.2), (2.30, 0.15, 0.15)], strike=0.3, hard=0.5, glide=(0.25, 0.06)), roots=(36, 72, 12), kind='oneshot', L=0.8, release=0.6),
    118: P('modal', dict(modes=[(1, 1, 0.5)], glide=(1.2, 0.05)), roots=(36, 72, 12), kind='oneshot', L=0.7, release=0.5, bright=None),
    119: P('fx', dict(kind='revcym'), roots=(60, 60, 12), kind='oneshot', L=2.0, release=0.3, bright=None),
    # ---------------- sound effects
    120: P('fx', dict(kind='fret'), roots=(60, 60, 12), kind='oneshot', L=0.4, bright=None),
    121: P('fx', dict(kind='breath'), roots=(60, 60, 12), kind='oneshot', L=0.8, bright=None),
    122: P('fx', dict(kind='sea'), roots=(60, 60, 12), L=4.0, ls=1.0, attack=0.5, release=1.5, bright=None),
    123: P('fx', dict(kind='bird'), roots=(72, 72, 12), kind='oneshot', L=1.0, bright=None),
    124: P('fx', dict(kind='phone'), roots=(72, 72, 12), L=2.2, ls=0.0, release=0.05, bright=None),
    125: P('fx', dict(kind='heli'), roots=(60, 60, 12), L=1.6, ls=0.4, attack=0.3, release=0.8, bright=None),
    126: P('fx', dict(kind='applause'), roots=(60, 60, 12), L=3.0, ls=0.8, attack=0.4, release=1.2, bright=None),
    127: P('fx', dict(kind='shot'), roots=(60, 60, 12), kind='oneshot', L=1.2, bright=None),
}

# Bank 1: the Console Bank's own voices — bossa nova and Frutiger Aero.
EXTRA = {
    4: ('Glossy EP', P('fm', dict(pairs=EP_TINE['pairs'] + [dict(cr=4, mr=1, i0=0.2, itau=0.3, amp=0.12, t60=0.8)]), roots=(28, 100, 16), kind='decay', L=1.2, hold=0.2, t60=(8, 2.5), release=0.9, bright=1.0)),
    11: ('Aqua Vibes', P('modal', dict(modes=[(1, 1, 3.0), (3.99, 0.3, 0.9), (9.9, 0.05, 0.3)], strike=0.06, hard=0.4), roots=(48, 96, 16), L=1.12, ls=0.7, kind='sus', attack=0.002, release=1.4, aqua=True)),
    24: ('Bossa Nylon', P('ks', dict(S=0.3, t60=6.5, t60_slope=0.08, t60_min=2.6, beta=0.2, bright=0.25, bright_v=0.25, body='guitar', body_mix=0.7, noise=0.05), roots=(40, 88, 12), kind='decay', L=1.0, hold=0.3, t60=(5, 2.4), release=0.4, bright=0.8)),
    32: ('Bossa Upright', P('ks', dict(S=0.38, t60=2.6, t60_slope=0.03, beta=0.28, bright=0.2, bright_v=0.15, body='upright', body_mix=0.9, thump=0.35), roots=(28, 64, 12), kind='decay', L=1.0, hold=0.25, t60=(2.0, 1.3), release=0.15, bright=0.8)),
    73: ('Breathy Flute', P('sub', dict(osc=[dict(wave='sine'), dict(wave='sine', oct=1, amp=0.12)], vib=(5.0, 12, 0.35), breath=0.16, breath_at=2.5, chiff=0.5), roots=(60, 96, 12), L=1.6, ls=0.5, attack=0.06, release=0.25)),
    88: ('Aero Pad', P('sub', dict(osc=[dict(wave='sine', voices=4, spread=12), dict(wave='tri', oct=1, voices=3, spread=10, amp=0.3), dict(wave='sine', oct=2, voices=2, spread=8, amp=0.12)], vib=(0.3, 4, 0)), roots=(36, 96, 12), L=2.6, ls=0.8, attack=0.5, release=2.0, bright=None)),
    89: ('Sky Choir', P('voice', dict(vowel='u', voices=6, spread=16, tilt=0.8, breath=0.06, shift=1.15), roots=(48, 84, 12), L=2.6, ls=0.8, attack=0.6, release=2.0, bright=None)),
    98: ('Glass Bell', P('fm', dict(pairs=[dict(cr=1, mr=3.5, i0=1.4, iv=1.2, itau=0.12, i1=0.08, amp=0.7, t60=3.5), dict(cr=2, mr=5, i0=0.5, itau=0.05, amp=0.2, t60=1.0)]), roots=(60, 108, 12), kind='decay', L=1.0, hold=0.2, t60=(4.5, 2.5), release=1.6, bright=None)),
    102: ('Bubbles', P('bubbles', {}, roots=(48, 96, 12), kind='oneshot', L=0.5, release=0.3, bright=None)),
    108: ('Water Kalimba', P('modal', dict(modes=[(1, 1, 1.6), (5.9, 0.18, 0.25), (10.3, 0.05, 0.1)], strike=0.05, hard=0.45, glide=None), roots=(48, 96, 12), kind='decay', L=0.7, hold=0.15, t60=(1.8, 1.0), release=0.7, bright=None)),
    112: ('Sparkle', P('modal', dict(modes=[(1, 1, 1.0), (2.0, 0.5, 0.6), (3.0, 0.3, 0.4), (4.17, 0.2, 0.3)], strike=0.02, hard=0.9), roots=(72, 108, 12), kind='decay', L=0.6, hold=0.1, t60=(1.4, 0.8), release=1.0, bright=None)),
}
