"""Trims the frames and packs them into one sheet: pack.py <frames dir> <out name> [size as a share]"""
import sys, glob, os, json
from PIL import Image
src, out = sys.argv[1:3]; k = float(sys.argv[3]) if len(sys.argv) > 3 else 1; it = []
for f in sorted(glob.glob(src + '/*.png')):
    im = Image.open(f).convert('RGBA')
    if k != 1: im = im.resize((round(im.width * k),) * 2, Image.LANCZOS)
    b = im.getchannel('A').point(lambda v: 255 if v > 6 else 0).getbbox()
    if b: it.append((os.path.basename(f)[:-4], im.crop(b), b, im.width))
it.sort(key=lambda t: -t[1].height); W = 2048; x = y = h = 0; pos = {}; cell = it[0][3]
for n, i, b, _ in it:
    if x + i.width + 2 > W: x = 0; y += h + 2; h = 0
    pos[n] = (x, y, i.width, i.height, b[0], b[1]); x += i.width + 2; h = max(h, i.height)
sh = Image.new('RGBA', (W, y + h))
for n, i, _, _ in it: sh.paste(i, pos[n][:2])
sh.save(out + '.webp', quality=84, method=6); acts = {}
names = [os.path.basename(f)[:-4] for f in glob.glob(src + '/*.png')]
for n in sorted(names): a, d, f = n.rsplit('_', 2); acts.setdefault(a, [[] for _ in range(8)])[int(d)].append(pos.get(n))  # null: nothing to see in that frame
json.dump({'cell': cell, 'acts': acts}, open(out + '.json', 'w'), separators=(',', ':'))
print(os.path.basename(out), len(it), 'frames', sh.size, os.path.getsize(out + '.webp') // 1024, 'KB')
