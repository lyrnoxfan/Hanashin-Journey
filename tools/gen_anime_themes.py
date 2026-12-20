# -*- coding: utf-8 -*-
"""生成「二次元少女」系列主题资源（每套含全局主题 + 付款码皮肤）。"""
import os, shutil, json, random, math
from PIL import Image, ImageDraw, ImageFilter
import numpy as np

BASE = '/tmp/th/hohotheme'
OUT = '/root/workspace/AlipayBeautify/app/src/main/assets/themes'
SRC_DIR = '/tmp/anime/all'

THEMES = {
    'anime_sakura': dict(src=7, name='樱花少女', desc='粉紫樱花 · 元气少女',
                         c1=(52, 20, 88), c2=(118, 44, 148), c3=(206, 86, 170),
                         tint=(255, 168, 208), accent_hue=338, bg_hue=292,
                         deco='petal', mask=(52, 20, 88)),
    'anime_ocean': dict(src=43, name='苍蓝少女', desc='海蓝清新 · 双马尾',
                        c1=(10, 36, 80), c2=(22, 80, 146), c3=(64, 150, 208),
                        tint=(150, 208, 255), accent_hue=200, bg_hue=212,
                        deco='spark', mask=(10, 36, 80)),
    'anime_violet': dict(src=13, name='紫夜少女', desc='深紫夜色 · 神秘优雅',
                         c1=(28, 14, 62), c2=(68, 34, 124), c3=(128, 68, 190),
                         tint=(196, 160, 255), accent_hue=276, bg_hue=268,
                         deco='petal', mask=(28, 14, 62)),
    'anime_silver': dict(src=22, name='银月少女', desc='银白月光 · 清冷',
                         c1=(26, 32, 58), c2=(58, 74, 120), c3=(120, 144, 194),
                         tint=(206, 220, 255), accent_hue=214, bg_hue=226,
                         deco='spark', mask=(26, 32, 58)),
    'anime_sunset': dict(src=55, name='暖阳少女', desc='暖橙夕阳 · 元气满满',
                         c1=(86, 30, 26), c2=(170, 68, 46), c3=(232, 132, 66),
                         tint=(255, 196, 132), accent_hue=26, bg_hue=16,
                         deco='spark', mask=(86, 30, 26)),
    'anime_mint': dict(src=129, name='薄荷少女', desc='薄荷青绿 · 清新治愈',
                       c1=(10, 52, 50), c2=(20, 104, 92), c3=(64, 172, 146),
                       tint=(160, 244, 216), accent_hue=162, bg_hue=170,
                       deco='spark', mask=(10, 52, 50)),
}


# ---------------- 基础工具 ----------------
def rgb_to_hsv(rgb):
    r, g, b = rgb[..., 0], rgb[..., 1], rgb[..., 2]
    mx = rgb.max(axis=-1); mn = rgb.min(axis=-1); df = mx - mn
    h = np.zeros_like(mx)
    mask = df > 1e-8
    hh = np.zeros_like(mx)
    i1 = mx == r; i2 = (mx == g) & (~i1); i3 = (~i1) & (~i2)
    d = np.where(mask, df, 1.0)
    hh[i1] = ((g[i1] - b[i1]) / d[i1]) % 6
    hh[i2] = ((b[i2] - r[i2]) / d[i2]) + 2
    hh[i3] = ((r[i3] - g[i3]) / d[i3]) + 4
    h = np.where(mask, hh / 6.0, 0)
    s = np.where(mx > 1e-8, df / np.maximum(mx, 1e-8), 0)
    return np.stack([h, s, mx], axis=-1)


def hsv_to_rgb(hsv):
    h, s, v = hsv[..., 0], hsv[..., 1], hsv[..., 2]
    i = np.floor(h * 6).astype(np.int32) % 6
    f = h * 6 - np.floor(h * 6)
    p = v * (1 - s); q = v * (1 - f * s); t = v * (1 - (1 - f) * s)
    r = np.choose(i, [v, q, p, p, t, v])
    g = np.choose(i, [t, v, v, q, p, p])
    b = np.choose(i, [p, p, t, v, v, q])
    return np.stack([r, g, b], axis=-1)


