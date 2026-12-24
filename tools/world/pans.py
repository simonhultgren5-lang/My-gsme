"""The Mirror Pans: rims of white sinter that water has built, basins on basins, and lumps of cube salt. Read by pieces.py when the zone is pans."""
T.clear()
def paint_(nt):
    """ChatGPT's painted salt, laid on from three sides."""
    N = nt.nodes.new; t = N('ShaderNodeTexImage'); t.image = bpy.data.images.load(os.path.abspath('../../docs/from_chatgpt/act2/ground_pans.webp'), check_existing=True); t.projection = 'BOX'; t.projection_blend = .3
    c = N('ShaderNodeTexCoord'); m = N('ShaderNodeMapping'); m.inputs[3].default_value = (.42, .42, .42); nt.links.new(c.outputs['Object'], m.inputs[0]); nt.links.new(m.outputs[0], t.inputs[0]); g = N('ShaderNodeGamma'); g.inputs[1].default_value = 2.6; nt.links.new(t.outputs[0], g.inputs[0]); return g.outputs[0]
WHITE = lambda: mat('white', '718993', 'b4bcbb', rough=.6, scale=2.4, vary=.05, edge=.22, src=paint_); CUBE = lambda: mat('cube', '8fb0ba', 'dfe9ea', rough=.3, scale=3, vary=.22, edge=.45)
GREY = lambda: mat('grey', '43555c', '7d8a8c', rough=.7, scale=2.6, vary=.12, src=paint_)
def WATER():
    m = mat('water', '2f8f98', '62c6c8', rough=.12, scale=1.1, vary=0, edge=0, glow=('2aa6ae', .22)); m.node_tree.nodes['Principled BSDF'].inputs['Specular IOR Level'].default_value = .8; return m
def surf(k, m, P, nu, nv, wrap=False):
    """A skin over a grid of points."""
    V = [tuple(p) for p in P.reshape(-1, 3)]; F = [(a * nv + b, ((a + 1) % nu) * nv + b, ((a + 1) % nu) * nv + b + 1, a * nv + b + 1) for a in range(nu if wrap else nu - 1) for b in range(nv - 1)]
    me = bpy.data.meshes.new('m'); me.from_pydata(V, [], F); me.update(); return k.add(me, m, smooth=True)
def prof(pts, n):
    """A soft line through the corners of a cross section."""
    pts = np.array(pts, float); d = np.r_[0, np.cumsum(np.hypot(*np.diff(pts, axis=0).T))]; t = np.linspace(0, d[-1], n * 4); q = np.stack([np.interp(t, d, pts[:, i]) for i in (0, 1)], 1); w = np.hanning(19); w /= w.sum()
    pad = np.vstack([np.repeat(q[:1], 9, 0), q, np.repeat(q[-1:], 9, 0)]); q = np.stack([np.convolve(pad[:, i], w, 'valid') for i in (0, 1)], 1); return q[np.linspace(0, len(q) - 1, n).round().astype(int)]
def N2(x, y, o): return mn.noise(Vector((x, y, o)))
def rim(k, L, pts, amp=.10, drip=.085, seed=0., m=None):
    """A lip of sinter along x: it bulges, sags and drips. Both ends keep the plain section, so that pieces meet."""
    nu = max(8, int(L / .035)); q = prof(pts, 60); P = np.zeros((nu, 60, 3)); zt = max(p[1] for p in pts)
    for i in range(nu):
        x = L * i / (nu - 1); e = float(sm(0, .22, x) * sm(0, .22, L - x)); w = amp * e * (N2(x * 1.3, 0, seed) * 1.3 + .5 * N2(x * 3.4, 3, seed)); h = 1 + .16 * e * N2(x * 1.7, 7, seed)
        for j in range(60):
            y, z = q[j]; f = max(0, min(1, (.34 - y) / .3)); r = max(0., N2(x * 8, z * .7, seed + 5)) * 1.7 + .7 * N2(x * 17, z * 1.4, seed + 9)  # columns that ran down the front
            P[i, j] = (x, y - f * (w + drip * r * e) + .012 * N2(x * 9, z * 9 + y * 9, seed + 2), z * (h if z > 0 else 1) + .012 * N2(x * 11, y * 11, seed + 4))
    o = surf(k, m or WHITE(), P, nu, 60)
    for i in (0, nu - 1): me = bpy.data.meshes.new('m'); me.from_pydata([tuple(p) for p in P[i]], [], [tuple(range(60))[::1 if i else -1]]); me.update(); k.add(me, m or WHITE())
    return o
