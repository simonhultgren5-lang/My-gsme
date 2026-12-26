"""The four of the Bell Foundry, measured in their pictures (docs/from_chatgpt/act3). Read by salt.py: same camera, same file names.
What glows in the picture glows in the dark: ember(...) gives the hot colours their own light."""
P3 = lambda x, y, s: front(x, y, side(s)); MX = lambda px, m: FIG['f'] + (px - FIG['f']) * m
def ember(mat, k=2.6):
    nt = mat.node_tree; new, link = nt.nodes.new, nt.links.new; b = nt.nodes['Principled BSDF']; src = b.inputs['Base Color'].links[0].from_socket
    s = new('ShaderNodeSeparateColor'); link(src, s.inputs[0]); a = new('ShaderNodeMath'); a.operation = 'MULTIPLY_ADD'; link(s.outputs[2], a.inputs[0]); a.inputs[1].default_value = -2.2; link(s.outputs[0], a.inputs[2])
    c = new('ShaderNodeMath'); c.operation = 'MULTIPLY_ADD'; link(a.outputs[0], c.inputs[0]); c.inputs[1].default_value = k * 1.6; c.inputs[2].default_value = -.28 * k; c.use_clamp = False; m = new('ShaderNodeMath'); m.operation = 'MAXIMUM'; link(c.outputs[0], m.inputs[0]); m.inputs[1].default_value = 0
    link(src, b.inputs['Emission Color']); link(m.outputs[0], b.inputs['Emission Strength']); return mat
def limb(key, a, b, c, r, mat, out_, **k):
    """Two bones: a to b to c, with the joint kept."""
    pts = lambda a, b, c: [a, a.lerp(b, .5), a.lerp(b, .88), b, b.lerp(c, .14), b.lerp(c, .6), c]; tube(key, pts(a, b, c), r, mat, 11, **k); L1, L2 = (b - a).length, (c - b).length
    def to(a2, c2, o=out_): bend(key, pts(a2, knee(a2, c2, L1, L2, Vector(o)), c2))
    return to
def ball(key, p, r, mat, sq=(1, 1, 1), **k):
    V, F = [], []; n1, n2 = 9, 14
    for i in range(n1 + 1):
        for j in range(n2): a, b = pi * i / n1, tau * j / n2; V.append(p + Vector((r * sin(a) * cos(b) * sq[0], r * sin(a) * sin(b) * sq[1], r * cos(a) * sq[2])))
    for i in range(n1):
        for j in range(n2): F.append((i * n2 + j, (i + 1) * n2 + j, (i + 1) * n2 + (j + 1) % n2, i * n2 + (j + 1) % n2))
    return make(key, V, F, mat, **k)
def put(keys, M):
    for k in keys: PARTS[k].matrix_world = M
hop = lambda t: sin(pi * min(1, t * 1.4 + .3))

