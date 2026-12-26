"""The Empty Sluice: walls of an old dam, tall wet stone with salt and green water stains, iron rings and chains. Read by pieces.py when the zone is sluice."""
T.clear()
DAM = lambda: mat('dam', '2b3438', '7d8a8a', scale=1.5, vary=.3, edge=.45, rough=.5); DARK = lambda: mat('damd', '20292d', '58666a', scale=1.6, vary=.3, edge=.4, rough=.45); SALT = lambda: mat('salt', '9fb0b4', 'eef2f0', rough=.4, scale=3, vary=.2, edge=.4)
VERD = lambda: mat('verd', '1f4a4a', '5fa09a', rough=.35, scale=5, vary=.4); OLD = lambda: mat('old', '2e2a26', '857a6c', grain=True, edge=.55, vary=.25); RU = lambda: mat('ru', '33201a', '8a5a3c', rough=.65, metal=.4, edge=.6)
def crust(k, L, n, y=-.14):
    for i in range(n): k.boulder(SALT(), (k.r.uniform(.08, L - .08), y + k.r.uniform(-.1, .05), -.07), (k.r.uniform(.14, .34), .18, k.r.uniform(.1, .22)), k=.18)
def w_sluice(k, v, L):
    courses(k, DARK(), L, .5, .52, (.25, .25), (.5, .9), front=-.07, top=.0, jit=.015, rough=.03, bev=.14, gap=.018)
    for o in range(1): courses(k, DAM(), L, 1.85, .42, (.34, .4), (.5, .95), top=.0, jit=.02, rough=.028, bev=.13, gap=.02)
    x = .0
    while x < L - .1: w = min(L - x, k.r.uniform(.6, .95)); k.stone(DAM(), (x + w / 2, .16, 1.86), (w - .02, .6, .2), k=.03, bev=.14); x += w
    # the mark the water has left, and salt that runs down from the joints
    k.beam(VERD(), (0, -.012, .93), (L, -.012, .93), .03, .05, k=.006)
    for i in range(int(L * 2.2)): x = k.r.uniform(.12, L - .12); h = k.r.uniform(.25, .7); k.boulder(SALT() if k.r.random() < .6 else VERD(), (x, .0, .95 - h), (k.r.uniform(.05, .11), .05, h), k=.12)
    if v == 1 and L > 2: [(k.ring(RU(), (x, -.07, 1.42), .13, .03, (pi / 2, 0, 0)), k.chain(RU(), (x, -.1, 1.3), (x + .02, -.1, k.r.uniform(.4, .8)), L=.17, r=.026)) for x in (.6, 1.85)]
    if v == 2 and L > 2:  # an iron grate where the water ran
        k.stone(mat('pit', '04070a'), (L / 2, -.06, .42), (.95, .06, .85), k=0, cuts=1); [k.beam(RU(), (L / 2 - .4 + i * .2, -.12, .4), (L / 2 - .4 + i * .2, -.12, 1.28), .05, k=.003) for i in range(5)]; k.beam(RU(), (L / 2 - .55, -.12, 1.28), (L / 2 + .55, -.12, 1.28), .09, k=.004); k.beam(RU(), (L / 2 - .55, -.12, .84), (L / 2 + .55, -.12, .84), .06, k=.004)
    crust(k, L, int(L * 3))
WALL = w_sluice
def low(k, v, L):
    for i in range(2): k.stone(DAM(), (L * (i + .5) / 2, -.17, 0), (L / 2 - .02, .36, .3), k=.02, bev=.12)
    k.stone(DARK(), (L / 2, -.2, -1.1), (L, .3, 1.1), k=.02, bev=.03); [k.stone(DARK(), (L * (i + .5) / 3, -.36, -.42 - .4 * j), (L / 3 - .03, .1, .38), k=.025, bev=.1) for i in range(3) for j in range(2)]; crust(k, L, 3, -.3)
    if v: k.ring(RU(), (L / 2, -.42, -.2), .12, .03, (pi / 2, 0, 0))
def side_(k, n):
    side, kind, v = n[1], n[0], n[2:]; L = 1.25 if kind == 'f' or 'h' in v else 2.5; v = int(v.strip('h') or 0); (low if kind == 'f' else WALL)(k, v, L)
    if side == 'x':
        for o in k.piv.children: o.matrix_basis = Matrix.Translation((-L, 0, 0)) @ o.matrix_basis
        k.piv.rotation_euler[2] += pi / 2
for s_ in 'yx':
    for i in range(3): T[f'w{s_}{i}'] = side_
    for n in ('0h', '1h'): T[f'w{s_}{n}'] = side_
    for n in '01': T[f'f{s_}{n}'] = side_
def cap(k, n):
    [k.stone(DAM(), (0, 0, i * .52), (.66, .66, .51), (0, 0, k.r.uniform(-.02, .02)), k=.025, bev=.12) for i in range(4)]; k.stone(DARK(), (0, 0, 0), (.8, .8, .3), k=.03, bev=.14); k.stone(DAM(), (0, 0, 2.08), (.82, .82, .2), k=.03, bev=.14); crust(k, .6, 4, -.42); k.stone(VERD(), (0, 0, .93), (.675, .675, .045), k=.004)
T['cap'] = cap
def tower(k, n):
    """One of the two towers that held the gate, and what is left of its slot."""
    h = 8 if n == 'o0' else 5
    for i in range(h): w = 1.25 - i * .035; [k.stone(DAM(), (x * w / 4, y * w / 4, i * .46 - .5), (w / 2 - .015, w / 2 - .015, .45), k=.03, bev=.13) for x in (-1, 1) for y in (-1, 1) if not (i == h - 1 and x + y > 0)]
    [k.beam(RU(), (x, -.66, -.3), (x, -.62, h * .42 - .4), .14, k=.006) for x in (-.18, .18)]; k.chain(RU(), (.4, -.66, h * .4 - .5), (.42, -.7, .3), 0, .24, .04)
    for i in range(7): a = k.r.uniform(-.55, .55); k.boulder(SALT(), (a, -.6, -.3), (.34, .22, k.r.uniform(.3, .9)), k=.2)
T['o0'] = T['o1'] = tower
