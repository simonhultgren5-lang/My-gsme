"""Building blocks: worn materials, stones, beams, branches, chains. Metres; a runs along a wall, b away from the viewer, z up."""
import random, os
from common import *
import bmesh
from mathutils import Vector, Matrix, noise as mn
KK = os.environ.get('KAYKIT', '') + '/'; LOW = os.environ.get('LOWPOLY', '') + '/'
MATS = {}
def mat(name, c1, c2=None, rough=.8, metal=0, scale=2.2, grain=False, edge=.35, vary=.3, glow=None, soot=0., cracks=None, src=None):
    """Two tones in broad stains, dark creases, light worn edges, rough bumps, a shift from piece to piece."""
    if name in MATS: return MATS[name]
    m = bpy.data.materials.new(name); m.use_nodes = True; nt = m.node_tree; b = nt.nodes['Principled BSDF']; N = nt.nodes.new; L = nt.links.new; MATS[name] = m
    tc = N('ShaderNodeTexCoord'); oi = N('ShaderNodeObjectInfo'); mp = N('ShaderNodeMapping'); L(tc.outputs['Object'], mp.inputs[0]); cm = N('ShaderNodeCombineXYZ'); mu = N('ShaderNodeMath'); mu.operation = 'MULTIPLY'; mu.inputs[1].default_value = 37; L(oi.outputs['Random'], mu.inputs[0])
    for i in range(3): L(mu.outputs[0], cm.inputs[i])
    L(cm.outputs[0], mp.inputs[1]); mp.inputs[3].default_value = (.18, 1, 1) if grain else (1, 1, 1)
    no = N('ShaderNodeTexNoise'); no.inputs['Scale'].default_value = scale * (3.2 if grain else 1); no.inputs['Detail'].default_value = 9; no.inputs['Roughness'].default_value = .68; L(mp.outputs[0], no.inputs['Vector'])
    ra = N('ShaderNodeValToRGB'); e = ra.color_ramp.elements; e[0].position = .36; e[0].color = lin(c1) + (1,); e[1].position = .66; e[1].color = lin(c2 or c1) + (1,); L(no.outputs[0], ra.inputs[0]); c = ra.outputs[0]
    def mul(p, q):
        n = N('ShaderNodeVectorMath'); n.operation = 'MULTIPLY'
        for i, v in enumerate((p, q)):
            if isinstance(v, tuple): n.inputs[i].default_value = v
            else: L(v, n.inputs[i])
        return n.outputs[0]
    if src: c = mul(src(nt), mul(c, (2.6, 2.6, 2.6)))
    mr = N('ShaderNodeMapRange'); mr.inputs['To Min'].default_value = 1 - vary; mr.inputs['To Max'].default_value = 1 + vary; L(oi.outputs['Random'], mr.inputs[0]); c = mul(c, mr.outputs[0])
    if soot:  # blacker towards the top
        g = N('ShaderNodeNewGeometry'); sx = N('ShaderNodeSeparateXYZ'); L(g.outputs['Position'], sx.inputs[0]); ad = N('ShaderNodeMath'); ad.operation = 'MULTIPLY_ADD'; ad.inputs[1].default_value = 1.6; L(no.outputs[0], ad.inputs[0]); L(sx.outputs[2], ad.inputs[2])
        q = N('ShaderNodeMapRange'); q.inputs['From Min'].default_value = 1.3; q.inputs['From Max'].default_value = 2.6; q.inputs['To Min'].default_value = 1; q.inputs['To Max'].default_value = 1 - soot; L(ad.outputs[0], q.inputs[0]); c = mul(c, q.outputs[0])
    ao = N('ShaderNodeAmbientOcclusion'); ao.inputs['Distance'].default_value = .22; ao.samples = 4; pw = N('ShaderNodeMath'); pw.operation = 'POWER'; pw.inputs[1].default_value = 1.5; L(ao.outputs[1], pw.inputs[0]); c = mul(c, pw.outputs[0])
    ed = N('ShaderNodeAmbientOcclusion'); ed.inside = True; ed.inputs['Distance'].default_value = .05; ed.samples = 4; er = N('ShaderNodeMapRange'); er.inputs['From Min'].default_value = .85; er.inputs['From Max'].default_value = .35; er.inputs['To Min'].default_value = 1; er.inputs['To Max'].default_value = 1 + edge * 2; L(ed.outputs[1], er.inputs[0]); c = mul(c, er.outputs[0]); L(c, b.inputs['Base Color'])
    b.inputs['Roughness'].default_value = rough; b.inputs['Metallic'].default_value = metal; bu = N('ShaderNodeBump'); bu.inputs['Strength'].default_value = .55; bu.inputs['Distance'].default_value = .05; L(no.outputs[0], bu.inputs['Height']); L(bu.outputs[0], b.inputs['Normal'])
    if cracks:
        h, power, sc_, wide = cracks; vo = N('ShaderNodeTexVoronoi'); vo.feature = 'DISTANCE_TO_EDGE'; vo.inputs['Scale'].default_value = sc_; mv = N('ShaderNodeMix'); mv.data_type = 'VECTOR'; mv.inputs[0].default_value = .16; L(mp.outputs[0], mv.inputs[4]); L(no.outputs[1], mv.inputs[5]); L(mv.outputs[1], vo.inputs['Vector'])
        r = N('ShaderNodeMapRange'); r.inputs['From Max'].default_value = wide; r.inputs['To Min'].default_value = power; r.inputs['To Max'].default_value = 0; L(vo.outputs[0], r.inputs[0]); b.inputs['Emission Color'].default_value = lin(h) + (1,); L(r.outputs[0], b.inputs['Emission Strength'])
    if glow: b.inputs['Emission Color'].default_value = lin(glow[0]) + (1,); b.inputs['Emission Strength'].default_value = glow[1]
    if len(glow or ()) > 2:  # molten: bright veins in a darker skin
        gr = N('ShaderNodeValToRGB'); e = gr.color_ramp.elements; e[0].position = .4; e[0].color = lin(glow[2]) + (1,); e[1].position = .62; e[1].color = lin(glow[0]) + (1,); L(no.outputs[0], gr.inputs[0]); L(gr.outputs[0], b.inputs['Emission Color'])
    return m
