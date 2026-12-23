"""Shapes built onto the enemies, and the Forge Warden's own moves. Sizes are in the units of each model.
Every enemy has one colour that is its own: Warden molten gold in black iron, brute sulphur yellow in pale stone,
imp ember orange, warlock violet, shieldbearer green bronze, mender pale green light."""
import math
from mathutils import Matrix, Vector

IRON, EDGE, COPPER, HIDE = ('4a4340', .45, .5), ('8a7868', .5, .45), ('cf7e30', .7, .36), ('9a6a3a', 0, .75)
MOLTEN, STONE, PALE = ('ff7212', 0, .5), ('77736e', 0, .85), ('a09a90', 0, .8)

class Kit:
    def __init__(s, bpy, sc, arm, lin, piv):
        s.bpy, s.sc, s.arm, s.lin, s.piv, s.mats, s.follow = bpy, sc, arm, lin, piv, {}, []
        bpy.context.view_layer.update(); s.rest = {b.name: arm.matrix_world @ b.matrix_local for b in arm.data.bones}
    def mat(s, c, glow=0):
        if (c, glow) in s.mats: return s.mats[c, glow]
        m = s.bpy.data.materials.new('foe'); m.use_nodes = True; nt = m.node_tree; b = nt.nodes['Principled BSDF']; hexa, metal, rough = c; l = s.lin(hexa)
        if glow: b.inputs['Base Color'].default_value = (0, 0, 0, 1); b.inputs['Emission Color'].default_value = l; b.inputs['Emission Strength'].default_value = glow
        else:
            no = nt.nodes.new('ShaderNodeTexNoise'); no.inputs['Scale'].default_value = 6; no.inputs['Detail'].default_value = 7; ra = nt.nodes.new('ShaderNodeValToRGB'); e = ra.color_ramp.elements
            e[0].position = .3; e[0].color = tuple(v * .55 for v in l[:3]) + (1,); e[1].position = .62; e[1].color = tuple(min(1, v * 1.15) for v in l[:3]) + (1,)
            nt.links.new(no.outputs[0], ra.inputs[0]); nt.links.new(ra.outputs[0], b.inputs['Base Color'])
        b.inputs['Metallic'].default_value = metal; b.inputs['Roughness'].default_value = rough; s.mats[c, glow] = m; return m
    def shape(s, kind, size, c, glow=0, bevel=.02, cut=None, top=.5):
        o_ = s.bpy.ops.mesh
        if kind == 'ball': o_.primitive_uv_sphere_add(segments=20, ring_count=12, radius=.5)
        elif kind == 'rock': o_.primitive_ico_sphere_add(subdivisions=2, radius=.5)
        elif kind == 'box': o_.primitive_cube_add(size=1)
        elif kind == 'tube': o_.primitive_cylinder_add(vertices=20, radius=.5, depth=1)
        elif kind == 'spike': o_.primitive_cone_add(vertices=10, radius1=.5, radius2=0, depth=1)
        else: o_.primitive_cone_add(vertices=20, radius1=.5, radius2=.5 * top, depth=1)
        o = s.bpy.context.object; me = o.data
        if kind == 'rock':
            import random
            r = random.Random(len(s.follow))
            for v in me.vertices: v.co *= r.uniform(.84, 1.1)
        if cut is not None:
            import bmesh
            bm = bmesh.new(); bm.from_mesh(me); bmesh.ops.bisect_plane(bm, geom=bm.verts[:] + bm.edges[:] + bm.faces[:], plane_co=(0, 0, cut), plane_no=(0, 0, 1), clear_inner=True); bm.to_mesh(me); m = o.modifiers.new('s', 'SOLIDIFY'); m.thickness = .03
        me.transform(Matrix.Diagonal((*size, 1)))
        if kind == 'box': m = o.modifiers.new('b', 'BEVEL'); m.width = bevel; m.segments = 2
        elif kind != 'rock':
            for p in me.polygons: p.use_smooth = True
        me.materials.append(s.mat(c, glow)); return o
    def on(s, bone, kind, size, at, c, turn=(0, 0, 0), posed=False, **k):
        """at: from the root of the bone, with the figure standing: to its left, back, up. posed: measured on the first idle frame instead."""
        o = s.shape(kind, size, c, **k); base = s.world(bone) if posed else s.rest[bone]; w = Matrix.Translation(base.translation + Vector(at)) @ Matrix.Rotation(math.radians(turn[2]), 4, 'Z') @ Matrix.Rotation(math.radians(turn[1]), 4, 'Y') @ Matrix.Rotation(math.radians(turn[0]), 4, 'X')
        s.follow.append((o, bone, base.normalized().inverted() @ w)); return o
    def both(s, bone, kind, size, at, c, turn=(0, 0, 0), dot='.', **k):
        up = bone.islower()
        for q, side in ((1, 'L'), (-1, 'R')): s.on(bone + dot + (side.lower() if up else side), kind, size, (at[0] * q, at[1], at[2]), c, (turn[0], turn[1] * q, turn[2] * q), **k)
    def place(s):
        for o, bone, local in s.follow: o.matrix_world = (s.arm.matrix_world @ s.arm.pose.bones[bone].matrix).normalized() @ local
        s.bpy.context.view_layer.update()
    # posing by hand, in the space of the figure: x to its left, -y ahead, z up
    def world(s, name): return s.arm.matrix_world @ s.arm.pose.bones[name].matrix
    def turn(s, name, R):
        """R: a rotation in the space of the figure, around the root of the bone."""
        P = s.piv.matrix_world.to_3x3().normalized(); M = s.world(name); h = M.translation.copy()
        s.arm.pose.bones[name].matrix = s.arm.matrix_world.inverted() @ Matrix.Translation(h) @ (P @ R @ P.inverted()).to_4x4() @ Matrix.Translation(-h) @ M; s.bpy.context.view_layer.update()
    def aim(s, name, way):
        P = s.piv.matrix_world.to_3x3().normalized(); y = (P.inverted() @ s.world(name).to_3x3().col[1]).normalized(); s.turn(name, y.rotation_difference(way).to_matrix())
    def at(s, name): return s.piv.matrix_world.inverted() @ s.world(name).translation
    def reach(s, side, to, pole):
        a, b, c = s.at('UpperArm.' + side), s.at('LowerArm.' + side), s.at('Wrist.' + side); l1, l2 = (b - a).length, (c - b).length; d = to - a; L = min(d.length, (l1 + l2) * .995); d.normalize()
        x = (l1 * l1 - l2 * l2 + L * L) / (2 * L); h = math.sqrt(max(0, l1 * l1 - x * x)); q = pole - d * pole.dot(d); q.normalize()
        s.aim('UpperArm.' + side, (d * x + q * h).normalized()); s.aim('LowerArm.' + side, (a + d * L - s.at('LowerArm.' + side)).normalized())