if name == 'slag_hound':
    rock = ember(paint(.62, .45, 1, 2.3), 5)
    along('body', [(585, 392, 530, 62), (620, 366, 552, 80), (665, 350, 578, 92), (715, 340, 582, 94), (780, 362, 568, 84), (845, 392, 545, 68), (905, 396, 540, 74), (955, 402, 556, 80), (1000, 428, 545, 60), (1018, 456, 512, 30)], rock, seg=26, power=2.3, sub=4, only='S')
    along('head', [(640, 398, 548, 54), (590, 392, 545, 60), (548, 400, 530, 62), (510, 422, 508, 52), (470, 442, 500, 36), (432, 468, 508, 25), (404, 486, 504, 17), (398, 490, 500, 9)], rock, seg=22, power=2.4, only=None)
    along('jaw', [(545, 500, 556, 36), (505, 520, 568, 30), (470, 536, 574, 23), (444, 544, 566, 15), (438, 549, 560, 8)], rock, seg=16, only='S')
    ball('gorge', P3(225, 520, 505), .036, rock, (.8, 1.2, .9), only='F')
    for s, m in (('R', 1), ('L', -1)):
        tube('ear' + s, [P3(MX(178, m), 432, 540), P3(MX(164, m), 398, 548), P3(MX(152, m), 366, 558)], [.030, .020, .002], rock, 7, only='F')
        for n, pts, rad, view in (('F', [(128, 470, 700), (122, 545, 722), (122, 596, 738), (132, 660, 716), (136, 694, 706), (134, 724, 700)], [.070, .066, .046, .032, .026, .034], None), ('B', [(142, 470, 950), (138, 545, 948), (140, 592, 958), (142, 630, 1024), (142, 690, 1036), (142, 726, 1034)], [.072, .066, .042, .026, .023, .031], 'S')):
            tube(f'leg{n}{s}', [P3(MX(x, m), y, q) for x, y, q in pts], rad, rock, 11, only=view); q = pts[-1]
            tube(f'paw{n}{s}', [P3(MX(q[0], m), 730, q[2] + 8), P3(MX(q[0], m), 740, q[2] - 26), P3(MX(q[0], m), 750, q[2] - 54), P3(MX(q[0], m), 756, q[2] - 72)], [.034, .036, .026, .006], rock, 9, only='F' if n == 'F' else 'S')
    TAIL = [P3(225, 440, 1000), P3(225, 500, 1040), P3(225, 570, 1072), P3(225, 612, 1115), P3(225, 626, 1160)]; tube('tail', curve(TAIL, 3), [.040, .040, .038, .037, .036, .034, .032, .030, .028, .024, .018, .010, .002], rock, 8, only='S')
    for i, (x, y, h_) in enumerate(((600, 372, 30), (645, 352, 40), (712, 340, 34), (765, 358, 24), (830, 388, 16))): tube(f'spike{i}', [P3(225, y + 18, x - 8), P3(225, y - 2, x + 4), P3(225, y - h_ * .8, x + 16)], [.034, .022, .002], rock, 5, only='S', flat=True)
    LEGS = [n + s for n in 'FB' for s in 'RL']; LR = {k: [v.co.copy() for v in PARTS['leg' + k].data.vertices] for k in LEGS}; HIP = {k: P3(MX(128 if k[0] == 'F' else 142, 1 if k[1] == 'R' else -1), 470, 700 if k[0] == 'F' else 950) for k in LEGS}; FT = {k: P3(MX(134 if k[0] == 'F' else 142, 1 if k[1] == 'R' else -1), 740, 700 if k[0] == 'F' else 1034) for k in LEGS}
    TOP = ['body'] + [f'spike{i}' for i in range(5)]; FACE = ['head', 'gorge', 'earR', 'earL']; ACTS = {'idle': 6, 'run': 12, 'attack': 10, 'hit': 3, 'death': 8}
    def move(act, t):
        w = sin(tau * t); M = Matrix(); H = Matrix(); jaw = .10 + .04 * w; foot = {k: Vector() for k in LEGS}; fall = 0; wag = .12 * w; low = (0, .02, .22)
        if act == 'idle': M = Matrix.Translation((0, 0, .006 * w)); H = rx(.05 * w)
        if act == 'run':  # a gallop: the hind pair together, then the front pair
            for k, p in (('BR', 0), ('BL', .1), ('FR', .5), ('FL', .6)): foot[k] = step(t + p, .40, .13)
            M = Matrix.Translation((0, 0, .035 * abs(sin(tau * t + .6)))) @ about(low, rx(.13 * sin(tau * t + .4))); H = rx(-.12 * sin(tau * t + .4)); wag = .2 * sin(tau * t); jaw = .22
        if act == 'attack':  # crouches, leaps and bites
            c = key(t, (0, 0), (.38, 1), (.58, -1), (.78, -.6), (1, 0)); M = Matrix.Translation((0, .07 * max(0, c) - .16 * max(0, -c), -.055 * max(0, c) + .05 * max(0, -c))) @ about(low, rx(-.10 * max(0, c) - .16 * max(0, -c))); H = rx(-.20 * max(0, c) + .30 * max(0, -c)); jaw = key(t, (0, .1), (.45, .55), (.6, .02), (1, .1))
            for k in ('FR', 'FL'): foot[k] = Vector((0, -.18 * max(0, -c), .10 * max(0, -c)))
        if act == 'hit': q = hop(t); M = Matrix.Translation((0, .05 * q, -.02 * q)) @ rz(.10 * q); H = rz(.35 * q) @ rx(-.2 * q); jaw = .3
        if act == 'death': fall = key(t, (0, 0), (.2, .1), (.72, 1), (1, 1)); M = Matrix.Translation((.10 * fall, 0, -.05 * fall)) @ about((0, 0, .15), ry(1.40 * fall)); H = rx(.35 * fall); jaw = .4
        put(TOP, M); HM = M @ about(P3(225, 470, 620), H); put(FACE, HM); PARTS['jaw'].matrix_world = HM @ about(P3(225, 520, 545), rx(jaw)); root = M @ about(P3(225, 440, 1000), rz(wag) @ rx(-.25 * (act == 'run'))); PARTS['tail'].matrix_world = root
        for k in LEGS:
            if fall: R_ = M @ about(HIP[k], rx((.55 if k[0] == 'F' else -.45) * fall)); PARTS['leg' + k].matrix_world = PARTS['paw' + k].matrix_world = R_; continue
            o = PARTS['leg' + k]; o.matrix_world = Matrix(); d = M @ HIP[k] - HIP[k]
            for v, p in zip(o.data.vertices, LR[k]): q = max(0, min(1, (p.z - FT[k].z) / (HIP[k].z - FT[k].z))); v.co = p + foot[k].lerp(d, q) + Vector((0, (.05 if k[0] == 'F' else -.06) * sin(pi * q) * foot[k].z / .13, 0))
            o.data.update(); PARTS['paw' + k].matrix_world = Matrix.Translation(foot[k]) @ about(FT[k], rx(1.1 * min(1, foot[k].z / .13)))

