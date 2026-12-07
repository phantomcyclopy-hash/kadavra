"""A small SoundFont player that follows Kadavra's Sf2Instrument (zones by key and velocity, linear interpolation, loops,
the volume envelope, attenuation, exclusive classes), for demos and checks of the bank outside the app."""
import os, sys, json, subprocess
HERE = os.path.dirname(os.path.abspath(__file__)); sys.path.insert(0, HERE)
import numpy as np


class Bank:
    def __init__(self, path):
        subprocess.run([sys.executable, '-I', os.path.join(HERE, 'sf2read.py'), path], check=True, capture_output=True)
        d = json.load(open(os.path.join(__import__('tempfile').gettempdir(), 'sf2parsed.json')))
        raw = open(path, 'rb').read(); i = raw.find(b'smpl')
        self.pcm = np.frombuffer(raw[i + 8:i + 8 + d['smpl_bytes']], '<i2').astype(np.float64) / 32768
        self.d = d

    def zones(self, bank, prog, key, vel=100):
        p = next((p for p in self.d['presets'] if p['bank'] == bank and p['prog'] == prog), None)
        if p is None: return []
        out = []
        for pz in p['zones']:
            if '41' not in pz: continue
            for z in self.d['instruments'][pz['41']]['zones']:
                kr = z.get('43', [0, 127]); vr = z.get('44', [0, 127])
                if kr[0] <= key <= kr[1] and vr[0] <= vel <= vr[1] and '53' in z: out.append(z)
        return out


def tcs(v, default=-12000):
    return 2 ** ((v if v is not None else default) / 1200)


def render_note(bank, b, prog, key, vel, dur, rate=44100, tail=3.0):
    out = None
    for z in bank.zones(b, prog, key, vel):
        s = bank.d['samples'][z['53']]
        x = bank.pcm[s['start']:s['end']]
        ls, le = s['ls'] - s['start'], s['le'] - s['start']
        loop = (z.get('54', 0) & 1) and le > ls + 2
        tune = z.get('52', 0) + 100 * z.get('51', 0) + s['corr']
        step = 2 ** ((key - s['root']) / 12 + tune / 1200) * s['rate'] / rate
        n = int((dur + min(tail, tcs(z.get('38')) * 1.2 + 0.05)) * rate)
        pos = np.arange(n) * step
        if loop:
            L = le - ls
            pos = np.where(pos >= le, ls + np.mod(pos - ls, L), pos)
        else:
            n = min(n, int((len(x) - 1) / step)); pos = pos[:n]
        ip = pos.astype(int); fr = pos - ip
        nx = np.minimum(ip + 1, len(x) - 1)
        if loop: nx = np.where(nx >= le, nx - (le - ls), nx)
        y = x[ip] * (1 - fr) + x[nx] * fr
        # envelope (as Kadavra: linear attack, hold, exponential decay to sustain, exponential release)
        t = np.arange(len(y)) / rate
        att = tcs(z.get('34')); hold = tcs(z.get('35')); dec = tcs(z.get('36')); rel = tcs(z.get('38'))
        sus = 10 ** (-z.get('37', 0) / 200)
        e = np.where(t < att, t / att, 1.0)
        td = t - att - hold
        dec_env = sus + (1 - sus) * np.exp(np.log(1e-5) * np.maximum(td, 0) / max(dec, 1e-3))
        e = np.where(td > 0, dec_env, e)
        off = t >= dur
        if off.any():
            k = np.argmax(off); e0 = e[k]
            e = np.where(off, e0 * np.exp(np.log(1e-5) * (t - dur) / max(rel, 1e-3)), e)
        y = y * e * 10 ** (-z.get('48', 0) / 200) * (vel / 127) ** 1.6
        out = y if out is None else (np.pad(out, (0, max(0, len(y) - len(out)))) + np.pad(y, (0, max(0, len(out) - len(y)))))
    return out if out is not None else np.zeros(1)


def render(bank, events, seconds, rate=44100):
    """events: (time s, bank, program, key, velocity, duration s, pan -1..1)."""
    mix = np.zeros((2, int(seconds * rate)))
    for t0, b, prog, key, vel, dur, pan in events:
        y = render_note(bank, b, prog, key, vel, dur, rate)
        o = int(t0 * rate); y = y[:mix.shape[1] - o]
        mix[0, o:o + len(y)] += y * np.sqrt((1 - pan) / 2) * 1.41
        mix[1, o:o + len(y)] += y * np.sqrt((1 + pan) / 2) * 1.41
    return mix
