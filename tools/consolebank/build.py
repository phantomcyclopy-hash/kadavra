"""Builds the Kadavra Console Bank (.sf2) and a report comparing it with the reference profile.
Usage: python3 -I build.py out.sf2 [report.json] [--only 0,4,24]"""
import os, sys, json, time
HERE = os.path.dirname(os.path.abspath(__file__)); sys.path.insert(0, HERE)
import numpy as np
from dsp import SR, mtof, lp, hp, norm, centroid_rel, find_loop, crossfade_loop, fade_out
import engines as E, sources as S, drums as D, vsco as V
from programs import GM, EXTRA
from sf2write import Bank, GEN, tc

GM_NAMES = ["Grand Piano", "Bright Piano", "Electric Grand", "Honky-tonk", "E.Piano 1", "E.Piano 2", "Harpsichord", "Clavinet",
            "Celesta", "Glockenspiel", "Music Box", "Vibraphone", "Marimba", "Xylophone", "Tubular Bells", "Santur",
            "Drawbar Organ", "Perc. Organ", "Rock Organ", "Church Organ", "Reed Organ", "Accordion", "Harmonica", "Bandoneon",
            "Nylon Guitar", "Steel Guitar", "Jazz Guitar", "Clean Guitar", "Muted Guitar", "Overdrive Gt", "Distortion Gt", "Gt Harmonics",
            "Acoustic Bass", "Fingered Bass", "Picked Bass", "Fretless Bass", "Slap Bass 1", "Slap Bass 2", "Synth Bass 1", "Synth Bass 2",
            "Violin", "Viola", "Cello", "Contrabass", "Tremolo Str", "Pizzicato Str", "Harp", "Timpani",
            "Strings", "Slow Strings", "Syn Strings 1", "Syn Strings 2", "Choir Aahs", "Voice Oohs", "Synth Voice", "Orchestra Hit",
            "Trumpet", "Trombone", "Tuba", "Muted Trumpet", "French Horn", "Brass", "Synth Brass 1", "Synth Brass 2",
            "Soprano Sax", "Alto Sax", "Tenor Sax", "Baritone Sax", "Oboe", "English Horn", "Bassoon", "Clarinet",
            "Piccolo", "Flute", "Recorder", "Pan Flute", "Bottle Blow", "Shakuhachi", "Whistle", "Ocarina",
            "Square Lead", "Saw Lead", "Calliope", "Chiff Lead", "Charang", "Voice Lead", "Fifths", "Bass & Lead",
            "New Age Pad", "Warm Pad", "Polysynth", "Choir Pad", "Bowed Pad", "Metal Pad", "Halo Pad", "Sweep Pad",
            "Ice Rain", "Soundtrack", "Crystal", "Atmosphere", "Brightness", "Goblins", "Echo Drops", "Star Theme",
            "Sitar", "Banjo", "Shamisen", "Koto", "Kalimba", "Bagpipe", "Fiddle", "Shanai",
            "Tinkle Bell", "Agogo", "Steel Drums", "Woodblock", "Taiko", "Melodic Tom", "Synth Drum", "Reverse Cymbal",
            "Fret Noise", "Breath Noise", "Seashore", "Bird Tweet", "Telephone", "Helicopter", "Applause", "Gunshot"]

REF = {(r['bank'], r['prog']): r for r in json.load(open(os.path.join(HERE, 'reference_profile.json')))}
TARGET_DB = -18.0      # short-term (50 ms) loudness of a note at its loudest, after attenuation


def st_peak_db(y, rate):
    w = max(1, int(0.05 * rate)); y = y[:int(0.8 * rate)]
    if len(y) <= w: return 20 * np.log10(np.sqrt(np.mean(y ** 2)) + 1e-9)
    st = np.sqrt(np.convolve(y ** 2, np.ones(w) / w, 'valid'))
    return float(20 * np.log10(st.max() + 1e-9))


CORE = {0, 4, 5, 11, 12, 24, 25, 26, 32, 33, 35, 40, 42, 46, 48, 52, 56, 65, 66, 71, 73}


def moving(p):
    """Whether a held sound changes over time (vibrato, chorus, tremolo): its loop must be long."""
    return bool(p.get('vib') or p.get('trem') or p.get('chorus') or p.get('breath')
                or any(o.get('voices', 1) > 1 or o.get('det') for o in p.get('osc', [])) or p.get('voices', 1) > 1
                or any(q.get('det') for q in p.get('pairs', [])))