if name == 'bell_ringer':
    skin = paint(.6, .35, .7, 1.75); cloth = paint(.95, .1, 1, 2.1); bron = paint(.32, .7, .5, 1.6); iron = paint(.35, .7, .4, 2.0)
    loft('body', [(228, 240, 332, 722, 796), (258, 186, 394, 690, 822), (300, 196, 398, 680, 826), (355, 204, 384, 690, 822), (415, 206, 368, 702, 816), (462, 204, 364, 706, 814), (505, 194, 374, 692, 820)], cloth, power=2.3)
    loft('skirt', [(485, 202, 368, 694, 816), (560, 192, 384, 680, 826), (650, 182, 394, 672, 832), (740, 174, 402, 664, 836), (815, 172, 408, 658, 832), (846, 186, 392, 672, 820)], cloth, power=2.3)
    for i, a in enumerate((.2, 1.1, 1.9, 2.8, 3.7, 4.5, 5.4)):  # torn ends
        x, q = 290 + 104 * cos(a), 746 + 74 * sin(a); tube(f'rag{i}', [P3(x, 800, q), P3(x, 850, q), P3(x + 4, 884 - 14 * (i % 3), q)], [.034, .022, .002], cloth, 6)
    BC = 812; loft('bell', [(y, 285 - r_, 285 + r_, BC - r_, BC + r_) for y, r_ in ((66, 20), (74, 38), (92, 47), (118, 50), (150, 55), (172, 65), (190, 80), (204, 84), (216, 83), (219, 74))], bron, power=2, sub=3, seg=30)
    tube('loop', curve([P3(268, 76, BC), P3(262, 58, BC), P3(272, 44, BC), P3(285, 40, BC), P3(298, 44, BC), P3(308, 58, BC), P3(302, 76, BC)], 3), [.009] * 19, bron, 7, only='F')
    tube('neck', [P3(285, 262, 760), P3(285, 225, 780), P3(285, 180, 806)], [.044, .034, .032], skin, 10, only='F')
    ARM = {s: limb('arm' + s, P3(MX(188, m), 292, 742), P3(MX(150, m), 438, 700), P3(MX(140, m), 585, 728), [.040, .034, .028, .031, .028, .022, .019], skin, (-.8 * m, .9, 0), only='F' if s == 'R' else None) for s, m in (('R', 1), ('L', -1))}
    HAND = {'R': P3(140, 600, 728), 'L': P3(MX(140, -1), 600, 728)}; [ball('hand' + s, HAND[s] + Vector((0, 0, -.018)), .030, skin, (.8, .9, 1.25), only='F') for s in 'RL']
    A, B = P3(172, 548, 662), P3(88, 806, 886); tube('rod', [A, A.lerp(B, .35), A.lerp(B, .8), A.lerp(B, .92)], [.013, .012, .015, .022], iron, 8, only='F'); ball('knob', B, .042, iron, only='F'); tube('eye', curve([A + Vector((.02 * cos(q), 0, .02 * sin(q) + .014)) for q in (0, 1.57, 3.14, 4.71, 6.28)], 2), [.007] * 9, iron, 6, only='F')
    LEG = {s: limb('leg' + s, P3(MX(226, m), 600, 746), P3(MX(220, m), 738, 758), P3(MX(220, m), 930, 716), [.048, .042, .036, .040, .033, .028, .022], skin, (0, -1, 0), only='F') for s, m in (('R', 1), ('L', -1))}
    HP = {s: P3(MX(226, m), 600, 746) for s, m in (('R', 1), ('L', -1))}; AN = {s: P3(MX(220, m), 930, 716) for s, m in (('R', 1), ('L', -1))}; SH = {s: P3(MX(188, m), 292, 742) for s, m in (('R', 1), ('L', -1))}
    for s, m in (('R', 1), ('L', -1)): tube('foot' + s, [P3(MX(222, m), 936, 706), P3(MX(214, m), 958, 722), P3(MX(204, m), 974, 758), P3(MX(196, m), 982, 796)], [.022, .030, .030, .012], skin, 9, only='F')
    ACTS = {'idle': 6, 'run': 12, 'attack': 10, 'hit': 3, 'death': 8}; W0 = (0, 0, .50); STICK = ['rod', 'knob', 'eye']
    # held forwards: the picture's own hold, as an offset turned in the hand
    def move(act, t):
        w = sin(tau * t); M = Matrix(); foot = {s: Vector() for s in 'RL'}; hand = {s: Vector() for s in 'RL'}; nod = .10 + .03 * w; turn = 0; fall = 0; lean = 0
        if act == 'idle': M = Matrix.Translation((0, 0, .006 * w)); hand['L'].z = .008 * w; turn = .04 * w
        if act == 'run':  # an old man's hurried walk, the bell swinging
            foot['R'] = step(t, .34, .09); foot['L'] = step(t + .5, .34, .09); M = Matrix.Translation((.012 * w, 0, .018 * abs(sin(tau * t)) - .012)) @ about(W0, rx(.10) @ ry(.04 * w)); hand['L'] = Vector((0, .10 * w, .02)); hand['R'] = Vector((0, -.06 * w, .02)); nod = .16 + .08 * sin(tau * 2 * t)
        if act == 'attack':  # lifts the clapper and rings his own head
            up = key(t, (0, 0), (.42, 1), (.56, .82), (.70, .95), (1, 0)); hit_ = key(t, (0, 0), (.44, 0), (.56, 1), (.68, 0), (1, 0)); M = about(W0, rz(-.22 * up) @ rx(-.06 * up)); hand['R'] = Vector((-.02, -.20, .50)) * up + Vector((.09, .05, .0)) * hit_; turn = -2.35 * up - .50 * hit_; hand['L'] = Vector((-.03, -.05, .05)) * up; nod = .05 + .20 * hit_
        if act == 'hit': q = hop(t); M = Matrix.Translation((0, .04 * q, -.02 * q)) @ about(W0, rx(-.16 * q)); nod = -.12 * q; hand['L'] = Vector((-.02, -.05, .08)) * q
        if act == 'death': fall = key(t, (0, 0), (.25, .15), (.75, 1), (1, 1)); M = Matrix.Translation((0, .10 * fall, -.50 * fall)) @ about(W0, rx(-1.32 * fall)); nod = .3 * fall; turn = -.5 * fall
        put(['body', 'neck'], M); BM = M @ about(P3(285, 205, 800), rx(nod)); put(['bell', 'loop'], BM); sk = M if not fall else M
        put(['skirt'] + [f'rag{i}' for i in range(7)], sk @ (about(P3(285, 500, 750), rx(-.06 if act == 'run' else 0) @ ry(.03 * w if act == 'run' else 0))))
        for s, m in (('R', 1), ('L', -1)):
            h2 = (M @ HAND[s] if act in ('attack', 'hit', 'run') else HAND[s]) + hand[s]; sh = M @ SH[s]
            if fall: h2 = (M @ HAND[s]).lerp(sh + Vector((-.24 * m, .02, -.02)), fall); h2.z = max(.04, h2.z)
            ARM[s](sh, h2); PARTS['hand' + s].matrix_world = Matrix.Translation(h2 - HAND[s]) @ about(HAND[s], rx(turn if s == 'R' else 0))
            hp = M @ HP[s]; an = AN[s] + foot[s]
            if fall: an = AN[s].lerp(Vector((AN[s].x * 1.3, -.34 - .06 * m, .05)), fall)
            LEG[s](hp, an); PARTS['foot' + s].matrix_world = Matrix.Translation(an - AN[s]) @ about(AN[s], rx(.7 * min(1, foot[s].z / .09) - 1.2 * fall))
            if s == 'R': put(STICK, Matrix.Translation(h2 - HAND['R']) @ about(HAND['R'], rx(turn)))

