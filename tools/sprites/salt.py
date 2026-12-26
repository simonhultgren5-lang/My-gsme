"""The creatures of the Salt Stair, built and painted from their own pictures (docs/from_chatgpt/act2). They have no human bones, so each moves by its own rule.
salt.py <name> <out dir> <cell px>   PICK=act:dir:frame,... draws only those, large. Same camera, light and file names as render.py."""
import bpy, sys, os, math, time, random
from mathutils import Vector, Matrix, noise
from PIL import Image
sin, cos, pi, tau = math.sin, math.cos, math.pi, math.tau
ART = os.path.join(os.path.dirname(os.path.abspath(__file__)), '../../docs/from_chatgpt/act2/')
name, out, size = sys.argv[1], sys.argv[2], int(sys.argv[3]); FOUNDRY = name in ('slag_hound', 'bell_ringer', 'ash_choir', 'bellows_brute', 'bellmother', 'bellmother_bare')
if FOUNDRY: ART = ART.replace('act2', 'act3')  # the ones of the Bell Foundry are built in bells.py
MOTHER = name.startswith('bellmother')
if MOTHER: ART = ART.replace('from_chatgpt', 'from_gemini')  # drawn by Gemini; the chest is painted over
os.makedirs(out, exist_ok=True)
bpy.ops.wm.read_factory_settings(use_empty=True); sc = bpy.context.scene
PX = 1 / 1000
FIG = {'bellmother': dict(f=285, s=780, z=915, h=.84, b=1255, zoom=2.1), 'bellmother_bare': dict(f=285, s=780, z=915, h=.84, b=1255, zoom=2.1), 'slag_hound': dict(f=225, s=780, z=760, h=.66, b=1316, zoom=2.2), 'bell_ringer': dict(f=285, s=752, z=990, h=.97, b=1262, zoom=2.0),
 'ash_choir': dict(f=297, s=790, z=930, h=.80, b=1246, zoom=2.1), 'bellows_brute': dict(f=294, s=790, z=880, h=.80, b=1242, zoom=2.1),
 # middle of the front view, of the side view, the floor line, how high, middle of the back view
 'tugmussel': dict(f=240, s=760, z=1000, h=.98, b=1282, zoom=2.0), 'panback': dict(f=184, s=790, z=770, h=.66, b=1348, zoom=2.2),
 'old_hinge': dict(f=274, s=800, z=900, h=.92, b=1262, zoom=2.05), 'old_hinge_bare': dict(f=280, s=800, z=798, h=.92, b=1262, zoom=2.05),
 'needlewife': dict(f=224, s=785, z=985, h=.97, b=1302, zoom=2.0), 'underwing': dict(f=374, s=0, z=330, h=.62, b=1156, zoom=2.3)}[name]
tmp = os.path.join(out, 'paint.png'); FILE = 'bellmother' if MOTHER else name
# the grey round the figure is painted over with the nearest colour of the figure, so that no side of a leg turns grey
import numpy as np; from scipy import ndimage as nd
def picture(file):
    im = Image.open(ART + file + '.webp').convert('RGB'); _a = np.asarray(im.resize((1536, 1024), Image.LANCZOS) if FOUNDRY and im.size != (1536, 1024) else im).astype(float); _m = np.abs(_a - np.median(_a[:12].reshape(-1, 3), 0)).max(2) > 16; _m = nd.binary_erosion(nd.binary_opening(_m, iterations=1), iterations=2)
    _i = nd.distance_transform_edt(~_m, return_distances=False, return_indices=True); _f = _a[_i[0], _i[1]]; _hole = nd.binary_fill_holes(_m) & ~_m; _f[_hole] = _a[_hole]; Image.fromarray(_f.astype(np.uint8)).save(tmp); q = bpy.data.images.load(os.path.abspath(tmp)); q.name = file; q.pack(); return q
IMG = picture(FILE)
def front(px, py, d=0): return Vector(((px - FIG['f']) * PX, d, (FIG['z'] - py) * PX))
def side(px): return (px - FIG['s']) * PX
def paint(rough=.6, spec=.4, bump=.4, light=1.15):
    m = bpy.data.materials.new('p'); m.use_nodes = True; nt = m.node_tree; new, link = nt.nodes.new, nt.links.new; b = nt.nodes['Principled BSDF']; tex = []
    for k in 'FBS':
        u = new('ShaderNodeUVMap'); u.uv_map = k; t = new('ShaderNodeTexImage'); t.image = IMG; t.extension = 'EXTEND'; link(u.outputs[0], t.inputs[0]); tex.append(t.outputs[0])
    w = new('ShaderNodeAttribute'); w.attribute_name = 'W'; sp = new('ShaderNodeSeparateColor'); link(w.outputs[0], sp.inputs[0])
    a = new('ShaderNodeMix'); a.data_type = 'RGBA'; link(sp.outputs[1], a.inputs[0]); link(tex[0], a.inputs[6]); link(tex[1], a.inputs[7])
    c = new('ShaderNodeMix'); c.data_type = 'RGBA'; link(sp.outputs[2], c.inputs[0]); link(a.outputs[2], c.inputs[6]); link(tex[2], c.inputs[7])
    v = new('ShaderNodeVectorMath'); v.operation = 'SCALE'; v.inputs['Scale'].default_value = light; link(c.outputs[2], v.inputs[0]); link(v.outputs[0], b.inputs['Base Color'])
    b.inputs['Roughness'].default_value = rough; b.inputs['Specular IOR Level'].default_value = spec
    n = new('ShaderNodeRGBToBW'); link(c.outputs[2], n.inputs[0]); bp = new('ShaderNodeBump'); bp.inputs['Strength'].default_value = bump; bp.inputs['Distance'].default_value = .006; link(n.outputs[0], bp.inputs['Height']); link(bp.outputs[0], b.inputs['Normal']); return m
