"""Cuts Grok's helmets and rings out of their grey wall and packs them as icons."""
import cv2, numpy as np, os
R = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', '..'); H = R + '/docs/from_grok/head_and_hand/'; O = R + '/web/icons/'
def cut(im, hole=False):
    """The wall is what can be reached from the border over smooth grey. Shine on the steel is as grey as the wall, but lies inside the outline."""
    h, w = im.shape[:2]; k = 700 / max(h, w); im = cv2.resize(im, None, fx=k, fy=k, interpolation=cv2.INTER_AREA); h, w = im.shape[:2]
    lab = cv2.GaussianBlur(cv2.cvtColor(im, cv2.COLOR_BGR2LAB).astype(np.float32), (0, 0), 1.0)
    # the wall is a little lighter in the middle: a smooth surface laid through its border
    yy, xx = np.mgrid[:h, :w] / 350. - 1; A = np.stack([np.ones_like(xx), xx, yy, xx * xx, yy * yy, xx * yy], -1); rim = np.zeros((h, w), bool); rim[:14] = rim[-14:] = rim[:, :14] = rim[:, -14:] = True
    bg = np.stack([A @ np.linalg.lstsq(A[rim], lab[..., c][rim], rcond=None)[0] for c in range(3)], -1); d = np.sqrt((((lab - bg) * [.8, 2, 2]) ** 2).sum(2))
    gx, gy = cv2.Sobel(lab[..., 0], cv2.CV_32F, 1, 0), cv2.Sobel(lab[..., 0], cv2.CV_32F, 0, 1); solid = ((d > 15) | (np.hypot(gx, gy) > 34)).astype(np.uint8)
    solid = cv2.morphologyEx(solid, cv2.MORPH_CLOSE, cv2.getStructuringElement(cv2.MORPH_ELLIPSE, (13, 13))); n, l, st, _ = cv2.connectedComponentsWithStats(1 - solid, connectivity=4); a = np.ones((h, w), np.uint8)
    for i in range(1, n):
        x, y, ww, hh, area = st[i]
        if x == 0 or y == 0 or x + ww == w or y + hh == h or hole and area > h * w * .005 and d[l == i].mean() < (14 if hole == 2 else 7): a[l == i] = 0
    a = cv2.morphologyEx(a, cv2.MORPH_OPEN, cv2.getStructuringElement(cv2.MORPH_ELLIPSE, (9, 9))); n, l, st, _ = cv2.connectedComponentsWithStats(a); a = (l == 1 + st[1:, 4].argmax()).astype(np.uint8)
    return im, cv2.GaussianBlur(cv2.erode(a, np.ones((5, 5), np.uint8)).astype(np.float32), (0, 0), 1.)
def pack(im, a, name, size=160, lift=1.12):
    ys, xs = np.where(a > .2); y0, y1, x0, x1 = ys.min(), ys.max() + 1, xs.min(), xs.max() + 1; im, a = im[y0:y1, x0:x1].astype(np.float32), a[y0:y1, x0:x1]; k = (size - 8) / max(im.shape[:2]); s = (max(1, round(im.shape[1] * k)), max(1, round(im.shape[0] * k)))
    p = cv2.resize(im * a[..., None], s, interpolation=cv2.INTER_AREA); a = cv2.resize(a, s, interpolation=cv2.INTER_AREA); c = np.clip(p / np.maximum(a, .02)[..., None] * lift, 0, 255); o = np.zeros((size, size, 4), np.uint8); y, x = (size - s[1]) // 2, (size - s[0]) // 2; o[y:y + s[1], x:x + s[0]] = np.dstack([c, a * 255]).astype(np.uint8); cv2.imwrite(O + name + '.webp', o, [cv2.IMWRITE_WEBP_QUALITY, 88])
def icon(f, name, size=128, more=1.):  # painted on black: how bright it is decides how solid it is
    im = np.clip(cv2.imread(H + f).astype(np.float32) * more, 0, 255); b = im.max(2); a = np.clip((b - 10) / 70, 0, 1); pack(np.clip(im / np.maximum(a, .25)[..., None] * 1.0, 0, 255), a, name, size, 1.15)
for f, n in {'H1_kettle_hat': 'helmet_3', 'H2_smiths_mask': 'helmet_4', 'H3_miners_cap': 'helmet_5', 'H4_rope_coif': 'helmet_6', 'H5_bell_helm': 'helmet_7', 'R1_rivet_band': 'ring_3', 'R2_chain_ring': 'ring_4', 'R3_salt_ring': 'ring_5', 'R4_washer': 'ring_6', 'R5_clapper_ring': 'ring_7', 'unique_helmet': 'steady_lid'}.items(): pack(*cut(cv2.imread(H + f + '.webp'), 2 if n == 'helmet_5' else n.startswith('ring') or n == 'helmet_3'), n)
for f, names in (('helmets', ('helmet_1', 'helmet_2', 'helmet_8')), ('rings', ('ring_1', 'ring_2', 'ring_8'))):
    im = cv2.imread(R + f'/docs/from_grok/gear/{f}.webp'); w = im.shape[1] // 3
    for i, n in enumerate(names): pack(*cut(im[130:710, i * w + (0 if i else 0):(i + 1) * w], n.startswith('ring')), n)
S = cv2.imread(R + '/docs/from_grok/uniques/sheet.webp')
for (r, c), n in {(1, 1): 'temper_crown', (2, 0): 'third_blow', (2, 2): 'quench_bell'}.items():
    q = S[r * 512:(r + 1) * 512, c * 512:(c + 1) * 512]; m = np.full(q.shape[:2], cv2.GC_PR_BGD, np.uint8); b = cv2.GaussianBlur(q, (0, 0), 1.5).max(2); m[b > 14] = cv2.GC_PR_FGD; m[b < 4] = cv2.GC_BGD; m[b > 50] = cv2.GC_FGD; cv2.grabCut(q, m, None, np.zeros((1, 65)), np.zeros((1, 65)), 3, cv2.GC_INIT_WITH_MASK); a = ((m == 1) | (m == 3)).astype(np.uint8); k, l, st, _ = cv2.connectedComponentsWithStats(a); a = (l == 1 + st[1:, 4].argmax()).astype(np.float32); pack(q, cv2.GaussianBlur(a, (0, 0), .8), n, lift=1.35)
for f, n in {'near_coal': 'near_coal', 'rebound': 'rebound_quench', 'crowd': 'crowd_strike', 'next_temper': 'next_temper', 'red_chain': 'red_chain', 'white_hold': 'white_hold'}.items(): icon(f'icon_{f}.webp', n, more=2.6 if n == 'near_coal' else 1.)