if name == 'ash_choir':
    rag = paint(.95, .1, 1, 1.5); mask = paint(.45, .5, .3, 1.15)
    loft('hood', [(163, 262, 334, 716, 816), (180, 220, 374, 680, 860), (215, 190, 404, 668, 892), (280, 176, 418, 676, 908), (345, 174, 420, 680, 916), (415, 180, 414, 672, 900), (455, 176, 420, 660, 888), (500, 174, 422, 660, 890)], rag, power=2.1, seg=30)
    SK = [(488, 176, 420, 662, 886), (530, 164, 432, 654, 900), (600, 146, 450, 648, 930), (670, 140, 454, 646, 948), (725, 152, 440, 660, 925), (770, 184, 408, 690, 890)]; loft('robe', SK, rag, power=2.1, seg=32, sub=4)
    for i in range(11): a = tau * i / 11 + .2; x, q = 297 + 122 * cos(a), 795 + 118 * sin(a); L = (90, 60, 120, 75)[i % 4]; tube(f'rag{i}', [P3(x, 690, q), P3(297 + (x - 297) * .95, 750, q), P3(297 + (x - 297) * .8, 760 + L, 795 + (q - 795) * .86)], [.046, .032, .002], rag, 6)
    loft('maskC', [(214, 270, 326, 612, 672), (232, 240, 354, 594, 680), (270, 224, 370, 584, 684), (330, 222, 372, 576, 686), (385, 238, 356, 574, 682), (420, 260, 334, 588, 676), (445, 284, 312, 612, 662)], mask, power=2, only='F', sub=3)
    for s, m in (('R', 1), ('L', -1)):
        rows = [(224, 144, 176, 640, 676), (240, 122, 200, 622, 690), (280, 106, 214, 606, 698), (330, 102, 218, 598, 700), (385, 114, 214, 600, 698), (425, 136, 202, 616, 690), (449, 158, 182, 640, 672)]
        loft('mask' + s, [(y, *(sorted((MX(a, m), MX(b, m)))), q0 + 24, q1 + 40) for y, a, b, q0, q1 in rows], mask, power=2, sub=3)
    for i, (x, y, q) in enumerate(((217, 535, 652), (362, 574, 650), (347, 486, 652))): tube(f'ring{i}', curve([P3(x + 25 * cos(a), y + 27 * sin(a), q) for a in (0, 1.05, 2.1, 3.14, 4.19, 5.24, 6.28)], 2), [.006] * 13, ember(paint(.3, .8, .1, 1.5), 0), 6, only='F')
    FIG['up'] = .10; RR = {k: [v.co.copy() for v in PARTS[k].data.vertices] for k in ['robe'] + [f'rag{i}' for i in range(11)]}; ACTS = {'idle': 8, 'run': 12, 'attack': 10, 'hit': 3, 'death': 8}; TOPZ = P3(0, 490, 0).z
    def move(act, t):
        w = sin(tau * t); lift = .05 + .025 * w; tilt = 0; drag = .02 * w; swell = 0; op = 0; fall = 0; roll = .03 * cos(tau * t); H = Matrix()
        if act == 'run': lift = .06 + .02 * w; tilt = .24; drag = .17 + .03 * w; roll = .07 * w
        if act == 'attack':  # the masks part, the choir draws breath, and sings
            b = key(t, (0, 0), (.45, 1), (.58, -1), (.8, -.7), (1, 0)); lift = .05 + .10 * max(0, b); tilt = -.16 * max(0, b) + .30 * max(0, -b); swell = .10 * max(0, b); op = key(t, (0, 0), (.45, .5), (.58, 1), (.85, .8), (1, 0)); drag = -.05 * b
        if act == 'hit': q = hop(t); tilt = -.28 * q; roll = .16 * q; drag = -.06 * q
        if act == 'death': fall = key(t, (0, 0), (.25, .12), (.8, 1), (1, 1)); lift = .05 - .05 * fall; tilt = .5 * fall; roll = .35 * fall
        z = TOPZ; M = Matrix.Translation((0, 0, lift - (z - .06) * .86 * fall)) @ about((0, 0, z), rx(tilt) @ ry(roll)); PARTS['hood'].matrix_world = M
        PARTS['maskC'].matrix_world = M @ Matrix.Translation((0, -.05 * op - .10 * fall, -.05 * fall)) @ about(P3(297, 330, 640), rx(.5 * fall + .1 * op))
        for s, m in (('R', 1), ('L', -1)): PARTS['mask' + s].matrix_world = M @ Matrix.Translation((-.055 * m * op - .10 * m * fall, -.02 * op, .02 * op - .04 * fall)) @ about(P3(MX(160, m), 330, 690), rz(-.35 * m * op) @ ry(-.3 * m * op + .8 * m * fall))
        for i in range(3): PARTS[f'ring{i}'].matrix_world = M
        for k, R0 in RR.items():
            o = PARTS[k]; o.matrix_world = M
            for v, p in zip(o.data.vertices, R0):
                d = max(0, (z - p.z) / z); a = math.atan2(p.y, p.x); f = 1 + swell * sin(pi * min(1, d * 1.6)) + .05 * d * sin(3 * a + tau * t); v.co = Vector((p.x * f * (1 + .6 * fall * d), p.y * f * (1 + .6 * fall * d) + drag * d * d * 2.2, z - (z - p.z) * (1 - .80 * fall) + .02 * d * sin(2 * a + tau * t)))
            o.data.update()

