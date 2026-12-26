"""Darker and stronger colours for frames that were drawn for a bright place: tone.py <frames dir> <cell px> <light> <colour> <contrast>"""
import sys, glob
from PIL import Image, ImageEnhance
from concurrent.futures import ThreadPoolExecutor
d, c, l, s, k = sys.argv[1], int(sys.argv[2]), *map(float, sys.argv[3:6])
def one(f):
    a = Image.open(f).convert('RGBA'); a = a.resize((c, c), Image.LANCZOS) if a.size[0] != c else a; al = a.getchannel('A'); r = a.convert('RGB')
    r = ImageEnhance.Contrast(ImageEnhance.Color(r).enhance(s)).enhance(1); r = r.point([min(255, int(255 * (v / 255) ** k * l)) for v in range(256)] * 3); r.putalpha(al); r.save(f)
with ThreadPoolExecutor(2) as p: list(p.map(one, glob.glob(d + '/*.png')))
