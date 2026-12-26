"""Packs The Bell Foundry: walls from Blender (pieces.py bells <dir>), things from Grok's sheets (docs/from_grok/act3), and his floor laid flat for the game's camera. bells_sheet.py <dir> [chains <floor.png>]: the same things between the rails of The Chain Walk"""
import os, sys, json, re, math, numpy as np, cv2
from PIL import Image, ImageFilter
from scipy import ndimage as nd
H = os.path.dirname(os.path.abspath(__file__)); A = H + '/../../docs/from_grok/act3/'; O = H + '/../../web/world/'; R = sys.argv[1]; NAME = sys.argv[2] if len(sys.argv) > 2 else 'bells'
src = open(H + '/salt.py').read(); exec(re.search(r'def cut\(.*?\n(?=P1, P2)', src, re.S).group(0).replace('(24, 40, 48, 255)', '(10, 8, 10, 255)')); exec(re.search(r'def soft\(.*?\n(?=if R:)', src, re.S).group(0)); B = json.load(open(R + '/anchors.json')); it = {n: baked(n) for n in B}
g = lambda sheet, cols, i, h, foot, shade=1.25: cut(sheet, (1536 // cols * (i % cols) + 4, 512 * (i // cols) + 4, 1536 // cols * (i % cols + 1) - 4, 512 * (i // cols + 1) - 4), h, foot, shade); big = lambda *a: g('props_big', 3, *a); small = lambda *a: g('props_small', 4, *a); up = lambda *a: g('standing', 3, *a)
flip = lambda t: (t[0].transpose(Image.FLIP_LEFT_RIGHT), t[0].width - t[1], t[2])
it['p0'] = big(0, 200, .84); it['p1'] = big(1, 104, .78); it['p2'] = big(4, 190, .84); it['p3'] = big(5, 96, .72); it['p4'] = small(2, 140, .78); it['p5'] = small(3, 170, .88); it['p6'] = small(4, 112, .72); it['p7'] = up(5, 172, .84); it['p8'] = small(1, 92, .8); it['p9'] = small(7, 62, .7)
it['cruc'] = big(2, 142, .86, 1.35); it['s0'] = big(3, 128, .92, 1.45); it['s1'] = flip(big(3, 116, .92, 1.45)); it['s2'] = big(3, 122, .92, 1.3); it['sx'] = small(1, 46, .7, 1.2)
it['o2'] = up(4, 170, .86); it['pil0'] = up(0, 232, .9, 1.35); it['pil1'] = flip(it['pil0']); it['light'] = up(3, 226, .95, 1.35); it['post'] = it['cap']
if NAME != 'bells': [it.pop(n) for n in ('p5', 'p7')]; it['p5'] = flip(it['p2']); it['p7'] = flip(it['p4'])
it['pot'] = small(6, 96, .84, 1.3) #; it['pot'] = small(6, 96, .84, 1.3)
S = sorted(it.items(), key=lambda t: -t[1][0].height); W = 2048; x = y = h = 0; M = {}
for n, (im, ax, ay) in S:
    if x + im.width + 2 > W: x = 0; y += h + 2; h = 0
    M[n] = [x, y, im.width, im.height, round(ax, 1), round(ay, 1)]; x += im.width + 2; h = max(h, im.height)
s = Image.new('RGBA', (W, y + h))
for n, (im, _, _) in S: s.paste(im, tuple(M[n][:2]))
s.save(O + NAME + '.webp', quality=82, method=6, alpha_quality=80); json.dump(M, open(O + NAME + '.json', 'w'), separators=(',', ':')); print(NAME, len(S), s.size, os.path.getsize(O + NAME + '.webp') // 1024, 'KB'); b = Image.new('RGB', s.size, (74, 66, 66)); b.paste(s, (0, 0), s); b.save('/tmp/bells.png')
if NAME != 'bells': Image.open(sys.argv[3]).convert('RGB').point(lambda v: min(255, int(v * 1.28 + 3))).save(O + 'g_plate.webp', quality=68, method=6); print('g_plate', os.path.getsize(O + 'g_plate.webp') // 1024, 'KB'); sys.exit()
# the floor: two units of ground turned to the game's camera. It repeats over 1000 x 560 points
f = cv2.imread(A + 'floor.webp'); f = cv2.convertScaleAbs(cv2.GaussianBlur(f, (0, 0), .9), alpha=1.55, beta=6); f = np.tile(f, (2, 2, 1)); u, v = np.meshgrid(np.arange(1000, dtype='f4') - 500, (np.arange(560, dtype='f4') - 280) / .56); k = 1024 / (1000 / math.sqrt(2)); a = ((u + v) / math.sqrt(2) * k) % 1024; c = ((v - u) / math.sqrt(2) * k) % 1024
cv2.imwrite(O + 'g_bells.webp', cv2.remap(f, a.astype('f4'), c.astype('f4'), cv2.INTER_LINEAR), [cv2.IMWRITE_WEBP_QUALITY, 70]); print('g_bells', os.path.getsize(O + 'g_bells.webp') // 1024, 'KB')
