"""Draws the icon set into web/icons.
Usage: <python with bpy and pillow> tools/sprites/icons.py [key ...]      no key = all of them
       <python with bpy and pillow> tools/sprites/icons.py sheet <out.png>   every icon at 96 px, 40 px and 40 px grey
The sword comes from a CC0 model by Quaternius (netforge asset library, see its NOTICE), the rest is built here.
ICON_MODELS = folder with sword.glb, unpacked first with: npx @gltf-transform/cli copy in.glb out.glb"""
import sys, os, math, random, io
from PIL import Image, ImageDraw, ImageFilter
OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', '..', 'web', 'icons')
MODELS = os.environ.get('ICON_MODELS', '/home/claude/models')
KEYS = '''weapon_1 weapon_2 weapon_3 gloves_1 gloves_2 gloves_3 cuirass_1 cuirass_2 cuirass_3 amulet_1 amulet_2 amulet_3
cold_bite sledge_rhythm flint_step last_coal boil_over held_breath far_quench three_strikes
shard bag skills smith merchant quest map leave elder lock melt wear settings heart
ashford_fields old_mine burned_village forge_depths hew slagshot rivet fire_front dash quench'''.split()

def sheet(path):
    cw, ch, n = 200, 122, 6; im = Image.new('RGB', (cw * n, ch * math.ceil(len(KEYS) / n)), '#0d0a09'); d = ImageDraw.Draw(im)
    for i, k in enumerate(KEYS):
        x, y = i % n * cw, i // n * ch; a = Image.open(os.path.join(OUT, k + '.webp')).convert('RGBA')
        big, small = a.resize((96, 96), 1), a.resize((40, 40), 1); g = small.convert('LA').convert('RGBA')
        im.paste(big, (x + 6, y + 6), big); im.paste(small, (x + 112, y + 8), small); im.paste(g, (x + 112, y + 58), g); d.text((x + 8, y + 106), k, fill='#9a9088')
    im.save(path)
if sys.argv[1:2] == ['sheet']: sheet(sys.argv[2]); sys.exit()

import bpy, bmesh
from mathutils import Vector, Matrix, Euler, noise
lin = lambda h: tuple((c / 12.92 if c <= .04045 else ((c + .055) / 1.055) ** 2.4) for c in (int(h[i:i + 2], 16) / 255 for i in (0, 2, 4))) + (1,)

# ---- materials: same wear and dark creases as the figures in render.py ----
def M(col, rough=.6, metal=0, glow=None, cracks=None, wear=1, bump=.5, fire=None, scale=3.2):
    m = bpy.data.materials.new('m'); m.use_nodes = True; nt = m.node_tree; b = nt.nodes['Principled BSDF']; new, link = nt.nodes.new, nt.links.new
    b.inputs['Roughness'].default_value = rough; b.inputs['Metallic'].default_value = metal; tc = new('ShaderNodeTexCoord')
    if fire:
        # flames and melt: hot at the bottom, dark red at the tips
        sp = new('ShaderNodeSeparateXYZ'); link(tc.outputs['Generated'], sp.inputs[0]); no = new('ShaderNodeTexNoise'); no.inputs['Scale'].default_value = 3.5; link(tc.outputs['Object'], no.inputs['Vector'])
        ad = new('ShaderNodeMath'); ad.operation = 'MULTIPLY_ADD'; ad.inputs[1].default_value = .5; link(no.outputs[0], ad.inputs[0]); link(sp.outputs[2], ad.inputs[2])
        r = new('ShaderNodeValToRGB'); link(ad.outputs[0], r.inputs[0]); e = r.color_ramp.elements; e[0].position = .2; e[0].color = lin(fire[0]); e[1].position = 1; e[1].color = lin(fire[2]); q = e.new(.6); q.color = lin(fire[1])
        b.inputs['Base Color'].default_value = (0, 0, 0, 1); lw = new('ShaderNodeLayerWeight'); lw.inputs[0].default_value = .35; mc = new('ShaderNodeMix'); mc.data_type = 'RGBA'; link(lw.outputs['Facing'], mc.inputs[0]); link(r.outputs[0], mc.inputs[6]); mc.inputs[7].default_value = lin(fire[0] if fire[0][:2] < fire[2][:2] else fire[2]); link(mc.outputs[2], b.inputs['Emission Color']); b.inputs['Roughness'].default_value = 1; b.inputs['Emission Strength'].default_value = glow or 1; return m
    no = new('ShaderNodeTexNoise'); no.inputs['Scale'].default_value = scale; no.inputs['Detail'].default_value = 8; no.inputs['Roughness'].default_value = .66; link(tc.outputs['Object'], no.inputs['Vector'])
    ramp = new('ShaderNodeValToRGB'); e = ramp.color_ramp.elements; e[0].position = .36; e[0].color = (.42, .36, .33, 1); e[1].position = .62; e[1].color = (1.25, 1.2, 1.12, 1); link(no.outputs[0], ramp.inputs[0])
    ao = new('ShaderNodeAmbientOcclusion'); ao.inputs['Distance'].default_value = .3; ao.samples = 4
    # worn edges catch the light
    bv = new('ShaderNodeBevel'); bv.inputs[0].default_value = .035; ge = new('ShaderNodeNewGeometry'); dt = new('ShaderNodeVectorMath'); dt.operation = 'DOT_PRODUCT'; link(bv.outputs[0], dt.inputs[0]); link(ge.outputs['Normal'], dt.inputs[1])
    ed = new('ShaderNodeMapRange'); ed.inputs['From Min'].default_value = .995; ed.inputs['From Max'].default_value = .9; ed.inputs['To Min'].default_value = 1; ed.inputs['To Max'].default_value = 1 + 1.1 * wear; link(dt.outputs['Value'], ed.inputs['Value'])
    def mul(a, c):
        n = new('ShaderNodeVectorMath'); n.operation = 'MULTIPLY'
        for i, v in enumerate((a, c)):
            if isinstance(v, tuple): n.inputs[i].default_value = v[:3]
            else: link(v, n.inputs[i])
        return n.outputs[0]
    link(mul(mul(mul(lin(col), ramp.outputs[0]), ao.outputs[0]), ed.outputs[0]), b.inputs['Base Color'])
    bu = new('ShaderNodeBump'); bu.inputs['Strength'].default_value = bump; bu.inputs['Distance'].default_value = .04; link(no.outputs[0], bu.inputs['Height']); link(bu.outputs[0], b.inputs['Normal'])
    if glow: b.inputs['Emission Color'].default_value = lin(glow[0]); b.inputs['Emission Strength'].default_value = glow[1]
    if cracks:
        c2, power, sc, wide = cracks; vo = new('ShaderNodeTexVoronoi'); vo.feature = 'DISTANCE_TO_EDGE'; vo.inputs['Scale'].default_value = sc; mx = new('ShaderNodeMix'); mx.data_type = 'VECTOR'; mx.inputs[0].default_value = .2; link(tc.outputs['Object'], mx.inputs[4]); link(no.outputs[1], mx.inputs[5]); link(mx.outputs[1], vo.inputs['Vector'])
        mr = new('ShaderNodeMapRange'); mr.inputs['From Max'].default_value = wide; mr.inputs['To Min'].default_value = power; mr.inputs['To Max'].default_value = 0; link(vo.outputs[0], mr.inputs['Value']); b.inputs['Emission Color'].default_value = lin(c2); link(mr.outputs[0], b.inputs['Emission Strength'])
    return m
steel = lambda: M('aab2be', .36, .6); iron = lambda: M('747a85', .46, .55); dark = lambda: M('474a53', .5, .5); black = lambda: M('26262c', .6, .3)
brass = lambda: M('a87c38', .4, .6); leather = lambda: M('5c4730', .75); hide = lambda: M('3b2d22', .8); wood = lambda: M('54402f', .85, scale=5); bone = lambda: M('c6b491', .7); stone = lambda: M('6c6a6c', .9, cracks=None); cloth = lambda: M('5b5148', .95); paper = lambda: M('b59c70', .9, bump=.25)
ice = lambda: M('8cc8ea', .2, 0, glow=('4a9ad8', .35), bump=.2); water = lambda: M('5a9cc8', .15, 0, glow=('3a80b8', .35), wear=.3, bump=.1)
void = lambda: M('0a0808', 1, wear=0)
def flame(s=1.0): return M('000000', fire=('ffd98a', 'ff7a18', 'b02806'), glow=s)
def steam():
    """Pale mist that fades out towards its rim."""
    m = bpy.data.materials.new('s'); m.use_nodes = True; nt = m.node_tree; b = nt.nodes['Principled BSDF']; b.inputs['Base Color'].default_value = lin('c4ccd6'); b.inputs['Emission Color'].default_value = lin('8a96a6'); b.inputs['Emission Strength'].default_value = .35; b.inputs['Roughness'].default_value = 1
    lw = nt.nodes.new('ShaderNodeLayerWeight'); lw.inputs[0].default_value = .5; mr = nt.nodes.new('ShaderNodeMapRange'); mr.inputs['From Min'].default_value = .15; mr.inputs['From Max'].default_value = .62; mr.inputs['To Min'].default_value = .5; mr.inputs['To Max'].default_value = 0; nt.links.new(lw.outputs['Facing'], mr.inputs['Value']); nt.links.new(mr.outputs[0], b.inputs['Alpha']); return m
def melt(s=1.0): return M('000000', fire=('c83206', 'ff6a10', 'ffa838'), glow=s)
def ember(p=4, sc=3, w=.05): return M('2a1a16', .85, cracks=('ff5a10', p, sc, w))