if name == 'bellows_brute':
    skin = paint(.7, .35, .9, 2.0); gear = ember(paint(.7, .35, .9, 2.35), 6)
    loft('body', [(158, 214, 372, 752, 838), (178, 180, 408, 722, 868), (205, 146, 442, 700, 890), (245, 146, 446, 682, 900), (300, 156, 430, 652, 906), (355, 160, 424, 642, 902), (410, 166, 420, 652, 892), (458, 168, 424, 668, 888)], gear, power=2.5, seg=34)
    loft('skirt', [(440, 168, 424, 668, 892), (520, 152, 438, 666, 900), (600, 142, 448, 668, 903), (655, 140, 450, 670, 903), (672, 160, 430, 690, 885)], gear, power=2.5, seg=34)
    for i in range(12): a = tau * i / 12 + .1; x, q = 294 + 140 * cos(a), 786 + 108 * sin(a); tube(f'rag{i}', [P3(x, 630, q), P3(x, 680, q), P3(x, 712 + 22 * (i % 3), q)], [.040, .028, .002], gear, 6)
    loft('head', [(124, 272, 314, 672, 712), (140, 258, 328, 648, 716), (175, 251, 334, 641, 716), (205, 252, 332, 643, 712), (235, 264, 322, 652, 706), (254, 280, 306, 664, 696)], skin, power=2.2, sub=3)
    tube('neck', [P3(293, 262, 770), P3(293, 225, 735), P3(293, 200, 700)], [.080, .070, .050], skin, 12)
    M2 = (('R', 1), ('L', -1)); SH = {s: P3(MX(134, m), 248, 806) for s, m in M2}; EL = {s: P3(MX(100, m), 385, 806) for s, m in M2}; WR = {s: P3(MX(88, m), 545, 760) for s, m in M2}
    ARM = {s: limb('arm' + s, SH[s], EL[s], WR[s], [.088, .078, .064, .062, .064, .058, .046], skin, (-.9 * m, .8, 0)) for s, m in M2}
    for s, m in M2: ball('fist' + s, WR[s] + Vector((0, -.004, -.034)), .050, skin, (.85, 1, 1.1)); loft('pad' + s, [(192, *sorted((MX(150, m), MX(196, m))), 760, 850), (215, *sorted((MX(122, m), MX(200, m))), 736, 876), (262, *sorted((MX(116, m), MX(196, m))), 730, 884), (282, *sorted((MX(130, m), MX(180, m))), 750, 866)], gear, power=2.6, sub=3)
    HP = {s: P3(MX(198, m), 600, 792) for s, m in M2}; KN = {s: P3(MX(196, m), 700, 790) for s, m in M2}; AN = {s: P3(MX(196, m), 822, 806) for s, m in M2}
    LEG = {s: limb('leg' + s, HP[s], KN[s], AN[s], [.064, .058, .052, .054, .052, .048, .046], gear, (0, -1, 0)) for s, m in M2}
    for s, m in M2: tube('boot' + s, [P3(MX(196, m), 838, 836), P3(MX(192, m), 838, 800), P3(MX(184, m), 844, 745), P3(MX(176, m), 850, 700), P3(MX(172, m), 854, 672)], [.034, .046, .048, .042, .014], gear, 11)
    ACTS = {'idle': 6, 'run': 12, 'attack': 10, 'hit': 3, 'death': 8}; W0 = (0, 0, .36); BR = [v.co.copy() for v in PARTS['body'].data.vertices]
    def move(act, t):
        w = sin(tau * t); M = Matrix(); foot = {s: Vector() for s in 'RL'}; hand = {s: Vector() for s in 'RL'}; puff = 1 + .015 * w; H = Matrix(); fall = 0
        if act == 'idle': M = Matrix.Translation((0, 0, .006 * w)); [setattr(hand[s], 'z', .010 * w) for s in 'RL']; puff = 1 + .03 * w
        if act == 'run':  # rolls from side to side, every step a stamp
            foot['R'] = step(t, .28, .08); foot['L'] = step(t + .5, .28, .08); M = Matrix.Translation((.022 * w, 0, .022 * abs(cos(tau * t)) - .012)) @ about(W0, ry(.07 * w) @ rx(.08) @ rz(.09 * w)); hand['R'] = Vector((0, .10 * w, .03)); hand['L'] = Vector((0, -.10 * w, .03)); H = rz(-.07 * w)
        if act == 'attack':  # breathes in until the grate shines, lifts both fists and lets them fall
            q = key(t, (0, 0), (.46, 1), (.60, -1), (.82, -.85), (1, 0)); u, d = max(0, q), max(0, -q); puff = 1 + .08 * u - .02 * d; M = Matrix.Translation((0, .03 * u - .05 * d, .015 * u - .05 * d)) @ about(W0, rx(-.20 * u + .46 * d)); H = rx(-.2 * u + .1 * d)
            for s, m in M2: hand[s] = Vector((.13 * m, -.10, .60)) * u + Vector((.15 * m, -.30, -.14)) * d
        if act == 'hit': q = hop(t); M = Matrix.Translation((0, .03 * q, -.01 * q)) @ about(W0, rx(-.09 * q) @ rz(.10 * q)); H = rx(-.15 * q)
        if act == 'death': fall = key(t, (0, 0), (.3, .22), (.75, 1), (1, 1)); M = Matrix.Translation((0, -.06 * fall, -.24 * fall)) @ about(W0, rx(1.36 * fall)); H = rx(-.35 * fall)
        put(['skirt', 'padR', 'padL', 'neck'] + [f'rag{i}' for i in range(12)], M); o = PARTS['body']; o.matrix_world = M
        for v, p in zip(o.data.vertices, BR): f = 1 + (puff - 1) * max(0, sin(pi * max(0, min(1, (p.z - .42) / .32)))); v.co = Vector((p.x * f, p.y * f, p.z))
        o.data.update(); PARTS['head'].matrix_world = M @ about(P3(293, 240, 705), H)
        for s, m in M2:
            sh = M @ SH[s]; h2 = (WR[s] if act == 'idle' else M @ WR[s]) + hand[s]
            if fall: h2 = (M @ WR[s]).lerp(sh + Vector((-.16 * m, -.26, -.04)), fall)
            h2.z = max(.05, h2.z); ARM[s](sh, h2); PARTS['fist' + s].matrix_world = Matrix.Translation(h2 - WR[s]) @ about(WR[s], rx(-1.7 * max(0, hand[s].z / .6)))
            hp = M @ HP[s]; an = AN[s] + foot[s]
            if fall: an = AN[s].lerp(Vector((AN[s].x * 1.15, .30, .06)), fall)
            LEG[s](hp, an); PARTS['boot' + s].matrix_world = Matrix.Translation(an - AN[s]) @ about(AN[s], rx(.45 * min(1, foot[s].z / .08) + 1.1 * fall))

