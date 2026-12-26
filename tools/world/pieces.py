"""Everything that stands in a zone: pieces.py <zone> <out dir> [names,with,commas]
Writes one trimmed-to-frame picture per piece and anchors.json: where the piece's ground point lies in its picture."""
import sys, os, json, time, glob; sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from parts import *
zone, out = sys.argv[1:3]; place = zone; zone = 'field' if place == 'ashford' else zone; only = sys.argv[3].split(',') if len(sys.argv) > 3 else None; os.makedirs(out, exist_ok=True)
RS = 300; sc, ppm = scene(RS, 100, 100, samples=28); T = {}; pi = math.pi
K = lambda n: KK + n + ('.glb' if os.path.exists(KK + n + '.glb') else '.gltf.glb')
# palette
STONE = lambda: mat('stone', '3d3b3a', '7a746c', scale=1.6); DRY = lambda: mat('dry', '45413c', '857d72', scale=1.8, vary=.35); ROCK = lambda: mat('rock', '34373c', '747a80', scale=1.3, vary=.25)
WOOD = lambda: mat('wood', '33271d', '76604a', grain=True, edge=.5); CHAR = lambda: mat('char', '100d0d', '3d3532', grain=True, edge=.8, vary=.4, rough=.7); ASHW = lambda: mat('ashw', '2a2422', '6b615a', grain=True, edge=.6)
IRON = lambda: mat('iron', '1f1e22', '55545c', rough=.42, metal=.75, edge=.9); RUST = lambda: mat('rust', '2b211d', '7a5238', rough=.7, metal=.4, edge=.5); BLACK = lambda: mat('black', '232128', '5a565f', scale=1.5, vary=.28, edge=.6)
PLAST = lambda: mat('plaster', '4a433d', '9a8f82', scale=1.1, soot=.85, vary=.0, edge=0); HAY = lambda: mat('hay', '2a2118', '80694a', scale=9, vary=.3); BONE = lambda: mat('bone', '6b6150', 'b0a58c', scale=6)
HOT = lambda: mat('hot', '1a0f0a', '2a1712', cracks=('ff6a14', 3.2, 6, .07)); COAL = lambda: mat('coal', '120d0c', '2a2220', cracks=('ff7a1c', 4, 9, .10)); MELT = lambda: mat('melt', '2a120a', scale=3.4, glow=('ffb648', 1.0, 'b83606')); LAMP = lambda: mat('lamp', 'ffc070', glow=('ffb050', 3)); CLOTH = lambda: mat('cloth', '241d1c', '55463e', scale=5, soot=.4)
CRY = lambda: mat('cry', '2c5a80', '7ab8dc', rough=.25, glow=('3a90d8', .25), edge=.8)
def piece(*names):
    def d(f):
        for n in names: T[n] = f
        return f
    return d
# ---------- walls: k.L is the length, 2.5 or 1.25; variants by number ----------
def courses(k, m, L, h, d, row, wid, front=0., gap=.012, jit=.02, top=.35, rough=.045, bev=.2, skip=lambda x, z: False, f=2.4):
    z = 0.
    while z < h:
        rh = k.r.uniform(*row); x = -k.r.uniform(0, wid[0] * .5)
        while x < L - .05:
            w = k.r.uniform(*wid); a, b = max(0, x), min(L, x + w)
            if L - b < wid[0] * .4: b = L
            if b - a > .06 and not skip((a + b) / 2, z) and not (z + rh > h * (1 - top) and k.r.random() < top + (z / h - .6)):
                k.stone(m, ((a + b) / 2, front + d / 2 + k.r.uniform(-jit, jit), z), (b - a - gap, d, rh - gap), (k.r.uniform(-.02, .02), k.r.uniform(-.025, .025), k.r.uniform(-.03, .03)), k=rough, bev=bev, f=f)
            x = b if b == L else x + w
        z += rh
def w_field(k, v, L):
    if v == 2:  # a charred fence on what is left of the wall
        courses(k, DRY(), L, .35, .4, (.16, .26), (.24, .5), jit=.05, top=.5, bev=.34, rough=.06)
        for x in (.12, L / 2, L - .12): k.beam(CHAR(), (x, .1, -.1), (x + k.r.uniform(-.08, .08), .1, k.r.uniform(1.0, 1.35)), .13)
        for z in (.55, .92): k.beam(CHAR(), (0, .02, z + k.r.uniform(-.06, .06)), (L, .02, z + k.r.uniform(-.1, .06)), .05, .14)
        return
    dip = (lambda x: 1.05) if v == 0 else (lambda x: .35 + .75 * min(1, abs(x - L * .55) / (L * .36))) ; courses(k, DRY(), L, 1.15, .42, (.15, .27), (.22, .55), jit=.05, top=.12, bev=.34, rough=.065, skip=lambda x, z: z > dip(x) + k.r.uniform(-.12, .1))
    k.rubble(DRY(), 5 if v else 3, (.1, L - .1), (-.22, -.02), (.09, .2))
def rockface(k, L, h, d=.55, step=.62, front=.0):
    m = ROCK(); x = 0
    for z, s in ((0, 1.), (h * .36, .92), (h * .68, .75)):
        x = step * .4
        while x < L: q = step * k.r.uniform(.85, 1.3); X = min(L - q * .36, max(q * .36, x)); k.boulder(m, (X, front + .32 + z * .06 + k.r.uniform(-.05, .08), z - .1), (q * 1.25, .78, h * k.r.uniform(.42, .56)), k=.34, f=1.5); x += q * .72