PARTS = {}
def make(key, verts, faces, mat, flat=False, only=None, smooth=True):
    """only: 'F' or 'S' paints the whole part from one view. The picture is laid on by where each point stands at rest."""
    me = bpy.data.meshes.new(key); me.from_pydata(verts, [], faces); me.update(); o = bpy.data.objects.new(key, me); sc.collection.objects.link(o); me.materials.append(mat)
    N = [v.normal.copy() for v in me.vertices]; W, H = 1536, 1024
    for k in 'FBS':
        uv = me.uv_layers.new(name=k)
        for l in me.loops:
            p = me.vertices[l.vertex_index].co; X = FIG['f'] + p.x / PX if k == 'F' else FIG['b'] - p.x / PX if k == 'B' else FIG['s'] + p.y / PX
            uv.data[l.index].uv = (X / W, 1 - (FIG['z'] - p.z / PX) / H)
    c = me.color_attributes.new('W', 'FLOAT_COLOR', 'POINT')
    for i, n in enumerate(N):
        s = 0 if only == 'F' else 1 if only == 'S' else max(0, min(1, (abs(n.x) - .45) / .35)); c.data[i].color = (0, 0 if only == 'F' or n.y < .1 else 1, s, 1)
    for p in me.polygons: p.use_smooth = not flat
    PARTS[key] = o; return o
def loft(key, rows, mat, seg=28, power=2.4, crust=0, sub=4, **k):
    """rows: picture line, left and right edge in the front view, front and back edge in the side view."""
    R = []
    for a, b in zip(rows, rows[1:]):
        for i in range(sub):
            t = i / sub; t2 = t * t * (3 - 2 * t); R.append([a[j] + (b[j] - a[j]) * (t if j == 0 else t2) for j in range(5)])
    R.append(rows[-1]); V, F = [], []; random.seed(4)
    for y, x0, x1, s0, s1 in R:
        cx, rx, cy, ry = (x0 + x1) / 2, (x1 - x0) / 2, (s0 + s1) / 2, (s1 - s0) / 2
        for q in range(seg):
            a = tau * q / seg; ca, sa = cos(a), sin(a); e = 2 / power; X = abs(ca) ** e * (1 if ca > 0 else -1); Y = abs(sa) ** e * (1 if sa > 0 else -1)
            p = Vector(((cx + rx * X - FIG['f']) * PX, side(cy + ry * Y), (FIG['z'] - y) * PX))
            if crust: d = noise.noise(p * 26) * crust; p += Vector((X, Y, .5)).normalized() * d
            V.append(p)
    n = len(R)
    for i in range(n - 1):
        for q in range(seg): r = (q + 1) % seg; F.append((i * seg + q, i * seg + r, (i + 1) * seg + r, (i + 1) * seg + q)[::-1])
    F.append(tuple(range(seg))[::-1][::-1]); F.append(tuple((n - 1) * seg + q for q in range(seg))[::-1]); return make(key, V, F, mat, **k)
def along(key, st, mat, seg=20, power=2.2, sub=4, **k):
    """A body that lies down. st: place in the side view, top line, bottom line, half width."""
    R = []
    for a, b in zip(st, st[1:]):
        for i in range(sub): t = i / sub; t2 = t * t * (3 - 2 * t); R.append([a[j] + (b[j] - a[j]) * (t if j == 0 else t2) for j in range(4)])
    R.append(st[-1]); V, F = [], []
    for sx, t, b, w in R:
        for q in range(seg):
            a = tau * q / seg; e = 2 / power; X = abs(cos(a)) ** e * (1 if cos(a) > 0 else -1); Y = abs(sin(a)) ** e * (1 if sin(a) > 0 else -1); V.append(Vector((w * X * PX, side(sx), (FIG['z'] - (t + b) / 2 + (b - t) / 2 * Y) * PX)))
    n = len(R)
    for i in range(n - 1):
        for q in range(seg): r = (q + 1) % seg; F.append((i * seg + q, (i + 1) * seg + q, (i + 1) * seg + r, i * seg + r))
    F.append(tuple(range(seg))); F.append(tuple((n - 1) * seg + q for q in range(seg))[::-1]); return make(key, V, F, mat, **k)
def ring(pts, rad, seg):
    pts = [Vector(p) for p in pts]; V = []; up = None
    for i, p in enumerate(pts):
        d = (pts[min(i + 1, len(pts) - 1)] - pts[max(i - 1, 0)]).normalized(); up = up or (Vector((1, 0, 0)) if abs(d.x) < .9 else Vector((0, 1, 0))); a = (up - d * up.dot(d)).normalized(); b = d.cross(a); up = a
        for q in range(seg): t = tau * q / seg; V.append(p + (a * cos(t) + b * sin(t)) * rad[i])
    return V
def tube(key, pts, rad, mat, seg=10, **k):
    n = len(pts); F = [(i * seg + q, i * seg + (q + 1) % seg, (i + 1) * seg + (q + 1) % seg, (i + 1) * seg + q) for i in range(n - 1) for q in range(seg)] + [tuple(range(seg))[::-1], tuple((n - 1) * seg + q for q in range(seg))]
    o = make(key, ring(pts, rad, seg), F, mat, **k); o['seg'] = seg; o['rad'] = rad; return o
def bend(key, pts):
    o = PARTS[key]
    for v, p in zip(o.data.vertices, ring(pts, list(o['rad']), o['seg'])): v.co = p
    o.data.update()
def curve(pts, n):
    """More points along a soft line."""
    P = [Vector(p) for p in pts]; R = []
    for i in range(len(P) - 1):
        a, b, c, d = P[max(0, i - 1)], P[i], P[i + 1], P[min(len(P) - 1, i + 2)]
        for j in range(n): t = j / n; R.append(.5 * ((2 * b) + (c - a) * t + (2 * a - 5 * b + 4 * c - d) * t * t + (3 * b - a - 3 * c + d) * t ** 3))
    return R + [P[-1]]
def lerp(a, b, t): return a + (b - a) * t
def key(t, *pairs):
    """A value between marks: (when, how much), eased."""
    for (a, x), (b, y) in zip(pairs, pairs[1:]):
        if t <= b: q = max(0, min(1, (t - a) / (b - a or 1))); return lerp(x, y, q * q * (3 - 2 * q))
    return pairs[-1][1]
def about(p, R): return Matrix.Translation(p) @ R @ Matrix.Translation(-Vector(p))
def rx(a): return Matrix.Rotation(a, 4, 'X')
def ry(a): return Matrix.Rotation(a, 4, 'Y')
def rz(a): return Matrix.Rotation(a, 4, 'Z')
def knee(hip, foot, l1, l2, out_):
    d = foot - hip; L = min(d.length, (l1 + l2) * .999); d.normalize(); c = max(-1, min(1, (l1 * l1 + L * L - l2 * l2) / (2 * l1 * L))); o = (out_ - d * out_.dot(d)).normalized(); return hip + d * l1 * c + o * l1 * math.sqrt(1 - c * c)
