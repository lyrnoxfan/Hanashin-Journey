import os, shutil, json, math, random
from PIL import Image, ImageDraw, ImageFilter, ImageEnhance
import numpy as np

BASE='/tmp/th/hohotheme'
OUT='/root/workspace/AlipayBeautify/app/src/main/assets/themes/anime'
SRC_GIRL='/tmp/anime/7.jpg'

random.seed(7)

def load_girl():
    im=Image.open(SRC_GIRL).convert('RGB')
    arr=np.asarray(im).astype(np.int16)
    # near-white mask
    mx=arr.max(axis=2); mn=arr.min(axis=2)
    white=(mn>228) & ((mx-mn)<24)
    mask=Image.fromarray((white*255).astype(np.uint8),'L').copy()
    # flood fill exterior white from corners
    for seed in [(0,0),(im.width-1,0),(0,im.height-1),(im.width-1,im.height-1)]:
        if mask.getpixel(seed)==255:
            ImageDraw.floodfill(mask, seed, 128)
    m=np.asarray(mask)
    alpha=np.where(m==128,0,255).astype(np.uint8)
    rgba=np.dstack([np.asarray(im),alpha])
    out=Image.fromarray(rgba,'RGBA')
    bbox=out.getbbox()
    out=out.crop(bbox)
    # smooth alpha slightly
    r,g,b,a=out.split()
    a=a.filter(ImageFilter.GaussianBlur(0.6))
    out=Image.merge('RGBA',(r,g,b,a))
    return out

def gradient(w,h,c1,c2,c3=None):
    arr=np.zeros((h,w,3),dtype=np.float32)
    c1=np.array(c1,dtype=np.float32); c2=np.array(c2,dtype=np.float32)
    c3=np.array(c3 if c3 else c2,dtype=np.float32)
    for y in range(h):
        ty=y/max(1,h-1)
        for x in range(w):
            tx=x/max(1,w-1)
            t=(tx*0.55+ty*0.45)
            if t<0.5:
                c=c1+(c2-c1)*(t/0.5)
            else:
                c=c2+(c3-c2)*((t-0.5)/0.5)
            arr[y,x]=c
    return Image.fromarray(np.clip(arr,0,255).astype(np.uint8),'RGB')

def fast_gradient(w,h,c1,c2,c3=None):
    # vectorized diagonal gradient
    c1=np.array(c1,dtype=np.float32); c2=np.array(c2,dtype=np.float32)
    c3=np.array(c3 if c3 else c2,dtype=np.float32)
    yy,xx=np.mgrid[0:h,0:w].astype(np.float32)
    t=(xx/max(1,w-1))*0.6+(yy/max(1,h-1))*0.4
    out=np.zeros((h,w,3),dtype=np.float32)
    low=t<0.5
    tt=np.where(low,t/0.5,(t-0.5)/0.5)
    a=np.where(low[...,None],c1,c2)
    b=np.where(low[...,None],c2,c3)
    out=a+(b-a)*tt[...,None]
    return Image.fromarray(np.clip(out,0,255).astype(np.uint8),'RGB')

def draw_petals(img, count=35, seed=1, scale=1.0):
    rnd=random.Random(seed)
    W,H=img.size
    layer=Image.new('RGBA',(W,H),(0,0,0,0))
    d=ImageDraw.Draw(layer)
    for _ in range(count):
        x=rnd.randint(0,W); y=rnd.randint(0,H)
        s=rnd.randint(4,12)
        s=int(s*scale)
        col=rnd.choice([(255,183,213),(255,214,232),(255,143,190),(255,240,248),(214,188,255)])
        alpha=rnd.randint(70,170)
        ang=rnd.randint(0,360)
        petal=Image.new('RGBA',(s*3,s*3),(0,0,0,0))
        pd=ImageDraw.Draw(petal)
        pd.ellipse([s,s*0.7,s*2,s*2.1],fill=col+(alpha,))
        petal=petal.rotate(ang,expand=False,resample=Image.BICUBIC)
        layer.alpha_composite(petal,(x-s,y-s))
    return Image.alpha_composite(img.convert('RGBA'),layer)

def draw_sparkles(img, count=25, seed=2):
    rnd=random.Random(seed)
    W,H=img.size
    layer=Image.new('RGBA',(W,H),(0,0,0,0))
    d=ImageDraw.Draw(layer)
    for _ in range(count):
        x=rnd.randint(0,W); y=rnd.randint(0,H)
        r=rnd.randint(2,7)
        alpha=rnd.randint(100,220)
        col=rnd.choice([(255,255,255),(255,230,244),(255,210,235)])
        # 4-point star
        d.polygon([(x,y-r),(x+r*0.28,y-r*0.28),(x+r,y),(x+r*0.28,y+r*0.28),(x,y+r),(x-r*0.28,y+r*0.28),(x-r,y),(x-r*0.28,y-r*0.28)],fill=col+(alpha,))
    layer=layer.filter(ImageFilter.GaussianBlur(0.4))
    return Image.alpha_composite(img.convert('RGBA'),layer)