def w_mine(k, v, L):
    rockface(k, L, 1.95)
    if v == 1 or v == 2:
        for x in ((.3, L - .3) if L > 2 else (L / 2,)): k.beam(WOOD(), (x, -.08, -.1), (x + .03, -.05, 1.85), .2, k=.025)
        k.beam(WOOD(), (0, -.08, 1.9), (L, -.08, 1.9 + k.r.uniform(-.05, .05)), .2, k=.03)
        if L > 2:
            if v == 1: k.beam(WOOD(), (.4, -.1, 1.25), (1.0, -.1, 1.8), .12)
            for z in (.55, 1.0, 1.4): k.beam(ASHW(), (.2, .06, z), (L - .2, .06, z + k.r.uniform(-.08, .08)), .06, .22)
    if v == 3:
        for i in range(10): x = L * .5 + k.r.uniform(-.38, .38); z = k.r.uniform(.45, 1.25); q = k.r.uniform(.6, 1.1); k.tube(CRY(), [(x, .16, z), (x + k.r.uniform(-.22, .22) * q, -.34 * q, z + k.r.uniform(.05, .34) * q)], .07 * q, .006, n=5)
    k.rubble(ROCK(), 5, (.1, L - .1), (-.25, 0), (.08, .22))
def w_village(k, v, L):
    courses(k, STONE(), L, .5, .4, (.2, .28), (.3, .6), top=.0, jit=.03, bev=.25)
    if v == 2:  # only the frame is left
        for i, x in enumerate((.1, L * .37, L * .66, L - .1)): k.beam(CHAR(), (x, .18, .4), (x + k.r.uniform(-.05, .05), .18, (2.1, 1.2, 1.7, .95)[i]), .16, k=.03)
        k.beam(CHAR(), (0, .18, .58), (L, .18, .56), .16); k.beam(CHAR(), (.1, .17, 1.35), (L * .66, .17, 1.3), .12); k.beam(CHAR(), (L * .3, .1, .6), (L * .95, -.05, 1.75), .13)
        k.rubble(STONE(), 7, (.1, L - .1), (-.3, .1), (.1, .24)); return
    # plaster, broken along the top and around the window
    n = int(L / .2); win = (L * .36, L * .64, .95, 1.55) if v == 1 and L > 2 else None; tops = [1.85 + .28 * math.sin(i * .9 + k.r.uniform(0, 2)) + k.r.uniform(-.16, .1) for i in range(n)]
    for i in range(n):
        a = i * L / n; z = .5
        while z < tops[i]:
            q = min(.3, tops[i] - z); c = a + L / n / 2
            if not (win and win[0] < c < win[1] and win[2] < z + q / 2 < win[3]) and q > .05: k.stone(PLAST(), (c, .18, z), (L / n + .05, .2, q + .05), k=.006, bev=.01, f=3, cuts=1)
            z += q
    F = CHAR(); k.beam(F, (0, .06, .56), (L, .06, .56), .16); k.beam(F, (0, .06, 1.62), (L, .06, 1.62 + k.r.uniform(-.03, .03)), .14)
    for x in ((.09, L - .09, L * .33, L * .67) if L > 2 else (.09, L - .09)): k.beam(F, (x, .06, .5), (x, .06, k.r.uniform(1.85, 2.35)), .15, k=.025)
    if win: k.stone(MELT(), (L / 2, .5, 1.0), (.6, .05, .4)); k.beam(F, (win[0] - .05, .05, .93), (win[1] + .05, .05, .93), .1); k.beam(F, (L / 2, .06, .95), (L / 2 + .03, .06, 1.4), .06)
    elif L > 2: k.beam(F, (L * .36, .05, .65), (L * .64, .05, 1.55), .12)
    k.rubble(STONE(), 4, (.1, L - .1), (-.25, 0), (.08, .2))
def w_forge(k, v, L):
    courses(k, BLACK(), L, 2.15, .4, (.42, .46), (.55, .95), top=.0, jit=.018, rough=.018, bev=.1, gap=.02, skip=lambda x, z: v == 1 and L > 2 and abs(x - L / 2) < .5 and .3 < z < 1.2)
    x = .0
    while x < L - .1: w = min(L - x, k.r.uniform(.6, .9)); k.stone(BLACK(), (x + w / 2, .17, 2.14), (w - .02, .54, .2), k=.012, bev=.12); x += w
    k.beam(IRON(), (0, -.03, 1.72), (L, -.03, 1.72), .05, .13, k=.004)
    for i in range(int(L / .3)): k.stone(IRON(), (.15 + i * .3, -.065, 1.69), (.06, .05, .06), k=0, bev=.3, cuts=1)
    if v == 1 and L > 2:  # a furnace mouth
        k.stone(MELT(), (L / 2, .22, .35), (1.05, .05, .95)); 
        for x in (-.55, .55): k.beam(IRON(), (L / 2 + x, -.02, 0), (L / 2 + x, -.02, 1.45), .12, k=.006)
        k.beam(IRON(), (L / 2 - .65, -.03, 1.4), (L / 2 + .65, -.03, 1.4), .12, .2, k=.006); k.beam(IRON(), (L / 2 - .6, -.03, .3), (L / 2 + .6, -.03, .3), .12, .14, k=.006)
        for i in range(5): k.beam(IRON(), (L / 2 - .4 + i * .2, .06, .3), (L / 2 - .4 + i * .2, .06, 1.35), .045, k=.003)
    if v == 2 and L > 2:
        for x in (.45, 1.25, 2.05): k.chain(IRON(), (x, -.1, 1.7), (x, -.1, k.r.uniform(.5, 1.0)), L=.17, r=.024)
    if v == 3: k.tube(IRON(), [(L * .3, -.12, 2.1), (L * .3, -.12, .9), (L * .3, -.12, .7), (L * .5, -.12, .5), (L * .9, -.12, .5)], .1, n=12); [k.ring(IRON(), (L * .3, -.12, z), .1, .035) for z in (1.9, 1.2)]