# ---- shapes: every mesh is stored in world space; the icon faces -Y, Z is up ----
def put(me, m, loc=(0, 0, 0), rot=(0, 0, 0), bev=0, smooth=.7, scale=(1, 1, 1)):
    me.transform(Matrix.LocRotScale(Vector(loc), Euler([math.radians(a) for a in rot]), Vector(scale))); bm = bmesh.new(); bm.from_mesh(me); bmesh.ops.recalc_face_normals(bm, faces=bm.faces); bm.to_mesh(me); bm.free()
    if smooth:
        for p in me.polygons: p.use_smooth = True
        me.set_sharp_from_angle(angle=smooth)
    o = bpy.data.objects.new('o', me); bpy.context.scene.collection.objects.link(o); me.materials.clear(); me.materials.append(m)
    if bev: b = o.modifiers.new('b', 'BEVEL'); b.width = bev; b.segments = 2; b.limit_method = 'ANGLE'
    return o
def bmm(f):
    bm = bmesh.new(); f(bm); me = bpy.data.meshes.new('x'); bm.to_mesh(me); bm.free(); return me
def raw(v, f): me = bpy.data.meshes.new('x'); me.from_pydata(v, [], f); me.validate(); return me
def box(size, loc, m, rot=(0, 0, 0), bev=.04): return put(bmm(lambda b: bmesh.ops.create_cube(b, size=1)), m, loc, rot, bev, scale=size)
def cyl(r, h, loc, m, rot=(0, 0, 0), r2=None, v=32, bev=.03): return put(bmm(lambda b: bmesh.ops.create_cone(b, cap_ends=True, segments=v, radius1=r, radius2=r if r2 is None else r2, depth=h)), m, loc, rot, bev)
def ball(s, loc, m, rot=(0, 0, 0)): return put(bmm(lambda b: bmesh.ops.create_uvsphere(b, u_segments=32, v_segments=20, radius=1)), m, loc, rot, scale=(s, s, s) if not isinstance(s, tuple) else s)
def rock(s, loc, m, seed=0, amp=.3, rot=(0, 0, 0), sub=3, facet=True):
    def f(b):
        bmesh.ops.create_icosphere(b, subdivisions=sub, radius=1)
        for v in b.verts: v.co *= 1 + amp * noise.noise(v.co * 1.3 + Vector((seed * 7.3, seed, 0))) + amp * .35 * noise.noise(v.co * 3.4 + Vector((seed, 0, 3)))
    return put(bmm(f), m, loc, rot, smooth=.32 if facet else 3, scale=s if isinstance(s, tuple) else (s, s, s))
def sweep(pts, r, m, loc=(0, 0, 0), rot=(0, 0, 0), n=14, closed=False, flat=1):
    P = [Vector(p) for p in pts]; k = len(P); R = r if isinstance(r, (list, tuple)) else [r] * k; V, F = [], []; up = Vector((0, 1, 0))
    for i, p in enumerate(P):
        t = ((P[(i + 1) % k] - P[i - 1]) if closed else (P[min(i + 1, k - 1)] - P[max(i - 1, 0)])).normalized(); a = t.cross(up); a = (a if a.length > .05 else t.cross(Vector((1, 0, 0)))).normalized(); c = t.cross(a)
        V += [p + (a * math.cos(math.tau * j / n) + c * math.sin(math.tau * j / n) * flat) * max(R[i], .002) for j in range(n)]
    for i in range(k if closed else k - 1):
        for j in range(n): a, b = i * n, (i + 1) % k * n; F.append((a + j, a + (j + 1) % n, b + (j + 1) % n, b + j))
    if not closed: F += [tuple(range(n)), tuple(range((k - 1) * n, k * n))]
    return put(raw(V, F), m, loc, rot, smooth=1.2)
def ring(R, r, loc, m, rot=(0, 0, 0), sx=1, sz=1, n=48, flat=1): return sweep([(R * sx * math.cos(math.tau * i / n), 0, R * sz * math.sin(math.tau * i / n)) for i in range(n)], r, m, loc, rot, closed=True, flat=flat)
def lathe(prof, m, loc=(0, 0, 0), rot=(0, 0, 0), n=40, scale=(1, 1, 1), smooth=.7):
    V = [(r * math.cos(math.tau * j / n), r * math.sin(math.tau * j / n), z) for r, z in prof for j in range(n)]; F = [(i * n + j, i * n + (j + 1) % n, (i + 1) * n + (j + 1) % n, (i + 1) * n + j) for i in range(len(prof) - 1) for j in range(n)]
    F += [tuple(range(n)), tuple(range((len(prof) - 1) * n, len(prof) * n))]; return put(raw(V, F), m, loc, rot, scale=scale, smooth=smooth)
def spl(P, k=8, closed=True):
    """Soft line through the points."""
    n = len(P); o = []
    for i in range(n if closed else n - 1):
        a, b, c, d = (P[(i + j) % n] if closed else P[min(max(i + j, 0), n - 1)] for j in (-1, 0, 1, 2))
        for s in range(k):
            t = s / k; o.append(tuple(.5 * (2 * b[x] + (c[x] - a[x]) * t + (2 * a[x] - 5 * b[x] + 4 * c[x] - d[x]) * t * t + (3 * b[x] - a[x] - 3 * c[x] + d[x]) * t ** 3) for x in range(len(b))))
    return o if closed else o + [tuple(P[-1])]
mir = lambda P: P + [(-x, z) for x, z in reversed(P) if abs(x) > 1e-4]
def slab(P, t, m, loc=(0, 0, 0), rot=(0, 0, 0), bev=.04):
    n = len(P); return put(raw([(x, -t / 2, z) for x, z in P] + [(x, t / 2, z) for x, z in P], [tuple(range(n)), tuple(range(n, 2 * n))] + [(i, (i + 1) % n, n + (i + 1) % n, n + i) for i in range(n)]), m, loc, rot, bev)
def puff(P, d, m, loc=(0, 0, 0), rot=(0, 0, 0), back=.1, p=2, mid=None, n=10, smooth=.9):
    """An outline swollen towards the viewer; the outline must be visible from its middle."""
    k = len(P); cx, cz = mid or (sum(x for x, _ in P) / k, sum(z for _, z in P) / k); V, F = [], []
    for i in range(n): s = math.cos(math.pi / 2 * i / n); V += [(cx + (x - cx) * s, -d * (1 - s ** p) ** (1 / p), cz + (z - cz) * s) for x, z in P]
    V.append((cx, -d, cz)); F += [(i * k + j, i * k + (j + 1) % k, (i + 1) * k + (j + 1) % k, (i + 1) * k + j) for i in range(n - 1) for j in range(k)] + [((n - 1) * k + j, (n - 1) * k + (j + 1) % k, n * k) for j in range(k)]
    b = len(V); V += [(x, back, z) for x, z in P]; F += [(j, (j + 1) % k, b + (j + 1) % k, b + j) for j in range(k)] + [tuple(range(b, b + k))]
    return put(raw(V, F), m, loc, rot, smooth=smooth)
def blade(prof, t, m, loc=(0, 0, 0), rot=(0, 0, 0), ridge=0):
    """Rows of (z, left x, right x); thin at both edges, thick at the ridge (-1 left .. 1 right)."""
    V, F = [], []; k = len(prof); W = max(r - l for _, l, r in prof)
    for z, l, r in prof: c = (l + r) / 2 + ridge * (r - l) / 2; h = t * min(1, (r - l) / W * 1.6); V += [(l, 0, z), (c, -h, z), (r, 0, z), (c, h, z)]
    for i in range(k - 1):
        for j in range(4): F.append((i * 4 + j, i * 4 + (j + 1) % 4, i * 4 + 4 + (j + 1) % 4, i * 4 + 4 + j))
    return put(raw(V, F + [(0, 1, 2, 3), tuple(range(4 * k - 4, 4 * k))]), m, loc, rot, smooth=.12)
def wrap(z0, z1, r, m, x=0, n=7):
    for i in range(n): z = z0 + (z1 - z0) * (i + .5) / n; ring(r, abs(z1 - z0) / n * .52, (x, 0, z), m, (84, 6, 0))
def model(f, h, cols):
    old = set(bpy.data.objects); bpy.ops.import_scene.gltf(filepath=os.path.join(MODELS, f)); new = [o for o in bpy.data.objects if o not in old]; bpy.context.view_layer.update(); ms = [o for o in new if o.type == 'MESH']; pts = [o.matrix_world @ v.co for o in ms for v in o.data.vertices]
    lo, hi = (Vector([f(p[i] for p in pts) for i in range(3)]) for f in (min, max)); d = hi - lo; ax = sorted(range(3), key=lambda i: d[i]); R = Matrix(); R.zero(); R[3][3] = 1
    for row, i in zip((1, 0, 2), ax): R[row][i] = 1   # thinnest towards the viewer, longest up
    k = h / d[ax[2]]; T = Matrix.Scale(k, 4) @ R @ Matrix.Translation(-(lo + hi) / 2)
    for o in ms:
        w = o.matrix_world.copy(); o.parent = None; o.matrix_world = Matrix(); o.data = o.data.copy(); o.data.transform(T @ w); b = bmesh.new(); b.from_mesh(o.data); bmesh.ops.recalc_face_normals(b, faces=b.faces); b.to_mesh(o.data); b.free()
        for i, s in enumerate(o.data.materials): o.data.materials[i] = cols[s.name.split('.')[0]]
    return ms
def turn(objs, rot=(0, 0, 0), loc=(0, 0, 0), s=1):
    T = Matrix.LocRotScale(Vector(loc), Euler([math.radians(a) for a in rot]), Vector((s, s, s)))
    for o in objs:
        if o.type == 'MESH': o.data.transform(T)
