# The village of Ashford: whole houses with light in the windows. Run by pieces.py. Fronts face the lower left, gables the lower right.
TIMBER = lambda: mat('timber', '2c1f16', '6b4e34', grain=True, edge=.5); LIME = lambda: mat('lime', '8a7a64', 'cfc0a2', scale=1.2, vary=.06, edge=.1); THATCH = lambda: mat('thatch', '4a3a20', 'b0905a', scale=11, vary=.12, edge=.3)
PLANK = lambda: mat('plank', '3a2a1c', '8a6a48', grain=True, edge=.6); SLATE = lambda: mat('slate', '2b2d33', '5b5f68', scale=2, vary=.25, edge=.6); PANE = lambda: mat('pane', 'ffb95e', rough=.4, glow=('ffae4a', 3.2)); FIRE = lambda: mat('fire', 'ff9a30', glow=('ffb04a', 4.5, 'e04a08'), scale=3)
OCHRE = lambda: mat('ochre', '7a5a1c', 'c8993a', scale=3, vary=.1); CREAM = lambda: mat('cream', '8d8068', 'cfc3a4', scale=3, vary=.1); LEAF = lambda: mat('leaf', '26331c', '64783a', scale=5, vary=.3, edge=.5); SOIL = lambda: mat('soil', '241a12', '4c3a28', scale=5)
T.clear() if not only else None

def window(k, x, y, z, w=.52, h=.6, side=False):
    P = (lambda a, b, c: (y - b, a, c)) if side else (lambda a, b, c: (a, y + b, c))  # side: on the gable wall, y is where the wall stands
    s = (lambda a, b, c: (b, a, c)) if side else (lambda a, b, c: (a, b, c)); f = -.05
    k.stone(PANE(), P(x, f, z), s(w, .05, h), k=0, cuts=1, bev=.05)
    for a in (x - w / 2, x, x + w / 2): k.beam(TIMBER(), P(a, -.10, z - .05), P(a, -.10, z + h + .05), .07 if a != x else .035)
    for c in (z, z + h / 2, z + h): k.beam(TIMBER(), P(x - w / 2 - .06, -.10, c), P(x + w / 2 + .06, -.10, c), .07 if c != z + h / 2 else .035)