def step(ph, stride, lift):
    """A foot: on the floor two thirds of the time."""
    ph %= 1
    if ph < .62: return Vector((0, -stride / 2 + stride * ph / .62, 0))
    q = (ph - .62) / .38; return Vector((0, stride / 2 - stride * q, lift * sin(pi * q)))
ACTS = {'idle': 6, 'run': 12, 'attack': 10, 'hit': 3, 'death': 8}

if name == 'tugmussel':
    shell = paint(.38, .6, .7, 1.65); leg = paint(.5, .5, .5, 1.35); rope = paint(.9, .1, .9, 1.25)
    loft('body', [(20, 232, 258, 545, 556), (60, 214, 280, 549, 612), (120, 180, 318, 556, 690), (180, 150, 348, 566, 780), (250, 112, 378, 570, 868), (320, 88, 396, 570, 925), (390, 76, 404, 572, 960), (450, 86, 402, 590, 968), (500, 108, 382, 606, 945), (545, 150, 340, 618, 890), (580, 196, 290, 630, 820), (600, 230, 258, 660, 740)], shell, power=2.1, sub=3)
    HIP = {'RF': (128, 505, 735), 'LF': (358, 505, 735), 'RB': (182, 550, 880), 'LB': (306, 550, 880)}; KNEE = {'RF': (72, 630, 742), 'LF': (408, 630, 742), 'RB': (143, 645, 955), 'LB': (338, 645, 955)}; ANK = {'RF': (45, 800, 700), 'LF': (438, 800, 700), 'RB': (135, 800, 985), 'LB': (345, 800, 985)}; FOOT = {'RF': (30, 992, 665), 'LF': (453, 992, 665), 'RB': (155, 988, 1018), 'LB': (328, 988, 1018)}
    P3 = lambda q: front(q[0], q[1], side(q[2])); REST = {}
    for k in HIP:
        REST[k] = [P3(HIP[k]), P3(KNEE[k]), P3(ANK[k]), P3(FOOT[k])]; a = REST[k]; pts = [a[0], a[0].lerp(a[1], .5), a[0].lerp(a[1], .9), a[1], a[1].lerp(a[2], .15), a[1].lerp(a[2], .85), a[2], a[2].lerp(a[3], .12), a[3]]
        tube('leg' + k, pts, [.032, .024, .025, .031, .022, .019, .025, .018, .004], leg, 8, only='F')
    TONGUE = [front(243, 372, side(655)), front(243, 410, side(610)), front(243, 520, side(592)), front(243, 700, side(580)), front(243, 820, side(572)), front(243, 960, side(568))]
    tube('tongue', curve(TONGUE, 5), [.03] * 21 + [.034, .032, .026, .018, .006], rope, 10, only='F')
    def move(act, t):
        w = sin(tau * t); M = Matrix(); foot = {k: Vector() for k in HIP}; curl = 0; reach = 0; fall = 0; squat = 0
        if act == 'idle': M = Matrix.Translation((0, 0, .012 * w)) @ rx(.02 * w)
        if act == 'run':
            for i, k in enumerate(('RF', 'LB', 'LF', 'RB')): foot[k] = step(t + (.5 if i > 1 else 0) + (.06 if i % 2 else 0), .30, .12)
            M = Matrix.Translation((.012 * w, 0, .022 * abs(sin(tau * t)))) @ ry(.05 * w) @ rx(.06)
        if act == 'attack':
            back = key(t, (0, 0), (.45, 1), (.62, -1), (.8, -.7), (1, 0)); reach = key(t, (0, 0), (.45, -.3), (.6, 1), (.85, 1), (1, .1)); M = Matrix.Translation((0, .07 * back, .03 * max(0, back) - .06 * max(0, -back))) @ about((0, 0, .45), rx(-.34 * back))
        if act == 'hit': M = Matrix.Translation((0, .05 * sin(pi * min(1, t * 1.4 + .3)), -.03)) @ rx(-.2 * sin(pi * min(1, t * 1.4 + .3)))
        if act == 'death': fall = key(t, (0, 0), (.25, .1), (.75, 1), (1, 1)); M = Matrix.Translation((0, 0, -.36 * fall)) @ about((0, 0, .5), ry(1.15 * fall) @ rx(-.25 * fall))
        PARTS['body'].matrix_world = M
        for k in HIP:
            a = REST[k]; hip = M @ a[0]; sx_ = -1 if k[0] == 'R' else 1; f = a[3] + foot[k]
            if fall: f = a[3].lerp(Vector((a[3].x * 1.5 + .16 * fall, a[3].y * 1.3, .03 + .16 * (k[0] == 'R'))), fall)
            if act == 'attack' and k[1] == 'F': f.z += .05 * max(0, key(t, (0, 0), (.45, 1), (.6, 0), (1, 0)))
            ank = f + (a[2] - a[3]) * (1 - .55 * fall) + Vector((0, foot[k].y * -.15, 0)); kn = knee(hip, ank, (a[1] - a[0]).length, (a[2] - a[1]).length, Vector((sx_, 0, .55)))
            bend('leg' + k, [hip, hip.lerp(kn, .5), hip.lerp(kn, .9), kn, kn.lerp(ank, .15), kn.lerp(ank, .85), ank, ank.lerp(f, .12), f])
        T = [M @ p for p in TONGUE]; root = T[0]; n = len(T); sway = .02 * sin(tau * t); pts = []
        for i, p in enumerate(T):
            hang = Vector((root.x + sway * i * .5 * (2 if act == 'run' else 1), p.y + (.012 * i * i * .5 if act == 'run' else 0), max(.02, p.z)))
            if reach > 0: hang = hang.lerp(Vector((0, root.y - .13 * i * 1.25, lerp(root.z, .30, i / (n - 1)))), reach)
            if reach < 0: hang = hang.lerp(Vector((.04 * sin(i * 2.4), root.y - .035 * i, root.z - .055 * i)), -reach * 2)
            if fall: hang.z = max(.03, hang.z * (1 - .8 * fall)); hang.y -= .05 * i * fall
            pts.append(hang)
        bend('tongue', curve(pts, 5))

