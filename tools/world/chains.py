"""The Chain Walk: iron walkways that hang in great chains over the melt. Read by pieces.py after bells.py, whose materials it uses. No walls, only rails, so that one sees far out."""
def girder(k, L):
    k.stone(IR(), (L / 2, .06, -.02), (L, .34, .20), k=.006, cuts=2, bev=.08); k.stone(DK(), (L / 2, .06, .18), (L, .20, .05), k=.004, cuts=2, bev=.08); [k.boulder(IR(), (x, -.12, .08), (.05, .04, .05), k=.03, sub=2) for x in [.12 + i * .25 for i in range(int(L / .25))]]
def rail_post(k, x, h=1.02): k.stone(IR(), (x, .06, .1), (.12, .12, h), k=.005, cuts=2, bev=.12); k.stone(BR(), (x, .06, h + .08), (.19, .19, .09), k=.006, bev=.2); k.stone(IR(), (x, .06, .18), (.24, .24, .09), k=.005, bev=.15)
def great(k, x, y, z0, z1, s=1.): k.chain(IR(), (x, y, z0), (x, y, z1), L=.40 * s, r=.062 * s)
def w_chains(k, v, L):
    girder(k, L); n = 2 if L > 2 else 1; [rail_post(k, L * i / n + .02) for i in range(n)]
    for i in range(n):
        a, b = L * i / n + .06, L * (i + 1) / n; k.chain(RU(), (a, .06, .98), (b, .06, .98), sag=.13, L=.13, r=.021); k.chain(RU(), (a, .06, .58), (b, .06, .58), sag=.10, L=.13, r=.021)
    if v == 1 and L > 2: k.ring(BR(), (L / 2 + .02, .06, 1.30), .16, .045, (pi / 2, 0, 0)); great(k, L / 2 + .02, .06, 1.42, 3.7)
    if v == 2:  # a plate against the heat, with a slit of light under it
        w = min(L * .46, 1.12); x = L * .30 if L > 2 else L * .55; k.stone(IR(), (x, .02, .30), (w, .09, 1.12), k=.012, cuts=2, bev=.06); k.stone(RU(), (x, -.05, .84), (w + .06, .07, .11), k=.006, cuts=2, bev=.1); k.stone(FIRE(), (x, -.045, .33), (w * .8, .03, .06), k=0, cuts=1, bev=.1); [k.boulder(IR(), (x + d * w * .43, -.04, z), (.05, .04, .05), k=.03, sub=2) for d in (-1, 0, 1) for z in (.48, .70, 1.10, 1.32)]
WALL = w_chains
def low(k, v, L):
    k.stone(IR(), (L / 2, -.10, -.06), (L, .22, .18), k=.006, cuts=2, bev=.1); k.stone(DK(), (L / 2, -.10, -.42), (L, .10, .36), k=.006, cuts=2, bev=.03); k.stone(IR(), (L / 2, -.10, -.52), (L, .20, .11), k=.006, cuts=2, bev=.1); [k.beam(IR(), (x, -.17, -.42), (x + L / 4, -.17, -.10), .035, k=.003) for x in [L * i / 4 for i in range(4)]]
    if v: k.chain(IR(), (L * .5, -.24, -.1), (L * .5, -.24, -1.5), L=.22, r=.036)
def cap(k, n):
    k.stone(DK(), (0, 0, -.1), (.62, .62, .34), k=.02, bev=.12); k.stone(IR(), (0, 0, .22), (.40, .40, 1.30), k=.012, cuts=2, bev=.12); [k.stone(BR(), (0, 0, z), (.47, .47, .08), k=.006, cuts=2, bev=.1) for z in (.40, 1.30)]; k.ring(IR(), (0, 0, 1.70), .17, .05, (pi / 2, 0, pi / 4)); great(k, 0, 0, 1.82, 3.9)
T['cap'] = cap
def far_deck(k, n):
    """Another walk, far out in the smoke, hung in four chains."""
    w = 1.9 if n == 'o0' else 1.2; k.stone(IR(), (0, 0, .5), (w, w, .16), k=.01, cuts=2, bev=.05); k.stone(DK(), (0, 0, .3), (w * .9, w * .9, .2), k=.01, cuts=2, bev=.05); [k.chain(IR(), (x * w * .46, y * w * .46, .66), (x * w * .20, y * w * .20, 3.6), L=.24, r=.036) for x in (-1, 1) for y in (-1, 1)]
    if n == 'o0': k.lathe(BR(), [(.05, 1.75), (.28, 1.7), (.36, 1.5), (.42, 1.1), (.56, .82), (.68, .70), (.62, .70)], n=20, k=.01)
    else: k.lathe(IR(), [(.0, .68), (.36, .68), (.46, 1.0), (.42, 1.25), (.48, 1.3), (.40, 1.3), (.36, 1.1)], n=18, k=.01); k.boulder(FIRE(), (0, 0, 1.12), (.62, .62, .16), k=.02, sub=2)
T['o0'] = T['o1'] = far_deck
