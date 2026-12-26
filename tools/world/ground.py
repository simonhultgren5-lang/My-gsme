"""Seamless ground, seen by the game's camera: ground.py <name> <out.png> . The picture is 1000x560 and repeats both ways; its middle is a corner of the map grid."""
import sys, os; sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from common import *
name, out = sys.argv[1:3]; RS = 250; sc, ppm = scene(RS, 1000, 560, samples=24, transparent=False)
t = Tile(1000, 11); n = t.n; emit = None; extra = []
fine = t.noise(1.2, 40); mid = t.noise(2.4, 4, 200); big = t.noise(3, 1, 12); ONE = np.ones((n, n))
def base(h): return ONE[..., None] * col(h)
def gravel(k, size, share, warp=0.):
    e, i, d = t.cells(k, .95); keep = t.r.random(k * k)[i] < share; r = size * t.r.uniform(.45, 1, k * k)[i]; q = np.clip(1 - (d / r) ** 2, 0, 1) * keep; return np.sqrt(q) * r * .75, (q > .02), i
if name == 'field':  # ploughed, burnt soil
    fur = np.sin(t.y * math.tau * 14 / 10 + big * .5); h = fur * .065 + mid * .035 + fine * .008 + np.abs(t.noise(2.2, 12, 160)) * .018
    c = mix(base('3a332d'), base('5d554c'), sm(-1, 1.4, mid + fur * .8)); ash = sm(.35, 1.5, big + mid * .4 - fur * .3); c = mix(c, base('8b8782'), ash * .75); c = mix(c, base('1b1714'), sm(.9, 1.9, t.noise(2.8, 2, 60)) * .8)
    g, m, i = gravel(26, .11, .16); h = np.where(m, h + g, h); c = mix(c, base('6b655e'), m * .8)
    for k in range(14):
        y0 = (k + .25) * 10 / 14
        for x in np.arange(0, 10, .16):
            if t.r.random() < .42 + .3 * math.sin(x * math.tau * .2 + k * 2.1): extra.append((x + t.r.uniform(-.06, .06), y0 + t.r.uniform(-.08, .08)))
elif name == 'path':  # trodden dirt between the fields
    rut = np.exp(-((((t.y + .25 * np.sin(t.x * math.tau / 10)) % 2.5) - 1.25) / .3) ** 2); h = mid * .03 + big * .03 + fine * .006 - rut * .05
    c = mix(base('55493c'), base('7a6d5c'), sm(-1.2, 1.4, mid + big * .5)); c = mix(c, base('3b3129'), rut * .5); c = mix(c, base('948f88'), sm(.8, 2, big) * .5)
    for k, s, q in ((22, .2, .22), (48, .08, .3)): g, m, i = gravel(k, s, q); h = np.where(m, h + g * .8, h); c = mix(c, base('8a8174') * t.r.uniform(.6, 1.1, k * k)[i][..., None], m * .85)
elif name == 'mine':  # trodden rock, plates and gravel
    soft = t.noise(3, 3, 40); e, i, d = t.cells(8, .95, .22); lvl = t.r.uniform(-.05, .05, 64)[i]; g1 = np.abs(t.noise(3.4, 2, 60)); h = lvl * sm(0, .1, e) + soft * .022 + mid * .009 + fine * .0016 - .05 * (1 - sm(0, .03, e)) - .02 * (1 - sm(0, .05, g1))
    c = mix(base('4d5054'), base('72767b'), sm(-1.2, 1.3, mid + soft * .6)); c *= (1 + t.r.uniform(-.16, .16, 64)[i])[..., None]; dirt = sm(-.1, 1.1, big + mid * .25); c = mix(c, base('59493a'), dirt * .85); c = mix(c, base('17181b'), (1 - sm(0, .035, e)) * .85); c = mix(c, base('24262a'), (1 - sm(0, .06, g1)) * .5)
    for k, s, q in ((18, .22, .13), (40, .1, .24), (78, .055, .3)): g, m, j = gravel(k, s, q); m = m & (big > -.5); h = np.where(m, h + g * .8, h); c = mix(c, base('7d8084') * t.r.uniform(.55, 1.05, k * k)[j][..., None], m * .85)
elif name == 'rock':  # the mountain around the tunnels
    e, i, d = t.cells(7, .95, .35); e2, i2, d2 = t.cells(19, .9, .16); lvl = t.r.uniform(-.35, .5, 49)[i] + t.r.uniform(-.1, .1, 361)[i2]
    soft = t.noise(3, 3, 40); h = lvl * sm(0, .3, e) * sm(-.05, .16, e2) - np.abs(t.noise(3.2, 3, 50)) * .06 + soft * .05 + mid * .012 + fine * .002; c = mix(base('3c3f45'), base('686d73'), sm(-1, 1.5, mid + lvl * 2)); c = mix(c, base('121316'), (1 - sm(0, .1, e)) * .8); c = mix(c, base('24262a'), (1 - sm(0, .05, e2)) * .5); c = mix(c, base('4b4036'), sm(.6, 1.6, big) * .6)