def fast_gradient(w, h, c1, c2, c3):
    c1 = np.array(c1, dtype=np.float32); c2 = np.array(c2, dtype=np.float32)
    c3 = np.array(c3, dtype=np.float32)
    yy, xx = np.mgrid[0:h, 0:w].astype(np.float32)
    t = (xx / max(1, w - 1)) * 0.62 + (yy / max(1, h - 1)) * 0.38
    low = t < 0.5
    tt = np.where(low, t / 0.5, (t - 0.5) / 0.5)
    a = np.where(low[..., None], c1, c2)
    b = np.where(low[..., None], c2, c3)
    return Image.fromarray(np.clip(a + (b - a) * tt[..., None], 0, 255).astype(np.uint8), 'RGB')


def cut_girl(idx):
    p = os.path.join(SRC_DIR, f'{idx}.jpg')
    if not os.path.exists(p):
        p = f'/tmp/anime/{idx}.jpg'
    im = Image.open(p).convert('RGB')
    arr = np.asarray(im).astype(np.int16)
    mx = arr.max(axis=2); mn = arr.min(axis=2)
    white = (mn > 226) & ((mx - mn) < 26)
    mask = Image.fromarray((white * 255).astype(np.uint8), 'L').copy()
    W, H = im.size
    seeds = ([(x, 0) for x in range(0, W, 3)] + [(x, H - 1) for x in range(0, W, 3)]
             + [(0, y) for y in range(0, H, 3)] + [(W - 1, y) for y in range(0, H, 3)])
    for seed in seeds:
        if mask.getpixel(seed) == 255:
            ImageDraw.floodfill(mask, seed, 128)
    m = np.asarray(mask)
    alpha = np.where(m == 128, 0, 255).astype(np.uint8)
    rgba = np.dstack([np.asarray(im), alpha])
    out = Image.fromarray(rgba, 'RGBA').crop(Image.fromarray(rgba, 'RGBA').getbbox())
    r, g, b, a = out.split()
    a = a.filter(ImageFilter.GaussianBlur(0.7))
    return Image.merge('RGBA', (r, g, b, a))


def decorate(img, kind, seed, density=1.0):
    rnd = random.Random(seed)
    W, H = img.size
    layer = Image.new('RGBA', (W, H), (0, 0, 0, 0))
    d = ImageDraw.Draw(layer)
    n = int((W * H) / 9000 * density)
    for _ in range(n):
        x = rnd.randint(0, W); y = rnd.randint(0, H)
        if kind == 'petal':
            s = rnd.randint(4, 11)
            col = rnd.choice([(255, 196, 222), (255, 222, 238), (255, 168, 206), (255, 240, 248)])
            alpha = rnd.randint(40, 110)
            petal = Image.new('RGBA', (s * 3, s * 3), (0, 0, 0, 0))
            pd = ImageDraw.Draw(petal)
            pd.ellipse([s, s * 0.75, s * 2, s * 2.1], fill=col + (alpha,))
            petal = petal.rotate(rnd.randint(0, 360), resample=Image.BICUBIC)
            layer.alpha_composite(petal, (x - s, y - s))
        else:
            r = rnd.randint(2, 6)
            alpha = rnd.randint(60, 150)
            col = rnd.choice([(255, 255, 255), (236, 244, 255), (255, 246, 232)])
            d.polygon([(x, y - r), (x + r * 0.26, y - r * 0.26), (x + r, y),
                       (x + r * 0.26, y + r * 0.26), (x, y + r),
                       (x - r * 0.26, y + r * 0.26), (x - r, y),
                       (x - r * 0.26, y - r * 0.26)], fill=col + (alpha,))
    layer = layer.filter(ImageFilter.GaussianBlur(0.5))
    return Image.alpha_composite(img.convert('RGBA'), layer)


def soft_glow(size, box, color, blur):
    W, H = size
    g = Image.new('RGBA', (W, H), (0, 0, 0, 0))
    ImageDraw.Draw(g).ellipse(box, fill=color)
    return g.filter(ImageFilter.GaussianBlur(blur))


def tinted(girl, tint, amount=0.34, alpha=1.0, sat=1.08):
    """把角色往主题色靠拢，并整体降不透明度，作为背景插画。"""
    arr = np.asarray(girl).astype(np.float32)
    rgb = arr[..., :3] / 255.0
    hsv = rgb_to_hsv(rgb)
    hsv[..., 1] = np.clip(hsv[..., 1] * sat, 0, 1)
    rgb = hsv_to_rgb(hsv)
    t = np.array(tint, dtype=np.float32) / 255.0
    rgb = rgb * (1 - amount) + t * amount
    a = arr[..., 3] * alpha
    out = np.dstack([np.clip(rgb, 0, 1) * 255, a])
    return Image.fromarray(out.astype(np.uint8), 'RGBA')