def made(f, *a):
    old = set(bpy.data.objects); f(*a); return [o for o in bpy.data.objects if o not in old]

# ---- things that several icons use ----
def flames(P, d=.3, loc=(0, 0, 0), s=1, g=1.0):
    P = spl(P, 6); puff([(x * s, z * s) for x, z in P], d * s, flame(g), loc, mid=(0, .35 * s))
FL = [(0, -.1), (.42, .02), (.52, .42), (.3, .72), (.34, 1.0), (.12, .9), (.02, 1.42), (-.16, 1.02), (-.3, .78), (-.36, 1.02), (-.56, .5), (-.42, .02)]
def drop(s, loc, m, rot=(0, 0, 0)): return lathe([(.02, 1.5), (.1, 1.2), (.26, .85), (.44, .5), (.55, .12), (.52, -.18), (.36, -.42), (.12, -.53), (.02, -.55)], m, loc, rot, scale=(s, s, s), smooth=2)
def spark(s, loc, rot=0, m=None): m = m or M('200800', wear=0, glow=('ff7410', 1)); slab([(0, s), (s * .17, s * .17), (s * .7, 0), (s * .17, -s * .17), (0, -s), (-s * .17, -s * .17), (-s * .7, 0), (-s * .17, s * .17)], .06, m, loc, (0, rot, 0), bev=0)
def pail(m=None, band=None):
    """A wooden quench bucket, open at the top."""
    m = m or wood(); band = band or iron(); n = 14
    for i in range(n):
        a = math.tau * i / n; o = box((.27, .1, 1.2), (0, 0, 0), m, bev=.03)
        for v in o.data.vertices: v.co.x *= 1 + .16 * v.co.z / .6
        o.data.transform(Matrix.Rotation(a, 4, 'Z') @ Matrix.Translation((0, -.6, 0)) @ Matrix.Rotation(math.radians(8), 4, 'X'))
    for z, r in ((-.36, .61), (.36, .71)): lathe([(r, -.07), (r + .06, -.07), (r + .08, .07), (r, .07)], band, (0, 0, z))
    cyl(.55, .05, (0, 0, -.55), m)
def hammer(L=1.9, hw=1.05, hh=.55, head=None, w=None):
    sweep([(0, 0, -L / 2), (0, 0, L / 2 + hh * .75)], [.1, .085], w or wood()); head = head or iron(); box((hw * .5, hh * .8, hh * .8), (0, 0, L / 2 + .15), head, bev=.05)
    for s in (-1, 1): box((hw * .32, hh, hh), (s * hw * .4, 0, L / 2 + .15), head, bev=.09)
def hand(m, plate=None, claw=None, cuff=None):
    """Back of a left hand, fingers up."""
    puff(spl([(-.36, -.5), (.34, -.5), (.44, 0), (.42, .3), (.12, .38), (-.2, .36), (-.42, .26), (-.42, -.1)], 5), .24, m, back=.16)
    for i, (x, L, a) in enumerate(((-.33, .62, -9), (-.11, .74, -3), (.12, .7, 3), (.33, .54, 10))):
        r = .118; d = Vector((math.sin(math.radians(a)), 0, math.cos(math.radians(a)))); b = Vector((x, -.03, .24)); q = [b, b + d * L * .5 + Vector((0, -.05, 0)), b + d * L * .9 + Vector((0, .02, 0)), b + d * L]; sweep([tuple(p) for p in q], [r, r * 1.02, r * .85, r * .45], m)
        if plate:
            for t, k in ((.14, 1.0), (.48, .92), (.8, .8)): c = b + d * L * t; box((.25 * k, .15, .2 * k), (c.x, -.13, c.z), plate, (-8, a, 0), .05)
        if claw: c = b + d * L * .93; lathe([(.11, 0), (.075, .16), (.01, .42)], claw, (c.x, -.05, c.z), (22, a, 0), n=12)
    sweep([(.36, 0, -.3), (.58, -.05, -.06), (.74, -.08, .16), (.78, -.06, .3)], [.15, .15, .12, .05], m)
    if plate: box((.24, .14, .25), (.58, -.16, -.03), plate, (0, 38, 0), .05); box((.2, .13, .2), (.72, -.17, .17), plate, (0, 22, 0), .05)
def cord(m, r=.045, w=.62, h=1.0): sweep(spl([(-.03, 0, -.02), (-w * .55, .02, h * .5), (-w * .92, .05, h * .95), (-w * .55, .08, h * 1.3), (0, .1, h * 1.4), (w * .55, .08, h * 1.3), (w * .92, .05, h * .95), (w * .55, .02, h * .5), (.03, 0, -.02)], 6, False), r, m)
def chain(m, w=.62, h=1.0, n=22, s=.1):
    P = spl([(0, 0, 0), (-w * .55, .02, h * .5), (-w * .92, .05, h * .95), (-w * .55, .08, h * 1.3), (0, .1, h * 1.4), (w * .55, .08, h * 1.3), (w * .92, .05, h * .95), (w * .55, .02, h * .5)], 12)
    L = [0]
    for i in range(len(P)): L.append(L[-1] + (Vector(P[(i + 1) % len(P)]) - Vector(P[i])).length)
    for i in range(n):
        t = L[-1] * (i + .5) / n; j = max(q for q in range(len(P)) if L[q] <= t); a, b = Vector(P[j]), Vector(P[(j + 1) % len(P)]); c = a.lerp(b, (t - L[j]) / (L[j + 1] - L[j])); ring(s, s * .34, c, m, (0, -math.degrees(math.atan2(b.z - a.z, b.x - a.x)), 0) if i % 2 else (62, -math.degrees(math.atan2(b.z - a.z, b.x - a.x)), 0), sx=1.25, sz=.75, n=16)
TORSO = [(0, .74), (.2, .78), (.34, 1.02), (.62, .92), (.6, .62), (.6, .4), (.78, .18), (.74, -.2), (.62, -.56), (.66, -.86), (.36, -1.0), (0, -1.05)]
def torso(m, d=.5, s=1.0): return puff(spl(mir([(x * s, z * s) for x, z in TORSO]), 5), d, m, back=.3, mid=(0, 0), n=14, p=2.3)
def surf(x, z, d=.5): return -d * max(0, 1 - min(1, max(abs(x) / .74, abs(z) / 1.0)) ** 2.3) ** (1 / 2.3)
def strap(P, r, m, d=.5, flat=.45): sweep([(x, surf(x, z, d) - .03, z) for x, z in spl(P, 8, False)], r, m, flat=flat)
def rivets(P, r, m, d=.5):
    for x, z in P: ball(r, (x, surf(x, z, d) - .03, z), m)

# ---- the icons ----
I = {}
def icon(rot=(0, 0, 0), el=12, gain=1.0, fill=.88):
    def w(f): I[f.__name__] = (f, rot, el, gain, fill); return f
    return w
DIAG = (0, 45, 0)
def sword_cols(): s = steel(); return {'DarkSteel': dark(), 'DarkWood': hide(), 'LightWood': leather(), 'LightSteel': s, 'Steel': iron()}

@icon((8, 45, 0))
def weapon_1():
    for o in model('sword.glb', 3, sword_cols()): o.data.transform(Matrix.Diagonal((1.35, 1.35, 1, 1)))
@icon((0, 38, 0))
def weapon_2():
    sweep([(0, 0, -1.5), (.04, 0, -.6), (0, 0, .3), (0, 0, 1.25)], [.1, .085, .085, .1], wood()); wrap(-1.4, -.7, .095, hide(), .02)
    puff([(.1, .62), (.45, .7), (.95, 1.2), (1.12, .6), (1.05, -.1), (.8, -.5), (.62, .1), (.4, .3), (.1, .36)], .1, iron(), back=.1, p=1, mid=(.5, .5), smooth=.2); sweep(spl([(.95, 0, 1.2), (1.12, 0, .6), (1.05, 0, -.1), (.8, 0, -.5)], 6, False), [.02] + [.05] * 17 + [.02], steel(), flat=.8)
    box((.34, .3, .5), (0, 0, .5), dark()); lathe([(.14, 0), (.1, .2), (.01, .55)], dark(), (-.15, 0, .5), (0, -90, 0), n=4); cyl(.13, .12, (0, 0, -1.5), dark())
@icon((6, -42, 0))
def weapon_3():
    c = M('565962', .42, .55); blade([(-.5, -.26, .26), (-.3, -.36, .36), (.6, -.34, .36), (1.4, -.36, .4), (1.75, -.3, .46), (2.2, .1, .5), (2.32, .4, .46)], .13, c, ridge=-.3)
    slab([(-.05, -.25), (.05, -.25), (.07, 1.4), (0, 1.6), (-.05, 1.4)], .24, M('401408', cracks=('ff5a10', 3, 5, .2)), bev=0)
    slab([(-.75, -.42), (-.3, -.62), (.3, -.62), (.75, -.42), (.66, -.72), (.25, -.86), (-.25, -.86), (-.66, -.72)], .26, dark()); sweep([(0, 0, -.8), (0, 0, -1.75)], .095, hide()); wrap(-.9, -1.65, .1, leather()); lathe([(.05, -.2), (.2, -.1), (.22, .05), (.1, .17)], dark(), (0, 0, -1.85), n=6)

@icon((0, -14, 14), 8)
def gloves_1():
    m = leather(); hand(m); lathe([(.36, .3), (.4, .1), (.5, -.4), (.54, -.46), (.48, -.46)], m, (-.02, .02, -.75), scale=(1, .62, 1)); lathe([(.41, .08), (.45, .08), (.46, -.08), (.43, -.08)], hide(), (-.02, .02, -.72), scale=(1.02, .68, 1)); box((.17, .08, .2), (.02, -.33, -.73), brass(), bev=.03)
    puff(spl([(-.36, -.3), (.3, -.3), (.38, .1), (.2, .24), (-.24, .22), (-.38, .1)], 5), .1, hide(), (0, -.2, .02), back=.02)
