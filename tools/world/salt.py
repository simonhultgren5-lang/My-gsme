"""The White Ford from ChatGPT's own pictures (docs/from_chatgpt/act2): ground laid down in the game's angle, his things cut out, and the field walls in chalk and salt. No Blender needed.
salt.py"""
import os, json, numpy as np
from PIL import Image, ImageFilter
from scipy import ndimage as nd
H = os.path.dirname(os.path.abspath(__file__)); A = H + '/../../docs/from_chatgpt/act2/'; O = H + '/../../web/world/'; rng = np.random.default_rng(3)
def lay(src, period, light=1.0, sat=1.0):
    """A square tile seen by the game's camera. The picture repeats both ways because the period goes evenly into two units."""
    ss = 2; W, Hh = 1000 * ss, 560 * ss; t = np.asarray(src, float) if not isinstance(src, str) else np.asarray(Image.open(A + src + '.webp').convert('RGB'), float); n = t.shape[0]
    X, Y = np.meshgrid((np.arange(W) + .5) / ss / 250 - 2, ((np.arange(Hh) + .5) / ss / 250 - 1.12) / .56); x, y = (X + Y) / 2, (Y - X) / 2
    u, v = (x / period * n), (y / period * n); im = np.stack([nd.map_coordinates(t[..., c], [v % n, u % n], order=1, mode='grid-wrap') for c in range(3)], -1)
    g = im.mean(-1, keepdims=True); im = (g + (im - g) * sat) * light; return Image.fromarray(im.clip(0, 255).astype('u1')).resize((1000, 560), Image.LANCZOS)
def noise(n, beta, lo, hi):
    f = np.fft.fftfreq(n, 1 / n); f = np.hypot(*np.meshgrid(f, f)); f[0, 0] = 1; z = np.fft.ifft2(np.fft.fft2(rng.normal(size=(n, n))) * f ** (-beta / 2) * ((f >= lo) & (f <= hi))).real; return (z - z.mean()) / z.std()
def water(n=1024):
    """Shallow turquoise water over pale stones, with a net of light."""
    bed = np.asarray(Image.open(A + 'ground_ford.webp').convert('RGB'), float); deep = noise(n, 3, 1, 10)[..., None]; a, b = noise(n, 2.6, 5, 40), noise(n, 2.6, 5, 40); net = np.exp(-np.abs(a) * 7) + np.exp(-np.abs(b) * 7)
    c = np.array([70, 158, 166.]) * (1 - .16 * deep.clip(-1.5, 1.5)); im = bed * np.array([.42, .62, .62]) * .62 + c * .55; im = im + (net * 34 * (1 + .4 * deep[..., 0]))[..., None] * np.array([.8, 1, 1]); return im.clip(0, 255)
for n, im in {'ford': lay('ground_ford', 2, 1.12, .9), 'water': lay(water(), 2), 'pans': lay('ground_pans', 2, .92), 'rope': lay('ground_rope', 1, 1.1), 'sluice': lay('ground_sluice', 1)}.items(): im.save(O + f'g_{n}.webp', quality=68, method=6)
def cut(sheet, box, h, foot=.93, shade=1.0):
    """One thing out of a grey sheet, h points high, with a soft shadow. foot: how far down its middle stands on the ground."""
    a = np.asarray(Image.open(A + sheet + '.webp').convert('RGB').crop(box), float); d = np.abs(a - np.median(np.r_[a[:6].reshape(-1, 3), a[-6:].reshape(-1, 3)], 0)).max(2); m = nd.binary_opening(d > 15, iterations=1); l, k = nd.label(nd.binary_dilation(m, iterations=3)); s = nd.sum(m, l, range(k + 1)); m &= np.isin(l, [i for i in range(1, k + 1) if s[i] > 260])
    holes = nd.binary_fill_holes(m) & ~m; q, k = nd.label(holes); s = nd.sum(holes, q, range(k + 1)); m |= np.isin(q, [i for i in range(1, k + 1) if s[i] < 500]); al = nd.gaussian_filter(nd.binary_erosion(m, iterations=1).astype(float), .8)
    im = Image.fromarray(np.dstack([(a * shade).clip(0, 255), al * 255]).astype('u1')); im = im.crop(im.getchannel('A').getbbox()); im = im.resize((round(im.width * h / im.height), h), Image.LANCZOS); p = 26; c = Image.new('RGBA', (im.width + p * 2, h + p * 2))
    sh = im.getchannel('A').resize((im.width, max(8, int(h * .32)))).point(lambda v: int(v * .5)); s = Image.new('RGBA', c.size); s.paste((24, 40, 48, 255), (p + int(h * .05), p + h - int(sh.height * .82)), sh); s = s.filter(ImageFilter.GaussianBlur(6)); s.alpha_composite(im, (p, p)); return s, s.width / 2, p + h * foot