def compose_header(girl, w, h, flip=False, girl_scale=1.0, right_pad=0, alpha=245, c1=(70,24,110), c2=(160,62,160), c3=(255,130,190)):
    bg=fast_gradient(w,h,c1,c2,c3).convert('RGBA')
    bg=draw_petals(bg, count=int(28*w*h/(750*412)), seed=w+h)
    bg=draw_sparkles(bg, count=int(18*w*h/(750*412)), seed=w*h)
    # subtle glow
    glow=Image.new('RGBA',(w,h),(0,0,0,0))
    gd=ImageDraw.Draw(glow)
    gd.ellipse([w*0.45,-h*0.5,w*1.25,h*0.9],fill=(255,190,225,90))
    glow=glow.filter(ImageFilter.GaussianBlur(max(8,int(h*0.08))))
    bg=Image.alpha_composite(bg,glow)
    g=girl
    if flip: g=g.transpose(Image.FLIP_LEFT_RIGHT)
    target_h=int(h*girl_scale)
    ratio=target_h/g.height
    g=g.resize((max(1,int(g.width*ratio)),target_h),Image.LANCZOS)
    # fade girl alpha
    r,gg,b,a=g.split()
    a=a.point(lambda v: int(v*alpha/255))
    g=Image.merge('RGBA',(r,gg,b,a))
    x=w-g.width-right_pad
    y=h-g.height+int(h*0.02)
    bg.alpha_composite(g,(x,y))
    # left readability overlay gradient
    ov=Image.new('RGBA',(w,h),(0,0,0,0))
    od=ImageDraw.Draw(ov)
    for x in range(w):
        t=x/w
        a=int(110*(1-t)**1.6)
        od.line([(x,0),(x,h)],fill=(40,10,60,a))
    bg=Image.alpha_composite(bg,ov)
    return bg.convert('RGB')

def make_ltp_bg(girl, w, h, seed=1):
    bg=fast_gradient(w,h,(255,224,241),(246,196,228),(206,170,255)).convert('RGBA')
    bg=draw_petals(bg, count=int(55*w*h/(1080*2160))+12, seed=seed)
    bg=draw_sparkles(bg, count=int(35*w*h/(1080*2160))+8, seed=seed+5)
    # big soft white glow
    glow=Image.new('RGBA',(w,h),(0,0,0,0))
    gd=ImageDraw.Draw(glow)
    gd.ellipse([-w*0.2,-h*0.1,w*0.7,h*0.45],fill=(255,255,255,120))
    glow=glow.filter(ImageFilter.GaussianBlur(int(w*0.08)))
    bg=Image.alpha_composite(bg,glow)
    # girl at bottom right/center
    target_h=int(h*0.46)
    ratio=target_h/girl.height
    g=girl.resize((int(girl.width*ratio),target_h),Image.LANCZOS)
    x=w-g.width+int(w*0.04)
    y=h-g.height+int(h*0.02)
    bg.alpha_composite(g,(max(0,x),max(0,y)))
    return bg.convert('RGB')

def recolor_icon(im, bg_hue=285, accent_hue=335):
    im=im.convert('RGBA')
    arr=np.asarray(im).astype(np.float32)/255.0
    rgb=arr[...,:3]
    # rgb->hsv
    mx=rgb.max(axis=-1); mn=rgb.min(axis=-1); df=mx-mn
    h=np.zeros_like(mx); s=np.where(mx>1e-8,df/np.maximum(mx,1e-8),0)
    mask=df>1e-6
    r,g,b=rgb[...,0],rgb[...,1],rgb[...,2]
    hh=np.zeros_like(mx)
    i1=mx==r; i2=(mx==g)&(~i1); i3=(~i1)&(~i2)
    hh[i1]=((g[i1]-b[i1])/df[i1])%6
    hh[i2]=((b[i2]-r[i2])/df[i2])+2
    hh[i3]=((r[i3]-g[i3])/df[i3])+4
    h=np.where(mask,hh/6.0,0)
    hd=h*360.0
    blue=(hd>=185)&(hd<=265)&(s>0.08)
    gold=((hd<=65)|(hd>=345))&(s>0.08)
    hd[blue]=bg_hue+(hd[blue]-220)*0.1
    hd[gold]=accent_hue+(hd[gold]-30)*0.1
    h=(hd%360)/360.0
    # hsv->rgb
    ii=np.floor(h*6).astype(np.int32)%6
    f=h*6-np.floor(h*6); p=mx*(1-s); q=mx*(1-f*s); t=mx*(1-(1-f)*s)
    rr=np.choose(ii,[mx,q,p,p,t,mx]); gg=np.choose(ii,[t,mx,mx,q,p,p]); bb=np.choose(ii,[p,p,t,mx,mx,q])
    out=np.stack([rr,gg,bb,arr[...,3]],axis=-1)
    return Image.fromarray((np.clip(out,0,1)*255).astype(np.uint8),'RGBA')