def build(bpy, sc, arm, C, lin, piv):
    K = Kit(bpy, sc, arm, lin, piv)
    if C.get('folk'): import folk; return folk.build(K, C['folk'], C)
    return globals()[C['foe']](K, C)

def warden(K, C):
    """A furnace that walks: iron barrel, grate, two chimneys, leather apron, and a hammer as long as he is tall."""
    on, both = K.on, K.both
    for o in K.sc.objects:
        if o.type == 'MESH' and 'Head' in o.name: o.hide_render = True
    on('Torso', 'ball', (.80, .64, .76), (0, .05, .12), IRON); on('Abdomen', 'ball', (.70, .58, .46), (0, 0, .02), IRON)
    on('Torso', 'tube', (.44, .44, .10), (0, -.31, .06), COPPER, (90, 0, 0)); on('Torso', 'tube', (.34, .34, .12), (0, -.32, .06), MOLTEN, (90, 0, 0), glow=1.7)
    for x in (-.09, 0, .09): on('Torso', 'box', (.028, .05, .36), (x, -.385, .06), ('2a2422', .6, .5))
    # chimneys on the back
    for x in (-.2, .2): on('Torso', 'tube', (.17, .17, .56), (x, .30, .50), IRON, (-14, 0, 0)); on('Torso', 'tube', (.21, .21, .07), (x, .37, .76), COPPER, (-14, 0, 0)); on('Torso', 'tube', (.13, .13, .02), (x, .38, .80), MOLTEN, (-14, 0, 0), glow=2)
    # head: a small helmet low between the shoulders, a slit of light, a beard of embers
    on('Head', 'ball', (.38, .42, .44), (0, -.16, .12), EDGE); on('Head', 'box', (.30, .05, .06), (0, -.355, .13), MOLTEN, glow=5, bevel=.005); on('Head', 'box', (.06, .44, .12), (0, -.16, .32), COPPER)
    for x, l in ((-.13, .15), (-.07, .20), (0, .25), (.07, .20), (.13, .15)): on('Head', 'spike', (.10, .08, l), (x, -.33, .02 - l * .4), MOLTEN, (190, 0, 0), glow=1.2)
    # shoulders like anvils
    both('UpperArm', 'ball', (.56, .58, .50), (.10, 0, .08), EDGE, (0, 16, 0), cut=-.12); both('UpperArm', 'tube', (.59, .61, .06), (.08, 0, .02), COPPER, (0, 16, 0)); both('UpperArm', 'spike', (.15, .15, .26), (.18, 0, .40), COPPER, (0, 22, 0))
    both('LowerArm', 'tube', (.25, .25, .27), (.13, 0, 0), IRON, (0, 90, 0)); both('LowerArm', 'tube', (.29, .29, .05), (.02, 0, 0), COPPER, (0, 90, 0)); both('LowerArm', 'tube', (.29, .29, .05), (.24, 0, 0), COPPER, (0, 90, 0)); both('Wrist', 'ball', (.24, .22, .20), (.09, 0, 0), ('4a3a34', .2, .6))
    # apron, belt, boots
    on('Hips', 'tube', (.66, .54, .12), (0, 0, .05), COPPER); [on('Hips', 'box', (.24, .04, .60), (x, -.26 + abs(x) * .35, -.26), HIDE, (7, 0, x * 170)) for x in (-.2, 0, .2)]; [on('Hips', 'box', (.25, .05, .06), (x, -.30 + abs(x) * .35, -.53), COPPER, (7, 0, x * 170)) for x in (-.2, 0, .2)]; on('Hips', 'box', (.14, .06, .14), (0, -.30, .05), EDGE)
    both('UpperLeg', 'ball', (.30, .34, .44), (0, 0, -.18), HIDE); both('LowerLeg', 'tube', (.27, .29, .36), (0, 0, -.22), IRON); both('LowerLeg', 'ball', (.24, .24, .22), (0, -.06, 0), EDGE); both('Foot', 'ball', (.27, .46, .22), (0, -.10, 0), IRON)
    ham = K.bpy.data.objects.new('ham', None); K.sc.collection.objects.link(ham)
    def bit(kind, size, z, c, turn=(0, 0, 0), y=0, **k): o = K.shape(kind, size, c, **k); o.parent = ham; o.location = (0, y, z); o.rotation_euler = [math.radians(v) for v in turn]; return o
    haft = bit('tube', (.085, .085, 1.55), .22, HIDE); hot = K.bpy.data.materials.new('haft'); hot.use_nodes = True; hb = hot.node_tree.nodes['Principled BSDF']; haft.data.materials.clear(); haft.data.materials.append(hot)
    bit('box', (.44, .56, .44), 1.05, EDGE, bevel=.05); bit('box', (.50, .10, .50), 1.05, IRON, y=.31, bevel=.03); bit('box', (.50, .10, .50), 1.05, IRON, y=-.31, bevel=.03)
    for y in (.37, -.37):
        bit('tube', (.30, .30, .03), 1.05, MOLTEN, (90, 0, 0), y=y, glow=1.6)
    bit('box', (.46, .13, .46), 1.05, COPPER, bevel=.01); bit('ball', (.14, .14, .14), -.56, COPPER)
    V = Vector
    # each frame: grip, way to the head, lean ahead, turn to the left (degrees), knees, how white the haft is
    CARRY = (V((-.34, -.42, 1.12)), V((-.16, .62, .78)), 4, 0, 0, 0)
    SLAM = [(V((-.18, -.52, 1.25)), V((-.10, -.10, 1)), 4, 0, 0, .25), (V((-.06, -.48, 1.65)), V((-.05, .0, 1)), 0, 0, 0, .5), (V((0, -.30, 1.95)), V((0, .10, 1)), -8, 0, 0, .8), (V((0, -.20, 2.06)), V((0, .22, 1)), -13, 0, 0, 1), (V((0, -.14, 2.10)), V((0, .32, 1)), -17, 0, 0, 1),
        (V((0, -.72, 1.65)), V((0, -.85, .35)), 14, 0, .06, 1), (V((0, -.70, .92)), V((0, -.80, -.62)), 38, 0, .16, .7), (V((0, -.70, .90)), V((0, -.80, -.62)), 40, 0, .18, .45), (V((0, -.70, .90)), V((0, -.80, -.62)), 38, 0, .17, .3), (V((0, -.70, .91)), V((0, -.80, -.62)), 36, 0, .16, .2)]
    SWEEP = [(V((-.36, -.42, 1.12)), V((-.60, -.05, .50)), 6, -14, .02, 0), (V((-.46, -.26, 1.08)), V((-.90, .20, .22)), 10, -34, .05, 0), (V((-.50, -.14, 1.05)), V((-.92, .42, .10)), 12, -50, .08, 0), (V((-.52, -.08, 1.05)), V((-.90, .52, .08)), 12, -58, .09, 0), (V((-.52, -.05, 1.05)), V((-.88, .58, .06)), 12, -62, .10, 0),
        (V((-.40, -.56, 1.0)), V((-.75, -.66, -.05)), 14, -20, .10, 0), (V((0, -.68, .98)), V((.10, -1, -.08)), 16, 18, .10, 0), (V((.34, -.52, 1.0)), V((.90, -.42, 0)), 14, 46, .09, 0), (V((.42, -.38, 1.05)), V((.95, .05, .12)), 12, 58, .07, 0), (V((.42, -.38, 1.08)), V((.95, .12, .2)), 10, 54, .05, 0)]
    def move(act, t):
        P = K.piv.matrix_world.to_3x3().normalized(); one = act in ('idle', 'run', 'hit'); white = 0
        if act == 'death':
            M = K.world('Middle1.R'); R = M.to_3x3().normalized(); u = (R @ V((-1, 0, 0))).normalized(); f = (R @ V((0, 1, 0))).normalized(); G = M.translation
            low = G + u * 1.05
            if low.z < .3: u = V((u.x, u.y, 0)).normalized() if V((u.x, u.y)).length > .1 else P @ V((0, -1, 0)); G = V((G.x, G.y, max(.26, G.z)))
        else:
            n = 0 if one else min(9, round(t * 10)); G, u, lean, yaw, knee, white = CARRY if one else (SLAM if act == 'slam' else SWEEP)[n]; G, u = G.copy(), u.normalized()
            if one: s = math.sin(math.tau * t * (2 if act == 'run' else 1)); G.z += .025 * s; lean += {'run': 9, 'hit': -12}.get(act, 0)
            if knee: b = K.arm.pose.bones['Body']; b.matrix = K.arm.matrix_world.inverted() @ Matrix.Translation((0, 0, -knee)) @ K.world('Body'); K.bpy.context.view_layer.update()
            K.turn('Abdomen', Matrix.Rotation(math.radians(yaw), 3, 'Z') @ Matrix.Rotation(math.radians(lean), 3, 'X'))
            K.turn('Head', Matrix.Rotation(math.radians(-yaw * .8), 3, 'Z') @ Matrix.Rotation(math.radians(-lean * .7), 3, 'X'))
            K.reach('R', G, V((-.8, .3, -.6)))
            if not one: K.reach('L', G - u * .34, V((.8, .3, -.6)))
            f = V((0, -1, 0)) if abs(u.y) < .7 else V((0, 0, 1)); f = (f - u * f.dot(u)).normalized()
            if act == 'attack': f = V((0, 0, 1)).cross(u).normalized()
            G, u, f = K.piv.matrix_world @ G, P @ u, P @ f
        f = (f - u * f.dot(u)).normalized(); ham.matrix_world = Matrix.Translation(G) @ Matrix((f.cross(u), f, u)).transposed().to_4x4()
        c = K.lin('8a5e34'); hb.inputs['Base Color'].default_value = c if not white else tuple(v * (1 - white) for v in c[:3]) + (1,); hb.inputs['Emission Color'].default_value = K.lin('ffb050' if white < .6 else 'fff6e0'); hb.inputs['Emission Strength'].default_value = white * 4
        K.place()
    return move

