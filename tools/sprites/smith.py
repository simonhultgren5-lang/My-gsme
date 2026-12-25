"""The hero as a stocky smith, built after the concept pictures in docs/from_chatgpt/hero.
Every part is a volume whose outline is read from the front picture and whose depth is read from the side picture; the pictures
themselves are laid on as paint, from the front, the left side and the back. He moves with the bones of the CC0 model: only
the turning of each bone is taken over, so his own proportions stay. All lengths are picture pixels until the last step."""
import math, os, colorsys
import numpy as np
from PIL import Image
from mathutils import Matrix, Vector

ART = os.path.join(os.path.dirname(os.path.abspath(__file__)), '../../docs/from_chatgpt/hero/')
K, CX, BX, SX, GROUND = 1 / 403, 216, 897, 548, 883   # metres per pixel, middle of the front, back and side view, soles
flip = lambda pts: [(2 * CX - x, y) for x, y in pts]
SPLIT = dict(spine=(400, 540), shoulder=(268, 320), elbow=(398, 452), hip=(555, 600), knee=(712, 764), ankle=(822, 842)); SHARE, BELT, SPREAD, HUNCH, FACE, SHINE, HOT, EMBER = .80, 486, 9, 0, 0, 1, 46, (1, 1, 1)  # where the bones meet; the hips' share; the belt; room under the arms; how far it bends forward
SETS = {1: 'start_rags', 2: 'forge_plate', 3: 'slag_warden', 4: 'white_heat'}

J = dict(hips=(216, 560, 0), chest=(216, 440, 0), neck=(216, 258, 0),
         ua=(118, 300, 6), la=(72, 425, 6), hand=(60, 520, -10), ul=(168, 570, 0), ll=(140, 738, 6), foot=(114, 835, 6))
SPINE = [(190, 236), (245, 236), (262, 262), (285, 275), (305, 300), (308, 350), (300, 440), (306, 488), (296, 560), (138, 560), (130, 488), (136, 440), (126, 350), (130, 300), (150, 275), (172, 262)]
SPINE_D = [(236, -30, 26), (262, -45, 44), (290, -62, 62), (350, -74, 66), (420, -76, 60), (488, -76, 60), (560, -66, 58)]
ARM = [(128, 262), (142, 290), (138, 330), (130, 375), (108, 435), (95, 480), (86, 524), (28, 522), (24, 480), (30, 435), (42, 400), (40, 385), (52, 335), (66, 290), (92, 266)]
ARM_D = [(262, -36, 46), (300, -46, 58), (340, -48, 56), (400, -42, 50), (435, -45, 50), (480, -48, 38), (524, -52, 14)]
FIST = [(30, 514), (86, 514), (98, 545), (92, 575), (60, 589), (30, 577), (23, 545)]
FIST_D = [(514, -56, 12), (550, -68, 14), (589, -58, 4)]
LEG = [(118, 555), (212, 555), (212, 630), (198, 700), (188, 745), (163, 760), (158, 800), (155, 815), (158, 872), (152, 883), (66, 883), (66, 850), (85, 812), (92, 765), (86, 745), (84, 710), (98, 650), (106, 590)]
LEG_D = [(555, -60, 62), (640, -58, 66), (700, -50, 66), (745, -45, 58), (760, -32, 48), (800, -32, 50), (820, -45, 50), (850, -85, 52), (883, -92, 54)]
HEADS = {1: ([(216, 124), (238, 138), (266, 170), (284, 225), (289, 240), (275, 262), (258, 280), (178, 280), (160, 262), (147, 238), (160, 215), (178, 165), (198, 138)],
             [(124, -8, 10), (140, -50, 38), (160, -64, 56), (200, -66, 60), (235, -64, 70), (280, -40, 70)]),
         2: ([(200, 136), (225, 133), (250, 148), (259, 180), (258, 215), (250, 240), (235, 254), (200, 254), (184, 240), (175, 215), (174, 180), (182, 150)],
             [(133, -15, 12), (150, -52, 32), (180, -62, 38), (215, -66, 34), (254, -62, 8)]),
         3: ([(216, 128), (238, 144), (254, 165), (260, 215), (252, 238), (235, 254), (196, 254), (180, 238), (170, 215), (174, 165), (192, 144)],
             [(128, -14, 6), (150, -52, 34), (180, -64, 40), (215, -66, 38), (254, -62, 8)])}
HEADS[4] = HEADS[2]

def inside(shape, pts):
    """Which pixels lie within an outline."""
    from PIL import ImageDraw
    im = Image.new('L', (shape[1], shape[0])); ImageDraw.Draw(im).polygon([tuple(p) for p in pts], fill=255); return np.array(im) > 0