WALL = dict(field=w_field, mine=w_mine, village=w_village, forge=w_forge).get(zone)
def low(k, v, L):
    if zone == 'field': courses(k, DRY(), L, .4, .34, (.14, .22), (.2, .42), front=-.34, jit=.05, top=.45, bev=.34, rough=.06); k.rubble(DRY(), 4, (.05, L - .05), (-.5, -.05), (.08, .18))
    if zone == 'mine':
        for i in range(4): k.boulder(ROCK(), (L * (i + .5) / 4 + k.r.uniform(-.06, .06), -.2, -.12), (k.r.uniform(.42, .6), .48, k.r.uniform(.35, .62)), k=.3)
        k.rubble(ROCK(), 6, (.05, L - .05), (-.5, -.1), (.08, .2))
    if zone == 'village':
        courses(k, STONE(), L, .42, .32, (.18, .24), (.26, .5), front=-.32, top=.4, jit=.03, bev=.25)
        if v: k.beam(CHAR(), (.05, -.2, .3), (L - .05, -.12, .46), .15)
        k.rubble(STONE(), 4, (.05, L - .05), (-.5, -.05), (.08, .2))
    if zone == 'forge':
        for i in range(2): k.stone(BLACK(), (L * (i + .5) / 2, -.17, 0), (L / 2 - .02, .34, .3), k=.012, bev=.12)
        k.beam(IRON(), (0, -.17, .32), (L, -.17, .32), .2, .05, k=.004)
        if v: k.stone(IRON(), (L / 2, -.17, .25), (.16, .16, .3), k=0, bev=.2, cuts=1)
        # the platform stands above the melt
        k.stone(BLACK(), (L / 2, -.2, -1.1), (L, .3, 1.1), k=.02, bev=.03); [k.stone(BLACK(), (L * (i + .5) / 3, -.36, -.42 - .4 * j), (L / 3 - .03, .1, .38), k=.02, bev=.1) for i in range(3) for j in range(2)]
def walls(k, n):
    side, kind, v = n[1], n[0], n[2:]; L = 1.25 if kind == 'f' or 'h' in v else 2.5; v = int(v.strip('h') or 0); (low if kind == 'f' else WALL)(k, v, L)
    if side == 'x':
        for o in k.piv.children: o.matrix_basis = Matrix.Translation((-L, 0, 0)) @ o.matrix_basis
        k.piv.rotation_euler[2] += pi / 2
NV = dict(field=3, mine=4, village=3, forge=4).get(zone, 0)
for s_ in 'yx':
    for i in range(NV): T[f'w{s_}{i}'] = walls
    for n in ('0h', '1h'): T[f'w{s_}{n}'] = walls
    for n in '01': T[f'f{s_}{n}'] = walls
@piece('post')
def post(k, n):
    if zone == 'field': [k.stone(DRY(), (k.r.uniform(-.02, .02), k.r.uniform(-.02, .02), i * .25), (.52 - i * .02, .52 - i * .02, .24), (0, 0, k.r.uniform(-.1, .1)), k=.05, bev=.25) for i in range(5)]; k.stone(DRY(), (0, 0, 1.24), (.62, .62, .14), k=.04)
    if zone == 'mine': k.beam(WOOD(), (0, 0, -.1), (.02, 0, 2.2), .3, k=.03); k.beam(WOOD(), (-.32, 0, 2.2), (.34, 0, 2.23), .24, k=.03); k.rubble(ROCK(), 7, (-.35, .35), (-.35, .2), (.12, .26))
    if zone == 'village': k.beam(CHAR(), (0, 0, -.1), (.03, .02, 2.35), .27, k=.035); k.beam(CHAR(), (0, 0, 1.5), (.35, .1, 2.0), .12); [k.stone(STONE(), (0, 0, i * .22), (.5, .5, .21), k=.03) for i in range(2)]
    if zone == 'forge': [k.stone(BLACK(), (0, 0, i * .55), (.56, .56, .54), k=.015, bev=.1) for i in range(4)]; k.stone(IRON(), (0, 0, 2.2), (.7, .7, .14), k=.004, bev=.15); [k.stone(IRON(), (0, 0, z), (.62, .62, .1), k=.003, bev=.1) for z in (.35, 1.5)]; k.lathe(IRON(), [(.2, 2.34), (.12, 2.45), (.02, 2.75)], n=4)
def hearth(k, y, w):
    k.stone(mat('pit', '050506'), (0, y, .08), (w, .08, w * 1.1), k=0, cuts=1); [k.boulder(COAL(), (k.r.uniform(-w, w) * .36, y - .05, .06), (w * .5, .14, w * .45)) for _ in range(4)]
