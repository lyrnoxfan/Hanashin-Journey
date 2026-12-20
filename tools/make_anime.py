from PIL import Image, ImageDraw, ImageFilter
import numpy as np, random, os, math

SRC='/tmp/anime/7.jpg'
OUT='/root/workspace/AlipayBeautify/app/src/main/assets/themes/anime'

def load_girl():
    im=Image.open(SRC).convert('RGBA')
    w,h=im.size
    # flood fill white background from corners/edges
    for pt in [(0,0),(w-1,0),(0,h-1),(w-1,h-1),(w//2,0),(w//2,h-1)]:
        try:
            ImageDraw.floodfill(im, pt, (0,0,0,0), thresh=18)
        except Exception:
            pass
    bbox=im.getbbox()
    if bbox: im=im.crop(bbox)
    return im

def gradient(w,h,c1,c2,c3=None):
    y=np.linspace(0,1,h)[:,None]
    x=np.linspace(0,1,w)[None,:]
    t=np.clip(0.55*y+0.45*x,0,1)
    a=np.array(c1,dtype=np.float32); b=np.array(c2,dtype=np.float32)
    arr=a[None,None,:]*(1-t[...,None])+b[None,None,:]*t[...,None]
    if c3 is not None:
        # radial glow bottom-right
        cx,cy=w*0.78,h*0.72
        xx,yy=np.meshgrid(np.arange(w),np.arange(h))
        d=np.sqrt((xx-cx)**2+(yy-cy)**2)/max(w,h)
        glow=np.clip(1-d*2.2,0,1)[...,None]
        arr=arr*(1-glow*0.55)+np.array(c3,dtype=np.float32)[None,None,:]*(glow*0.55)
    return Image.fromarray(np.clip(arr,0,255).astype(np.uint8),'RGB').convert('RGBA')

def petals(im, count=38, seed=7):
    random.seed(seed)
    w,h=im.size
    layer=Image.new('RGBA',(w,h),(0,0,0,0))
    d=ImageDraw.Draw(layer)
    for i in range(count):
        x=random.randint(0,w); y=random.randint(0,h)
        r=random.randint(max(3,w//120), max(5,w//55))
        col=random.choice([(255,183,213),(255,143,199),(255,214,235),(255,240,248),(196,160,255)])
        alpha=random.randint(70,170)
        ang=random.random()*math.pi
        # petal: rotated ellipse approximated by polygon
        pts=[]
        for k in range(12):
            t=2*math.pi*k/12
            px=r*math.cos(t); py=r*0.55*math.sin(t)
            rx=px*math.cos(ang)-py*math.sin(ang); ry=px*math.sin(ang)+py*math.cos(ang)
            pts.append((x+rx,y+ry))
        d.polygon(pts, fill=col+(alpha,))
    return Image.alpha_composite(im, layer.filter(ImageFilter.GaussianBlur(0.6)))

def add_girl(bg, girl, height, right_margin=0, opacity=1.0, glow=True):
    w,h=bg.size
    gh=height
    gw=int(girl.width*gh/girl.height)
    g=girl.resize((gw,gh),Image.LANCZOS)
    if opacity<1.0:
        a=g.getchannel('A').point(lambda v:int(v*opacity))
        g.putalpha(a)
    x=w-gw+right_margin; y=h-gh+10
    if glow:
        # soft pink glow behind girl
        glow_layer=Image.new('RGBA',(w,h),(0,0,0,0))
        gd=ImageDraw.Draw(glow_layer)
        gd.ellipse((x+gw*0.1,y+gh*0.1,x+gw*0.95,y+gh*0.95), fill=(255,143,199,80))
        glow_layer=glow_layer.filter(ImageFilter.GaussianBlur(max(8,w//40)))
        bg=Image.alpha_composite(bg, glow_layer)
    layer=Image.new('RGBA',(w,h),(0,0,0,0))
    layer.alpha_composite(g,(x,y))
    return Image.alpha_composite(bg, layer)

def make():
    girl=load_girl()
    print('girl cutout',girl.size)
    os.makedirs(OUT,exist_ok=True)
    # home_navi_bg 750x412
    bg=gradient(750,412,(42,18,64),(78,30,104),(255,143,199))
    bg=petals(bg,42,seed=11)
    bg=add_girl(bg,girl,height=370,right_margin=30,opacity=0.62)
    # dark veil on left for readability
    veil=Image.new('RGBA',(750,412),(0,0,0,0))
    vd=ImageDraw.Draw(veil)
    for x in range(750):
        a=int(120*(1-x/750)**1.5)
        vd.line([(x,0),(x,412)], fill=(30,10,48,a))
    bg=Image.alpha_composite(bg,veil)
    bg.convert('RGB').save(os.path.join(OUT,'home_navi_bg'),format='PNG')
    # me_navi_bg 750x412
    bg=gradient(750,412,(42,18,64),(86,34,116),(255,166,214))
    bg=petals(bg,36,seed=23)
    bg=add_girl(bg,girl,height=395,right_margin=20,opacity=0.9)
    bg.convert('RGB').save(os.path.join(OUT,'me_navi_bg'),format='PNG')
    # ltp backgrounds
    for name,(w,h,gh) in {'background_2x1':(1080,2160,1500),'background_16x9':(1080,1921,1350),'background_4x3':(1080,1440,1050)}.items():
        bg=gradient(w,h,(38,16,58),(92,36,122),(255,143,199))
        bg=petals(bg,70,seed=hash(name)%1000)
        bg=add_girl(bg,girl,height=gh,right_margin=-int(w*0.05),opacity=0.86)
        # soft bottom-left veil for QR readability
        veil=Image.new('RGBA',(w,h),(0,0,0,0))
        vd=ImageDraw.Draw(veil)
        for y in range(h):
            a=int(60*(y/h)**2)
            vd.line([(0,y),(w,y)], fill=(30,10,48,a))
        bg=Image.alpha_composite(bg,veil)
        bg.convert('RGB').save(os.path.join(OUT,'ltp',name),format='PNG')
    print('anime art done')

if __name__=='__main__':
    make()