class Kit:
    """Collects the pieces of one picture under a pivot."""
    def __init__(s, seed): s.r = random.Random(seed); s.obs = []; s.piv = bpy.data.objects.new('p', None); bpy.context.scene.collection.objects.link(s.piv)
    def add(s, me, m, loc=(0, 0, 0), rot=(0, 0, 0), smooth=False):
        o = bpy.data.objects.new('o', me); bpy.context.scene.collection.objects.link(o); o.location = loc; o.rotation_euler = rot; o.parent = s.piv
        if m: me.materials.clear(); me.materials.append(m)
        if smooth: me.polygons.foreach_set('use_smooth', [True] * len(me.polygons))
        s.obs.append(o); return o
    def rough(s, bm, k, f, keep=None):
        off = Vector([s.r.uniform(-90, 90) for _ in range(3)])
        for v in bm.verts: v.co += mn.noise_vector(v.co * f + off) * k
    def stone(s, m, loc, size, rot=(0, 0, 0), k=.05, f=2.4, cuts=3, bev=.18, smooth=False):
        """A block; loc is the middle of its foot."""
        bm = bmesh.new(); bmesh.ops.create_cube(bm, size=1); w = min(size)
        for v in bm.verts: v.co = Vector((v.co.x * size[0], v.co.y * size[1], v.co.z * size[2]))
        bmesh.ops.bevel(bm, geom=list(bm.edges), offset=w * bev, segments=2 if bev > .1 else 1, affect='EDGES'); bmesh.ops.triangulate(bm, faces=list(bm.faces)); 
        for _ in range(cuts - 1): bmesh.ops.subdivide_edges(bm, edges=[e for e in bm.edges if e.calc_length() > .16], cuts=1)
        s.rough(bm, k, f); s.rough(bm, k * .4, f * 3.4); me = bpy.data.meshes.new('m'); bm.to_mesh(me); bm.free(); return s.add(me, m, (loc[0], loc[1], loc[2] + size[2] / 2), rot, smooth)
    def boulder(s, m, loc, size, k=.16, f=1.6, sub=3, rot=None):
        bm = bmesh.new(); bmesh.ops.create_icosphere(bm, subdivisions=sub, radius=.5); off = Vector([s.r.uniform(-90, 90) for _ in range(3)])
        for v in bm.verts: n = mn.cell_vector(v.co * f + off); v.co += (mn.noise_vector(v.co * f * 1.5 + off) * k + mn.noise_vector(v.co * f * 5 + off) * k * .25)
        for v in bm.verts: v.co = Vector((v.co.x * size[0], v.co.y * size[1], v.co.z * size[2]))
        me = bpy.data.meshes.new('m'); bm.to_mesh(me); bm.free(); return s.add(me, m, (loc[0], loc[1], loc[2] + size[2] * .4), rot or (0, 0, s.r.uniform(0, 6)))
    def beam(s, m, p, q, w=.14, h=None, k=.018, roll=0.):
        """A squared timber from p to q. Its grain follows its length."""
        p, q = Vector(p), Vector(q); d = q - p; L = d.length; bm = bmesh.new(); bmesh.ops.create_cube(bm, size=1); h = h or w
        for v in bm.verts: v.co = Vector((v.co.x * L, v.co.y * w, v.co.z * h))
        bmesh.ops.bevel(bm, geom=list(bm.edges), offset=min(w, h) * .14, segments=1, affect='EDGES'); bmesh.ops.subdivide_edges(bm, edges=[e for e in bm.edges if e.calc_length() > L * .4], cuts=max(2, int(L / .16))); s.rough(bm, k, 3.2); s.rough(bm, k * .5, 11)
        me = bpy.data.meshes.new('m'); bm.to_mesh(me); bm.free(); o = s.add(me, m); X = d.normalized(); Y = Vector((0, 0, 1)).cross(X); Y = Y.normalized() if Y.length > .01 else Vector((0, 1, 0)); Z = X.cross(Y); o.matrix_basis = Matrix.Translation((p + q) / 2) @ Matrix((X, Y, Z)).transposed().to_4x4() @ Matrix.Rotation(roll, 4, 'X'); return o
    def tube(s, m, pts, r0, r1=None, n=8, k=0., cap=True):
        """A round limb through points, thinner towards its end."""
        P = [Vector(p) for p in pts]; r1 = r0 if r1 is None else r1; bm = bmesh.new(); rings = []; off = Vector([s.r.uniform(-90, 90) for _ in range(3)])
        for i, p in enumerate(P):
            t = (P[min(i + 1, len(P) - 1)] - P[max(i - 1, 0)]).normalized(); u = t.orthogonal().normalized() if i == 0 else (u - t * u.dot(t)).normalized(); w = t.cross(u); r = r0 + (r1 - r0) * i / (len(P) - 1); ring = []
            for j in range(n):
                a = j * math.tau / n; q = p + (u * math.cos(a) + w * math.sin(a)) * r
                if k: q += mn.noise_vector(q * 5 + off) * k * min(1, r / r0 + .2)
                ring.append(bm.verts.new(q))
            rings.append(ring)
        for A, B in zip(rings, rings[1:]):
            for j in range(n): bm.faces.new((A[j], A[(j + 1) % n], B[(j + 1) % n], B[j]))
        if cap: bm.faces.new(rings[0][::-1]); bm.faces.new(rings[-1])
        me = bpy.data.meshes.new('m'); bm.to_mesh(me); bm.free(); return s.add(me, m, smooth=n > 6)
    def lathe(s, m, prof, loc=(0, 0, 0), n=20, k=0.):
        """A turned shape from (radius, height) pairs."""
        bm = bmesh.new(); R = [[bm.verts.new((r * math.cos(j * math.tau / n), r * math.sin(j * math.tau / n), z)) for j in range(n)] for r, z in prof]
        for A, B in zip(R, R[1:]):
            for j in range(n): bm.faces.new((A[j], A[(j + 1) % n], B[(j + 1) % n], B[j]))
        if k: s.rough(bm, k, 4)
        me = bpy.data.meshes.new('m'); bm.to_mesh(me); bm.free(); return s.add(me, m, loc)
    def ring(s, m, loc, R, r, rot=(0, 0, 0), stretch=1., n=18):
        pts = [(math.cos(i * math.tau / n) * R, math.sin(i * math.tau / n) * R * stretch, 0) for i in range(n + 1)]; o = s.tube(m, pts, r, n=6, cap=False); o.location = loc; o.rotation_euler = rot; return o
    def chain(s, m, p, q, sag=0., L=.13, r=.018):
        p, q = Vector(p), Vector(q); n = max(2, int(((q - p).length + sag) / (L * .72)))
        for i in range(n):
            t = (i + .5) / n; c = p.lerp(q, t) - Vector((0, 0, sag * 4 * t * (1 - t))); d = (q - p) - Vector((0, 0, sag * 4 * (1 - 2 * t))); o = s.ring(m, (0, 0, 0), L * .3, r, n=10, stretch=1.7); Y = d.normalized(); X = Y.orthogonal().normalized(); o.matrix_basis = Matrix.Translation(c) @ Matrix((X, Y, X.cross(Y))).transposed().to_4x4() @ Matrix.Rotation(math.pi / 2 * (i % 2) + .4, 4, 'Y')
    def rubble(s, m, n, a, b, size, z=0.):
        for _ in range(n): q = s.r.uniform(*size); s.stone(m, (s.r.uniform(*a), s.r.uniform(*b), z - q * .15), (q * s.r.uniform(.8, 1.5), q, q * s.r.uniform(.5, .9)), (s.r.uniform(-.3, .3), s.r.uniform(-.3, .3), s.r.uniform(0, 6)), k=q * .12, f=5, cuts=2)
    def tree(s, m, h, r, lean=(0, 0), depth=4, twig=.012):
        def grow(p, d, L, r, k):
            pts = [p]; n = 5
            for i in range(n): d = (d + Vector([s.r.uniform(-.22, .22) for _ in range(3)]) + Vector((0, 0, .05))).normalized(); pts.append(pts[-1] + d * L / n)
            r1 = r * .58; s.tube(m, pts, r, max(twig * .5, r1), n=9 if r > .08 else 6, k=r * .3)
            if k:
                for i in range(2 if k < depth else 3):
                    j = s.r.randint(2, n) if i else n; ax = Vector([s.r.uniform(-1, 1), s.r.uniform(-1, 1), s.r.uniform(-.1, .55)]); grow(pts[j], (d * .75 + ax * .85).normalized(), L * s.r.uniform(.55, .8), max(twig, r1 * s.r.uniform(.6, .9)), k - 1)
        for i in range(5): a = i * 1.26 + s.r.uniform(-.3, .3); s.tube(m, [(0, 0, r * 1.4), (math.cos(a) * r * 1.5, math.sin(a) * r * 1.5, r * .4), (math.cos(a) * r * 3, math.sin(a) * r * 3, -.06)], r * .55, r * .2, k=r * .2)
        grow(Vector((0, 0, 0)), Vector((lean[0], lean[1], 1)).normalized(), h * .42, r, depth)
    def model(s, path, h=None, w=None, loc=(0, 0, 0), rot=0., tint=('6a5f55', '8f8272'), sat=.35, rough=.8, metal=0., tilt=(0, 0), hide=(), open=None, soot=0.):
        """A CC0 model, muted and worn like everything else; h: height or w: greatest width, in metres."""
        old = set(bpy.data.objects); bpy.ops.import_scene.gltf(filepath=path); new = [o for o in bpy.data.objects if o not in old]; bpy.context.view_layer.update(); e = bpy.data.objects.new('e', None); bpy.context.scene.collection.objects.link(e)
        ms = [o for o in new if o.type == 'MESH' and not o.name.startswith('Icosphere')]; P = [o.matrix_world @ v.co for o in ms for v in o.data.vertices]; lo = [min(p[i] for p in P) for i in range(3)]; hi = [max(p[i] for p in P) for i in range(3)]; k = h / (hi[2] - lo[2]) if h else w / max(hi[0] - lo[0], hi[1] - lo[1])
        if open: open(new)
        for o in new:
            if o.parent is None: M_ = o.matrix_world.copy(); o.parent = e; o.matrix_basis = Matrix.Translation((-(lo[0] + hi[0]) / 2, -(lo[1] + hi[1]) / 2, -lo[2])) @ M_
            if o not in ms: o.hide_render = True
        e.scale = (k, k, k); e.location = loc; e.rotation_euler = (*tilt, rot); e.parent = s.piv
        for o in ms:
            for sl in o.material_slots:
                b = next((n for n in sl.material.node_tree.nodes if n.type == 'BSDF_PRINCIPLED'), None) if sl.material else None
                if not b: continue
                inp = b.inputs['Base Color']; img = None; q = inp.links[0].from_node if inp.links else None
                while q and q.type != 'TEX_IMAGE': q = next((l.from_node for i in q.inputs for l in i.links), None)
                img = q.image if q else None; dv = tuple(inp.default_value)
                def src(nt, img=img, dv=dv):
                    hs = nt.nodes.new('ShaderNodeHueSaturation'); hs.inputs['Saturation'].default_value = sat
                    if img: t = nt.nodes.new('ShaderNodeTexImage'); t.image = img; nt.links.new(t.outputs[0], hs.inputs['Color'])
                    else: hs.inputs['Color'].default_value = dv
                    return hs.outputs[0]
                key = sl.material.name + path[-20:] + str(sat) + tint[0]; sl.material = mat(key, *tint, rough=rough, metal=metal, scale=1.6 / k, vary=.1, src=src, soot=soot)
            s.obs.append(o)
        return ms
