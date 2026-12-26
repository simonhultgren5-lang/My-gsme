"""The Salt Leech: a fat blind worm with plates of salt on its back and a ring of teeth that glows with the heat it has stolen.
leech.py <out dir> <cell px>  PICK=act:dir:frame,...  Same camera, light and file names as salt.py."""
import bpy, sys, os, math, time, random
from mathutils import Vector, Matrix, noise
from PIL import Image
sin, cos, pi, tau = math.sin, math.cos, math.pi, math.tau
out, size = sys.argv[1], int(sys.argv[2]); os.makedirs(out, exist_ok=True); bpy.ops.wm.read_factory_settings(use_empty=True); sc = bpy.context.scene; rnd = random.Random(4)
rx = lambda a: Matrix.Rotation(a, 4, 'X'); ry = lambda a: Matrix.Rotation(a, 4, 'Y'); rz = lambda a: Matrix.Rotation(a, 4, 'Z')
def key(t, *k):
    for (a, x), (b, y) in zip(k, k[1:]):
        if t <= b: u = (t - a) / (b - a); u = u * u * (3 - 2 * u); return x + (y - x) * u
    return k[-1][1]
def mat(n, a, b, rough=.4, spec=.6, scale=9., glow=0, bump=.5):
    m = bpy.data.materials.new(n); m.use_nodes = True; nt = m.node_tree; N, L = nt.nodes.new, nt.links.new; p = nt.nodes['Principled BSDF']; lin = lambda h: tuple((int(h[i:i + 2], 16) / 255) ** 2.2 for i in (0, 2, 4)) + (1,)
    c = N('ShaderNodeTexCoord'); t = N('ShaderNodeTexNoise'); t.inputs['Scale'].default_value = scale; t.inputs['Detail'].default_value = 6; L(c.outputs['Object'], t.inputs['Vector']); r = N('ShaderNodeValToRGB'); r.color_ramp.elements[0].position = .34; r.color_ramp.elements[1].position = .66; r.color_ramp.elements[0].color = lin(a); r.color_ramp.elements[1].color = lin(b); L(t.outputs[0], r.inputs[0]); L(r.outputs[0], p.inputs['Base Color'])
    p.inputs['Roughness'].default_value = rough; p.inputs['Specular IOR Level'].default_value = spec; bp = N('ShaderNodeBump'); bp.inputs['Strength'].default_value = bump; bp.inputs['Distance'].default_value = .01; L(t.outputs[0], bp.inputs['Height']); L(bp.outputs[0], p.inputs['Normal'])
    if glow: L(r.outputs[0], p.inputs['Emission Color']); p.inputs['Emission Strength'].default_value = glow
    return m
SKIN = mat('skin', '3a2430', '8a5a60', .28, .8, 11); BELLY = mat('belly', '8a5f58', 'c99a86', .3, .7, 8); SALT = mat('salt', '9fb4ba', 'f0f4f2', .35, .5, 5, bump=.8); TOOTH = mat('tooth', 'cfc4a8', 'f2ecd8', .4); HOT = mat('hot', 'ff4a10', 'ffd070', .5, .2, 6, glow=2.4); GUM = mat('gum', '4a1014', '8a2420', .25, .8)
NS, NR = 26, 18; LEN = .42; OBS = []
def mesh(n, V, F, m, smooth=True):
    me = bpy.data.meshes.new(n); me.from_pydata([tuple(v) for v in V], [], F); me.materials.append(m); o = bpy.data.objects.new(n, me); sc.collection.objects.link(o); OBS.append(o)
    for p in me.polygons: p.use_smooth = smooth
    return o
F = [(i * NR + j, i * NR + (j + 1) % NR, (i + 1) * NR + (j + 1) % NR, (i + 1) * NR + j) for i in range(NS - 1) for j in range(NR)]
body = mesh('body', [(0, 0, 0)] * (NS * NR), F + [tuple(range(NR))[::-1], tuple((NS - 1) * NR + j for j in range(NR))], SKIN); body.data.materials.append(BELLY)
for i, p in enumerate(body.data.polygons):
    if i < len(F) and i % NR in (12, 13, 14, 15): p.material_index = 1
def rock(r, m):
    V, FF = [], []; n = 7
    for a in range(5):
        for b in range(n): ph = a / 4 * pi; th = b / n * tau; q = r * (1 + .28 * rnd.uniform(-1, 1)); V.append((q * sin(ph) * cos(th), q * sin(ph) * sin(th), q * cos(ph) * .7))
    for a in range(4): FF += [(a * n + b, a * n + (b + 1) % n, (a + 1) * n + (b + 1) % n, (a + 1) * n + b) for b in range(n)]
    return mesh('salt', V, FF, m, False)