@icon((0, 12, -14), 8)
def gloves_2():
    s = iron(); hand(hide(), s); 
    for i in range(3): puff(spl([(-.45, -.13), (.45, -.13), (.47, .1), (0, .17), (-.47, .1)], 4), .16, s, (0, -.17 + .02 * i, .14 - .2 * i), back=.05)
    lathe([(.4, .35), (.44, .2), (.56, -.2), (.76, -.55), (.8, -.55), (.76, -.62), (.6, -.6)], s, (0, .03, -.72), scale=(1, .66, 1)); lathe([(.72, 0), (.8, .02), (.8, -.08), (.72, -.08)], brass(), (0, .03, -1.27), scale=(1, .66, 1)); lathe([(.42, .05), (.49, .05), (.5, -.05), (.44, -.05)], brass(), (0, .03, -.45), scale=(1, .68, 1))
@icon((0, -8, 10), 8)
def gloves_3():
    d = dark(); b = bone(); hand(black(), d, b); puff(spl([(-.44, -.36), (.4, -.36), (.48, .2), (0, .32), (-.48, .2)], 4), .28, d, (0, -.08, 0))
    for x in (-.31, -.1, .11, .31): lathe([(.1, 0), (.07, .14), (.01, .36)], b, (x, -.3, .2), (62, 0, 0), n=10)
    lathe([(.4, .3), (.46, .1), (.58, -.45), (.62, -.45), (.5, -.5)], d, (0, .03, -.75), scale=(1, .66, 1))
    for i, x in enumerate((-.5, -.25, 0, .25, .5)): lathe([(.12, 0), (.1, .2), (.01, .62 - abs(x) * .3)], b, (x * .95, -.32 + abs(x) * .3, -.5), (180 - 12, x * 50, 0), n=10)
    lathe([(.42, .07), (.5, .07), (.51, -.07), (.44, -.07)], leather(), (0, .03, -.48), scale=(1, .72, 1))

@icon((0, 0, 20), 8)
def cuirass_1():
    m = leather(); torso(m, .5); h = hide(); d = iron()
    for q in (-1, 1):
        for i in range(3): puff(spl([(-.3, -.12), (.3, -.12), (.27, .16), (-.27, .16)], 4), .2, h if i else m, (q * (.64 + .07 * i), -.06, .84 - .2 * i), (0, q * (30 - 7 * i), 0), back=.2)
    sweep([(0, surf(0, z, .5) - .01, z) for z in (.7, .5, .3, .1, -.1, -.3, -.5)], .035, black())
    for z in (.52, .28, .04, -.2, -.44):
        for q in (-1, 1): sweep([(q * -.17, surf(.1, z) - .03, z - .06), (0, surf(0, z) - .06, z), (q * .17, surf(.1, z) - .03, z + .06)], .028, M('8a7656', .85))
    strap([(-.64, -.66), (0, -.72), (.64, -.66)], .13, h, .52); box((.3, .1, .28), (0, -.45, -.72), d, bev=.05); box((.15, .12, .13), (0, -.46, -.72), black(), bev=.02)
    for x in (-.46, .46): ball(.06, (x, surf(x, .1) - .02, .1), d); ball(.06, (x, surf(x, -.3) - .02, -.3), d)
@icon((0, 0, -18), 8)
def cuirass_2():
    s = steel(); torso(s, .58); d = iron(); b = brass()
    blade([(-.95, -.02, .02), (-.5, -.07, .07), (.3, -.06, .06), (.7, -.015, .015)], .1, s, (0, -.56, 0)); strap([(-.6, .66), (-.3, .56), (0, .5), (.3, .56), (.6, .66)], .06, b, .6); strap([(-.68, -.5), (0, -.62), (.68, -.5)], .06, b, .6)
    for i in range(2): puff(spl([(-.7 - i * .03, .12), (-.74 - i * .05, -.12), (0, -.22), (.74 + i * .05, -.12), (.7 + i * .03, .12)], 5), .36, d, (0, -.08 + i * .02, -.8 - i * .22), back=.25)
    for q in (-1, 1): puff(spl([(-.34, -.28), (.34, -.28), (.36, .1), (0, .36), (-.36, .1)], 5), .3, d, (q * .74, -.02, .76), (0, q * 24, 0)); puff(spl([(-.3, -.2), (.3, -.2), (.3, .06), (-.3, .06)], 4), .24, d, (q * .84, 0, .46), (0, q * 14, 0))
@icon((0, 0, 14), 8)
def cuirass_3():
    torso(black(), .42, .96); b = bone(); lathe([(.1, 0), (.15, .1), (.12, .3), (.13, 1.0), (.02, 1.1)], b, (0, -.46, -.35), scale=(1, .6, 1))
    for i, z in enumerate((.62, .36, .1, -.16, -.42)):
        for s in (-1, 1): w = (.6, .68, .7, .66, .5)[i]; sweep(spl([(s * .06, -.52, z), (s * w * .5, -.5, z + .06), (s * w * .95, -.28, z - .04), (s * w * 1.08, .0, z - .18)], 6, False), [.09 - .035 * j / 18 for j in range(19)], b)
    strap([(-.64, -.74), (0, -.84), (.64, -.74)], .11, leather(), .5); d = dark()
    for q in (-1, 1):
        puff(spl([(-.34, -.26), (.34, -.26), (.36, .1), (0, .34), (-.36, .1)], 5), .32, d, (q * .72, -.04, .76), (0, q * 24, 0))
        for k, a in enumerate((5, 38, 72)): lathe([(.1, 0), (.07, .16), (.01, .5 - .08 * k)], b, (q * (.7 + .14 * k), -.12, 1.0 - .1 * k), (0, q * a, 0), n=10)

@icon((0, 0, 0), 5)
def amulet_1():
    cord(leather(), .065, .62, .6); b = bone(); sweep(spl([(0, 0, .12), (-.02, -.02, -.3), (-.04, -.03, -.75), (.1, 0, -1.2), (.36, .02, -1.5)], 6, False), [.24, .25, .26, .265, .27, .27, .27, .265, .26, .25, .24, .23, .22, .205, .19, .17, .15, .13, .11, .09, .07, .05, .035, .02, .01], b); wrap(.2, -.14, .26, hide(), n=4)
    for s in (-1, 1): ball(.13, (s * .3, 0, .33), iron()); ball(.1, (s * .47, 0, .52), b)
@icon((0, 0, 0), 5)
def amulet_2():
    b = brass(); chain(b, .7, .55, 13, .15); z = -.72; ring(.62, .11, (0, 0, z), b, flat=1); ring(.13, .05, (0, 0, .02), b)
    put(bmm(lambda q: bmesh.ops.create_icosphere(q, subdivisions=1, radius=1)), ice(), (0, 0, z), (0, 20, 0), smooth=.01, scale=(.42, .3, .5))
    for a in (45, 135, 225, 315): r = math.radians(a); lathe([(.1, 0), (.06, .2), (.02, .34)], b, (math.cos(r) * .62, -.05, z + math.sin(r) * .62), (0, -90 - a, 0), n=10)
@icon((0, 0, 0), 5)
def amulet_3():
    d = iron(); chain(iron(), .7, .5, 15, .13); z = -.78; k = [(math.sin(math.tau * i / 6) * .82, math.cos(math.tau * i / 6) * .82) for i in range(6)]; slab(k, .2, d, (0, 0, z), bev=.05); slab([(x * .72, y * .72) for x, y in k], .14, black(), (0, -.08, z), bev=.03)
    ball((.4, .24, .4), (0, -.12, z), M('000000', fire=('c83206', 'ff6a10', 'ffa838'), glow=1)); [box((.075, .09, .98), (0, -.36, z), black(), (0, a, 0), .02) for a in (0, 60, 120)]
    for i in range(6): ball(.075, (k[i][0] * .84, -.11, z + k[i][1] * .84), brass())
    ring(.12, .05, (0, 0, .07), d)
    for i in (-1, 0, 1): lathe([(.09, 0), (.06, .14), (.01, .3)], d, (i * .36, 0, z - .66 - (.12 if i == 0 else 0)), (180, 0, 0), n=6)

@icon((6, 40, 0), 5)
def cold_bite():
    blade([(-.8, -.34, .34), (.9, -.36, .38), (1.5, -.16, .28), (1.85, .1, .12)], .15, steel()); i = ice(); random.seed(4); d = dark()
    for k in range(8):
        z = -.62 + k * .28; L = .42 + .3 * random.random(); x = -.32 if z < .9 else -.32 + (z - .9) * .42; a = -84 + random.uniform(-12, 30); lathe([(.05, -.12), (.16, .06), (.12, L * .55), (.005, L)], i, (x, -.05, z), (0, a, 0), n=6, smooth=.01)
    slab([(-.36, -.7), (-.38, .9), (-.18, 1.5), (.08, 1.8), (-.06, 1.2), (-.2, .8), (-.06, .5), (-.2, .2), (-.04, -.1), (-.2, -.4)], .18, M('a8d4ec', .5, glow=('4a94cc', .3)), bev=.02)
    box((1.15, .32, .2), (0, 0, -.88), d, bev=.05); sweep([(0, 0, -.9), (0, 0, -1.6)], .11, hide()); wrap(-1.0, -1.5, .115, leather(), n=5); ball(.17, (0, 0, -1.68), d)