class Paint:
    """The concept picture, with the grey taken away, cut into the paint of single parts."""
    def __init__(s, n, tmp):
        from scipy import ndimage as nd
        s.nd = nd; s.tmp = tmp; os.makedirs(tmp, exist_ok=True); s.n = n
        s.a = np.array(Image.open(ART + (SETS[n] + '.webp').replace('foes_', '../foes/').replace('folk_', '../../from_gemini/villagers/ready/')).convert('RGB')).astype(np.float32); bg = np.median(s.a[:60, :60].reshape(-1, 3), 0)
        near = (np.abs(s.a - bg).max(2) < 20); lab, _ = nd.label(near); edge = np.unique(np.concatenate([lab[0], lab[-1], lab[:, 0], lab[:, -1]])); s.fg = nd.binary_erosion(~(np.isin(lab, edge[edge > 0])), iterations=3); s.core = nd.binary_erosion(s.fg, iterations=10)
        x = s.a / 255; hi, lo = x.max(2), x.min(2); s.v = hi; s.s = (hi - lo) / np.maximum(hi, 1e-4)
        r, g, b = x[..., 0], x[..., 1], x[..., 2]; s.h = np.where(hi == r, 60 * (g - b) / np.maximum(hi - lo, 1e-4), 90)
        hot = (s.h > 2) & (s.h < HOT) & (s.v > .82) & (s.s > .62) | (s.h > 15) & (s.h < 62) & (s.v > .97) & (s.s > .3)
        s.glow = nd.gaussian_filter(hot.astype(np.float32), 1.0); s.count = 0
    def cut(s, pts, mask=None, alpha=False, box=None, shift=0):
        """Paint within an outline, spread outwards so that nothing grey can show. Returns the box and two files."""
        m = inside(s.fg.shape, pts) & (s.fg if alpha else s.core)
        if mask is not None: m &= mask
        xs, ys = [p[0] for p in pts], [p[1] for p in pts]; x0, x1, y0, y1 = box or (int(min(xs)) - 8, int(max(xs)) + 8, int(min(ys)) - 8, int(max(ys)) + 8)
        x0, y0, x1, y1 = max(0, x0), max(0, y0), min(1536, x1), min(1024, y1)
        idx = s.nd.distance_transform_edt(~m, return_distances=False, return_indices=True); f = s.a[idx[0], idx[1]][y0:y1, x0:x1]; gl = s.glow[idx[0], idx[1]][y0:y1, x0:x1]
        x0 -= shift; x1 -= shift; s.count += 1; a, b = (f'{s.tmp}/{s.n}_{s.count}{k}.png' for k in 'ab'); im = Image.fromarray(f.astype(np.uint8))
        if alpha: im.putalpha(Image.fromarray((s.nd.binary_closing(m, iterations=2)[y0:y1, x0:x1] * 255).astype(np.uint8)))
        im.save(a); Image.fromarray((f * np.clip(gl, 0, 1)[..., None] * EMBER).astype(np.uint8)).save(b); return (x0, y0, x1, y1), a, b