@piece('pil0', 'pil1')
def pillar(k, n):
    v = int(n[3])
    if zone == 'field':
        if v:  # a trunk that burnt and broke off
            k.tube(CHAR(), [(0, 0, -.1), (.02, 0, .5), (-.02, .02, 1.1), (.05, .02, 1.7)], .3, .21, n=11, k=.07); [k.tube(CHAR(), [(x * .6, y * .6, 1.5), (x, y, z)], .1, .01, n=5, k=.02) for x, y, z in ((-.12, .05, 2.25), (.15, -.05, 2.05), (.08, .12, 2.4))]; k.tube(CHAR(), [(-.1, 0, 1.2), (-.4, -.06, 1.55), (-.52, -.05, 1.95)], .1, .02, k=.02); [k.tube(CHAR(), [(math.cos(a) * .2, math.sin(a) * .2, .3), (math.cos(a) * .42, math.sin(a) * .42, .08), (math.cos(a) * .6, math.sin(a) * .6, -.05)], .13, .04, k=.02) for a in (.3, 1.6, 2.9, 4.1, 5.3)]
        else: k.boulder(DRY(), (0, 0, -.1), (.8, .7, 1.1), k=.3); k.boulder(DRY(), (.05, 0, .72), (.66, .6, .62), k=.3); k.boulder(DRY(), (-.03, .02, 1.12), (.42, .42, .4), k=.3); k.rubble(DRY(), 5, (-.45, .45), (-.45, .3), (.1, .2))
    if zone == 'mine':
        if v: [k.beam(WOOD(), (x, y, -.1), (x * .8, y * .8, 2.2), .2, k=.02) for x in (-.2, .2) for y in (-.2, .2)]; k.stone(WOOD(), (0, 0, 2.15), (.75, .75, .16), k=.02); [k.ring(RUST(), (0, 0, z), .34, .03) for z in (.6, 1.5)]
        else: [k.boulder(ROCK(), (k.r.uniform(-.05, .05), 0, z - .15), (w, w, .95), k=.32) for z, w in ((0, .95), (.55, .74), (1.1, .66), (1.6, .78))]; k.rubble(ROCK(), 7, (-.5, .5), (-.5, .2), (.1, .24))
    if zone == 'village':
        if v: k.beam(CHAR(), (0, 0, -.1), (.05, .02, 2.2), .3, k=.04); k.beam(CHAR(), (-.4, 0, 1.75), (.5, .05, 1.85), .2, k=.03); k.beam(CHAR(), (.05, 0, 1.2), (.38, .02, 1.75), .12); [k.stone(STONE(), (0, 0, 0), (.62, .62, .3), k=.04)]
        else:  # a chimney stands when the house is gone
            for i in range(9): w = .74 - .02 * i; [k.stone(STONE(), (x * w / 4, y * w / 4, i * .23), (w / 2 - .01, w / 2 - .01, .22), (0, 0, k.r.uniform(-.05, .05)), k=.03, bev=.22) for x in (-1, 1) for y in (-1, 1) if i < 8 or x + y < 1]
            hearth(k, -.34, .3)
    if zone == 'forge':
        for i in range(4): k.lathe(BLACK(), [(0, i * .5), (.34, i * .5), (.37, i * .5 + .05), (.37, i * .5 + .43), (.34, i * .5 + .48), (0, i * .5 + .49)], n=8, k=.012)
        k.stone(BLACK(), (0, 0, 0), (.86, .86, .2), k=.01, bev=.1); k.stone(BLACK(), (0, 0, 2.0), (.9, .9, .2), k=.01, bev=.1); [k.ring(IRON(), (0, 0, z), .38, .045) for z in (.55, 1.5)]
        if v: k.chain(IRON(), (-.38, -.1, 1.5), (.1, -.4, 1.4), .35, .15, .022); k.chain(IRON(), (.1, -.4, 1.4), (.12, -.42, .4), 0, .15, .022)
        else: k.lathe(HOT(), [(.375, .95), (.385, 1.0), (.385, 1.12), (.375, 1.17)], n=8)
@piece('light')
def light(k, n):
    if zone == 'field':  # an iron basket on a stake
        k.beam(CHAR(), (0, 0, -.1), (.02, 0, 1.05), .1); [k.tube(IRON(), [(.03, 0, .95), (math.cos(a) * .15, math.sin(a) * .15, 1.08), (math.cos(a) * .2, math.sin(a) * .2, 1.36)], .018, n=5) for a in [i * pi / 3 for i in range(6)]]; [k.ring(IRON(), (0, 0, z), r, .018) for z, r in ((1.1, .16), (1.32, .2))]; [k.boulder(COAL(), (k.r.uniform(-.08, .08), k.r.uniform(-.08, .08), 1.08 + i * .03), (.16, .16, .14)) for i in range(5)]; k.rubble(DRY(), 5, (-.2, .2), (-.2, .2), (.1, .18))
    if zone == 'mine':  # a lantern on a crooked post
        k.beam(WOOD(), (0, 0, -.1), (.04, 0, 1.62), .13); k.beam(WOOD(), (-.08, 0, 1.52), (.42, -.04, 1.56), .09); k.beam(WOOD(), (.02, 0, 1.2), (.26, -.02, 1.5), .06); k.chain(IRON(), (.36, -.03, 1.5), (.36, -.03, 1.36), 0, .06, .01)
        k.lathe(LAMP(), [(0, 1.02), (.075, 1.03), (.085, 1.2), (0, 1.22)], (.36, -.03, 0), 8); k.lathe(IRON(), [(0, .98), (.12, .98), (.12, 1.03), (0, 1.03)], (.36, -.03, 0), 8); k.lathe(IRON(), [(.13, 1.21), (.11, 1.25), (.03, 1.36), (0, 1.36)], (.36, -.03, 0), 8); [k.tube(IRON(), [(.36 + .1 * math.cos(a), -.03 + .1 * math.sin(a), 1.0), (.36 + .1 * math.cos(a), -.03 + .1 * math.sin(a), 1.23)], .01, n=4) for a in (0.8, 2.4, 3.9, 5.5)]; k.rubble(ROCK(), 5, (-.2, .2), (-.2, .2), (.1, .2))
    if zone == 'village':  # beams that still burn
        for a in (0, .9, 2.0, 3.1, 4.2, 5.2): L = k.r.uniform(.45, .75); k.beam(CHAR(), (math.cos(a) * L * .8, math.sin(a) * L * .8, .03), (-math.cos(a) * .08, -math.sin(a) * .08, k.r.uniform(.35, .75)), .12, k=.02)
        [k.boulder(COAL(), (k.r.uniform(-.25, .25), k.r.uniform(-.25, .25), 0), (.26, .26, .2)) for i in range(9)]
    if zone == 'forge':  # a wide bowl of coals on three legs
        k.lathe(IRON(), [(0, .72), (.12, .72), (.3, .86), (.38, 1.04), (.42, 1.05), (.4, 1.0), (.3, .95), (0, .93)], n=16); [k.tube(IRON(), [(math.cos(a) * .3, math.sin(a) * .3, .95), (math.cos(a) * .16, math.sin(a) * .16, .5), (math.cos(a) * .34, math.sin(a) * .34, 0)], .035, n=6) for a in (.5, 2.6, 4.7)]; k.ring(IRON(), (0, 0, .5), .16, .025); [k.boulder(COAL(), (k.r.uniform(-.24, .24), k.r.uniform(-.24, .24), .92), (.2, .2, .18)) for i in range(12)]