def house(k, W, D, H=2.1, chimney=True, door=.0, wins=(-1.4, 1.4)):
    """W along the front, D deep, H to the eaves."""
    for x0, x1, y in ((-W / 2, W / 2, -D / 2),):
        n = int(W / .5)
        for i in range(n):
            for j in range(2): k.stone(STONE(), (-W / 2 + (i + .5) * W / n, y, j * .24), (W / n - .02, .3, .23), k=.035, bev=.25)
    n = int(D / .5)
    for i in range(n):
        for j in range(2): k.stone(STONE(), (W / 2, -D / 2 + (i + .5) * D / n, j * .24), (.3, D / n - .02, .23), k=.035, bev=.25)
    k.stone(LIME(), (0, 0, .45), (W - .06, D - .06, H - .45), k=.012, bev=.01, cuts=2)
    R = D / 2 * 1.02  # height of the gable
    bm = bmesh.new(); v = [bm.verts.new(p) for p in ((W / 2 - .04, -D / 2 + .04, H), (W / 2 - .04, D / 2 - .04, H), (W / 2 - .04, 0, H + R), (-W / 2 + .04, -D / 2 + .04, H), (-W / 2 + .04, D / 2 - .04, H), (-W / 2 + .04, 0, H + R))]
    for q in ((0, 1, 2), (3, 5, 4), (0, 2, 5, 3), (1, 4, 5, 2), (0, 3, 4, 1)): bm.faces.new([v[i] for i in q])
    me = bpy.data.meshes.new('g'); bm.to_mesh(me); bm.free(); k.add(me, LIME())
    F = TIMBER(); y = -D / 2 - .01; X = W / 2 + .01
    for x in [-W / 2 + .06, W / 2 - .02] + [-W / 2 + W * i / 4 for i in (1, 2, 3)]: k.beam(F, (x, y, .45), (x, y, H), .15, k=.02)
    for z in (.5, H * .62, H): k.beam(F, (-W / 2, y, z), (W / 2, y, z), .14, k=.015)
    k.beam(F, (-W / 2 + .1, y, .55), (-W / 4 - .05, y, H * .6), .11); k.beam(F, (W / 2 - .1, y, .55), (W / 4 + .05, y, H * .6), .11)
    for q in (-D / 2 + .02, 0, D / 2 - .05): k.beam(F, (X, q, .45), (X, q, H), .15, k=.02)
    for z in (.5, H): k.beam(F, (X, -D / 2, z), (X, D / 2, z), .14, k=.015)
    k.beam(F, (X, 0, H), (X, 0, H + R - .1), .13); k.beam(F, (X, -D * .27, H + .02), (X, 0, H + R * .55), .1); k.beam(F, (X, D * .27, H + .02), (X, 0, H + R * .55), .1)
    # the roof: thick straw in long bundles, ragged at the eaves
    L = math.hypot(D / 2, R); a = math.atan2(R, D / 2); m = int(W / .34)
    for side in (-1, 1):
        for i in range(m):
            x = -W / 2 - .28 + (i + .5) * (W + .56) / m; o = k.r.uniform(-.06, .06); s = L + .42 + o; c = (L - .42 - o) / 2 - .0
            for j in range(3):
                t = (j + .5) / 3; w_ = s / 3 + .12; d = s * t - (s - L); k.stone(THATCH(), (x, side * (D / 2 - math.cos(a) * d), H + math.sin(a) * d - .06), ((W + .56) / m + .03, w_, .30), (-side * a, 0, k.r.uniform(-.03, .03)), k=.05, bev=.3, f=4)
    k.tube(THATCH(), [(-W / 2 - .3, 0, H + R + .1), (0, 0, H + R + .16), (W / 2 + .3, 0, H + R + .1)], .2, .2, n=9, k=.05)
    for i in range(int(W / .5)): x = -W / 2 + .3 + i * .5; k.beam(F, (x, -.2, H + R - .02), (x + .1, .05, H + R + .34), .05)
    if door is not None:
        k.stone(PLANK(), (door, y - .04, .1), (.8, .08, 1.5), k=.01, bev=.06); [k.beam(F, (door + s * .45, y - .06, .0), (door + s * .45, y - .06, 1.68), .13) for s in (-1, 1)]; k.beam(F, (door - .52, y - .06, 1.66), (door + .52, y - .06, 1.66), .14); k.stone(STONE(), (door, y - .35, -.02), (1.0, .5, .14), k=.03); [k.beam(IRON(), (door - .34, y - .09, z), (door + .2, y - .09, z), .05, .02) for z in (.45, 1.25)]; k.boulder(IRON(), (door + .27, y - .11, .8), (.07, .07, .07), k=0)
    for x in wins: window(k, x, y, .85)
    window(k, 0.0, W / 2 + .06, .85, side=True) if D > 3 else None
    if chimney:
        for i in range(8): [k.stone(STONE(), (-W * .28 + sx * .17, .35 + sy * .17, H + R * .35 + i * .22), (.33, .33, .21), (0, 0, k.r.uniform(-.05, .05)), k=.03, bev=.22) for sx in (-1, 1) for sy in (-1, 1)]
