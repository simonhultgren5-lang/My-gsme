// Effects for the big nodes of the tree, made by Gemini (docs/from_gemini/powers_demo.html). web/glow.js decides when they are played.
  (function (root) {
    'use strict';

    var TWO_PI = Math.PI * 2;
    var FLOOR_Y = 0.56; // Perspective flattening for circles on the floor

    // Strict object pool limits
    var MAX_MILLS = 8;
    var MAX_UNDERTOWS = 8;
    var MAX_VALVES = 8;
    var MAX_NAILS = 12;
    var MAX_CHIPS = 192;
    var MAX_CHAINS = 30;
    var MAX_LEVELS = 6;
    var MAX_PARTS = 720;

    // ------------------------------------------------------------------------
    // One-time offscreen sprite baking (ZERO gradients/filters during frames)
    // ------------------------------------------------------------------------
    function makeCanvas(w, h) {
      var c = document.createElement('canvas');
      c.width = w;
      c.height = h;
      return c;
    }

    function bakeRadial(size, stops) {
      var c = makeCanvas(size, size);
      var ctx = c.getContext('2d');
      var r = size * 0.5;
      var g = ctx.createRadialGradient(r, r, 0, r, r, r);
      for (var i = 0; i < stops.length; i++) g.addColorStop(stops[i][0], stops[i][1]);
      ctx.fillStyle = g;
      ctx.fillRect(0, 0, size, size);
      return c;
    }

    function bakeStreak(w, h, rgb, coreRgb) {
      var c = makeCanvas(w, h);
      var ctx = c.getContext('2d');
      var g = ctx.createLinearGradient(0, h * 0.5, w, h * 0.5);
      g.addColorStop(0.00, 'rgba(' + rgb + ',0)');
      g.addColorStop(0.55, 'rgba(' + rgb + ',0.92)');
      g.addColorStop(0.86, 'rgba(' + (coreRgb || '255,250,235') + ',1)');
      g.addColorStop(1.00, 'rgba(255,255,255,0)');
      ctx.fillStyle = g;
      ctx.beginPath();
      ctx.ellipse(w * 0.5, h * 0.5, w * 0.48, h * 0.34, 0, 0, TWO_PI);
      ctx.fill();
      return c;
    }

    function bakePillar(w, h, rgb) {
      var c = makeCanvas(w, h);
      var ctx = c.getContext('2d');
      var g = ctx.createLinearGradient(0, 0, w, 0);
      g.addColorStop(0.00, 'rgba(' + rgb + ',0)');
      g.addColorStop(0.32, 'rgba(' + rgb + ',0.35)');
      g.addColorStop(0.50, 'rgba(255,253,245,1)');
      g.addColorStop(0.68, 'rgba(' + rgb + ',0.35)');
      g.addColorStop(1.00, 'rgba(' + rgb + ',0)');
      ctx.fillStyle = g;
      ctx.fillRect(0, 0, w, h);
      // Fade top and bottom softly
      ctx.globalCompositeOperation = 'destination-in';
      var v = ctx.createLinearGradient(0, 0, 0, h);
      v.addColorStop(0.00, 'rgba(0,0,0,0)');
      v.addColorStop(0.18, 'rgba(0,0,0,1)');
      v.addColorStop(0.86, 'rgba(0,0,0,1)');
      v.addColorStop(1.00, 'rgba(0,0,0,0)');
      ctx.fillStyle = v;
      ctx.fillRect(0, 0, w, h);
      return c;
    }

    function bakeSteamJet(w, h) {
      var c = makeCanvas(w, h);
      var ctx = c.getContext('2d');
      var g = ctx.createLinearGradient(0, h * 0.5, w, h * 0.5);
      g.addColorStop(0.00, 'rgba(255,248,235,0.9)');
      g.addColorStop(0.28, 'rgba(215,210,205,0.58)');
      g.addColorStop(0.70, 'rgba(155,150,152,0.22)');
      g.addColorStop(1.00, 'rgba(120,115,120,0)');
      ctx.fillStyle = g;
      ctx.beginPath();
      ctx.moveTo(0, h * 0.42);
      ctx.quadraticCurveTo(w * 0.55, h * 0.08, w, h * 0.14);
      ctx.lineTo(w, h * 0.86);
      ctx.quadraticCurveTo(w * 0.55, h * 0.92, 0, h * 0.58);
      ctx.closePath();
      ctx.fill();
      return c;
    }

    function bakeSlashArc(size, outerRgb, coreRgb) {
      var c = makeCanvas(size, size);
      var ctx = c.getContext('2d');
      var r = size * 0.5;
      ctx.translate(r, r);
      var span = 1.65;
      var steps = 20;
      for (var i = 0; i < steps; i++) {
        var f = i / steps;
        var a0 = -span + f * span;
        var a1 = a0 + (span / steps) * 1.45;
        ctx.beginPath();
        ctx.arc(0, 0, r * 0.72, a0, a1);
        ctx.strokeStyle = 'rgba(' + outerRgb + ',' + (f * f * 0.75) + ')';
        ctx.lineWidth = 4 + f * 18;
        ctx.lineCap = 'round';
        ctx.stroke();

        ctx.beginPath();
        ctx.arc(0, 0, r * 0.78, a0, a1);
        ctx.strokeStyle = 'rgba(' + coreRgb + ',' + (f * f * f * 0.95) + ')';
        ctx.lineWidth = 1.5 + f * 4.5;
        ctx.stroke();
      }
      return c;
    }

    function bakeCrack(size, glowRgb, coreRgb) {
      var c = makeCanvas(size, size);
      var ctx = c.getContext('2d');
      ctx.lineCap = 'round';
      ctx.lineJoin = 'round';
      var branches = [
        [[0.50, 0.50], [0.42, 0.34], [0.46, 0.16], [0.38, 0.04]],
        [[0.50, 0.50], [0.64, 0.36], [0.78, 0.22], [0.92, 0.14]],
        [[0.50, 0.50], [0.66, 0.62], [0.82, 0.76], [0.94, 0.90]],
        [[0.50, 0.50], [0.36, 0.66], [0.22, 0.78], [0.08, 0.90]],
        [[0.50, 0.50], [0.28, 0.48], [0.12, 0.36]],
        [[0.42, 0.34], [0.28, 0.22]],
        [[0.64, 0.36], [0.68, 0.14]],
        [[0.36, 0.66], [0.42, 0.88]]
      ];
      // Soft outer glow
      ctx.strokeStyle = 'rgba(' + glowRgb + ',0.48)';
      ctx.lineWidth = 7;
      for (var i = 0; i < branches.length; i++) {
        var b = branches[i];
        ctx.beginPath();
        ctx.moveTo(b[0][0] * size, b[0][1] * size);
        for (var j = 1; j < b.length; j++) ctx.lineTo(b[j][0] * size, b[j][1] * size);
        ctx.stroke();
      }
      // Bright jagged core
      ctx.strokeStyle = 'rgba(' + coreRgb + ',0.98)';
      ctx.lineWidth = 2.0;
      for (var i = 0; i < branches.length; i++) {
        var b = branches[i];
        ctx.beginPath();
        ctx.moveTo(b[0][0] * size, b[0][1] * size);
        for (var j = 1; j < b.length; j++) ctx.lineTo(b[j][0] * size, b[j][1] * size);
        ctx.stroke();
      }
      return c;
    }

    function bakeChip(size) {
      var c = makeCanvas(size, size);
      var ctx = c.getContext('2d');
      var cx = size * 0.5;
      var cy = size * 0.5;
      ctx.beginPath();
      ctx.moveTo(cx - 8, cy - 5);
      ctx.lineTo(cx + 3, cy - 8);
      ctx.lineTo(cx + 9, cy + 1);
      ctx.lineTo(cx + 2, cy + 8);
      ctx.lineTo(cx - 7, cy + 5);
      ctx.closePath();
      // Dark volcanic slag stone interior
      ctx.fillStyle = '#1b1817';
      ctx.fill();
      // Glowing molten rim
      ctx.strokeStyle = 'rgba(255,140,45,0.95)';
      ctx.lineWidth = 2.2;
      ctx.stroke();
      ctx.strokeStyle = 'rgba(255,240,195,0.9)';
      ctx.lineWidth = 0.8;
      ctx.stroke();
      return c;
    }

    function bakeAssets() {
      return {
        // Soft floor light pools (NO thin UI rings, NO opaque filled red)
        glowGold: bakeRadial(112, [
          [0.0, 'rgba(255,244,210,0.48)'],
          [0.42, 'rgba(255,180,82,0.28)'],
          [0.75, 'rgba(255,120,38,0.10)'],
          [1.0, 'rgba(255,90,20,0)']
        ]),
        glowOrange: bakeRadial(112, [
          [0.0, 'rgba(255,210,145,0.44)'],
          [0.45, 'rgba(255,130,45,0.24)'],
          [1.0, 'rgba(255,80,15,0)']
        ]),
        glowWhite: bakeRadial(112, [
          [0.0, 'rgba(255,253,245,0.72)'],
          [0.36, 'rgba(255,222,165,0.34)'],
          [0.72, 'rgba(255,155,70,0.12)'],
          [1.0, 'rgba(255,110,40,0)']
        ]),
        glowRedHollow: bakeRadial(96, [
          [0.0, 'rgba(255,70,35,0)'],
          [0.52, 'rgba(255,85,42,0.22)'],
          [0.76, 'rgba(210,48,28,0.14)'],
          [1.0, 'rgba(160,30,18,0)']
        ]),
        glowSteel: bakeRadial(64, [
          [0.0, 'rgba(220,242,255,0.55)'],
          [0.45, 'rgba(120,170,205,0.22)'],
          [1.0, 'rgba(70,115,150,0)']
        ]),

        // Soft smoke & steam puffs
        steam: bakeRadial(64, [
          [0.0, 'rgba(232,226,220,0.36)'],
          [0.5, 'rgba(165,160,158,0.18)'],
          [1.0, 'rgba(100,96,96,0)']
        ]),
        haze: bakeRadial(64, [
          [0.0, 'rgba(255,168,90,0.22)'],
          [0.5, 'rgba(170,95,55,0.10)'],
          [1.0, 'rgba(80,40,25,0)']
        ]),
        ember: bakeRadial(18, [
          [0.0, 'rgba(255,245,215,1)'],
          [0.45, 'rgba(255,135,45,0.68)'],
          [1.0, 'rgba(255,60,15,0)']
        ]),

        // Streaks & sparks
        streakSteel: bakeStreak(48, 10, '165,200,225', '235,248,255'),
        streakRed: bakeStreak(48, 10, '255,85,45', '255,205,175'),
        streakOrange: bakeStreak(48, 10, '255,150,52', '255,242,205'),
        streakWhite: bakeStreak(54, 12, '255,222,155', '255,254,248'),

        // Vertical light pillars (nail & drops)
        pillarWhite: bakePillar(56, 180, '255,232,190'),
        pillarSteel: bakePillar(24, 120, '155,205,235'),
        pillarMolten: bakePillar(34, 130, '255,145,55'),

        // Steam jet for valve
        steamJet: bakeSteamJet(96, 36),

        // Swept blade slash arcs for mill (stage 0-3)
        slash0: bakeSlashArc(160, '150,185,210', '235,245,255'),
        slash1: bakeSlashArc(160, '255,85,45', '255,210,165'),
        slash2: bakeSlashArc(160, '255,145,45', '255,245,210'),
        slash3: bakeSlashArc(160, '255,218,140', '255,255,248'),

        // Floor cracks for big nail cooling: white-gold -> orange -> dark red
        crackWhite: bakeCrack(140, '255,215,120', '255,252,240'),
        crackOrange: bakeCrack(140, '255,120,35', '255,220,160'),
        crackRed: bakeCrack(140, '185,42,28', '255,95,55'),

        // Slag shell chip
        chip: bakeChip(26)
      };
    }

    var S = bakeAssets();

    // ------------------------------------------------------------------------
    // Fixed-size pools
    // ------------------------------------------------------------------------
    function makePool(n, factory) {
      var arr = new Array(n);
      for (var i = 0; i < n; i++) arr[i] = factory();
      return arr;
    }

    var mills = makePool(MAX_MILLS, function () {
      return { active: false, x: 0, y: 0, z: 1, r: 80, stage: 1, age: 0, life: 0.22, a0: 0 };
    });
    var undertows = makePool(MAX_UNDERTOWS, function () {
      return { active: false, x: 0, y: 0, z: 1, r: 110, age: 0, life: 0.45, popped: false, popAge: 0, seed: 0 };
    });
    var valves = makePool(MAX_VALVES, function () {
      return { active: false, x: 0, y: 0, z: 1, r: 110, folds: 0, age: 0, life: 0.58, burst: false, seed: 0 };
    });
    var nails = makePool(MAX_NAILS, function () {
      return { active: false, x: 0, y: 0, z: 1, big: false, age: 0, life: 1.0, crackLife: 1.0 };
    });
    var chips = makePool(MAX_CHIPS, function () {
      return { active: false, x: 0, y: 0, z: 1, groundY: 0, vx: 0, vy: 0, age: 0, life: 1.1, bounced: false, rot: 0, vr: 0, sz: 12 };
    });
    var chains = makePool(MAX_CHAINS, function () {
      return { active: false, x1: 0, y1: 0, x2: 0, y2: 0, z: 1, age: 0, life: 0.12, seed: 0 };
    });
    var levels = makePool(MAX_LEVELS, function () {
      return { active: false, x: 0, y: 0, z: 1, age: 0, life: 0.9, seed: 0 };
    });
    var parts = makePool(MAX_PARTS, function () {
      return { active: false, x: 0, y: 0, vx: 0, vy: 0, age: 0, life: 0.5, sz: 10, kind: 0, drag: 0.92, grav: 0, rot: 0 };
    });
    var partHead = 0;

    function alloc(pool) {
      var oldest = pool[0];
      var maxAge = -1;
      for (var i = 0; i < pool.length; i++) {
        var o = pool[i];
        if (!o.active) return o;
        if (o.age > maxAge) { maxAge = o.age; oldest = o; }
      }
      return oldest;
    }

    function spawnPart(x, y, vx, vy, life, sz, kind, drag, grav) {
      var p = parts[partHead];
      partHead = (partHead + 1) % MAX_PARTS;
      p.active = true;
      p.x = x;
      p.y = y;
      p.vx = vx;
      p.vy = vy;
      p.age = 0;
      p.life = life;
      p.sz = sz;
      p.kind = kind; // 0=steam, 1=ember, 2=streakSteel, 3=streakRed, 4=streakOrange, 5=streakWhite, 6=haze
      p.drag = drag; // per-60Hz retention factor, applied via Math.pow(drag, dt * 60)
      p.grav = grav;
      p.rot = Math.atan2(vy, vx);
    }

    function hash(n) {
      var v = Math.sin(n * 127.1 + 311.7) * 43758.5453123;
      return v - Math.floor(v);
    }

    // ------------------------------------------------------------------------
    // Public POWERS API
    // ------------------------------------------------------------------------
    var POWERS = {
      quality: 2, // 0 = low, 1 = medium, 2 = high

      clear: function () {
        var pools = [mills, undertows, valves, nails, chips, chains, levels, parts];
        for (var p = 0; p < pools.length; p++) {
          for (var i = 0; i < pools[p].length; i++) pools[p][i].active = false;
        }
      },

      /** 1. POWERS.mill(x, y, z, r, stage) — full 360° blade sweep in 0.22 s */
      mill: function (x, y, z, r, stage) {
        var m = alloc(mills);
        m.active = true;
        m.x = x;
        m.y = y;
        m.z = z || 1;
        m.r = (r || 90) * m.z;
        m.stage = stage == null ? 2 : Math.max(0, Math.min(3, stage | 0));
        m.age = 0;
        m.life = 0.22;
        m.a0 = Math.random() * TWO_PI;

        // Burst of tangent edge sparks
        var n = POWERS.quality === 0 ? 5 : (POWERS.quality === 1 ? 9 : 14);
        var kind = m.stage === 0 ? 2 : (m.stage === 1 ? 3 : (m.stage === 2 ? 4 : 5));
        for (var i = 0; i < n; i++) {
          var a = m.a0 + (i / n) * TWO_PI;
          var px = x + Math.cos(a) * m.r * 0.85;
          var py = y + Math.sin(a) * m.r * 0.85 * FLOOR_Y;
          var spd = 70 + Math.random() * 110;
          spawnPart(
            px, py - 10 * m.z,
            -Math.sin(a) * spd + Math.cos(a) * 35,
            Math.cos(a) * spd * FLOOR_Y - 18,
            0.22 + Math.random() * 0.20,
            (18 + Math.random() * 12) * m.z,
            kind, 0.90, 60
          );
        }
      },

      /** 2. POWERS.undertow(x, y, z, r) — 0.45 s inward suction then orange flash */
      undertow: function (x, y, z, r) {
        var u = alloc(undertows);
        u.active = true;
        u.x = x;
        u.y = y;
        u.z = z || 1;
        u.r = (r || 115) * u.z;
        u.age = 0;
        u.life = 0.45;
        u.popped = false;
        u.popAge = 0;
        u.seed = Math.random() * 500;
      },

      /** 3. POWERS.valve(x, y, z, r, folds) — 8 steam jets + white-gold spark burst */
      valve: function (x, y, z, r, folds) {
        var v = alloc(valves);
        v.active = true;
        v.x = x;
        v.y = y;
        v.z = z || 1;
        v.r = (r || 115) * v.z;
        v.folds = Math.max(0, Math.min(5, folds || 0));
        v.age = 0;
        v.life = 0.58;
        v.burst = false;
        v.seed = Math.random() * 500;

        // Immediate white-gold steam jets in 8 directions
        var jetBoost = 1 + v.folds * 0.10;
        for (var i = 0; i < 8; i++) {
          var a = (i / 8) * TWO_PI + 0.12;
          var spd = (175 + v.folds * 22) * v.z;
          spawnPart(
            x + Math.cos(a) * 14 * v.z,
            y - 16 * v.z + Math.sin(a) * 8 * v.z,
            Math.cos(a) * spd,
            Math.sin(a) * spd * FLOOR_Y,
            0.30 + v.folds * 0.03,
            (32 + v.folds * 4) * v.z * jetBoost,
            0, 0.88, -12
          );
        }
      },

      /** 4. POWERS.nail(x, y, z, big) — heavy vertical white strike + optional deep crack */
      nail: function (x, y, z, big) {
        var n = alloc(nails);
        n.active = true;
        n.x = x;
        n.y = y;
        n.z = z || 1;
        n.big = !!big;
        n.age = 0;
        n.life = big ? 1.05 : 0.42;
        n.crackLife = 1.0;

        var count = POWERS.quality === 0 ? 6 : (big ? 18 : 10);
        for (var i = 0; i < count; i++) {
          var a = Math.random() * TWO_PI;
          var spd = (big ? 130 : 85) + Math.random() * (big ? 170 : 105);
          spawnPart(
            x, y - 8 * n.z,
            Math.cos(a) * spd * n.z,
            Math.sin(a) * spd * FLOOR_Y * n.z - (55 + Math.random() * 90) * n.z,
            0.28 + Math.random() * 0.32,
            (16 + Math.random() * 14) * n.z,
            i % 3 === 0 ? 5 : 4, 0.91, 280
          );
        }
      },

      /** 5. POWERS.shell(x, y, z) — 10-14 dark glowing stone chips fly, bounce once, fade */
      shell: function (x, y, z) {
        var sc = z || 1;
        var count = 10 + Math.floor(Math.random() * 5); // 10-14 chips
        for (var i = 0; i < count; i++) {
          var c = alloc(chips);
          var a = Math.random() * TWO_PI;
          var spd = 75 + Math.random() * 125;
          c.active = true;
          c.x = x + (Math.random() - 0.5) * 14 * sc;
          c.y = y - (18 + Math.random() * 20) * sc;
          c.z = sc;
          c.groundY = y + (Math.random() - 0.5) * 14 * sc;
          c.vx = Math.cos(a) * spd * sc;
          c.vy = -(135 + Math.random() * 145) * sc;
          c.age = 0;
          c.life = 0.85 + Math.random() * 0.35;
          c.bounced = false;
          c.rot = Math.random() * TWO_PI;
          c.vr = (Math.random() - 0.5) * 14;
          c.sz = (11 + Math.random() * 7) * sc;
        }
        // Small puff of hot ember + dust at shell break
        for (var i = 0; i < 6; i++) {
          var a = Math.random() * TWO_PI;
          spawnPart(
            x, y - 20 * sc,
            Math.cos(a) * 55 * sc, Math.sin(a) * 30 * sc - 25 * sc,
            0.35 + Math.random() * 0.25, 22 * sc, i % 2 === 0 ? 1 : 0, 0.90, -10
          );
        }
      },

      /** 6. POWERS.chain(x1, y1, x2, y2, z) — fire arc jumping enemy to enemy in 0.12 s */
      chain: function (x1, y1, x2, y2, z) {
        var c = alloc(chains);
        c.active = true;
        c.x1 = x1;
        c.y1 = y1;
        c.x2 = x2;
        c.y2 = y2;
        c.z = z || 1;
        c.age = 0;
        c.life = 0.12;
        c.seed = Math.random() * 1000;

        // Spawn 2 quick trailing sparks at target
        for (var i = 0; i < 2; i++) {
          spawnPart(
            x2, y2,
            (Math.random() - 0.5) * 80 * c.z,
            -25 * c.z + (Math.random() - 0.5) * 50 * c.z,
            0.18 + Math.random() * 0.14, 16 * c.z, i === 0 ? 5 : 4, 0.88, 120
          );
        }
      },

      /** 7. POWERS.kiln(x, y, z, k, t) — drawn directly each frame behind running hero */
      kiln: function (g, x, y, z, k, t) {
        if (k <= 0.01) return;
        var kk = k > 1 ? 1 : k;
        var sc = z || 1;
        var q = POWERS.quality;

        g.save();
        g.globalCompositeOperation = 'lighter';

        // Soft warm floor glow behind feet (no rings)
        var gr = 34 * sc * (0.65 + kk * 0.45);
        g.globalAlpha = kk * 0.34;
        g.drawImage(S.glowOrange, x - gr, y - gr * FLOOR_Y, gr * 2, gr * FLOOR_Y * 2);

        // Drifting heat haze & embers driven by time t
        var hazeN = q === 0 ? 2 : (q === 1 ? 3 : 5);
        for (var i = 0; i < hazeN; i++) {
          var ph = (t * (1.2 + i * 0.17) + i * 0.37) % 1;
          var hx = x + Math.sin(t * 4.5 + i * 2.1) * 14 * sc;
          var hy = y - 6 * sc - ph * 52 * sc;
          var hs = (24 + ph * 20) * sc;
          g.globalAlpha = (1 - ph) * kk * 0.42;
          g.drawImage(S.haze, hx - hs * 0.5, hy - hs * 0.5, hs, hs);
        }

        var emberN = q === 0 ? 2 : (q === 1 ? 4 : 6);
        for (var i = 0; i < emberN; i++) {
          var ph = (t * (1.6 + hash(i) * 0.8) + hash(i + 4)) % 1;
          var ex = x + Math.sin(t * 7.2 + i * 3.1) * (10 + ph * 12) * sc;
          var ey = y - 10 * sc - ph * 64 * sc;
          var es = (8 + (1 - ph) * 5) * sc;
          g.globalAlpha = (1 - ph) * kk * 0.90;
          g.drawImage(S.ember, ex - es * 0.5, ey - es * 0.5, es, es);
        }

        g.restore();
      },

      /** 8. POWERS.level(x, y, z) — struck-anvil rising sparks + warm golden floor light, 0.9 s */
      level: function (x, y, z) {
        var lv = alloc(levels);
        lv.active = true;
        lv.x = x;
        lv.y = y;
        lv.z = z || 1;
        lv.age = 0;
        lv.life = 0.9;
        lv.seed = Math.random() * 500;

        var n = POWERS.quality === 0 ? 12 : (POWERS.quality === 1 ? 22 : 34);
        for (var i = 0; i < n; i++) {
          var a = Math.random() * TWO_PI;
          var rOff = Math.random() * 24 * lv.z;
          var vx = Math.cos(a) * (25 + Math.random() * 75) * lv.z;
          var vy = -(120 + Math.random() * 190) * lv.z;
          spawnPart(
            x + Math.cos(a) * rOff,
            y - 6 * lv.z + Math.sin(a) * rOff * FLOOR_Y,
            vx, vy,
            0.45 + Math.random() * 0.45,
            (18 + Math.random() * 14) * lv.z,
            i % 3 === 0 ? 5 : 4, 0.94, 140
          );
        }
      },

      /** 9. POWERS.drop(g, x, y, z, kind, t) — drawn every frame above loot */
      drop: function (g, x, y, z, kind, t) {
        if (kind !== 'marked' && kind !== 'living') return;
        var sc = z || 1;

        g.save();
        g.globalCompositeOperation = 'lighter';

        if (kind === 'marked') {
          // Thin cold steel vertical light
          var breathe = 0.86 + 0.14 * Math.sin(t * 2.8);
          var pw = 18 * sc * breathe;
          var ph = 96 * sc;
          g.globalAlpha = 0.72 * breathe;
          g.drawImage(S.pillarSteel, x - pw * 0.5, y - ph + 8 * sc, pw, ph);
          var gr = 20 * sc;
          g.globalAlpha = 0.45 * breathe;
          g.drawImage(S.glowSteel, x - gr, y - gr * FLOOR_Y, gr * 2, gr * FLOOR_Y * 2);
        } else {
          // 'living': breathing molten light with slow rising sparks
          var pulse = 0.82 + 0.18 * Math.sin(t * 3.6);
          var pw = 28 * sc * pulse;
          var ph = 112 * sc * (0.94 + 0.08 * pulse);
          g.globalAlpha = 0.82 * pulse;
          g.drawImage(S.pillarMolten, x - pw * 0.5, y - ph + 10 * sc, pw, ph);
          var gr = 30 * sc * pulse;
          g.globalAlpha = 0.52 * pulse;
          g.drawImage(S.glowOrange, x - gr, y - gr * FLOOR_Y, gr * 2, gr * FLOOR_Y * 2);

          var sn = POWERS.quality === 0 ? 1 : 3;
          for (var i = 0; i < sn; i++) {
            var sp = (t * (0.7 + i * 0.21) + i * 0.33) % 1;
            var sx = x + Math.sin(t * 3.2 + i * 2.4) * (6 + sp * 6) * sc;
            var sy = y - 6 * sc - sp * 78 * sc;
            var ss = (9 + (1 - sp) * 4) * sc;
            g.globalAlpha = (1 - sp) * 0.88;
            g.drawImage(S.ember, sx - ss * 0.5, sy - ss * 0.5, ss, ss);
          }
        }

        g.restore();
      },

      /** Advances and draws all active pooled effects using frame-rate-independent dt */
      step: function (g, dt) {
        var stepDt = dt > 0.05 ? 0.05 : (dt < 0 ? 0 : dt);
        var q = POWERS.quality;

        g.save();

        // 1. Stone chips (drawn with normal alpha so dark rock reads cleanly)
        for (var i = 0; i < MAX_CHIPS; i++) {
          var c = chips[i];
          if (!c.active) continue;
          c.age += stepDt;
          if (c.age >= c.life) { c.active = false; continue; }

          c.vy += 620 * c.z * stepDt;
          var cDrag = Math.pow(0.96, stepDt * 60);
          c.vx *= cDrag;
          c.x += c.vx * stepDt;
          c.y += c.vy * stepDt;
          c.rot += c.vr * stepDt;

          // Single floor bounce
          if (c.y >= c.groundY) {
            c.y = c.groundY;
            if (!c.bounced) {
              c.bounced = true;
              c.vy = -Math.abs(c.vy) * 0.38;
              c.vx *= 0.62;
              c.vr *= 0.55;
            } else {
              c.vy = 0;
              c.vx *= Math.pow(0.80, stepDt * 60);
            }
          }

          var alpha = Math.min(1, (1 - c.age / c.life) * 2.2);
          g.save();
          g.globalAlpha = alpha;
          g.translate(c.x, c.y);
          g.rotate(c.rot);
          g.drawImage(S.chip, -c.sz * 0.5, -c.sz * 0.5, c.sz, c.sz);
          g.restore();
        }

        // Switch to additive blending for all heat/light effects
        g.globalCompositeOperation = 'lighter';

        // 2. Mill (0.22 s full turn blade sweep, flattened 56%)
        for (var i = 0; i < MAX_MILLS; i++) {
          var m = mills[i];
          if (!m.active) continue;
          m.age += stepDt;
          if (m.age >= m.life) { m.active = false; continue; }

          var p = m.age / m.life;
          var ang = m.a0 + p * TWO_PI;
          var fade = 1 - p * p;
          var slash = m.stage === 0 ? S.slash0 : (m.stage === 1 ? S.slash1 : (m.stage === 2 ? S.slash2 : S.slash3));

          g.save();
          g.translate(m.x, m.y - 14 * m.z);
          g.scale(1, FLOOR_Y);
          g.rotate(ang);
          g.globalAlpha = 0.95 * fade;
          var sz = m.r * 2.35;
          g.drawImage(slash, -sz * 0.5, -sz * 0.5, sz, sz);
          g.restore();

          // Leading edge spark head
          var lx = m.x + Math.cos(ang) * m.r * 0.85;
          var ly = m.y - 14 * m.z + Math.sin(ang) * m.r * 0.85 * FLOOR_Y;
          var lr = 24 * m.z * fade;
          g.globalAlpha = 0.85 * fade;
          g.drawImage(m.stage === 0 ? S.glowSteel : S.glowWhite, lx - lr, ly - lr, lr * 2, lr * 2);
        }

        // 3. Undertow (0.45 s inward suction -> short orange flash)
        for (var i = 0; i < MAX_UNDERTOWS; i++) {
          var u = undertows[i];
          if (!u.active) continue;
          u.age += stepDt;

          if (u.age < u.life) {
            var p = u.age / u.life;
            var n = q === 0 ? 6 : (q === 1 ? 10 : 14);
            for (var j = 0; j < n; j++) {
              var sd = u.seed + j * 13.7;
              var ph = (p * 1.65 + hash(sd)) % 1;
              var inv = 1 - ph;
              var a = hash(sd + 2.1) * TWO_PI + ph * 0.55;
              var dist = u.r * (0.14 + inv * 0.92);
              var px = u.x + Math.cos(a) * dist;
              var py = u.y + Math.sin(a) * dist * FLOOR_Y;
              var sw = (16 + inv * 18) * u.z;
              var sh = (j % 3 === 0 ? 9 : 6) * u.z;

              g.save();
              g.translate(px, py - 8 * u.z);
              g.rotate(Math.atan2(-Math.sin(a) * FLOOR_Y, -Math.cos(a)));
              g.globalAlpha = Math.sin(ph * Math.PI) * 0.85;
              g.drawImage(j % 3 === 0 ? S.steam : S.streakOrange, -sw * 0.5, -sh * 0.5, sw, sh);
              g.restore();
            }
            // Gathering warm light core (no ring)
            var cr = (18 + p * 34) * u.z;
            g.globalAlpha = 0.25 + p * 0.45;
            g.drawImage(S.glowOrange, u.x - cr, u.y - cr * FLOOR_Y, cr * 2, cr * FLOOR_Y * 2);
          } else {
            if (!u.popped) {
              u.popped = true;
              for (var k = 0; k < 10; k++) {
                var a = Math.random() * TWO_PI;
                spawnPart(u.x, u.y - 10 * u.z, Math.cos(a) * 110 * u.z, Math.sin(a) * 60 * u.z, 0.22 + Math.random() * 0.14, 18 * u.z, 4, 0.88, 60);
              }
            }
            u.popAge += stepDt;
            if (u.popAge >= 0.18) { u.active = false; continue; }
            var fp = 1 - u.popAge / 0.18;
            var fr = (40 + (1 - fp) * 70) * u.z;
            g.globalAlpha = fp * 0.92;
            g.drawImage(S.glowOrange, u.x - fr, u.y - fr * FLOOR_Y, fr * 2, fr * FLOOR_Y * 2);
          }
        }

        // 4. Valve (8 steam jets -> white-gold shockwave built from soft streaks/sparks)
        for (var i = 0; i < MAX_VALVES; i++) {
          var v = valves[i];
          if (!v.active) continue;
          v.age += stepDt;
          if (v.age >= v.life) { v.active = false; continue; }

          var p = v.age / v.life;
          // Phase 1: hard steam jets in 8 directions
          if (p < 0.55) {
            var jp = p / 0.55;
            var len = v.r * (0.45 + jp * (0.85 + v.folds * 0.10));
            for (var j = 0; j < 8; j++) {
              var a = (j / 8) * TWO_PI + 0.12;
              g.save();
              g.translate(v.x, v.y - 16 * v.z);
              g.scale(1, FLOOR_Y + 0.14);
              g.rotate(a);
              g.globalAlpha = (1 - jp) * (0.72 + v.folds * 0.05);
              g.drawImage(S.steamJet, 6 * v.z, -14 * v.z, len, 28 * v.z);
              g.restore();
            }
          }

          // Phase 2: white-gold shockwave breaking into sparks (NO thin UI ring)
          if (v.age > 0.10 && !v.burst) {
            v.burst = true;
            var sn = q === 0 ? 10 : (16 + v.folds * 4);
            for (var k = 0; k < sn; k++) {
              var a = (k / sn) * TWO_PI + (Math.random() - 0.5) * 0.18;
              var spd = (150 + Math.random() * 140 + v.folds * 18) * v.z;
              spawnPart(
                v.x + Math.cos(a) * 18 * v.z,
                v.y - 10 * v.z + Math.sin(a) * 10 * v.z,
                Math.cos(a) * spd,
                Math.sin(a) * spd * FLOOR_Y,
                0.26 + Math.random() * 0.24,
                (20 + Math.random() * 14) * v.z,
                k % 3 === 0 ? 5 : 4, 0.89, 80
              );
            }
          }

          if (p > 0.14) {
            var wp = (p - 0.14) / 0.86;
            var rad = v.r * (0.28 + wp * 1.15);
            var wf = 1 - wp;
            // Expanding bright soft core
            g.globalAlpha = wf * 0.62;
            g.drawImage(S.glowWhite, v.x - rad * 0.6, v.y - rad * 0.6 * FLOOR_Y, rad * 1.2, rad * 1.2 * FLOOR_Y);
            // Soft tangent arc-streaks forming an organic shockwave
            var segs = q === 0 ? 6 : 12;
            for (var k = 0; k < segs; k++) {
              var a = (k / segs) * TWO_PI + v.seed;
              var sx = v.x + Math.cos(a) * rad;
              var sy = v.y + Math.sin(a) * rad * FLOOR_Y;
              g.save();
              g.translate(sx, sy - 8 * v.z);
              g.rotate(a + Math.PI * 0.5);
              g.globalAlpha = wf * 0.78;
              g.drawImage(k % 2 === 0 ? S.streakWhite : S.streakOrange, -20 * v.z, -6 * v.z, 40 * v.z, 12 * v.z);
              g.restore();
            }
          }
        }

        // 5. Nail (heavy white vertical strike + deep floor crack cooling over 1 s)
        for (var i = 0; i < MAX_NAILS; i++) {
          var n = nails[i];
          if (!n.active) continue;
          n.age += stepDt;
          if (n.age >= n.life) { n.active = false; continue; }

          // Vertical pillar flash (0 -> 0.24 s)
          if (n.age < 0.26) {
            var fp = 1 - n.age / 0.26;
            var pw = (n.big ? 62 : 40) * n.z * (0.7 + fp * 0.5);
            var ph = 250 * n.z;
            g.globalAlpha = fp * 0.96;
            g.drawImage(S.pillarWhite, n.x - pw * 0.5, n.y - ph + 14 * n.z, pw, ph);

            var ir = (n.big ? 66 : 42) * n.z * (0.8 + (1 - fp) * 0.5);
            g.globalAlpha = fp * 0.90;
            g.drawImage(S.glowWhite, n.x - ir, n.y - ir * FLOOR_Y, ir * 2, ir * FLOOR_Y * 2);
          }

          // Deep jagged floor crack for big = true (white-gold -> orange -> dark red over 1 s)
          if (n.big) {
            var cp = n.age / n.crackLife;
            if (cp < 1) {
              var sz = 112 * n.z;
              var img = cp < 0.28 ? S.crackWhite : (cp < 0.65 ? S.crackOrange : S.crackRed);
              g.save();
              g.translate(n.x, n.y);
              g.scale(1, FLOOR_Y);
              g.globalAlpha = (1 - cp * cp) * 0.95;
              g.drawImage(img, -sz * 0.5, -sz * 0.5, sz, sz);
              g.restore();
            }
          }
        }

        // 6. Chain (fire jumps enemy to enemy in 0.12 s, up to 30 concurrent)
        for (var i = 0; i < MAX_CHAINS; i++) {
          var ch = chains[i];
          if (!ch.active) continue;
          ch.age += stepDt;
          if (ch.age >= ch.life) { ch.active = false; continue; }

          var p = ch.age / ch.life;
          var fade = 1 - p;
          var dx = ch.x2 - ch.x1;
          var dy = ch.y2 - ch.y1;
          var dist = Math.hypot(dx, dy) || 1;
          var nx = -dy / dist;
          var ny = dx / dist;
          var segs = 4;

          for (var j = 0; j < segs; j++) {
            var f0 = j / segs;
            var f1 = (j + 1) / segs;
            var j0 = j === 0 ? 0 : (hash(ch.seed + j * 7.3) - 0.5) * 20 * ch.z;
            var j1 = j === segs - 1 ? 0 : (hash(ch.seed + (j + 1) * 7.3) - 0.5) * 20 * ch.z;
            var ax = ch.x1 + dx * f0 + nx * j0;
            var ay = ch.y1 + dy * f0 + ny * j0;
            var bx = ch.x1 + dx * f1 + nx * j1;
            var by = ch.y1 + dy * f1 + ny * j1;
            var sLen = Math.hypot(bx - ax, by - ay) * 1.25;
            var sAng = Math.atan2(by - ay, bx - ax);

            g.save();
            g.translate((ax + bx) * 0.5, (ay + by) * 0.5);
            g.rotate(sAng);
            g.globalAlpha = fade * 0.95;
            g.drawImage(j % 2 === 0 ? S.streakWhite : S.streakOrange, -sLen * 0.5, -6 * ch.z, sLen, 12 * ch.z);
            g.restore();
          }
        }

        // 7. Level (0.9 s warm golden light on the floor)
        for (var i = 0; i < MAX_LEVELS; i++) {
          var lv = levels[i];
          if (!lv.active) continue;
          lv.age += stepDt;
          if (lv.age >= lv.life) { lv.active = false; continue; }

          var p = lv.age / lv.life;
          var fade = 1 - p * p;
          var lr = (58 + p * 44) * lv.z;
          g.globalAlpha = fade * 0.85;
          g.drawImage(S.glowGold, lv.x - lr, lv.y - lr * FLOOR_Y, lr * 2, lr * FLOOR_Y * 2);

          if (p < 0.45) {
            var pf = 1 - p / 0.45;
            var pw = 34 * lv.z;
            var ph = 150 * lv.z;
            g.globalAlpha = pf * 0.58;
            g.drawImage(S.pillarWhite, lv.x - pw * 0.5, lv.y - ph + 10 * lv.z, pw, ph);
          }
        }

        // 8. Unified particles (steam, embers, streaks, haze) with dt-safe Math.pow drag
        for (var i = 0; i < MAX_PARTS; i++) {
          var pt = parts[i];
          if (!pt.active) continue;
          pt.age += stepDt;
          if (pt.age >= pt.life) { pt.active = false; continue; }

          var drag = Math.pow(pt.drag, stepDt * 60);
          pt.vx *= drag;
          pt.vy = pt.vy * drag + pt.grav * stepDt;
          pt.x += pt.vx * stepDt;
          pt.y += pt.vy * stepDt;

          var k = 1 - pt.age / pt.life;
          g.globalAlpha = k * (pt.kind === 0 || pt.kind === 6 ? 0.55 : 0.92);

          if (pt.kind === 0) {
            var s = pt.sz;
            g.drawImage(S.steam, pt.x - s * 0.5, pt.y - s * 0.5, s, s);
          } else if (pt.kind === 1) {
            var s = pt.sz;
            g.drawImage(S.ember, pt.x - s * 0.5, pt.y - s * 0.5, s, s);
          } else if (pt.kind === 6) {
            var s = pt.sz;
            g.drawImage(S.haze, pt.x - s * 0.5, pt.y - s * 0.5, s, s);
          } else {
            var img = pt.kind === 2 ? S.streakSteel : (pt.kind === 3 ? S.streakRed : (pt.kind === 4 ? S.streakOrange : S.streakWhite));
            var sw = pt.sz * 1.45;
            var sh = pt.sz * 0.32;
            g.save();
            g.translate(pt.x, pt.y);
            g.rotate(Math.atan2(pt.vy, pt.vx));
            g.drawImage(img, -sw * 0.5, -sh * 0.5, sw, sh);
            g.restore();
          }
        }

        g.restore();
      }
    };

    root.POWERS = POWERS;
  })(window);
  