BACK = [(.62, -.1), (.6, .5), (.5, .62), (.3, .56), (.12, .6), (.0, .57), (-.03, .48), (.08, .36), (.05, .32), (-.09, .31), (-.13, .23), (-.05, .1), (-.07, -.12)]
def w_pans(k, v, L):
    s = k.r.uniform(0, 90); rim(k, L, BACK, seed=s)
    if v == 1 and L > 2: rim(k, L, [(.95, .3), (.9, .8), (.72, .92), (.45, .86), (.36, .82), (.33, .7), (.42, .55), (.42, .3)], seed=s + 11, drip=.07); k.lathe(WATER(), [(0, .5), (.1, .5)], (L / 2, .3, 0), 8)
    if v == 2:
        for i in range(9): a = k.r.uniform(.2, L - .2); q = k.r.uniform(.1, .24); k.stone(CUBE(), (a, k.r.uniform(.12, .42), .5), (q, q, q), [k.r.uniform(-.6, .6) for _ in range(3)], k=.004, bev=.05, cuts=1)
    [k.boulder(WHITE(), (k.r.uniform(.15, L - .15), k.r.uniform(-.3, -.12), -.06), (k.r.uniform(.12, .3), k.r.uniform(.1, .2), .16), k=.12) for _ in range(3)]
WALL = w_pans
def low(k, v, L): rim(k, L, [(.0, -.1), (-.02, .16), (-.08, .24), (-.18, .22), (-.27, .23), (-.33, .16), (-.3, .06), (-.33, -.1)], amp=.05, drip=.03, seed=k.r.uniform(0, 90))
for s_ in 'yx':
    for i in range(3): T[f'w{s_}{i}'] = walls
    for n in ('0h', '1h'): T[f'w{s_}{n}'] = walls
    for n in '01': T[f'f{s_}{n}'] = walls
def basin(k, x, y, z, r, h, seed, m=None):
    """A round pool of sinter with water to the brim, and curtains of stone hanging from it."""
    nu = int(r * 90); q = prof([(r * .82, z - .06), (r * .9, z + .02), (r * .98, z + .05), (r * 1.05, z + .0), (r * 1.06, z - .1), (r * .99, z - h * .5), (r * 1.02, z - h * .8), (r * 1.1, z - h - .1)], 40); P = np.zeros((nu, 40, 3))
    for i in range(nu):
        a = math.tau * i / nu; c, s = math.cos(a), math.sin(a); w = 1 + .13 * N2(c * 1.6, s * 1.6, seed) + .05 * N2(c * 5, s * 5, seed + 3)
        for j in range(40):
            R, Z = q[j]; f = max(0, min(1, (z + .03 - Z) / .15)); t = max(0., N2(c * r * 8, s * r * 8, seed + 6)) * 1.5; R = R * w + f * .06 * t; P[i, j] = (x + c * R, y + s * R, Z - f * .0)
    surf(k, m or WHITE(), P, nu, 40, wrap=True); k.lathe(WATER(), [(0, z - .015), (r * .97, z - .015)], (x, y, 0), 40)