@icon((10, 36, -28), 14)
def sledge_rhythm():
    hammer(2.3, 1.7, .86, iron()); wrap(-1.1, -.5, .1, hide())
    for s in (-1, 1): box((.12, .95, .95), (s * .5, 0, 1.3), dark(), bev=.04)
    lathe([(.11, 0), (.13, .1), (.05, .16)], dark(), (0, 0, 1.68))
@icon((0, 0, 0), 10)
def flint_step():
    m = leather(); h = hide(); puff(spl([(-.5, 1.1), (.28, 1.12), (.26, .3), (.42, -.1), (.98, -.34), (1.16, -.62), (1.1, -.76), (-.5, -.76), (-.58, -.4), (-.44, .1)], 6), .36, m, back=.3, mid=(-.1, -.2), rot=(0, -14, 0))
    T = made(lambda: (slab(spl([(-.62, -.74), (1.16, -.74), (1.18, -.92), (.3, -.94), (.2, -.88), (-.1, -.88), (-.14, -1.02), (-.62, -1.02)], 1), .7, black(), bev=.03), slab([(-.56, 1.22), (.36, 1.24), (.34, .9), (-.54, .88)], .74, h, bev=.1), [box((.82, .78, .13), (-.1, 0, z), h, (0, a, 0), .04) for z, a in ((.42, 6), (-.02, 14))], [box((.17, .1, .2), (.05, -.42, z), iron(), bev=.03) for z in (.41, -.04)], puff(spl([(.55, -.72), (1.2, -.72), (1.17, -.5), (.92, -.3), (.62, -.24)], 4), .42, iron(), back=.38)))
    turn(T, (0, -14, 0)); random.seed(2)
    for x, z, s in ((-.95, -.95, .34), (-1.3, -.5, .22), (-.68, -1.42, .24), (-1.45, -1.2, .16), (-1.05, -.08, .13)): spark(s, (x, -.1, z), x * 50)
@icon((0, 0, 0), 24)
def last_coal():
    rock((.95, .85, .8), (0, 0, .1), M('241614', .9, cracks=('ff5208', 6, 1.8, .085)), 5, .42); a = M('77716c', 1); random.seed(3)
    for i in range(15): t = math.tau * i / 15; rock(random.uniform(.17, .3), (math.cos(t) * 1.0, math.sin(t) * .8, -.52 + random.uniform(-.05, .04)), a, i, .5, sub=2)
@icon((0, 0, 0), 20)
def boil_over():
    c = M('77747a', .75, .1); lathe([(.4, -1), (.62, -.95), (.86, -.4), (.93, .2), (.86, .5), (.98, .55), (.98, .7), (.8, .7), (.78, .4)], c); h = melt(1.0)
    lathe([(.02, .98), (.4, .92), (.7, .78), (.86, .74), (.98, .7), (.9, .6), (.8, .5)], h)
    for a, L, r in ((-128, .95, .17), (-52, .5, .16), (-92, .3, .15)):
        t = math.radians(a); P = [(math.cos(t) * q, math.sin(t) * q, z) for q, z in ((.8, .76), (1.0, .7), (1.04, .5), (.99, .5 - L * .5), (.93, .5 - L))]; sweep(spl(P, 4, False), [r * .9] * 9 + [r * k for k in (.85, .8, .8, .85, .95, 1.1, 1.0, .5)], h)
    for x, z, s in ((-.42, 1.35, .15), (.3, 1.5, .19), (.02, 1.95, .11), (.72, 1.2, .1)): ball(s, (x, 0, z), h)
    for s in (-.3, .28): ball((.3, .3, .24), (s, -.1, .92), h)
@icon((0, 0, 16), 6)
def held_breath():
    m = iron(); d = dark(); puff(spl(mir([(0, 1.12), (.45, 1.05), (.76, .62), (.78, .05), (.6, -.55), (.3, -1.0), (0, -1.1)]), 6), .62, m, back=.2, n=14)
    for s in (-1, 1):
        slab(spl([(-.24, -.02), (.0, -.09), (.24, .02), (.22, .1), (0, .06), (-.22, .1)], 3), .3, void(), (s * .33, -.5, .28), (0, -s * 12, s * 22), 0); sweep(spl([(s * .06, -.64, .34), (s * .35, -.62, .5), (s * .68, -.36, .44)], 5, False), .07, d)
    blade([(-.15, -.12, .12), (.1, -.1, .1), (.6, -.05, .05)], .16, m, (0, -.62, 0)); puff(spl([(-.5, .16), (.5, .16), (.42, -.4), (.2, -.62), (-.2, -.62), (-.42, -.4)], 4), .42, d, (0, -.36, -.3), back=.1)
    for x in (-.24, -.08, .08, .24): box((.07, .1, .42), (x, -.76, -.48), black(), bev=.02)
    for x, z in ((-.42, -.22), (.42, -.22), (-.3, -.72), (.3, -.72)): ball(.065, (x, -.66, z), brass())
@icon((0, 0, 0), 12)
def far_quench():
    turn(made(pail), (0, 50, 0), (-.95, 0, -.95), .92); w = water(); turn(made(lambda: cyl(.62, .05, (0, 0, .5), w)), (0, 50, 0), (-.95, 0, -.95), .92)
    for P, R in (([(-.7, -.75), (-.35, -.4), (.1, .1), (.45, .62), (.85, .95)], .46), ([(-.6, -.85), (-.1, -.62), (.25, -.5), (.6, -.5)], .24)): Q = spl([(x, -.1, z) for x, z in P], 6, False); sweep(Q, [R * (1 - (i / (len(Q) - 1)) ** 1.6) + .01 for i in range(len(Q))], w)
    for x, z, s, a in ((-.1, .75, .16, -28), (.4, 1.12, .2, -45)): drop(s, (x, -.1, z), w, (0, a, 0))
    drop(.85, (1.6, -.1, .55), w, (0, -48, 0)); drop(.15, (.95, -.1, -.12), w, (0, -60, 0))
@icon((0, 0, 0), 16)
def three_strikes():
    box((2.5, .8, .5), (0, 0, -.85), wood(), bev=.07); m = steel()
    for i, (x, h) in enumerate(((-.8, .25), (0, .75), (.8, 1.25))):
        sweep([(x, 0, -.8), (x, 0, h)], .13, m, n=4); lathe([(.15, -.08), (.33, 0), (.36, .1), (.3, .2), (.05, .25)], m, (x, 0, h), n=8, smooth=.3)

@icon((0, 16, 0), 6)
def shard():
    m = M('9ab0c0', .25, .5, wear=1.4, bump=.3)
    for P, d, l in (([(-.1, 1.5), (.42, .6), (.5, -.2), (.15, -1.35), (-.35, -.7), (-.45, .3)], .34, (0, 0, 0)), ([(.62, .55), (.98, -.1), (.8, -.8), (.42, -1.15), (.4, -.2)], .24, (.05, .1, 0)), ([(-.6, .1), (-.5, -.6), (-.35, -1.2), (-.85, -.85), (-.95, -.3)], .22, (0, .1, 0))): puff(P, d, m, l, back=.1, p=1, n=2, smooth=.01)
@icon((0, 0, 10), 10)
def bag():
    m = leather(); h = hide(); c = M('a08c66', .85); puff(spl([(-.34, .5), (.34, .5), (.74, .1), (.98, -.42), (.82, -.94), (.4, -1.08), (-.4, -1.08), (-.82, -.94), (-.98, -.42), (-.74, .1)], 5), .68, m, back=.35, n=14, mid=(0, -.4))
    V = []; n = 60
    for z, r, w in ((.3, .52, .03), (.5, .36, .05), (.62, .38, .07), (.95, .66, .13), (1.02, .6, .12), (.8, .4, .06)): V += [((r + w * math.sin(9 * math.tau * j / n)) * math.cos(math.tau * j / n), (r * .8 + w * math.sin(9 * math.tau * j / n)) * math.sin(math.tau * j / n), z + w * .5 * math.sin(4 * math.tau * j / n)) for j in range(n)]
    put(raw(V, [(i * n + j, i * n + (j + 1) % n, (i + 1) * n + (j + 1) % n, (i + 1) * n + j) for i in range(5) for j in range(n)]), m, smooth=2)
    ring(.42, .07, (0, 0, .5), c, (90, 0, 0), sz=.84); ring(.42, .06, (0, 0, .4), c, (84, 0, 0), sz=.84)
    for q in (-1, 1): sweep(spl([(q * .06, -.42, .46), (q * .24, -.56, .2), (q * .3, -.72, -.1), (q * .36, -.76, -.34)], 5, False), .045, c); ball((.09, .09, .12), (q * .37, -.77, -.4), iron())
    slab([(-.26, -.2), (.2, -.24), (.26, .18), (-.2, .22)], .06, h, (-.42, -.56, -.62), (14, 0, -20), bev=.02)
@icon((0, 0, 0), 52)
def skills():
    c = hide(); p = paper(); box((2.5, 1.95, .1), (0, 0, -.12), c, bev=.05); k = M('2c1e16', wear=0)
    for s in (-1, 1): V = [(0, -.02), (.1, .2), (.4, .3), (.8, .24), (1.14, .12), (1.14, -.06), (0, -.06)]; slab(V if s > 0 else [(-x, z) for x, z in V], 1.75, p, bev=.02)
    for q in range(5): sweep([(-x, -.62 + q * .3, z) for x, z in ((.26, .28), (.5, .3), (.84, .245), (.98 if q else .7, .19))], .034, k)
    T = made(lambda: (slab([(-.07, -.62), (.07, -.62), (.07, .3), (-.07, .3)], .06, k, bev=0), slab([(-.36, .16), (.36, .16), (.36, .52), (-.36, .52)], .06, k, bev=0))); turn(T, (-90, 0, -38)); turn(T, (0, 9, 0), (.62, .0, .29))
    box((.15, 1.0, .05), (.0, -.62, .16), M('8a2018', .8), (-6, 0, 0), .02)
    for x in (-1.2, 1.2):
        for y in (-.92, .92): box((.2, .2, .16), (x, y, -.1), brass(), bev=.03)