def brute(K, C):
    """Pale slag that got up: boulders for shoulders and fists, and a yellow vein in the chest."""
    on, both = K.on, K.both; YELLOW = ('ffd21a', 0, .5)
    both('UpperArm', 'rock', (1.25, 1.2, 1.05), (.10, .02, .18), PALE, (0, 20, 0)); both('UpperArm', 'spike', (.34, .34, .62), (.28, .05, .78), STONE, (0, 24, 0)); both('UpperArm', 'spike', (.26, .26, .46), (-.12, .22, .78), STONE, (-14, 6, 0))
    on('Torso', 'rock', (1.15, .75, .95), (0, .42, .30), STONE); on('Torso', 'spike', (.36, .36, .62), (0, .66, .78), PALE, (-28, 0, 0))
    both('LowerArm', 'rock', (.72, .62, .60), (.30, 0, 0), STONE); both('Middle1', 'rock', (.92, .92, .86), (.14, 0, 0), PALE); 
    both('LowerLeg', 'rock', (.58, .62, .56), (0, 0, -.18), STONE)
    for x, z, l, a in ((-.10, .42, .34, 28), (.06, .20, .34, -34), (-.05, -.02, .30, 26)): on('Torso', 'box', (.15, .09, l * 1.35), (x * 1.3, -.62, z * 1.2 - .16), YELLOW, (0, a, 0), glow=1.5)
    return lambda act, t: K.place()

