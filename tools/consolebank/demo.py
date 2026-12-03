"""Renders a demo of the Console Bank: a bossa nova, a Frutiger Aero piece and a tour of the General MIDI families.
Usage: python3 -I demo.py bank.sf2 out.wav"""
import os, sys
HERE = os.path.dirname(os.path.abspath(__file__)); sys.path.insert(0, HERE)
import numpy as np
from scipy.signal import fftconvolve, butter, lfilter
import sf2play as P

RATE = 44100
rng = np.random.default_rng(5)
ev = []


def add(t, b, prog, key, vel, dur, pan=0.0):
    ev.append((t + rng.uniform(0, 0.006), b, prog, key, int(np.clip(vel + rng.integers(-5, 6), 1, 127)), dur, pan))


# ---------------------------------------------------------------- 1. bossa nova
BPM = 132; B = 60 / BPM; T0 = 0.0
chords = [('Dm9', 38, (53, 57, 60, 64)), ('G13', 43, (53, 59, 64, 65)), ('Cmaj9', 36, (52, 55, 59, 62)), ('A7b13', 45, (55, 61, 65, 67)),
          ('Dm9', 38, (53, 57, 60, 64)), ('G13', 43, (53, 59, 64, 65)), ('Cmaj9', 36, (52, 55, 59, 62)), ('Cmaj9', 36, (52, 55, 59, 62))]
comp = [0, 1.5, 3.0, 5.0, 6.5]          # the guitar's syncopated chords over two bars (beats)
clave = [0, 1.5, 3.0, 5.0, 6.0]         # cross-stick
for bar, (_, root, voic) in enumerate(chords):
    s = T0 + bar * 4 * B
    fifth = root + 7
    for bt, k, d in ((0, root, 1.4), (1.5, root, 0.45), (2, fifth, 1.4), (3.5, fifth, 0.45)):
        add(s + bt * B, 1, 32, k, 92, d * B, -0.1)              # upright: dotted quarter + eighth
    for bt in comp:
        if (bar % 2) * 4 <= bt < (bar % 2) * 4 + 4:
            for i, n in enumerate(voic): add(s + (bt - (bar % 2) * 4) * B + i * 0.008, 1, 24, n, 70, 0.9 * B, 0.3)
        if bar % 2 == 0: pass
    for e in range(8):
        add(s + e * 0.5 * B, 128, 1, 42, 52 if e % 2 else 66, 0.2, 0.25)   # soft hat / brush
        add(s + e * 0.5 * B, 128, 1, 82, 40 if e % 2 else 55, 0.2, -0.3)   # shaker
    for bt in (0, 1.5, 2, 3.5): add(s + bt * B, 128, 1, 36, 70, 0.3, 0)
    for bt in clave:
        if (bar % 2) * 4 <= bt < (bar % 2) * 4 + 4: add(s + (bt - (bar % 2) * 4) * B, 128, 1, 37, 85, 0.2, 0.1)
    if bar >= 4:
        for n in voic[1:]: add(s, 1, 4, n + 12, 50, 3.6 * B, -0.3)          # glossy EP pad, second half
mel = [(0, 76, 1.5), (1.5, 74, .5), (2, 72, 1), (3, 69, 1), (4, 71, 2.5), (6.5, 72, .5), (7, 74, 1),
       (8, 76, 1.5), (9.5, 79, .5), (10, 77, 2), (12, 76, 1), (13, 73, 1), (14, 72, 2),
       (16, 74, 1.5), (17.5, 76, .5), (18, 77, 1), (19, 76, 1), (20, 74, 2.5), (22.5, 72, .5), (23, 71, 1),
       (24, 72, 3), (27, 71, .5), (27.5, 72, 4)]
for bt, k, d in mel: add(T0 + bt * B, 1, 73, k, 96, d * B * 0.95, -0.15)
for bt, k in ((6, 84), (6.5, 83), (7, 79), (14, 81), (14.5, 79), (15, 76), (30, 84), (30.5, 79)):
    add(T0 + bt * B, 0, 11, k, 80, 0.8 * B, 0.4)                          # vibes answers
END1 = T0 + 32 * B + 1.5

