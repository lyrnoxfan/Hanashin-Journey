import os, shutil, json, colorsys
from PIL import Image
import numpy as np

BASE='/tmp/th/hohotheme'
OUT='/root/workspace/AlipayBeautify/app/src/main/assets/themes'

THEMES = {
 'heijin': dict(name='黑金', desc='经典暗夜黑金，低调高级', bg='#081533', dark='#061029', accent='#A6723A', accentDark='#D9AB77', accentHue=30, bgHue=222),
 'violet': dict(name='暗夜紫', desc='深邃紫调，神秘优雅', bg='#1B1035', dark='#120A26', accent='#B388FF', accentDark='#D6BCFF', accentHue=270, bgHue=268),
 'mint': dict(name='薄荷绿', desc='清爽薄荷，护眼舒适', bg='#062A24', dark='#041F1A', accent='#3DDC97', accentDark='#8BF0C6', accentHue=155, bgHue=165),
 'sakura': dict(name='樱花粉', desc='温柔樱花，浪漫清新', bg='#331024', dark='#260A1A', accent='#FF8FB8', accentDark='#FFC2D8', accentHue=340, bgHue=330),
 'ocean': dict(name='流光蓝', desc='通透海蓝，干净明亮', bg='#0A2540', dark='#071A2E', accent='#4FC3F7', accentDark='#9ADBFB', accentHue=198, bgHue=208),
 'anime': dict(name='二次元少女', desc='粉紫二次元少女，元气满满', bg='#2A1240', dark='#1E0C30', accent='#FF8FC7', accentDark='#FFC2E2', accentHue=335, bgHue=280),
}

def hex2rgb(h): h=h.lstrip('#'); return tuple(int(h[i:i+2],16) for i in (0,2,4))

def rgb_to_hsv_arr(rgb):
    r,g,b = rgb[...,0],rgb[...,1],rgb[...,2]
    mx=np.max(rgb,axis=-1); mn=np.min(rgb,axis=-1); df=mx-mn
    h=np.zeros_like(mx)
    mask=df>1e-8
    rr=r[mask]; gg=g[mask]; bb=b[mask]; d=df[mask]; mxx=mx[mask]
    hh=np.zeros_like(d)
    i1=mxx==rr; i2=(mxx==gg)&(~i1); i3=(~i1)&(~i2)
    hh[i1]=((gg[i1]-bb[i1])/d[i1])%6
    hh[i2]=((bb[i2]-rr[i2])/d[i2])+2
    hh[i3]=((rr[i3]-gg[i3])/d[i3])+4
    h[mask]=hh/6.0
    s=np.where(mx>1e-8, df/np.maximum(mx,1e-8), 0)
    return np.stack([h,s,mx],axis=-1)

def hsv_to_rgb_arr(hsv):
    h,s,v = hsv[...,0],hsv[...,1],hsv[...,2]
    i=np.floor(h*6).astype(np.int32)%6
    f=h*6-np.floor(h*6)
    p=v*(1-s); q=v*(1-f*s); t=v*(1-(1-f)*s)
    r=np.choose(i,[v,q,p,p,t,v])
    g=np.choose(i,[t,v,v,q,p,p])
    b=np.choose(i,[p,p,t,v,v,q])
    return np.stack([r,g,b],axis=-1)