if name.startswith('old_hinge'):
    bare = name.endswith('bare'); K = 1536 / 1400; Q = lambda rows: [tuple(v * K for v in r) for r in rows]; shellp = paint(.45, .5, .6, 1.3); P3 = lambda x, y, s: front(x * K, y * K, side(s * K)); cx = 250 if not bare else 255
    if bare:
        skin_ = paint(.3, .6, .4, 1.1)
        loft('body', Q([(262, 222, 292, 612, 700), (285, 200, 312, 604, 740), (320, 178, 334, 606, 768), (365, 168, 344, 612, 768), (410, 184, 328, 622, 772), (460, 188, 324, 650, 782), (520, 205, 308, 690, 800)]), shellp, power=2.3)
        loft('belly', Q([(318, 200, 312, 752, 820), (350, 186, 326, 742, 868), (420, 178, 334, 738, 906), (500, 182, 330, 745, 916), (565, 200, 312, 752, 904), (605, 228, 285, 785, 868)]), skin_, power=2.1)
        EYES = (((222, 292, 622), (215, 250, 612)), ((288, 292, 622), (294, 250, 612)))
        CLAW = Q([(436, 72, 135, 575, 640), (470, 60, 150, 540, 632), (530, 58, 192, 512, 612), (590, 66, 222, 502, 600), (640, 98, 236, 500, 585), (684, 160, 222, 512, 560)]); SMALL = Q([(436, 345, 398, 600, 655), (470, 310, 396, 585, 645), (505, 294, 372, 575, 625), (532, 292, 320, 572, 604)])
        ARMS = {'R': [(188, 392, 660), (140, 372, 625), (102, 392, 610), (102, 445, 606)], 'L': [(322, 392, 660), (358, 372, 640), (380, 398, 632), (370, 445, 626)]}; HAND = {'R': (102, 440, 606), 'L': (370, 440, 626)}
        CHAIN = [(303, 520, 575), (302, 560, 575), (301, 610, 575), (301, 655, 575)]; LEG = {'F': ((315, 455, 700), (398, 492, 690), (418, 610, 676), (386, 728, 660)), 'M': ((320, 455, 750), (425, 480, 760), (446, 600, 775), (460, 706, 780)), 'B': ((310, 465, 800), (410, 500, 835), (440, 610, 865), (462, 706, 885))}
    else:
        wood = paint(.75, .25, 1, 1.3)
        loft('body', Q([(398, 228, 300, 606, 800), (420, 170, 355, 590, 830), (455, 120, 398, 584, 850), (490, 120, 398, 588, 862), (535, 170, 345, 606, 862), (590, 205, 318, 640, 855), (636, 235, 285, 690, 840)]), shellp, power=2.3)
        loft('gate', Q([(118, 88, 408, 762, 878), (200, 78, 416, 734, 872), (300, 74, 428, 706, 856), (392, 72, 434, 686, 842), (462, 60, 441, 690, 846), (512, 74, 434, 728, 860), (522, 90, 420, 742, 855)]), wood, power=9, seg=44, crust=.012)
        for i, (x0, x1, top) in enumerate(((88, 126, 108), (140, 178, 98), (180, 228, 86), (230, 256, 88), (272, 300, 120), (308, 330, 116), (332, 358, 84), (360, 382, 110), (384, 406, 120))): o_ = 8 * (i % 3); loft(f'plank{i}', Q([(top, x0 + 2, x1 - 3, 790 + o_, 842 + o_), (140, x0, x1, 778 + o_, 846 + o_), (190, x0, x1, 762 + o_, 842 + o_)]), wood, power=8, seg=16)
        EYES = (((240, 470, 604), (235, 428, 574)), ((298, 470, 604), (303, 430, 574)))
        CLAW = Q([(530, 92, 165, 580, 640), (570, 62, 182, 540, 636), (640, 40, 205, 505, 622), (710, 48, 218, 494, 600), (770, 90, 220, 496, 565), (818, 150, 212, 508, 545)]); SMALL = Q([(518, 338, 402, 600, 665), (555, 322, 405, 585, 655), (590, 312, 385, 580, 635), (614, 314, 350, 582, 612)])
        ARMS = {'R': [(170, 490, 650), (140, 478, 630), (120, 498, 616), (122, 545, 610)], 'L': [(325, 498, 655), (352, 500, 645), (368, 520, 636), (366, 550, 625)]}; HAND = {'R': (122, 535, 610), 'L': (366, 530, 625)}
        CHAIN = [(345, 598, 592), (344, 650, 590), (343, 720, 588), (343, 800, 584)]; LEG = {'F': ((325, 545, 700), (390, 585, 690), (418, 690, 676), (440, 820, 660)), 'M': ((330, 545, 760), (425, 570, 770), (446, 680, 785), (458, 806, 795)), 'B': ((320, 555, 815), (405, 590, 845), (430, 700, 870), (452, 806, 890))}
    for i, (a, b) in enumerate(EYES):
        a, b = P3(*a), P3(*b); tube(f'eye{i}', [a, a.lerp(b, .55), a.lerp(b, .7), b, b + (b - a) * .28, b + (b - a) * .34], [.014, .013, .024, .029, .020, .004], shellp, 10, only='F')
    loft('claw', CLAW, shellp, power=2.2, only='F'); loft('small', SMALL, shellp, power=2.2, only='F')
    CH = curve([P3(*p) for p in CHAIN], 6); tube('chain', CH, [.021 if i % 2 else .013 for i in range(len(CH))], shellp, 8, only='F')
    ARM = {k: [P3(*p) for p in v] for k, v in ARMS.items()}
    SKIN = curve([P3(*p) for p in ([(96, 462, 600), (112, 505, 600), (128, 550, 600), (150, 600, 600)] if bare else [(108, 556, 600), (112, 596, 600), (108, 640, 600), (112, 690, 600)])], 4)  # the arms are painted from the big claw
    for k, v in ARM.items(): tube('arm' + k, SKIN, [.055, .052, .048, .044, .042, .044, .046, .048, .046, .044, .042, .040, .040], shellp, 12, only='F')
    mir = lambda p: Vector((-p.x, p.y, p.z)); REST = {}
    for n, v in LEG.items():
        a = [P3(*p) for p in v]
        for k in 'LR':
            REST[n + k] = [mir(p) for p in a] if k == 'R' else a
            tube('leg' + n + k, [a[0], a[0].lerp(a[1], .5), a[0].lerp(a[1], .9), a[1], a[1].lerp(a[2], .5), a[2], a[2].lerp(a[3], .1), a[2].lerp(a[3], .6), a[3]], [.045, .038, .036, .042, .032, .034, .028, .018, .003], shellp, 9, only='F')
    CR = [p.copy() for p in CH]; HR = {k: P3(*p) for k, p in HAND.items()}; TOP = [k for k in PARTS if k in ('body', 'belly', 'gate') or k.startswith(('eye', 'plank'))]
    ACTS = {'idle': 6, 'run': 12, 'attack': 10, 'slam': 10, 'hit': 3, 'death': 8}; LOW = P3(cx, 560 if not bare else 470, 740)
    def move(act, t):
        w = sin(tau * t); M = Matrix(); foot = {k: Vector() for k in REST}; fall = 0; R = Vector(); L = Vector(); rr = 0; lr = 0; taut = 0
        if act == 'idle': M = Matrix.Translation((0, 0, .010 * w)) @ about(LOW, rx(.02 * w)); R.z = .012 * w; lr = .08 * w
        if act == 'run':
            for k, ph in (('FL', 0), ('MR', .06), ('BL', .12), ('FR', .5), ('ML', .56), ('BR', .62)): foot[k] = step(t + ph, .24, .09)
            M = Matrix.Translation((.012 * w, 0, .016 * abs(sin(tau * t)))) @ about(LOW, ry(.045 * w) @ rx(.03)); R = Vector((0, .02 * w, .04 + .02 * w)); L.z = .03
        if act == 'attack':  # reaches back with the big claw and snaps it shut in front
            q = key(t, (0, 0), (.45, 1), (.6, -1), (.8, -.8), (1, 0)); M = about(LOW, rz(-.22 * q) @ rx(-.06 * q)); R = Vector((-.10 * max(0, q) + .16 * max(0, -q), .12 * max(0, q) - .22 * max(0, -q), .16 * max(0, q) + .10 * max(0, -q))); rr = .9 * q; taut = max(0, -q); L = Vector((0, -.08 * max(0, -q), .04))
        if act == 'slam':  # rears up with the whole gate and lets it fall
            q = key(t, (0, 0), (.48, 1), (.6, -1), (.85, -.8), (1, 0)); M = Matrix.Translation((0, .05 * q, .05 * max(0, q) - .10 * max(0, -q))) @ about(LOW, rx(-.42 * max(0, q) + .50 * max(0, -q))); R = Vector((0, -.05 * q, .22 * max(0, q) - .02 * max(0, -q))); L = Vector((0, 0, .14 * max(0, q))); rr = -.5 * max(0, q)
            for k in ('FL', 'FR'): foot[k] = Vector((0, -.06 * max(0, q), .15 * max(0, q)))
        if act == 'hit': q = sin(pi * min(1, t * 1.4 + .3)); M = Matrix.Translation((0, .035 * q, -.03 * q)) @ about(LOW, rx(-.10 * q) @ ry(.05 * q)); R.z = .03 * q
        if act == 'death': fall = key(t, (0, 0), (.25, .15), (.7, 1), (1, 1)); M = Matrix.Translation((0, .03 * fall, -(.20 if not bare else .15) * fall)) @ about(LOW, rx(.10 * fall) @ ry(.20 * fall)); R = Vector((-.10, -.08, -.02)) * fall; L = Vector((.06, -.08, -.10)) * fall; rr = -.35 * fall
        for k in TOP: PARTS[k].matrix_world = M
        for k, off, rot in (('R', R, rr), ('L', L, lr)):
            a = [M @ p for p in ARM[k][:2]] + [ARM[k][2] + off, ARM[k][3] + off]; a[1] = a[1].lerp((a[0] + a[2]) / 2 + Vector((0, 0, .05)), .5); a[2] = a[2].lerp((a[1] + a[3]) / 2, .3); bend('arm' + k, curve(a, 4)); PARTS['claw' if k == 'R' else 'small'].matrix_world = Matrix.Translation(off) @ about(HR[k], rz(rot * .5) @ rx(rot * .6))
        root = PARTS['small'].matrix_world @ CR[0]; pts = []
        for i, p in enumerate(CR):
            h_ = root + (p - CR[0]) + Vector((.015 * i / 6 * sin(tau * t + i * .2), 0, 0)); h_.z = max(.02, h_.z)
            if h_.z <= .021: h_.y -= .02 * i / 6
            pts.append(h_.lerp(root + Vector((0, -.045 * i, -.012 * i)), taut) if taut else h_)
        bend('chain', pts)
        for k, a in REST.items():
            hip = M @ a[0]; f = a[3] + foot[k]; sd = 1 if k[1] == 'L' else -1
            if fall: f = a[3].lerp(Vector((a[3].x * 1.35, a[3].y * 1.15, .015)), fall)
            ank = f + (a[2] - a[3]) * (1 - .45 * fall); kn = knee(hip, ank, (a[1] - a[0]).length, (a[2] - a[1]).length, Vector((sd * .8, 0, .8)))
            bend('leg' + k, [hip, hip.lerp(kn, .5), hip.lerp(kn, .9), kn, kn.lerp(ank, .5), ank, ank.lerp(f, .1), ank.lerp(f, .6), f])