def sized(spec, prog=None, bank=0):
    """The sample budget: render only what the loop needs (the bank stays small, like the console's)."""
    spec = dict(spec); p = spec['p']
    if spec['eng'] == 'vsco' or p.get('keep'):
        # 0.82.0: recorded orchestral notes (and the rings) keep their natural start; a held one loops over [loop] s
        if spec['kind'] == 'sus': spec['L'] = spec['ls'] + p.get('loop', 0.6) + 0.02
        return spec
    if spec['kind'] == 'sus' and not spec.get('sweep') and not spec.get('aqua'):
        # how long the sound keeps changing before it can loop
        need = 0.12
        if p.get('chiff'): need = max(need, 0.15)
        if p.get('fc_env'): need = max(need, 4 * p.get('fc_tau', 0.2) + 0.05)
        if spec['eng'] == 'fm': need = max(need, 4 * max(q.get('itau', 0.3) for q in p['pairs']) + 0.05)
        if p.get('perc') or p.get('decay_t60'): need = spec['ls']
        spec['ls'] = min(spec['ls'], need)
        if p.get('vib') and p['vib'][0] >= 2 and not (moving(dict(p, vib=None))):
            r = p['vib'][0]; loop = max(1, round(0.4 * r)) / r   # whole vibrato cycles
            spec['vib_loop'] = True
        else:
            loop = 0.45 if moving(p) else 0.12
        spec['L'] = min(spec['L'], spec['ls'] + loop + 0.02)
    elif spec['kind'] == 'oneshot' and spec['eng'] == 'drops':
        spec['L'] = min(spec['L'], 1.2)
    elif spec['kind'] == 'decay':
        spec['L'] = min(spec['L'], spec['hold'] + 0.28)
    if prog not in CORE and spec['roots'][2] == 12 and spec['eng'] not in ('piano', 'vcsl'):
        wide = prog in range(80, 104) or prog in (49, 50, 51, 53, 54, 55) or bank == 1 and prog in (88, 89)
        lo, hi, _ = spec['roots']; spec['roots'] = (lo, hi, 24 if wide else 18)
    return spec


def render(spec, root):
    f = mtof(root); eng = spec['eng']; p = spec['p']; v = spec['vel']; L = spec['L']
    if eng == 'piano':
        L = float(np.interp(root, [21, 60, 108], [2.2, 1.5, 0.8]))
        return S.piano_note(root, L, layer=spec.get('sal', 10))
    n = int(L * SR)
    if eng == 'vcsl': return S.vcsl_note(p['src'], root, L)
    if eng == 'vsco': return V.note(p['src'], root, L, layer=spec.get('layer', 0), n=spec.get('nl', 2))
    if eng in ('drops', 'bubbles'): return D.fx(eng, f)[:n]
    if eng == 'fx': return D.fx(p['kind'], f)[:n]
    return getattr(E, eng)(f, n, v, p)


def roots_of(spec):
    if spec['roots'] == 'src':      # 0.82.0: every recorded note of the source
        return V.roots(spec['p']['src']) if spec['eng'] == 'vsco' else list(range(21, 109, 3))
    lo, hi, every = spec['roots']
    rs = list(range(lo, hi + 1, every)) or [lo]
    if rs[-1] < hi - every // 2: rs.append(rs[-1] + every)
    return rs


def key_ranges(rs):
    out = []
    for i, r in enumerate(rs):
        a = 0 if i == 0 else (rs[i - 1] + r) // 2 + 1
        b = 127 if i == len(rs) - 1 else (r + rs[i + 1]) // 2
        out.append((a, b))
    return out


def cutoff_for(x, f0, target):
    """The console low-pass cutoff that brings x's centroid to target x f0 (None: x is already as dark)."""
    if target is None or centroid_rel(x, f0) <= target: return None
    a, b = 150.0, SR * 0.45
    for _ in range(16):
        c = np.sqrt(a * b)
        if centroid_rel(lp(x, c), f0) > target: b = c
        else: a = c
    return np.sqrt(a * b)


def flatten(x, hold):
    """Keeps the natural start up to [hold] s, then holds the level there (the envelope's decay does the rest)."""
    pw = np.sqrt(np.maximum(lp(x * x, 25, 2), 1e-12))
    h = min(int(hold * SR), len(x) - 1)
    g = np.ones_like(x)
    g[h:] = np.clip(pw[h] / pw[h:], 0, 8)
    ramp = min(int(0.04 * SR), len(x) - h)
    g[h:h + ramp] = 1 + (g[h:h + ramp] - 1) * np.linspace(0, 1, ramp)
    return x * g