elif name == 'cobble':  # the village street
    e, i, d = t.cells(27, .75, .035, 1.12); gone = (t.r.random(729)[i] < .05 + .5 * sm(.9, 1.8, big)); dome = np.sqrt(np.clip(e / .13, 0, 1)); h = np.where(gone, -.06, dome * .085 + t.r.uniform(-.03, .03, 729)[i] * sm(0, .03, e)) + mid * .012 + fine * .005
    c = mix(base('5b544e'), base('817971'), t.r.random(729)[i] * .9) * (1 + fine * .06 + mid * .07)[..., None]; mud = np.where(gone, 1, 1 - sm(.008, .045, e)); c = mix(c, base('2a241f'), mud); c = mix(c, base('9a948c'), sm(.7, 1.9, t.noise(2.8, 2, 40)) * .55); c = mix(c, base('1c1817'), sm(.8, 1.8, t.noise(3, 1, 20)) * .75)
elif name == 'ruin':  # ash, broken plaster and charcoal
    h = mid * .014 + t.noise(3, 3, 40) * .03 + big * .05 + fine * .0025; c = mix(base('3a3431'), base('77716b'), sm(-1, 1.6, mid + big * .6))
    for k, s, q, a in ((14, .34, .22, '6d655d'), (30, .16, .34, '7b6d62'), (30, .17, .25, '191615'), (64, .07, .4, '4c4541')): g, m, j = gravel(k, s, q); h = np.where(m, h + g * .75, h); c = mix(c, base(a) * t.r.uniform(.6, 1.15, k * k)[j][..., None], m * .9)
elif name == 'slab':  # black forge floor
    e, i = t.slabs(9, .8, 1.9); e = e + t.noise(2.4, 6, 90) * .012; crack = np.abs(t.noise(3.2, 2, 60)); chip = sm(1.1, 1.9, t.noise(2.4, 5, 80)); k = i.max() + 1
    h = sm(0, .05, e) * .09 + t.r.uniform(-.035, .035, k)[i] + mid * .008 + fine * .004 - chip * .035 - .03 * (1 - sm(0, .035, crack)); c = base('55525a') * t.r.uniform(.62, 1.15, k)[i][..., None] * (1 + mid * .1 + fine * .07)[..., None]
    c = mix(c, base('15110f'), 1 - sm(.0, .05, e)); c = mix(c, base('6e5543'), sm(.7, 1.8, big) * .45); c = mix(c, base('201d22'), (1 - sm(0, .035, crack)) * .7)
elif name == 'lava':  # crust over the melt
    e, i, d = t.cells(8, .95, .3); e2, i2, d2 = t.cells(22, .9, .12); h = sm(0, .3, e) * .22 + t.r.uniform(-.1, .12, 64)[i] * sm(0, .15, e) + sm(0, .06, e2) * .035 + mid * .04 + fine * .01; c = mix(base('1d1817'), base('45393a'), sm(-1, 1.6, mid + fine * .4))
    hot = np.clip(1 - e / (.075 + .05 * np.clip(big, -1, 1.4)), 0, 1) ** 1.5 + .35 * np.clip(1 - e2 / .03, 0, 1) * sm(.35, .0, e); emit = np.clip(hot, 0, 1)