# ---------- things along the walls (p) and beyond them (o), flat things on the floor (d) ----------
def wheel(k, m, loc, r, rot): 
    o = [k.ring(m, (0, 0, 0), r, .045), k.lathe(m, [(0, -.07), (.08, -.07), (.08, .07), (0, .07)], n=10)] + [k.beam(m, (0, 0, 0), (math.cos(a) * r, math.sin(a) * r, 0), .05) for a in [i * pi / 3 + .3 for i in range(6)]]
    for q in o: q.matrix_basis = Matrix.Translation(loc) @ Matrix.Rotation(rot, 4, 'Z') @ Matrix.Rotation(pi / 2, 4, 'X') @ q.matrix_basis
def bones(k, z=0.):
    m = BONE(); k.boulder(m, (0, 0, z), (.2, .24, .2), k=.05, f=2)
    for x in (-.045, .045): k.boulder(CHAR(), (x, -.105, z + .07), (.06, .05, .06), k=0)
    for i in range(6): a = k.r.uniform(0, 6); x, y = k.r.uniform(-.5, .5), k.r.uniform(-.35, .35); L = k.r.uniform(.12, .22); k.tube(m, [(x - math.cos(a) * L, y - math.sin(a) * L, .03), (x, y, .045), (x + math.cos(a) * L, y + math.sin(a) * L, .03)], .024)
    for i in range(4): x = .25 + i * .075; k.tube(m, [(x, .2, .02), (x, .16, .17), (x, 0, .2), (x, -.1, .1)], .016, .008, n=5)
P = {}
def prop(z, *names):
    def d(f):
        if z == zone or z == 'all':
            for n in names: T[n] = lambda k, n, f=f: f(k)
        return f
    return d
wreck = lambda k, **o: k.model(K('table_long_broken'), w=1.5, tint=('3a302a', '7c6c5c'), sat=.2, soot=.0, **o)
@prop('field', 'p0')
def scare(k):
    k.beam(CHAR(), (0, 0, -.1), (.05, 0, 1.75), .09); k.beam(CHAR(), (-.8, 0, 1.42), (.8, 0, 1.3), .07); k.boulder(HAY(), (.05, -.02, 1.5), (.3, .3, .36), k=.1)
    bm = bmesh.new(); bmesh.ops.create_grid(bm, x_segments=16, y_segments=14, size=.5); 
    for v in bm.verts:
        u, w = v.co.x, v.co.y + .5; v.co = Vector((u * (1.15 - .45 * (1 - w)), -.09 - .1 * math.sin(u * 14) * (1 - w), 1.4 - (1 - w) * (.95 + .28 * math.sin(u * 23) * (w < .1))))
    me = bpy.data.meshes.new('m'); bm.to_mesh(me); k.add(me, CLOTH())
@prop('field', 'p1')
def hay(k):
    for i in range(3): k.lathe(HAY(), [(0, 0), (.62 - i * .1, 0), (.66 - i * .12, .25), (.42 - i * .1, .6 + i * .1), (.05, .82 + i * .12), (0, .84 + i * .12)], (0, 0, 0), 18, k=.09)
    for i in range(130): a = k.r.uniform(0, 6.3); r = k.r.uniform(.3, .62); z = (.66 - r) * 1.5; k.tube(HAY(), [(math.cos(a) * r, math.sin(a) * r, z + .05), (math.cos(a + .1) * (r + .13), math.sin(a + .1) * (r + .13), max(.01, z - .1))], .011, .004, n=3)
@prop('field', 'p2')
def stump(k): k.tube(CHAR(), [(0, 0, -.05), (0, 0, .25), (0, 0, .48)], .3, .25, n=12, k=.05); k.lathe(WOOD(), [(0, .485), (.22, .485)], n=12); k.beam(WOOD(), (.0, 0, .5), (.42, -.22, 1.0), .05); k.stone(IRON(), (-.03, .01, .44), (.07, .28, .16), (0, .6, .4), k=0, bev=.1); [k.tube(ASHW(), [(-.75, y, z), (.35, y + .05, z)], .11, .1, n=10, k=.015) for y, z in ((.35, .1), (.56, .1), (.45, .27))]
@prop('field', 'p3')
def barrels(k): k.model(K('barrel_large'), h=.85, loc=(-.2, .1, 0), tint=('3c3128', '83705a')); k.model(K('barrel_small'), h=.5, loc=(.38, -.12, .24), tilt=(1.5, 0), rot=.5, tint=('33291f', '725f4b'))
@prop('field', 'o0', 'o1')
def dead(k): k.tree(CHAR(), 4.6, .2, (k.r.uniform(-.25, .25), 0))
@prop('field', 'o2')
def cart(k):
    m = ASHW(); [k.beam(m, (-.9, y, .62), (.9, y, .5), .24, .05) for y in (-.36, -.12, .12, .36)]; [k.beam(m, (-.9, y, z), (.85 - z * .4, y, z - .1), .05, .2) for y in (-.5, .5) for z in (.78, 1.0)]; [k.beam(m, (x, y, .5), (x, y * 1.1, 1.15), .07) for x in (-.8, 0, .7) for y in (-.5, .5)]
    wheel(k, m, (-.1, -.62, .45), .45, 0); wheel(k, m, (-.1, .62, .45), .45, .0); k.beam(m, (.8, -.3, .5), (2.0, -.25, .05), .08); k.beam(m, (.8, .3, .5), (2.0, .3, .08), .08); k.lathe(HAY(), [(0, .55), (.5, .6), (.4, .95), (0, 1.1)], (-.3, 0, 0), 14, k=.1)
