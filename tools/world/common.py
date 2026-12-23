"""Shared camera, light and maths for the world renders. 5 m in Blender = 1 unit in the game rules."""
import bpy, math
import numpy as np
EL = math.asin(.56); M = 5.0
lin = lambda h: tuple((c / 12.92 if c <= .04045 else ((c + .055) / 1.055) ** 2.4) for c in (int(h[i:i + 2], 16) / 255 for i in (0, 2, 4)))
def scene(rs, w, h, look=(0, 0, 0), samples=32, transparent=True):
    """rs: picture points per game unit across the screen."""
    bpy.ops.wm.read_factory_settings(use_empty=True); sc = bpy.context.scene; ppm = rs * math.sqrt(2) / M
    cam = bpy.data.cameras.new('c'); cam.type = 'ORTHO'; co = bpy.data.objects.new('c', cam); sc.collection.objects.link(co); sc.camera = co; cam.clip_end = 200
    co.rotation_euler = (math.pi / 2 - EL, 0, 0); frame(sc, w, h, look, ppm)
    def sun(rot, e, c, ang):
        l = bpy.data.lights.new('s', 'SUN'); l.energy = e; l.color = c; l.angle = ang; o = bpy.data.objects.new('s', l); o.rotation_euler = [math.radians(r) for r in rot]; sc.collection.objects.link(o); return o
    # same as the figures: key from the upper left, cold light along the back edge
    sun((52, 0, -44), 3.9, (1, .86, .7), .12); sun((-62, 0, 200), 1.7, (.5, .66, 1), .2)
    wd = bpy.data.worlds.new('w'); sc.world = wd; wd.use_nodes = True; bg = wd.node_tree.nodes['Background']; bg.inputs[0].default_value = (.30, .33, .42, 1); bg.inputs[1].default_value = .6
    r = sc.render; r.engine = 'CYCLES'; cy = sc.cycles; cy.samples = samples; cy.use_denoising = True; cy.device = 'CPU'; cy.max_bounces = 3; r.film_transparent = transparent; r.use_persistent_data = False; r.threads_mode = 'FIXED'; r.threads = 2
    sc.view_settings.view_transform = 'Standard'; r.image_settings.file_format = 'PNG'; r.image_settings.color_mode = 'RGBA'
    return sc, ppm
def frame(sc, w, h, look, ppm):
    co = sc.camera; sc.render.resolution_x = w; sc.render.resolution_y = h; co.data.ortho_scale = max(w, h) / ppm
    co.location = (look[0], look[1] - 60 * math.cos(EL), look[2] + 60 * math.sin(EL))
class Tile:
    """Height and colour maps that repeat, n points over 10 m."""
    def __init__(s, n=1000, seed=1): s.n = n; s.r = np.random.default_rng(seed); q = np.fft.fftfreq(n, 1 / n); s.f = np.hypot(*np.meshgrid(q, q)); s.f[0, 0] = 1; a = (np.arange(n) + .5) * 10 / n; s.x, s.y = np.meshgrid(a, a)
    def noise(s, beta=2., lo=1, hi=400):
        """Mean 0, spread 1. lo and hi: waves per 10 m."""
        z = np.fft.ifft2(np.fft.fft2(s.r.normal(size=(s.n, s.n))) * s.f ** (-beta / 2) * ((s.f >= lo) & (s.f <= hi))).real; return (z - z.mean()) / z.std()
    def cells(s, k, jit=.8, warp=.0, stretch=1.):
        """Stones on a loose grid of k by k: distance to the nearest edge (m), stone number, offset from its middle."""
        c = 10 / k; p = (np.stack(np.meshgrid(np.arange(k), np.arange(k)), -1) + .5 + s.r.uniform(-.5, .5, (k, k, 2)) * jit) * c; x, y = s.x, s.y
        if warp: x = x + s.noise(3, 2, 40) * warp; y = y + s.noise(3, 2, 40) * warp
        i, j = np.floor(x / c).astype(int), np.floor(y / c).astype(int); D = []; N = []
        for dj in (-2, -1, 0, 1, 2):
            for di in (-2, -1, 0, 1, 2):
                a, b = i + di, j + dj; q = p[b % k, a % k]; D.append(np.hypot((q[..., 0] + (a // k) * 10 - x) * stretch, q[..., 1] + (b // k) * 10 - y)); N.append((b % k) * k + a % k)
        D = np.stack(D); N = np.stack(N); o = np.argsort(D, 0)[:2]; d = np.take_along_axis(D, o, 0); return (d[1] - d[0]) / 2, np.take_along_axis(N, o[:1], 0)[0], d[0]
    def slabs(s, rows, lo, hi):
        """Cut stones in rows of uneven height."""
        e = np.full((s.n, s.n), 9.); num = np.zeros((s.n, s.n), int); h = s.r.uniform(.75, 1.3, rows); ys = np.concatenate([[0], np.cumsum(h) / h.sum() * 10]); k = 0
        for a, b in zip(ys, ys[1:]):
            w = []
            while sum(w) < 10: w.append(s.r.uniform(lo, hi))
            w = np.array(w); xs = np.concatenate([[0], np.cumsum(w) / w.sum() * 10]); off = s.r.uniform(0, 10)
            for c, d in zip(xs, xs[1:]):
                k += 1; X = (s.x - off) % 10; m = (s.y >= a) & (s.y < b) & (X >= c) & (X < d); e[m] = np.minimum(np.minimum(s.y - a, b - s.y), np.minimum(X - c, d - X))[m]; num[m] = k
        return e, num
sm = lambda a, b, x: (lambda t: t * t * (3 - 2 * t))(np.clip((x - a) / (b - a), 0, 1))
def mix(a, b, k): return a * (1 - k[..., None]) + b * k[..., None]
col = lambda h: np.array(lin(h))