@icon((0, 0, 20), 16)
def smith():
    m = iron(); d = dark(); box((1.45, .7, .42), (.1, 0, .5), m, bev=.05); lathe([(.36, 0), (.3, .3), (.16, .7), (.03, 1.0)], m, (-.55, 0, .53), (0, -86, 0), scale=(.62, .95, 1)); box((.42, .56, .3), (.95, 0, .56), m, bev=.05); slab(spl(mir([(0, .35), (.62, .35), (.36, .1), (.3, -.15), (.42, -.42), (.8, -.6), (0, -.6)]), 1), .6, d, bev=.05); box((1.65, .86, .24), (0, 0, -.68), d, bev=.05)
@icon((0, 0, 14), 10)
def merchant():
    b = brass(); lathe([(.5, -1.3), (.52, -1.2), (.2, -1.08), (.09, -.9), (.08, .9), (.14, 1.0), (.1, 1.12), (.02, 1.2)], b); T = made(lambda: (sweep(spl([(-1.05, 0, .72), (-.5, 0, .9), (0, 0, .82), (.5, 0, .9), (1.05, 0, .72)], 5, False), .075, b)))
    turn(T, (0, 9, 0))
    for s, z in ((-1, .85), (1, .52)):
        for k in (-1, 1): sweep([(s * 1.04, 0, z), (s * 1.04 + k * .4, 0, z - .95)], .028, iron())
        lathe([(.02, -.3), (.3, -.22), (.5, 0), (.52, .04), (.4, 0), (.05, -.12)], b, (s * 1.04, 0, z - .98))
    for i in range(3): cyl(.24, .09, (1.04 + .03 * (i % 2), 0, -.45 + i * .1), steel(), bev=.02)
    rock(.22, (-1.04, 0, .0), M('9ab0c0', .3, .4), 2, .5, sub=1)
@icon((0, 24, 0), 8)
def quest():
    p = paper(); box((1.15, .06, 1.9), (0, 0, 0), p, bev=.01); d = M('8c7448', .9)
    for z in (-1, 1): cyl(.2, 1.3, (0, -.08, z), p, (0, 90, 0)); cyl(.13, 1.34, (0, -.08, z), d, (0, 90, 0)); [ball(.13, (s * .78, -.08, z), wood()) for s in (-1, 1)]; cyl(.07, 1.6, (0, -.08, z), wood(), (0, 90, 0))
    for z, w in ((.55, .8), (.32, .7), (.09, .8), (-.14, .5)): box((w, .02, .07), (-.42 + w / 2, -.04, z), M('3c281a', wear=0), bev=0)
    rock((.26, .1, .26), (.26, -.08, -.5), M('9a2218', .5), 1, .25, facet=False); ring(.14, .03, (.26, -.18, -.5), M('c04030', .5))
@icon((0, 0, 0), 24)
def map():
    p = paper(); W = .62
    for i in range(4): x0 = (i - 2) * W; a, b = (0, -.24) if i % 2 == 0 else (-.24, 0); z0, z1 = -.85, .85; put(raw([(x0, a, z0 + a * .4), (x0 + W, b, z0 + b * .4), (x0 + W, b, z1 + b * .4), (x0, a, z1 + a * .4), (x0, a + .05, z0 + a * .4), (x0 + W, b + .05, z0 + b * .4), (x0 + W, b + .05, z1 + b * .4), (x0, a + .05, z1 + a * .4)], [(0, 1, 2, 3), (4, 5, 6, 7), (0, 1, 5, 4), (2, 3, 7, 6), (1, 2, 6, 5), (0, 3, 7, 4)]), p, smooth=0)
    R = lambda x: -.24 * abs((x / W) % 2 - 0 if (x / W) % 2 <= 1 else 2 - (x / W) % 2) - .035
    k = M('3c281a', wear=0)
    for x, z in ((-.98, -.5), (-.76, -.3), (-.5, -.22), (-.22, -.28), (.04, -.12), (.26, .12)): ball((.075, .03, .075), (x, R(x), z), k)
    r = M('a02418', .8)
    for a in (45, -45): box((.52, .04, .13), (.62, R(.62) - .02, .32), r, (0, a, 0), .01)
    for x, z in ((-.85, .35), (-.6, .42)): slab([(-.2, -.15), (0, .22), (.2, -.15)], .03, k, (x, R(x), z), bev=0)
@icon((0, 0, 0), 8)
def leave():
    s = stone(); random.seed(5)
    for q in (-1, 1):
        for i in range(4): box((.36 + random.uniform(-.03, .05), .5, .4), (q * .86, 0, -.9 + i * .42), s, (0, random.uniform(-2, 2), 0), .06)
    for i in range(7): a = math.radians(180 * (i + .5) / 7); box((.36, .5, .43), (math.cos(a) * .86, 0, .62 + math.sin(a) * .86), s, (0, 90 - math.degrees(a) - 90, 0), .06)
    P = [(-.68, -1.1), (.68, -1.1), (.68, .62)] + [(math.cos(math.radians(a)) * .68, .62 + math.sin(math.radians(a)) * .68) for a in range(15, 180, 15)] + [(-.68, .62)]; slab(P, .05, M('c8d6e0', wear=0, glow=('9ab8cc', .55)), (0, .25, 0), bev=0)
    w = wood(); T = made(lambda: (slab([(x + .68, z) for x, z in P], .13, w, bev=.03), [box((1.0, .05, .13), (.6, -.09, z), dark(), bev=.02) for z in (-.65, .5)], ring(.12, .035, (1.05, -.13, -.1), brass()))); turn(T, (0, 0, -58), (-.68, -.05, 0)); box((2.3, .8, .2), (0, -.1, -1.2), s, bev=.05)
@icon((0, 0, 16), 6)
def elder():
    c = M('5d5a62', .95); puff(spl(mir([(0, 1.35), (.42, 1.15), (.72, .6), (.8, 0), (1.05, -.6), (1.15, -1.1), (0, -1.15)]), 6), .5, c, back=.4, mid=(0, .1), n=12); slab(spl(mir([(0, .86), (.36, .7), (.5, .2), (.42, -.3), (0, -.45)]), 5), .1, void(), (0, -.52, 0), bev=0); sweep(spl([(-.5, -.5, -.45), (-.57, -.56, .2), (-.4, -.58, .78), (0, -.6, .98), (.4, -.58, .78), (.57, -.56, .2), (.5, -.5, -.45)], 6, False), .13, c)
    f = M('9a6e50', .8); puff(spl(mir([(0, .62), (.3, .55), (.38, .2), (.3, -.2), (0, -.3)]), 5), .2, f, (0, -.54, 0)); w = M('c8c2b6', .95, scale=8); puff(spl([(-.38, .08), (-.12, -.04), (0, -.1), (.12, -.04), (.38, .08), (.44, -.35), (.3, -.85), (.08, -1.25), (0, -1.45), (-.1, -1.2), (-.3, -.85), (-.44, -.35)], 5), .3, w, (0, -.62, 0)); lathe([(.06, .3), (.09, 0), (.12, -.08), (.04, -.14)], f, (0, -.8, .12), scale=(1, 1.1, 1))
    for s in (-1, 1): sweep([(s * .05, -.78, .3), (s * .2, -.79, .36), (s * .34, -.7, .28)], [.03, .065, .02], w); sweep(spl([(0, -.92, -.1), (s * .2, -.92, -.12), (s * .4, -.82, -.32)], 5, False), [.08] * 8 + [.05, .03, .01], w); ball(.035, (s * .17, -.75, .24), black())
@icon((0, 0, 16), 8)
def lock():
    m = iron(); d = dark(); sweep(spl([(-.5, 0, -.1), (-.5, 0, .5), (-.36, 0, .92), (0, 0, 1.1), (.36, 0, .92), (.5, 0, .5), (.5, 0, -.1)], 7, False), .14, steel()); slab(spl(mir([(0, .12), (.6, .12), (.8, 0), (.82, -.6), (.62, -1.0), (0, -1.14)]), 3), .55, m, bev=.08)
    for z in (-.05, -.86): box((1.5 if z > -.5 else 1.36, .62, .13), (0, 0, z), d, bev=.03)
    cyl(.27, .1, (0, -.29, -.42), brass(), (90, 0, 0)); cyl(.1, .12, (0, -.32, -.36), void(), (90, 0, 0), bev=0); slab([(-.05, 0), (.05, 0), (.09, -.26), (-.09, -.26)], .12, void(), (0, -.32, -.36), bev=0)
@icon((0, 0, 0), 14)
def melt_():
    T = made(lambda: (lathe([(.05, -.5), (.4, -.42), (.62, -.12), (.68, .2), (.74, .22), (.74, .3), (.6, .3), (.56, .1)], iron()), sweep([(0, .0, 0), (.5, 0, .2), (1.0, 0, .55), (1.6, 0, 1.0)], [.12, .15, .13, .15], iron()))); turn(T, (0, -38, 0), (-.05, 0, .45)); h = melt(1)
    sweep(spl([(.1, -.1, .55), (-.4, -.1, .45), (-.68, -.1, .2), (-.76, -.1, -.4), (-.76, -.1, -1.1)], 6, False), [.32] * 5 + [.26, .24, .22, .2, .19, .18] + [.17] * 14, h); lathe([(.02, .16), (.35, .12), (.7, .04), (.85, -.06), (.8, -.14)], h, (-.7, -.05, -1.15), scale=(1, .7, 1)); 
    for x, z, s in ((-1.25, -.75, .09), (-.3, -.8, .08), (-1.12, -.45, .06)): ball(s, (x, -.1, z), h)
