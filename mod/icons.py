import os
# Full-colour 24x24 spell icons for the quick spell slot. Run from android_build/zx.
from PIL import Image
N=24
PAL={'.':(0,0,0,0),'W':(252,252,252),'R':(228,40,16),'r':(150,16,8),'O':(252,140,40),'Y':(252,216,32),
 'y':(196,132,0),'G':(0,168,0),'g':(120,220,40),'N':(150,84,16),'n':(92,48,8),'P':(252,116,180),
 'p':(252,196,216),'S':(252,188,148),'B':(32,56,236),'C':(60,188,252),'K':(0,0,0),'H':(232,150,24),
 'L':(176,196,252),'V':(164,72,232)}
PAL={k:(v if len(v)==4 else v+(255,)) for k,v in PAL.items()}
ICONS={}
ICONS['PROTECT']="""

....rRRR........RRRr
...rRRRRR......RRRRRr
...rRRRRRR....RRRRRRr
...rRRRRRRR..RRRRRRRr
...rRRRRRRRrrRRRRRRRr
....rRRRRRWrrWRRRRRr
....rRRRRRRWWRRRRRRr
....rRRRRRWrrWRRRRRr
....rRRRRRRWWRRRRRRr
....rRRRRRWrrWRRRRRr
....rRRRRRRWWRRRRRRr
....rRRRRRWrrWRRRRRr
....rRRRRRRrrRRRRRRr
...nNNNNNNNYYNNNNNNNn
...nNNNNNNYnnYNNNNNNn
...nNNNNNNNYYNNNNNNNn
...rRRRRRRRRRRRRRRRRr
..rRRRRRRRRRRRRRRRRRRr
..rRRRRRRRRRRRRRRRRRRr
..rRRRRRRRR..RRRRRRRRr
..rRRRRRRR....RRRRRRRr
"""
ICONS['JUMP']="""
...................W
..................WW
.......GGGG......WW
.....GGGGGGG....WW
....GGGGGGGGG...WW
...GGG.HHSSSS..WW
...G...HSSKSS.WW
.......HSSSSSNN
........SSSSNNS
.yyyy..GGGGGGSS
yYYYYy.gGGGGGG
yYWWYySgGGGGG
yWWWWyNNNNNNN
yYWWYy.gGGGGGG
yYWWYy.GGGGGGGG
.yYYy..SSS..SSSS
..yy..SSS....SSSNN
.....NNN......NNNN
....NNN........NN
....NN
"""
ICONS['HEAL']="""


....PPPPP......PPPPP
...PRRRRRP....PRRRRRP
..PRRRRRRRP..PRRRRRRRP
..PRWWRRRRRPPRRRRRRRRP
..PRWWRRRRRRRRRRRRRRRP
..PRWRRRRRRRRRRRRRRRRP
..PRRRRRRRRRRRRRRRRRRP
..PRRRRRRRRRRRRRRRRRRP
...PRRRRRRRRRRRRRRRRP
....PRRRRRRRRRRRRRRP
.....PRRRRRRRRRRRRP
......PRRRRRRRRRRP
.......PRRRRRRRRP
........PRRRRRRP
.........PRRRRP
..........PRRP
...........PP
"""
ICONS['FAIRY']="""
..WW................WW
.WWWW..............WWWW
.WLWWW....HHHH....WWWLW
.WWLWWW..HHHHHH..WWWLWW
..WWLWWW.HSSSSH.WWWLWW
..WWWLWWWHSKSKHWWWLWWW
...WWWLWWHSSSSHWWLWWW
....WWWWWW.SS.WWWWWW
.....WWWWPPPPPPWWWW
......WWSPPPPPPSWW
.P.....S.PPPPPP.S
PYP...S..PPPPPP..S
.PN..S...PPPPPP
...NS...PPPPPPPP
........PPPPPPPP
.......PPPPPPPPPP
.......PPPPPPPPPP
.......pPpPPpPPpP
.........SS..SS
.........SS..SS
.........SS..SS
.........S....S
........RR....RR
"""
ICONS['FIRE']="""

....................R
...................RR
..........R.......RRR
.........RR......RRRR
........RRR....RRRORR
.......RROR..RRRROORR
......RROORRRRROOORR
....RRROORRRROOOOORR
...RRRROOOOOOOOOORR..R
..RRROOOOOOOOOOORRR.RR
..RROOOPPPPPOOOORRRRRR
.RRROOPPOOOPPOORRRORR
.RROOPPOOOOOPPORROORR
.RROOPOOPPPOOPOOOORR
.RROOPOOPOPPOPOOORR
.RROOPPOOOOPOPORRR
.RRROOPPPPPPOOORR
..RROOOOOOOOOORRR
..RRROOOOOOOORRR
...RRRROOOORRRR
....RRRRRRRRRR
......RRRRRR
"""
ICONS['REFLECT']="""

.rrrrrrrrrrrrr....Y
.rNNNNNNNNNNNr...YY
.rNNNNYYYNNNNr..YY
.rNNNNYYYNNNNr...YY
.rNNNNYYYNNNNr.W..YY
.rNYYYYYYYYYNr.....YY
.rNYYYYYYYYYNr....YY
.rNYYYYYYYYYNr.W.YY
.rNNNNYYYNNNNr..YY
.rNNNNYYYNNNNr...YY
.rNNNNYYYNNNNr.W..YY
.rNNNNYYYNNNNr.....YY
.rNNNNYYYNNNNr....YY
..rNNNYYYNNNr..W.YY
..rNNNYYYNNNr...YY
...rNNNNNNNr.....YY
....rNNNNNr.......YY
.....rNNNr.........YY
......rrr.........YY
.......r.........YY
"""
ICONS['THUNDER']="""


......YYYYYY
.....YYYYYY
....YYYYYY
...YYYYYY
..YYYYYYYYYY
.......YYYY.....YYYYYY
......YYYY.....YYYYYY
.....YYYY.....YYYYYY
....YYYY.....YYYYYY
...YYYY.....YYYYYYYYYY
..YYY............YYYY
..YY............YYYY
.Y.............YYYY
..............YYYY
.............YYYY
............YYY
............YY
...........Y
"""
ICONS['CUCCO']="""


..............RR.R
.............RRRRR
.............WWWWW
............WWWWWWW
............WWWKWWWYY
............WWWWWWWYYY
............WWWWWWR
..W.........WWWWWWR
.WW........WWWWWWW
.WWW.....WWWWWWWWW
.WWWWWWWWWWWWWWWWWW
.WWWWWWWWLLLLWWWWWW
..WWWWWWLLLLLLWWWWW
..WWWWWWWLLLLWWWWWW
...WWWWWWWWWWWWWWW
....WWWWWWWWWWWWW
......WWWWWWWWW
........Y....Y
........Y....Y
.......YYY..YYY
"""
ORDER=['PROTECT','JUMP','HEAL','FAIRY','FIRE','REFLECT','ENIGMA','THUNDER','SUMMON','CUCCO']
QM=["XX.","..X",".X.","...",".X."]
PLUS=[".X.","XXX",".X."]
def stamp(im,x,y,pat,c):
    for j,r in enumerate(pat):
        for i,ch in enumerate(r):
            if ch=='X' and 0<=x+i<N and 0<=y+j<N: im.putpixel((x+i,y+j),PAL[c])
