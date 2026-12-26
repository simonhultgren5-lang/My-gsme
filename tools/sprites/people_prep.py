"""Makes a villager's sheet ready for smith.py: 1536x1024, and the side view turned so that he looks to the left like all the others.
people_prep.py <sheet> <out.webp> [left]   (left: the side view already looks to the left)"""
import sys
import numpy as np
from PIL import Image, ImageOps
from scipy import ndimage as nd
im = Image.open(sys.argv[1]).convert('RGB').resize((1536, 1024), Image.LANCZOS); a = np.array(im).astype(int); bg = np.median(a[:50, :50].reshape(-1, 3), 0)
fg = np.abs(a - bg).max(2) > 26; cols = nd.binary_closing(nd.binary_opening(fg, iterations=1).sum(0) > 3, iterations=8); lab, n = nd.label(cols); runs = sorted(((s[0].stop - s[0].start, s[0].start, s[0].stop) for s in nd.find_objects(lab)), reverse=True)[:3]; runs = sorted(r[1:] for r in runs)
print('front, side, back', runs, 'rows', np.flatnonzero(fg.sum(1) > 4)[[0, -1]])
x0, x1 = (runs[0][1] + runs[1][0]) // 2, (runs[1][1] + runs[2][0]) // 2; 
if 'left' not in sys.argv: im.paste(ImageOps.mirror(im.crop((x0, 0, x1, 1024))), (x0, 0)); print('side turned between', x0, x1)
im.save(sys.argv[2], quality=95, method=6)