P1, P2 = 'props_1', 'props_2'; it = {}
it['o0'] = cut(P1, (0, 0, 440, 500), 330, .9); it['o1'] = cut(P2, (1130, 560, 1536, 990), 150, .8); it['o2'] = cut(P1, (1110, 600, 1536, 910), 140, .92); it['o3'] = cut(P2, (1220, 0, 1460, 520), 260, .93)
it['p0'] = cut(P1, (450, 0, 785, 490), 190, .97); it['p1'] = cut(P1, (780, 170, 1165, 450), 105, .8); it['p2'] = cut(P1, (0, 590, 470, 960), 165, .8); it['p3'] = cut(P2, (20, 530, 345, 1000), 120, .93); it['p4'] = cut(P2, (0, 90, 425, 455), 135, .85); it['p5'] = cut(P2, (430, 150, 780, 430), 88, .7)
it['light'] = cut(P1, (490, 510, 690, 1015), 235, .98); lw = it['light'][0].width; it['light'] = (it['light'][0], 26 + 18, it['light'][2])
it['pil0'] = cut(P2, (1220, 0, 1460, 520), 205, .92); it['pil1'] = cut(P2, (1130, 560, 1536, 990), 130, .72)
# walls and posts: the dry stone of the fields, bleached, with salt along the top
F = Image.open(O + 'field.webp').convert('RGBA'); J = json.load(open(O + 'field.json'))
for n, (x, y, w, h, ax, ay) in J.items():
    if n[0] in 'wf' or n == 'post':
        im = F.crop((x, y, x + w, y + h)); a = np.asarray(im).astype(float); g = a[..., :3].mean(-1, keepdims=True); c = (g * .85 + a[..., :3] * .15) / 255; c = c ** .74 * np.array([238, 236, 228.]); al = a[..., 3]
        top = np.argmax(al > 120, 0); yy = np.arange(h)[:, None]; crust = np.clip(1 - (yy - top[None]) / (15 + 11 * nd.gaussian_filter1d(rng.random(w), 5) * 2), 0, 1) * (al > 120); c = c * (1 - .62 * crust[..., None]) + np.array([250, 251, 250]) * .62 * crust[..., None]; it[n] = (Image.fromarray(np.dstack([c.clip(0, 255), al]).astype('u1')), ax, ay)
import sys; R = sys.argv[1] if len(sys.argv) > 1 else None; ROPE = len(sys.argv) > 2 and sys.argv[2] == 'rope'
def soft(im): a = np.asarray(im).copy(); h, w = a.shape[:2]; r = lambda n, k: np.clip(np.arange(n) / k, 0, 1); a[..., 3] = a[..., 3] * (np.minimum(r(w, 24), r(w, 44)[::-1])[None] * np.minimum(r(h, 24), r(h, 24)[::-1])[:, None]); return Image.fromarray(a)
def baked(n):
    """A piece from Blender, trimmed."""
    ax, ay = B[n]; im = Image.open(f'{R}/{n}.png').convert('RGBA'); im = im if n[0] in 'wf' else soft(im); b = im.getchannel('A').point(lambda v: 255 if v > 8 else 0).getbbox(); return im.crop(b), ax - b[0], ay - b[1]
if R: B = json.load(open(R + '/anchors.json'))
if R and not ROPE: it.update({n: baked(n) for n in ('s0', 's1', 's2', 'sx')})
S = sorted(it.items(), key=lambda t: -t[1][0].height); W = 2048; x = y = h = 0; M = {}
for n, (im, ax, ay) in S:
    if x + im.width + 2 > W: x = 0; y += h + 2; h = 0
    M[n] = [x, y, im.width, im.height, round(ax, 1), round(ay, 1)]; x += im.width + 2; h = max(h, im.height)