if name == 'panback':
    fur = paint(.85, .15, .9, 1.02); horn = paint(.4, .5, .3, 1.25)
    loft('body', [(265, 172, 230, 775, 865), (292, 122, 262, 690, 948), (335, 80, 296, 600, 1005), (390, 34, 322, 525, 1068), (450, 14, 352, 505, 1084), (515, 16, 350, 520, 1086), (575, 30, 334, 560, 1078), (635, 54, 312, 600, 1062), (680, 84, 284, 640, 1030), (706, 120, 248, 700, 960)], fur, power=2.7, crust=.016, sub=4, seg=36)
    along('head', [(660, 420, 690, 128), (600, 396, 672, 126), (545, 405, 652, 108), (500, 440, 644, 86), (455, 516, 640, 62), (420, 566, 640, 48), (398, 584, 638, 44), (388, 594, 630, 38)], fur, power=2.3)
    for s, m in (('R', 1), ('L', -1)):
        X = lambda px: FIG['f'] + (px - FIG['f']) * m
        tube('ear' + s, [front(X(118), 455, side(565)), front(X(108), 420, side(560)), front(X(95), 388, side(562))], [.032, .028, .003], fur, 8, only='F')
        tube('tusk' + s, curve([front(X(142), 594, side(476)), front(X(100), 600, side(505)), front(X(70), 565, side(545)), front(X(70), 510, side(560)), front(X(96), 470, side(548))], 4), [.026, .027, .028, .028, .028, .028, .027, .026, .025, .023, .021, .019, .016, .013, .009, .005, .002], horn, 8, only='F')
        for n, sx_, ex in (('F', 655, 640), ('B', 1000, 1018)): tube(f'leg{n}{s}', [front(X(108), 630, side(sx_)), front(X(108), 690, side(sx_)), front(X(108), 735, side(ex)), front(X(108), 752, side(ex)), front(X(106), 770, side(ex - 6))], [.062, .046, .032, .036, .040], fur, 10, only='F')
    tube('tail', curve([front(184, 545, side(1066)), front(190, 575, side(1092)), front(180, 610, side(1112)), front(186, 650, side(1108))], 3), [.014] * 4 + [.012] * 3 + [.012, .013, .004], fur, 6, only='S')
    LR = {k: [v.co.copy() for v in PARTS[k].data.vertices] for k in PARTS}; HR = {f'leg{n}{s}': (front(FIG['f'] + (108 - FIG['f']) * m, 630, side(655 if n == 'F' else 1000)), front(FIG['f'] + (108 - FIG['f']) * m, 770, side(640 if n == 'F' else 1018))) for n in 'FB' for s, m in (('R', 1), ('L', -1))}
    def move(act, t):
        w = sin(tau * t); M = Matrix(); H = Matrix(); foot = {k: Vector() for k in HR}; fall = 0; tail = .3 * w
        if act == 'idle': M = Matrix.Translation((0, 0, .008 * w)); H = rx(.05 * w)
        if act == 'run':
            for k, p in (('legFR', 0), ('legBL', .08), ('legFL', .5), ('legBR', .58)): foot[k] = step(t + p, .26, .09)
            M = Matrix.Translation((0, 0, .028 * abs(cos(tau * t)))) @ rx(.05 * sin(tau * t * 2)); H = rx(-.07 * sin(tau * t * 2 + .8)); tail = .7 * w
        if act == 'attack':  # digs two furrows, then throws its head up
            dig = key(t, (0, 0), (.15, 1), (.27, .55), (.4, 1), (.5, 1), (.62, -.9), (.8, -.6), (1, 0)); push = key(t, (0, 0), (.45, .06), (.62, -.14), (1, 0)); M = Matrix.Translation((0, push, -.03 * max(0, dig))) @ about((0, .1, .3), rx(.16 * dig)); H = rx(.42 * dig) @ rz(.12 * sin(t * 30) * max(0, dig))
        if act == 'hit': q = sin(pi * min(1, t * 1.4 + .3)); M = Matrix.Translation((0, .05 * q, 0)) @ rx(-.1 * q); H = rz(.3 * q)
        if act == 'death': fall = key(t, (0, 0), (.2, .08), (.75, 1), (1, 1)); M = Matrix.Translation((.1 * fall, 0, -.02 * fall)) @ about((0, 0, .15), ry(1.42 * fall)); H = rx(.25 * fall)
        PARTS['body'].matrix_world = M; HM = M @ about((0, side(620), .22), H); tail_ = M @ about((0, side(1066), .22), rz(tail) @ rx(-.3 * (act == 'run')))
        for k in ('head', 'earR', 'earL', 'tuskR', 'tuskL'): PARTS[k].matrix_world = HM
        PARTS['tail'].matrix_world = tail_
        for k, (hip, ft) in HR.items():
            f = ft + foot[k]
            if fall: PARTS[k].matrix_world = M @ about(hip, rx((.5 if k[3] == 'F' else -.5) * fall)); continue
            hp = M @ hip; o = PARTS[k]; o.matrix_world = Matrix(); d0 = hip - ft; d1 = hp - f
            for v, p in zip(o.data.vertices, LR[k]): q = max(0, min(1, (p.z - ft.z) / d0.z)); v.co = p + foot[k].lerp(hp - hip, q)
            o.data.update()