def icon(name):
    im=Image.new('RGBA',(N,N),(0,0,0,0))
    if name in ICONS:
        rows=ICONS[name].strip('\n').split('\n') if False else ICONS[name].split('\n')[1:-1]
        assert len(rows)<=N and all(len(r)<=N for r in rows),(name,len(rows),[len(r) for r in rows])
        for y,r in enumerate(rows):
            for x,c in enumerate(r): im.putpixel((x,y),PAL[c])
    if name=='JUMP':
        for x,y in ((7,20),(12,20),(6,21),(11,21),(16,21),(5,22),(10,22),(15,22),(14,23),(9,23)): im.putpixel((x,y),PAL['C'])
    if name=='HEAL':
        stamp(im,1,1,PLUS,'g'); stamp(im,20,16,PLUS,'g'); stamp(im,1,17,PLUS,'G'); stamp(im,10,0,PLUS,'G'); stamp(im,20,1,PLUS,'g')
        im.putpixel((5,21),PAL['g']); im.putpixel((17,21),PAL['G']); im.putpixel((12,22),PAL['g'])
    if name=='THUNDER':
        px=im.load()
        for y in range(N-1):
            for x in range(N):
                if px[x,y]==PAL['Y'] and px[x,y+1][3]==0: px[x,y]=PAL['O']
    if name=='ENIGMA':
        for y in range(N):
            for x in range(N):
                dx=abs(x-11.5); dy=abs(y-11.5); v=dx**0.5+dy**0.5
                if v<=10.5**0.5 or dx+dy<=4.5: im.putpixel((x,y),PAL['Y'])
                if v<=5.5**0.5 or dx+dy<=2.5: im.putpixel((x,y),PAL['W'])
        stamp(im,2,2,QM,'C'); stamp(im,18,3,QM,'P'); stamp(im,3,16,QM,'P'); stamp(im,19,17,QM,'C')
    if name=='SUMMON':
        for y in range(N):
            for x in range(N):
                d=((x-11.5)**2+(y-11.5)**2)**0.5
                c=None
                if 9.3<=d<=10.9: c='B'
                elif 5.6<=d<=7.2: c='W'
                elif d<=3.3: c='R'
                elif d<=4.2 and False: c='r'
                if c: im.putpixel((x,y),PAL[c])
    return im
def write_sprite():
    # Hand-drawn art in spell_icons/ (0_protect.png ... 9_cucco.png, 24 by 24) wins over the drawn icons.
    for i,n in enumerate(ORDER):
        own='spell_icons/%d_%s.png'%(i,n.lower())
        im=Image.open(own).convert('RGBA') if os.path.exists(own) else icon(n)
        assert im.size==(N,N), (own, im.size)
        im.save('new_sprites/images/spr_zx_spell_icons_%d.png'%i)
    frames=''.join('    <frame index="%d">images\\spr_zx_spell_icons_%d.png</frame>\n'%(i,i) for i in range(len(ORDER)))
    gmx='''<!--This Document is generated by GameMaker, if you edit it by hand then you do so at your own risk!-->
<sprite>
  <type>0</type>
  <xorig>0</xorig>
  <yorigin>0</yorigin>
  <colkind>1</colkind>
  <coltolerance>0</coltolerance>
  <sepmasks>0</sepmasks>
  <bboxmode>0</bboxmode>
  <bbox_left>0</bbox_left>
  <bbox_right>%d</bbox_right>
  <bbox_top>0</bbox_top>
  <bbox_bottom>%d</bbox_bottom>
  <HTile>0</HTile>
  <VTile>0</VTile>
  <TextureGroups>
    <TextureGroup0>0</TextureGroup0>
  </TextureGroups>
  <For3D>0</For3D>
  <width>%d</width>
  <height>%d</height>
  <frames>
'''%(N-1,N-1,N,N)+frames+'''  </frames>
</sprite>
'''
    open('new_sprites/spr_zx_spell_icons.sprite.gmx','w',newline='').write(gmx.replace('\n','\r\n'))
if __name__=='__main__':
    write_sprite(); print('ok')
