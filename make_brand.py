from PIL import Image, ImageDraw, ImageFont
import numpy as np, os

OUT = '/home/claude/work/Oiokart'
frame = Image.open('/home/claude/work/frames/f_03.png').convert('RGB')

# ---------- 1. wordmark as an alpha mask (black ink on transparent) ----------
box = (300, 728, 1085, 1000)
crop = np.array(frame.crop(box)).astype(float)
lum = crop.mean(axis=2)
alpha = np.clip((238 - lum) / (238 - 195), 0, 1) * 255  # solid ink below 195, soft 1px edge up to 238
rgba = np.zeros(crop.shape[:2] + (4,), dtype=np.uint8)
rgba[..., 3] = alpha.astype(np.uint8)          # black RGB, alpha carries the ink
wm = Image.fromarray(rgba, 'RGBA')
bb = wm.getbbox()
wm = wm.crop(bb)
wm.save(f'{OUT}/app/src/main/res/drawable-nodpi/oiokart_wordmark.png')
print('wordmark', wm.size)

# ---------- 2. the mark, drawn from measured geometry (624-unit grid) ----------
def rr(d, x, y, w, h, r, fill, S):
    d.rounded_rectangle([x*S, y*S, (x+w)*S - 1, (y+h)*S - 1], radius=r*S, fill=fill)

def render_mark(px, ring=(179,179,179,255), body=(0,0,0,255), core=(255,255,255,255)):
    S = px / 624.0
    big = Image.new('RGBA', (px*2, px*2), (0,0,0,0))
    d = ImageDraw.Draw(big); S2 = S*2
    rr(d, 62, 0, 500, 624, 62, ring, S2)
    rr(d, 0, 63, 624, 500, 62, ring, S2)
    rr(d, 125, 63, 374, 499, 3, body, S2)
    rr(d, 62, 126, 500, 374, 3, body, S2)
    rr(d, 188, 189, 248, 248, 6, ring, S2)
    rr(d, 250, 251, 124, 124, 3, core, S2)
    return big.resize((px, px), Image.LANCZOS)

def icon(size, bg=(255,255,255,255), mark_frac=0.62, radius_frac=0.0):
    img = Image.new('RGBA', (size, size), bg)
    m = render_mark(int(size*mark_frac))
    o = (size - m.width)//2
    img.alpha_composite(m, (o, o))
    if radius_frac:
        mask = Image.new('L', (size, size), 0)
        ImageDraw.Draw(mask).rounded_rectangle([0,0,size-1,size-1], radius=int(size*radius_frac), fill=255)
        img.putalpha(mask)
    return img

icon(512).save(f'{OUT}/store/icon-512.png')
render_mark(1024).save(f'{OUT}/docs/logo-mark.png')

# ---------- 3. social preview (1280x640) and Play feature graphic (1024x500) ----------
def banner(w, h, path):
    img = Image.new('RGBA', (w, h), (255,255,255,255))
    d = ImageDraw.Draw(img)
    # pixel-step border strip along the bottom, echoing the notched logo corners
    u = h // 20
    for i in range(0, w // u + 1):
        if i % 2 == 0:
            d.rectangle([i*u, h-u, i*u+u-1, h], fill=(179,179,179,255))
    mh = int(h*0.52)
    m = render_mark(mh)
    wmw = int(w*0.40)
    wm2 = wm.resize((wmw, int(wm.height * wmw / wm.width)), Image.LANCZOS)
    gap = int(h*0.09)
    total = m.width + gap + wm2.width
    x0 = (w - total)//2
    y0 = (h - m.height)//2 - u//2
    img.alpha_composite(m, (x0, y0))
    img.alpha_composite(wm2, (x0 + m.width + gap, y0 + (m.height - wm2.height)//2))
    img.convert('RGB').save(path)

banner(1280, 640, f'{OUT}/docs/social-preview.png')
banner(1024, 500, f'{OUT}/store/feature-graphic-1024x500.png')
print('brand done')

# ---------- 4. title-only crop (no tagline) for compact headers ----------
a = np.array(wm)[..., 3]
rows = (a > 40).any(axis=1)
y = 0
while not rows[y]: y += 1
start = y
while rows[y]: y += 1
wm.crop((0, start, wm.width, y)).save(f'{OUT}/app/src/main/res/drawable-nodpi/oiokart_title.png')
