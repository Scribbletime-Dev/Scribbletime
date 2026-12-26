"""Build every app icon file from the maintainer's logo drawing.

The logo (scribbletime-logo.png, 2000x2000) is the visible part of the icon:
a drawing on a ruled diary page. Android adaptive icons need the drawing and
the page as separate layers, plus extra page around the edges, so this script
rebuilds the page and lifts the drawing off it.
"""
import os, random, sys
from PIL import Image, ImageDraw, ImageFilter

src, res, store = sys.argv[1], sys.argv[2], sys.argv[3]
LOGO = Image.open(src).convert('RGB')
S = LOGO.size[0]                      # 2000: the visible 72dp
PAD = S // 4                          # 108dp canvas = 72dp + 2 x 18dp
FULL = S + 2 * PAD
PAPER = (246, 239, 224); LINE = (206, 208, 207); MARGIN = (218, 157, 144)
LINE_TOP, LINE_STEP, LINE_H = 305, 355, 26     # measured from the logo
MARGIN_X0, MARGIN_X1 = 292, 335
OPACITY = 0.77                                  # drawing is slightly see-through

def page():
    im = Image.new('RGB', (FULL, FULL), PAPER); d = ImageDraw.Draw(im)
    y = LINE_TOP + PAD
    while y - LINE_STEP > -LINE_H: y -= LINE_STEP
    while y < FULL:
        d.rectangle([0, y, FULL, y + LINE_H - 1], fill=LINE); y += LINE_STEP
    d.rectangle([MARGIN_X0 + PAD, 0, MARGIN_X1 + PAD, FULL], fill=MARGIN)
    return im

def grain(im, seed=7):
    rnd = random.Random(seed); n = Image.new('L', (FULL // 4, FULL // 4)); p = n.load()
    for y in range(n.size[1]):
        for x in range(n.size[0]): p[x, y] = rnd.randint(0, 255)
    n = n.resize((FULL, FULL), Image.BICUBIC)
    g = Image.new('RGB', (FULL, FULL), (90, 70, 45))
    return Image.composite(g, im, n.point(lambda v: max(0, v - 128) // 12))

def drawing(bg):
    """Lift the drawing off the page: ink is dark, the rays are saturated."""
    out = Image.new('RGBA', (S, S)); o = out.load(); p = LOGO.load(); b = bg.load()
    for y in range(S):
        for x in range(S):
            r, g, bl = p[x, y]; lum = (r + g + bl) / 3; sat = max(r, g, bl) - min(r, g, bl)
            ink = min(1, max(0, (190 - lum) / 35)) if sat < 35 else 0   # the margin line is dark but coloured
            ray = min(1, max(0, (sat - 42) / 22)) if x > MARGIN_X1 + 25 else 0
            m = max(ink, ray)
            if m <= 0: continue
            br = b[x + PAD, y + PAD]
            c = tuple(min(255, max(0, round((v - w * (1 - OPACITY)) / OPACITY))) for v, w in zip((r, g, bl), br))
            o[x, y] = c + (round(255 * OPACITY * m),)
    return out

bg = page()
art = drawing(bg)
# 90%, centred: keeps the rays inside Android's safe zone in round masks
SHRINK = 0.9; small = art.resize((round(S * SHRINK),) * 2, Image.LANCZOS); off = (FULL - small.size[0]) // 2
fg = Image.new('RGBA', (FULL, FULL)); fg.alpha_composite(small, (off, off))
mono_a = art.getchannel('A').point(lambda v: 255 if v > 40 else round(v * 255 / 40))
mono = Image.new('RGBA', (FULL, FULL)); white = Image.new('RGBA', (S, S), (255, 255, 255, 255)); white.putalpha(mono_a)
mono.alpha_composite(white.resize(small.size, Image.LANCZOS), (off, off))
bg = grain(bg)

for d, f in {'mdpi': 1, 'hdpi': 1.5, 'xhdpi': 2, 'xxhdpi': 3, 'xxxhdpi': 4}.items():
    C = round(108 * f); out = os.path.join(res, f'mipmap-{d}'); os.makedirs(out, exist_ok=True)
    bg.resize((C, C), Image.LANCZOS).save(os.path.join(out, 'ic_launcher_background.png'), optimize=True)
    fg.resize((C, C), Image.LANCZOS).save(os.path.join(out, 'ic_launcher_foreground.png'), optimize=True)
    mono.resize((C, C), Image.LANCZOS).save(os.path.join(out, 'ic_launcher_monochrome.png'), optimize=True)
    # notification icon: the drawing alone, white, 22dp inside 24dp
    N = round(24 * f); box = white.getbbox(); cut = white.crop(box)
    side = max(cut.size); sq = Image.new('RGBA', (side, side)); sq.alpha_composite(cut, ((side - cut.size[0]) // 2, (side - cut.size[1]) // 2))
    inner = round(22 * f); ic = Image.new('RGBA', (N, N)); ic.alpha_composite(sq.resize((inner, inner), Image.LANCZOS), ((N - inner) // 2, (N - inner) // 2))
    nd = os.path.join(res, f'drawable-{d}'); os.makedirs(nd, exist_ok=True)
    ic.save(os.path.join(nd, 'ic_notification.png'), optimize=True)

os.makedirs(store, exist_ok=True)
LOGO.resize((512, 512), Image.LANCZOS).save(os.path.join(store, 'icon.png'), optimize=True)
# check image next to the script (git-ignored): rebuilt icon vs original
rebuilt = bg.copy().convert('RGBA'); rebuilt.alpha_composite(fg)
chk = Image.new('RGB', (1024, 512), (47, 59, 82))
chk.paste(LOGO.resize((512, 512)), (0, 0)); chk.paste(rebuilt.crop((PAD, PAD, PAD + S, PAD + S)).convert('RGB').resize((512, 512)), (512, 0))
chk.save(os.path.join(os.path.dirname(os.path.abspath(__file__)), 'icon-check.png'))
print('ok')