def imp(K, C):
    """A live coal with horns: all ember, black only at the ends."""
    on, both = K.on, K.both; COAL = ('2a1c1a', 0, .7)
    for q in (1, -1): on('Head', 'spike', (.36, .36, .70), (.62 * q, .1, .62), COAL, (0, 58 * q, 0), posed=True); on('Head', 'spike', (.30, .30, .66), (.90 * q, .1, .98), ('f0d0a0', 0, .6), (0, 6 * q, 0), posed=True)
    for z, l in ((.36, .5), (.0, .42)): on('Torso', 'spike', (.24, .24, l), (0, .50, z), COAL, (-70, 0, 0))
    both('Middle1', 'ball', (.46, .46, .42), (.10, 0, 0), COAL)
    return lambda act, t: K.place()

def warlock(K, C):
    """A bone face in a tall violet hood, a robe that ends in rags, and a light in each hand."""
    on, both = K.on, K.both; ROBE, DEEP, GLOW = ('6a3cc0', 0, .75), ('3a2070', 0, .85), ('b060ff', 0, .5)
    on('Torso', 'cone', (1.75, 1.45, 1.75), (0, .05, -.62), ROBE, top=.42); on('Torso', 'tube', (1.02, .92, .12), (0, .03, .02), ('d0a050', .7, .4)); on('Torso', 'box', (.34, .06, 1.35), (0, -.56, -.72), ('d0a050', .7, .4), (-15, 0, 0))
    for i in range(9): a = i * math.tau / 9; on('Torso', 'spike', (.52, .22, .62), (math.sin(a) * .74, .05 - math.cos(a) * .61, -1.66), DEEP, (180, 0, math.degrees(a)))
    on('Head', 'cone', (1.85, 1.6, .85), (0, .32, .62), ROBE, (-24, 0, 0), top=.62); on('Head', 'spike', (1.18, 1.05, 1.05), (0, .74, 1.30), ROBE, (-38, 0, 0)); on('Head', 'ball', (1.5, 1.15, 1.5), (0, .55, .28), DEEP)
    both('UpperArm', 'ball', (.85, .85, .66), (0, .05, .05), ROBE, (0, 20, 0)); both('LowerArm', 'cone', (.52, .52, .72), (.28, 0, 0), ROBE, (0, -90, 0), top=.55); both('Middle1', 'ball', (.42, .42, .42), (.24, -.06, .10), GLOW, glow=1.8)
    return lambda act, t: K.place()

