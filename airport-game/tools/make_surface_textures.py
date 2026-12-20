"""Reproducible original tiling material textures; Pillow is needed only to regenerate."""
from pathlib import Path
from PIL import Image
import math, random
OUT=Path(__file__).resolve().parents[1]/'assets'/'surfaces'
OUT.mkdir(parents=True,exist_ok=True)
size=512
for kind in ('stone','asphalt','wood','grass'):
    rng=random.Random(71)
    img=Image.new('RGB',(size,size)); height=Image.new('L',(size,size))
    p=img.load(); h=height.load()
    for y in range(size):
        for x in range(size):
            grain=rng.gauss(0,1)
            if kind=='stone':
                seam=min(x%128,y%128)<2
                vein=math.sin(x*.023+y*.038+math.sin(y*.04)*2)*math.sin(y*.017-x*.012)*2
                g=0.0 if seam else 14+vein+grain*.8
                p[x,y]=tuple(int(max(0,min(255,c+g))) for c in (185,184,175)); h[x,y]=100 if seam else int(128+vein)
            elif kind=='asphalt':
                g=grain*4+math.sin(x*.2)*.5
                p[x,y]=tuple(int(max(0,min(255,c+g))) for c in (66,74,81)); h[x,y]=int(max(0,min(255,128+grain*15)))
            elif kind=='wood':
                g=math.sin(x*.16+math.sin(y*.019)*1.1)*9+grain*1.8
                p[x,y]=tuple(int(max(0,min(255,c+g))) for c in (133,94,62)); h[x,y]=int(128+g)
            else:
                g=grain*7+math.sin(y*.4)*2
                p[x,y]=tuple(int(max(0,min(255,c+g))) for c in (83,110,70)); h[x,y]=int(max(0,min(255,128+g)))
    normal=Image.new('RGB',(size,size)); n=normal.load()
    for y in range(size):
        for x in range(size):
            dx=(h[(x+1)%size,y]-h[(x-1)%size,y])*.025
            dy=(h[x,(y+1)%size]-h[x,(y-1)%size])*.025
            inv=1/math.sqrt(dx*dx+dy*dy+1)
            n[x,y]=(int(127.5-127.5*dx*inv),int(127.5+127.5*dy*inv),int(127.5+127.5*inv))
    img.save(OUT/f'{kind}.png',optimize=True); normal.save(OUT/f'{kind}_normal.png',optimize=True)
