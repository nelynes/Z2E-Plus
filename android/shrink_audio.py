# usage: python3 shrink_audio.py <game_dir> <out_dir> <tmp_dir> [--ogg-q Q] [--recompress-ogg]
# Converts embedded WAV entries in audiogroup*.dat to Ogg Vorbis and flips their
# SOND flags in data.win from 0x65 (embedded) to 0x66 (compressed). Optional:
# re-encode existing Ogg entries when that saves at least 25%.
import struct,sys,os,subprocess,shutil,concurrent.futures as cf
args=sys.argv[1:]; game,out,tmp=args[:3]
q=args[args.index('--ogg-q')+1] if '--ogg-q' in args else '4'
reogg='--recompress-ogg' in args
os.makedirs(out,exist_ok=True); os.makedirs(tmp,exist_ok=True)
def chunks(d):
    p=8; ch={}
    while p<len(d):
        n=d[p:p+4].decode(); l=struct.unpack_from('<I',d,p+4)[0]; ch[n]=(p+8,l); p+=8+l
    return ch
def enc(job):
    key,data,src_ext=job
    i=os.path.join(tmp,key+src_ext); o=os.path.join(tmp,key+'.out.ogg')
    open(i,'wb').write(data)
    r=subprocess.run(['ffmpeg','-v','error','-y','-i',i,'-map_metadata','-1','-c:a','libvorbis','-q:a',q,o],capture_output=True)
    if r.returncode: return key,None,r.stderr.decode()[-300:]
    nd=open(o,'rb').read(); os.remove(i); os.remove(o); return key,nd,None
dw=bytearray(open(os.path.join(game,'data.win'),'rb').read()); dch=chunks(dw)
def s(ptr):
    L=struct.unpack_from('<I',dw,ptr-4)[0]; return dw[ptr:ptr+L].decode('utf8','replace')
so,_=dch['SOND']; nsnd=struct.unpack_from('<I',dw,so)[0]
snd={}  # (group,audioid) -> (entry_offset, flags, name)
for k in range(nsnd):
    e=struct.unpack_from('<I',dw,so+4+4*k)[0]
    name,flags,typ,fil,eff,vol,pit,grp,aid=struct.unpack_from('<IIIIIffii',dw,e)
    snd[(grp,aid)]=(e,flags,s(name))
report=[]
for g in (1,):
    fn=os.path.join(game,'audiogroup%d.dat'%g)
    d=open(fn,'rb').read(); ch=chunks(d); ao,al=ch['AUDO']; n=struct.unpack_from('<I',d,ao)[0]
    entries=[]
    for k in range(n):
        e=struct.unpack_from('<I',d,ao+4+4*k)[0]; L=struct.unpack_from('<I',d,e)[0]; entries.append(d[e+4:e+4+L])
    jobs=[]
    for k,data in enumerate(entries):
        if data[:4]==b'RIFF': jobs.append(('g%d_%d'%(g,k),data,'.wav'))
        elif reogg and data[:4]==b'OggS': jobs.append(('g%d_%d'%(g,k),data,'.ogg'))
    new=list(entries); conv=0
    with cf.ThreadPoolExecutor(4) as ex:
        for key,nd,err in ex.map(enc,jobs):
            k=int(key.split('_')[1]); old=entries[k]
            if err: print('FAIL',key,err); continue
            if old[:4]==b'OggS' and len(nd)>len(old)*0.75: continue
            if old[:4]==b'RIFF':
                info=snd.get((g,k))
                if not info: print('no SOND for',key); continue
                e,flags,name=info
                if flags&3!=1: print('unexpected flags',key,hex(flags)); continue
                struct.pack_into('<I',dw,e+4,(flags&~3)|2)
            new[k]=nd; conv+=1
    # rebuild FORM/AUDO
    body=bytearray(struct.pack('<I',n)); offs_pos=len(body); body+=b'\0'*(4*n)
    base=ao  # absolute offset of AUDO payload in the new file equals old (same header layout)
    for k,data in enumerate(new):
        while len(body)%4: body+=b'\0'
        struct.pack_into('<I',body,offs_pos+4*k,base+len(body)); body+=struct.pack('<I',len(data))+data
    while len(body)%4: body+=b'\0'
    assert ao==16 and len(ch)==1, (ao,ch.keys())
    outd=b'FORM'+struct.pack('<I',len(body)+8)+b'AUDO'+struct.pack('<I',len(body))+body
    open(os.path.join(out,'audiogroup%d.dat'%g),'wb').write(outd)
    report.append('audiogroup%d: %d converted, %.1f MB -> %.1f MB'%(g,conv,len(d)/1e6,len(outd)/1e6))
open(os.path.join(out,'data.win'),'wb').write(dw)
for name in os.listdir(game):
    src=os.path.join(game,name)
    if name in('data.win','audiogroup1.dat') or name.lower().endswith(('.exe','.dll')): continue
    dst=os.path.join(out,name)
    if os.path.isdir(src):
        if not os.path.exists(dst): shutil.copytree(src,dst)
    else: shutil.copy2(src,dst)
print('\n'.join(report))