def held(K, side, way):
    """A frame for something in the hand, upright on the first idle frame: x to its left, y back, z up."""
    e = K.bpy.data.objects.new('held', None); K.sc.collection.objects.link(e); b = 'handslot.' + side; w = K.world(b)
    K.follow.append((e, b, w.normalized().inverted() @ Matrix.Translation(w.translation) @ Matrix.Rotation(math.radians(way), 4, 'Z'))); return e

def shield(K, C):
    """Burnt bones behind a door of green bronze, taller than they are wide."""
    BRONZE, RIM, IRON2 = ('2fa08c', .25, .5), ('e0b050', .6, .35), ('4a4644', .5, .5); e = held(K, 'l', 10)
    def bit(kind, size, at, c, turn=(0, 0, 0), **k): o = K.shape(kind, size, c, **k); o.parent = e; o.location = [v * 1.25 for v in at]; o.scale = (1.25,) * 3; o.rotation_euler = [math.radians(v) for v in turn]
    for x in (-.2, 0, .2): bit('box', (.225, .07, 1.0 if x else 1.14), (x, -.12 + abs(x) * .3, .02), BRONZE, (0, 0, x * 80)); bit('box', (.225, .09, .07), (x, -.13 + abs(x) * .3, .5 if x == 0 else .46), RIM, (0, 0, x * 80)); bit('box', (.225, .09, .07), (x, -.13 + abs(x) * .3, -.44), RIM, (0, 0, x * 80))
    bit('ball', (.26, .16, .26), (0, -.17, .04), RIM); bit('spike', (.12, .12, .24), (0, -.30, .04), RIM, (90, 0, 0))
    for x in (-.1, .1): bit('box', (.035, .02, .8), (x, -.165, .02), IRON2)
    K.both('upperarm', 'ball', (.34, .36, .28), (.03, 0, .04), BRONZE, (0, 18, 0))
    return lambda act, t: K.place()

