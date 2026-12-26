"""The boss card of the Bellmother and the loading picture of the Black Belfry: Gemini's figure (covered) set into the bell foundry that ChatGPT painted."""
import cv2, numpy as np, os
R = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', '..')
A = cv2.imread(R + '/docs/from_gemini/act3/bellmother.webp').astype(np.float32)
B = cv2.imread(R + '/web/art/scenes/scene_bell_foundry.webp').astype(np.float32); C = cv2.imread(R + '/web/art/scenes/scene_chain_walk.webp').astype(np.float32)

def cut(x0, x1):
    """The figure without its grey wall. The ghostly spare legs behind are kept out."""
    q = A[80:940, x0:x1]; h, w = q.shape[:2]
    m = np.full((h, w), cv2.GC_PR_BGD, np.uint8); sat = q.max(2) - q.min(2); lum = q.mean(2)
    m[(lum < 62) | (sat > 34)] = cv2.GC_PR_FGD; m[:, :6] = m[:, -6:] = cv2.GC_BGD; m[:8] = cv2.GC_BGD
    cv2.grabCut(q.astype(np.uint8), m, None, np.zeros((1, 65)), np.zeros((1, 65)), 5, cv2.GC_INIT_WITH_MASK)
    a = ((m == 1) | (m == 3)).astype(np.uint8); n, lab, st, _ = cv2.connectedComponentsWithStats(a)
    a = (lab == 1 + st[1:, 4].argmax()).astype(np.uint8); a = cv2.erode(a, np.ones((3, 3), np.uint8))
    return q, cv2.GaussianBlur(a.astype(np.float32), (0, 0), 1.2)

def put(P, q, a, cx, foot, high, light, rim):
    h, w = q.shape[:2]; k = high / h; W, H = int(w * k), int(high); q = cv2.resize(q, (W, H), interpolation=cv2.INTER_AREA if k < 1 else cv2.INTER_CUBIC); a = cv2.resize(a, (W, H))
    x, y = int(cx - W / 2), int(foot - H); u = np.linspace(0, 1, H)[:, None, None]
    up = np.array([1.12, .98, .88], np.float32); fire = np.array([.42, .82, 1.45], np.float32)
    col = q * light * (up * (1 - u) + fire * u)
    # a thin edge of cold light from above and warm light from below
    e = np.clip(a - cv2.warpAffine(a, np.float32([[1, 0, 0], [0, 1, 5]]), (W, H)), 0, 1)[..., None]; f = np.clip(a - cv2.warpAffine(a, np.float32([[1, 0, 0], [0, 1, -5]]), (W, H)), 0, 1)[..., None]
    col += e * np.array([210, 165, 130]) * rim + f * np.array([40, 120, 235]) * rim
    X0, Y0, X1, Y1 = max(0, x), max(0, y), min(P.shape[1], x + W), min(P.shape[0], y + H); s = (slice(Y0 - y, Y1 - y), slice(X0 - x, X1 - x)); m = a[s][..., None]
    P[Y0:Y1, X0:X1] = P[Y0:Y1, X0:X1] * (1 - m) + col[s] * m

def glow(P, x, y, r, c, k):
    yy, xx = np.mgrid[:P.shape[0], :P.shape[1]]; P += np.exp(-(((xx - x) / r) ** 2 + ((yy - y) / (r * .5)) ** 2))[..., None] * np.array(c, np.float32) * k

def cover(I, W, H, fx=.5):
    k = max(W / I.shape[1], H / I.shape[0]); I = cv2.resize(I, None, fx=k, fy=k, interpolation=cv2.INTER_CUBIC); x = int((I.shape[1] - W) * fx); y = (I.shape[0] - H) // 2; return I[y:y + H, x:x + W].copy()

front, back = cut(8, 468), cut(1040, 1520)
P = cv2.GaussianBlur(cover(B, 720, 1080, .62), (0, 0), 2.2) * .62; glow(P, 360, 930, 430, [40, 105, 235], .42)
yy = np.linspace(0, 1, 1080)[:, None, None]; put(P, *front, 360, 1010, 800, 1.18, .55); glow(P, 360, 1040, 400, [30, 80, 190], .22); P *= 1 - .45 * np.clip((yy - .86) / .14, 0, 1)
cv2.imwrite(R + '/web/art/scenes/scene_mother.webp', np.clip(P, 0, 255).astype(np.uint8), [cv2.IMWRITE_WEBP_QUALITY, 82])
P = cover(C, 1248, 745) * .95; glow(P, 760, 620, 330, [40, 110, 240], .45); put(P, *back, 760, 640, 520, .40, .5); glow(P, 760, 655, 300, [30, 85, 200], .25)
cv2.imwrite(R + '/web/art/scenes/scene_black_belfry.webp', np.clip(P, 0, 255).astype(np.uint8), [cv2.IMWRITE_WEBP_QUALITY, 82])