if name == 'needlewife':
    feather = paint(.85, .2, .9, 1.35); skin = paint(.5, .4, .6, 1.35); steel = paint(.3, .8, .2, 1.4)
    loft('body', [(268, 192, 256, 690, 760), (300, 150, 300, 672, 815), (350, 122, 328, 668, 868), (420, 100, 348, 690, 910), (500, 90, 358, 722, 944), (570, 96, 352, 756, 962), (640, 112, 336, 800, 975), (700, 140, 308, 858, 980), (745, 180, 268, 905, 972)], feather, power=2.1, sub=4)
    NECK = [(224, 320, 705), (224, 262, 700), (224, 210, 722), (224, 158, 744), (224, 112, 742), (224, 88, 712)]; tube('neck', curve([front(a, b, side(c)) for a, b, c in NECK], 4), [.062, .056, .05, .045, .040, .037, .035, .033, .031, .030, .030, .030, .030, .031, .032, .034, .036, .038, .04, .04, .036], feather, 12, only='S')
    along('head', [(770, 70, 104, 14), (740, 46, 122, 32), (700, 46, 124, 35), (665, 66, 122, 28), (640, 88, 122, 16)], feather, only='S'); tube('beak', [front(224, 104, side(662)), front(224, 128, side(610)), front(224, 172, side(515)), front(224, 236, side(384))], [.022, .015, .009, .001], steel, 8, only='S')
    for i, (ex, ey) in enumerate(((915, 105), (880, 48), (862, 142), (852, 172), (800, 14))): tube(f'crest{i}', curve([front(224 + (i - 2) * 9, 62 + i * 3, side(742)), front(224 + (i - 2) * 20, (62 + ey) / 2 - 10, side((742 + ex) / 2)), front(224 + (i - 2) * 34, ey, side(ex))], 3), [.012, .013, .013, .011, .009, .006, .002], feather, 5, only='S')
    V, F = [], []; n1, n2 = 14, 18
    for i in range(n1 + 1):
        for j in range(n2): a, b = pi * i / n1, tau * j / n2; V.append(front(224, 196, side(645)) + Vector((.043 * sin(a) * cos(b), .058 * sin(a) * sin(b), .078 * cos(a))))
    for i in range(n1):
        for j in range(n2): F.append((i * n2 + j, (i + 1) * n2 + j, (i + 1) * n2 + (j + 1) % n2, i * n2 + (j + 1) % n2))
    make('throat', V, F, skin, only='S')
    LEG = {'R': (181, 560, 778), 'L': (264, 560, 778)}
    for s, m in (('R', 1), ('L', -1)):
        X = lambda px: 224 + (px - 224) * m; a = [front(X(181), 540, side(780)), front(X(180), 675, side(792)), front(X(166), 905, side(776))]
        tube('shin' + s, [a[0], a[0].lerp(a[1], .85), a[1], a[1].lerp(a[2], .1), a[1].lerp(a[2], .9), a[2]], [.017, .013, .018, .012, .012, .017], skin, 8, only='F')
        for i, (tx, ty, ts) in enumerate(((66, 965, 650), (110, 990, 640), (208, 975, 690), (150, 950, 870))): tube(f'toe{i}{s}', [front(X(166), 915, side(770)), front(X((166 + tx) / 2), 942, side((770 + ts) / 2)), front(X(tx), ty, side(ts))], [.015, .012, .003], skin, 6, only='F')
    LEGR = {s: [v.copy() for v in (front(224 + (181 - 224) * m, 540, side(780)), front(224 + (180 - 224) * m, 675, side(792)), front(224 + (166 - 224) * m, 905, side(776)))] for s, m in (('R', 1), ('L', -1))}
    HEAD = ['head', 'beak', 'throat'] + [f'crest{i}' for i in range(5)]
    def move(act, t):
        w = sin(tau * t); M = Matrix(); H = Matrix(); foot = {'R': Vector(), 'L': Vector()}; puff = 1 + .05 * w; fall = 0; nk = 0
        if act == 'idle': M = Matrix.Translation((0, 0, .008 * w)); nk = .02 * w; H = rx(.05 * w)
        if act == 'run':
            foot['R'] = step(t, .42, .16); foot['L'] = step(t + .5, .42, .16); M = Matrix.Translation((0, 0, .03 * abs(sin(tau * t)) - .02)) @ rx(.08); nk = -.05 * cos(tau * 2 * t); H = rx(-.05)
        if act == 'attack': b = key(t, (0, 0), (.45, 1), (.55, 1), (.63, -1), (.8, -.6), (1, 0)); puff = key(t, (0, 1), (.48, 1.55), (.56, 1.6), (.64, .75), (1, 1)); nk = .10 * b; H = rx(-.2 * max(0, b) + .28 * max(0, -b)); M = Matrix.Translation((0, .03 * b, 0)) @ about((0, 0, .45), rx(.12 * -b))
        if act == 'hit': q = sin(pi * min(1, t * 1.4 + .3)); M = Matrix.Translation((0, .05 * q, -.02 * q)) @ about((0, 0, .4), rx(-.2 * q)); nk = .06 * q
        if act == 'death': fall = key(t, (0, 0), (.2, .1), (.75, 1), (1, 1)); M = Matrix.Translation((0, .06 * fall, -.36 * fall)) @ about((0, 0, .45), ry(1.25 * fall)); nk = -.1 * fall
        PARTS['body'].matrix_world = M; c = [front(a, b, side(d)) for a, b, d in NECK]; n = len(c) - 1; P = []
        for i, p in enumerate(c): k = i / n; q = p + Vector((0, nk * k * k + nk * .4 * sin(pi * k), 0)); q = M @ q; q.z = max(.04, q.z) if fall else q.z; P.append(q)
        bend('neck', curve(P, 4)); T = Matrix.Translation(P[-1] - M @ c[-1]) @ M @ about(c[-1], H)
        for k in HEAD: PARTS[k].matrix_world = T
        ce = front(224, 165, side(665)); PARTS['throat'].matrix_world = T @ about(ce, Matrix.Diagonal((puff, puff, .5 + .5 * puff, 1)))
        for s in 'RL':
            a = LEGR[s]; hip = M @ a[0]; f = a[2] + foot[s]
            if fall: f = a[2].lerp(Vector((a[2].x + .30 * fall, .24 if s == 'R' else .1, .04 + .05 * (s == 'R'))), fall)
            kn = knee(hip, f, (a[1] - a[0]).length, (a[2] - a[1]).length, Vector((0, 1, 0))); bend('shin' + s, [hip, hip.lerp(kn, .85), kn, kn.lerp(f, .1), kn.lerp(f, .9), f])
            for i in range(4): PARTS[f'toe{i}{s}'].matrix_world = Matrix.Translation(f - a[2]) @ about(a[2], rx(-.5 * min(1, foot[s].z / .1)) if foot[s].z > 0 else ry(.9 * fall))