def make_zone(spec, root, cut_mid, f_mid):
    """Renders one sample of a program: (signal, loop_start, loop_end, envelope dict)."""
    f = mtof(root)
    x = render(spec, root)
    x = hp(x, 18)
    if cut_mid:
        x = lp(x, min(SR * 0.45, cut_mid * (f / f_mid) ** 0.5))
    if spec.get('sweep'):
        ls = int(spec['ls'] * SR); Lp = len(x) - ls
        tt = np.arange(len(x)) / SR
        fc = f * (2.5 + 9 * (0.5 - 0.5 * np.cos(2 * np.pi * np.maximum(0, tt - spec['ls']) / (Lp / SR))))
        x = E._tv_lowpass(x, fc, 1.2)
    kind = spec['kind']
    env = dict(attack=spec['attack'], hold=0.0, decay=0.0, sustain_cb=0, release=spec['release'])
    if kind == 'oneshot':
        return fade_out(x, 0.02), None, env
    if kind == 'decay':
        x = flatten(x, spec['hold'])
        loopL = max(0.12, min(0.3, 0.3 * len(x) / SR))
        ls0 = len(x) / SR - loopL - 0.01
        lo_t, hi_t = spec['t60']
        t60 = float(np.interp(root, [36, 84], [lo_t, hi_t]))
        env.update(hold=spec['hold'], decay=t60 / 0.6, sustain_cb=1000)
        return x, dict(ls=ls0, le=ls0 + loopL, xf=loopL * 0.5, f0=f), env
    # sustained
    if spec.get('aqua'):  # vibraphone motor: tremolo baked, the loop holds whole cycles
        tt = np.arange(len(x)) / SR; x = x * (1 - 0.35 * (0.5 + 0.5 * np.sin(2 * np.pi * 5.0 * tt)))
    ls = spec['ls']; le = len(x) / SR - 0.01
    if spec.get('aqua'): le = ls + 0.4
    if spec.get('vib_loop'):
        r = spec['p']['vib'][0]; le = ls + max(1, round(0.4 * r)) / r
    return x, dict(ls=ls, le=le, xf=min(0.4 * (le - ls), 0.3, ls), f0=None if spec.get('sweep') else f), env


def loop_at(x, plan, rate):
    """Finds and crossfades the loop on the sample as stored (at its own rate): seamless at that rate."""
    if plan is None: return norm(x), 0, 0
    ls, le = find_loop(x, int(plan['ls'] * rate), int(plan['le'] * rate), plan['f0'], rate=rate)
    y = crossfade_loop(x, ls, le, int(plan['xf'] * rate))
    return norm(y), ls, le


def zone_rate(top_key, cut, f_mid, root):
    """Low zones are kept at a lower rate (the console did the same): nothing is lost under the console low-pass."""
    c = cut * (mtof(root) / f_mid) ** 0.5 if cut else None
    if top_key <= 59 and (c is None or c < 6500): return 16000
    if top_key <= 76 and (c is None or c < 9500): return 22050
    return SR


def downsample(y, ls, le, rate):
    from dsp import resample_to
    r = rate / SR
    z = resample_to(lp(y, rate * 0.45), SR, rate)
    return z, int(round(ls * r)), min(len(z), int(round(le * r)))