@prop('field', 'o3')
def rocks(k): k.boulder(DRY(), (0, 0, -.2), (1.2, 1., 1.), k=.3); k.boulder(DRY(), (.7, -.2, -.1), (.6, .6, .55), k=.3); k.rubble(DRY(), 8, (-.9, 1.1), (-.6, .4), (.1, .25))
@prop('mine', 'p0')
def minecart(k):
    m = ASHW(); I = RUST(); V = [(-.6, .36), (.6, .36)]
    for i in range(4): z = .36 + i * .16; g = i * .035; [k.beam(m, (-.55 - g, y * (.34 + g), z), (.55 + g, y * (.34 + g), z), .05, .15) for y in (-1, 1)]; [k.beam(m, (x * (.55 + g), -.34 - g, z), (x * (.55 + g), .34 + g, z), .05, .15) for x in (-1, 1)]
    [k.beam(I, (x, y * .36, .26), (x * 1.18, y * .5, 1.0), .06, k=.003) for x in (-.56, 0, .56) for y in (-1, 1)]; [k.beam(I, (-.68, y * .48, .98), (.68, y * .48, .98), .06, k=.003) for y in (-1, 1)]; [k.beam(I, (x * .68, -.48, .98), (x * .68, .48, .98), .06, k=.003) for x in (-1, 1)]
    for x in (-.34, .34):
        for y in (-.36, .36): q = k.lathe(I, [(0, -.03), (.16, -.03), (.19, .0), (.16, .03), (0, .03)], n=14); q.matrix_basis = Matrix.Translation((x, y, .17)) @ Matrix.Rotation(pi / 2, 4, 'X')
    [k.boulder(ROCK(), (k.r.uniform(-.42, .42), k.r.uniform(-.24, .24), .78), (.34, .3, .3), k=.3) for _ in range(9)]; [k.boulder(CRY(), (k.r.uniform(-.35, .35), k.r.uniform(-.24, .1), .95), (.15, .13, .15), k=.3) for _ in range(4)]
@prop('mine', 'p1')
def tools(k): k.model(K('box_large'), h=.6, loc=(-.2, .1, 0), rot=.2, tint=('3f3327', '86715a')); k.beam(WOOD(), (.35, -.2, 0), (.2, .1, 1.05), .05); k.tube(IRON(), [(-.05, .0, .92), (.2, .08, 1.08), (.5, .12, 1.0)], .035, .012, n=6); k.model(K('barrel_small'), h=.48, loc=(.55, .05, 0), tint=('33291f', '725f4b'))
@prop('mine', 'p2')
def ore(k): [k.boulder(ROCK(), (k.r.uniform(-.5, .5), k.r.uniform(-.25, .3), -.08), (.5, .42, .5), k=.32) for _ in range(6)]; [k.tube(CRY(), [(x, y, .1), (x + dx, y - .05, h)], .07, .005, n=5) for x, y, dx, h in ((-.1, -.1, -.1, .75), (.05, -.05, .06, .95), (.18, -.15, .2, .62), (-.25, -.12, -.25, .5))]
@prop('mine', 'p3')
def crates(k): k.model(K('crates_stacked'), h=1.0, rot=.3, tint=('3f3327', '86715a')); k.ring(HAY(), (.7, -.2, .04), .16, .03); k.ring(HAY(), (.7, -.2, .09), .15, .03)
@prop('mine', 'o0', 'o1')
def crag(k): [k.boulder(ROCK(), (k.r.uniform(-.7, .7), k.r.uniform(-.4, .4), -.3), (k.r.uniform(.8, 1.3), .9, k.r.uniform(1.0, 2.2)), k=.36) for _ in range(5)]; k.rubble(ROCK(), 8, (-1.1, 1.1), (-.8, .3), (.12, .3))
@prop('mine', 'dy', 'dx')
def rails(k): pass
@prop('village', 'p0')
def furniture(k): wreck(k); k.model(K('chair'), h=.75, loc=(.7, -.25, .05), rot=2, tilt=(.0, 1.3), tint=('2a221e', '62544a'), sat=.1)
@prop('village', 'p1')
def pots(k): k.model(K('barrel_large'), h=.8, loc=(-.3, .1, 0), tint=('241d1a', '5a4c42'), sat=.15); k.lathe(mat('clay', '4a3529', '8a6650'), [(0, 0), (.16, 0), (.24, .2), (.2, .4), (.12, .48), (.15, .54), (.1, .52)], (.25, -.05, 0), 16); k.model(K('box_small'), h=.4, loc=(.6, .15, 0), rot=.4, tint=('2a221e', '62544a'), sat=.1)
@prop('village', 'p2')
def heap(k): k.rubble(STONE(), 22, (-.6, .6), (-.3, .3), (.14, .32)); [k.beam(CHAR(), (k.r.uniform(-.7, .1), k.r.uniform(-.3, .3), .1), (k.r.uniform(0, .8), k.r.uniform(-.3, .3), k.r.uniform(.3, .9)), .12) for _ in range(5)]; [k.boulder(COAL(), (k.r.uniform(-.4, .4), k.r.uniform(-.3, .1), .12), (.2, .2, .16)) for _ in range(5)]
@prop('village', 'p3')
def bed(k): k.model(K('bed_frame'), w=1.25, tint=('241d1a', '5a4c42'), sat=.1, rot=1.57); k.beam(CHAR(), (-.6, -.2, .3), (.5, .15, .95), .12); k.rubble(STONE(), 7, (-.5, .5), (-.4, 0), (.08, .22))
@prop('village', 'o0')
def well(k):
    for j in range(3): [k.stone(STONE(), (math.cos(a) * .62, math.sin(a) * .62, j * .24), (.38, .26, .23), (0, 0, a + pi / 2), k=.03, bev=.25) for a in [i * math.tau / 10 + j * .3 for i in range(10)]]
    k.lathe(mat('pit', '050506'), [(0, .5), (.52, .5)], n=16); [k.beam(CHAR(), (x, 0, .6), (x, 0, 2.0), .13) for x in (-.62, .62)]; k.beam(WOOD(), (-.75, 0, 1.6), (.8, 0, 1.6), .1); k.tube(HAY(), [(0, -.06, 1.6), (0, -.06, 1.05)], .018, n=5); k.lathe(ASHW(), [(0, .82), (.12, .82), (.15, 1.05), (.13, 1.05), (.1, .85)], (0, -.06, 0), 12)
    for y in (-1, 1): [k.beam(CHAR(), (x, 0, 2.3), (x + k.r.uniform(-.03, .03), y * k.r.uniform(.4, .7), 1.85), .2, .04) for x in (-.7, -.45, -.2, .1, .35, .62) if k.r.random() < .8]
    k.beam(CHAR(), (-.85, 0, 2.3), (.85, 0, 2.3), .1)