def place(base, girl, x, y):
    base.alpha_composite(girl, (int(x), int(y)))


# ---------------- 头部背景（首页 / 我的） ----------------
def make_header(girl, t, w=750, h=412, girl_h=400, cx=0.80, top=20,
                alpha=0.26, tint_amount=0.45, scrim=0.16, scrim_from=0.35):
    """首页头部几乎被搜索框和图标行占满，角色只做低透明度剪影；
    我的页面右上角是空白区，角色可以完整露脸。"""
    bg = fast_gradient(w, h, t['c1'], t['c2'], t['c3']).convert('RGBA')
    bg = Image.alpha_composite(bg, soft_glow((w, h), [w * 0.30, -h * 0.55, w * 1.25, h * 0.95],
                                             t['tint'] + (64,), int(h * 0.09)))
    bg = decorate(bg, t['deco'], seed=w * 7 + h, density=0.8)

    g = tinted(girl, t['tint'], amount=tint_amount, alpha=alpha)
    g = g.resize((max(1, int(g.width * girl_h / g.height)), girl_h), Image.LANCZOS)
    place(bg, g, int(w * cx - g.width / 2), top)

    if scrim > 0:
        ov = Image.new('RGBA', (w, h), (0, 0, 0, 0))
        od = ImageDraw.Draw(ov)
        for x in range(w):
            tx = x / w
            a = int(255 * scrim * (0.30 + 0.70 * max(0.0, (tx - scrim_from) / max(1e-6, 1 - scrim_from))))
            od.line([(x, 0), (x, h)], fill=t['c1'] + (a,))
        bg = Image.alpha_composite(bg, ov)
    return bg.convert('RGB')


# ---------------- 付款码背景 ----------------
def make_ltp(girl, t, w, h, seed):
    bg = fast_gradient(w, h, t['c2'], t['c3'], t['tint']).convert('RGBA')
    bg = Image.alpha_composite(bg, soft_glow((w, h), [-w * 0.25, -h * 0.12, w * 0.75, h * 0.42],
                                             (255, 255, 255, 110), int(w * 0.09)))
    bg = decorate(bg, t['deco'], seed=seed, density=1.2)

    # 底部大图（会被收钱抽屉半透明压住）
    th = int(h * 0.46)
    g = tinted(girl, t['tint'], amount=0.16, alpha=0.96)
    g = g.resize((max(1, int(g.width * th / g.height)), th), Image.LANCZOS)
    place(bg, g, w - g.width + int(w * 0.03), h - g.height + int(h * 0.01))

    # 顶部探头（露在付款码卡片上方）
    head_h = int(h * 0.115)
    g2 = tinted(girl, t['tint'], amount=0.12, alpha=0.92)
    g2 = g2.resize((max(1, int(g2.width * head_h / g2.height)), head_h), Image.LANCZOS)
    g2 = g2.crop((0, 0, min(g2.width, int(w * 0.36)), head_h))
    place(bg, g2, int(w * 0.60), 0)
    return bg.convert('RGB')


# ---------------- 图标重着色 ----------------
def recolor_icon(im, bg_hue, accent_hue, sat_boost=1.35):
    im = im.convert('RGBA')
    arr = np.asarray(im).astype(np.float32) / 255.0
    hsv = rgb_to_hsv(arr[..., :3])
    hd = hsv[..., 0] * 360.0
    s = hsv[..., 1]
    blue = (hd >= 185) & (hd <= 265) & (s > 0.06)
    gold = ((hd <= 65) | (hd >= 345)) & (s > 0.06)
    hd[blue] = bg_hue + (hd[blue] - 220) * 0.10
    hd[gold] = accent_hue + (hd[gold] - 30) * 0.10
    hsv[..., 0] = (hd % 360) / 360.0
    hsv[..., 1] = np.clip(s * sat_boost, 0, 0.92)
    rgb = hsv_to_rgb(hsv)
    out = np.dstack([np.clip(rgb, 0, 1), arr[..., 3]])
    return Image.fromarray((out * 255).astype(np.uint8), 'RGBA')


