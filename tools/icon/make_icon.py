"""Build every app icon file from the maintainer's logo drawing.

Input: the drawing on a transparent background. The script draws the ruled
diary page behind it (Android adaptive icons need the page with extra margin
as a separate layer), fits the drawing inside Android's safe zone, and writes
the launcher, monochrome, notification and store icons plus the small mark
for the app's top bar.
"""
import os, random, sys
from PIL import Image, ImageDraw, ImageFilter

src, res, store = sys.argv[1], sys.argv[2], sys.argv[3]
# The logo drawing on a transparent background (any square size).
ART = Image.open(src).convert('RGBA')
S = 2000                              # the visible 72dp, in the page's measured units
PAD = S // 4                          # 108dp canvas = 72dp + 2 x 18dp
FULL = S + 2 * PAD
PAPER = (246, 239, 224); LINE = (206, 208, 207); MARGIN = (218, 157, 144)
LINE_TOP, LINE_STEP, LINE_H = 305, 355, 26     # measured from the first logo's page
MARGIN_X0, MARGIN_X1 = 292, 335
SAFE = 33 / 36                                 # safe zone (66dp) as a share of the visible 72dp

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

def fitted(size):
    """The drawing, cropped and scaled so its farthest pixel sits on the safe-zone circle."""
    a = ART.getchannel('A'); box = a.getbbox(); cut = ART.crop(box)
    cx, cy = cut.size[0] / 2, cut.size[1] / 2; px = cut.getchannel('A').load(); r = 1
    for y in range(0, cut.size[1], 4):
        for x in range(0, cut.size[0], 4):
            if px[x, y] > 40: r = max(r, ((x - cx) ** 2 + (y - cy) ** 2) ** 0.5)
    k = (size / 2 * SAFE) / r
    return cut.resize((round(cut.size[0] * k), round(cut.size[1] * k)), Image.LANCZOS)

bg = page()
small = fitted(S); off = ((FULL - small.size[0]) // 2, (FULL - small.size[1]) // 2)
fg = Image.new('RGBA', (FULL, FULL)); fg.alpha_composite(small, off)
white = Image.new('RGBA', small.size, (255, 255, 255, 255))
white.putalpha(small.getchannel('A').point(lambda v: 255 if v > 40 else round(v * 255 / 40)))
mono = Image.new('RGBA', (FULL, FULL)); mono.alpha_composite(white, off)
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
full = bg.convert('RGBA'); full.alpha_composite(fg)
visible = full.crop((PAD, PAD, PAD + S, PAD + S)).convert('RGB')
visible.resize((512, 512), Image.LANCZOS).save(os.path.join(store, 'icon.png'), optimize=True)
# small mark for the app's top bar (drawing only, transparent)
cut = ART.crop(ART.getchannel('A').getbbox()); h = 192
mark = cut.resize((round(cut.size[0] * h / cut.size[1]), h), Image.LANCZOS)
nd = os.path.join(res, 'drawable-nodpi'); os.makedirs(nd, exist_ok=True)
mark.save(os.path.join(nd, 'logo_mark.png'), optimize=True)
visible.resize((512, 512)).save(os.path.join(os.path.dirname(os.path.abspath(__file__)), 'icon-check.png'))
print('ok')