def mender(K, C):
    """A thin healer in a pale shroud, under a crook with a green lantern."""
    CLOTH, GREEN, WOOD = ('c8c6a4', 0, .85), ('2cff8c', 0, .5), ('6a4a2c', 0, .75); e = held(K, 'r', 0)
    def bit(kind, size, at, c, turn=(0, 0, 0), **k): o = K.shape(kind, size, c, **k); o.parent = e; o.location = at; o.rotation_euler = [math.radians(v) for v in turn]
    bit('tube', (.065, .065, 1.45), (0, 0, .40), WOOD); bit('box', (.42, .06, .06), (-.15, 0, 1.12), WOOD); bit('tube', (.02, .02, .14), (-.32, 0, 1.04), WOOD)
    bit('ball', (.27, .27, .33), (-.32, 0, .84), GREEN, glow=1.4); bit('spike', (.32, .32, .14), (-.32, 0, 1.04), WOOD); bit('tube', (.25, .25, .05), (-.32, 0, .67), WOOD)
    K.on('hips', 'cone', (.92, .84, .86), (0, .02, .16), CLOTH, top=.5, posed=True); K.on('hips', 'tube', (.62, .56, .07), (0, 0, .18), ('1f9a5c', 0, .7), posed=True); K.on('hips', 'box', (.13, .04, .66), (0, -.36, .14), ('1f9a5c', 0, .7), (-14, 0, 0), posed=True)
    K.on('head', 'ball', (.98, .92, 1.0), (0, .20, .34), CLOTH, posed=True); K.on('head', 'spike', (.50, .50, .60), (0, .46, .80), CLOTH, (-40, 0, 0), posed=True)
    return lambda act, t: K.place()
