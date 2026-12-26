"""Draws one figure from cast.py in eight directions: render.py <name> <out dir> <cell px> [preview]"""
import bpy, sys, math, os, time
from mathutils import Vector, Matrix
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from cast import CAST, S as MODELS
name, out, size = sys.argv[1], sys.argv[2], int(sys.argv[3]); preview = len(sys.argv) > 4; C = CAST[name]; os.makedirs(out, exist_ok=True)
bpy.ops.wm.read_factory_settings(use_empty=True); bpy.ops.import_scene.gltf(filepath=MODELS + C['src']); sc = bpy.context.scene
arm = next(o for o in sc.objects if o.type == 'ARMATURE')
for o in sc.objects:
    if o.type == 'MESH' and (o.name.startswith('Icosphere') or any(h in o.name for h in C.get('hide', []))): o.hide_render = True
if C.get('halo'):
    import bmesh
    o = next(o for o in sc.objects if o.type == 'MESH' and not o.hide_render); bm = bmesh.new(); bm.from_mesh(o.data); bmesh.ops.remove_doubles(bm, verts=bm.verts[:], dist=1e-4 * max(o.data.vertices[0].co.length, 1e-3)); left = set(bm.verts); parts = []
    while left:
        todo = [left.pop()]; part = []
        while todo:
            v = todo.pop(); part.append(v)
            for e in v.link_edges:
                q = e.other_vert(v)
                if q in left: left.remove(q); todo.append(q)
        parts.append(part)
    # the ring over the head is the one loose part with this many corners
    bad = [p for p in parts if len(p) == C['halo']]; print('PART', [len(p) for p in bad]); bmesh.ops.delete(bm, geom=[v for p in bad for v in p], context='VERTS'); bm.to_mesh(o.data)
# things held in a hand: the model's own hand bones carry them
for bone, f, hexa in C.get('hold', []):
    old = set(sc.objects); bpy.ops.import_scene.gltf(filepath=MODELS + f)
    for o in [o for o in sc.objects if o not in old and o.parent is None]:
        ar = next(o for o in old if o.type == 'ARMATURE'); o.parent = ar; o.parent_type = 'BONE'; o.parent_bone = bone; b = ar.data.bones[bone]; o.matrix_parent_inverse = Matrix.Translation((0, -b.length, 0))