@piece('house0')
def house0(k, n): house(k, 5.2, 3.6, 2.15, True, .1, (-1.55, 1.6))
@piece('house1')
def house1(k, n): house(k, 4.2, 3.2, 1.95, True, -1.0, (1.0,)); [k.stone(PLANK(), (1.75, -1.9 - .22 * (i % 2), .16 * i), (.7, .2, .15), k=.02) for i in range(5)]
@piece('smithy')
def smithy(k, n):
    """Open to the lower left: a stone hearth under a slate roof."""
    W, D, H = 4.6, 3.6, 2.3; F = TIMBER()
    for i in range(9):
        for j in range(9): k.stone(STONE(), (-W / 2 + (i + .5) * W / 9, D / 2, j * .25), (W / 9 - .02, .34, .24), k=.035, bev=.25)
    for i in range(7):
        for j in range(5): k.stone(STONE(), (-W / 2, -D / 2 + (i + .5) * D / 7, j * .25), (.34, D / 7 - .02, .24), k=.035, bev=.25)
    # the hearth, with its hood going up through the roof
    for x in (-1.25, .15): [k.stone(STONE(), (x, .95, j * .27), (.42, 1.1, .26), k=.04, bev=.22) for j in range(6)]
    [k.stone(STONE(), (-.55 + x, .95, 1.6 + j * .26), (.62 - j * .045, 1.15 - j * .07, .25), k=.035, bev=.2) for j in range(7) for x in (-.32 + j * .025, .32 - j * .025)]; [k.stone(STONE(), (-.55 + x, 1.05, 3.4 + j * .24), (.4, .75, .23), k=.03, bev=.2) for j in range(5) for x in (-.2, .2)]
    k.stone(STONE(), (-.55, .85, 0), (1.05, 1.2, .62), k=.03); k.stone(FIRE(), (-.55, 1.1, .6), (.95, .3, .95), k=.1, f=4); [k.boulder(COAL(), (-.55 + k.r.uniform(-.4, .4), .55 + k.r.uniform(-.2, .25), .58), (.3, .3, .24)) for _ in range(9)]
    HF = 3.25
    for x, y, z in ((-W / 2 + .1, -D / 2 + .5, HF - .15), (W / 2 - .1, -D / 2 + .5, HF - .15), (W / 2 - .1, D / 2 - .2, H)): k.beam(F, (x, y, -.05), (x, y, z), .22, k=.03); k.stone(STONE(), (x, y, -.02), (.42, .42, .2), k=.03)
    k.beam(F, (-W / 2 - .2, -D / 2 + .5, HF - .1), (W / 2 + .2, -D / 2 + .5, HF - .1), .22, k=.02); k.beam(F, (W / 2 - .1, -D / 2 + .3, HF - .05), (W / 2 - .1, D / 2, H + .0), .2, k=.02)
    for x, s in ((-W / 2 + .1, 1), (W / 2 - .1, -1)): k.beam(F, (x, -D / 2 + .5, HF - .8), (x + s * .6, -D / 2 + .5, HF - .15), .11)
    # one roof falling towards the front, laid in slates
    rows = 8
    for j in range(rows):
        t = j / (rows - 1); y = -D / 2 + .25 + t * (D + .1); z = HF + .1 - t * (HF - H + .02)
        for i in range(11):
            x = -W / 2 - .3 + (i + .5) * (W + .6) / 11 + (.12 if j % 2 else -.06)
            if abs(x + .55) < .62 and .55 < t < .95: continue
            k.stone(SLATE(), (x, y, z), ((W + .6) / 11 - .015, .66, .07), (-.27, k.r.uniform(-.03, .03), k.r.uniform(-.03, .03)), k=.012, bev=.1, cuts=1)
    for i in range(4): k.chain(IRON(), (.55 + i * .35, -D / 2 + .52, HF - .2), (.55 + i * .35, -D / 2 + .52, HF - .55 - .1 * (i % 2)), L=.1, r=.014)
    [k.beam(PLANK(), (1.3 + .16 * i, 1.35, 0), (1.32 + .16 * i, 1.55, 1.3 + .2 * (i % 3)), .06) for i in range(4)]; k.model(K('barrel_small'), h=.75, loc=(1.75, .5, 0), tint=('4a3826', '8a6a48'), sat=.3)
@piece('anvil')
def anvil(k, n):
    k.model(LOW + 'stump.glb', h=.55, tint=('3a2a1c', '7a5c40'), sat=.3); M = mat('anv', '2a2b31', '8a8f9a', rough=.35, metal=.8, edge=.9)
    k.stone(M, (0, 0, .52), (.34, .26, .12), k=.004); k.stone(M, (0, 0, .62), (.2, .18, .12), k=.004); k.stone(M, (.02, 0, .72), (.66, .26, .17), k=.004, bev=.14); k.tube(M, [(-.3, 0, .82), (-.46, 0, .84), (-.62, 0, .86)], .1, .02, n=9); k.stone(FIRE(), (.12, 0, .885), (.3, .06, .035), (0, 0, .3), k=0, cuts=1); k.beam(PLANK(), (.1, -.2, .92), (.42, -.02, .93), .045); k.stone(IRON(), (.1, -.2, .88), (.1, .2, .1), k=.004)