elif name == 'plate':  # iron plates on girders, and gratings with the melt far below
    P = 2.; gx, gy = (t.x // P).astype(int) % 5, (t.y // P).astype(int) % 5; k = gx + gy * 5; u, v = t.x % P, t.y % P; e = np.minimum(np.minimum(u, P - u), np.minimum(v, P - v))
    grate = np.isin(k, [3, 11, 19, 22]); inn = e > .17; bar = np.minimum((u % .23), .23 - (u % .23)); cross = np.minimum((v % .61), .61 - (v % .61)); hole = grate & inn & (bar > .040) & (cross > .035)
    tilt = t.r.uniform(-.012, .012, 25)[k]; h = sm(0, .035, e) * .05 + tilt + mid * .005 + fine * .0022 + big * .006; dent = sm(1.1, 2, t.noise(2.6, 5, 60)); h -= dent * .02
    dx, dy = np.minimum(u, P - u), np.minimum(v, P - v)
    for a, b in ((dx, v), (dy, u)):  # rivets along every edge
        q = np.hypot(a - .10, (b + .125) % .25 - .125); h = h + np.where((q < .036) & (e > .05), np.sqrt(np.clip(1 - (q / .036) ** 2, 0, 1)) * .022, 0)
    tread = (~grate) & inn & (np.isin(k % 3, [0, 1])); d1 = (u + v) % .26; d2 = (u - v) % .26; rib = tread & (((d1 < .035) & ((u - v) % .52 < .30)) | ((d2 < .035) & ((u + v) % .52 > .26))); h = h + rib * .010
    c = base('4b4d54') * t.r.uniform(.72, 1.14, 25)[k][..., None] * (1 + mid * .09 + fine * .05)[..., None]; c = mix(c, base('6f4a35'), sm(.35, 1.7, big + mid * .35) * .62); c = mix(c, base('9a9ca4'), rib * .30); c = mix(c, base('131217'), 1 - sm(0, .04, e)); c = mix(c, base('23201f'), dent * .5)
    h = np.where(hole, -.22, h); c = mix(c, base('0d0807'), hole * 1.); emit = np.where(hole, .16 + .20 * sm(-1, 1.6, t.noise(2.6, 2, 24)), 0) + .05 * (1 - sm(0, .02, e))
me = bpy.data.meshes.new('g'); a = np.arange(n + 1) * 10 / n; X, Y = np.meshgrid(a, a); wrap = lambda q: np.pad(q, ((0, 1), (0, 1)) + ((0, 0),) * (q.ndim - 2), mode='wrap')
h = h - np.median(h); H = wrap(h); me.vertices.add((n + 1) ** 2); me.vertices.foreach_set('co', np.stack([X, -Y, H], -1).astype('f4').ravel())
q = (np.arange(n)[:, None] * (n + 1) + np.arange(n)); F = np.stack([q, q + n + 1, q + n + 2, q + 1], -1).reshape(-1, 4); me.loops.add(F.size); me.loops.foreach_set('vertex_index', F.ravel().astype('i4')); me.polygons.add(len(F)); me.polygons.foreach_set('loop_start', np.arange(0, F.size, 4, dtype='i4')); me.update(calc_edges=True)
me.polygons.foreach_set('use_smooth', np.ones(len(F), bool))
def attr(nm, v): A = me.attributes.new(nm, 'FLOAT_COLOR', 'POINT'); v = wrap(np.clip(v, 0, 3)); A.data.foreach_set('color', np.concatenate([v, np.ones(v.shape[:2] + (1,))], -1).astype('f4').ravel())
attr('c', c); m = bpy.data.materials.new('g'); m.use_nodes = True; nt = m.node_tree; b = nt.nodes['Principled BSDF']; b.inputs['Roughness'].default_value = .82; N = nt.nodes.new
v = N('ShaderNodeVertexColor'); v.layer_name = 'c'; ao = N('ShaderNodeAmbientOcclusion'); ao.inputs['Distance'].default_value = .25; ao.samples = 6; nt.links.new(v.outputs[0], ao.inputs['Color']); nt.links.new(ao.outputs[0], b.inputs['Base Color'])
if emit is not None:
    e3 = emit[..., None]; attr('e', col('ff5a08') * e3 * 1.2 + col('ffd070') * np.clip(e3 - .55, 0, 1) * 2.2); v = N('ShaderNodeVertexColor'); v.layer_name = 'e'; nt.links.new(v.outputs[0], b.inputs['Emission Color']); b.inputs['Emission Strength'].default_value = 1.5
me.materials.append(m); parts = [me]
if extra:  # charred stalks
    V, Fc = [], []; R = t.r
    for x, y in extra:
        z = float(h[int(y / 10 * n) % n, int(x / 10 * n) % n])
        for _ in range(R.integers(3, 7)):
            ang, L, lean = R.uniform(0, 6.3), R.uniform(.1, .36), R.uniform(.02, .16); bx, by = x + R.uniform(-.05, .05), y + R.uniform(-.05, .05); i = len(V); w = .012
            for k in range(3): V.append((bx + w * math.cos(k * 2.1), -by + w * math.sin(k * 2.1), z - .03))
            V.append((bx + lean * math.cos(ang), -by + lean * math.sin(ang), z + L)); Fc += [(i, i + 1, i + 3), (i + 1, i + 2, i + 3), (i + 2, i, i + 3)]
    st = bpy.data.meshes.new('s'); st.from_pydata(V, [], Fc); sm2 = bpy.data.materials.new('s'); sm2.use_nodes = True; bb = sm2.node_tree.nodes['Principled BSDF']; bb.inputs['Base Color'].default_value = lin('8a7a5c') + (1,); bb.inputs['Roughness'].default_value = .9; st.materials.append(sm2); parts.append(st)
R45 = math.radians(-45)
for i in range(-2, 2):
    for j in range(-2, 2):
        for p in parts:
            o = bpy.data.objects.new('t', p); sc.collection.objects.link(o); x, y = i * 10, -j * 10; o.rotation_euler[2] = R45; o.location = (x * math.cos(R45) - y * math.sin(R45), x * math.sin(R45) + y * math.cos(R45), 0)
sc.render.filepath = out; import time; t0 = time.time(); bpy.ops.render.render(write_still=True); print('DONE', name, round(time.time() - t0, 1), 's')