def main():
    girl=load_girl()
    girl.save('/tmp/anime/girl_cut.png')
    if os.path.exists(OUT): shutil.rmtree(OUT)
    shutil.copytree(BASE,OUT)
    # headers
    home=compose_header(girl,750,412,girl_scale=0.94,right_pad=-6,alpha=245)
    home.save(os.path.join(OUT,'home_navi_bg'),format='PNG')
    me=compose_header(girl,750,412,flip=False,girl_scale=0.98,right_pad=-10,alpha=250,c1=(76,26,120),c2=(170,64,156),c3=(255,128,184))
    me.save(os.path.join(OUT,'me_navi_bg'),format='PNG')
    # payment code backgrounds
    make_ltp_bg(girl,1080,2160,seed=11).save(os.path.join(OUT,'ltp','background_2x1'),format='PNG')
    make_ltp_bg(girl,1080,1921,seed=12).save(os.path.join(OUT,'ltp','background_16x9'),format='PNG')
    make_ltp_bg(girl,1080,1440,seed=13).save(os.path.join(OUT,'ltp','background_4x3'),format='PNG')
    # recolor icons/assets
    skip={'home_navi_bg','me_navi_bg','meta.json','ltp/meta.json','ltp/background_2x1','ltp/background_16x9','ltp/background_4x3'}
    for root,dirs,files in os.walk(OUT):
        for f in files:
            p=os.path.join(root,f)
            rel=os.path.relpath(p,OUT)
            if rel in skip or f.endswith('.json'): continue
            try:
                im=Image.open(p)
            except Exception:
                continue
            if f=='tab_bar_bg_200':
                continue
            if f=='dark#tab_bar_bg_200':
                im.convert('RGBA')
                arr=np.asarray(im.convert('RGBA')).astype(np.float32)
                # dark purple
                arr[...,:3]=np.array([42,18,58],dtype=np.float32)*(arr[...,:3].mean(axis=2,keepdims=True)/max(1.0,arr[...,:3].mean()))
                Image.fromarray(np.clip(arr,0,255).astype(np.uint8),'RGBA').save(p,format='PNG')
                continue
            try:
                out=recolor_icon(im, bg_hue=285, accent_hue=335)
                out.save(p,format='PNG')
            except Exception as e:
                pass
    # meta.json colors
    for mf in [os.path.join(OUT,'meta.json'), os.path.join(OUT,'ltp','meta.json')]:
        s=open(mf,encoding='utf-8').read()
        s=s.replace('#081533','#6B2A78').replace('#061029','#4A1B5E')
        s=s.replace('#A6723A','#FF6FAE').replace('#D9AB77','#FFB3D1')
        s=s.replace('#D9B58D','#FF9ECB').replace('#F9ECD2','#FFEAF4')
        s=s.replace('"description":"财富黑卡专享支付宝皮肤"','"description":"二次元少女 · 支付宝美化主题"')
        s=s.replace('"skinId":"SKINChohotheme"','"skinId":"SKINChobeautify_anime"')
        if mf.endswith('ltp/meta.json'):
            s=s.replace('"themeColor":"#081533"','"themeColor":"#FFB6D9"')
        open(mf,'w',encoding='utf-8').write(s)
    # files.txt
    lines=[]
    for root,dirs,files in os.walk(OUT):
        for f in files:
            rel=os.path.relpath(os.path.join(root,f),OUT)
            if rel=='files.txt': continue
            lines.append(rel)
    lines.sort()
    open(os.path.join(OUT,'files.txt'),'w',encoding='utf-8').write('\n'.join(lines)+'\n')
    # update themes.json
    tj='/root/workspace/AlipayBeautify/app/src/main/assets/themes.json'
    data=json.load(open(tj,encoding='utf-8'))
    data=[t for t in data if t['id']!='anime']
    data.append(dict(id='anime',name='二次元少女',desc='粉紫樱花与二次元少女',bg='#6B2A78',accent='#FF6FAE'))
    open(tj,'w',encoding='utf-8').write(json.dumps(data,ensure_ascii=False,indent=2))
    print('anime theme generated')

if __name__=="__main__":
    main()