@piece('stall')
def stall(k, n):
    W, D = 3.4, 1.9; F = TIMBER()
    for x in (-W / 2, W / 2):
        k.beam(F, (x, -D / 2 + .35, 0), (x, -D / 2 + .35, 2.42), .13, k=.02); k.beam(F, (x, D / 2, 0), (x, D / 2, 1.95), .13, k=.02); k.beam(F, (x, -D / 2 + .15, 2.42), (x, D / 2 + .1, 1.95), .1)
    n_ = 10
    for i in range(n_):
        x = -W / 2 - .2 + (i + .5) * (W + .4) / n_; m = OCHRE() if i % 2 else CREAM()
        for j in range(5): t = (j + .5) / 5; k.stone(m, (x, -D / 2 + .1 + t * (D + .15), 2.52 - t * .52 - .14 * math.sin(t * pi)), ((W + .4) / n_ + .01, (D + .3) / 5 + .06, .035), (-.26 + .3 * (t - .5), 0, 0), k=.02, bev=.1, cuts=1)
        k.stone(m, (x, -D / 2 + .07, 2.24), ((W + .4) / n_ - .01, .035, .3), k=.015, bev=.1, cuts=1)
    k.stone(PLANK(), (0, -1.0, .82), (W - .1, .8, .09), k=.01, bev=.1); [k.stone(PLANK(), (-W / 2 + .3 + i * .56, -1.32, 0), (.53, .06, .82), k=.01, bev=.1) for i in range(6)]
    k.model(K('box_small'), h=.42, loc=(-1.2, -1.0, .9), tint=('4a3826', '8a6a48'), sat=.3, rot=.2); [k.boulder(mat('app', '7a1c12', 'c04a26', scale=5), (-1.2 + k.r.uniform(-.13, .13), -1.0 + k.r.uniform(-.13, .13), 1.28), (.13, .13, .13), k=0) for _ in range(7)]
    [k.lathe(mat('clay' + str(i), c, c, rough=.6), [(0, .9), (.09, .9), (.14, 1.02), (.12, 1.16), (.06, 1.24), (.08, 1.3), (0, 1.3)], (-.45 + i * .3, -1.0, 0), 12) for i, c in enumerate(('7a4a30', '4a5a5a', '8a6a3a'))]; [k.boulder(mat('bread', '7a4f24', 'b98448', scale=5), (.55 + i * .22, -1.05 + .1 * (i % 2), .88), (.2, .28, .15), k=.05) for i in range(4)]
    [k.boulder(mat('sack', '5c4c36', 'a08a64', scale=4), (x, -1.65, -.06), (.55, .5, .72), k=.1) for x in (1.35, 1.8)]; k.model(LOW + 'pumpkin.glb', w=.5, loc=(-1.6, -1.7, 0), tint=('8a4a16', 'd07a28'), sat=.8); k.model(K('crates_stacked'), h=1.1, loc=(-1.1, .75, 0), tint=('4a3826', '8a6a48'), sat=.3)
    k.chain(IRON(), (W / 2 - .15, -D / 2 + .1, 2.3), (W / 2 - .15, -D / 2 + .1, 1.66), 0, .07, .01); k.lathe(PANE(), [(0, 1.32), (.09, 1.33), (.1, 1.52), (0, 1.54)], (W / 2 - .15, -D / 2 + .1, 0), 8); k.lathe(IRON(), [(.14, 1.53), (.1, 1.58), (.02, 1.66), (0, 1.66)], (W / 2 - .15, -D / 2 + .1, 0), 8)
T['well'] = lambda k, n: well(k)
@piece('gate')
def gate(k, n):
    """Stands in the opening of the back wall, 1.7 m wide."""
    F = TIMBER()
    for x in (-1.05, 1.05): [k.stone(STONE(), (x, 0, j * .3), (.62 - .015 * j, .62 - .015 * j, .29), (0, 0, k.r.uniform(-.04, .04)), k=.035, bev=.22) for j in range(5)]; k.beam(F, (x, 0, 1.4), (x, 0, 2.9), .24, k=.03); k.beam(F, (x, -.02, 2.2), (x * .5, -.02, 2.8), .12)
    k.beam(F, (-1.5, 0, 2.85), (1.5, 0, 2.85), .26, k=.03); k.stone(PLANK(), (0, -.06, 2.25), (1.05, .07, .38), k=.01, bev=.1); [k.chain(IRON(), (x, -.06, 2.75), (x, -.06, 2.6), 0, .06, .01) for x in (-.4, .4)]
    for x in (-1.05, 1.05): k.lathe(PANE(), [(0, 1.62), (.09, 1.63), (.1, 1.84), (0, 1.86)], (x, -.32, 0), 8); k.lathe(IRON(), [(.14, 1.85), (.1, 1.9), (.02, 2.0), (0, 2.0)], (x, -.32, 0), 8); k.beam(IRON(), (x, -.05, 2.05), (x, -.34, 2.03), .04)
