"""The Bell Foundry: dark cut stone between iron uprights, riveted bands and pipes, tall windows with moonlight and mouths with fire. Read by pieces.py when the zone is bells."""
T.clear()
ST = lambda: mat('st', '2c2d33', '6f7078', scale=1.6, vary=.3, edge=.5, rough=.7); DK = lambda: mat('dk', '1f2025', '50525a', scale=1.8, vary=.28, edge=.4, rough=.65); IR = lambda: mat('ir', '23252b', '666b76', rough=.42, metal=.55, edge=.75, vary=.18, scale=3); BR = lambda: mat('br', '4a3316', 'b98d45', rough=.35, metal=.6, edge=.6, scale=4, vary=.2)
RU = lambda: mat('ru', '2c1c16', '80563a', rough=.6, metal=.4, edge=.6); FIRE = lambda: mat('fire', '2a0c04', 'ff7a18', glow=('ffb040', 5.5, 'e04808'), scale=3); MOON = lambda: mat('moon', '5a7ab0', 'dbe8ff', glow=('9cc0ff', 2.2)); PIT = lambda: mat('pit', '050508')
def rivets(k, x, z0, z1, n, y=-.19): [k.boulder(IR(), (x, y, z0 + (z1 - z0) * i / (n - 1)), (.06, .05, .06), k=.03, sub=2) for i in range(n)]
def upright(k, x): k.stone(IR(), (x, -.09, 0), (.26, .2, 2.02), k=.006, cuts=2, bev=.1); k.stone(IR(), (x, -.11, 0), (.36, .24, .3), k=.008, cuts=2, bev=.12); [rivets(k, x + d, .42, 1.92, 6) for d in (-.08, .08)]
def w_bells(k, v, L):
    courses(k, DK(), L, .42, .42, (.25, .25), (.5, .9), front=-.05, top=.0, jit=.014, rough=.03, bev=.14, gap=.018); courses(k, ST(), L, 1.88, .33, (.3, .34), (.36, .62), top=.0, jit=.02, rough=.03, bev=.14, gap=.02)
    k.stone(IR(), (L / 2, .1, 1.86), (L, .5, .16), k=.008, cuts=2, bev=.1); [k.boulder(IR(), (x, -.16, 1.9), (.06, .05, .06), k=.03, sub=2) for x in [.14 + i * .31 for i in range(int(L / .31))]]
    upright(k, .02)
    if L > 2: upright(k, L / 2 + .02)
    for z in ((.72, 1.42) if v == 0 else (.72,)): k.tube(BR() if z > 1 else RU(), [(0, -.13, z), (L, -.13, z)], .045, n=10); [k.ring(IR(), (x, -.13, z), .062, .018, (0, pi / 2, 0)) for x in (L * .3, L * .78)]
    if v == 1 and L > 2:  # a mouth with fire behind bars
        x = L * .27; k.stone(IR(), (x, -.09, .30), (.78, .16, 1.0), k=.01, bev=.1); k.stone(FIRE(), (x, -.16, .42), (.54, .06, .70), k=0, cuts=1, bev=.05); [k.beam(IR(), (x - .22 + i * .148, -.215, .42), (x - .22 + i * .148, -.215, 1.12), .04, k=.003) for i in range(4)]; k.stone(IR(), (x, -.17, 1.12), (.66, .12, .12), k=.01, bev=.1)
        k.chain(IR(), (L * .74, -.12, 1.7), (L * .76, -.12, .8), L=.16, r=.026)
    if v == 2 and L > 2:  # a tall window with the moon in it
        x = L * .77; k.stone(DK(), (x, -.06, .62), (.70, .16, 1.14), k=.015, bev=.1); [k.stone(MOON(), (x + d, -.135, .74), (.2, .05, .72 + .14 * (1 - abs(d) * 3)), k=0, cuts=1, bev=.1) for d in (-.13, .13)]; [k.beam(IR(), (x - .25, -.17, z), (x + .25, -.17, z), .03, k=.002) for z in (.96, 1.22)]; k.stone(ST(), (x, -.12, .55), (.80, .22, .1), k=.015, bev=.12)
WALL = w_bells
def low(k, v, L):
    k.stone(IR(), (L / 2, -.17, .02), (L, .34, .12), k=.006, cuts=2, bev=.1); [k.stone(ST(), (L * (i + .5) / 2, -.17, -.24), (L / 2 - .02, .34, .26), k=.02, bev=.12) for i in range(2)]
    k.stone(DK(), (L / 2, -.2, -1.1), (L, .3, .9), k=.02, bev=.03); [k.stone(DK(), (L * (i + .5) / 3, -.36, -.56 - .34 * j), (L / 3 - .03, .1, .31), k=.025, bev=.1) for i in range(3) for j in range(2)]
    if v: k.chain(IR(), (L * .5, -.44, -.1), (L * .52, -.44, -1.0), L=.18, r=.03)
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
    k.stone(DK(), (0, 0, 0), (.8, .8, .32), k=.03, bev=.14); [k.stone(ST(), (0, 0, .3 + i * .44), (.62, .62, .43), k=.022, bev=.12) for i in range(4)]; [k.stone(IR(), (0, 0, z), (.7, .7, .1), k=.006, cuts=2, bev=.1) for z in (.55, 1.4)]; k.stone(IR(), (0, 0, 2.04), (.84, .84, .16), k=.01, bev=.12)
T['cap'] = cap
def stack(k, n):
    """Out in the melt: a tower of iron plates that chains hold up."""
    h = 3.6 if n == 'o0' else 2.3; k.lathe(IR(), [(.75, -.8), (.7, 0), (.62, .3), (.66, .32), (.66, .42), (.58, .44), (.5, h * .7), (.55, h * .7 + .02), (.55, h * .7 + .12), (.46, h * .7 + .14), (.4, h), (.48, h + .02), (.48, h + .12), (.3, h + .12)], n=18, k=.012)
    [k.stone(FIRE(), (math.sin(a) * .57, -math.cos(a) * .57, .55), (.16, .06, .5), (0, 0, a), k=0, cuts=1, bev=.1) for a in (-.7, -.1, .5)]; [k.chain(IR(), (x, y, h + .1), (x * 3.2, y * 3.2, h + 1.5), 0, .22, .04) for x, y in ((.3, .3), (-.35, .2))]
T['o0'] = T['o1'] = stack
