"""Reads a SoundFont written by sf2write (Console Bank 1 or 2) back into a Bank, sample for sample and generator for
generator, so a new bank can keep every preset of an older one exactly and add its own (expand.py)."""
import struct
import numpy as np
from sf2write import Bank


def _chunks(data, off, end):
    out = []
    while off + 8 <= end:
        cid = data[off:off + 4].decode('latin1'); size = struct.unpack('<I', data[off + 4:off + 8])[0]
        out.append((cid, off + 8, size)); off += 8 + size + (size & 1)
    return out


def load(path):
    """(Bank, INFO dict) of the SoundFont at [path]."""
    f = open(path, 'rb').read()
    info = {}; pd = {}; smpl = None
    for cid, o, s in _chunks(f, 12, len(f)):
        if cid != 'LIST': continue
        kind = f[o:o + 4].decode()
        for c, oo, ss in _chunks(f, o + 4, o + s):
            if kind == 'INFO' and c not in ('ifil', 'isng'): info[c] = f[oo:oo + ss].split(b'\0')[0].decode('latin1')
            elif kind == 'sdta' and c == 'smpl': smpl = np.frombuffer(f[oo:oo + ss], '<i2')
            elif kind == 'pdta': pd[c] = (oo, ss)

    def recs(name, size, fmt):
        o, s = pd[name]
        return [struct.unpack(fmt, f[o + i * size:o + (i + 1) * size]) for i in range(s // size)]

    phdr = recs('phdr', 38, '<20sHHHIII'); pbag = recs('pbag', 4, '<HH')
    inst = recs('inst', 22, '<20sH'); ibag = recs('ibag', 4, '<HH')
    shdr = recs('shdr', 46, '<20sIIIIIBbHH')
    o, s = pd['igen']; igen_raw = f[o:o + s]
    o, s = pd['pgen']; pgen_raw = f[o:o + s]
    nm = lambda b: b.split(b'\0')[0].decode('latin1')

    def gen(raw, k):
        op = struct.unpack('<H', raw[4 * k:4 * k + 2])[0]
        if op in (43, 44): return op, tuple(raw[4 * k + 2:4 * k + 4])
        if op in (53, 41): return op, struct.unpack('<H', raw[4 * k + 2:4 * k + 4])[0]
        return op, struct.unpack('<h', raw[4 * k + 2:4 * k + 4])[0]

    b = Bank()
    for n, st, en, ls, le, rate, root, corr, link, typ in shdr[:-1]:
        b.samples.append((nm(n), smpl[st:en].astype('<i2'), ls - st, le - st, rate, root, corr))
    for i in range(len(inst) - 1):
        n, b0 = inst[i]; b1 = inst[i + 1][1]
        zones = [[gen(igen_raw, k) for k in range(ibag[z][0], ibag[z + 1][0])] for z in range(b0, b1)]
        b.instruments.append((nm(n), zones))
    for i in range(len(phdr) - 1):
        n, prog, bank, b0, _, _, _ = phdr[i]
        ii = [v for z in range(b0, phdr[i + 1][3]) for op, v in [gen(pgen_raw, k) for k in range(pbag[z][0], pbag[z + 1][0])] if op == 41]
        b.presets.append((nm(n), bank, prog, ii[0]))
    return b, info