@piece('loom')
def loom(k, n):
    F = TIMBER(); [k.beam(F, (x, y, 0), (x, y * .7, 1.6), .1) for x in (-.65, .65) for y in (-.3, .3)]; [k.beam(F, (-.72, y, z), (.72, y, z), .1) for y, z in ((-.2, 1.55), (.2, 1.55), (-.28, .55))]
    [k.beam(CREAM(), (-.55 + i * .1, -.24, .6), (-.55 + i * .1, -.2, 1.5), .02, k=0) for i in range(12)]; k.stone(mat('weave', '6a2c1c', 'a85a34', scale=9), (0, -.27, .55), (1.15, .03, .5), k=.004, bev=.05, cuts=1); k.boulder(mat('sack', '5c4c36', 'a08a64', scale=4), (.95, .1, -.05), (.4, .4, .4), k=.1)
@piece('herbs')
def herbs(k, n):
    for x, y, w, d in ((0, .4, 2.3, .6), (0, -.4, 2.3, .6)):
        [k.beam(PLANK(), (x - w / 2, y + s * d / 2, .1), (x + w / 2, y + s * d / 2, .1), .06, .2) for s in (-1, 1)]; [k.beam(PLANK(), (x + s * w / 2, y - d / 2, .1), (x + s * w / 2, y + d / 2, .1), .06, .2) for s in (-1, 1)]; k.stone(SOIL(), (x, y, 0), (w, d, .14), k=.03)
        for i in range(8):
            for j in range(4): a = k.r.uniform(0, 6); q = x - w / 2 + .16 + i * (w - .3) / 7; k.tube(LEAF(), [(q, y, .12), (q + math.cos(a) * .07, y + math.sin(a) * .07, .26), (q + math.cos(a) * .17, y + math.sin(a) * .17, k.r.uniform(.22, .42))], .03, .008, n=4)
@piece('casks')
def casks(k, n):
    k.model(K('barrel_large'), h=1.05, loc=(-.4, .1, 0), tint=('4a3826', '8a6a48'), sat=.35); k.model(K('barrel_small'), h=.75, loc=(.35, -.25, 0), tint=('4a3826', '8a6a48'), sat=.35, rot=.5); [k.ring(IRON(), (.95 + .05 * i, .15 - .06 * i, .05 + .04 * i), .3 - .03 * i, .022) for i in range(3)]; [k.beam(PLANK(), (.1 + .13 * i, .5, .02), (.05 + .13 * i, .62, 1.0 + .1 * (i % 2)), .1, .03) for i in range(5)]
@piece('wood')
def wood(k, n):
    [k.tube(PLANK(), [(-.6 + k.r.uniform(-.05, .05), -.35 + .24 * i + .12 * (j % 2), .12 + j * .2), (.6, -.35 + .24 * i + .12 * (j % 2), .12 + j * .2)], .115, .115, n=8, k=.02) for j in range(4) for i in range(4 - j // 2)]
@piece('oak')
def oak(k, n):
    k.tree(TIMBER(), 5.2, .24, (.1, 0), depth=3); [k.boulder(LEAF(), (math.cos(a) * r, math.sin(a) * r, z), (1.3, 1.3, .95), k=.5, f=2.6) for a, r, z in ((0, .75, 2.5), (1.2, .85, 2.7), (2.4, .7, 2.9), (3.5, .85, 2.5), (4.7, .8, 2.75), (.6, .2, 3.4), (3, .3, 3.3))]
@piece('bench')
def bench(k, n): k.stone(PLANK(), (0, 0, .42), (1.4, .36, .09), k=.012, bev=.1); [k.stone(STONE(), (x, 0, 0), (.24, .32, .42), k=.03) for x in (-.5, .5)]
@piece('cobbles')
def cobbles(k, n):
    [k.boulder(STONE(), (k.r.gauss(0, .42), k.r.gauss(0, .42), -.12), (k.r.uniform(.2, .34), k.r.uniform(.2, .34), .2), k=.05) for _ in range(34)]