piv = bpy.data.objects.new('piv', None); sc.collection.objects.link(piv); top = arm
while top.parent: top = top.parent
top.parent = piv
lin = lambda h: tuple((c / 12.92 if c <= .04045 else ((c + .055) / 1.055) ** 2.4) for c in (int(h[i:i + 2], 16) / 255 for i in (0, 2, 4))) + (1,)
for m in bpy.data.materials:
    key = m.name.split('.')[0]; nt = m.node_tree
    if not nt: continue
    b = next((n for n in nt.nodes if n.type == 'BSDF_PRINCIPLED'), None)
    if not b: continue
    new, link = nt.nodes.new, nt.links.new; col, q = C['colors'].get(key, (None, {})); src = None
    if b.inputs['Base Color'].links and not col: src = b.inputs['Base Color'].links[0].from_socket
    if col:
        for l in list(b.inputs['Base Color'].links): nt.links.remove(l)
    base = lin(col) if col else tuple(b.inputs['Base Color'].default_value)
    if key == 'Glow': b.inputs['Emission Color'].default_value = lin(C.get('eyes', 'ff6a10')); b.inputs['Emission Strength'].default_value = 5; b.inputs['Base Color'].default_value = (0, 0, 0, 1); continue
    if not col and src and 'tint' in C:
        hs = new('ShaderNodeHueSaturation'); hs.inputs['Saturation'].default_value = .35; hs.inputs['Value'].default_value = C['tint'][1] * 1.6; link(src, hs.inputs['Color'])
        mx = new('ShaderNodeVectorMath'); mx.operation = 'MULTIPLY'; link(hs.outputs[0], mx.inputs[0]); mx.inputs[1].default_value = lin(C['tint'][0])[:3]; sc3 = new('ShaderNodeVectorMath'); sc3.operation = 'SCALE'; link(mx.outputs[0], sc3.inputs[0]); sc3.inputs['Scale'].default_value = 2.4; src = sc3.outputs[0]
    elif not col: print('NO COLOUR', m.name)
    # wear: broad stains, darker creases, light on worn edges, rough bumps
    tc = new('ShaderNodeTexCoord'); no = new('ShaderNodeTexNoise'); no.inputs['Scale'].default_value = 7; no.inputs['Detail'].default_value = 9; no.inputs['Roughness'].default_value = .68; link(tc.outputs['Generated'], no.inputs['Vector'])
    ramp = new('ShaderNodeValToRGB'); e = ramp.color_ramp.elements; e[0].position = .36; e[0].color = (.42, .36, .33, 1); e[1].position = .66; e[1].color = (1.25, 1.2, 1.12, 1); link(no.outputs[0], ramp.inputs[0])
    ao = new('ShaderNodeAmbientOcclusion'); ao.inputs['Distance'].default_value = .3; ao.samples = 4
    def mul(a, c):
        n = new('ShaderNodeVectorMath'); n.operation = 'MULTIPLY'
        for i, v in enumerate((a, c)):
            if isinstance(v, tuple): n.inputs[i].default_value = v[:3]
            else: link(v, n.inputs[i])
        return n.outputs[0]
    link(mul(mul(src or base, ramp.outputs[0]), ao.outputs[0]), b.inputs['Base Color'])
    b.inputs['Roughness'].default_value = q.get('rough', .7); b.inputs['Metallic'].default_value = q.get('metal', 0)
    bump = new('ShaderNodeBump'); bump.inputs['Strength'].default_value = .5; bump.inputs['Distance'].default_value = .03; link(no.outputs[0], bump.inputs['Height']); link(bump.outputs[0], b.inputs['Normal'])
    if 'cracks' in q:
        col2, power, scale, wide = q['cracks']; vo = new('ShaderNodeTexVoronoi'); vo.feature = 'DISTANCE_TO_EDGE'; vo.inputs['Scale'].default_value = scale
        mixv = new('ShaderNodeMix'); mixv.data_type = 'VECTOR'; mixv.inputs[0].default_value = .16; link(tc.outputs['Generated'], mixv.inputs[4]); link(no.outputs[1], mixv.inputs[5]); link(mixv.outputs[1], vo.inputs['Vector'])
        mr = new('ShaderNodeMapRange'); mr.inputs['From Min'].default_value = 0; mr.inputs['From Max'].default_value = wide; mr.inputs['To Min'].default_value = 1; mr.inputs['To Max'].default_value = 0; link(vo.outputs[0], mr.inputs['Value'])
        if power:
            b.inputs['Emission Color'].default_value = lin(col2); mm = new('ShaderNodeMath'); mm.operation = 'MULTIPLY'; mm.inputs[1].default_value = power; link(mr.outputs[0], mm.inputs[0]); link(mm.outputs[0], b.inputs['Emission Strength'])
        else:
            mc = new('ShaderNodeMix'); mc.data_type = 'RGBA'; link(mr.outputs[0], mc.inputs[0]); link(b.inputs['Base Color'].links[0].from_socket, mc.inputs[6]); mc.inputs[7].default_value = lin(col2); link(mc.outputs[2], b.inputs['Base Color'])
    if 'glow' in q: b.inputs['Emission Color'].default_value = lin(q['glow'][0]); b.inputs['Emission Strength'].default_value = q['glow'][1]
