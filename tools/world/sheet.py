"""Trims the pieces of one zone and packs them into one sheet: sheet.py <pieces dir> <out name> [quality]"""
import sys, json, os
from PIL import Image
import numpy as np
def soft(im):
    """Shadows run out before the picture ends."""
    a = np.asarray(im).copy(); h, w = a.shape[:2]; ramp = lambda n, k: np.clip(np.arange(n) / k, 0, 1); m = np.minimum(ramp(w, 24), ramp(w, 44)[::-1])[None] * np.minimum(ramp(h, 24), ramp(h, 24)[::-1])[:, None]; a[..., 3] = a[..., 3] * m; return Image.fromarray(a)
src, out = sys.argv[1:3]; q = int(sys.argv[3]) if len(sys.argv) > 3 else 80; A = json.load(open(src + '/anchors.json')); it = []
for n, (ax, ay) in A.items():
    im = Image.open(f'{src}/{n}.png').convert('RGBA'); im = im if n[0] in 'wfd' else soft(im); b = im.getchannel('A').point(lambda v: 255 if v > 8 else 0).getbbox()
    if b: it.append((n, im.crop(b), ax - b[0], ay - b[1]))
it.sort(key=lambda t: -t[1].height); W = 2048 if sum(i.width * i.height for _, i, _, _ in it) > 7e5 else 512; x = y = h = 0; m = {}
for n, i, ax, ay in it:
    if x + i.width + 2 > W: x = 0; y += h + 2; h = 0
    m[n] = [x, y, i.width, i.height, round(ax, 1), round(ay, 1)]; x += i.width + 2; h = max(h, i.height)
s = Image.new('RGBA', (W, y + h))
for n, i, _, _ in it: s.paste(i, tuple(m[n][:2]))
assert s.height <= 2048, s.size
s.save(out + '.webp', quality=q, method=6, alpha_quality=80); json.dump(m, open(out + '.json', 'w'), separators=(',', ':')); print(os.path.basename(out), len(it), s.size, os.path.getsize(out + '.webp') // 1024, 'KB')