def program(bank, sf, prog, spec, name, shared, report):
    spec = sized(spec, prog, bank)
    ref = REF.get((0, prog)) if bank in (0, 1) else None
    if spec['release'] is None: spec = dict(spec, release=(ref['release'] if ref else 0.5))
    spec = dict(spec, release=min(spec['release'], 3.0))
    if spec['share'] is not None:
        zones_src = shared[spec['share']]
    else:
        rs = roots_of(spec)
        mid = min(rs, key=lambda r: abs(r - 60)); f_mid = mtof(mid)
        target = None
        if spec['bright'] is not None and ref:
            target = max(1.05, ref['centroid_rel'] * spec['bright'])
        # 0.82.0: velocity layers — each a full set of zones over its velocity range, rendered with its own settings (a
        # softer dynamic of a recording, a softer strike of an engine); the console low-pass is set on the loudest
        layers = spec.get('vlayers') or [dict(lo=1, hi=127, set={})]
        probe = render(dict(spec, **layers[-1]['set']), mid)
        cut = cutoff_for(hp(probe, 18), f_mid, target)
        zones_src = []
        # the loudest layer first: it is the program as it was, drawing the same random numbers (see REPLAY)
        for li in reversed(range(len(layers))):
            lay = layers[li]
            spl = dict(spec, **{k: v for k, v in lay['set'].items() if k not in ('vel_scale', 'dark')})
            if 'vel_scale' in lay['set']: spl['vel'] = spec['vel'] * lay['set']['vel_scale']
            cut_l = cut
            if 'dark' in lay['set']:
                # a softer strike is darker too: its own low-pass brings it to [dark] × the loud layer's brightness
                loud = centroid_rel(lp(hp(probe, 18), cut) if cut else hp(probe, 18), f_mid)
                cut_l = cutoff_for(hp(render(spl, mid), 18), f_mid, loud * lay['set']['dark']) or cut
            for r, (a, b) in zip(rs, key_ranges(rs)):
                x, plan, env = make_zone(spl, r, cut_l, f_mid)
                rate = zone_rate(b, cut, f_mid, r)
                if rate != SR: x = downsample(x, 0, 0, rate)[0]
                y, ls, le = loop_at(x, plan, rate)
                tag = f'{bank}{prog:03d}{name[:9]}{r}' if len(layers) == 1 else f'{bank}{prog:03d}{name[:7]}{r}v{li}'
                sid = sf.add_sample(tag, y, ls, le, rate, r)
                zones_src.append(dict(root=r, keys=(a, b), vel=(lay['lo'], lay['hi']), layer=li, sid=sid, env=env, y=y, looped=le > ls))
        shared[prog if bank == 0 else 1000 + prog] = zones_src
    # each layer balanced on its own middle note (the player's velocity curve does the rest), a softer layer 1.5 dB under
    # the next, so the step from layer to layer is small
    nl = 1 + max(z.get('layer', 0) for z in zones_src)
    atten = {}
    for li in range(nl):
        lz = [z for z in zones_src if z.get('layer', 0) == li]
        mzl = min(lz, key=lambda z: abs(z['root'] - 60))
        atten[li] = max(0.0, st_peak_db(mzl['y'], sf.samples[mzl['sid']][4]) - TARGET_DB - spec['gain_db'] + 1.5 * (nl - 1 - li))
    mz = min([z for z in zones_src if z.get('layer', 0) == nl - 1], key=lambda z: abs(z['root'] - 60))
    atten_db = atten[nl - 1]
    tunes = spec['tunes'] or (0,)
    zones = []
    for z in zones_src:
        for tu in tunes:
            env = dict(z['env'], attack=spec['attack'], release=spec['release'])
            g = [(GEN['keyRange'], z['keys'])]
            if nl > 1: g.append((GEN['velRange'], z['vel']))
            g += [(GEN['attack'], tc(env['attack'])), (GEN['release'], tc(env['release'])),
                 (GEN['attenuation'], int(round((atten[z.get('layer', 0)] + (3 if len(tunes) > 1 else 0)) * 10)))]
            if env['hold'] > 0: g.append((GEN['hold'], tc(env['hold'])))
            if env['decay'] > 0: g += [(GEN['decay'], tc(env['decay'])), (GEN['sustain'], env['sustain_cb'])]
            if tu: g.append((GEN['fineTune'], tu))
            if z['looped']: g.append((GEN['sampleModes'], 1))
            g.append((GEN['sampleID'], z['sid']))
            zones.append(g)
    ii = sf.add_instrument(name, zones)
    sf.add_preset(name, bank, prog, ii)
    if spec['share'] is None:
        rr = sf.samples[mz['sid']][4]
        crel = centroid_rel(mz['y'] if rr == SR else __import__('dsp').resample_to(mz['y'], rr, SR), mtof(mz['root']))
        report.append(dict(bank=bank, prog=prog, name=name, zones=len(zones_src), layers=nl, centroid_rel=round(crel, 2),
                           ref_centroid_rel=ref['centroid_rel'] if ref else None, atten_db=round(atten_db, 1),
                           kb=round(sum(sf.samples[z['sid']][1].size for z in zones_src) * 2 / 1024)))


def drum_rate(x):
    """A drum whose energy stays low is kept at a lower rate."""
    X = np.abs(np.fft.rfft(x[:16384])) ** 2; fr = np.fft.rfftfreq(min(len(x), 16384), 1 / SR)
    ro = fr[np.searchsorted(np.cumsum(X) / X.sum(), 0.995)]
    return 16000 if ro < 6500 else 22050 if ro < 9500 else SR


