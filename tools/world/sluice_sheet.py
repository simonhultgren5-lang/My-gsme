"""Packs The Empty Sluice: walls from Blender (pieces.py sluice <dir>) and the things from ChatGPT's sheet props_3. sluice_sheet.py <dir>"""
import os, sys, json, re, numpy as np
from PIL import Image, ImageFilter
from scipy import ndimage as nd
H = os.path.dirname(os.path.abspath(__file__)); A = H + '/../../docs/from_chatgpt/act2/'; O = H + '/../../web/world/'; R = sys.argv[1]
src = open(H + '/salt.py').read(); exec(re.search(r'def cut\(.*?\n(?=P1, P2)', src, re.S).group(0)); exec(re.search(r'def soft\(.*?\n(?=if R:)', src, re.S).group(0)); B = json.load(open(R + '/anchors.json'))
P1, P3 = 'props_1', 'props_3'; W0 = Image.open(A + P3 + '.webp').width / 2048; bx = lambda *b: tuple(int(v * W0) for v in b); it = {n: baked(n) for n in B}
it['wheel'] = cut(P3, bx(90, 140, 510, 700), 150, .86); it['spoutx'] = cut(P3, bx(540, 120, 1000, 660), 150, .84); it['grate'] = cut(P3, bx(1020, 240, 1560, 610), 92, .5)
im, ax, ay = it['spoutx']; it['spouty'] = (im.transpose(Image.FLIP_LEFT_RIGHT), im.width - ax, ay)
it['pil0'] = cut(P3, bx(1580, 80, 1960, 700), 225, .87); it['pil1'] = cut(P3, bx(550, 820, 1010, 1300), 118, .72); it['p0'] = cut(P3, bx(550, 820, 1010, 1300), 104, .78); it['p1'] = cut(P3, bx(1500, 860, 2020, 1290), 96, .7); it['p2'] = cut(P3, bx(1010, 720, 1510, 1300), 140, .84)
it['light'] = cut(P1, (490, 510, 690, 1015), 235, .98); it['light'] = (it['light'][0], 44, it['light'][2]); it['post'] = it['cap']
F = Image.open(O + 'pans.webp').convert('RGBA'); J = json.load(open(O + 'pans.json'))
for n in ('s0', 's1', 's2', 'sx'): x, y, w, h, ax, ay = J[n]; it[n] = (F.crop((x, y, x + w, y + h)), ax, ay)
S = sorted(it.items(), key=lambda t: -t[1][0].height); W = 2048; x = y = h = 0; M = {}
for n, (im, ax, ay) in S:
    if x + im.width + 2 > W: x = 0; y += h + 2; h = 0
    M[n] = [x, y, im.width, im.height, round(ax, 1), round(ay, 1)]; x += im.width + 2; h = max(h, im.height)
s = Image.new('RGBA', (W, y + h))
for n, (im, _, _) in S: s.paste(im, tuple(M[n][:2]))
s.save(O + 'sluice.webp', quality=82, method=6, alpha_quality=80); json.dump(M, open(O + 'sluice.json', 'w'), separators=(',', ':')); print('sluice', len(S), s.size, os.path.getsize(O + 'sluice.webp') // 1024, 'KB'); b = Image.new('RGB', s.size, (74, 92, 98)); b.paste(s, (0, 0), s); b.save('/tmp/sluice.png')