if arm.animation_data is None: arm.animation_data_create()
for t in list(arm.animation_data.nla_tracks): arm.animation_data.nla_tracks.remove(t)
START = {pb.name: pb.matrix_basis.copy() for pb in arm.pose.bones}
def pose(clip, x):
    if 'foe' in C:  # poses set by hand must not leak into the next frame
        for pb in arm.pose.bones: pb.matrix_basis = START[pb.name]
    a = next((x for x in bpy.data.actions if x.name.lower().split('|')[-1].startswith(clip.lower()) and x.name.lower().split('|')[-1].split('_characterarmature')[0].split('.')[0] == clip.lower()), None) or next(x for x in bpy.data.actions if clip.lower() in x.name.lower())
    arm.animation_data.action = a; arm.animation_data.action_slot = a.slots[0]; f0, f1 = a.frame_range; f = f0 + (f1 - f0) * x; sc.frame_set(int(f), subframe=f - int(f))
    for pb in arm.pose.bones:
        k = C.get('big', {}).get(pb.name)
        if k: pb.scale = (k, k, k)
    if C.get('big'): bpy.context.view_layer.update()
pose(C['acts']['idle'][0], 0); dg = bpy.context.evaluated_depsgraph_get(); zs = []
for o in sc.objects:
    if o.type == 'MESH' and not o.hide_render:
        ev = o.evaluated_get(dg); me = ev.to_mesh(); zs += [(ev.matrix_world @ v.co).z for v in me.vertices]
h = C.get('height') or max(zs) - max(0, min(zs)); print('BONES', [b.name for b in arm.pose.bones][:40]) if C.get('big') else None; print('height', h, min(zs))
el = math.radians(34.06); zoom = C.get('zoom', 1.75); cam = bpy.data.cameras.new('c'); cam.type = 'ORTHO'; cam.ortho_scale = h * zoom; co = bpy.data.objects.new('c', cam); sc.collection.objects.link(co); sc.camera = co
co.location = (0, -20 * h * math.cos(el), 20 * h * math.sin(el) + h * .42); co.rotation_euler = (math.pi / 2 - el, 0, 0); cam.clip_end = 100 * h
def sun(rot, e, c, ang):
    l = bpy.data.lights.new('s', 'SUN'); l.energy = e; l.color = c; l.angle = ang; o = bpy.data.objects.new('s', l); o.rotation_euler = [math.radians(r) for r in rot]; sc.collection.objects.link(o)
# torch from the upper left, cold moonlight along the back edge, a little light from the floor
sun((48, 0, -42), 3.6, (1, .74, .48), .15); sun((-62, 0, 200), 4.5, (.45, .62, 1), .1); sun((150, 0, 20), .4, (1, .5, .25), 1)
w = bpy.data.worlds.new('w'); sc.world = w; w.use_nodes = True; bg = w.node_tree.nodes['Background']; bg.inputs[0].default_value = (.13, .12, .17, 1); bg.inputs[1].default_value = .55
r = sc.render; r.engine = 'CYCLES'; cy = sc.cycles; cy.samples = 24; cy.use_denoising = True; cy.device = 'CPU'; cy.max_bounces = 2; r.use_persistent_data = True; r.film_transparent = True; r.resolution_x = r.resolution_y = size
sc.view_settings.view_transform = 'Standard'; r.image_settings.file_format = 'PNG'; r.image_settings.color_mode = 'RGBA'
if C.get('hammer'):
    def part(kind, size, z, hexa, **k):
        bpy.ops.mesh.primitive_cube_add(size=1) if kind == 'box' else bpy.ops.mesh.primitive_cylinder_add(radius=.5, depth=1, vertices=10)
        o = bpy.context.object; o.scale = size; o.location = (0, 0, z); m = bpy.data.materials.new('h'); m.use_nodes = True; b = m.node_tree.nodes['Principled BSDF']; b.inputs['Base Color'].default_value = lin(hexa); b.inputs['Metallic'].default_value = .7; b.inputs['Roughness'].default_value = .45
        if k: b.inputs['Emission Color'].default_value = lin(k['glow']); b.inputs['Emission Strength'].default_value = 2
        o.data.materials.append(m)
        if kind == 'box': bv = o.modifiers.new('b', 'BEVEL'); bv.width = .05; bv.segments = 2
        o.parent = ham; return o
    ham = bpy.data.objects.new('ham', None); sc.collection.objects.link(ham)
    part('rod', (.07, .07, 1.2), .3, '2b1d16'); part('box', (.34, .64, .34), .9, '3a3230'); part('box', (.27, .05, .27), .9, 'ff5a10', glow='ff4a08').location.y = .33; part('box', (.27, .05, .27), .9, 'ff5a10', glow='ff4a08').location.y = -.33; part('box', (.36, .08, .08), .9, 'ff5a10', glow='ff4a08')
    def seat_hammer():
        pb = arm.pose.bones['Middle1.R']; M = arm.matrix_world @ pb.matrix; R = M.to_3x3().normalized(); up = (R @ Vector((-1, 0, 0))).normalized(); f = (R @ Vector((0, 1, 0))).normalized()
        ham.matrix_world = Matrix.Translation(M.to_translation()) @ Matrix((f.cross(up), f, up)).transposed().to_4x4(); bpy.context.view_layer.update()
