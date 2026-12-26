"""Armour and weapons for the hero, built from simple shapes and carried by the bones of the model.
gear 1: leather and a red cape. gear 2: steel shoulders and mail. gear 3: full plate and a closed helmet with glowing eyes.
gear 0 with a weapon: only the weapon is drawn, and the body hides what is behind it."""
import math
from mathutils import Matrix, Vector

STEEL, DARK, BRASS, LEATHER, RED = ('c2ccda', .8, .32), ('59616e', .85, .38), ('d09a3c', .9, .35), ('4e301d', 0, .7), ('8a160e', 0, .8)

def build(bpy, sc, arm, C, lin, piv):
    n, weapon = C['gear'], C.get('weapon'); step = []
    mats = {}
    def mat(c, glow=0):
        key = (c, glow)
        if key in mats: return mats[key]
        m = bpy.data.materials.new('gear'); m.use_nodes = True; nt = m.node_tree; b = nt.nodes['Principled BSDF']; hexa, metal, rough = c
        no = nt.nodes.new('ShaderNodeTexNoise'); no.inputs['Scale'].default_value = 14; no.inputs['Detail'].default_value = 7
        ra = nt.nodes.new('ShaderNodeValToRGB'); e = ra.color_ramp.elements; l = lin(hexa); e[0].position = .3; e[0].color = tuple(v * .5 for v in l[:3]) + (1,); e[1].position = .65; e[1].color = tuple(min(1, v * 1.15) for v in l[:3]) + (1,)
        nt.links.new(no.outputs[0], ra.inputs[0]); nt.links.new(ra.outputs[0], b.inputs['Base Color']); b.inputs['Metallic'].default_value = metal; b.inputs['Roughness'].default_value = rough
        if glow: b.inputs['Emission Color'].default_value = l; b.inputs['Emission Strength'].default_value = glow
        mats[key] = m; return m
    rest = {b.name: arm.matrix_world @ b.matrix_local for b in arm.data.bones}
    O = Vector((rest['Hips'].translation.x, rest['Hips'].translation.y, rest['Root'].translation.z))
    def shape(kind, size, bevel=.012, seg=20):
        if kind == 'ball': bpy.ops.mesh.primitive_uv_sphere_add(segments=seg, ring_count=12, radius=.5)
        elif kind == 'tube': bpy.ops.mesh.primitive_cylinder_add(vertices=seg, radius=.5, depth=1)
        elif kind == 'cone': bpy.ops.mesh.primitive_cone_add(vertices=seg, radius1=.5, radius2=0, depth=1)
        else: bpy.ops.mesh.primitive_cube_add(size=1)
        o = bpy.context.object
        for v in o.data.vertices: v.co = Vector((v.co.x * size[0], v.co.y * size[1], v.co.z * size[2]))
        if kind == 'box': m = o.modifiers.new('b', 'BEVEL'); m.width = bevel; m.segments = 2
        elif kind != 'cone':
            for p in o.data.polygons: p.use_smooth = True
        return o
    follow = []
    def part(bone, kind, size, at, c, turn=(0, 0, 0), glow=0, bevel=.012, cut=None):
        """at: right of the body, back, up, in metres from the ground between the feet."""
        o = shape(kind, size, bevel); o.data.materials.append(mat(c, glow))
        if cut is not None:  # keep only what is above this height of the shape
            import bmesh
            bm = bmesh.new(); bm.from_mesh(o.data); bmesh.ops.bisect_plane(bm, geom=bm.verts[:] + bm.edges[:] + bm.faces[:], plane_co=(0, 0, cut), plane_no=(0, 0, 1), clear_inner=True); bm.to_mesh(o.data)
            s = o.modifiers.new('s', 'SOLIDIFY'); s.thickness = .012
        world = Matrix.Translation(O + Vector(at)) @ Matrix.Rotation(math.radians(turn[2]), 4, 'Z') @ Matrix.Rotation(math.radians(turn[1]), 4, 'Y') @ Matrix.Rotation(math.radians(turn[0]), 4, 'X')
        follow.append((o, bone, rest[bone].normalized().inverted() @ world)); return o
    def both(bone, kind, size, at, c, turn=(0, 0, 0), **k):
        for s, side in ((1, 'L'), (-1, 'R')): part(f'{bone}.{side}', kind, size, (at[0] * s, at[1], at[2]), c, (turn[0], turn[1] * s, turn[2] * s), **k)
    if n:
        main = {1: LEATHER, 2: DARK, 3: STEEL}[n]
        # shoulders grow with the armour, because they are what one sees from above
        big = {1: .17, 2: .24, 3: .30}[n]
        both('UpperArm', 'ball', (big * 1.1, big * 1.15, big * .95), (.215, 0, 1.45), main, (0, 18, 0), cut=-big * .12)
        if n > 1:
            both('UpperArm', 'ball', (big * .92, big * .96, big * .7), (.285, 0, 1.40), main, (0, 26, 0), cut=-big * .1)
            both('UpperArm', 'tube', (big * 1.13, big * 1.17, .016), (.205, 0, 1.44), BRASS, (0, 18, 0))
        if n == 3: both('UpperArm', 'cone', (.055, .055, .17), (.24, 0, 1.63), DARK, (0, 16, 0))
        # chest and belt
        if n == 1:
            part('Chest', 'box', (.05, .03, .46), (0, -.125, 1.25), LEATHER, (8, 38, 0))
        else:
            part('Chest', 'ball', (.40, .27, .40), (0, -.02, 1.27), main); part('Abdomen', 'ball', (.33, .24, .24), (0, -.01, 1.08), DARK)
            if n == 3: part('Chest', 'box', (.022, .02, .30), (0, -.155, 1.27), BRASS); part('Chest', 'ball', (.075, .04, .075), (0, -.16, 1.31), ('ff7a1a', 0, .5), glow=5)
        part('Hips', 'tube', (.36, .27, .055), (0, 0, 1.0), LEATHER); part('Hips', 'box', (.085, .03, .075), (0, -.14, 1.0), BRASS)
        if n > 1: both('Hips', 'box', (.15, .03, .22), (.13, -.02, .88), main, (0, -14, 75)) if False else [part('Hips', 'box', (.035, .19, .24), (s * .185, 0, .87), main, (0, -s * 12, 0)) for s in (1, -1)]
        part('Hips', 'box', (.17, .02, .34), (0, -.125, .82), RED, (6, 0, 0))
        # arms and legs
        if n > 1:
            both('LowerArm', 'tube', (.125, .125, .19), (.44, 0, 1.44), main, (0, 90, 0)); both('LowerArm', 'tube', (.14, .14, .02), (.35, 0, 1.44), BRASS, (0, 90, 0))
            both('LowerLeg', 'ball', (.13, .14, .14), (.10, -.035, .55), main); both('LowerLeg', 'tube', (.135, .15, .30), (.10, -.01, .30), main)
        else:
            both('LowerArm', 'tube', (.105, .105, .17), (.45, 0, 1.44), LEATHER, (0, 90, 0)); both('LowerLeg', 'tube', (.135, .15, .27), (.10, -.005, .26), LEATHER)
        both('Foot', 'ball', (.125, .30, .12), (.10, -.075, .045), main if n > 1 else ('3a2416', 0, .7), cut=-.03)
        if n == 3:
            for o in sc.objects:
                if o.type == 'MESH' and 'Head' in o.name: o.hide_render = True
            part('Head', 'ball', (.25, .27, .31), (0, 0, 1.71), STEEL); part('Head', 'tube', (.262, .282, .02), (0, 0, 1.755), BRASS); part('Head', 'box', (.022, .30, .17), (0, .0, 1.83), DARK, bevel=.02)
            for s in (1, -1): part('Head', 'box', (.062, .02, .018), (s * .05, -.134, 1.715), ('ffa030', 0, .5), (0, s * 12, 0), glow=9, bevel=.003)
            part('Head', 'box', (.018, .02, .13), (0, -.137, 1.65), DARK, bevel=.004)
            both('Head', 'ball', (0.01, 0.01, 0.01), (0, 0, 1.7), DARK) if False else None
        # the cape: a sheet from the shoulders that swings with the move
        U, W = 13, 11; me = bpy.data.meshes.new('cape'); me.from_pydata([(0, 0, 0)] * (U * W), [], [(a * U + b, a * U + b + 1, (a + 1) * U + b + 1, (a + 1) * U + b) for a in range(W - 1) for b in range(U - 1)])
        cape = bpy.data.objects.new('cape', me); sc.collection.objects.link(cape); me.materials.append(mat(RED)); so = cape.modifiers.new('s', 'SOLIDIFY'); so.thickness = .012; su = cape.modifiers.new('u', 'SUBSURF'); su.levels = su.render_levels = 1
        for p in me.polygons: p.use_smooth = True
        inv = rest['Chest'].normalized().inverted()
        def sway(act, t):
            lift = {'run': .42, 'attack': .16, 'roll': .1, 'death': .04}.get(act, .05); M = inv @ Matrix.Translation(O); w = {1: .17, 2: .21, 3: .24}[n]
            for a in range(W):
                k = a / (W - 1)
                for b in range(U):
                    u = b / (U - 1) * 2 - 1; ph = math.tau * t * (2 if act == 'run' else 1)
                    z = 1.44 - (.80 + (.06 * math.sin(b * 2.7) + .05 * math.sin(b * 5.1)) * (k > .85)) * k + lift * .34 * k * k; y = .115 + .03 * k + lift * k ** 1.35 + math.sin(ph - k * 3.2 + u) * (.05 if act == 'run' else .018) * k - abs(u) * .03 * (1 - k) + math.cos(u * 11) * .022 * (k ** .7) + math.sin(ph * .5 + u * 4) * .02 * k
                    me.vertices[a * U + b].co = M @ Vector((u * (w + .10 * k) + math.sin(ph + k * 2) * .03 * k, y, z))
            me.update()
        step.append(sway); follow.append((cape, 'Chest', Matrix.Identity(4)))
    if weapon:
        ham = bpy.data.objects.new('grip', None); sc.collection.objects.link(ham); W = ('dfe7f2', .75, .28)
        def bit(kind, size, z, c, x=0, y=0, turn=(0, 0, 0), bevel=.01):
            o = shape(kind, size, bevel); o.data.materials.append(mat(c)); o.location = (x, y, z); o.rotation_euler = [math.radians(v) for v in turn]; o.parent = ham; return o
        def flat(points, thick, c, y=0):
            m = bpy.data.meshes.new('f'); k = len(points); v = [(x, -thick, z) for x, z in points] + [(x, thick, z) for x, z in points]
            m.from_pydata(v, [], [tuple(range(k)), tuple(reversed(range(k, 2 * k)))] + [(i, (i + 1) % k, (i + 1) % k + k, i + k) for i in range(k)]); m.update()
            o = bpy.data.objects.new('f', m); sc.collection.objects.link(o); m.materials.append(mat(c)); b = o.modifiers.new('b', 'BEVEL'); b.width = thick * .8; b.segments = 1; o.parent = ham; o.location.y = y; return o
        if 'smith' in C:
            import smith; smith.weapon(bpy, sc, lin, weapon, ham)
        elif weapon == 1:
            bit('tube', (.045, .045, .24), 0, LEATHER); bit('ball', (.075, .075, .075), -.14, BRASS); bit('box', (.34, .06, .055), .14, BRASS)
            flat([(-.066, .16), (.066, .16), (.082, .55), (.074, .95), (0, 1.17), (-.074, .95), (-.082, .55)], .018, W); flat([(-.016, .18), (.016, .18), (.012, .9), (-.012, .9)], .024, DARK)
        elif weapon == 2:
            bit('tube', (.052, .052, 1.12), .36, LEATHER); bit('ball', (.075, .075, .075), -.2, BRASS); bit('tube', (.075, .075, .2), .80, BRASS)
            flat([(.02, .68), (.16, .60), (.37, .50), (.43, .66), (.45, .80), (.43, .94), (.37, 1.10), (.16, 1.0), (.02, .92)], .024, W); flat([(-.02, .74), (-.17, .77), (-.26, .80), (-.17, .85), (-.02, .88)], .026, W); bit('cone', (.055, .055, .16), .99, W)
        else:
            bit('tube', (.056, .056, 1.12), .34, LEATHER); bit('ball', (.08, .08, .08), -.22, BRASS); bit('box', (.44, .25, .25), .88, W, bevel=.03)
            for x in (-.2, .2): bit('box', (.05, .275, .275), .88, BRASS, x=x, bevel=.012)
            bit('box', (.12, .27, .27), .88, DARK, bevel=.012); bit('cone', (.07, .07, .12), 1.06, DARK)
        for o in sc.objects:
            if o.type == 'MESH' and o.parent is not ham: o.is_holdout = True
        def seat(act, t):
            pb = arm.pose.bones['Middle1.R']; M = arm.matrix_world @ pb.matrix; R = M.to_3x3().normalized(); up = (R @ Vector((-1, 0, 0))).normalized(); f = (R @ Vector((0, 1, 0))).normalized()
            ham.matrix_world = Matrix.Translation(C['hand']['hand'] if 'hand' in C else M @ Vector((0, pb.length * .5, 0))) @ Matrix((f, f.cross(up) * -1, up)).transposed().to_4x4()
        step.append(seat)
    def every(act, t):
        for s in step: s(act, t)
        for o, bone, local in follow: o.matrix_world = (arm.matrix_world @ arm.pose.bones[bone].matrix).normalized() @ local
        bpy.context.view_layer.update()
    return every
