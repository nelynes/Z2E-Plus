import zipfile, os, re, sys
# usage: python3 build14.py <base.apk> <game_folder> <out_unsigned.apk>
base,game,out=sys.argv[1:4]
zin=zipfile.ZipFile(base); zout=zipfile.ZipFile(out,'w')
for i in zin.infolist():
    if i.filename.startswith('META-INF/'): continue
    ni=zipfile.ZipInfo(i.filename,date_time=(1981,1,1,1,1,0)); ni.compress_type=i.compress_type; ni.external_attr=i.external_attr
    zout.writestr(ni,zin.read(i.filename))
def add(path,arc):
    ni=zipfile.ZipInfo(arc,date_time=(1981,1,1,1,1,0)); ni.compress_type=zipfile.ZIP_DEFLATED
    zout.writestr(ni,open(path,'rb').read())
add(game+'/data.win','assets/game.droid'); n=0
for root,dirs,files in os.walk(game):
    for f in files:
        rel=os.path.relpath(os.path.join(root,f),game).replace(os.sep,'/')
        if rel in('data.win','options.ini') or rel.lower().endswith(('.exe','.dll')): continue
        add(os.path.join(root,f),'assets/'+rel); n+=1
zout.close(); print('built',out,n)