@icon((0, 0, 22), 6)
def wear():
    m = iron(); d = dark(); V = 1.14; lathe([(.6, -1.0), (.7, -.95), (.68, -.6), (.74, -.1), (.76, .3), (.68, .7), (.46, 1.0), (.2, 1.14), (.02, 1.18)], m, scale=(1, V, 1))
    def shell(P, out, mat):   # a flat shape laid on the round front
        n = len(P); f = lambda x, z, o: (x, -math.sqrt(max(0, (.76 + o) ** 2 - x * x)) * V, z); W = [f(x, z, out) for x, z in P]
        put(raw(W + [f(x, z, -.2) for x, z in P], [tuple(range(n)), tuple(range(n, 2 * n))] + [(i, (i + 1) % n, n + (i + 1) % n, n + i) for i in range(n)]), mat, smooth=.5)
    for q in (-1, 1): shell([(q * x, z) for x, z in ((.12, .2), (.3, .22), (.5, .16), (.52, -.02), (.3, -.06), (.12, -.06))], .03, void())
    shell([(-.12, .2), (.12, .2), (.12, -.4), (.14, -1.02), (-.14, -1.02), (-.12, -.4)], .03, void())
    b = brass(); rim = lambda P: sweep([(x, -math.sqrt(max(0, .81 ** 2 - x * x)) * V, z) for x, z in spl(P, 6, False)], .05, b)
    for q in (-1, 1): rim([(q * .17, -1.0), (q * .17, -.5), (q * .2, -.12), (q * .5, -.09), (q * .6, .06), (q * .5, .24), (q * .25, .3), (0, .24)])
    sweep(spl([(0, -.86, .32), (0, -.8, .75), (0, -.48, 1.12), (0, 0, 1.26), (0, .5, 1.1)], 6, False), .1, d)
    for x in (-.62, -.45, .45, .62): ball(.05, (x, -math.sqrt(.75 ** 2 - x * x) * V, -.82), b)
@icon((0, 0, 0), 8)
def settings():
    m = iron(); P = []
    for i in range(8):
        for a, r in ((-15, .84), (-10, 1.16), (10, 1.16), (15, .84)): t = math.radians(i * 45 + a); P.append((math.sin(t) * r, math.cos(t) * r))
    slab(P, .34, m, rot=(0, 11, 0), bev=.05); ring(.66, .09, (0, -.17, 0), dark()); cyl(.38, .5, (0, 0, 0), dark(), (90, 0, 0)); cyl(.2, .54, (0, 0, 0), void(), (90, 0, 0), v=6, bev=0)
    for i in range(4): t = math.radians(45 + i * 90); ball(.075, (math.sin(t) * .52, -.18, math.cos(t) * .52), brass())
@icon((0, 0, 14), 6, .78)
def heart():
    m = M('861616', .55, .15, glow=('4a0404', .2), bump=.8, scale=2.6); puff(spl([(0, .55), (.3, .88), (.7, .86), (.96, .5), (.88, .02), (.5, -.5), (.0, -1.05), (-.5, -.5), (-.88, .02), (-.96, .5), (-.7, .86), (-.3, .88)], 5), .56, m, back=.3, mid=(0, 0), n=14); d = iron()
    sweep(spl([(-.95, -.02, .42), (-.6, -.52, .16), (0, -.63, -.05), (.55, -.5, -.1), (.8, -.05, -.18)], 6, False), .1, d, flat=.45); sweep(spl([(.52, -.1, .9), (.42, -.42, .55), (.1, -.62, 0), (-.18, -.42, -.55), (-.3, -.05, -.78)], 6, False), .1, d, flat=.45); ball((.13, .09, .13), (.06, -.7, -.05), brass())

@icon((0, 0, 14), 8)
def ashford_fields():
    w = wood(); c = M('625244', .95); s = M('b8964e', .9, scale=9); sweep([(0, .05, -1.5), (0, .05, 1.0)], .08, w); sweep([(-1.2, 0, .34), (0, 0, .4), (1.2, 0, .22)], .07, w)
    puff(spl([(-.28, .55), (.28, .55), (1.0, .46), (1.04, .02), (.42, .08), (.5, -.5), (.62, -.92), (.3, -.78), (.12, -1.02), (-.1, -.8), (-.36, -1.0), (-.6, -.85), (-.42, -.2), (-.42, .1), (-1.0, .1), (-1.04, .52)], 4), .28, c, back=.12, mid=(0, .28)); sweep([(-.44, -.2, -.2), (0, -.32, -.24), (.44, -.2, -.2)], .06, hide()); ball((.36, .33, .4), (0, -.05, .86), M('a08a60', .95)); lathe([(.78, -.05), (.8, .02), (.4, .1), (.3, .42), (.12, .7), (.02, .74)], hide(), (0, -.03, 1.1), (0, 9, 0)); random.seed(7)
    for q in (-1, 1):
        ball((.075, .05, .09), (q * .13, -.35, .9), black())
        for i in range(5): lathe([(.05, 0), (.045, .2), (.004, .42)], s, (q * .98, -.05, .28), (0, q * (90 + random.uniform(-34, 34)), 0), n=6)
    for i in range(8):
        x = -1.05 + i * .3; h = random.uniform(-1.05, -.5) + abs(x) * .25; b = random.uniform(-.1, .2); y = -.25 + .2 * (i % 2); sweep(spl([(x, y, -1.55), (x + b * .3, y, (h - 1.5) / 2), (x + b, y, h)], 5, False), .035, s); lathe([(.03, 0), (.11, .12), (.1, .3), (.01, .52)], s, (x + b, y, h - .05), (0, b * 90, 0), n=8)
    box((2.3, .6, .12), (0, -.1, -1.56), M('3c322a', .95), bev=.05)
@icon((0, 0, 14), 16)
def old_mine():
    s = M('5a5a62', .95); w = wood(); random.seed(8)
    for x, y, z, r in ((-.95, .35, -.55, .62), (.98, .35, -.5, .62), (-.62, .4, .3, .62), (.62, .4, .35, .6), (0, .5, .75, .66), (-1.25, .1, -.9, .34), (1.3, .1, -.9, .32)): rock((r * 1.1, r, r), (x, y, z), s, x * 3 + z, .45, sub=2)
    slab([(-.6, -1.1), (.6, -1.1), (.5, .3), (-.5, .3)], .06, void(), (0, -.2, 0), bev=0)
    for q in (-1, 1): box((.22, .26, 1.6), (q * .62, -.35, -.35), w, (0, q * -5, 0), .04)
    box((1.75, .3, .25), (0, -.37, .5), w, (0, 2, 0), .04); T = made(lambda: (box((.6, .5, .36), (0, 0, 0), iron(), bev=.05), rock((.3, .22, .2), (0, 0, .2), M('9a7a40', .5, .4), 4, .5, sub=1), [cyl(.12, .06, (x, -.28, -.24), black(), (90, 0, 0)) for x in (-.18, .18)])); turn(T, (0, 0, 0), (0, -.8, -.72), 1.45)
    for q in (-1, 1): box((.05, 1.0, .06), (q * .2, -.8, -1.15), iron(), bev=.01)
@icon((0, 0, 16), 8)
def burned_village():
    c = M('302a28', .95, cracks=('ff5a10', .9, 2.6, .02)); s = M('6a676a', .95); random.seed(3); box((.42, .42, 2.5), (.62, .45, .1), s, bev=.05); box((.58, .56, .18), (.62, .45, 1.36), s, bev=.05)
    for x, h, a in ((-.85, 1.25, 0), (.85, 1.0, 3)): box((.24, .24, h), (x, 0, -1.1 + h / 2), c, (0, a, 0), .04)
    box((2.1, .22, .22), (0, 0, .12), c, (0, 2, 0), .04); box((.22, .24, 1.62), (-.52, 0, .66), c, (0, 46, 0), .04); box((.22, .24, 1.1), (.34, 0, .82), c, (0, -46, 0), .04); box((.16, .16, .95), (-.05, .02, .55), c, bev=.03); box((.17, .17, 1.1), (.5, -.12, -.6), c, (0, -38, 0), .03)
    flames(FL, .3, (-.2, .1, -1.05), .95, 1.0); flames([(-a, b) for a, b in FL], .25, (.3, -.02, -1.05), .6, 1.0)
    for i in range(8): rock(random.uniform(.13, .24), (-1.05 + i * .3, -.3 + random.uniform(-.05, .1), -1.1), s, i, .5, sub=2)
@icon((0, 0, 0), 10)
def forge_depths():
    s = M('5e5c62', .95); random.seed(9); puff(spl(mir([(0, .95), (.6, .9), (.98, .45), (1.12, -.3), (1.2, -1.05), (0, -1.05)]), 3), .5, M('46444a', .95), back=.4, mid=(0, -.2))
    for r in range(5):
        for x in (-1, -.5, 0, .5, 1):
            z = -.92 + r * .4; X = (x + (.25 if r % 2 else 0)) * (1 - .1 * r)
            if (abs(X) < .62 and z < .3) or abs(X) > 1.12 - .13 * r: continue
            box((.46, .4, .35), (X, -.42 + abs(X) * .25, z), s, (random.uniform(-3, 3), random.uniform(-3, 3), X * 22), .06)
    slab(spl([(-.58, -1.05), (.58, -1.05), (.6, -.3), (.36, .18), (0, .32), (-.36, .18), (-.6, -.3)], 1), .1, M('200a04', glow=('ff5a10', .5), wear=0), (0, -.42, 0), bev=0); flames(FL, .16, (0, -.5, -1.0), .82, 1.0)
    for i in range(7): a = math.radians(180 * i / 6); box((.24, .34, .33), (math.cos(a) * .64, -.62, -.25 + math.sin(a) * .62), dark(), (0, -math.degrees(a), 0), .05)
    for x in (-.4, -.13, .13, .4): box((.07, .08, .6), (x, -.68, -.82), black(), bev=.02)
    box((1.6, .3, .16), (0, -.62, -1.1), dark(), bev=.04); box((.62, .5, .75), (0, 0, 1.2), s, bev=.06); box((.8, .62, .2), (0, 0, 1.6), dark(), bev=.05)