def recolor_image(src, dst, t):
    im=Image.open(src)
    has_alpha = (im.mode in ('RGBA','LA','PA')) or ('A' in im.getbands()) or ('transparency' in im.info)
    if has_alpha:
        im=im.convert('RGBA')
        arr=np.asarray(im).astype(np.float32)/255.0
        rgb=arr[...,:3]; alpha=arr[...,3]
        hsv=rgb_to_hsv_arr(rgb)
        h=hsv[...,0]*360.0; s=hsv[...,1]; v=hsv[...,2]
        # blue-ish -> target bg hue, orange/gold-ish -> accent hue
        blue=(h>=185)&(h<=265)&(s>0.08)
        gold=((h<=65)|(h>=345))&(s>0.08)
        h[blue]=t['bgHue'] + (h[blue]-220)*0.12
        h[gold]=t['accentHue'] + (h[gold]-30)*0.12
        hsv[...,0]=(h%360)/360.0
        out=hsv_to_rgb_arr(hsv)
        out=np.clip(out,0,1)
        out_arr=np.concatenate([out,alpha[...,None]],axis=-1)
        Image.fromarray((out_arr*255).astype(np.uint8),'RGBA').save(dst, format='PNG')
    else:
        im=im.convert('RGB')
        arr=np.asarray(im).astype(np.float32)/255.0
        hsv=rgb_to_hsv_arr(arr)
        h=hsv[...,0]*360.0; s=hsv[...,1]; v=hsv[...,2]
        blue=(h>=185)&(h<=265)&(s>0.08)
        gold=((h<=65)|(h>=345))&(s>0.08)
        h[blue]=t['bgHue'] + (h[blue]-220)*0.12
        h[gold]=t['accentHue'] + (h[gold]-30)*0.12
        hsv[...,0]=(h%360)/360.0
        out=hsv_to_rgb_arr(hsv)
        Image.fromarray((np.clip(out,0,1)*255).astype(np.uint8),'RGB').save(dst, format='PNG')

def recolor_bg(src,dst,base_hex,new_hex):
    im=Image.open(src).convert('RGBA')
    arr=np.asarray(im).astype(np.float32)
    base=np.array(hex2rgb(base_hex),dtype=np.float32)
    new=np.array(hex2rgb(new_hex),dtype=np.float32)
    rgb=arr[...,:3]
    ratio=np.clip(rgb/np.maximum(base,1.0),0,2.2)
    out=np.clip(ratio*new,0,255)
    arr[...,:3]=out
    Image.fromarray(arr.astype(np.uint8),'RGBA').save(dst, format='PNG')

for tid,t in THEMES.items():
    d=os.path.join(OUT,tid)
    if os.path.exists(d): shutil.rmtree(d)
    shutil.copytree(BASE,d)
    # recolor special background images
    for name in ['home_navi_bg','me_navi_bg']:
        p=os.path.join(d,name)
        if os.path.exists(p): recolor_bg(p,p,'#081533',t['bg'])
    # recolor all other image files
    for root,dirs,files in os.walk(d):
        for f in files:
            p=os.path.join(root,f)
            if f.endswith('.json'): continue
            if root==d and f in ('home_navi_bg','me_navi_bg'): continue
            try:
                im=Image.open(p)
            except Exception:
                continue
            if f=='tab_bar_bg_200':
                # keep white light-mode bar
                continue
            if f=='dark#tab_bar_bg_200':
                recolor_bg(p,p,'#1A1A1A',t['dark'])
                continue
            recolor_image(p,p,t)
    # meta.json
    for mf in [os.path.join(d,'meta.json'), os.path.join(d,'ltp','meta.json')]:
        if not os.path.exists(mf): continue
        s=open(mf,encoding='utf-8').read()
        s=s.replace('#081533',t['bg']).replace('#061029',t['dark'])
        s=s.replace('#A6723A',t['accent']).replace('#D9AB77',t['accentDark'])
        s=s.replace('#D9B58D',t['accentDark']).replace('#F9ECD2','#FFF4E6')
        s=s.replace('"description":"财富黑卡专享支付宝皮肤"','"description":"%s · 支付宝美化主题"'%t['name'])
        s=s.replace('"skinId":"SKINChohotheme"','"skinId":"SKINChobeautify_%s"'%tid)
        open(mf,'w',encoding='utf-8').write(s)
    print('generated',tid)

# metadata json for app
meta=[]
for tid,t in THEMES.items():
    meta.append(dict(id=tid,name=t['name'],desc=t['desc'],bg=t['bg'],accent=t['accent']))
open('/root/workspace/AlipayBeautify/app/src/main/assets/themes.json','w',encoding='utf-8').write(json.dumps(meta,ensure_ascii=False,indent=2))
print('done')