if MOTHER:
    BARE = name.endswith('bare'); iron = ember(paint(.34, .7, .8, 1.75), 4.5); cloth = paint(.95, .1, 1, 1.9); face = paint(.6, .3, .4, 1.6); hair = bpy.data.materials.new('hair'); hair.use_nodes = True; hair.node_tree.nodes['Principled BSDF'].inputs['Base Color'].default_value = (.012, .011, .013, 1); hair.node_tree.nodes['Principled BSDF'].inputs['Roughness'].default_value = .45; own = IMG; IMG = picture('bellmother_bell'); bron = ember(paint(.30, .75, .7, 1.5), 4.2); IMG = own; ball_m = paint(.32, .75, .5, 1.6)
    if not BARE:
        loft('bell', [(203, 238, 332, 733, 827), (212, 214, 356, 708, 852), (238, 180, 390, 684, 876), (262, 166, 406, 668, 892), (330, 160, 411, 664, 896), (385, 154, 418, 658, 902), (430, 140, 432, 640, 922), (462, 124, 450, 616, 946), (474, 128, 446, 620, 942), (452, 160, 412, 660, 902)], bron, power=2, sub=4, seg=40)
        for i, L in enumerate(([(238, 208), (228, 160), (258, 134), (285, 116)], [(332, 208), (344, 160), (314, 134), (285, 116)])): tube(f'crown{i}', curve([P3(x, y, 780) for x, y in L], 4), [.020, .022, .022, .022, .022, .022, .021, .021, .021, .020, .020, .020, .020][:len(curve([P3(x, y, 780) for x, y in L], 4))], bron, 9, only='F')
        tube('crownS', curve([P3(285, 205, 732), P3(285, 150, 735), P3(285, 122, 780), P3(285, 150, 825), P3(285, 205, 828)], 4), [.020] * 17, bron, 9, only='S'); BELLS = ['bell', 'crown0', 'crown1', 'crownS']; HO = Vector((0, 0, 0))
    else:  # what is left of the bell stands round her like a breastplate
        loft('bell', [(372, 190, 384, 694, 868), (385, 172, 402, 676, 884), (430, 146, 426, 646, 914), (462, 130, 444, 622, 940), (474, 134, 440, 626, 936), (452, 166, 406, 666, 896)], bron, power=2, sub=4, seg=40)
        random.seed(8)
        for i in range(9): a = tau * i / 9 + .2; R_ = .098; x, y = sin(a) * R_, -cos(a) * R_ * .92; w = random.uniform(.030, .050); H_ = random.uniform(.05, .13); z = front(0, 385).z; tx, ty = cos(a), sin(a); make(f'shard{i}', [Vector((x - tx * w, y - ty * w, z)), Vector((x + tx * w, y + ty * w, z)), Vector((x * 1.12 + tx * w * .3, y * 1.12 + ty * w * .3, z + H_)), Vector((x * .86, y * .86, z + .01))], [(0, 1, 2), (1, 3, 2), (3, 0, 2)], bron, flat=True)
        BELLS = ['bell'] + [f'shard{i}' for i in range(9)]; HO = Vector((0, .115, .045))
    loft('head', [(257, 230, 272, 602, 650), (264, 218, 284, 590, 662), (280, 212, 290, 582, 666), (300, 210, 290, 580, 664), (325, 214, 286, 588, 656), (342, 226, 276, 596, 648), (352, 238, 264, 606, 640)], face, power=2.1, sub=4, seg=26); HR = P3(250, 330, 690); hv = PARTS['head'].data.vertices; hc = P3(250, 322, 640)
    for v in hv: v.co = hc + (v.co - hc) * 1.28
    for i, (x, s_, L) in enumerate(((214, 640, 44), (222, 655, 62), (284, 655, 58), (290, 640, 40), (250, 668, 66), (268, 664, 50), (236, 664, 48))): tube(f'lock{i}', [P3(x, 300, s_), P3(x, 330, s_ + 2), P3(x + 2, 340 + L * .6, s_ - 4), P3(x + 3, 340 + L, s_ - 6)], [.016, .015, .010, .001], face, 6, only='S')
    ball('scalp', hc + Vector((0, .012, .036)), .060, hair, (.98, 1.05, 1.0)); [tube(f'hair{i}', [hc + Vector((x, y, .055)), hc + Vector((x * 1.45, y + .008, -.005)), hc + Vector((x * 1.4, y + .004, -.07 - L)), hc + Vector((x * 1.5, y - .004, -.11 - L))], [.012, .017, .013, .001], hair, 7) for i, (x, y, L) in enumerate(((-.034, -.010, .02), (.034, -.012, .0), (-.036, .02, .0), (.036, .02, .03), (.0, .046, .02), (-.02, .044, .04), (.022, .044, .0)))]
    tube('neck', [P3(252, 330, 632), P3(262, 345, 690), P3(275, 370, 740)] if not BARE else [P3(252, 318, 636), P3(258, 372, 650), P3(275, 430, 690)], [.026, .030, .040], paint(.9, .1, .5, .5), 9); HEAD = ['head', 'neck'] + [f'lock{i}' for i in range(7)] + ['scalp'] + [f'hair{i}' for i in range(7)]; REST = (CB_ := P3(78, 832, 566)) - (SPEC_R := P3(110, 684, 646) + Vector((0, 0, -.02)))
    loft('ribs', [(440, 226, 344, 700, 850), (480, 206, 364, 690, 850), (520, 212, 360, 692, 842), (560, 222, 350, 700, 836), (590, 236, 336, 726, 846), (620, 232, 340, 740, 862)], iron, power=2.2, seg=28)
    loft('skirt', [(582, 214, 358, 738, 882), (610, 202, 372, 742, 892), (660, 194, 382, 748, 900), (700, 190, 388, 750, 902), (712, 204, 372, 764, 890)], cloth, power=2.2)
    for i in range(10): a = tau * i / 10 + .15; x, q = 288 + 90 * cos(a), 824 + 70 * sin(a); L = (96, 44, 70, 110, 52)[i % 5]; tube(f'rag{i}', [P3(x, 676, q), P3(x, 720, q), P3(288 + (x - 288) * .92, 722 + L, 824 + (q - 824) * .92)], [.042, .032, .002], cloth, 6)
    RAGS = [f'rag{i}' for i in range(10)]; M2 = (('R', 1), ('L', -1))
    SPEC = {'R': (P3(194, 478, 716), P3(134, 575, 696), P3(110, 684, 646)), 'L': (P3(378, 478, 800), P3(436, 575, 808), P3(472, 678, 772)), 'r': (P3(212, 548, 836), P3(160, 640, 880), P3(152, 706, 892)), 'l': (P3(360, 548, 836), P3(414, 640, 880), P3(430, 706, 892))}
    OUTER = {'R': (-.8, .5, 0), 'L': (.8, .5, 0), 'r': (-.5, .9, 0), 'l': (.5, .9, 0)}; ARM = {}
    for s, (A, B, C) in SPEC.items():
        big = s in 'RL'; ARM[s] = limb('arm' + s, A, B, C, [.034, .031, .024, .031, .023, .028, .020] if big else [.024, .021, .017, .022, .016, .019, .014], iron, OUTER[s], only='F'); ball('hand' + s, C + Vector((0, -.004, -.022)), .029 if big else .020, iron, (.85, 1, 1.2), only='F')
        for j in range(4): d = (j - 1.5) * (.012 if big else .008); q = C + Vector((d, -.012, -.036 if big else -.026)); tube(f'fin{s}{j}', [q, q + Vector((d * .3, -.012, -.022)), q + Vector((d * .1, -.004, -.044 if big else -.034))], [.0075, .0065, .002] if big else [.005, .0045, .0015], iron, 5, only='F')
    CP = SPEC['R'][2] + Vector((0, 0, -.02)); CB = P3(78, 832, 566); tube('rod', [CP + (CP - CB) * .16, CP, CP.lerp(CB, .5), CP.lerp(CB, .86)], [.015, .014, .014, .020], ball_m, 9, only='F'); ball('knob', CB, .050, ball_m, only='F'); tube('band', [CB + Vector((.052 * cos(q), .052 * sin(q), .012)) for q in [tau * j / 14 for j in range(15)]], [.008] * 15, ball_m, 6, only='F'); STICK = ['rod', 'knob', 'band']
    CH = SPEC['L'][2] + Vector((0, 0, -.05)); LK = []
    for j in range(5): c0 = CH + Vector((0, 0, -.026 * j)); e = Vector((1, 0, 0)) if j % 2 else Vector((0, 1, 0)); LK.append(f'link{j}'); tube(LK[-1], [c0 + e * .010 * cos(q) + Vector((0, 0, .019 * sin(q))) for q in [tau * i / 10 for i in range(11)]], [.0042] * 11, ball_m, 5, only='F')
    LSP = {'R': (P3(238, 650, 776), P3(204, 768, 716), P3(196, 886, 742)), 'L': (P3(334, 650, 776), P3(364, 768, 716), P3(374, 886, 742)), 'r': (P3(236, 655, 842), P3(150, 770, 850), P3(122, 886, 898)), 'l': (P3(336, 655, 842), P3(422, 770, 850), P3(450, 886, 898))}; LEG = {}
    for s, (A, B, C) in LSP.items():
        LEG[s] = limb('leg' + s, A, B, C, [.044, .038, .029, .036, .030, .026, .019], iron, (0, -1, 0) if s in 'RL' else (-.9 if s == 'r' else .9, -.6, .2), only='F' if s in 'RL' else 'S'); tube('foot' + s, [C + Vector((0, .010, -.006)), C + Vector((0, -.024, -.014)), C + Vector((0, -.062, -.020)), C + Vector((0, -.080, -.023))], [.020, .025, .024, .008], iron, 9, only='S')
        for j in range(3): d = (j - 1) * .016; q = C + Vector((d, -.066, -.018)); tube(f'toe{s}{j}', [q, q + Vector((d * .4, -.026, .004)), q + Vector((d * .6, -.050, -.010))], [.010, .009, .002], iron, 6, only='S')
    if BARE: ball('fire', P3(280, 398, 780), .080, ember(paint(.5, .2, .1, 1), 0), (1.05, 1.0, .30)); fm = bpy.data.materials.new('fm'); fm.use_nodes = True; fb = fm.node_tree.nodes['Principled BSDF']; fb.inputs['Base Color'].default_value = (.9, .25, .04, 1); fb.inputs['Emission Color'].default_value = (1, .22, .03, 1); fb.inputs['Emission Strength'].default_value = 1.1; PARTS['fire'].data.materials[0] = fm; BELLS.append('fire')
    ACTS = {'idle': 6, 'run': 12, 'attack': 10, 'slam': 10, 'hit': 3, 'death': 8}; W0 = (0, .02, .30); TOP = ['ribs'] + BELLS; PH = {'R': 0, 'l': .12, 'L': .5, 'r': .62}
    def move(act, t):
        w = sin(tau * t); M = Matrix(); foot = {s: Vector() for s in LSP}; hand = {s: Vector() for s in SPEC}; H = rx(.04 * w); sway = 0; turn = 0; fall = 0; swing = .02 * w
        if act == 'idle': M = Matrix.Translation((0, 0, .005 * w)) @ about(W0, ry(.012 * w)); hand['r'].z = .012 * w; hand['l'].z = -.012 * w; turn = .05 * w
        if act == 'run':  # four legs under a great weight: the bell sways after them
            for s in LSP: foot[s] = step(t + PH[s], .17 if s in 'RL' else .15, .055)
            M = Matrix.Translation((.012 * w, 0, .010 * abs(cos(tau * t)) - .010)) @ about(W0, rx(.10) @ ry(.055 * w)); hand['R'] = Vector((0, -.05 * w, .012)); hand['L'] = Vector((0, .06 * w, .012)); hand['r'] = Vector((0, .04 * w, .02)); hand['l'] = Vector((0, -.04 * w, .02)); swing = .10 * sin(tau * t - .8); H = rx(-.08 + .05 * w) @ rz(-.05 * w); turn = .12 * w
        if act == 'attack':  # the clapper goes up behind the bell and comes down in front of her
            up = key(t, (0, 0), (.42, 1), (.54, -.2), (.60, -1), (.82, -.92), (1, 0)); u, d = max(0, up), max(0, -up); M = Matrix.Translation((0, .02 * u - .05 * d, -.03 * d)) @ about(W0, rx(-.16 * u + .40 * d) @ rz(-.16 * u + .12 * d)); hand['R'] = Vector((-.05, .02, .36)) * u + Vector((.14, -.17, -.10)) * d; turn = -2.7 * u + .30 * d; hand['L'] = Vector((.03, -.10, .10)) * u + Vector((0, .08, .05)) * d; hand['r'] = Vector((-.05, 0, .08)) * u; hand['l'] = Vector((.05, 0, .08)) * u; H = rx(-.2 * u - .25 * d); swing = -.1 * u + .1 * d
        if act == 'slam':  # she rings herself: the arm goes far out to the side and the clapper meets the bell
            up = key(t, (0, 0), (.44, 1), (.56, 0), (1, 0)); hit_ = key(t, (0, 0), (.44, 0), (.55, 1), (.64, .78), (.74, .95), (1, 0)); shake = .06 * hit_ * sin(t * 60); M = about(W0, rz(.12 * up - .10 * hit_) @ ry(-.07 * up + .11 * hit_ + shake)); hand['R'] = Vector((-.15, .08, .17)) * up + Vector((-.105, .02, .20)) * hit_; aim = REST.normalized().lerp(Vector((-.6, -.1, .8)), up).lerp(Vector((.78, .25, .55)), hit_); hand['L'] = Vector((.10, -.04, .26)) * max(up, hit_); hand['r'] = Vector((-.09, -.05, .14)) * max(up, hit_); hand['l'] = Vector((.09, -.05, .14)) * max(up, hit_); H = rx(.35 * hit_ - .1 * up) @ rz(.2 * hit_)
        if act == 'hit': q = hop(t); M = Matrix.Translation((0, .025 * q, -.01 * q)) @ about(W0, rx(-.10 * q) @ ry(.06 * q)); H = rx(-.25 * q); swing = -.1 * q
        if act == 'death': fall = key(t, (0, 0), (.25, .18), (.45, .30), (.80, 1), (1, 1)); M = Matrix.Translation((0, -.05 * fall, -.17 * fall)) @ about(W0, rx(.92 * fall) @ ry(.20 * fall)); H = rx(-.35 * fall) @ rz(.3 * fall); turn = .7 * fall
        put(TOP, M); put(HEAD, M @ Matrix.Translation(HO) @ about(HR, H)); put(['skirt'] + RAGS, M @ about(P3(288, 590, 810), rx(-.07 if act == 'run' else 0) @ ry(-.04 * w if act == 'run' else 0)) if not fall else M)
        for s, (A, B, C) in SPEC.items():
            sh = M @ A; h2 = M @ C + hand[s]
            if fall: h2 = (M @ C).lerp(Vector((A.x * 1.9, sh.y - .16 if s in 'RL' else sh.y + .10, .035)), fall)
            h2.z = max(.035, h2.z); ARM[s](sh, h2); T_ = Matrix.Translation(h2 - C) @ about(C, rx(turn if s == 'R' else 0)); put(['hand' + s] + [f'fin{s}{j}' for j in range(4)], T_)
            if s == 'R': put(STICK, Matrix.Translation(h2 - C) @ about(C, REST.rotation_difference(aim).to_matrix().to_4x4() if act == 'slam' else rx(turn)))
            if s == 'L':
                for j, n in enumerate(LK): put([n], Matrix.Translation(h2 - C + Vector((0, .05 * swing * j, 0))) @ about(C, rx(swing * (1 + j * .3))))
        for s, (A, B, C) in LSP.items():
            hp = M @ A; an = C + foot[s]
            if fall: an = C.lerp(Vector((C.x * 1.25, C.y + (.03 if s in 'RL' else .06), C.z)), fall)
            LEG[s](hp, an); F_ = Matrix.Translation(an - C) @ about(C, rx(.8 * min(1, foot[s].z / .055))); put(['foot' + s] + [f'toe{s}{j}' for j in range(3)], F_)