def build(bpy, sc, arm, C, lin, piv):
    beast = C.get('beast'); folk = False
    if beast:  # a creature after its own picture: same bones, other measures
        import beasts, people; folk = beast in people.SHAPES; q = (people if folk else beasts).SHAPES[beast]; globals().update(q['measure']); SETS[0] = ('folk_' if folk else 'foes_') + beast
    n = C.get('smith', 0); body_only = bool(C.get('weapon'))
    for o in sc.objects:
        if o.type == 'MESH': o.hide_render = True
    paint = Paint(n, C.get('tmp', '/tmp/smith')); parts = []
    A0 = arm.matrix_world.copy(); rest = {b.name: A0 @ b.matrix_local for b in arm.data.bones}; ROOT = np.array(rest['Root'].translation)
    POW = float(os.environ.get('GLOW', 2.6 if beast == 'cinder_imp' else 1.9)); LIGHT = float(os.environ.get('LIGHT', 1.9)) * SHINE
    def material(cut, alpha=False, rough=.8, metal=.0, light=1):
        box, a, b = cut; m = bpy.data.materials.new('smith'); m.use_nodes = True; nt = m.node_tree; p = nt.nodes['Principled BSDF']; t = nt.nodes.new('ShaderNodeTexImage'); t.image = bpy.data.images.load(a); t.extension = 'EXTEND'
        mul = nt.nodes.new('ShaderNodeVectorMath'); mul.operation = 'SCALE'; mul.inputs['Scale'].default_value = LIGHT * light; nt.links.new(t.outputs[0], mul.inputs[0]); nt.links.new(mul.outputs[0], p.inputs['Base Color'])
        e = nt.nodes.new('ShaderNodeTexImage'); e.image = bpy.data.images.load(b); e.extension = 'EXTEND'; nt.links.new(e.outputs[0], p.inputs['Emission Color']); p.inputs['Emission Strength'].default_value = POW; p.inputs['Specular IOR Level'].default_value = .25
        p.inputs['Roughness'].default_value = rough; p.inputs['Metallic'].default_value = metal
        if alpha: nt.links.new(t.outputs[1], p.inputs['Alpha'])
        return m
    def plain(hexa, rough=.5, metal=.6, glow=0):
        m = bpy.data.materials.new('plain'); m.use_nodes = True; p = m.node_tree.nodes['Principled BSDF']; p.inputs['Base Color'].default_value = lin(hexa); p.inputs['Roughness'].default_value = rough; p.inputs['Metallic'].default_value = metal
        if glow: p.inputs['Emission Color'].default_value = lin(hexa); p.inputs['Emission Strength'].default_value = glow
        return m
    world = lambda p: np.stack([(p[:, 0] - CX) * K, p[:, 2] * K, (GROUND - p[:, 1]) * K], 1)  # (x, picture y, depth) to metres
    def add(name, v, faces, weights, mats=None, uvs=None, pick=None, smooth=True, kind=None, bevel=0):
        """v: picture x, picture y, depth. weights: bone to a share for each corner."""
        me = bpy.data.meshes.new(name); me.from_pydata(world(v).tolist(), [], faces); o = bpy.data.objects.new(name, me); sc.collection.objects.link(o); o.parent = piv
        for m in mats: me.materials.append(m)
        me.update()
        if uvs is not None:
            lay = me.uv_layers.new(name='uv')
            for poly in me.polygons:
                k = pick(poly.normal); poly.material_index = k
                for li in poly.loop_indices: lay.data[li].uv = uvs(k, v[me.loops[li].vertex_index])
        for p in me.polygons: p.use_smooth = smooth
        if bevel: b = o.modifiers.new('b', 'BEVEL'); b.width = bevel; b.segments = 2
        parts.append(dict(o=o, v=world(v), w={b: np.asarray(x, float) for b, x in weights.items()}, kind=kind)); return o
    def spread(cuts):
        """Corner of a part to its place in the paint: 0 front, 1 back, 2 the left side."""
        def uv(k, p):
            if k == 3: (x0, y0, x1, y1), _, _ = cuts[0]; return ((p[0] - x0) / (x1 - x0), .45 - p[2] / (y1 - y0) * .55)
            (x0, y0, x1, y1), _, _ = cuts[k]; x = p[0] if k == 0 else BX - (p[0] - CX) if k == 1 else SX + p[2]
            return ((x - x0) / (x1 - x0), 1 - (p[1] - y0) / (y1 - y0))
        return uv
    def cuts_for(pts, depth, front=None, back=None, side=None, use_side=True, mask=None, far=0, afar=0):
        if folk:  # the paint covers the whole part, also where only a piece of the picture is used
            xs, ys = zip(*pts); y0, y1 = int(min(ys)) - 8, int(max(ys)) + 8; f, b = min(d[1] for d in depth), max(d[2] for d in depth); w = lambda a, b: (int(a) - 12, int(b) + 12, y0, y1); bk = [(BX - (x - CX), y) for x, y in pts]
            out = [paint.cut(front or pts, mask, box=w(min(xs), max(xs))), paint.cut(back or bk, mask, box=w(BX - (max(xs) - CX) + far, BX - (min(xs) - CX) + far), shift=far)]
            return out + ([paint.cut(side or [(SX + f, y) for y, f, b in depth] + [(SX + b, y) for y, f, b in reversed(depth)], mask, box=w(SX + f + afar, SX + b + afar), shift=afar)] if use_side else [])
        out = [paint.cut(front or pts, mask), paint.cut(back or [(BX - (x - CX), y) for x, y in (front or pts)], mask)]
        if use_side: out.append(paint.cut(side or [(SX + f, y) for y, f, b in depth] + [(SX + b, y) for y, f, b in reversed(depth)], mask))
        return out
    def loft(name, pts, depth, weights, front=None, back=None, side=None, use_side=True, rows=26, seg=22, power=2.3, flat=False, rough=.8, metal=0, noise=0, light=1, grow=1, mask=None, top=False, far=0, afar=0):
        ys = [p[1] for p in pts]; lo, hi = min(ys), max(ys); v = []; faces = []; t = np.linspace(0, 1, rows); t = .5 - .5 * np.cos(np.pi * (t * .92 + .04)) if not flat else t * .96 + .02
        dy, df, db = (np.array(c, float) for c in zip(*depth)); rng = np.random.default_rng(len(name) * 7 + n)
        for y in lo + (hi - lo) * t:
            xs = []
            for (xa, ya), (xb, yb) in zip(pts, pts[1:] + pts[:1]):
                if (ya <= y) != (yb <= y): xs.append(xa + (xb - xa) * (y - ya) / (yb - ya))
            l, r = min(xs), max(xs); f, b = np.interp(y, dy, df), np.interp(y, dy, db)
            for i in range(seg):
                a = math.tau * i / seg; c, s = math.cos(a), math.sin(a); c, s = (math.copysign(abs(q) ** (2 / power), q) for q in (c, s)); e = 1 + (rng.random() - .5) * noise
                v.append(((l + r) / 2 + (r - l) / 2 * c * e * grow, y, (f + b) / 2 + (b - f) / 2 * s * e * grow))
        for a in range(rows - 1):
            for i in range(seg): j = (i + 1) % seg; faces.append((a * seg + i, a * seg + j, (a + 1) * seg + j, (a + 1) * seg + i))
        faces += [tuple(reversed(range(seg))), tuple(range((rows - 1) * seg, rows * seg))]; v = np.array(v); c = cuts_for(pts, depth, front, back, side, use_side, mask, far, afar)
        def pick(no): return 3 if top and no.z > .62 else 2 if use_side and abs(no.x) > .72 else 0 if no.y < 0 else 1
        fix(v, faces); return add(name, v, faces, weights(v), [material(k, rough=rough, metal=metal, light=light) for k in (c + [c[0]] if top else c)], spread(c), pick, smooth=not flat)
    def fix(v, faces):
        """All faces must look outwards."""
        w = world(v); mid = w.mean(0); score = 0
        for f in faces[:: max(1, len(faces) // 60)]:
            p = w[list(f)]; no = np.cross(p[1] - p[0], p[2] - p[0]); score += np.sign(np.dot(no, p.mean(0) - mid))
        if score < 0: faces[:] = [tuple(reversed(f)) for f in faces]
    ramp = lambda y, a, b: np.clip((y - a) / (b - a), 0, 1)
    only = lambda bone: (lambda v: {bone: np.ones(len(v))})
    def spine(v): k = ramp(v[:, 1], *SPLIT['spine']); return {'chest': 1 - k, 'hips': k}
    def limb(s):
        def f(v): up = .4 * (1 - ramp(v[:, 1], *SPLIT['shoulder'])); k = ramp(v[:, 1], *SPLIT['elbow']); return {'chest': up, 'ua' + s: (1 - k) * (1 - up), 'la' + s: k * (1 - up)}
        return f
    def leg(s):
        def f(v): h = .5 * (1 - ramp(v[:, 1], *SPLIT['hip'])); k = ramp(v[:, 1], *SPLIT['knee']); q = ramp(v[:, 1], *SPLIT['ankle']); return {'hips': h, 'ul' + s: (1 - k) * (1 - h), 'll' + s: k * (1 - q), 'foot' + s: k * q}
        return f
    covered = {1: 'L'}.get(n, 'LR')
    cloth = (paint.s > .45) & ((paint.h > 30) & (paint.h < 60) if n == 1 else (paint.h < 11.5)) & (paint.v > .2); cloth |= (paint.glow > .3) & (np.arange(1024)[:, None] > 640) & (n > 2); cloth = paint.nd.binary_closing(cloth, iterations=3); lab, k = paint.nd.label(cloth); cloth = np.isin(lab, 1 + np.flatnonzero(np.bincount(lab.ravel())[1:] > 900))
    loft.SX = SX
    if beast: q['make'](loft, flip, only, spine, limb, leg)
    # --- the body ---
    if not beast:
        loft('body', SPINE, SPINE_D, spine, front=SPINE[:8] + SPINE[10:], use_side=False, rows=30, seg=28, power=2.7)
        for s, m in (('R', lambda p: p), ('L', flip)):
            cov = s in covered; low = [(x, max(y, 372 if n == 3 else 352)) for x, y in ARM] if cov else ARM
            loft('arm' + s, m(ARM), ARM_D, limb(s), front=m(low), side=[(SX + f, max(y, 378)) for y, f, b in ARM_D] + [(SX + b - 8, max(y, 378)) for y, f, b in reversed(ARM_D)], rows=28, seg=18, grow=1.02, mask=~cloth, light=.8)
            loft('fist' + s, m(FIST), FIST_D, only('hand' + s), rows=12, seg=14, power=2.5, light=.8)
            legf = m([(x, max(y, 772 if n == 3 else 704)) for x, y in LEG]); legs_ = [(SX + f, max(y, 772 if n == 3 else 715)) for y, f, b in LEG_D] + [(SX + b - 14, max(y, 772 if n == 3 else 715)) for y, f, b in reversed(LEG_D)]
            loft('leg' + s, m(LEG), LEG_D, leg(s), front=legf, side=legs_, rows=34, seg=18)
        h, hd = HEADS[n]; loft('head', h, hd, only('head'), rows=22, seg=22, power=2.4, grow=1.06)
    def tube(name, path, radii, bone, mat, seg=9):
        """A bent horn or a chain: rings along a path of (x, y, depth)."""
        v, faces = [], []; P = np.array(path, float)
        for i, (p, r) in enumerate(zip(P, radii)):
            d = P[min(i + 1, len(P) - 1)] - P[max(i - 1, 0)]; d /= np.linalg.norm(d); a = np.cross(d, (0, 0, 1.)); a = a / np.linalg.norm(a) if np.linalg.norm(a) > .1 else np.array((1., 0, 0)); b = np.cross(d, a)
            v += [p + r * (math.cos(q) * a + math.sin(q) * b) for q in (math.tau * k / seg for k in range(seg))]
        for a in range(len(P) - 1):
            for i in range(seg): j = (i + 1) % seg; faces.append((a * seg + i, a * seg + j, (a + 1) * seg + j, (a + 1) * seg + i))
        v = np.array(v); add(name, v, faces, {bone: np.ones(len(v))}, [mat]); parts[-1]['o'].data.update()
    def slab(name, x0, x1, y0, y1, d0, d1, bone, mat, bevel=.008, c=None):
        v = np.array([(x, y, d) for x in (x0, x1) for y in (y0, y1) for d in (d0, d1)], float); f = [(0, 1, 3, 2), (4, 6, 7, 5), (0, 4, 5, 1), (2, 3, 7, 6), (0, 2, 6, 4), (1, 5, 7, 3)]; fix(v, f); add(name, v, f, {bone: np.ones(8)}, [mat], bevel=bevel, uvs=c and spread([c]), pick=lambda no: 0)
    # --- what each armour adds ---
    HELD = []; q0 = q if beast else {}
    if beast:
        def hold(box, size, grip, thick, bone, spot, B, neck=1., glow=2, shine=1.5):
            em = bpy.data.objects.new('held', None); sc.collection.objects.link(em); weapon(bpy, sc, lin, 0, em, cut=paint_cut(paint, box), size=size, grip=grip, thick=thick, neck=neck, shine=shine); B = np.array(B, float); HELD.append((em, bone, spot, B / np.linalg.norm(B, axis=0)))
        q['extras'](dict(hold=hold, loft=loft, tube=tube, slab=slab, flip=flip, only=only, plain=plain, paint=paint, material=material, parts=parts, CX=CX, BX=BX, SX=SX))
    if not body_only and not beast:
        if n == 1:
            P = [(286, 240), (298, 237), (340, 250), (366, 292), (376, 333), (350, 334), (318, 320), (282, 296), (278, 262)]
            loft('pad', P, [(237, -14, 34), (262, -42, 66), (300, -52, 76), (334, -44, 72)], lambda v: {'chest': np.full(len(v), .45), 'uaL': np.full(len(v), .55)}, rows=14, seg=20, metal=.55, rough=.38, grow=1.08, top=True)
        if n in (2, 3, 4): oven = paint.cut([(196, 306), (268, 306), (268, 372), (196, 372)]); slab('oven', 190, 270, 306, 370, -92, -60, 'chest', material(oven), .01, oven)
        if n == 2:
            half = lambda b: (lambda v: {'chest': np.full(len(v), .5), b: np.full(len(v), .5)})
            loft('plate', [(78, 292), (92, 262), (118, 238), (145, 236), (158, 270), (156, 290), (118, 304), (80, 304)], [(236, -30, 40), (262, -46, 58), (304, -52, 62)], half('uaR'), rows=12, seg=20, metal=.55, rough=.38, grow=1.1, top=True)
            block = [(272, 216), (352, 226), (358, 246), (372, 258), (370, 292), (362, 326), (266, 326), (260, 280)]
            loft('anvil', block, [(214, -52, 74), (258, -52, 74), (285, -42, 64), (326, -50, 70)], half('uaL'), rows=9, seg=16, power=6, flat=True, metal=.5, rough=.5, top=True)
            tube('horn', [(350, 250, 10), (376, 252, 10), (400, 255, 9), (424, 257, 8)], [34, 27, 15, 2], 'chest', plain('7a6a66', .5, .4), 12)
            ring = [(318 + 58 * math.cos(q), 335 + 14 * math.sin(q) + 6 * (k % 2), 10 + 66 * math.sin(q)) for k, q in enumerate(np.linspace(0, math.tau, 27))]; tube('chain', ring, [7 + 3 * (k % 2) for k in range(27)], 'uaL', plain('8b8387', .35, .8), 6)
        if n == 3:
            rock = [(118, 202), (150, 212), (174, 244), (166, 288), (140, 306), (92, 324), (44, 312), (38, 288), (60, 240), (84, 214)]; rock_l = [(282, 206), (340, 212), (376, 238), (402, 268), (398, 296), (360, 322), (318, 304), (284, 296), (266, 262), (268, 226)]
            for s, p in (('R', rock), ('L', rock_l)): loft('rock' + s, p, [(202, -20, 40), (240, -60, 84), (290, -66, 96), (324, -34, 60)], (lambda b: (lambda v: {'chest': np.full(len(v), .55), b: np.full(len(v), .45)}))('ua' + s), rows=8, seg=11, power=2.6, flat=True, noise=.13, rough=.85, grow=1.08, top=True)
            for q in (1, -1): tube('ox', [(CX - 2 + q * x, y, d) for x, y, d in ((34, 168, 0), (58, 164, 0), (76, 146, -2), (78, 120, -8), (62, 94, -16), (46, 82, -20))], [15, 16, 14, 11, 7, 1.5], 'head', plain('8a7468', .6, .1))
        # --- skirt: a ring of panels under the belt, each hung on its own hinge ---
        end = {1: (735, 640, 700), 2: (730, 655, 700), 3: (705, 690, 705), 4: (735, 660, 700)}[n]; F = paint.cut([(98, 488), (336, 488), (340, 690), (296, 735), (150, 735), (95, 690)], mask=~paint.nd.binary_dilation(cloth, iterations=4)); B = paint.cut([(780, 488), (1015, 488), (1020, 705), (775, 705)], mask=~((paint.s > .55) & ((paint.h > 34) if n == 1 else (paint.h < 11.5)) & (paint.v > .2)))
        for name, a0, a1, y1 in (('front', -34, 34, end[0]), ('sideL', 30, 102, end[1]), ('sideR', -102, -30, end[1]), ('backL', 98, 183, end[2]), ('backR', -183, -98, end[2])):
            U, W = 9, 9; v = []; rng = np.random.default_rng(len(name) + n)
            for w in range(W):
                k = w / (W - 1)
                for u in range(U):
                    q = math.radians(a0 + (a1 - a0) * u / (U - 1)); y = 482 + (y1 - 482) * k - (rng.random() * 26 if w == W - 1 else 0); r = 1 + .02 * (name in ('front', 'backL', 'backR'))
                    v.append((CX + math.sin(q) * (92 + 26 * k) * r, y, -math.cos(q) * (80 + 24 * k) * r - 4))
            v = np.array(v); f = [(a * U + b, a * U + b + 1, (a + 1) * U + b + 1, (a + 1) * U + b) for a in range(W - 1) for b in range(U - 1)]
            back = name.startswith('back'); c = [F, B]; o = add('skirt_' + name, v, f, {'hips': np.ones(len(v))}, [material(k, light=1.15) for k in c], spread(c), lambda no, back=back: 1 if back else 0, kind=name); so = o.modifiers.new('s', 'SOLIDIFY'); so.thickness = .016; so.offset = 0
        if n > 1:
            ring = [(CX + 97 * math.sin(q), 486 + 5 * (k % 2) + 8 * math.cos(q), -84 * math.cos(q) - 4) for k, q in enumerate(np.linspace(0, math.tau, 41))]; tube('links', ring, [6 + 4 * (k % 2) for k in range(41)], 'hips', plain('8b8387', .35, .8), 6)
        else:
            ring = [(CX + 95 * math.sin(q), 466, -83 * math.cos(q) - 6) for q in np.linspace(0, math.tau, 33)]; tube('belt', ring, [13] * 33, 'hips', plain('4a3224', .6, 0), 8); slab('buckle', 203, 242, 448, 486, -104, -92, 'hips', plain('a8a3a0', .3, .85), .006)
        # --- cloak: two strips from the shoulders, the back stays free for the wings ---
        bottom = {1: 690, 2: 690, 3: 808, 4: 800}[n]
        for s, q in (('L', 1), ('R', -1)):
            x0, x1 = (BX - 178, BX - 40) if q > 0 else (BX + 40, BX + 178); cut = paint.cut([(x0, 250), (x1, 250), (x1, bottom), (x0, bottom)], mask=cloth, alpha=True, box=(x0, x1, 250, bottom)); U, W = 11, 17; v = []
            for w in range(W):
                k = w / (W - 1)
                for u in range(U): t = u / (U - 1); v.append((CX + q * (42 + (76 + 58 * min(1, k * 1.6)) * t), 252 + (bottom - 252) * k, 62 + 14 * math.sin(k * 2.4) - 34 * t * t))
            v = np.array(v); f = [(a * U + b, a * U + b + 1, (a + 1) * U + b + 1, (a + 1) * U + b) for a in range(W - 1) for b in range(U - 1)]
            add('cloak' + s, v, f, {'chest': np.ones(len(v))}, [material(cut, alpha=True, rough=.85, light=1.25)], lambda k, p, c=cut: spread([None, c])(1, p), lambda no: 0, kind='cloak')
    # --- moving him ---
    M3 = lambda m: np.array(m.to_3x3().normalized()); BONES = dict(hips='Hips', chest='Chest', head='Head', uaL='UpperArm.L', laL='LowerArm.L', handL='Wrist.L', uaR='UpperArm.R', laR='LowerArm.R', handR='Wrist.R', ulL='UpperLeg.L', llL='LowerLeg.L', footL='Foot.L', ulR='UpperLeg.R', llR='LowerLeg.R', footR='Foot.R')
    rest3 = {k: M3(rest[b]) for k, b in BONES.items()}; at = {}
    for k, (x, y, d) in J.items():
        if k in ('hips', 'chest', 'neck'): at['head' if k == 'neck' else k] = world(np.array([[x, y, d]]))[0]
        else: at[k + 'R'] = world(np.array([[x, y, d]]))[0]; at[k + 'L'] = at[k + 'R'] * (-1, 1, 1)
    def turn(a, b): return np.array(Vector(a).rotation_difference(Vector(b)).to_matrix())
    Q = {k: np.eye(3) for k in BONES}
    for s, q in (('L', 1), ('R', -1)):
        Q['ua' + s] = turn(at['la' + s] - at['ua' + s], (q, 0, 0)); Q['la' + s] = turn(at['hand' + s] - at['la' + s], (q, 0, 0)); Q['hand' + s] = Q['la' + s]
        Q['ul' + s] = turn(at['ll' + s] - at['ul' + s], (q * .10, 0, -1)); Q['ll' + s] = turn(at['foot' + s] - at['ll' + s], (q * .03, 0, -1))
    hips0 = np.array(rest['Hips'].translation); feet0 = min(rest['Foot.L'].translation.z, rest['Foot.R'].translation.z); LEG_SHARE = SHARE; LEAN = np.array(Matrix.Rotation(math.radians(HUNCH), 3, 'X')); state = {}
    def move(act, t):
        apart = act in ('legs', 'strike'); act = {'legs': 'run', 'strike': 'attack'}.get(act, act)  # legs that run under a body that strikes
        A = A0; pb = arm.pose.bones; pose = {k: A @ pb[b].matrix for k, b in BONES.items()}; root = np.array((A @ pb['Root'].matrix).translation) - ROOT;
        if os.environ.get('SAY'): print('ROOT', root, 'hips', np.array(pose['hips'].translation) - hips0 - root, 'turn', np.round(M3(A @ pb['Root'].matrix) @ M3(rest['Root']).T, 2).tolist())
        R = {k: M3(pose[k]) @ rest3[k].T @ Q[k] for k in BONES}
        LIFT = beast and q0.get('lift', {}).get(act)
        if LIFT:
            top, end, bow, both = LIFT; k = min(1, t / .36); w = top * k * k * (3 - 2 * k); b = -bow * .5 * k
            if t > .5: k = min(1, (t - .5) / .14); w = top + (end - top) * k * k; b = -bow * .5 + bow * 1.5 * k
            rx = lambda a: np.array(Matrix.Rotation(math.radians(a), 3, 'X'))
            for k in ('chest', 'head'): R[k] = R['hips'] @ rx(b) @ R['hips'].T @ R[k]
            for s in 'LR' if both else 'R': R['ua' + s] = R['chest'] @ rx(-w); R['la' + s] = R['chest'] @ rx(-w - 14); R['hand' + s] = R['la' + s]
        for s, q in (('L', 1), ('R', -1)):  # thick arms and thighs need more room than the thin model had
            ax = R['chest'] @ np.array((0, 1., 0)); out = np.array(Matrix.Rotation(math.radians(-q * SPREAD), 3, Vector(ax))); R['ua' + s] = out @ R['ua' + s]; R['la' + s] = np.array(Matrix.Rotation(math.radians(-q * 4), 3, Vector(ax))) @ R['la' + s]
        if HUNCH or FACE:
            for k in R:
                if k[:2] not in ('hi', 'ul', 'll', 'fo'): R[k] = R['hips'] @ (np.array(Matrix.Rotation(math.radians(-HUNCH - FACE), 3, 'X')) @ LEAN if k == 'head' else LEAN) @ R['hips'].T @ R[k]
        T = {'hips': at['hips'] + (np.array(pose['hips'].translation) - hips0 - root) * LEG_SHARE}; mid = (R['hips'] + R['chest']) / 2; T['chest'] = T['hips'] + mid @ (at['chest'] - at['hips'])
        def link(k, up): T[k] = T[up] + R[up] @ (at[k] - at[up])
        link('head', 'chest')
        for s in 'LR':
            for k, up in (('ua', None), ('la', 'ua'), ('hand', 'la')): link(k + s, up + s if up else 'chest')
            for k, up in (('ul', None), ('ll', 'ul'), ('foot', 'll')): link(k + s, up + s if up else 'hips')
        new = []; low = 9; feet = 9
        pitch = {s: math.atan2(*(lambda d: (-d[1], -d[2]))(R['hips'].T @ R['ul' + s] @ (at['ll' + s] - at['ul' + s]))) for s in 'LR'}
        swing = dict(front=max(pitch['L'], pitch['R'], .05) * .85, sideL=pitch['L'] * .6, sideR=pitch['R'] * .6, backL=min(pitch['L'] * .8, .1), backR=min(pitch['R'] * .8, .1))
        lift = {'run': .34, 'attack': .14, 'roll': .06, 'death': .03}.get(act, .04); ph = math.tau * t * (2 if act == 'run' else 1)
        for p in parts:
            v = p['v']
            if p['kind'] in swing:
                a = -swing[p['kind']]; pivot = np.array((0, 0, (GROUND - BELT) * K)); c, s = math.cos(a), math.sin(a); w = v - pivot; k = np.clip(-w[:, 2] / .4, 0, 1); rot = np.stack([w[:, 0], c * w[:, 1] - s * w[:, 2], s * w[:, 1] + c * w[:, 2]], 1); v = pivot + rot + np.stack([0 * k, .02 * np.sin(ph + v[:, 0] * 9) * k, 0 * k], 1)
            elif p['kind'] == 'cloak':
                k = np.clip((1.566 - v[:, 2]) / 1.1, 0, 1); u = v[:, 0]; v = v + np.stack([np.sin(ph + k * 2.4) * .03 * k + np.sign(u) * .05 * k * (act == 'run'), lift * k ** 1.3 + np.sin(ph - k * 3.4 + u * 3) * (.05 if act == 'run' else .016) * k + np.cos(u * 60) * .014 * k ** .5, lift * .36 * k * k], 1)
            out = np.zeros_like(v)
            for b, w in p['w'].items(): out += w[:, None] * (T[b] + (v - at[b]) @ R[b].T)
            new.append(out); low = min(low, out[:, 2].min())
            if p['o'].name.startswith('leg'): feet = min(feet, out[:, 2].min())
        if feet == 9: feet = 0  # no legs: it floats
        air = max(0, min(pose['footL'].translation.z, pose['footR'].translation.z) - feet0 - root[2]) * .7; drop = low if act in ('roll', 'death') else feet - air; ground = np.array((0, 0, -drop))
        if apart: ground = np.array((-T['hips'][0], -T['hips'][1], at['hips'][2] - .02 - T['hips'][2] if act == 'attack' else -drop))
        for p, out in zip(parts, new): p['o'].data.vertices.foreach_set('co', (out + ground).astype(np.float32).ravel()); p['o'].data.update()
        for em, bone, spot, B in HELD: em.matrix_world = piv.matrix_world @ Matrix.Translation(Vector(T[bone] + R[bone] @ (world(np.array([spot], float))[0] - at[bone]) + ground)) @ Matrix((R[bone] @ B).tolist()).to_4x4()
        state['hand'] = piv.matrix_world @ Vector(T['handR'] + R['handR'] @ (world(np.array([[60, 552, -26]]))[0] - at['handR']) + ground)
    C['hand'] = state
    if body_only: return move
    return move

def paint_cut(paint, box):
    x0, y0, x1, y1 = box; return Image.fromarray(np.dstack([paint.a, paint.fg * 255.]).astype(np.uint8)[y0:y1, x0:x1])

def weapon(bpy, sc, lin, kind, parent, tmp='/tmp/smith', cut=None, size=1, grip=.2, thick=None, neck=1., shine=1.5):
    """A weapon cut out of its own icon: the outline becomes a solid piece and the picture is laid on both sides. Up the handle is z."""
    import cv2
    im = cut or Image.open(ART + f'../gear/weapon_{kind}.webp').convert('RGBA'); kind = kind or f'{id(im)}'
    if not cut and kind < 4: a = np.array(im.getchannel('A')) > 90; ys, xs = np.nonzero(a); p = np.stack([xs, ys], 1).astype(float); w, e = np.linalg.eigh(np.cov((p - p.mean(0)).T)); d = e[:, 1]; d = d if d[1] < 0 else -d
    else: d = (0, -1)
    im = im.rotate(math.degrees(math.atan2(d[0], -d[1])), Image.BICUBIC, expand=True); im = im.crop(im.getchannel('A').point(lambda v: 255 if v > 90 else 0).getbbox()); W, H = im.size
    size, grip = {1: (1.32, .11), 2: (1.4, .24), 3: (1.24, .22), 4: (1.42, .24), 5: (1.30, .235)}.get(kind, (size, grip)); k = size / H; px = np.array(im); m = (px[..., 3] > 120).astype(np.uint8); from scipy import ndimage as nd
    core = nd.binary_erosion(m, iterations=5); idx = nd.distance_transform_edt(~core, return_distances=False, return_indices=True); f = px[..., :3][idx[0], idx[1]]; os.makedirs(tmp, exist_ok=True); Image.fromarray(f).save(f'{tmp}/w{kind}a.png')
    x = f / 255.; hot = (x[..., 0] > .8) & (x[..., 2] < .35); Image.fromarray((f * nd.gaussian_filter(hot.astype(float), 1)[..., None]).astype(np.uint8)).save(f'{tmp}/w{kind}b.png')
    mat = bpy.data.materials.new('w'); mat.use_nodes = True; nt = mat.node_tree; b = nt.nodes['Principled BSDF']; t = nt.nodes.new('ShaderNodeTexImage'); t.image = bpy.data.images.load(f'{tmp}/w{kind}a.png'); t.extension = 'EXTEND'; s = nt.nodes.new('ShaderNodeVectorMath'); s.operation = 'SCALE'; s.inputs['Scale'].default_value = {1: 3.4, 2: 2.6, 3: 2.3, 4: 1.5, 5: 2.2}.get(kind, shine)
    nt.links.new(t.outputs[0], s.inputs[0]); nt.links.new(s.outputs[0], b.inputs['Base Color']); b.inputs['Roughness'].default_value = .42; b.inputs['Metallic'].default_value = .25
    g = nt.nodes.new('ShaderNodeTexImage'); g.image = bpy.data.images.load(f'{tmp}/w{kind}b.png'); nt.links.new(g.outputs[0], b.inputs['Emission Color']); b.inputs['Emission Strength'].default_value = 2
    if os.environ.get('HOT'):  # only the steel that glows, white on black: render.py turns light into see-through
        top = H * (1 - grip) * k; z0, z1 = {1: (.10, .34), 2: (top - H * .36 * k - .02, top - H * .24 * k), 3: (top - H * .38 * k, top - H * .28 * k), 4: (top - H * .41 * k, top - H * .2 * k), 5: (top - H * .66 * k, top - H * .45 * k)}.get(kind, (0, .2)); nt.links.remove(b.inputs['Base Color'].links[0]); nt.links.remove(b.inputs['Emission Color'].links[0]); b.inputs['Base Color'].default_value = (0, 0, 0, 1); b.inputs['Specular IOR Level'].default_value = 0; b.inputs['Metallic'].default_value = 0
        tc = nt.nodes.new('ShaderNodeTexCoord'); se = nt.nodes.new('ShaderNodeSeparateXYZ'); nt.links.new(tc.outputs['Object'], se.inputs[0]); mr = nt.nodes.new('ShaderNodeMapRange'); mr.inputs['From Min'].default_value = z0; mr.inputs['From Max'].default_value = z1; nt.links.new(se.outputs[2], mr.inputs['Value'])
        bw = nt.nodes.new('ShaderNodeRGBToBW'); nt.links.new(t.outputs[0], bw.inputs[0]); ma = nt.nodes.new('ShaderNodeMapRange'); ma.inputs['From Max'].default_value = .16; ma.inputs['To Min'].default_value = .16; ma.inputs['To Max'].default_value = .95; nt.links.new(bw.outputs[0], ma.inputs['Value'])
        mu = nt.nodes.new('ShaderNodeMath'); mu.operation = 'MULTIPLY'; nt.links.new(mr.outputs[0], mu.inputs[0]); nt.links.new(ma.outputs[0], mu.inputs[1]); b.inputs['Emission Color'].default_value = (1, 1, 1, 1); nt.links.new(mu.outputs[0], b.inputs['Emission Strength'])
    # the heavy end is thick, the handle is thin
    neck = {1: H, 2: H * .36, 3: H * .36, 4: H * .41, 5: H * .66}.get(kind, H * neck); thick = {1: (.022, .022), 2: (.034, .026), 3: (.135, .03), 4: (.034, .028), 5: (.026, .036)}.get(kind, thick)
    for part, half in enumerate(thick):
        q = m.copy(); q[int(neck):] = 0 if part == 0 else q[int(neck):]
        if part == 1:
            if kind == 1 or neck == H: continue
            q[:int(neck * .75)] = 0
        if part == 0 and (kind == 1 or neck == H): q = m.copy()
        cs, _ = cv2.findContours(q, cv2.RETR_EXTERNAL, cv2.CHAIN_APPROX_NONE); c = cv2.approxPolyDP(max(cs, key=cv2.contourArea), 3.0, True)[:, 0].astype(float); n = len(c); v = [((u - W / 2) * k, -half, (H * (1 - grip) - w_) * k) for u, w_ in c] + [((u - W / 2) * k, half, (H * (1 - grip) - w_) * k) for u, w_ in c]
        me = bpy.data.meshes.new('w'); me.from_pydata(v, [], [tuple(range(n)), tuple(reversed(range(n, 2 * n)))] + [(i, i + n, (i + 1) % n + n, (i + 1) % n) for i in range(n)]); me.update(); import bmesh; bm = bmesh.new(); bm.from_mesh(me); bmesh.ops.recalc_face_normals(bm, faces=bm.faces); bm.to_mesh(me)
        lay = me.uv_layers.new(name='uv')
        for li, l in enumerate(me.loops): u, w_ = c[l.vertex_index % n]; lay.data[li].uv = (u / W, 1 - w_ / H)
        me.materials.append(mat); o = bpy.data.objects.new('w', me); sc.collection.objects.link(o); o.parent = parent; bv = o.modifiers.new('b', 'BEVEL'); bv.width = half * .45; bv.segments = 2; bv.limit_method = 'ANGLE'
