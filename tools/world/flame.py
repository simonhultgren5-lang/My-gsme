"""A looping fire, 16 pictures of 64x96 on black, drawn additively by the game: flame.py <out.png>"""
import sys, numpy as np
from PIL import Image
W, H, N = 64, 96, 16; r = np.random.default_rng(5)
def noise(px, py, cx, cy):  # repeats after px, py points
    g = r.random((cy, cx)); y, x = np.mgrid[0:py, 0:px]; u, v = x * cx / px, y * cy / py; i, j = u.astype(int), v.astype(int); s = lambda t: t * t * (3 - 2 * t); a, b = s(u - i), s(v - j); q = lambda di, dj: g[(j + dj) % cy, (i + di) % cx]
    return (q(0, 0) * (1 - a) + q(1, 0) * a) * (1 - b) + (q(0, 1) * (1 - a) + q(1, 1) * a) * b
P = 192; A = noise(W, P, 5, 14); B = noise(W, P, 9, 30); C = noise(W, P, 3, 6); out = Image.new('RGB', (W * N, H))
y, x = np.mgrid[0:H, 0:W]; up = 1 - (y + .5) / H; X = (x + .5) / W * 2 - 1
for f in range(N):
    at = lambda q, k: q[(y + int(P * k * f / N)) % P, x]
    n = at(A, 1) * .55 + at(B, 1) * .3 + at(C, 1) * .15; sway = (at(C, 1) - .5) * .9 * up; w = .86 * np.clip(1.06 - up, 0, 1) ** .75 * np.clip(up * 9 + .35, 0, 1) ** .5 + .02
    v = 1 - np.abs(X + sway) / w; v = v * 1.25 - (n - .22) * (1.1 + 1.9 * up) ; v = np.clip(v, 0, 1) * np.clip(up / .05, 0, 1) * np.clip((1 - up) / .12, 0, 1); v = v * v * (3 - 2 * v)
    c = np.stack([np.clip(v * 2.3, 0, 1), np.clip(v * 1.35 - .3, 0, 1) ** 1.25, np.clip(v * 1.5 - .75, 0, 1) ** 1.5 * .85], -1); out.paste(Image.fromarray((c * 255).astype('u1')), (f * W, 0))
out.save(sys.argv[1])