T['o0'] = lambda k, n: [basin(k, .1, .75, 1.25, .95, 1.3, 3.), basin(k, -.95, .05, .8, .8, .9, 8.), basin(k, .85, -.2, .5, .85, .6, 14.), basin(k, -.35, -.85, .22, .62, .3, 21.)]
T['o3'] = lambda k, n: [basin(k, .0, .3, .55, .8, .6, 33.), basin(k, .75, -.45, .24, .55, .3, 40.)]
def column(k, n):
    """What dripping water builds in ten thousand years."""
    z = -.1; r = .42
    for i in range(7): h = k.r.uniform(.2, .34); k.lathe(WHITE(), [(0, z), (r * .8, z), (r * 1.08, z + h * .35), (r, z + h * .8), (r * .72, z + h), (0, z + h)], (k.r.uniform(-.03, .03), k.r.uniform(-.03, .03), 0), 22, k=.05); z += h * .86; r *= k.r.uniform(.82, .93)
    [k.boulder(WHITE(), (math.cos(a) * .45, math.sin(a) * .4, -.06), (.24, .22, .2), k=.12) for a in (.4, 1.9, 3.6, 5.1)]
T['pil0'] = column
def cubes(k, n, r, h, big, m=None):
    for i in range(n):
        a = k.r.uniform(0, math.tau); d = r * math.sqrt(k.r.random()); z = h * (1 - (d / r) ** 2); q = big * k.r.uniform(.45, 1) * (1.1 - .5 * d / r); k.stone(m or CUBE(), (math.cos(a) * d, math.sin(a) * d * .9, z - q * .55), (q, q, q * k.r.uniform(.8, 1.1)), [k.r.uniform(-.5, .5) for _ in range(3)], k=.004, bev=.05, cuts=1)
def lump(k, n):
    """Grown over something: a smooth crust below, cubes of salt on top."""
    v = int(n[1]); w = (.62, .54, .7)[v]; h = (.62, .8, .46)[v]; k.boulder(WHITE(), (0, 0, -.12), (w * 1.35, w * 1.2, h + .12), k=.16); k.boulder(WHITE(), (.06, -.05, -.1), (w * 1.6, w * 1.4, h * .5), k=.14); cubes(k, 34, w * .74, h * .95, .24); cubes(k, 16, w * .95, h * .3, .17)
for i in range(3): T[f's{i}'] = lump
def shards(k, n): [k.stone(CUBE(), (math.cos(a) * d, math.sin(a) * d, -q * .3), (q, q, q), [k.r.uniform(-.7, .7) for _ in range(3)], k=.004, bev=.05, cuts=1) for a, d, q in ((k.r.uniform(0, 6.3), .58 * k.r.random() ** .4, k.r.uniform(.06, .17)) for _ in range(30))]
T['sx'] = shards
def bath(k, n):
    """A hot pool in the floor. Filled it glows, dry it shows its bed."""
    basin(k, 0, 0, .10, .88, .12, 52.)
    if n == 'bath1': [o.data.materials.clear() or o.data.materials.append(GREY()) for o in k.obs if o.data.materials and o.data.materials[0].name == 'water']; [k.boulder(GREY(), (math.cos(a) * d, math.sin(a) * d, -.03), (.3, .26, .12), k=.12) for a, d in ((.3, .3), (1.5, .5), (2.9, .35), (4.1, .55), (5.3, .2))]; [k.tube(mat('seep', '1c5a62', glow=('2aa6ae', .8)), [(math.cos(a) * .1, math.sin(a) * .1, .1), (math.cos(a + .2) * .4, math.sin(a + .2) * .4, .1), (math.cos(a) * .7, math.sin(a) * .7, .1)], .022, .008, n=4) for a in (.8, 2.9, 4.8)]
T['bath0'] = T['bath1'] = bath
def cap(k, n):
    """Where two rims meet: a knuckle of sinter with a few cubes on it."""
    z = -.1
    for r, h in ((.44, .34), (.40, .26), (.31, .22)): k.lathe(WHITE(), [(0, z), (r * .86, z), (r * 1.06, z + h * .4), (r, z + h * .8), (r * .7, z + h), (0, z + h)], (k.r.uniform(-.02, .02), k.r.uniform(-.02, .02), 0), 22, k=.05); z += h * .84
    cubes(k, 5, .2, z + .1, .16)
T['cap'] = cap
