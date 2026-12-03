"""Writes a SoundFont 2.01 bank: presets of one instrument each; instrument zones with key range, tuning, volume
envelope, attenuation, exclusive class, loop mode and root (the generators Kadavra's player reads)."""
import struct
import numpy as np

GEN = dict(keyRange=43, velRange=44, fineTune=52, coarseTune=51, attack=34, hold=35, decay=36, sustain=37, release=38,
           attenuation=48, exclusive=57, sampleModes=54, rootKey=58, sampleID=53, instrument=41, pan=17)


def tc(sec):
    return int(round(1200 * np.log2(max(sec, 0.001)))) if sec and sec > 0.001 else -12000


def _chunk(cid, data):
    pad = b'\0' if len(data) & 1 else b''
    return cid.encode() + struct.pack('<I', len(data)) + data + pad


def _list(kind, chunks):
    body = kind.encode() + b''.join(chunks)
    return b'LIST' + struct.pack('<I', len(body)) + body


def _zstr(s):
    b = s.encode('latin1', 'replace') + b'\0'
    return b + (b'\0' if len(b) & 1 else b'')


class Bank:
    def __init__(self):
        self.samples = []      # (name, int16 array, loop_start, loop_end, rate, root, corr)
        self.instruments = []  # (name, [zone gens (list of (op, value))])
        self.presets = []      # (name, bank, program, instrument index)

    def add_sample(self, name, x, ls, le, rate, root, corr=0):
        pcm = np.clip(np.round(x * 32767), -32768, 32767).astype('<i2')
        self.samples.append((name[:19], pcm, int(ls), int(le), int(rate), int(root), int(corr)))
        return len(self.samples) - 1

    def add_instrument(self, name, zones):
        self.instruments.append((name[:19], zones)); return len(self.instruments) - 1

    def add_preset(self, name, bank, program, inst):
        self.presets.append((name[:19], bank, program, inst))

    def write(self, path, info):
        # sample data: each sample followed by 46 zero samples
        smpl = bytearray(); hdrs = []
        for name, pcm, ls, le, rate, root, corr in self.samples:
            start = len(smpl) // 2
            smpl += pcm.tobytes(); smpl += b'\0' * 92
            end = start + len(pcm)
            hdrs.append((name, start, end, start + ls, start + le, rate, root, corr))
        shdr = b''.join(struct.pack('<20sIIIIIBbHH', n.encode('latin1')[:20], s, e, a, b, r, ro, c, 0, 1) for n, s, e, a, b, r, ro, c in hdrs)
        shdr += struct.pack('<20sIIIIIBbHH', b'EOS', 0, 0, 0, 0, 0, 0, 0, 0, 0)

        def gens_bytes(gens):
            order = sorted(gens, key=lambda g: (0 if g[0] == 43 else 1 if g[0] == 44 else 3 if g[0] in (53, 41) else 2))
            out = b''
            for op, v in order:
                if op in (43, 44):
                    out += struct.pack('<HBB', op, v[0], v[1])
                elif op in (53, 41):
                    out += struct.pack('<HH', op, v)
                else:
                    out += struct.pack('<Hh', op, int(v))
            return out, len(order)

        inst = b''; ibag = b''; igen = b''; bi = gi = 0
        for name, zones in self.instruments:
            inst += struct.pack('<20sH', name.encode('latin1')[:20], bi)
            for z in zones:
                ibag += struct.pack('<HH', gi, 0)
                b, n = gens_bytes(z); igen += b; gi += n; bi += 1
        inst += struct.pack('<20sH', b'EOI', bi); ibag += struct.pack('<HH', gi, 0); igen += struct.pack('<HH', 0, 0)

        phdr = b''; pbag = b''; pgen = b''; bi = gi = 0
        for name, bank, prog, ii in sorted(self.presets, key=lambda p: (p[1], p[2])):
            phdr += struct.pack('<20sHHHIII', name.encode('latin1')[:20], prog, bank, bi, 0, 0, 0)
            pbag += struct.pack('<HH', gi, 0); pgen += struct.pack('<HH', 41, ii); gi += 1; bi += 1
        phdr += struct.pack('<20sHHHIII', b'EOP', 0, 0, bi, 0, 0, 0); pbag += struct.pack('<HH', gi, 0); pgen += struct.pack('<HH', 0, 0)
        mod_term = b'\0' * 10

        infochunks = [_chunk('ifil', struct.pack('<HH', 2, 1)), _chunk('isng', _zstr('EMU8000'))]
        for k in ('INAM', 'ICRD', 'IENG', 'IPRD', 'ICOP', 'ICMT', 'ISFT'):
            if k in info: infochunks.append(_chunk(k, _zstr(info[k])))
        pdta = [_chunk('phdr', phdr), _chunk('pbag', pbag), _chunk('pmod', mod_term), _chunk('pgen', pgen),
                _chunk('inst', inst), _chunk('ibag', ibag), _chunk('imod', mod_term), _chunk('igen', igen), _chunk('shdr', shdr)]
        body = b'sfbk' + _list('INFO', infochunks) + _list('sdta', [_chunk('smpl', bytes(smpl))]) + _list('pdta', pdta)
        with open(path, 'wb') as f:
            f.write(b'RIFF' + struct.pack('<I', len(body)) + body)
        return len(smpl)