# ---------------------------------------------------------------- 2. Frutiger Aero
BPM2 = 108; B2 = 60 / BPM2; T1 = END1 + 0.5
prog2 = [(41, (57, 60, 64, 67, 71)), (43, (55, 59, 62, 64, 69)), (40, (55, 59, 62, 67, 71)), (45, (55, 60, 64, 67, 71))] * 2
for bar, (root, voic) in enumerate(prog2):
    s = T1 + bar * 4 * B2
    for n in voic[:4]: add(s, 1, 88, n, 70, 3.9 * B2, -0.2)               # aero pad
    if bar >= 2:
        for n in (voic[2] + 12, voic[4] + 12): add(s, 1, 89, n, 55, 3.9 * B2, 0.2)  # sky choir
    for e in range(8):                                                     # glossy EP arpeggio
        add(s + e * 0.5 * B2, 1, 4, voic[[0, 2, 4, 3, 1, 3, 4, 2][e]] + 12, 78, 0.45 * B2, 0.35)
    for bt, d in ((0, 1.4), (1.5, 0.4), (2.5, 1.4)): add(s + bt * B2, 0, 39, root - 12 + 12 * (bt == 1.5), 92, d * B2, 0)
    for bt in (0, 2.5): add(s + bt * B2, 128, 2, 36, 100, 0.3, 0)
    for bt in (1, 3): add(s + bt * B2, 128, 2, 38, 92, 0.3, 0)
    for e in range(8): add(s + e * 0.5 * B2, 128, 2, 42, 70 if e % 2 else 85, 0.1, 0.3)
    if bar % 2 == 1:
        add(s + 3.5 * B2, 128, 2, 76, 80, 0.2, -0.4); add(s + 3.75 * B2, 128, 2, 77, 80, 0.2, 0.4)
    if bar in (3, 7): add(s + 3 * B2, 1, 102, 84, 90, 0.3, 0.5)            # bubbles
    if bar == 4: add(s, 128, 2, 49, 90, 2.0, 0)
bell = [(0, 79), (1.5, 76), (2, 72), (4, 74), (5.5, 76), (6, 71), (8, 72), (9.5, 76), (10, 79), (12, 81), (13.5, 79), (14, 76)]
for bt, k in bell:
    add(T1 + 16 * B2 + bt * B2, 1, 98, k + 12, 88, 1.2 * B2, -0.1)
    add(T1 + bt * B2, 1, 108, k, 84, 0.9 * B2, 0.15)                     # water kalimba
END2 = T1 + 32 * B2 + 1.5

# ---------------------------------------------------------------- 3. a tour of the families
tour = [(0, 0, 'piano'), (0, 4, 'e.piano'), (0, 11, 'vibes'), (0, 12, 'marimba'), (0, 16, 'organ'), (0, 21, 'accordion'),
        (0, 24, 'nylon'), (0, 26, 'jazz guitar'), (0, 33, 'bass'), (0, 40, 'violin'), (0, 48, 'strings'), (0, 52, 'choir'),
        (0, 56, 'trumpet'), (0, 60, 'horn'), (0, 66, 'tenor sax'), (0, 71, 'clarinet'), (0, 73, 'flute'), (0, 79, 'ocarina'),
        (0, 80, 'square'), (0, 89, 'warm pad'), (0, 46, 'harp'), (0, 108, 'kalimba'), (0, 114, 'steel drums'), (1, 112, 'sparkle')]
phrase = [(0, 0, .45), (.5, 4, .45), (1, 7, .45), (1.5, 12, 1.0), (1.5, 4, 1.0), (1.5, 7, 1.0)]
T2 = END2 + 0.5; step = 2.2
for i, (b, prog, _) in enumerate(tour):
    base = 48 if prog in (33,) else 60 if prog not in (40, 73, 79, 71, 56, 108, 112) else 67 if prog != 33 else 36
    for dt, k, d in phrase: add(T2 + i * step + dt * 0.5, b, prog, base + k, 92, d * 0.5 + 0.25, 0)
END3 = T2 + len(tour) * step + 1.5

bank = P.Bank(sys.argv[1])
mix = P.render(bank, ev, END3 + 1.0, RATE)
# light room so the demo sounds like a song (the bank itself is dry)
t = np.arange(int(1.6 * RATE)) / RATE; b, a = butter(2, 5000 / (RATE / 2))
ir = [lfilter(b, a, rng.standard_normal(len(t)) * np.exp(-6.9 * t / 1.4)) for _ in range(2)]
wet = np.stack([fftconvolve(mix[i], ir[i])[:mix.shape[1]] for i in range(2)])
wet *= 0.18 * np.abs(mix).max() / (np.abs(wet).max() + 1e-12)
out = mix + wet; out = out / np.abs(out).max() * 0.89
out.T.astype('<f4').tofile(sys.argv[2] + '.f32')
print('seconds', round(out.shape[1] / RATE, 1), 'sections at', 0, round(T1, 1), round(T2, 1))