if name == 'underwing':
    src = Image.open(ART + 'underwing.webp').convert('RGB'); G = 9; cells = {}
    inside = lambda x, y: 0 <= x < 735 and 0 <= y < 1024 and max(abs(c - g_) for c, g_ in zip(src.getpixel((int(x), int(y))), (128, 128, 128))) > 14
    solid = lambda x, y: sum(inside(x + a, y + b) for a in (-3, 0, 3) for b in (-3, 0, 3)) >= 3
    nx, ny = 745 // G + 1, 640 // G + 1; on = {(i, j) for i in range(nx) for j in range(ny) if solid(i * G, j * G)}
    for i in range(1, nx):  # holes in the pale middle belong to the body
        pass
    for j in range(ny):
        xs = [i for i in range(nx) if (i, j) in on]
        if xs:
            for i in range(min(xs), max(xs) + 1): on.add((i, j))
    dist = {}; edge = [c for c in on if any((c[0] + a, c[1] + b) not in on for a, b in ((1, 0), (-1, 0), (0, 1), (0, -1)))]; todo = [(c, 0) for c in edge]
    while todo:
        nxt = []
        for c, d in todo:
            if c in dist: continue
            dist[c] = d; nxt += [((c[0] + a, c[1] + b), d + 1) for a, b in ((1, 0), (-1, 0), (0, 1), (0, -1)) if (c[0] + a, c[1] + b) in on and (c[0] + a, c[1] + b) not in dist]
        todo = nxt
    V, F, ID = [], [], {}
    for c in on:
        x = (c[0] * G - 374) * PX; y = (c[1] * G - 330) * PX; th = min(.055, .0085 * dist[c] ** .8) * (1 + 1.2 * math.exp(-(x / .07) ** 2)); ID[c] = len(V); V.append(Vector((x, y, th))); V.append(Vector((x, y, -th * .6)))
    for (i, j) in on:
        q = [(i, j), (i + 1, j), (i + 1, j + 1), (i, j + 1)]
        if all(k in on for k in q): a = [ID[k] for k in q]; F.append(tuple(a[::-1])); F.append(tuple(v + 1 for v in a))
    top = paint(.35, .5, .4, .98); me = bpy.data.meshes.new('ray'); me.from_pydata(V, [], F); o = bpy.data.objects.new('ray', me); sc.collection.objects.link(o); me.materials.append(top); PARTS['ray'] = o
    for k in 'FBS':
        uv = me.uv_layers.new(name=k)
        for l in me.loops: p = me.vertices[l.vertex_index].co; uv.data[l.index].uv = (((374 if k != 'B' else 1156) + p.x / PX) / 1536, 1 - (330 + p.y / PX) / 1024)
    c = me.color_attributes.new('W', 'FLOAT_COLOR', 'POINT')
    for i in range(len(V)): c.data[i].color = (0, i % 2, 0, 1)
    for p in me.polygons: p.use_smooth = True
    R0 = [v.copy() for v in V]; tail = [Vector((0, .27 + .055 * i, 0)) for i in range(9)]; FIG['s'] = 0
    tube('tail', tail, [.014, .013, .012, .011, .009, .008, .006, .004, .002], top, 8, only='F')
    for uvk in 'FBS':
        for l in PARTS['tail'].data.loops: p = PARTS['tail'].data.vertices[l.vertex_index].co; PARTS['tail'].data.uv_layers[uvk].data[l.index].uv = ((374 + p.x / PX) / 1536, 1 - min(1000, 330 + p.y / PX) / 1024)
    ACTS = {'idle': 8, 'run': 12, 'attack': 10, 'hit': 3, 'death': 8}
    def move(act, t):
        amp, ph, lift, pitch, roll, fold = .10, t, .30, 0, 0, 0
        if act == 'idle': lift += .015 * sin(tau * t)
        if act == 'run': amp = .17; pitch = .08
        if act == 'attack': lift = key(t, (0, .06), (.35, .02), (.55, .62), (.75, .42), (1, .3)); pitch = key(t, (0, 0), (.35, .3), (.52, -1.0), (.75, .25), (1, 0)); fold = key(t, (0, .4), (.35, 1), (.55, 0), (1, 0)); amp = .12
        if act == 'hit': q = sin(pi * min(1, t * 1.4 + .3)); pitch = -.35 * q; roll = .3 * q
        if act == 'death': q = key(t, (0, 0), (.6, 1), (1, 1)); lift = lerp(.3, .045, q); roll = 2.9 * key(t, (0, 0), (.65, 1), (1, 1)); amp = .10 * (1 - q)
        M = Matrix.Translation((0, 0, lift)) @ rx(pitch) @ ry(roll); o.matrix_world = M; PARTS['tail'].matrix_world = M
        for v, p in zip(me.vertices, R0):
            a = abs(p.x) / .36; v.co = p + Vector((-p.x * .35 * fold, 0, amp * a ** 1.5 * sin(tau * ph - a * 1.3 - p.y * 1.6) + .20 * fold * a ** 1.4))
        me.update(); bend('tail', [p + Vector((.03 * i / 8 * sin(tau * ph - i * .7), 0, .02 * i / 8 * sin(tau * ph - i * .5))) for i, p in enumerate(tail)])