s = Image.new('RGBA', (W, y + h))
for n, (im, _, _) in S: s.paste(im, tuple(M[n][:2]))
s.save(O + 'ford.webp', quality=80, method=6, alpha_quality=80); json.dump(M, open(O + 'ford.json', 'w'), separators=(',', ':')); print('ford', len(S), s.size, os.path.getsize(O + 'ford.webp') // 1024, 'KB')
g = Image.new('RGB', (1500, 560 * 1)); [g.paste(Image.open(O + f'g_{n}.webp').resize((500, 280)), (i % 3 * 500, i // 3 * 280)) for i, n in enumerate(['ford', 'water', 'pans', 'rope', 'sluice'])]; g.save('/tmp/ground.png'); b = Image.new('RGB', s.size, (120, 130, 134)); b.paste(s, (0, 0), s); b.save('/tmp/ford.png')
# --- The Mirror Pans: rims and lumps from Blender (pieces.py pans <dir>, then salt.py <dir>), his things from the picture sheets ---
def mirror(n=1024):
    """Water so still that it holds the sky: slow clouds, a little of the salt bed, faint cracks far below."""
    cloud = noise(n, 3.2, 1, 9); fine = noise(n, 2.6, 6, 40); c = np.clip((cloud + .13 * fine) * .26 + .42, 0, 1)[..., None]
    bed = np.asarray(Image.open(A + 'ground_pans.webp').convert('RGB').resize((n, n)), float); lum = bed.mean(-1, keepdims=True) / 235; im = np.array([44, 98, 112.]) * (1 - c) + np.array([172, 196, 206.]) * c; return (im * (.74 + .26 * lum ** 2.2) + (bed - bed.mean(-1, keepdims=True)) * .5).clip(0, 255)
if R and not ROPE:
    lay(mirror(), 2).save(O + 'g_mirror.webp', quality=74, method=6); it = {n: baked(n) for n in B}
    it['o1'] = cut(P2, (1130, 560, 1536, 990), 170, .8); it['o2'] = cut(P1, (1110, 600, 1536, 910), 130, .92); it['pil1'] = cut(P2, (1130, 560, 1536, 990), 130, .72)
    it['p0'] = cut(P1, (1170, 0, 1536, 480), 185, .95); it['p1'] = cut(P1, (780, 170, 1165, 450), 100, .8); it['p2'] = cut(P2, (790, 0, 1190, 520), 200, .95); it['p3'] = cut(P1, (0, 590, 470, 960), 160, .8); it['p4'] = cut(P2, (690, 560, 1134, 1000), 155, .84); it['p5'] = cut(P2, (20, 530, 345, 1000), 118, .93)
    it['light'] = cut(P1, (490, 510, 690, 1015), 235, .98); it['light'] = (it['light'][0], 44, it['light'][2]); it['post'] = cut(P2, (350, 495, 700, 1015), 150, .95)
    S = sorted(it.items(), key=lambda t: -t[1][0].height); x = y = h = 0; M = {}
    for n, (im, ax, ay) in S:
        if x + im.width + 2 > W: x = 0; y += h + 2; h = 0
        M[n] = [x, y, im.width, im.height, round(ax, 1), round(ay, 1)]; x += im.width + 2; h = max(h, im.height)
    s = Image.new('RGBA', (W, y + h))
    for n, (im, _, _) in S: s.paste(im, tuple(M[n][:2]))
    s.save(O + 'pans.webp', quality=82, method=6, alpha_quality=80); json.dump(M, open(O + 'pans.json', 'w'), separators=(',', ':')); print('pans', len(S), s.size, os.path.getsize(O + 'pans.webp') // 1024, 'KB'); b = Image.new('RGB', s.size, (96, 120, 128)); b.paste(s, (0, 0), s); b.save('/tmp/pans.png')
# --- The Rope Mile: rails, masts and rocks from Blender (pieces.py rope <dir>, then salt.py <dir> rope), salt lumps from the ford, his pole with the yellow cloth ---
if ROPE:
    it = {n: baked(n) for n in B}; F = Image.open(O + 'pans.webp').convert('RGBA'); J = json.load(open(O + 'pans.json'))
    for n in ('s0', 's1', 's2', 'sx'): x, y, w, h, ax, ay = J[n]; it[n] = (F.crop((x, y, x + w, y + h)), ax, ay)
    it['way'] = cut(P2, (350, 495, 700, 1015), 150, .95); it['p0'] = cut(P2, (0, 90, 425, 455), 135, .85); it['p3'] = cut(P2, (20, 530, 345, 1000), 118, .93); it['p4'] = cut(P2, (430, 150, 780, 430), 88, .7)
    it['light'] = cut(P1, (490, 510, 690, 1015), 235, .98); it['light'] = (it['light'][0], 44, it['light'][2]); it['post'] = it['cap']
    S = sorted(it.items(), key=lambda t: -t[1][0].height); x = y = h = 0; M = {}
    for n, (im, ax, ay) in S:
        if x + im.width + 2 > W: x = 0; y += h + 2; h = 0
        M[n] = [x, y, im.width, im.height, round(ax, 1), round(ay, 1)]; x += im.width + 2; h = max(h, im.height)
    s = Image.new('RGBA', (W, y + h))
    for n, (im, _, _) in S: s.paste(im, tuple(M[n][:2]))
    s.save(O + 'rope.webp', quality=82, method=6, alpha_quality=80); json.dump(M, open(O + 'rope.json', 'w'), separators=(',', ':')); print('rope', len(S), s.size, os.path.getsize(O + 'rope.webp') // 1024, 'KB'); b = Image.new('RGB', s.size, (70, 118, 122)); b.paste(s, (0, 0), s); b.save('/tmp/rope.png')