def hexs(rgb):
    return '#%02X%02X%02X' % tuple(int(v) for v in rgb)


def build(tid, t):
    d = os.path.join(OUT, tid)
    if os.path.exists(d):
        shutil.rmtree(d)
    shutil.copytree(BASE, d)
    girl = cut_girl(t['src'])
    girl.save(f'/tmp/anime/girl_{tid}.png')

    make_header(girl, t).save(os.path.join(d, 'home_navi_bg'), format='PNG')
    make_header(girl, t, girl_h=300, cx=0.52, top=64, alpha=0.92,
                tint_amount=0.16, scrim=0.10, scrim_from=0.55).save(
        os.path.join(d, 'me_navi_bg'), format='PNG')

    make_ltp(girl, t, 1080, 2160, seed=11).save(os.path.join(d, 'ltp', 'background_2x1'), format='PNG')
    make_ltp(girl, t, 1080, 1921, seed=12).save(os.path.join(d, 'ltp', 'background_16x9'), format='PNG')
    make_ltp(girl, t, 1080, 1440, seed=13).save(os.path.join(d, 'ltp', 'background_4x3'), format='PNG')

    skip = {'home_navi_bg', 'me_navi_bg', 'meta.json', 'ltp/meta.json',
            'ltp/background_2x1', 'ltp/background_16x9', 'ltp/background_4x3'}
    for root, dirs, files in os.walk(d):
        for f in files:
            p = os.path.join(root, f)
            rel = os.path.relpath(p, d)
            if rel in skip or f.endswith('.json'):
                continue
            try:
                im = Image.open(p)
            except Exception:
                continue
            if f == 'tab_bar_bg_200':
                continue
            if f == 'dark#tab_bar_bg_200':
                arr = np.asarray(im.convert('RGBA')).astype(np.float32)
                base = np.array(t['c1'], dtype=np.float32)
                arr[..., :3] = base * (arr[..., :3].mean(axis=2, keepdims=True) / max(1.0, arr[..., :3].mean()))
                Image.fromarray(np.clip(arr, 0, 255).astype(np.uint8), 'RGBA').save(p, format='PNG')
                continue
            try:
                recolor_icon(im, t['bg_hue'], t['accent_hue']).save(p, format='PNG')
            except Exception:
                pass

    mask_hex = hexs(t['mask'])
    accent = hexs(t['c3'])
    accent_dark = hexs(t['tint'])
    for mf in [os.path.join(d, 'meta.json'), os.path.join(d, 'ltp', 'meta.json')]:
        s = open(mf, encoding='utf-8').read()
        s = s.replace('#081533', mask_hex).replace('#061029', mask_hex)
        s = s.replace('#A6723A', accent).replace('#D9AB77', accent_dark)
        s = s.replace('#D9B58D', accent_dark).replace('#F9ECD2', '#FFFFFF')
        s = s.replace('"description":"财富黑卡专享支付宝皮肤"',
                      '"description":"%s · 二次元美化"' % t['name'])
        s = s.replace('"skinId":"SKINChohotheme"', '"skinId":"SKINChobeautify_%s"' % tid)
        open(mf, 'w', encoding='utf-8').write(s)

    lines = []
    for root, dirs, files in os.walk(d):
        for f in files:
            rel = os.path.relpath(os.path.join(root, f), d)
            if rel == 'files.txt':
                continue
            lines.append(rel)
    lines.sort()
    open(os.path.join(d, 'files.txt'), 'w', encoding='utf-8').write('\n'.join(lines) + '\n')
    return d


def main():
    keep = set(THEMES.keys())
    for name in os.listdir(OUT):
        p = os.path.join(OUT, name)
        if os.path.isdir(p) and name not in keep:
            shutil.rmtree(p)
            print('removed old theme', name)
    meta = []
    for tid, t in THEMES.items():
        build(tid, t)
        meta.append(dict(id=tid, name=t['name'], desc=t['desc'],
                         bg=hexs(t['c1']), accent=hexs(t['c3'])))
        print('generated', tid)
    open('/root/workspace/AlipayBeautify/app/src/main/assets/themes.json', 'w', encoding='utf-8').write(
        json.dumps(meta, ensure_ascii=False, indent=2))
    print('themes.json updated')


if __name__ == '__main__':
    main()