def arc(R, w, a0, a1, m, loc=(0, 0, 0)):
    """The trail of a blade: full width at angle a0, where the blade is, and a point at a1."""
    o, n = [], 30
    for i in range(n + 1): t = math.radians(a0 + (a1 - a0) * i / n); o.append((math.cos(t) * R, math.sin(t) * R))
    for i in range(n, -1, -1): u = i / n; t = math.radians(a0 + (a1 - a0) * u); r = R - w * (1 - u) ** .8; o.append((math.cos(t) * r, math.sin(t) * r))
    slab(o, .08, m, loc, bev=0)
@icon((0, 0, 0), 4)
def hew():
    T = made(lambda: [o.data.transform(Matrix.Diagonal((1.7, 1.5, 1, 1))) for o in model('sword.glb', 3.1, sword_cols())]); turn(T, (0, 0, 0), (0, 0, .95)); turn(T, (0, 58, 0)); arc(2.5, 1.0, 43, 150, M('000000', fire=('ffb040', 'ff6a10', 'b02806'), glow=1), (0, .2, 0))
@icon((0, 0, 0), 4)
def slagshot():
    T = made(lambda: (rock(.62, (0, -.1, 0), M('2c1814', .8, cracks=('ff5a10', 6, 2.0, .14)), 6, .4), [sweep(spl([(x * .3, 0, .3), (x, 0, L * .55), (x * 1.15 + b, 0, L)], 6, False), [r * (1 - (i / 12) ** 1.4) + .01 for i in range(13)], M('000000', fire=('ffc860', 'ff6a10', '8a1c04'), glow=1)) for x, L, r, b in ((-.38, 1.5, .26, .1), (.02, 2.5, .42, .12), (.4, 1.7, .26, -.05))])); turn(T, (0, -128, 0))
    for x, z, s in ((-.35, 1.0, .1), (.55, -.85, .09), (-1.3, .15, .08)): rock(s, (x, 0, z), melt(1), x, .4, sub=1)
@icon((0, 38, 0), 16)
def rivet():
    lathe([(.02, -1.75), (.16, -1.3), (.24, -1.0), (.25, .5)], M('000000', fire=('ffb040', 'ff6a10', '4a1206'), glow=1), n=24); d = dark(); T = made(lambda: (box((1.7, 1.3, .24), (0, 0, 0), d, bev=.06), [ball(.09, (x, y, .13), brass()) for x in (-.64, .64) for y in (-.45, .45)])); turn(T, (0, -10, 0), (0, 0, -.3)); cyl(.4, .1, (0, 0, -.12), iron(), (0, -10, 0))
    lathe([(.26, .42), (.62, .46), (.68, .62), (.6, .86), (.36, 1.06), (.02, 1.12)], steel(), n=28)
@icon((0, 0, 0), 14)
def fire_front():
    for x, s, y in ((-1.15, .66, .15), (1.15, .7, .15), (-.55, 1.0, .1), (.6, 1.06, .1), (0, 1.3, 0)): flames(FL if x >= 0 else [(-a, b) for a, b in FL], .3, (x, y, -.6), s)
    random.seed(5)
    for i in range(11): rock(random.uniform(.14, .22), (-1.5 + i * .3, -.3, -.7 + random.uniform(-.04, .04)), M('4a4240', .95), i, .5, sub=2)
@icon((0, 0, 0), 6)
def dash():
    puff([(1.35, 0), (.1, .95), (.32, .22), (-.1, 0), (.32, -.22), (.1, -.95)], .24, steel(), back=.1, p=1, mid=(.55, 0), n=2, smooth=.01); m = M('7e98ae', .7, glow=('5a82a8', .25), wear=.2)
    for z, x0, L, r in ((.52, -.12, 1.15, .1), (0, -.28, 1.6, .15), (-.52, -.12, .95, .1)): sweep([(x0, 0, z), (x0 - L * .3, 0, z), (x0 - L, 0, z)], [r, r * .85, .01], m, flat=.6)
@icon((0, 0, 0), 12)
def quench():
    pail(); cyl(.64, .05, (0, 0, .46), water()); T = made(lambda: (blade([(-1.0, -.24, .24), (.62, -.27, .27), (.72, -.2, .2)], .1, M('000000', fire=('ffd080', 'ff7a18', 'a83410'), glow=1)), box((.98, .24, .19), (0, 0, .78), iron(), bev=.05), sweep([(0, 0, .8), (0, 0, 1.38)], .11, hide()), wrap(.92, 1.3, .115, leather(), n=4), ball(.18, (0, 0, 1.46), iron()))); turn(T, (0, 17, 0), (.05, 0, 1.12)); s = steam(); w = water()
    for a in range(9): t = math.radians(a * 40 + 10); lathe([(.09, 0), (.07, .16), (.01, .4)], w, (math.cos(t) * .5, math.sin(t) * .5, .45), (math.sin(t) * -24, math.cos(t) * 28, 0), n=8, smooth=2)
    for x, z, q in ((-.55, .75, .3), (-.78, 1.1, .34), (-.6, 1.5, .28), (-.8, 1.85, .2), (.75, .8, .27), (.98, 1.12, .24), (.9, 1.45, .17), (-.25, .7, .24), (.35, .65, .24)): rock(q * 1.2, (x, -.35, z), s, x * 9 + z, .7, facet=False)

I['melt'] = I.pop('melt_')

# ---- camera, light, picture ----
def draw(key):
    bpy.ops.wm.read_factory_settings(use_empty=True); sc = bpy.context.scene; f, rot, el, gain, fill = I[key]; f(); T = Euler([math.radians(a) for a in rot]).to_matrix().to_4x4()
    for o in sc.objects:
        if o.type == 'MESH': o.matrix_world = T
    bpy.context.view_layer.update(); e = math.radians(el); right, up = Vector((1, 0, 0)), Vector((0, math.sin(e), math.cos(e))); us, vs = [], []
    for o in sc.objects:
        if o.type == 'MESH':
            for v in o.data.vertices: p = T @ v.co; us.append(p.dot(right)); vs.append(p.dot(up))
    w = max(max(us) - min(us), max(vs) - min(vs)); cam = bpy.data.cameras.new('c'); cam.type = 'ORTHO'; cam.ortho_scale = w / fill; cam.clip_end = 100; co = bpy.data.objects.new('c', cam); sc.collection.objects.link(co); sc.camera = co
    co.rotation_euler = (math.pi / 2 - e, 0, 0); co.location = right * (max(us) + min(us)) / 2 + up * (max(vs) + min(vs)) / 2 - Vector((0, math.cos(e), -math.sin(e))) * 20
    def sun(rot, e, c, ang): l = bpy.data.lights.new('s', 'SUN'); l.energy = e; l.color = c; l.angle = ang; o = bpy.data.objects.new('s', l); o.rotation_euler = [math.radians(r) for r in rot]; sc.collection.objects.link(o)
    sun((48, 0, -42), 4.6, (1, .8, .58), .25); sun((-62, 0, 200), 5, (.45, .62, 1), .1); sun((78, 0, 62), .8, (.5, .62, .9), .6)
    wd = bpy.data.worlds.new('w'); sc.world = wd; wd.use_nodes = True; bg = wd.node_tree.nodes['Background']; bg.inputs[0].default_value = (.2, .2, .25, 1); bg.inputs[1].default_value = .8
    r = sc.render; r.engine = 'CYCLES'; cy = sc.cycles; cy.samples = 32; cy.use_denoising = True; cy.device = 'CPU'; cy.max_bounces = 3; r.film_transparent = True; r.resolution_x = r.resolution_y = 256; sc.view_settings.view_transform = 'Standard'; r.image_settings.file_format = 'PNG'; r.image_settings.color_mode = 'RGBA'
    tmp = os.path.join(bpy.app.tempdir, key + '.png'); r.filepath = tmp; bpy.ops.render.render(write_still=True); im = Image.open(tmp).convert('RGBA').resize((128, 128), Image.LANCZOS)
    a = im.getchannel('A'); rgb = im.convert('RGB'); lum = sorted(l for l, q in zip(rgb.convert('L').getdata(), a.getdata()) if q > 128); p = lum[int(len(lum) * .9)]; g = min(1.35, max(.75, 158 / max(p, 1))) * gain
    rgb = rgb.point(lambda v: min(255, int(v * g))).filter(ImageFilter.UnsharpMask(1.2, 60, 2)); im = Image.merge('RGBA', (*rgb.split(), a)); os.makedirs(OUT, exist_ok=True)
    for q in (86, 82, 76, 70, 62, 54, 46):
        b = io.BytesIO(); im.save(b, 'WEBP', quality=q, method=6, alpha_quality=80)
        if b.tell() < 5000: break
    open(os.path.join(OUT, key + '.webp'), 'wb').write(b.getvalue()); print('ICON', key, b.tell(), 'q', q, 'gain', round(g, 2), flush=True)
for k in sys.argv[1:] or KEYS: draw(k)
