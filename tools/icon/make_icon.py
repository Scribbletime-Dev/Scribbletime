import sys,os,random
from PIL import Image, ImageFilter, ImageDraw
sp, res, store = sys.argv[1], sys.argv[2], sys.argv[3]
PAPER=(246,239,224); INK=(44,42,51)
RULE=(120,140,170,80); MARGIN=(196,90,80,140)
RAYS=[('ray-left.png',(201,87,78)),('ray-mid.png',(224,184,74)),('ray-right.png',(143,180,94))]
def alpha(n): return Image.open(os.path.join(sp,n)).getchannel('A')
FACE=alpha('face.png'); MASK=alpha('smiley-mask.png'); RAYM=[(alpha(n),c) for n,c in RAYS]
def solid(c,a):
    im=Image.new('RGBA',a.size,c+(255,)); im.putalpha(a); return im
def thicken(a,px):
    return a.filter(ImageFilter.MaxFilter(px)) if px>=3 else a
def smiley(size,mood=True,thick=0):
    big=Image.new('RGBA',(512,512),(0,0,0,0))
    if mood:
        big.alpha_composite(solid(INK,thicken(FACE,thick)))
        for a,c in RAYM: big.alpha_composite(solid(c,thicken(a,thick)))
    else:
        big.alpha_composite(solid((255,255,255),thicken(MASK,thick)))
    return big.resize((size,size),Image.LANCZOS)
def background(C, seed=7):
    # 108dp canvas; visible area is the middle 72dp
    im=Image.new('RGBA',(C,C),PAPER+(255,))
    rnd=random.Random(seed); n=Image.new('L',(C,C)); p=n.load()
    for y in range(C):
        for x in range(C): p[x,y]=rnd.randint(0,255)
    n=n.filter(ImageFilter.GaussianBlur(max(0.6,C/400)))
    grain=Image.new('RGBA',(C,C),(90,70,45,0)); grain.putalpha(n.point(lambda v: max(0,v-120)//4))
    im.alpha_composite(grain)
    lay=Image.new('RGBA',(C,C),(0,0,0,0)); d=ImageDraw.Draw(lay); u=C/108.0; vis=72*u; top=18*u
    period=0.162*vis; th=max(1,round(0.012*vis)); y=top-period*2+0.15*vis
    while y<C:
        d.rectangle([0,round(y),C,round(y)+th-1],fill=RULE); y+=period
    mx=top+0.22*vis; d.rectangle([round(mx),0,round(mx+max(1,0.02*vis))-1,C],fill=MARGIN)
    im.alpha_composite(lay)
    return im
def foreground(C,mood=True):
    im=Image.new('RGBA',(C,C),(0,0,0,0)); s=round(C*0.54)
    # thicker strokes keep the rays readable on small launchers
    sm=smiley(s,mood,thick=5); o=(C-s)//2; im.alpha_composite(sm,(o,round(C*0.505-s/2)))
    return im
dens={'mdpi':1,'hdpi':1.5,'xhdpi':2,'xxhdpi':3,'xxxhdpi':4}
for d,f in dens.items():
    C=round(108*f); out=os.path.join(res,f'mipmap-{d}'); os.makedirs(out,exist_ok=True)
    background(C).convert('RGB').save(os.path.join(out,'ic_launcher_background.png'),optimize=True)
    foreground(C).save(os.path.join(out,'ic_launcher_foreground.png'),optimize=True)
    foreground(C,mood=False).save(os.path.join(out,'ic_launcher_monochrome.png'),optimize=True)
    N=round(24*f); nd=os.path.join(res,f'drawable-{d}'); os.makedirs(nd,exist_ok=True)
    smiley(N,mood=False,thick=9).save(os.path.join(nd,'ic_notification.png'),optimize=True)
# store icon: 512 square, visible area of the adaptive icon
C=768; full=background(C); full.alpha_composite(foreground(C))
cut=full.crop((128,128,640,640)).convert('RGB'); os.makedirs(store,exist_ok=True)
cut.save(os.path.join(store,'icon.png'),optimize=True)
# preview: masked circle and squircle at 48/96 px
pv=Image.new('RGB',(420,140),(47,59,82))
for i,(sz,rad) in enumerate([(48,24),(48,14),(96,48),(96,28)]):
    ic=cut.resize((sz,sz),Image.LANCZOS); m=Image.new('L',(sz,sz)); ImageDraw.Draw(m).rounded_rectangle([0,0,sz-1,sz-1],rad,fill=255)
    pv.paste(ic,(15+i*100,(140-sz)//2),m)
pv.save(os.path.join(sp,'icon-check.png'))
print('ok')
