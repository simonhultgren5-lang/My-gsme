"""Cuts the paintings and the icon sheet the owner sent into game files: cut-art.py <folder with the pictures>"""
from PIL import Image, ImageFilter
import numpy as np, sys
A = sys.argv[1].rstrip('/') + '/'
def art(f):
    im = Image.open(A + f).convert('RGB'); W = im.width; s = W / 1080
    return im.crop((0, int(361 * s), W, int(1979 * s)))  # the painting sits between two black bars of a phone screenshot
t = art('f6504de2-image.jpg'); t.resize((760, 1140 * t.height // t.width * 760 // 1140), Image.LANCZOS).save('web/art/title.webp', quality=82, method=6)
for f, n in (('cb48bff4', 'elder'), ('0935f933', 'merchant'), ('d8b9fbf6', 'smith')):
    p = art(f + '-image.jpg'); p = p.crop((0, 0, p.width, int(p.width * 1.12))); p.resize((460, int(460 * 1.12)), Image.LANCZOS).save(f'web/art/people/{n}.webp', quality=82, method=6)
im = Image.open(A + '192e320c-image.jpg').convert('RGB'); c = im.width / 6
K = 'weapon_1 weapon_3 weapon_2 rapier fang spear cleaver staff flail pick bow trident chakram gloves_3 gloves_2 gloves_1 cuirass_3 cuirass_1 cuirass_2 amulet_3 amulet_2 amulet_1 anvil cleave bolt flame_wave dash bag ruby tree flask'.split()
LATER = 'rapier fang spear cleaver staff flail pick bow trident chakram ruby flask'.split()
bg = np.asarray(im).astype(int)[2:8, 2:8].reshape(-1, 3).mean(0); sheet = Image.new('RGB', (880, 440), (60, 34, 30))
for i, k in enumerate(K):
    x, y = (i % 6) * c, (i // 6) * c; q = im.crop((round(x), round(y), round(x + c), round(y + c))); d = np.abs(np.asarray(q).astype(int) - bg).max(axis=2); h, w = d.shape
    out = np.zeros((h, w), bool); st = [(r, e) for r in range(h) for e in (0, w - 1)] + [(e, r) for r in range(w) for e in (0, h - 1)]
    while st:  # only the background that hangs together with the edge
        r, e = st.pop()
        if r < 0 or e < 0 or r >= h or e >= w or out[r, e] or d[r, e] > 14: continue
        out[r, e] = True; st += [(r + 1, e), (r - 1, e), (r, e + 1), (r, e - 1)]
    al = Image.fromarray((~out * 255).astype('uint8')).filter(ImageFilter.GaussianBlur(.8)).point(lambda v: max(0, min(255, int((v - 110) * 2)))); q = q.convert('RGBA'); q.putalpha(al)
    q = q.crop(al.point(lambda v: 255 if v > 60 else 0).getbbox()); s = 122 / max(q.size); q = q.resize((max(1, round(q.width * s)), max(1, round(q.height * s))), Image.LANCZOS)
    o = Image.new('RGBA', (128, 128)); o.paste(q, ((128 - q.width) // 2, (128 - q.height) // 2)); o.save(f"web/{'art/later' if k in LATER else 'icons'}/{k}.webp", quality=88); p = o.resize((104, 104)); sheet.paste(p, (i % 8 * 110 + 3, i // 8 * 110 + 3), p)
sheet.save('/tmp/icons_cut.png')