def seat():
    """The sword comes loose from the hand when the model is read in, so it is put back every frame."""
    sw = bpy.data.objects['Sword']; sw.parent = None; bpy.context.view_layer.update(); pb = arm.pose.bones['Middle1.R']; M = arm.matrix_world @ pb.matrix; R = M.to_3x3().normalized()
    bl = (R @ Vector((-1, 0, 0))).normalized(); fl = (R @ Vector((0, 1, 0))).normalized(); bb = [Vector(c) for c in sw.bound_box]; lo = Vector([min(c[i] for c in bb) for i in range(3)]); hi = Vector([max(c[i] for c in bb) for i in range(3)]); dm = hi - lo
    L, W, T = sorted(range(3), key=lambda i: -dm[i]); gd = max((v.co for v in sw.data.vertices), key=lambda v: abs(v[W] - (lo[W] + hi[W]) / 2)); flip = gd[L] > (lo[L] + hi[L]) / 2; cols = [None] * 3; cols[L] = -bl if flip else bl; cols[W] = fl; cols[T] = cols[L].cross(fl)
    X = Matrix(cols).transposed()
    if X.determinant() < 0: cols[T] = -cols[T]; X = Matrix(cols).transposed()
    g = (lo + hi) / 2; g[L] = hi[L] - .1 * dm[L] if flip else lo[L] + .1 * dm[L]; sw.matrix_world = Matrix.Translation(M @ Vector((0, pb.length * .5, 0))) @ (X * (1.05 / dm[L])).to_4x4() @ Matrix.Translation(-g); bpy.context.view_layer.update()
gear_step = None
if 'foe' in C and 'beast' not in C:
    import foes; gear_step = foes.build(bpy, sc, arm, C, lin, piv)
if 'smith' in C or 'beast' in C:
    import smith; body_step = smith.build(bpy, sc, arm, C, lin, piv); gear_step = body_step
    if C.get('weapon'):
        import gear; hold = gear.build(bpy, sc, arm, C, lin, piv)
        def gear_step(act, t): body_step(act, t); hold(act, t)
elif 'gear' in C:
    import gear; gear_step = gear.build(bpy, sc, arm, C, lin, piv)
if os.environ.get('BLADE'):
    # only the sword, in white: the game paints the heat with it
    m = bpy.data.materials.new('w'); m.use_nodes = True; b = m.node_tree.nodes['Principled BSDF']; b.inputs['Emission Color'].default_value = (1, 1, 1, 1); b.inputs['Emission Strength'].default_value = 5
    for o in sc.objects:
        if o.type == 'MESH':
            if o.name == 'Sword': o.data.materials.clear(); o.data.materials.append(m)
            else: o.is_holdout = True