PL = [(rock(rnd.uniform(.024, .046) * (1 - abs(u - .5) * .7), SALT), u, a) for u, a in [(.12 + .76 * k / 15, rnd.uniform(-.75, .75)) for k in range(16)]]
TE = [mesh('tooth', [(-.007, 0, 0), (.007, 0, 0), (0, .01, 0), (0, .002, .045)], [(0, 1, 2), (0, 1, 3), (1, 2, 3), (2, 0, 3)], TOOTH) for _ in range(9)]
def disc(n, r, m): return mesh(n, [(r * cos(a) * 1., r * sin(a), 0) for a in [i * tau / 16 for i in range(16)]] + [(0, 0, -.03)], [(i, (i + 1) % 16, 16) for i in range(16)], m)
gum, hot = disc('gum', .058, GUM), disc('hot', .034, HOT)
rad = lambda u: .082 * (min(1, (u / .16) ** .55) if u < .16 else 1) * (1 - .42 * max(0, (u - .62) / .38) ** 1.5) * 1.0
def move(act, t):
    """u = 0 is the tail, 1 the mouth. It looks towards -y."""
    ph, amp, hump, rear, fat, gape, roll, flat = t, .018, .0, .10, 1., .6, 0, 1.
    if act == 'idle': rear = .13 + .02 * sin(tau * t); fat = 1 + .05 * sin(tau * t); amp = .012; gape = .6 + .2 * sin(tau * t)
    if act == 'run': hump = .07 * (.5 + .5 * sin(tau * t)); amp = .03; rear = .06; gape = .4
    if act == 'attack': rear = key(t, (0, .1), (.35, .24), (.55, .05), (.8, .09), (1, .1)); gape = key(t, (0, .6), (.35, 1.35), (.6, 1.1), (1, .6)); hump = key(t, (0, 0), (.35, .05), (.55, 0), (1, 0))
    if act == 'hit': q = sin(pi * min(1, t * 1.4 + .3)); rear = .1 + .1 * q; amp = .05 * q; fat = 1 + .16 * q
    if act == 'death': q = key(t, (0, 0), (.7, 1), (1, 1)); rear = .10 * (1 - q); roll = 1.9 * q; flat = 1 - .55 * q; gape = .6 + .5 * q; amp = .06 * sin(pi * min(1, t * 1.3))
    reach = key(t, (0, 0), (.35, -.10), (.55, .17), (.8, .06), (1, 0)) if act == 'attack' else 0
    C = []
    for i in range(NS):
        u = i / (NS - 1); y = -(u - .5) * LEN * (1 - hump * 2.2) - reach * u ** 2; z = rad(u) * fat * flat * .86 + hump * sin(pi * u) * 1.5 + rear * max(0, (u - .55) / .45) ** 1.7; C.append(Vector((amp * sin(tau * (ph - u * 1.1)), y, max(z, .02))))
    fr = []
    for i, c in enumerate(C):
        d = (C[min(i + 1, NS - 1)] - C[max(i - 1, 0)]).normalized(); s = d.cross(Vector((0, 0, 1))).normalized(); s = Matrix.Rotation(roll, 3, d) @ s; fr.append((c, s, s.cross(d).normalized(), d))
    V = []
    for i, (c, s, up, d) in enumerate(fr):
        u = i / (NS - 1); r = rad(u) * fat * (1 + .10 * sin(u * 60) * (u < .93)) * (1 + .07 * sin(tau * (t * 2 - u * 1.5)))
        for j in range(NR): a = j / NR * tau; V.append(c + s * cos(a) * r * 1.08 + up * sin(a) * r * (flat if sin(a) > 0 else .86))
    for v, p in zip(body.data.vertices, V): v.co = p
    body.data.update()
    for o, u, a in PL:
        i = min(NS - 1, int(u * (NS - 1))); c, s, up, d = fr[i]; r = rad(u) * fat; p = c + s * sin(a) * r * 1.05 + up * cos(a) * r * 1.02 * flat; o.matrix_world = Matrix.Translation(p) @ rz(u * 9)
    c, s, up, d = fr[-1]; B = Matrix((s, up, d)).transposed().to_4x4(); M = Matrix.Translation(c + d * .004) @ B
    gum.matrix_world = M @ Matrix.Scale(.8 + .3 * gape, 4); hot.matrix_world = M @ Matrix.Translation((0, 0, .003)) @ Matrix.Scale(.7 + .5 * gape, 4)
    for k, o in enumerate(TE): a = k / 9 * tau; o.matrix_world = M @ rz(a) @ Matrix.Translation((0, -.046 * (.8 + .3 * gape), 0)) @ rx(-.9 + .95 * gape)
ACTS = {'idle': 8, 'run': 10, 'attack': 10, 'hit': 3, 'death': 8}
h, zoom = .34, 2.3; el = math.radians(34.06); cam = bpy.data.cameras.new('c'); cam.type = 'ORTHO'; co = bpy.data.objects.new('c', cam); sc.collection.objects.link(co); sc.camera = co; co.location = (0, -20 * h * cos(el), 20 * h * sin(el) + h * .42); co.rotation_euler = (pi / 2 - el, 0, 0); cam.clip_end = 100 * h
src = open(os.path.join(os.path.dirname(os.path.abspath(__file__)), 'salt.py')).read(); a = src.index('def sun('); tmp = os.path.join(out, 'none.png'); PARTS = {o.name: o for o in OBS}; exec(src[a:])
