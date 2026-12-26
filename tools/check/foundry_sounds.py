"""The sounds of the Bell Foundry, made from scratch: foundry_sounds.py <sounds dir>"""
import numpy as np, subprocess, sys, os
R = 44100; r = np.random.default_rng(3); T = lambda s: np.arange(int(R * s)) / R; O = sys.argv[1]
def noise(n): return r.normal(size=n)
def band(x, lo, hi):
    f = np.fft.rfftfreq(len(x), 1 / R); w = 1 / (1 + (lo / np.maximum(f, 1)) ** 6) / (1 + (f / hi) ** 6); return np.fft.irfft(np.fft.rfft(x) * w, len(x))
def room(x, s=1.1, k=.28):
    n = int(R * s); h = noise(n) * np.exp(-T(s) * 5 / s); h = band(h, 200, 4200); L = len(x) + n; w = np.fft.irfft(np.fft.rfft(x, L) * np.fft.rfft(h / np.sqrt((h ** 2).sum()), L), L); return np.r_[x, np.zeros(n)] + k * w
def save(n, x, peak=.85):
    x = x / np.abs(x).max() * peak; m = int(R * .02); x[-m:] *= np.linspace(1, 0, m); x[:60] *= np.linspace(0, 1, 60); p = subprocess.run(['ffmpeg', '-y', '-loglevel', 'error', '-f', 'f32le', '-ar', str(R), '-ac', '1', '-i', '-', '-b:a', '64k', f'{O}/{n}.mp3'], input=x.astype('<f4').tobytes()); print(n, round(len(x) / R, 2), 's', os.path.getsize(f'{O}/{n}.mp3') // 1024, 'KB')
def bell(f, s, bright=1.):
    t = T(s); x = 0  # hum, prime, a minor third, fifth, octave: that is what makes it a bell and not a gong
    for m, a, d in ((.5, .6, 1), (1, .8, .7), (1.19, .7, .55), (1.5, .3, .4), (2, 1, .5), (2.52, .35, .3), (2.99, .4 * bright, .22), (4.1, .3 * bright, .14), (5.4, .2 * bright, .09)): x = x + a * np.sin(2 * np.pi * f * m * t + m) * np.exp(-t / (s * d * .42)) * (1 + .12 * np.sin(2 * np.pi * (1.1 + m) * t))
    return x + band(noise(len(t)), 1500, 7000) * np.exp(-t * 90) * 1.2 * bright
def voice(f, s, formants, vib=5.2):
    t = T(s); ph = 2 * np.pi * np.cumsum(f * (1 + .012 * np.sin(2 * np.pi * vib * t + r.uniform(0, 6)))) / R; x = sum(np.sin(ph * k) / k for k in range(1, 26)); return sum(a * band(x, c * .82, c * 1.2) for c, a in formants)
save('bell_toll', room(bell(174, 2.6), 1.4, .35)); t = T(.6); save('bell_lift', band(noise(len(t)), 300, 1500) * (.5 + .5 * np.sign(np.sin(2 * np.pi * (18 + 26 * t) * t))) * np.sin(np.pi * t / .6) + .5 * bell(520, .6, .3) * t / .6, .5)
t = T(1.0); save('pour_warn', band(noise(len(t)), 90, 700) * (t ** 1.4) * (1 + .5 * np.sin(2 * np.pi * 11 * t)) + .35 * bell(392, 1.0, .2), .55)
t = T(2.0); e = np.minimum(t / .08, 1) * np.exp(-t * 1.5); gl = sum(np.sin(2 * np.pi * (f0 + 90 * np.sin(2 * np.pi * v * t + p)) * t) * np.maximum(0, np.sin(2 * np.pi * v * 1.7 * t + p)) ** 5 for f0, v, p in ((170, 5.1, 0), (230, 6.7, 2), (300, 8.3, 4))); save('pour', room(band(noise(len(t)), 120, 900) * e * 2.2 + band(noise(len(t)), 2500, 9000) * e * .55 + gl * e * .5, .7, .2))
t = T(1.3); save('bronze_burst', room(band(noise(len(t)), 60, 500) * np.exp(-t * 7) * 3 + band(noise(len(t)), 2000, 9000) * np.exp(-t * 4) * .9 + bell(233, 1.3) * .5 + sum(np.where(t > d, bell(f, 1.3, 1.4)[np.maximum(0, (np.arange(len(t)) - int(d * R)))] * .16, 0) for d, f in ((.09, 880), (.17, 1170), (.26, 990), (.38, 1480)))))
t = T(.75); c = sum(np.where(t > d, np.exp(-(t - d) * 60) * a, 0) for d, a in ((0, 1), (.03, .6), (.07, .7), (.13, .5), (.2, .4), (.31, .25))); save('mould_break', room(band(noise(len(t)), 500, 5200) * c + bell(640, .75, .4) * .12, .5, .2), .8); t = T(.22); save('mould_crack', band(noise(len(t)), 700, 4800) * np.exp(-t * 45), .6)
F = ((700, 1), (1150, .5), (2700, .12)); x = sum(voice(f, 1.0, F) for f in (220, 261.6, 311.1, 329.6)); t = T(1.0); save('choir_sing', room(x * np.minimum(t / .5, 1) * np.minimum((1 - t) / .12, 1), 1.0, .5), .6); t = T(.5); x = sum(voice(f * np.linspace(1.3, .8, len(t)), .5, F) for f in (330, 392)); save('choir_shot', room(x * np.exp(-t * 7), .5, .3), .55)
t = T(1.1); x = sum(voice(f * np.exp(-t * 1.1), 1.1, ((520, 1), (980, .5), (2300, .15))) for f in (330, 349, 392)); save('choir_death', room(x * np.minimum(t / .03, 1) * np.exp(-t * 2.6), 1.0, .45), .7)
t = T(.42); f = 150 * np.exp(-t * 3) + 60; x = voice(f, .42, ((420, 1), (900, .7), (1700, .3)), 30); save('hound_bark', np.tanh(x / np.abs(x).max() * 4) * np.minimum(t / .02, 1) * np.exp(-t * 7) + band(noise(len(t)), 300, 2200) * np.exp(-t * 12) * .35, .7)
t = T(1.0); save('bellows_breath', band(noise(len(t)), 100, 800) * np.sin(np.pi * np.minimum(t / .8, 1)) ** 2 * (1 + .3 * np.sin(2 * np.pi * 23 * t)) + band(noise(len(t)), 900, 3500) * np.sin(np.pi * np.minimum(t / .8, 1)) ** 3 * .3, .8)
t = T(1.3); save('ringer_death', room(bell(146, 1.3, 1.2) * .8 + np.where(t > .28, bell(155, 1.3, .8)[np.maximum(0, np.arange(len(t)) - int(.28 * R))] * .5, 0) + band(noise(len(t)), 120, 700) * np.exp(-t * 9), .6, .25))
t = T(.95); u = t / .95; save('mould_fall', sum(np.where(t > d, bell(f, .95, .2)[np.maximum(0, np.arange(len(t)) - int(d * R))] * np.exp(-np.maximum(0, t - d) * 26) * .5, 0) for d, f in zip(np.arange(0, .7, .055), r.uniform(900, 1700, 13))) + band(noise(len(t)), 150, 1200) * u ** 3 * 1.6, .6)
t = T(1.2); save('mould_land', room(np.sin(2 * np.pi * (48 * t + 34 * (1 - np.exp(-t * 22)) / 22)) * np.exp(-t * 9) * 1.6 + band(noise(len(t)), 80, 900) * np.exp(-t * 16) * 2.2 + bell(118, 1.2, .8) * .35, .8, .25), .9)
# The Bellmother: a bell as large as a room, and the woman inside it
def at(d, x, n): y = np.zeros(n); i = int(d * R); m = min(len(x), n - i); y[i:i + m] = x[:m]; return y
W = ((560, 1), (1020, .55), (2500, .18)); t = T(2.2); x = sum(voice(f * (1 + .10 * np.sin(np.pi * np.minimum(t / 1.5, 1)) - .18 * np.maximum(0, t - 1.3)), 2.2, W) for f in (247, 261.6, 370)); e = np.minimum(t / .35, 1) * np.exp(-np.maximum(0, t - 1.2) * 3)
save('mother_wake', room(.9 * x / np.abs(x).max() * e + at(.0, bell(82, 2.2, .8), len(t)) * .35, 1.5, .5), .85)
save('mother_ring', room(bell(82, 3.0, 1.5) + .5 * bell(123.5, 3.0, .8) + 1.5 * band(noise(int(R * 3)), 60, 600) * np.exp(-T(3.0) * 14), 1.4, .35), .95)
t = T(.8); save('mother_swing', band(noise(len(t)), 120, 900) * np.sin(np.pi * t / .8) ** 2 * (1 + .4 * np.sin(2 * np.pi * 7 * t)) + .25 * bell(220, .8, .1) * t, .5)
t = T(1.4); save('mother_slam', room(np.sin(2 * np.pi * (44 * t + 40 * (1 - np.exp(-t * 20)) / 20)) * np.exp(-t * 7) * 1.8 + band(noise(len(t)), 70, 1100) * np.exp(-t * 13) * 2.4 + bell(98, 1.4, 1.2) * .5, .9, .28), .92)
t = T(1.5); save('mother_crack', room(at(0, bell(82, 1.5, 1.6), len(t)) * np.exp(-t * 3) + .7 * at(.02, bell(87.5, 1.4, 1.4), len(t)) * np.exp(-t * 3) + 2.2 * band(noise(len(t)), 900, 7000) * sum(np.where(t > d, np.exp(-(t - d) * 55) * a, 0) for d, a in ((0, 1), (.05, .7), (.12, .8), (.21, .4))), .9, .3), .9)
t = T(2.6); x = voice(262 * (1 + .25 * np.exp(-t * 2)), 2.6, W) + voice(277 * (1 + .25 * np.exp(-t * 2)), 2.6, W)
save('mother_break', room(sum(at(d, bell(f, 1.8, 1.4), len(t)) * a for d, f, a in ((0, 82, 1), (.06, 87, .8), (.22, 131, .5), (.41, 196, .4), (.62, 311, .3), (.85, 466, .22))) + 2.5 * band(noise(len(t)), 300, 6500) * np.exp(-t * 6) + 1.1 * x / np.abs(x).max() * np.exp(-np.maximum(0, t - .5) * 2) * np.minimum(t / .1, 1), 1.2, .35), .95)
t = T(3.2); x = sum(voice(f * np.exp(-t * .28), 3.2, W) for f in (311, 330)); save('mother_death', room(x / np.abs(x).max() * np.minimum(t / .05, 1) * np.exp(-t * 1.5) + sum(at(d, bell(82 - 4 * i, 1.8, 1.0), len(t)) * (.8 - .15 * i) for i, d in enumerate((.15, .75, 1.5, 2.3))), 1.5, .45), .9)