if FOUNDRY: exec(open(os.path.join(os.path.dirname(os.path.abspath(__file__)), 'bells.py')).read())

h = FIG['h']; zoom = FIG['zoom']; el = math.radians(34.06); cam = bpy.data.cameras.new('c'); cam.type = 'ORTHO'; cam.ortho_scale = h * zoom; co = bpy.data.objects.new('c', cam); sc.collection.objects.link(co); sc.camera = co
co.location = (0, -20 * h * cos(el), 20 * h * sin(el) + h * .42); co.rotation_euler = (pi / 2 - el, 0, 0); cam.clip_end = 100 * h
def sun(rot, e, c, ang): l = bpy.data.lights.new('s', 'SUN'); l.energy = e; l.color = c; l.angle = ang; o_ = bpy.data.objects.new('s', l); o_.rotation_euler = [math.radians(r) for r in rot]; sc.collection.objects.link(o_)
if FOUNDRY: sun((50, 0, -42), 3.4, (1, .95, .92), .12); sun((-62, 0, 200), 2.3, (.5, .68, 1), .1); sun((128, 0, 28), 1.0, (1, .55, .25), 1)
else:
    # the sun of the white mountain from the upper left, cold sky along the back edge, white floor from below
    sun((48, 0, -42), 3.1, (1, .92, .78), .12); sun((-62, 0, 200), 2.4, (.6, .78, 1), .1); sun((150, 0, 20), .6, (.75, .92, 1), 1)
w = bpy.data.worlds.new('w'); sc.world = w; w.use_nodes = True; bg = w.node_tree.nodes['Background']; bg.inputs[0].default_value = (.38, .42, .52, 1) if FOUNDRY else (.5, .6, .7, 1); bg.inputs[1].default_value = .42
r = sc.render; r.engine = 'CYCLES'; cy = sc.cycles; cy.samples = int(os.environ.get('SAMPLES', 20)); cy.use_denoising = False; cy.device = 'CPU'; cy.max_bounces = 2; r.film_transparent = True; r.use_persistent_data = False; sc.view_settings.view_transform = 'Standard'; r.image_settings.file_format = 'PNG'; r.image_settings.color_mode = 'RGBA'
src_ = list(PARTS.values()); G = 3; cell = h * zoom; twins = []
for d in range(8):
    twins.append([(o_, o_.copy()) for o_ in src_])
    for _, q in twins[-1]: sc.collection.objects.link(q)
for o_ in src_: o_.hide_render = True
cam.ortho_scale = cell * G; r.resolution_x = r.resolution_y = size * G; t0 = time.time(); n = 0; pick = os.environ.get('PICK'); pick = pick and [p.split(':') for p in pick.split(',')]; tmpf = os.path.join(out, 'all.png')
for act, nf in ACTS.items():
    for f in range(nf):
        if pick and not any(p[0] == act and int(p[2]) == f for p in pick): continue
        move(act, f / (nf - 1 if act in ('attack', 'death', 'hit') else nf)); bpy.context.view_layer.update()
        for d in range(8):
            P = Matrix.Translation(((d % G - 1) * cell, (1 - d // G) * cell / sin(el), 0)) @ rz(tau * d / 8)
            for o_, q in twins[d]: q.matrix_world = P @ o_.matrix_world
        r.filepath = tmpf; bpy.ops.render.render(write_still=True); im = Image.open(tmpf); im.load()
        for d in range(8):
            if pick and not any(p[0] == act and int(p[2]) == f and int(p[1]) == d for p in pick): continue
            x, y = d % G * size, d // G * size; im.crop((x, y, x + size, y + size)).save(os.path.join(out, f'{act}_{d}_{f:02d}.png')); n += 1
for f in (tmpf, tmp): os.path.exists(f) and os.remove(f)
print('FRAMES', n, 'sec', round(time.time() - t0, 1))
