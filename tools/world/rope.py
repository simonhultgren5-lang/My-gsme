"""The Rope Mile: islands of wet salt clay over a ravine, rope rails on crooked posts, masts with torn flags. Read by pieces.py when the zone is rope."""
T.clear()
OLD = lambda: mat('old', '2e2a26', '857a6c', grain=True, edge=.55, vary=.25); ROPE = lambda: mat('ropem', '4a3a22', 'b79a64', scale=9, vary=.3, edge=.3); MUD = lambda: mat('mud', '2b2a29', '6d6860', scale=1.5, vary=.3, edge=.18, rough=.55); SALT = lambda: mat('salt', '9fb0b4', 'eef2f0', rough=.4, scale=3, vary=.2, edge=.4)
YEL = lambda: mat('yel', '7a5210', 'd9a433', scale=5, vary=.3); FLAG = lambda: mat('flag', '2f3336', '7d8482', scale=5, vary=.4)
def rag(k, m, x, y, z, w, h, blow=.25, side=1, torn=.3):
    """A torn cloth that hangs from (x, y, z) and leans with the wind."""
    bm = bmesh.new(); bmesh.ops.create_grid(bm, x_segments=8, y_segments=12, size=.5); ph = k.r.uniform(0, 6)
    for v in bm.verts:
        u, d = v.co.x, .5 - v.co.y; cutoff = 1 - torn * (.5 + .5 * math.sin(u * 19 + ph)); e = d * cutoff
        v.co = Vector((x + u * w * (1 - .25 * d) + side * blow * d ** 1.4 * h, y - .03 - .06 * math.sin(d * 6 + ph + u * 3), z - e * h * (1 - .22 * blow)))
    me = bpy.data.meshes.new('m'); bm.to_mesh(me); k.add(me, m)
def cord(k, a, b, sag, r=.035):
    a, b = Vector(a), Vector(b); P = [a.lerp(b, i / 9) - Vector((0, 0, sag * 4 * (i / 9) * (1 - i / 9))) for i in range(10)]; k.tube(ROPE(), [tuple(p) for p in P], r, n=7)
def knot(k, x, y, z, r=.12):
    for i in range(3): k.ring(ROPE(), (x, y, z + (i - 1) * .055), r, .032)
def stake(k, x, y, h, w=.15, salt=True):
    a, b = k.r.uniform(-.07, .07), k.r.uniform(-.05, .05); k.beam(OLD(), (x, y, -.15), (x + a, y + b, h), w, k=.03)
    if salt: k.boulder(SALT(), (x + .03, y - .05, -.07), (w * 1.9, w * 1.7, .16), k=.14)
    return x + a, y + b
def bank(k, L, y0, h, n):
    for i in range(n): k.boulder(MUD(), (L * (i + .5) / n + k.r.uniform(-.06, .06), y0 + k.r.uniform(-.05, .05), -.16), (L / n * 1.45, .5, h * k.r.uniform(.8, 1.25)), k=.24)
    for i in range(n): k.boulder(SALT(), (k.r.uniform(.1, L - .1), y0 - .12 + k.r.uniform(-.1, .06), h * .35 - .1), (k.r.uniform(.12, .28), .16, .12), k=.16)
def w_rope(k, v, L):
    bank(k, L, .2, .34, int(L / .42)); X = (.14, L / 2, L - .14) if L > 2 else (.14, L - .14); H = [k.r.uniform(1.0, 1.25) for _ in X]; top = [stake(k, x, .16, h) for x, h in zip(X, H)]
    for (x, y), h in zip(top, H): knot(k, x, y, h - .14); knot(k, x * .6 + .4 * x, y, h * .52)
    gone = 0 if v == 2 and L > 2 else -1
    for i in range(len(X) - 1):
        a, b = top[i], top[i + 1]
        if i == gone:  # one rope has parted and hangs down
            cord(k, (a[0], a[1], H[i] - .14), (a[0] + .32, a[1] - .12, .05), -.05); cord(k, (b[0], b[1], H[i + 1] - .14), (b[0] - .22, b[1] - .1, .12), -.04); k.beam(OLD(), (a[0] + .15, .05, .12), (b[0] - .1, -.05, .3), .1, .04); continue
        cord(k, (a[0], a[1], H[i] - .14), (b[0], b[1], H[i + 1] - .14), .17); cord(k, (a[0], a[1], H[i] * .52), (b[0], b[1], H[i + 1] * .52), .10, .028)
        if v == 1: m = (a[0] + b[0]) / 2; rag(k, FLAG(), m, .12, (H[i] + H[i + 1]) / 2 - .29, .2, .42)
    cord(k, (0, .16, H[0] - .2), (top[0][0], top[0][1], H[0] - .14), .02); cord(k, (top[-1][0], top[-1][1], H[-1] - .14), (L, .16, H[-1] - .2), .02)
WALL = w_rope
def low(k, v, L):
    bank(k, L, -.2, .22, 3); 
    # what holds the island up: beams driven into the ravine
    for x in (.2, L - .2): k.beam(OLD(), (x, -.36, -1.0), (x + .02, -.34, .02), .15, k=.03)
    k.beam(OLD(), (0, -.4, -.12), (L, -.4, -.1), .13, k=.03)
    if v: a = stake(k, L / 2, -.2, .5, .12); knot(k, a[0], a[1], .38, .1)
