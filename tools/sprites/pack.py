"""Trims the frames and packs them into one sheet: pack.py <frames dir> <out name> [size as a share]"""
import sys, glob, os, json
from PIL import Image, ImageFilter
src, out = sys.argv[1:3]; k = float(sys.argv[3]) if len(sys.argv) > 3 else 1; it = []
for f in sorted(glob.glob(src + '/*.png')):
    im = Image.open(f).convert('RGBA')
    if k != 1: im = im.resize((round(im.width * k),) * 2, Image.LANCZOS)
    if 'weapon' not in out:
        # a dark edge, so every figure stands out from any ground
        al = im.getchannel('A'); wide = al.filter(ImageFilter.MaxFilter(3)).filter(ImageFilter.GaussianBlur(.6)).point(lambda v: min(235, int(v * 1.15)))
        edge = Image.new('RGBA', im.size, (10, 6, 6, 0)); edge.putalpha(wide); edge.alpha_composite(im); im = edge
    b = im.getchannel('A').point(lambda v: 255 if v > 6 else 0).getbbox()
    if b: it.append((os.path.basename(f)[:-4], im.crop(b), b, im.width))
it.sort(key=lambda t: -t[1].height); W = 2048; x = y = h = 0; pos = {}; cell = it[0][3]
for n, i, b, _ in it:
    if x + i.width + 2 > W: x = 0; y += h + 2; h = 0
    pos[n] = (x, y, i.width, i.height, b[0], b[1]); x += i.width + 2; h = max(h, i.height)
sh = Image.new('RGBA', (W, y + h))
for n, i, _, _ in it: sh.paste(i, pos[n][:2])
if os.path.isdir(src.rstrip('/') + '_hot'):  # the glowing steel, laid out exactly like the weapon itself
    hs = Image.new('RGBA', (W, y + h), (255, 255, 255, 0))
    for n, i, b, _ in it: hs.paste(Image.open(f"{src.rstrip('/')}_hot/{n}.png").crop(b), pos[n][:2])
    hs.save(out + '_hot.webp', quality=10, alpha_quality=70, method=6); open(out + '_hot.json', 'w').write('{}')
own = os.path.basename(out).startswith(('hero', 'weapon'))
sh.save(out + '.webp', quality=80 if own else 74, alpha_quality=100 if own else 40, method=6); acts = {}  # the enemies have large flat areas: a rougher edge saves a third
names = [os.path.basename(f)[:-4] for f in glob.glob(src + '/*.png')]
for n in sorted(names, key=lambda n: (n.rsplit('_', 2)[0], int(n.rsplit('_', 2)[1]), int(n.rsplit('_', 2)[2]))):
    a, d, f = n.rsplit('_', 2); L = acts.setdefault(a, [])
    while len(L) <= int(d): L.append([])
    L[int(d)].append(pos.get(n))  # null: nothing to see in that frame
json.dump({'cell': cell, 'acts': acts}, open(out + '.json', 'w'), separators=(',', ':'))
print(os.path.basename(out), len(it), 'frames', sh.size, os.path.getsize(out + '.webp') // 1024, 'KB')