@prop('village', 'o1')
def house(k):  # the corner of a burnt house
    for a, b, h in ((0, 1.6, 0), (1, 1.4, 1)):
        q = Kit(k.r.random()); q.r = k.r; w_village(q, 2 if h else 0, 2.5)
        for o in q.piv.children: o.parent = k.piv; o.matrix_basis = Matrix.Translation((-1.25, .8, 0)) @ (Matrix.Rotation(-pi / 2, 4, 'Z') if h else Matrix.Identity(4)) @ Matrix.Translation((0 if not h else 0, 0, 0)) @ o.matrix_basis
        k.obs += q.obs
    k.beam(CHAR(), (-1.1, .6, 1.9), (.9, -.5, .2), .17, k=.03); k.beam(CHAR(), (-.6, .7, 2.0), (1.1, .1, .3), .15, k=.03); [k.boulder(COAL(), (k.r.uniform(-.8, .6), k.r.uniform(-.3, .5), -.03), (.3, .3, .2)) for _ in range(8)]; k.rubble(STONE(), 10, (-.9, .9), (-.6, .5), (.12, .3))
@prop('village', 'o2')
def vtree(k): k.tree(CHAR(), 4.2, .19, (.2, 0))
@prop('village', 'o3')
def chim(k):
    for i in range(12): w = 1.1 - .055 * i; [k.stone(STONE(), (x * w / 4, y * w / 4, i * .24), (w / 2 - .01, w / 2 - .01, .23), k=.03, bev=.22) for x in (-1, 1) for y in (-1, 1) if i < 11 or x > 0]
    hearth(k, -.52, .42); k.rubble(STONE(), 12, (-1, 1), (-.9, .2), (.12, .3)); k.beam(CHAR(), (.4, -.4, 0), (1.2, .3, 1.1), .15)
@prop('forge', 'p0')
def anvil(k):
    m = IRON(); k.model(LOW + 'stump.glb', h=.42, tint=('2a211c', '5e4e42'), sat=.1); k.stone(m, (0, 0, .42), (.4, .26, .1), k=.003, bev=.1); k.stone(m, (0, 0, .5), (.22, .16, .14), k=.003, bev=.1); k.stone(m, (-.04, 0, .62), (.52, .24, .17), k=.003, bev=.08); k.tube(m, [(.2, 0, .72), (.36, 0, .73), (.52, 0, .755)], .08, .015, n=10); k.beam(MELT(), (-.25, -.02, .81), (.12, .03, .81), .05, .03, k=0)
    k.beam(WOOD(), (.3, -.32, 0), (.12, -.2, .5), .05); k.stone(m, (.32, -.34, .0), (.24, .12, .12), (0, 0, .5), k=0, bev=.1)
@prop('forge', 'p1')
def ingots(k): [k.stone(IRON() if j < 2 or i else MELT(), (-.28 + i * .28 + j * .1, 0, j * .13), (.22, .6, .12), k=.004, bev=.2) for j in range(3) for i in range(3 - j)]; k.model(K('barrel_small'), h=.5, loc=(.75, .1, 0), tint=('2a2420', '5e5048'), sat=.1)
@prop('forge', 'p2')
def crucible(k): k.lathe(IRON(), [(0, .12), (.26, .12), (.4, .4), (.42, .68), (.48, .7), (.44, .62), (.36, .56)], n=18); k.lathe(MELT(), [(0, .6), (.38, .6)], n=18); [k.stone(BLACK(), (math.cos(a) * .3, math.sin(a) * .3, 0), (.16, .16, .16), k=.01) for a in (0.3, 1.9, 3.4, 5)]; k.ring(IRON(), (-.48, 0, .5), .09, .025, (0, pi / 2, 0)); k.ring(IRON(), (.48, 0, .5), .09, .025, (0, pi / 2, 0)); k.tube(HOT(), [(.3, -.35, .62), (.36, -.44, .3), (.4, -.5, 0)], .06, .1, k=.02)
@prop('forge', 'p3')
def weapons(k): k.beam(WOOD(), (-.55, 0, 0), (-.55, .1, .95), .08); k.beam(WOOD(), (.55, 0, 0), (.55, .1, .95), .08); k.beam(WOOD(), (-.65, 0, .75), (.65, 0, .75), .08); [(k.beam(IRON(), (x, -.22, 0), (x + .02, -.03, .82), .07, .015, k=.0), k.beam(IRON(), (x - .1, -.02, .85), (x + .13, -.02, .85), .04, k=0), k.beam(WOOD(), (x + .02, -.02, .85), (x + .03, .01, 1.03), .035)) for x in (-.36, -.02, .33)]
@prop('forge', 'o0')
def crane(k): k.beam(IRON(), (0, 0, -1), (0, 0, 2.9), .24, k=.005); k.beam(IRON(), (-.2, 0, 2.7), (1.7, -.3, 2.9), .18, k=.005); k.beam(IRON(), (0, 0, 1.9), (.9, -.15, 2.75), .1, k=.004); k.chain(IRON(), (1.5, -.27, 2.8), (1.5, -.27, 1.4), 0, .2, .03); k.lathe(IRON(), [(0, .75), (.22, .75), (.34, 1.0), (.36, 1.3), (.41, 1.32), (.3, 1.22)], (1.5, -.27, 0), 16); k.lathe(MELT(), [(0, 1.24), (.31, 1.24)], (1.5, -.27, 0), 16)
@prop('forge', 'o1')
def spire(k): [k.stone(BLACK(), (k.r.uniform(-.7, .7), k.r.uniform(-.4, .4), -.5), (k.r.uniform(.35, .6), k.r.uniform(.35, .6), k.r.uniform(1.2, 3.2)), (k.r.uniform(-.1, .1), k.r.uniform(-.12, .12), k.r.uniform(0, 1)), k=.03, bev=.1) for _ in range(8)]
@prop('forge', 'o2')
def stack(k): [k.lathe(BLACK(), [(0, i * .5), (.72 - i * .05, i * .5), (.72 - i * .05, i * .5 + .46), (0, i * .5 + .48)], n=12, k=.012) for i in range(6)]; [k.ring(IRON(), (0, 0, z), r, .06) for z, r in ((.5, .7), (1.5, .6), (2.5, .5))]; k.lathe(MELT(), [(0, 2.99), (.3, 2.99)], n=12); [k.stone(MELT(), (x, -.68, .2), (.13, .1, .55), k=0) for x in (-.2, .0, .2)]
@prop('forge', 'o3')
def hang(k): [k.chain(IRON(), (x, 0, 2.6), (x + .05, 0, z), 0, .22, .035) for x, z in ((-.5, .6), (0, .1), (.45, 1.0))]; k.beam(IRON(), (-.9, 0, 2.6), (.9, 0, 2.65), .2, k=.005); [k.beam(IRON(), (x, 0, -.6), (x, 0, 2.6), .2, k=.005) for x in (-.85, .85)]
@prop('all', 'b0', 'b1')
def dbones(k): bones(k)
@prop('all', 'r0', 'r1')
def drub(k):
    m = dict(field=DRY, mine=ROCK, village=STONE, forge=BLACK)[zone](); k.rubble(m, 14, (-.45, .45), (-.35, .35), (.06, .22))
    if zone == 'village': [k.beam(CHAR(), (k.r.uniform(-.6, 0), k.r.uniform(-.3, .3), .05), (k.r.uniform(0, .6), k.r.uniform(-.3, .3), .08), .08) for _ in range(4)]