PICK = os.environ.get('PICK'); PICK = PICK and PICK.split(',')  # only these frames, for a look: act:direction:frame,...
if ('smith' in C or 'beast' in C) and not PICK:
    # All directions in one picture: sixteen of him on a wide floor, far enough apart that no shadow reaches the next. Four times as fast.
    from PIL import Image, ImageChops
    src = [o for o in sc.objects if o.type == 'MESH' and not o.hide_render]; G = 4; cell = h * zoom; twins = []; base = co.location.copy()
    for d in range(G * G):
        twins.append([(o, o.copy()) for o in src])
        for o, q in twins[-1]: q.parent = None; sc.collection.objects.link(q)
    for o in src: o.hide_render = True
    cam.ortho_scale = cell * G; r.resolution_x = r.resolution_y = size * G; t0 = time.time(); n = 0; tmp = os.path.join(out, 'all'); piv.rotation_euler[2] = 0
    cy.use_denoising = False  # crisper at this size, and twice as fast
    if os.environ.get('SAMPLES'): cy.samples = int(os.environ['SAMPLES'])
    for act, (clip, nf) in C['acts'].items():
        if os.environ.get('ONLY') and act not in os.environ['ONLY'].split(','): continue
        nd = 8 if act in ('hit', 'death') else C.get('dirs', 8)
        for d in range(16):
            for o, q in twins[d]: q.hide_render = d >= nd or act == 'legs' and not o.name.startswith('leg') or act == 'strike' and o.name.startswith('leg')
        for f in range(nf):
            pose(clip, f / (nf - 1 if act in ('attack', 'strike', 'death', 'roll', 'hit') else nf)); gear_step(act, f / nf); bpy.context.view_layer.update()
            for d in range(nd):
                P = Matrix.Translation(((d % G - 1.5) * cell, (1.5 - d // G) * cell / math.sin(el), 0)) @ Matrix.Rotation(math.tau * d / nd, 4, 'Z')
                for o, q in twins[d]: q.matrix_world = P @ o.matrix_world
            r.filepath = tmp + '.png'; bpy.ops.render.render(write_still=True); im = Image.open(tmp + '.png'); im.load()
            if os.environ.get('HOT'): im = im.convert('RGBA'); L = Image.merge('RGB', im.split()[:3]).convert('L'); im = Image.merge('RGBA', [L.point(lambda v: 255)] * 3 + [ImageChops.multiply(L, im.getchannel('A'))])
            for d in range(nd): x, y = d % G * size, d // G * size; im.crop((x, y, x + size, y + size)).save(os.path.join(out, f'{act}_{d}_{f:02d}.png')); n += 1
    os.remove(tmp + '.png'); print('FRAMES', n, 'each', round((time.time() - t0) / n, 2)); sys.exit()
t0 = time.time(); n = 0
for act, (clip, nf) in C['acts'].items():
    if preview and not PICK and act not in ('idle', 'run', 'attack'): continue
    if os.environ.get('ONLY') and act not in os.environ['ONLY'].split(','): continue
    nd = 8 if act in ('hit', 'death') else C.get('dirs', 8)
    for d in range(nd):
        if preview and not PICK and d not in (0, 1, 6): continue
        piv.rotation_euler[2] = math.tau * d / nd
        for f in range(nf):
            if f'{act}:{d}:{f}' not in PICK if PICK else preview and f != nf // 2: continue
            pose(clip, f / (nf - 1 if act in ('attack', 'death', 'roll', 'hit') else nf))
            if C.get('grip'): seat()
            if C.get('hammer'): seat_hammer()
            if gear_step: gear_step(act, f / nf)
            r.filepath = os.path.join(out, f'{act}_{d}_{f:02d}.png'); bpy.ops.render.render(write_still=True); n += 1
print('FRAMES', n, 'each', round((time.time() - t0) / n, 2))
