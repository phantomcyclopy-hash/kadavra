"""Reads a SoundFont's structure (INFO, presets, instruments, sample headers) into a JSON file in the temp folder."""
import struct, sys, json, os, tempfile
f=open(sys.argv[1],'rb').read()
def chunks(data, off, end):
    out=[]
    while off+8<=end:
        cid=data[off:off+4].decode('latin1'); size=struct.unpack('<I',data[off+4:off+8])[0]
        out.append((cid, off+8, size)); off+=8+size+(size&1)
    return out
top=chunks(f,12,len(f))
info={}; pd={}; smpl=None
for cid,o,s in top:
    if cid=='LIST':
        kind=f[o:o+4].decode()
        for c,oo,ss in chunks(f,o+4,o+s):
            if kind=='INFO': info[c]=f[oo:oo+ss].split(b'\0')[0].decode('latin1','replace')
            elif kind=='sdta' and c=='smpl': smpl=(oo,ss)
            elif kind=='pdta': pd[c]=(oo,ss)
def recs(name,size,fmt):
    o,s=pd[name]; n=s//size
    return [struct.unpack(fmt,f[o+i*size:o+(i+1)*size]) for i in range(n)]
phdr=recs('phdr',38,'<20sHHHIII'); pbag=recs('pbag',4,'<HH'); pgen=recs('pgen',4,'<Hh')
inst=recs('inst',22,'<20sH'); ibag=recs('ibag',4,'<HH'); igen=recs('igen',4,'<Hh')
shdr=recs('shdr',46,'<20sIIIIIBbHH')
nm=lambda b:b.split(b'\0')[0].decode('latin1','replace')
def gens(bags,genl,i0,i1):
    zones=[]
    for b in range(i0,i1):
        g0=bags[b][0]; g1=bags[b+1][0]
        z={}
        for k in range(g0,g1):
            op,amt=genl[k]
            if op in (43,44): z[op]=(amt&0xff, (amt>>8)&0xff)
            else: z[op]=amt
        zones.append(z)
    return zones
out={'info':info,'smpl_bytes':smpl[1],'presets':[], 'instruments':[], 'samples':[]}
for i in range(len(phdr)-1):
    n,prog,bank,b0,_,_,_=phdr[i]; b1=phdr[i+1][3]
    out['presets'].append({'name':nm(n),'bank':bank,'prog':prog,'zones':gens(pbag,pgen,b0,b1)})
for i in range(len(inst)-1):
    n,b0=inst[i]; b1=inst[i+1][1]
    out['instruments'].append({'name':nm(n),'zones':gens(ibag,igen,b0,b1)})
for s in shdr[:-1]:
    n,st,en,ls,le,rate,root,corr,link,typ=s
    out['samples'].append({'name':nm(n),'start':st,'end':en,'ls':ls,'le':le,'rate':rate,'root':root,'corr':corr,'type':typ})
json.dump(out,open(os.path.join(tempfile.gettempdir(),'sf2parsed.json'),'w'))
print(info); print('presets',len(out['presets']),'instruments',len(out['instruments']),'samples',len(out['samples']),'smpl MB',smpl[1]/1e6)