def island(k, n):
    side, kind, v = n[1], n[0], n[2:]; L = 1.25 if kind == 'f' or 'h' in v else 2.5; v = int(v.strip('h') or 0); (low if kind == 'f' else WALL)(k, v, L)
    if side == 'x':
        for o in k.piv.children: o.matrix_basis = Matrix.Translation((-L, 0, 0)) @ o.matrix_basis
        k.piv.rotation_euler[2] += pi / 2
for s_ in 'yx':
    for i in range(3): T[f'w{s_}{i}'] = island
    for n in ('0h', '1h'): T[f'w{s_}{n}'] = island
    for n in '01': T[f'f{s_}{n}'] = island
def cap(k, n):
    k.boulder(MUD(), (0, 0, -.16), (.7, .66, .42), k=.22); x, y = stake(k, 0, 0, 1.45, .22); k.stone(OLD(), (x, y, 1.42), (.3, .3, .07), k=.02); knot(k, x * .8, y * .8, 1.12, .17); knot(k, x * .5, y * .5, .6, .17); k.boulder(SALT(), (x, y, 1.44), (.24, .22, .09), k=.12)
T['cap'] = cap
def mast(k, n):
    """A mast with a torn flag: seen from far away it says that somebody once kept this road."""
    k.boulder(MUD(), (0, 0, -.16), (.85, .8, .42), k=.22); k.beam(OLD(), (0, 0, -.1), (.06, .02, 2.6), .2, k=.03); knot(k, .03, .01, 1.9, .15); knot(k, .02, .01, .9, .15)
    for a in (.6, 2.7, 4.6): cord(k, (.03, .01, 1.85), (math.cos(a) * .6, math.sin(a) * .55, .02), .05, .02); k.beam(OLD(), (math.cos(a) * .62, math.sin(a) * .57, -.05), (math.cos(a) * .55, math.sin(a) * .5, .16), .07)
    rag(k, FLAG() if n[-1] == '0' else YEL(), .45, .02, 2.52, .75, .7, blow=.55, torn=.5)
T['pil0'] = mast
def windlass(k, n):
    k.boulder(MUD(), (0, 0, -.16), (.95, .7, .36), k=.22)
    for x in (-.36, .36): k.beam(OLD(), (x, -.18, -.05), (x, .0, .95), .13, k=.02); k.beam(OLD(), (x, .2, -.05), (x, .0, .95), .13, k=.02)
    o = k.tube(ROPE(), [(-.28, 0, .72), (.28, 0, .72)], .22, n=14, k=.02); [k.tube(ROPE(), [(-.27 + i * .06, math.cos(a) * .23, .72 + math.sin(a) * .23) for a in [j * math.tau / 14 for j in range(15)]], .03, n=5) for i in range(10)]
    k.tube(OLD(), [(-.55, 0, .72), (.55, 0, .72)], .055, n=8); k.beam(IRON(), (.55, 0, .72), (.55, -.24, .55), .045); cord(k, (-.1, -.22, .72), (-.25, -.6, .02), .06)
T['pil1'] = windlass
def spire(k, n):
    """Rock that stands up out of the ravine, white with salt where the rain runs."""
    s, h = (1., 3.2) if n == 'o0' else (.72, 2.0); m = ROCK()
    for i in range(6): w = s * (1.15 - i * .16); z = -.5 + i * h / 6.4; k.boulder(m, (k.r.uniform(-.1, .1), k.r.uniform(-.1, .1), z), (w * 1.3, w * 1.15, h * .32), k=.34, f=1.5)
    for i in range(9): a = k.r.uniform(3.4, 6.1); z = k.r.uniform(.1, h * .78); r = s * .62 * (1.08 - z / h * .7); k.boulder(SALT(), (math.cos(a) * r, math.sin(a) * r, z), (.3 * s, .2 * s, k.r.uniform(.16, .5) * s), k=.2)
T['o0'] = T['o1'] = spire
def ruin(k, n):
    """What is left of a bridge."""
    for x in (-.7, .6): stake(k, x, .3, 1.25, .17, 0); stake(k, x, -.35, 1.1, .17, 0)
    for i in range(6): a = -.8 + i * .24; k.stone(OLD(), (a, k.r.uniform(-.05, .05), .55 + k.r.uniform(-.03, .03) - max(0, a - .1) * .5), (.2, 1.05, .05), (k.r.uniform(-.05, .05), max(0, a) * .5, k.r.uniform(-.1, .1)), k=.012)
    cord(k, (-.7, -.35, 1.0), (.6, -.35, .95), .2); cord(k, (.6, .3, 1.1), (1.05, .2, -.1), -.1)
T['o2'] = ruin
def snap(k, n):  # broken planks with a rope over them
    for i in range(6): a = k.r.uniform(-.4, .4); L = k.r.uniform(.45, .8); c, s = math.cos(a), math.sin(a); y = -.3 + i * .12; k.beam(OLD(), (-L * c / 1.2, y - L * s * .4, .05 + i * .035), (L * c / 1.2, y + L * s * .4, .07 + i * .05), .15, .05, k=.02)
    cord(k, (-.4, -.3, .32), (.45, .1, .2), -.08)
T['p1'] = snap
def stakes(k, n):  # poles that are waiting to be set out, with their cloths tied on
    for i in range(5): y = -.16 + i * .08; k.beam(OLD(), (-.75, y, .07 + (i % 2) * .09), (.75, y + k.r.uniform(-.05, .05), .09 + (i % 2) * .09), .1, k=.02)
    for x in (-.5, .1, .55): rag(k, YEL(), x, -.2, .2, .16, .22, blow=.4)
    knot(k, 0, 0, .1, .16)
T['p2'] = stakes
