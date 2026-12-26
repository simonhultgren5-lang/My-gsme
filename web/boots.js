/* Effects for the three kinds of boots, painted by Grok (docs/from_grok/boots). Two things changed here: shorter cracks, and the flash follows the real weapon. */
var BOOTS_FX = (function () {
  "use strict";

  var MAX_PARTICLES = 200;
  var sprites = null;
  var effects = [];
  var particles = [];
  var activeParticleCount = 0;
  var seedCounter = 101;

  for (var pi = 0; pi < MAX_PARTICLES; pi++) {
    particles.push({
      active: false,
      kind: 0, // 0=waterDrop, 1=mudDrop, 2=mist, 3=ember, 4=spark, 5=grit, 6=heatMote
      x: 0, y: 0, z: 0,
      vx: 0, vy: 0, vz: 0,
      grav: 0, drag: 1,
      age: 0, life: 1,
      size: 1, rot: 0, vrot: 0,
      variant: 0, tint: 0, alpha: 1
    });
  }

  function clamp01(v) {
    return v < 0 ? 0 : (v > 1 ? 1 : v);
  }
  function easeOutCubic(t) {
    var inv = 1 - clamp01(t);
    return 1 - inv * inv * inv;
  }
  function easeOutQuad(t) {
    var u = clamp01(t);
    return 1 - (1 - u) * (1 - u);
  }
  function nextSeed() {
    seedCounter = (seedCounter + 1) | 0;
    return seedCounter;
  }
  function hash01(n) {
    var x = Math.sin(n * 127.1 + 311.7) * 43758.5453123;
    return x - Math.floor(x);
  }

  function measureScale(toScreen, x, y) {
    var p0 = toScreen(x, y);
    var px = toScreen(x + 1, y);
    var py = toScreen(x, y + 1);
    var d1 = Math.hypot(px[0] - p0[0], px[1] - p0[1]);
    var d2 = Math.hypot(py[0] - p0[0], py[1] - p0[1]);
    return (d1 + d2) * 0.5 || 120;
  }

  function pathEllipseWorld(g, toScreen, cx, cy, rx, ry, segs) {
    g.beginPath();
    for (var i = 0; i <= segs; i++) {
      var a = (i / segs) * Math.PI * 2;
      var pt = toScreen(cx + Math.cos(a) * rx, cy + Math.sin(a) * ry);
      if (i === 0) g.moveTo(pt[0], pt[1]);
      else g.lineTo(pt[0], pt[1]);
    }
    g.closePath();
  }

  // ==========================================================================
  // PRE-RENDERED OFFSCREEN PAINTED SPRITES (built once on first use)
  // ==========================================================================

  function makeGlowSprite(stops) {
    var c = document.createElement("canvas");
    c.width = 96;
    c.height = 96;
    var g = c.getContext("2d");
    var grad = g.createRadialGradient(48, 48, 2, 48, 48, 46);
    for (var i = 0; i < stops.length; i++) {
      grad.addColorStop(stops[i][0], stops[i][1]);
    }
    g.fillStyle = grad;
    g.fillRect(0, 0, 96, 96);
    return c;
  }

  function makeMistPuffSprites() {
    var out = [];
    for (var v = 0; v < 3; v++) {
      var c = document.createElement("canvas");
      c.width = 96;
      c.height = 96;
      var g = c.getContext("2d");
      // Layered delicate wispy puffs (never a harsh white blob)
      var lobes = [
        [44 + v * 3, 54, 24, 15, 0.34],
        [54 - v * 2, 40, 20, 13, 0.30],
        [40 + v * 2, 32, 17, 11, 0.24],
        [50, 46, 28, 18, 0.22]
      ];
      for (var i = 0; i < lobes.length; i++) {
        var lb = lobes[i];
        g.save();
        g.translate(lb[0], lb[1]);
        g.scale(1, lb[3] / lb[2]);
        var rg = g.createRadialGradient(0, 0, 2, 0, 0, lb[2]);
        rg.addColorStop(0, "rgba(196, 218, 236, " + lb[4].toFixed(2) + ")");
        rg.addColorStop(0.55, "rgba(146, 176, 204, " + (lb[4] * 0.45).toFixed(2) + ")");
        rg.addColorStop(1, "rgba(110, 142, 174, 0)");
        g.fillStyle = rg;
        g.beginPath();
        g.arc(0, 0, lb[2], 0, Math.PI * 2);
        g.fill();
        g.restore();
      }
      out.push(c);
    }
    return out;
  }

  function makeDropSprites(isMud) {
    var out = [];
    for (var v = 0; v < 2; v++) {
      var c = document.createElement("canvas");
      c.width = 32;
      c.height = 32;
      var g = c.getContext("2d");
      g.save();
      g.translate(16, 16);
      // Painted teardrop pointing +X (rotated along velocity at draw time)
      g.beginPath();
      g.moveTo(11, 0);
      g.bezierCurveTo(6, -5 - v, -4, -6, -10, 0);
      g.bezierCurveTo(-4, 6, 6, 5 + v, 11, 0);
      g.closePath();

      var grad = g.createLinearGradient(-8, -5, 10, 5);
      if (isMud) {
        grad.addColorStop(0, "#7c6548");
        grad.addColorStop(0.45, "#4f3e2b");
        grad.addColorStop(1, "#2a2016");
      } else {
        grad.addColorStop(0, "#d4ecff");
        grad.addColorStop(0.45, "#7ea7c9");
        grad.addColorStop(1, "#3d5e7a");
      }
      g.fillStyle = grad;
      g.fill();

      // Moonlit upper-left specular glint
      g.beginPath();
      g.ellipse(1, -2.1, 4.2, 1.4, -0.15, 0, Math.PI * 2);
      g.fillStyle = isMud ? "rgba(198, 178, 146, 0.42)" : "rgba(235, 248, 255, 0.78)";
      g.fill();
      g.restore();
      out.push(c);
    }
    return out;
  }

  function makeBootPrintSprite() {
    var c = document.createElement("canvas");
    c.width = 64;
    c.height = 40;
    var g = c.getContext("2d");

    // Soft warm ember rim under the charred sole
    var rg = g.createRadialGradient(32, 20, 6, 32, 20, 28);
    rg.addColorStop(0, "rgba(255, 170, 62, 0.78)");
    rg.addColorStop(0.55, "rgba(242, 128, 34, 0.36)");
    rg.addColorStop(1, "rgba(180, 72, 12, 0)");
    g.fillStyle = rg;
    g.fillRect(0, 0, 64, 40);

    // Heel block (left side, pointing +X)
    g.beginPath();
    g.roundRect(10, 12, 15, 16, 5);
    g.fillStyle = "#18110c";
    g.fill();
    g.lineWidth = 1.6;
    g.strokeStyle = "rgba(255, 198, 92, 0.85)";
    g.stroke();

    // Forefoot sole (right side, wider)
    g.beginPath();
    g.moveTo(29, 11);
    g.bezierCurveTo(40, 8, 53, 11, 54, 20);
    g.bezierCurveTo(53, 29, 40, 32, 29, 29);
    g.bezierCurveTo(27, 25, 27, 15, 29, 11);
    g.closePath();
    g.fillStyle = "#18110c";
    g.fill();
    g.lineWidth = 1.7;
    g.strokeStyle = "rgba(255, 208, 106, 0.9)";
    g.stroke();

    // Inner glowing tread grooves
    g.strokeStyle = "rgba(255, 168, 58, 0.55)";
    g.lineWidth = 1.1;
    g.beginPath();
    g.moveTo(35, 13); g.lineTo(35, 27);
    g.moveTo(42, 12.5); g.lineTo(42, 27.5);
    g.stroke();

    return c;
  }

  function makeFlameSprites() {
    var out = [];
    for (var v = 0; v < 3; v++) {
      var c = document.createElement("canvas");
      c.width = 64;
      c.height = 96;
      var g = c.getContext("2d");

      var lean = (v - 1) * 7;

      // Outer warm amber-orange ragged tongue (NO crimson/danger red)
      g.beginPath();
      g.moveTo(32, 88);
      g.bezierCurveTo(10, 82, 10, 52, 22 + lean * 0.4, 34);
      g.bezierCurveTo(26 + lean * 0.7, 24, 30 + lean, 14, 32 + lean, 6);
      g.bezierCurveTo(38 + lean * 0.8, 18, 44 + lean * 0.4, 28, 46, 44);
      g.bezierCurveTo(54, 60, 52, 82, 32, 88);
      g.closePath();
      var gOuter = g.createLinearGradient(32, 88, 32 + lean, 6);
      gOuter.addColorStop(0, "rgba(255, 146, 42, 0.88)");
      gOuter.addColorStop(0.5, "rgba(255, 168, 56, 0.76)");
      gOuter.addColorStop(0.85, "rgba(240, 126, 30, 0.36)");
      gOuter.addColorStop(1, "rgba(210, 102, 22, 0)");
      g.fillStyle = gOuter;
      g.fill();

      // Secondary ragged side lick
      g.beginPath();
      g.moveTo(28, 82);
      g.bezierCurveTo(14, 70, 16, 48, 18 - lean * 0.3, 36);
      g.bezierCurveTo(24, 44, 30, 58, 32, 82);
      g.closePath();
      g.fillStyle = "rgba(255, 188, 74, 0.45)";
      g.fill();

      // Bright gold mid flame
      g.beginPath();
      g.moveTo(32, 86);
      g.bezierCurveTo(18, 78, 19, 56, 27 + lean * 0.45, 38);
      g.bezierCurveTo(30 + lean * 0.7, 30, 32 + lean * 0.8, 22, 34 + lean * 0.7, 20);
      g.bezierCurveTo(40 + lean * 0.3, 34, 45, 56, 44, 72);
      g.bezierCurveTo(42, 82, 37, 86, 32, 86);
      g.closePath();
      var gMid = g.createLinearGradient(32, 86, 32 + lean * 0.6, 20);
      gMid.addColorStop(0, "rgba(255, 220, 110, 0.94)");
      gMid.addColorStop(0.6, "rgba(255, 202, 82, 0.78)");
      gMid.addColorStop(1, "rgba(255, 164, 52, 0)");
      g.fillStyle = gMid;
      g.fill();

      // Molten yellow-white inner core
      g.beginPath();
      g.moveTo(32, 84);
      g.bezierCurveTo(24, 78, 25, 62, 31 + lean * 0.25, 48);
      g.bezierCurveTo(36 + lean * 0.2, 60, 39, 76, 32, 84);
      g.closePath();
      var gCore = g.createLinearGradient(32, 84, 32, 48);
      gCore.addColorStop(0, "rgba(255, 248, 214, 0.96)");
      gCore.addColorStop(0.7, "rgba(255, 232, 148, 0.68)");
      gCore.addColorStop(1, "rgba(255, 214, 108, 0)");
      g.fillStyle = gCore;
      g.fill();

      out.push(c);
    }
    return out;
  }

  function makeSparkNeedleSprite() {
    var c = document.createElement("canvas");
    c.width = 64;
    c.height = 16;
    var g = c.getContext("2d");
    var grad = g.createLinearGradient(2, 8, 62, 8);
    grad.addColorStop(0, "rgba(255, 160, 48, 0)");
    grad.addColorStop(0.45, "rgba(255, 198, 88, 0.72)");
    grad.addColorStop(0.85, "rgba(255, 244, 204, 0.98)");
    grad.addColorStop(1, "rgba(255, 255, 245, 0)");
    g.fillStyle = grad;
    g.beginPath();
    g.moveTo(2, 8);
    g.quadraticCurveTo(42, 3.5, 62, 8);
    g.quadraticCurveTo(42, 12.5, 2, 8);
    g.closePath();
    g.fill();
    return c;
  }

  function ensureSprites() {
    if (sprites) return sprites;
    sprites = {
      glowGold: makeGlowSprite([
        [0, "rgba(255, 244, 196, 0.92)"],
        [0.32, "rgba(255, 208, 96, 0.56)"],
        [0.68, "rgba(255, 148, 44, 0.22)"],
        [1, "rgba(210, 96, 18, 0)"]
      ]),
      glowOrange: makeGlowSprite([
        [0, "rgba(255, 224, 134, 0.85)"],
        [0.36, "rgba(255, 154, 48, 0.48)"],
        [0.72, "rgba(212, 92, 20, 0.16)"],
        [1, "rgba(160, 56, 10, 0)"]
      ]),
      glowRed: makeGlowSprite([
        [0, "rgba(255, 228, 192, 0.92)"],
        [0.3, "rgba(255, 114, 58, 0.62)"],
        [0.68, "rgba(204, 48, 22, 0.24)"],
        [1, "rgba(140, 22, 10, 0)"]
      ]),
      glowWhite: makeGlowSprite([
        [0, "rgba(255, 255, 255, 0.98)"],
        [0.32, "rgba(255, 248, 220, 0.72)"],
        [0.64, "rgba(156, 214, 255, 0.30)"],
        [1, "rgba(110, 176, 240, 0)"]
      ]),
      mist: makeMistPuffSprites(),
      waterDrops: makeDropSprites(false),
      mudDrops: makeDropSprites(true),
      bootPrint: makeBootPrintSprite(),
      flames: makeFlameSprites(),
      spark: makeSparkNeedleSprite()
    };
    return sprites;
  }

  function drawGlow(g, spr, sx, sy, radiusPx, alpha) {
    if (alpha <= 0.004 || radiusPx <= 0.5) return;
    g.globalAlpha = clamp01(alpha);
    g.drawImage(spr, sx - radiusPx, sy - radiusPx, radiusPx * 2, radiusPx * 2);
  }

  // ==========================================================================
  // PARTICLE POOL (hard cap <= 200)
  // ==========================================================================

  function spawnParticle(kind, x, y, z, vx, vy, vz, grav, drag, life, size, rot, vrot, variant, tint, alpha) {
    if (activeParticleCount >= MAX_PARTICLES) return;
    for (var i = 0; i < MAX_PARTICLES; i++) {
      var p = particles[i];
      if (!p.active) {
        p.active = true;
        p.kind = kind;
        p.x = x; p.y = y; p.z = z;
        p.vx = vx; p.vy = vy; p.vz = vz;
        p.grav = grav; p.drag = drag;
        p.age = 0; p.life = life;
        p.size = size; p.rot = rot; p.vrot = vrot;
        p.variant = variant | 0;
        p.tint = tint | 0;
        p.alpha = alpha;
        activeParticleCount++;
        return;
      }
    }
  }

  // ==========================================================================
  // PUBLIC EFFECT CONSTRUCTORS
  // ==========================================================================

  function wetStep(x, y, dirX, dirY, mud) {
    ensureSprites();
    var isMud = !!mud;
    var len = Math.hypot(dirX || 0, dirY || 0);
    var dx = len > 0.0001 ? dirX / len : 1;
    var dy = len > 0.0001 ? dirY / len : 0;
    var px = -dy;
    var py = dx;
    var seed = nextSeed();
    var dur = isMud ? 0.62 : 0.52;

    // Precompute tiny mud specks so floor decal is deterministic
    var specks = [];
    if (isMud) {
      for (var s = 0; s < 4; s++) {
        var ang = hash01(seed * 13 + s * 7) * Math.PI * 2;
        var dist = 0.025 + hash01(seed * 19 + s * 11) * 0.055;
        specks.push({
          ox: Math.cos(ang) * dist,
          oy: Math.sin(ang) * dist,
          r: 0.009 + hash01(seed * 23 + s * 5) * 0.011
        });
      }
    }

    effects.push({
      type: "wet",
      x: x, y: y,
      dx: dx, dy: dy,
      mud: isMud,
      age: 0,
      dur: dur,
      seed: seed,
      specks: specks
    });

    // 3-4 quiet directional splash droplets kicked backward/upward
    var dropCount = isMud ? 3 : 4;
    for (var i = 0; i < dropCount; i++) {
      var r1 = hash01(seed * 31 + i * 17);
      var r2 = hash01(seed * 37 + i * 29);
      var side = (r1 - 0.5) * 0.42;
      var back = 0.20 + r2 * 0.26;
      var vx = -dx * back + px * side;
      var vy = -dy * back + py * side;
      var vz = isMud ? (0.45 + r1 * 0.28) : (0.58 + r1 * 0.34);
      spawnParticle(
        isMud ? 1 : 0,
        x - dx * 0.015 + px * (r1 - 0.5) * 0.03,
        y - dy * 0.015 + py * (r1 - 0.5) * 0.03,
        0.012,
        vx, vy, vz,
        2.6, 0.96,
        0.26 + r2 * 0.14,
        isMud ? (0.020 + r1 * 0.010) : (0.017 + r1 * 0.009),
        0, 0,
        i & 1, 0,
        isMud ? 0.78 : 0.72
      );
    }

    // 1-2 thin warm-boot steam wisps rising gently
    var mistCount = 2;
    for (var m = 0; m < mistCount; m++) {
      var rm = hash01(seed * 43 + m * 19);
      spawnParticle(
        2,
        x + (rm - 0.5) * 0.04,
        y + (hash01(seed * 53 + m * 23) - 0.5) * 0.04,
        0.025 + m * 0.015,
        -dx * 0.04 + (rm - 0.5) * 0.05,
        -dy * 0.04 + (rm - 0.5) * 0.05,
        0.16 + rm * 0.10,
        -0.04, 0.98,
        0.42 + rm * 0.14,
        0.065 + rm * 0.035,
        rm * 6.28, (rm - 0.5) * 0.6,
        (seed + m) % 3, 0,
        isMud ? 0.46 : 0.56
      );
    }
  }

  function coalTrail(x1, y1, x2, y2, width, seconds) {
    ensureSprites();
    var w = Math.max(0.08, Number(width) || 0.22);
    var dur = Math.max(0.5, Number(seconds) || 3.2);
    var dx = x2 - x1;
    var dy = y2 - y1;
    var len = Math.hypot(dx, dy);
    if (len < 0.02) {
      dx = 0.02; dy = 0; len = 0.02;
    }
    var ux = dx / len;
    var uy = dy / len;
    var px = -uy;
    var py = ux;
    var seed = nextSeed();
    var halfW = w * 0.5;

    // 1) Ragged organic perimeter polygon (two layers: soot outer, ember inner)
    var steps = Math.max(7, Math.min(18, Math.round(len / 0.075)));
    var leftPts = [];
    var rightPts = [];
    var innerLeft = [];
    var innerRight = [];
    for (var i = 0; i <= steps; i++) {
      var t = i / steps;
      var env = t < 0.12 ? (0.45 + 0.55 * (t / 0.12)) : (t > 0.88 ? (0.45 + 0.55 * ((1 - t) / 0.12)) : 1.0);
      var jagL = (0.58 + hash01(seed * 17 + i * 11) * 0.54) * halfW * env;
      var jagR = (0.58 + hash01(seed * 29 + i * 13) * 0.54) * halfW * env;
      var jitterS = (hash01(seed * 41 + i * 7) - 0.5) * 0.032;
      var bx = x1 + ux * (len * t + jitterS);
      var by = y1 + uy * (len * t + jitterS);
      leftPts.push([bx + px * jagL, by + py * jagL]);
      rightPts.push([bx - px * jagR, by - py * jagR]);
      innerLeft.push([bx + px * jagL * 0.62, by + py * jagL * 0.62]);
      innerRight.push([bx - px * jagR * 0.62, by - py * jagR * 0.62]);
    }

    // 2) Irregular jagged tapered molten stone cracks (fine embedded fissures, fast to draw)
    var crackCount = Math.max(6, Math.min(10, Math.round(len / 0.095) + 2));
    var cracks = [];
    for (var c = 0; c < crackCount; c++) {
      var ct = (c + 0.15 + hash01(seed * 59 + c * 17) * 0.7) / crackCount;
      var cOff = (hash01(seed * 67 + c * 23) - 0.5) * halfW * 0.62;
      var sx = x1 + ux * (len * ct) + px * cOff;
      var sy = y1 + uy * (len * ct) + py * cOff;
      var baseAng = Math.atan2(uy, ux) + (hash01(seed * 71 + c * 31) - 0.5) * 2.5;
      var cLen = Math.min(halfW * 0.7, 0.03 + hash01(seed * 79 + c * 19) * halfW * 0.5);
      var pts = [[sx, sy]];
      var cx = sx, cy = sy, ang = baseAng;
      var segs = 3;
      for (var sg = 1; sg <= segs; sg++) {
        ang += (hash01(seed * 83 + c * 29 + sg * 13) - 0.5) * 1.05;
        var stepL = (cLen / segs) * (0.75 + hash01(seed * 89 + c * 11 + sg * 7) * 0.5);
        cx += Math.cos(ang) * stepL;
        cy += Math.sin(ang) * stepL;
        pts.push([cx, cy]);
      }
      var branch = null;
      if (hash01(seed * 97 + c * 13) > 0.30) {
        var bRoot = pts[1 + (c % 2)];
        var bAng = baseAng + (hash01(seed * 101 + c * 7) > 0.5 ? 0.85 : -0.85);
        var bLen = cLen * (0.34 + hash01(seed * 103 + c * 5) * 0.34);
        var bmX = bRoot[0] + Math.cos(bAng) * bLen * 0.55;
        var bmY = bRoot[1] + Math.sin(bAng) * bLen * 0.55;
        var bAng2 = bAng + (hash01(seed * 107 + c * 19) - 0.5) * 0.8;
        branch = [
          [bRoot[0], bRoot[1]],
          [bmX, bmY],
          [bmX + Math.cos(bAng2) * bLen * 0.55, bmY + Math.sin(bAng2) * bLen * 0.55]
        ];
      }
      cracks.push({
        t: ct,
        pts: pts,
        branch: branch,
        w: 0.65 + hash01(seed * 113 + c * 11) * 0.55
      });
    }

    // 3) Staggered charred footprints along the dash path
    var printCount = Math.max(3, Math.min(8, Math.round(len / 0.13) + 1));
    var prints = [];
    for (var fp = 0; fp < printCount; fp++) {
      var ft = (fp + 0.45) / printCount;
      var sideSign = (fp % 2 === 0) ? 1 : -1;
      var lat = sideSign * Math.min(halfW * 0.38, 0.036) + (hash01(seed * 109 + fp * 17) - 0.5) * 0.015;
      prints.push({
        t: ft,
        x: x1 + ux * (len * ft) + px * lat,
        y: y1 + uy * (len * ft) + py * lat,
        side: sideSign
      });
    }

    // 4) Low organic flame anchors unevenly scattered along the trail
    var flameCount = Math.max(5, Math.min(11, Math.round(len / 0.085) + 2));
    var flames = [];
    for (var fl = 0; fl < flameCount; fl++) {
      var flt = (fl + 0.18 + hash01(seed * 127 + fl * 23) * 0.64) / flameCount;
      var flLat = (hash01(seed * 131 + fl * 37) - 0.5) * halfW * 0.92;
      flames.push({
        t: flt,
        x: x1 + ux * (len * flt) + px * flLat,
        y: y1 + uy * (len * flt) + py * flLat,
        scale: 0.68 + hash01(seed * 137 + fl * 19) * 0.56,
        phase: hash01(seed * 139 + fl * 29) * Math.PI * 2,
        speed: 6.2 + hash01(seed * 149 + fl * 13) * 4.5,
        variant: fl % 3
      });
    }

    effects.push({
      type: "coal",
      x1: x1, y1: y1, x2: x2, y2: y2,
      ux: ux, uy: uy, px: px, py: py,
      len: len, width: w, halfW: halfW,
      age: 0, dur: dur, seed: seed,
      emberAcc: 0,
      leftPts: leftPts, rightPts: rightPts,
      innerLeft: innerLeft, innerRight: innerRight,
      cracks: cracks, prints: prints, flames: flames
    });

    // Crisp initial ignition ember burst along the trail
    var burstCount = Math.min(10, Math.max(5, Math.round(len * 10)));
    for (var b = 0; b < burstCount; b++) {
      var bt = hash01(seed * 157 + b * 17);
      var blat = (hash01(seed * 163 + b * 23) - 0.5) * halfW * 1.1;
      spawnParticle(
        3,
        x1 + ux * (len * bt) + px * blat,
        y1 + uy * (len * bt) + py * blat,
        0.015,
        (hash01(seed * 167 + b * 11) - 0.5) * 0.22 - ux * 0.08,
        (hash01(seed * 173 + b * 13) - 0.5) * 0.22 - uy * 0.08,
        0.35 + hash01(seed * 179 + b * 7) * 0.38,
        0.45, 0.97,
        0.35 + hash01(seed * 181 + b * 19) * 0.32,
        0.016 + hash01(seed * 191 + b * 29) * 0.014,
        0, 0,
        b & 1, 2,
        0.95
      );
    }
  }

  function backdraft(x, y, ax, ay) {
    ensureSprites();
    var seed = nextSeed();
    var mag = Math.hypot(ax, ay) || 1;
    effects.push({ type: "draft", x: x, y: y, ux: ax / mag, uy: ay / mag, age: 0, dur: 0.38, seed: seed });
    for (var i = 0; i < 8; i++) {
      var r1 = hash01(seed * 13 + i * 7);
      var r2 = hash01(seed * 19 + i * 11);
      spawnParticle(4, x, y, 0.02, ax / mag * (0.35 + r2 * 0.4) + (r1 - 0.5) * 0.2, ay / mag * (0.35 + r2 * 0.4) + (r2 - 0.5) * 0.2, 0.4 + r1 * 0.3, 2.4, 0.94, 0.18, 0.03, 0, 0, 0, 2, 1);
    }
  }

  function anvilSlam(x, y) {
    ensureSprites();
    var seed = nextSeed();
    effects.push({ type: "slam", x: x, y: y, age: 0, dur: 0.42, seed: seed });
    for (var i = 0; i < 10; i++) {
      var r1 = hash01(seed * 17 + i * 13);
      var r2 = hash01(seed * 23 + i * 19);
      var ang = (i / 10) * Math.PI * 2 + (r1 - 0.5) * 0.4;
      spawnParticle(4, x, y, 0.02, Math.cos(ang) * (0.45 + r2 * 0.5), Math.sin(ang) * (0.45 + r2 * 0.5), 0.5 + r1 * 0.4, 2.6, 0.94, 0.2 + r2 * 0.12, 0.04 + r1 * 0.02, 0, 0, 0, 2, 1);
    }
    for (var g = 0; g < 5; g++) {
      var rg = hash01(seed * 29 + g * 11);
      spawnParticle(5, x, y, 0.01, (rg - 0.5) * 0.5, (hash01(seed * 31 + g * 7) - 0.5) * 0.5, 0.4 + rg * 0.3, 3.0, 0.96, 0.24, 0.014, rg * 6.28, 4, 0, 0, 0.85);
    }
  }

  function lastStep(fromX, fromY, heroX, heroY, heat) {
    ensureSprites();
    var tier = heat === 3 ? 3 : (heat === 2 ? 2 : 1);
    var seed = nextSeed();
    var dur = 0.44; // Strictly under 0.5 seconds!

    var dx = heroX - fromX;
    var dy = heroY - fromY;
    var dist = Math.hypot(dx, dy);
    var ux = dist > 0.001 ? dx / dist : 1;
    var uy = dist > 0.001 ? dy / dist : 0;

    effects.push({
      type: "last",
      fromX: fromX, fromY: fromY,
      heroX: heroX, heroY: heroY,
      ux: ux, uy: uy,
      dist: dist,
      heat: tier,
      age: 0,
      dur: dur,
      seed: seed,
      catchSpawned: false
    });

    // Immediate sharp spark spray from the floor where the enemy blow landed
    var sparkCount = 9;
    for (var i = 0; i < sparkCount; i++) {
      var r1 = hash01(seed * 193 + i * 17);
      var r2 = hash01(seed * 197 + i * 29);
      var ang = (i / sparkCount) * Math.PI * 2 + (r1 - 0.5) * 0.5;
      var spd = 0.55 + r2 * 0.72;
      spawnParticle(
        4,
        fromX, fromY, 0.012,
        Math.cos(ang) * spd + ux * 0.16,
        Math.sin(ang) * spd + uy * 0.16,
        0.55 + r1 * 0.65,
        2.9, 0.94,
        0.18 + r2 * 0.14,
        0.048 + r1 * 0.028,
        0, 0,
        0, tier,
        1.0
      );
    }

    // 4 tiny dark stone grit chips kicked up by the missed blow
    for (var g = 0; g < 4; g++) {
      var rg1 = hash01(seed * 211 + g * 13);
      var rg2 = hash01(seed * 223 + g * 19);
      var gang = rg1 * Math.PI * 2;
      var gspd = 0.28 + rg2 * 0.35;
      spawnParticle(
        5,
        fromX, fromY, 0.01,
        Math.cos(gang) * gspd,
        Math.sin(gang) * gspd,
        0.48 + rg1 * 0.36,
        3.1, 0.96,
        0.22 + rg2 * 0.12,
        0.013 + rg1 * 0.008,
        rg1 * 6.28, (rg2 - 0.5) * 8,
        0, 0,
        0.85
      );
    }
  }

  // ==========================================================================
  // STEP SIMULATION
  // ==========================================================================

  function step(dt) {
    if (!(dt > 0)) return;
    var stepDt = dt > 0.1 ? 0.1 : dt;

    // Step effects
    for (var i = effects.length - 1; i >= 0; i--) {
      var e = effects[i];
      e.age += stepDt;
      if (e.age >= e.dur) {
        effects.splice(i, 1);
        continue;
      }

      if (e.type === "coal") {
        // Gentle rising ember sparks while burning (dies off in final 30%)
        var u = e.age / e.dur;
        if (u < 0.72) {
          var burnStrength = u < 0.12 ? u / 0.12 : 1 - (u - 0.12) / 0.60;
          e.emberAcc += stepDt * (5.5 + e.len * 7.5) * burnStrength;
          while (e.emberAcc >= 1) {
            e.emberAcc -= 1;
            var rs = nextSeed();
            var rt = hash01(rs * 13);
            var rlat = (hash01(rs * 29) - 0.5) * e.halfW * 1.05;
            spawnParticle(
              3,
              e.x1 + e.ux * (e.len * rt) + e.px * rlat,
              e.y1 + e.uy * (e.len * rt) + e.py * rlat,
              0.02,
              (hash01(rs * 37) - 0.5) * 0.12,
              (hash01(rs * 43) - 0.5) * 0.12,
              0.28 + hash01(rs * 53) * 0.28,
              -0.08, 0.985,
              0.36 + hash01(rs * 59) * 0.28,
              0.013 + hash01(rs * 67) * 0.012,
              0, 0,
              rs & 1, 2,
              0.92
            );
          }
        }
      } else if (e.type === "last") {
        // Spawn 3 crisp heat motes right at blade catch moment (~0.15s)
        if (!e.catchSpawned && e.age >= 0.14) {
          e.catchSpawned = true;
          for (var k = 0; k < 3; k++) {
            var r = hash01(e.seed * 233 + k * 31);
            var a = r * Math.PI * 2;
            spawnParticle(
              6,
              e.heroX + e.ux * 0.03,
              e.heroY + e.uy * 0.03,
              0.13,
              Math.cos(a) * 0.24,
              Math.sin(a) * 0.24,
              0.22 + r * 0.24,
              0.4, 0.95,
              0.20 + r * 0.08,
              0.018 + r * 0.010,
              0, 0,
              0, e.heat,
              0.95
            );
          }
        }
      }
    }

    // Step particles
    var alive = 0;
    for (var j = 0; j < MAX_PARTICLES; j++) {
      var p = particles[j];
      if (!p.active) continue;
      p.age += stepDt;
      if (p.age >= p.life) {
        p.active = false;
        continue;
      }
      var damp = Math.pow(p.drag, stepDt * 60);
      p.vx *= damp;
      p.vy *= damp;
      p.vz -= p.grav * stepDt;
      p.x += p.vx * stepDt;
      p.y += p.vy * stepDt;
      p.z += p.vz * stepDt;
      p.rot += p.vrot * stepDt;

      // Ground bounce/stop for droplets and grit
      if (p.z < 0 && (p.kind === 0 || p.kind === 1 || p.kind === 5)) {
        p.z = 0;
        p.vz = 0;
        p.vx *= 0.2;
        p.vy *= 0.2;
        p.age = Math.max(p.age, p.life * 0.88);
      }
      alive++;
    }
    activeParticleCount = alive;
  }

  // ==========================================================================
  // FLOOR LAYER (drawn UNDER hero and enemies)
  // ==========================================================================

  function drawWetFloor(g, toScreen, e) {
    var u = clamp01(e.age / e.dur);
    var scale = measureScale(toScreen, e.x, e.y);
    var lw = Math.max(1.0, scale * 0.0085);
    var fade = 1 - easeOutQuad(u);

    if (e.mud) {
      // Quiet dark wet mud press + tiny specks
      var decalAlpha = u < 0.15 ? (u / 0.15) * 0.42 : 0.42 * (1 - (u - 0.15) / 0.85);
      pathEllipseWorld(g, toScreen, e.x, e.y, 0.048, 0.048, 16);
      g.fillStyle = "rgba(38, 30, 20, " + decalAlpha.toFixed(3) + ")";
      g.fill();

      for (var s = 0; s < e.specks.length; s++) {
        var sp = e.specks[s];
        pathEllipseWorld(g, toScreen, e.x + sp.ox, e.y + sp.oy, sp.r, sp.r, 10);
        g.fillStyle = "rgba(56, 44, 30, " + (decalAlpha * 0.9).toFixed(3) + ")";
        g.fill();
      }

      // 1-2 slower thicker earthy-mud ripples
      var r1 = 0.032 + easeOutCubic(u) * 0.095;
      pathEllipseWorld(g, toScreen, e.x, e.y, r1, r1, 22);
      g.lineWidth = lw * 1.45;
      g.strokeStyle = "rgba(118, 96, 70, " + (0.40 * fade).toFixed(3) + ")";
      g.stroke();

      if (u > 0.14) {
        var u2 = clamp01((u - 0.14) / 0.86);
        var r2 = 0.022 + easeOutCubic(u2) * 0.068;
        pathEllipseWorld(g, toScreen, e.x, e.y, r2, r2, 18);
        g.lineWidth = lw * 1.05;
        g.strokeStyle = "rgba(166, 144, 114, " + (0.28 * (1 - u2)).toFixed(3) + ")";
        g.stroke();
      }
    } else {
      // Subtle cool moonlit water sheen + 2 thin crisp expanding rings
      var poolA = 0.14 * fade;
      pathEllipseWorld(g, toScreen, e.x, e.y, 0.044 + u * 0.024, 0.044 + u * 0.024, 18);
      g.fillStyle = "rgba(112, 154, 190, " + poolA.toFixed(3) + ")";
      g.fill();

      var wr1 = 0.034 + easeOutCubic(u) * 0.125;
      pathEllipseWorld(g, toScreen, e.x, e.y, wr1, wr1, 26);
      g.lineWidth = lw * 1.05;
      g.strokeStyle = "rgba(166, 206, 236, " + (0.44 * fade).toFixed(3) + ")";
      g.stroke();

      if (u > 0.12) {
        var wu2 = clamp01((u - 0.12) / 0.88);
        var wr2 = 0.024 + easeOutCubic(wu2) * 0.088;
        pathEllipseWorld(g, toScreen, e.x, e.y, wr2, wr2, 22);
        g.lineWidth = lw * 0.8;
        g.strokeStyle = "rgba(204, 230, 248, " + (0.30 * (1 - wu2)).toFixed(3) + ")";
        g.stroke();
      }
    }
  }

  function traceRaggedPoly(g, toScreen, leftArr, rightArr, reachIdx) {
    g.beginPath();
    var first = toScreen(leftArr[0][0], leftArr[0][1]);
    g.moveTo(first[0], first[1]);
    for (var i = 1; i <= reachIdx; i++) {
      var pt = toScreen(leftArr[i][0], leftArr[i][1]);
      g.lineTo(pt[0], pt[1]);
    }
    for (var j = reachIdx; j >= 0; j--) {
      var pt2 = toScreen(rightArr[j][0], rightArr[j][1]);
      g.lineTo(pt2[0], pt2[1]);
    }
    g.closePath();
  }

  function drawCoalFloor(g, toScreen, e, spr) {
    var u = clamp01(e.age / e.dur);
    var scale = measureScale(toScreen, (e.x1 + e.x2) * 0.5, (e.y1 + e.y2) * 0.5);
    var lw = Math.max(1.1, scale * 0.0095);

    // Ignition sweep in first 0.12s
    var reachFrac = e.age < 0.12 ? easeOutCubic(e.age / 0.12) : 1.0;
    var reachIdx = Math.max(1, Math.min(e.leftPts.length - 1, Math.round((e.leftPts.length - 1) * reachFrac)));

    // Separate char lifetime vs glowing ember lifetime (ember dies down first into cooling ash)
    var charAlpha = u < 0.06 ? (u / 0.06) : (u > 0.78 ? (1 - u) / 0.22 : 1.0);
    var heatLife = u < 0.08 ? (u / 0.08) : (u > 0.60 ? clamp01((1 - u) / 0.40) : 1.0);
    var pulse = 0.88 + 0.12 * Math.sin(e.age * 9.5 + e.seed);
    var glowStrength = heatLife * pulse;

    // 1) Dark irregular soot/char bed (NO clean outline!)
    traceRaggedPoly(g, toScreen, e.leftPts, e.rightPts, reachIdx);
    g.fillStyle = "rgba(22, 16, 12, " + (0.64 * charAlpha).toFixed(3) + ")";
    g.fill();

    // 2) Inner warm amber-gold bed (ragged, translucent, zero red)
    if (glowStrength > 0.02) {
      traceRaggedPoly(g, toScreen, e.innerLeft, e.innerRight, reachIdx);
      g.fillStyle = "rgba(255, 152, 46, " + (0.18 * glowStrength).toFixed(3) + ")";
      g.fill();

      // Soft overlapping warm floor glow sprites along the spine
      g.save();
      g.globalCompositeOperation = "lighter";
      var glowNodes = Math.max(3, Math.round(e.len / 0.14));
      for (var gn = 0; gn <= glowNodes; gn++) {
        var gt = gn / glowNodes;
        if (gt > reachFrac) break;
        var gp = toScreen(e.x1 + e.ux * (e.len * gt), e.y1 + e.uy * (e.len * gt));
        drawGlow(g, spr.glowOrange, gp[0], gp[1], scale * e.halfW * 1.15, 0.26 * glowStrength);
      }
      g.restore();
    }

    // 3) Staggered charred boot prints with glowing amber-gold rims
    var pStart = toScreen(e.x1, e.y1);
    var pEnd = toScreen(e.x2, e.y2);
    var screenAng = Math.atan2(pEnd[1] - pStart[1], pEnd[0] - pStart[0]);
    var printW = scale * 0.078;
    var printH = printW * (40 / 64);

    for (var fp = 0; fp < e.prints.length; fp++) {
      var pr = e.prints[fp];
      if (pr.t > reachFrac) continue;
      var pp = toScreen(pr.x, pr.y);
      g.save();
      g.translate(pp[0], pp[1]);
      g.rotate(screenAng);
      g.globalAlpha = clamp01(0.84 * charAlpha);
      g.drawImage(spr.bootPrint, -printW * 0.5, -printH * 0.5, printW, printH);
      if (glowStrength > 0.05) {
        g.globalCompositeOperation = "lighter";
        drawGlow(g, spr.glowGold, 0, 0, printW * 0.58, 0.34 * glowStrength);
      }
      g.restore();
    }

    // 4) Tapered jagged molten stone fissures (dark fractured rim -> orange -> gold -> hairline core)
    function drawTaperedFissure(ptsWorld, maxW, gStr) {
      var sPts = [];
      for (var k = 0; k < ptsWorld.length; k++) {
        sPts.push(toScreen(ptsWorld[k][0], ptsWorld[k][1]));
      }
      var n = sPts.length;
      var lSide = [];
      var rSide = [];
      for (var i = 0; i < n; i++) {
        var prev = sPts[i > 0 ? i - 1 : i];
        var next = sPts[i < n - 1 ? i + 1 : i];
        var vx = next[0] - prev[0];
        var vy = next[1] - prev[1];
        var vl = Math.hypot(vx, vy) || 1;
        var nx = -vy / vl;
        var ny = vx / vl;
        var tf = i === 0 ? 0.55 : (1 - i / (n - 1));
        var hw = maxW * tf;
        lSide.push([sPts[i][0] + nx * hw, sPts[i][1] + ny * hw]);
        rSide.push([sPts[i][0] - nx * hw, sPts[i][1] - ny * hw]);
      }
      g.beginPath();
      g.moveTo(lSide[0][0], lSide[0][1]);
      for (var a = 1; a < n; a++) g.lineTo(lSide[a][0], lSide[a][1]);
      for (var b = n - 2; b >= 0; b--) g.lineTo(rSide[b][0], rSide[b][1]);
      g.closePath();

      g.fillStyle = "rgba(255, 152, 42, " + (0.86 * gStr).toFixed(3) + ")";
      g.fill();

      g.beginPath();
      g.moveTo(sPts[0][0], sPts[0][1]);
      for (var m = 1; m < n; m++) g.lineTo(sPts[m][0], sPts[m][1]);
      g.lineWidth = Math.max(0.85, maxW * 0.42);
      g.strokeStyle = gStr > 0.45
        ? "rgba(255, 238, 168, " + (0.92 * gStr).toFixed(3) + ")"
        : "rgba(255, 206, 92, " + (0.86 * gStr).toFixed(3) + ")";
      g.stroke();
    }

    if (glowStrength > 0.02) {
      g.save();
      g.lineCap = "butt";
      g.lineJoin = "miter";
      for (var c = 0; c < e.cracks.length; c++) {
        var cr = e.cracks[c];
        if (cr.t > reachFrac) continue;
        drawTaperedFissure(cr.pts, lw * 1.45 * cr.w, glowStrength);
        if (cr.branch) {
          drawTaperedFissure(cr.branch, lw * 0.95 * cr.w, glowStrength * 0.85);
        }
      }
      g.restore();
    }
  }

  function heatPalette(tier) {
    if (tier === 3) {
      return {
        outer: "rgba(156, 212, 255, ",
        mid: "rgba(255, 246, 214, ",
        core: "rgba(255, 255, 255, ",
        glowKey: "glowWhite"
      };
    }
    if (tier === 2) {
      return {
        outer: "rgba(255, 142, 36, ",
        mid: "rgba(255, 212, 92, ",
        core: "rgba(255, 246, 206, ",
        glowKey: "glowGold"
      };
    }
    return {
      outer: "rgba(220, 62, 26, ",
      mid: "rgba(255, 132, 64, ",
      core: "rgba(255, 224, 184, ",
      glowKey: "glowRed"
    };
  }

  function drawDraftFloor(g, toScreen, e) {
    var u = clamp01(e.age / e.dur);
    var fade = 1 - easeOutQuad(u);
    var reach = 0.12 + easeOutCubic(u) * 0.42;
    var x2 = e.x + e.ux * reach;
    var y2 = e.y + e.uy * reach;
    var a = toScreen(e.x, e.y);
    var b = toScreen(x2, y2);
    g.save();
    g.lineCap = "round";
    g.lineWidth = 5;
    g.strokeStyle = "rgba(28, 16, 10, " + (0.45 * fade).toFixed(3) + ")";
    g.beginPath();
    g.moveTo(a[0], a[1]);
    g.lineTo(b[0], b[1]);
    g.stroke();
    g.lineWidth = 2.2;
    g.strokeStyle = "rgba(255, 168, 72, " + (0.7 * fade).toFixed(3) + ")";
    g.beginPath();
    g.moveTo(a[0], a[1]);
    g.lineTo(b[0], b[1]);
    g.stroke();
    g.restore();
  }

  function drawSlamFloor(g, toScreen, e, spr) {
    var u = clamp01(e.age / e.dur);
    var scale = measureScale(toScreen, e.x, e.y);
    var pt = toScreen(e.x, e.y);
    var fade = 1 - easeOutQuad(u);
    pathEllipseWorld(g, toScreen, e.x, e.y, 0.07 + u * 0.08, 0.07 + u * 0.08, 20);
    g.fillStyle = "rgba(28, 18, 10, " + (0.5 * fade).toFixed(3) + ")";
    g.fill();
    var rr = 0.04 + easeOutCubic(u) * 0.28;
    pathEllipseWorld(g, toScreen, e.x, e.y, rr, rr, 24);
    g.lineWidth = Math.max(1.4, scale * 0.012 * (1 - u * 0.4));
    g.strokeStyle = "rgba(255, 196, 84, " + (0.78 * fade).toFixed(3) + ")";
    g.stroke();
    if (u < 0.4) {
      g.save();
      g.globalCompositeOperation = "lighter";
      drawGlow(g, spr.glowGold, pt[0], pt[1], scale * 0.16, 0.7 * (1 - u / 0.4));
      g.restore();
    }
  }

  function drawLastFloor(g, toScreen, e, spr) {
    var u = clamp01(e.age / e.dur);
    if (u > 0.72) return;
    var localU = clamp01(u / 0.72);
    var scale = measureScale(toScreen, e.fromX, e.fromY);
    var pt = toScreen(e.fromX, e.fromY);
    var pal = heatPalette(e.heat);
    var fade = 1 - easeOutQuad(localU);

    // Tiny impact scorch where enemy blow missed
    pathEllipseWorld(g, toScreen, e.fromX, e.fromY, 0.055, 0.055, 18);
    g.fillStyle = "rgba(18, 12, 10, " + (0.55 * fade).toFixed(3) + ")";
    g.fill();

    // Sharp fast-expanding stone impact ring
    if (localU < 0.55) {
      var ru = localU / 0.55;
      var rr = 0.025 + easeOutCubic(ru) * 0.13;
      pathEllipseWorld(g, toScreen, e.fromX, e.fromY, rr, rr, 22);
      g.lineWidth = Math.max(1.2, scale * 0.011 * (1 - ru * 0.5));
      g.strokeStyle = pal.mid + (0.72 * (1 - ru)).toFixed(3) + ")";
      g.stroke();
    }

    // Crisp brief floor-strike flash + warm reflection where the missed blow hit stone
    if (localU < 0.45) {
      var fl = 1 - localU / 0.45;
      g.save();
      g.globalCompositeOperation = "lighter";
      drawGlow(g, spr[pal.glowKey], pt[0], pt[1], scale * 0.15, 0.78 * fl);
      if (localU < 0.28) {
        var sl = scale * (0.045 + localU * 0.12);
        g.lineCap = "round";
        g.lineWidth = Math.max(1.3, scale * 0.011 * fl);
        g.strokeStyle = pal.core + (0.92 * fl).toFixed(3) + ")";
        g.beginPath();
        g.moveTo(pt[0] - sl, pt[1] - sl * 0.35);
        g.lineTo(pt[0] + sl, pt[1] + sl * 0.35);
        g.moveTo(pt[0] + sl * 0.45, pt[1] - sl * 0.55);
        g.lineTo(pt[0] - sl * 0.45, pt[1] + sl * 0.55);
        g.stroke();
      }
      g.restore();
    }
  }

  function drawFloor(g, toScreen) {
    var spr = ensureSprites();
    for (var i = 0; i < effects.length; i++) {
      var e = effects[i];
      if (e.type === "wet") drawWetFloor(g, toScreen, e);
      else if (e.type === "coal") drawCoalFloor(g, toScreen, e, spr);
      else if (e.type === "last") drawLastFloor(g, toScreen, e, spr);
      else if (e.type === "slam") drawSlamFloor(g, toScreen, e, spr);
      else if (e.type === "draft") drawDraftFloor(g, toScreen, e);
    }
  }

  // ==========================================================================
  // AIR LAYER (drawn OVER hero and enemies — hero must stay easy to see!)
  // ==========================================================================

  function drawCoalAir(g, toScreen, e, spr) {
    var u = clamp01(e.age / e.dur);
    // Low flames die out cleanly in the last 32% of seconds
    if (u > 0.84) return;
    var reachFrac = e.age < 0.12 ? easeOutCubic(e.age / 0.12) : 1.0;
    var flameEnv = u < 0.08 ? (u / 0.08) : (u > 0.52 ? clamp01((0.84 - u) / 0.32) : 1.0);
    if (flameEnv <= 0.01) return;

    var scale = measureScale(toScreen, (e.x1 + e.x2) * 0.5, (e.y1 + e.y2) * 0.5);

    g.save();
    for (var i = 0; i < e.flames.length; i++) {
      var fl = e.flames[i];
      if (fl.t > reachFrac) continue;
      var pt = toScreen(fl.x, fl.y);
      var wave = Math.sin(e.age * fl.speed + fl.phase);
      var flicker = 0.82 + 0.18 * Math.sin(e.age * (fl.speed * 1.45) + fl.phase * 1.7);
      // Keep flames LOW (boot/shin height) so hero stays crystal clear!
      var fh = scale * 0.115 * fl.scale * (0.45 + 0.55 * flameEnv) * flicker;
      var fw = fh * (64 / 96) * (0.92 + 0.10 * wave);

      g.save();
      g.translate(pt[0], pt[1]);
      g.rotate(wave * 0.14);
      g.globalAlpha = clamp01(0.84 * flameEnv);
      g.drawImage(spr.flames[fl.variant], -fw * 0.5, -fh * 0.92, fw, fh);
      g.restore();
    }
    g.restore();
  }

  function drawLastAir(g, toScreen, e, spr) {
    var t = e.age;
    var scale = measureScale(toScreen, e.heroX, e.heroY);
    var pFrom = toScreen(e.fromX, e.fromY);
    var pHero = toScreen(e.heroX, e.heroY);
    var pal = heatPalette(e.heat);

    // Blade tip target: offset cleanly onto the hero's raised sword tip (right of body)
    // so the flare heats the BLADE without ever hiding the hero's head or torso!
    var tip = api.blade && api.blade();
    var bladeX = tip ? tip[0] : pHero[0] + scale * 0.072;
    var bladeY = tip ? tip[1] : pHero[1] - scale * 0.168;

    // 1) Sharp whip-fast streak of heat racing from floor impact to blade (0.03s -> 0.27s)
    if (t >= 0.02 && t <= 0.28) {
      var su = clamp01((t - 0.02) / 0.26);
      var headT = clamp01(easeOutCubic(su * 1.28));
      var tailT = clamp01((su - 0.18) / 0.82);
      if (headT > tailT + 0.01) {
        // Slightly arched control point above the midpoint
        var ctrlX = (pFrom[0] + bladeX) * 0.5;
        var ctrlY = (pFrom[1] + bladeY) * 0.5 - scale * 0.14;

        var segs = 14;
        var pts = [];
        for (var i = 0; i <= segs; i++) {
          var q = tailT + (headT - tailT) * (i / segs);
          var inv = 1 - q;
          pts.push([
            inv * inv * pFrom[0] + 2 * inv * q * ctrlX + q * q * bladeX,
            inv * inv * pFrom[1] + 2 * inv * q * ctrlY + q * q * bladeY
          ]);
        }

        var streakFade = su < 0.72 ? 1.0 : (1 - (su - 0.72) / 0.28);
        g.save();
        g.globalCompositeOperation = "lighter";
        g.lineCap = "round";
        g.lineJoin = "round";

        // Outer heat ribbon (sleek whip-like taper)
        g.beginPath();
        g.moveTo(pts[0][0], pts[0][1]);
        for (var s1 = 1; s1 < pts.length; s1++) g.lineTo(pts[s1][0], pts[s1][1]);
        g.lineWidth = Math.max(2.8, scale * 0.032);
        g.strokeStyle = pal.outer + (0.42 * streakFade).toFixed(3) + ")";
        g.stroke();

        // Mid vivid ribbon
        g.lineWidth = Math.max(1.6, scale * 0.016);
        g.strokeStyle = pal.mid + (0.88 * streakFade).toFixed(3) + ")";
        g.stroke();

        // Razor-sharp hot core
        g.lineWidth = Math.max(0.9, scale * 0.0075);
        g.strokeStyle = pal.core + (0.98 * streakFade).toFixed(3) + ")";
        g.stroke();

        // Bright traveling head glint
        var headPt = pts[pts.length - 1];
        drawGlow(g, spr[pal.glowKey], headPt[0], headPt[1], scale * 0.048, 0.78 * streakFade);
        g.restore();
      }
    }

    // 2) Crisp blade heat-catch flare & brief shimmer at hero's blade (0.13s -> 0.44s)
    if (t >= 0.13 && t < e.dur) {
      var cu = clamp01((t - 0.13) / (e.dur - 0.13));
      var cEnv = cu < 0.18 ? (cu / 0.18) : (1 - (cu - 0.18) / 0.82);

      g.save();
      g.globalCompositeOperation = "lighter";

      // Compact heat glow focused tightly on blade tip (never obscures hero head/torso)
      drawGlow(g, spr[pal.glowKey], bladeX, bladeY, scale * (0.042 + cu * 0.018), 0.68 * cEnv);

      // Sleek blade-aligned heat flash & fine cross-glint
      var glintLen = scale * (0.062 + 0.025 * (1 - cu)) * cEnv;
      g.lineCap = "round";
      g.lineWidth = Math.max(1.2, scale * 0.0085);
      g.strokeStyle = pal.core + (0.95 * cEnv).toFixed(3) + ")";
      g.beginPath();
      g.moveTo(bladeX - glintLen * 0.72, bladeY + glintLen * 0.72);
      g.lineTo(bladeX + glintLen * 0.72, bladeY - glintLen * 0.72);
      g.moveTo(bladeX - glintLen * 0.42, bladeY - glintLen * 0.42);
      g.lineTo(bladeX + glintLen * 0.42, bladeY + glintLen * 0.42);
      g.stroke();

      // Elongated blade-edge heat sheen slash (no circular target bubble!)
      var slashLen = scale * (0.048 + easeOutCubic(cu) * 0.042);
      var slashW = scale * (0.012 * (1 - cu * 0.65));
      g.beginPath();
      g.moveTo(bladeX - slashLen * 0.65, bladeY + slashLen * 0.72);
      g.quadraticCurveTo(bladeX - slashW, bladeY - slashW, bladeX + slashLen * 0.65, bladeY - slashLen * 0.72);
      g.quadraticCurveTo(bladeX + slashW, bladeY + slashW, bladeX - slashLen * 0.65, bladeY + slashLen * 0.72);
      g.closePath();
      g.fillStyle = pal.mid + (0.72 * (1 - cu)).toFixed(3) + ")";
      g.fill();

      g.restore();
    }
  }

  function drawParticlesAir(g, toScreen, spr) {
    if (activeParticleCount === 0) return;

    for (var i = 0; i < MAX_PARTICLES; i++) {
      var p = particles[i];
      if (!p.active) continue;

      var u = clamp01(p.age / p.life);
      var fade = u < 0.14 ? (u / 0.14) : (1 - (u - 0.14) / 0.86);
      var base = toScreen(p.x, p.y);
      var scale = measureScale(toScreen, p.x, p.y);
      var sx = base[0];
      var sy = base[1] - p.z * scale;

      if (p.kind === 0 || p.kind === 1) {
        // Water or mud droplet oriented along screen velocity
        var pNext = toScreen(p.x + p.vx * 0.03, p.y + p.vy * 0.03);
        var svx = pNext[0] - base[0];
        var svy = (pNext[1] - (p.z + p.vz * 0.03) * scale) - sy;
        var ang = Math.atan2(svy, svx);
        var sz = scale * p.size * (1 - u * 0.25);
        g.save();
        g.translate(sx, sy);
        g.rotate(ang);
        g.globalAlpha = clamp01(p.alpha * fade);
        var arr = p.kind === 1 ? spr.mudDrops : spr.waterDrops;
        g.drawImage(arr[p.variant], -sz * 0.75, -sz * 0.55, sz * 1.5, sz * 1.1);
        g.restore();
      } else if (p.kind === 2) {
        // Thin warm-boot mist wisp
        var msz = scale * p.size * (0.75 + u * 0.85);
        g.save();
        g.translate(sx, sy);
        g.rotate(p.rot);
        g.globalAlpha = clamp01(p.alpha * fade);
        g.drawImage(spr.mist[p.variant], -msz * 0.5, -msz * 0.5, msz, msz);
        g.restore();
      } else if (p.kind === 3) {
        // Rising coal ember spark (warm gold/orange)
        var esz = scale * p.size * (1 - u * 0.5);
        g.save();
        g.globalCompositeOperation = "lighter";
        drawGlow(g, p.variant === 0 ? spr.glowGold : spr.glowOrange, sx, sy, esz * 1.5, p.alpha * fade);
        g.fillStyle = "rgba(255, 244, 198, " + (0.9 * fade).toFixed(3) + ")";
        g.beginPath();
        g.arc(sx, sy, Math.max(0.9, esz * 0.34), 0, Math.PI * 2);
        g.fill();
        g.restore();
      } else if (p.kind === 4) {
        // Sharp Last Step spark needle
        var pn = toScreen(p.x + p.vx * 0.025, p.y + p.vy * 0.025);
        var kvx = pn[0] - base[0];
        var kvy = (pn[1] - (p.z + p.vz * 0.025) * scale) - sy;
        var kang = Math.atan2(kvy, kvx);
        var lenPx = scale * p.size * (1.2 - u * 0.45);
        var hPx = Math.max(2.4, lenPx * 0.24);
        var pal = heatPalette(p.tint);

        g.save();
        g.globalCompositeOperation = "lighter";
        g.translate(sx, sy);
        g.rotate(kang);
        g.globalAlpha = clamp01(p.alpha * fade);
        g.drawImage(spr.spark, -lenPx * 0.7, -hPx * 0.5, lenPx, hPx);
        drawGlow(g, spr[pal.glowKey], lenPx * 0.2, 0, hPx * 1.25, 0.55 * fade);
        g.restore();
      } else if (p.kind === 5) {
        // Dark stone grit chip
        var gsz = Math.max(1.5, scale * p.size);
        g.save();
        g.translate(sx, sy);
        g.rotate(p.rot);
        g.fillStyle = "rgba(72, 76, 86, " + (p.alpha * fade).toFixed(3) + ")";
        g.fillRect(-gsz * 0.5, -gsz * 0.4, gsz, gsz * 0.8);
        g.restore();
      } else if (p.kind === 6) {
        // Blade catch heat mote
        var hpal = heatPalette(p.tint);
        var hsz = scale * p.size * (1 - u * 0.4);
        g.save();
        g.globalCompositeOperation = "lighter";
        drawGlow(g, spr[hpal.glowKey], sx, sy, hsz * 1.6, p.alpha * fade);
        g.restore();
      }
    }
  }

  function drawAir(g, toScreen) {
    var spr = ensureSprites();
    for (var i = 0; i < effects.length; i++) {
      var e = effects[i];
      if (e.type === "coal") drawCoalAir(g, toScreen, e, spr);
      else if (e.type === "last") drawLastAir(g, toScreen, e, spr);
    }
    drawParticlesAir(g, toScreen, spr);
  }

  function draw(g, toScreen) {
    drawFloor(g, toScreen);
    drawAir(g, toScreen);
  }

  function clear() {
    effects.length = 0;
    for (var i = 0; i < MAX_PARTICLES; i++) {
      particles[i].active = false;
    }
    activeParticleCount = 0;
  }

  function count() {
    return effects.length;
  }

  function particleCount() {
    return activeParticleCount;
  }

  var api = {
    flame: function (n) { return ensureSprites().flames[n]; },
    wetStep: wetStep,
    coalTrail: coalTrail,
    lastStep: lastStep,
    anvilSlam: anvilSlam,
    backdraft: backdraft,
    step: step,
    drawFloor: drawFloor,
    drawAir: drawAir,
    draw: draw,
    clear: clear,
    count: count,
    particleCount: particleCount
  };
  return api;
})();
/** Listens to the rules and calls the effects. Water: a ring at every step in it. Fire: laid when the dash is over, ending a little behind him. */
const BOOTS=(()=>{let at=null,from=null,steps=-1,slams=-1,drafts=-1,key='',spot=null;const ts=(x,y)=>[sx(x,y),sy(x,y)];
function watch(){const p=V.p,k=V.zone+'|'+runNo;if(k!==key){key=k;BOOTS_FX.clear();at=[p.x,p.y];from=null;steps=p.steps;slams=p.slams||0;drafts=p.drafts||0;return}
if(p.steps>steps&&spot)BOOTS_FX.lastStep(spot[0],spot[1],p.x,p.y,Math.max(1,Math.min(3,p.stage)));steps=p.steps;
if((p.slams||0)>slams)BOOTS_FX.anvilSlam(p.x,p.y);slams=p.slams||0;
if((p.drafts||0)>drafts)BOOTS_FX.backdraft(spot?spot[0]:p.x,spot?spot[1]:p.y,p.fx,p.fy);drafts=p.drafts||0;
if(p.dash>0){if(!from)from=spot||[p.x,p.y]}else if(from){const dx=p.x-from[0],dy=p.y-from[1],d=Math.hypot(dx,dy);if(p.coalR>0&&d>.12){const q=(d-.07)/d;BOOTS_FX.coalTrail(from[0],from[1],from[0]+dx*q,from[1]+dy*q,p.coalR*2,2.5)}from=null}
spot=[p.x,p.y];
if(p.sure&&!(p.dash>0)&&Math.hypot(p.x-at[0],p.y-at[1])>.15){const mud=(V.mires||[]).some(q=>!(q.dry>0)&&Math.hypot(q.x-p.x,q.y-p.y)<q.r),wet=mud||V.deep||SALT.wet();if(wet)BOOTS_FX.wetStep(p.x,p.y,p.x-at[0],p.y-at[1],mud);at=[p.x,p.y]}
BOOTS_FX.step(DT)}
BOOTS_FX.blade=()=>{const p=V.p;return[sx(p.x,p.y)+(p.fx-p.fy)*S*.09,sy(p.x,p.y)-S*.13+(p.fx+p.fy)*S*.05]};
/** Anvil-Heel: a gold ring fills while he stands, as wide as the slam reaches, and shines when it is ready. Gold and never red: red is danger. */
function anvilRing(){const p=V.p,k=Math.min(1,p.still||0);if(inHub()||k<.15||p.dash>0||p.whirl)return;const x=sx(p.x,p.y),y=sy(p.x,p.y),rx=.38*S*Math.SQRT2,full=k>=1,b=full?.72+.2*Math.sin(T*7):.42;g.save();g.lineCap='round';
g.lineWidth=full?7:5;g.strokeStyle=`rgba(20,12,6,${full?.5:.35})`;g.beginPath();g.ellipse(x,y,rx,rx*.56,0,-Math.PI/2,-Math.PI/2+TAU*k);g.stroke();g.lineWidth=full?3.4:2.2;g.strokeStyle=`rgba(255,206,104,${b})`;g.stroke();
if(full){g.globalCompositeOperation='lighter';for(let i=0;i<4;i++){const a=i*TAU/4+Math.PI/4;g.fillStyle=`rgba(255,190,90,${b*.8})`;g.beginPath();g.arc(x+Math.cos(a)*rx,y+Math.sin(a)*rx*.56,3.4,0,TAU);g.fill()}}g.restore()}
return{watch,floor:()=>{anvilRing();BOOTS_FX.drawFloor(g,ts)},air:()=>BOOTS_FX.drawAir(g,ts)}})();