if zone == 'mine':  # rails lie on the floor; one length is 2.5 m
    def rail(k, n):
        [k.beam(WOOD(), (.21 + i * .417, -.42, .02), (.21 + i * .417, .42, .02), .17, .07, k=.012) for i in range(6)]; [k.beam(RUST(), (0, y, .08), (2.5, y, .08), .06, .09, k=.002) for y in (-.26, .26)]
        if n == 'dx':
            for o in k.piv.children: o.matrix_basis = Matrix.Translation((-2.5, 0, 0)) @ o.matrix_basis
            k.piv.rotation_euler[2] += pi / 2
    T['dy'] = T['dx'] = rail
if zone == 'chest':  # shared by all zones
    T.clear(); lid = lambda new: next(o for o in new if 'lid' in o.name)
    def chest(k, n): 
        def op(new): o = lid(new); o.rotation_mode = 'XYZ'; o.rotation_euler = (-1.75, 0, 0) if n == 'open' else (0, 0, 0)
        k.model(K('chest_gold'), w=.98, tint=('4a3826', 'a08660'), sat=.55, rough=.5, open=op)
        if n == 'open': k.stone(mat('coins', '7a5a20', 'e0b050', rough=.3, metal=.6, scale=14), (0, -.02, .22), (.7, .4, .2), k=.05, f=6)
    T['closed'] = T['open'] = chest
if zone == 'rope': exec(open(os.path.join(os.path.dirname(os.path.abspath(__file__)), 'rope.py')).read())
if zone == 'sluice': exec(open(os.path.join(os.path.dirname(os.path.abspath(__file__)), 'sluice.py')).read())
if zone == 'bells': exec(open(os.path.join(os.path.dirname(os.path.abspath(__file__)), 'bells.py')).read())
if zone == 'chains':
    for f_ in ('bells.py', 'chains.py'): exec(open(os.path.join(os.path.dirname(os.path.abspath(__file__)), f_)).read())
if zone == 'pans': exec(open(os.path.join(os.path.dirname(os.path.abspath(__file__)), 'pans.py')).read())
if place == 'ashford': exec(open(os.path.join(os.path.dirname(os.path.abspath(__file__)), 'ashford.py')).read())
def shoot(n):
    k = Kit(zone + n); k.piv.rotation_euler[2] = math.radians(-45); T[n](k, n); bpy.context.view_layer.update(); fx = []; fy = []; se, ce = math.sin(EL), math.cos(EL); obs = [o for o in k.obs if o.type == 'MESH' and not o.hide_render]
    for o in obs:
        for c in o.bound_box: w = o.matrix_world @ Vector(c); fx.append(w.x * ppm); fy.append(-(w.y * se + w.z * ce) * ppm)
    wall = n[0] in 'wfd' and zone != 'chest'; pad = 6 if wall else 26; x0, x1, y0, y1 = min(fx) - pad, max(fx) + pad * 1.8, min(fy) - pad, max(fy) + pad; W, H = math.ceil(x1 - x0), math.ceil(y1 - y0); cx, cy = (x0 + W / 2), (y0 + H / 2)
    frame(sc, W, H, (cx / ppm, -cy / ppm / se, 0), ppm); pl = None
    if not wall: me = bpy.data.meshes.new('pl'); me.from_pydata([(-9, -9, 0), (9, -9, 0), (9, 9, 0), (-9, 9, 0)], [], [(0, 1, 2, 3)]); pl = bpy.data.objects.new('pl', me); sc.collection.objects.link(pl); pl.is_shadow_catcher = True
    sc.render.filepath = os.path.join(out, n + '.png'); bpy.ops.render.render(write_still=True); A[n] = [-x0, -y0]
    for o in list(bpy.data.objects):
        if o.type in ('MESH', 'EMPTY'): bpy.data.objects.remove(o)
    for me in list(bpy.data.meshes): bpy.data.meshes.remove(me)
f = os.path.join(out, 'anchors.json'); A = json.load(open(f)) if only and os.path.exists(f) else {}; t0 = time.time()
for n in only or list(T):
    try: shoot(n)
    except Exception as e: print('Terror', n, repr(e)[:300]); [bpy.data.objects.remove(o) for o in list(bpy.data.objects) if o.type in ('MESH', 'EMPTY')]
json.dump(A, open(f, 'w')); print('PIECES', zone, len(only or T), round(time.time() - t0), 's')