def kits(sf, report):
    made = {}
    for prog, (name, fn) in D.KITS.items():
        k = fn(); zones = []
        for key in sorted(k):
            x, gain = k[key]
            x = norm(hp(np.asarray(x, dtype=float), 20))
            h = hash(x[:2000].tobytes())
            if h not in made:
                rate = drum_rate(x)
                xs = x if rate == SR else downsample(x, 0, 0, rate)[0]
                made[h] = sf.add_sample(f'K{prog}_{key}', xs, 0, 0, rate, key)
            atten = max(0.0, st_peak_db(x, SR) - (TARGET_DB + 6) - gain)   # drums sit a little above the instruments
            g = [(GEN['keyRange'], (key, key)), (GEN['release'], tc(2.0)), (GEN['attenuation'], int(round(atten * 10)))]
            if key in D.EXCLUSIVE: g.append((GEN['exclusive'], D.EXCLUSIVE[key]))
            g.append((GEN['sampleID'], made[h]))
            zones.append(g)
        ii = sf.add_instrument(name, zones)
        sf.add_preset(name, 128, prog, ii)
        report.append(dict(bank=128, prog=prog, name=name, zones=len(zones)))
        for alias, target in D.ALIASES.items():
            if target == prog: sf.add_preset('Brushes', 128, alias, ii)


# 0.82.0: the random numbers each program starts from, recorded while building the Console Bank 1. The generator draws
# phases and noise from one stream, so a program added or changed would shift every program after it; starting each
# from its recorded state keeps the unchanged programs exactly as they were (new ones continue the stream).
REPLAY_FILE = os.path.join(HERE, 'rng_console1.json')
REPLAY = {}


def at_start(key):
    st = REPLAY.get(key)
    if st is not None: __import__('dsp').rng.bit_generator.state = st


def main():
    out = sys.argv[1]
    if os.path.exists(REPLAY_FILE) and '--no-replay' not in sys.argv:
        REPLAY.update(json.load(open(REPLAY_FILE)))
    rep_path = sys.argv[2] if len(sys.argv) > 2 and not sys.argv[2].startswith('--') else None
    only = None
    if '--only' in sys.argv: only = {int(x) for x in sys.argv[sys.argv.index('--only') + 1].split(',')}
    sf = Bank(); shared = {}; report = []; t0 = time.time()
    for prog in range(128):
        if only is not None and prog not in only and GM[prog]['share'] not in (only or ()): continue
        spec = GM[prog]
        if spec['share'] is not None and spec['share'] not in shared:
            at_start(f"0:{spec['share']}")
            program(0, sf, spec['share'], GM[spec['share']], GM_NAMES[spec['share']], shared, report)
        at_start(f'0:{prog}')
        program(0, sf, prog, spec, GM_NAMES[prog], shared, report)
        print(f'{prog:3d} {GM_NAMES[prog]:16s} {time.time() - t0:6.1f}s', flush=True)
    for prog, (name, spec) in EXTRA.items():
        if only is not None and prog not in only: continue
        at_start(f'1:{prog}')
        program(1, sf, prog, spec, name, shared, report)
        print(f'1:{prog:3d} {name:16s} {time.time() - t0:6.1f}s', flush=True)
    if only is None or 128 in only:
        at_start('kits')
        kits(sf, report)
    # keep the report's program list readable: the shared program 0 may have been added twice in --only runs
    info = dict(INAM='Kadavra Console Bank', IENG='Kadavra', IPRD='Kadavra', ISFT='Kadavra consolebank',
                ICRD=time.strftime('%Y-%m-%d'),
                ICOP='Synthesized sounds: CC0. Piano: Salamander Grand Piano V3 (c) Alexander Holm, CC-BY 3.0. Strings, brass, woodwinds, upright piano: VSCO 2 Community Edition (CC0). Mallets, harp, harpsichord, sax, kalimba, percussion: VCSL (CC0).',
                ICMT='Kadavra Console Bank 2: round, soft General MIDI bank with velocity layers, orchestral recordings, Kadavra voices (bank 1) and kits (128:0 Console, 128:1 Bossa, 128:2 Aero). Built by tools/consolebank.')
    size = sf.write(out, info)
    print('samples', len(sf.samples), 'smpl MB', round(size / 1e6, 2), 'file MB', round(os.path.getsize(out) / 1e6, 2))
    if rep_path: json.dump(report, open(rep_path, 'w'), indent=1)


if __name__ == '__main__':
    main()
