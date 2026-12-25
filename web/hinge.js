/* Old Hinge on the page: his chain, the press of salt, the walls of brine and the gate that breaks. The pictures are Gemini's (docs/from_gemini/old_hinge.html),
   fitted to the size of the game. HINGE below listens to the rules in Hinge.kt and starts them. */
const HINGE_FX = (function () {
  "use strict";

  var SQUASH = 0.56;
  var MAX_PARTICLES = 160;
  var MAX_CHAINS = 4;
  var MAX_PRESSES = 4;
  var MAX_WATERS = 2;
  var MAX_GATES = 2;

  // Offscreen sprite caches (no shadowBlur, no ctx.filter, no getImageData)
  var sp = {
    linkFlat: null,
    linkSide: null,
    plankLong: null,
    plankMed: null,
    bandPiece: null,
    foamPuff: null,
    saltGrain: null,
    saltSlab: null,
    waterSpray: null,
    rustSpray: null,
    dustPuff: null,
    waveChunks: [] // 8 unique wave piece sprites for rolling brine
  };
  var baked = false;

  function mk(w, h) {
    var cv = document.createElement("canvas");
    cv.width = w; cv.height = h;
    return cv;
  }

  function bake() {
    if (baked) return;
    baked = true;

    // 1. Twice as big heavy iron chain links (flat & side views with light rim highlight)
    // Flat link
    var lf = mk(32, 18), lfx = lf.getContext("2d");
    lfx.strokeStyle = "#282522";
    lfx.lineWidth = 5.5;
    lfx.beginPath(); lfx.ellipse(16, 9, 13, 6, 0, 0, Math.PI * 2); lfx.stroke();
    lfx.strokeStyle = "#6b6255";
    lfx.lineWidth = 3.2;
    lfx.beginPath(); lfx.ellipse(16, 9, 13, 6, 0, 0, Math.PI * 2); lfx.stroke();
    lfx.strokeStyle = "#b5a896";
    lfx.lineWidth = 1.2;
    lfx.beginPath(); lfx.ellipse(16, 8, 12, 5, 0, 0, Math.PI); lfx.stroke();
    sp.linkFlat = lf;

    // Side link (perpendicular profile)
    var ls = mk(32, 14), lsx = ls.getContext("2d");
    lsx.fillStyle = "#201d1a";
    lsx.fillRect(2, 4, 28, 6);
    lsx.fillStyle = "#5c5449";
    lsx.fillRect(3, 5, 26, 4);
    lsx.fillStyle = "#9c8e7d";
    lsx.fillRect(4, 5, 24, 1.5);
    lsx.fillStyle = "#d4c8b8";
    lsx.fillRect(8, 4, 16, 1);
    sp.linkSide = ls;

    // 2. Longer wooden planks with splintered ends & wood grain
    // Long plank
    var pl = mk(74, 16), plx = pl.getContext("2d");
    plx.fillStyle = "#4a301a";
    plx.beginPath();
    plx.moveTo(2, 2); plx.lineTo(70, 1); plx.lineTo(73, 5); plx.lineTo(71, 9);
    plx.lineTo(73, 13); plx.lineTo(69, 15); plx.lineTo(2, 14); plx.lineTo(0, 8);
    plx.closePath(); plx.fill();
    plx.strokeStyle = "#1a1008"; plx.lineWidth = 1.5; plx.stroke();
    plx.fillStyle = "rgba(102,68,38,0.75)";
    plx.fillRect(4, 3, 64, 4);
    plx.fillStyle = "rgba(138,98,62,0.45)";
    plx.fillRect(6, 4, 58, 1.5);
    plx.fillRect(12, 9, 48, 1.2);
    sp.plankLong = pl;

    // Medium plank
    var pm = mk(48, 12), pmx = pm.getContext("2d");
    pmx.fillStyle = "#54371e";
    pmx.beginPath();
    pmx.moveTo(1, 1); pmx.lineTo(44, 1); pmx.lineTo(46, 5); pmx.lineTo(45, 11);
    pmx.lineTo(2, 10); pmx.lineTo(0, 6);
    pmx.closePath(); pmx.fill();
    pmx.strokeStyle = "#1f140a"; pmx.lineWidth = 1.2; pmx.stroke();
    pmx.fillStyle = "rgba(118,78,44,0.6)";
    pmx.fillRect(3, 3, 40, 2);
    sp.plankMed = pm;

    // Iron band piece
    var bp = mk(36, 10), bpx = bp.getContext("2d");
    bpx.fillStyle = "#2b2e32";
    bpx.fillRect(1, 1, 34, 8);
    bpx.fillStyle = "#585f66";
    bpx.fillRect(2, 2, 32, 2);
    bpx.strokeStyle = "#16181a"; bpx.lineWidth = 1.2; bpx.strokeRect(1, 1, 34, 8);
    bpx.fillStyle = "#808a94"; bpx.fillRect(6, 2, 3, 2); bpx.fillRect(26, 2, 3, 2);
    sp.bandPiece = bp;

    // 3. Salt slab chunk
    var ss = mk(26, 18), ssx = ss.getContext("2d");
    ssx.fillStyle = "#d0d8dc";
    ssx.beginPath();
    ssx.moveTo(4, 2); ssx.lineTo(21, 1); ssx.lineTo(24, 7); ssx.lineTo(19, 16);
    ssx.lineTo(5, 15); ssx.lineTo(1, 8);
    ssx.closePath(); ssx.fill();
    ssx.fillStyle = "#ffffff";
    ssx.beginPath();
    ssx.moveTo(5, 3); ssx.lineTo(19, 2); ssx.lineTo(20, 7); ssx.lineTo(15, 12);
    ssx.lineTo(5, 11);
    ssx.closePath(); ssx.fill();
    ssx.strokeStyle = "#809299"; ssx.lineWidth = 1.4; ssx.stroke();
    sp.saltSlab = ss;

    // Particles
    var fc = mk(26, 26), fx = fc.getContext("2d");
    var fg = fx.createRadialGradient(13, 13, 1, 13, 13, 12);
    fg.addColorStop(0, "rgba(255,255,255,0.92)");
    fg.addColorStop(0.45, "rgba(195,242,248,0.6)");
    fg.addColorStop(1, "rgba(195,242,248,0)");
    fx.fillStyle = fg; fx.fillRect(0, 0, 26, 26);
    sp.foamPuff = fc;

    var sc = mk(10, 10), sx = sc.getContext("2d");
    sx.fillStyle = "#ffffff"; sx.fillRect(2, 2, 6, 6);
    sp.saltGrain = sc;

    var wc = mk(14, 14), wx = wc.getContext("2d");
    var wg = wx.createRadialGradient(7, 7, 1, 7, 7, 6);
    wg.addColorStop(0, "rgba(110,225,240,0.9)");
    wg.addColorStop(0.6, "rgba(62,176,192,0.4)");
    wg.addColorStop(1, "rgba(62,176,192,0)");
    wx.fillStyle = wg; wx.fillRect(0, 0, 14, 14);
    sp.waterSpray = wc;

    var rc = mk(12, 12), rx = rc.getContext("2d");
    rx.fillStyle = "#8e5d38"; rx.beginPath(); rx.arc(6, 6, 4.5, 0, Math.PI * 2); rx.fill();
    sp.rustSpray = rc;

    var dc = mk(28, 28), dx = dc.getContext("2d");
    var dg = dx.createRadialGradient(14, 14, 2, 14, 14, 13);
    dg.addColorStop(0, "rgba(145,130,115,0.45)");
    dg.addColorStop(1, "rgba(145,130,115,0)");
    dx.fillStyle = dg; dx.fillRect(0, 0, 28, 28);
    sp.dustPuff = dc;

    // 4. 8 Unique wave piece sprites with dark teal foot, lighter turquoise body, see-through streaks, leaning crest, thick uneven foam
    for (var w = 0; w < 8; w++) {
      var wc = mk(48, 52), wx = wc.getContext("2d");
      var waveH = 34 + Math.sin(w * 1.6) * 7;
      var lean = 5 + (w % 3) * 2;

      // Dark teal foot
      var fG = wx.createLinearGradient(0, 50, 0, 50 - waveH * 0.4);
      fG.addColorStop(0, "rgba(12,38,44,0.92)");
      fG.addColorStop(1, "rgba(24,68,78,0.85)");
      wx.fillStyle = fG;
      wx.beginPath();
      wx.moveTo(0, 50); wx.lineTo(48, 50);
      wx.lineTo(48 - lean * 0.4, 50 - waveH * 0.4); wx.lineTo(0 - lean * 0.4, 50 - waveH * 0.4);
      wx.closePath(); wx.fill();

      // Lighter turquoise body with streaks
      var bG = wx.createLinearGradient(0, 50 - waveH * 0.3, 0, 50 - waveH * 0.85);
      bG.addColorStop(0, "rgba(32,122,138,0.85)");
      bG.addColorStop(0.5, "rgba(68,188,206,0.78)");
      bG.addColorStop(1, "rgba(140,230,242,0.88)");
      wx.fillStyle = bG;
      wx.beginPath();
      wx.moveTo(0 - lean * 0.3, 50 - waveH * 0.3); wx.lineTo(48 - lean * 0.3, 50 - waveH * 0.3);
      wx.lineTo(48 - lean, 50 - waveH); wx.lineTo(0 - lean, 50 - waveH);
      wx.closePath(); wx.fill();

      // See-through streak highlights
      wx.strokeStyle = "rgba(180,245,255,0.45)"; wx.lineWidth = 1.4;
      for (var s = 0; s < 4; s++) {
        var sx = s * 11 + 4;
        wx.beginPath(); wx.moveTo(sx, 50 - waveH * 0.2); wx.lineTo(sx - lean * 0.8, 50 - waveH * 0.85); wx.stroke();
      }

      // Thick uneven curled foam crest leaning forward
      wx.fillStyle = "#ffffff";
      wx.beginPath();
      for (var f = 0; f <= 48; f += 6) {
        var bump = Math.sin(f * 0.8 + w) * 3.5;
        wx.arc(f - lean, 50 - waveH + bump, 4.5 + Math.abs(bump) * 0.4, 0, Math.PI * 2);
      }
      wx.fill();

      // Spray flecks
      wx.fillStyle = "rgba(210,245,252,0.88)";
      wx.beginPath();
      for (var fl = 0; fl < 6; fl++) {
        wx.arc(fl * 8 + 3 - lean, 50 - waveH - 3 + Math.sin(fl) * 2, 1.8, 0, Math.PI * 2);
      }
      wx.fill();

      // the foot melts into the water on the floor
      var cut = wx.createLinearGradient(0, 51, 0, 28); cut.addColorStop(0, "rgba(0,0,0,1)"); cut.addColorStop(1, "rgba(0,0,0,0)");
      wx.globalCompositeOperation = "destination-out"; wx.fillStyle = cut; wx.fillRect(0, 26, 48, 26);
      sp.waveChunks.push(wc);
    }
  }

  // Fixed particle pool (max 160 alive)
  var parts = new Array(MAX_PARTICLES);
  var pCur = 0;
  for (var i = 0; i < MAX_PARTICLES; i++) {
    parts[i] = {
      active: false, x: 0, y: 0, z: 0,
      vx: 0, vy: 0, vz: 0,
      t: 0, dur: 1, rot: 0, vrot: 0,
      kind: 0, size: 1
    };
  }

  function spawnPart(x, y, z, vx, vy, vz, dur, kind, size) {
    var p = parts[pCur];
    pCur = (pCur + 1) % MAX_PARTICLES;
    p.active = true;
    p.x = x; p.y = y; p.z = z;
    p.vx = vx; p.vy = vy; p.vz = vz;
    p.t = 0; p.dur = dur;
    p.rot = (Math.random() - 0.5) * 4;
    p.vrot = (Math.random() - 0.5) * 5;
    p.kind = kind; p.size = size || 1;
  }

  // Fixed effect pools
  var chains = [];
  for (var ci = 0; ci < MAX_CHAINS; ci++) {
    chains.push({ active: false, x: 0, y: 0, angle: 0, length: 1, t: 0, blowFired: false });
  }
  var cCur = 0;

  var presses = [];
  for (var pi = 0; pi < MAX_PRESSES; pi++) {
    presses.push({ active: false, x: 0, y: 0, angle: 0, t: 0, blowFired: false, saltAcc: 0 });
  }
  var prCur = 0;

  var waters = [];
  for (var wi = 0; wi < MAX_WATERS; wi++) {
    waters.push({ active: false, angle: 0, gaps: [0, 0.3, -0.25], t: 0, waveSlices: [] });
  }
  var wCur = 0;

  // API Methods
  function chain(x, y, angle, length) {
    bake();
    var c = chains[cCur];
    cCur = (cCur + 1) % MAX_CHAINS;
    c.active = true;
    c.x = x; c.y = y;
    c.angle = angle || 0;
    c.length = length || 1.35;
    c.t = 0; c.blowFired = false; return c;
  }

  function press(x, y, angle) {
    bake();
    var p = presses[prCur];
    prCur = (prCur + 1) % MAX_PRESSES;
    p.active = true;
    p.x = x; p.y = y;
    p.angle = angle || 0;
    p.t = 0; p.blowFired = false; p.saltAcc = 0; return p;
  }

  function water(x, y, scale, angle, gaps) {
    bake();
    var w = waters[wCur];
    wCur = (wCur + 1) % MAX_WATERS;
    w.active = true;
    w.angle = angle || 0;
    w.gaps = gaps && gaps.length === 3 ? gaps.slice() : [-0.32, 0.25, -0.05];
    w.t = 0; w.x = x; w.y = y; w.s = scale; return w;
  }

  function gate(x, y, few) {
    bake();
    // Oak planks & iron bands burst outwards for 1.2s, lie on floor for 3s, fade (total 4.2s)
    for (var i = 0; i < (few ? 4 : 12); i++) {
      var a = (i / (few ? 4 : 12)) * Math.PI * 2 + (Math.random() - 0.5) * 0.35;
      var spd = 0.8 + Math.random() * 0.7;
      spawnPart(
        x, y, 0.22,
        Math.cos(a) * spd, Math.sin(a) * spd, 0.5 + Math.random() * 0.5,
        4.2, i % 3 === 0 ? 4 : (i % 2 === 0 ? 3 : 6), 0.85 + Math.random() * 0.4
      );
    }
    // Wood splinters, rust and dust
    for (var s = 0; s < (few ? 6 : 14); s++) {
      var sa = Math.random() * Math.PI * 2;
      spawnPart(x, y, 0.15, Math.cos(sa) * 1.1, Math.sin(sa) * 1.1, 0.4 + Math.random() * 0.35, 0.8, 1, 1);
      spawnPart(x, y, 0.18, Math.cos(sa) * 0.6, Math.sin(sa) * 0.6, 0.3 + Math.random() * 0.3, 0.65, 7, 1);
    }
  }

  function step(dt) {
    var st = dt > 0.05 ? 0.05 : (dt < 0 ? 0 : dt);

    // Chain Draw (0.9s warn, 0.15s blow, 0.5s end -> total 1.55s)
    for (var i = 0; i < MAX_CHAINS; i++) {
      var c = chains[i];
      if (!c.active) continue;
      c.t += st;
      if (c.t >= 0.9 && !c.blowFired) {
        c.blowFired = true;
        var cos = Math.cos(c.angle), sin = Math.sin(c.angle);
        for (var k = 0; k < 15; k++) {
          var dist = (k / 15) * c.length;
          spawnPart(
            c.x + cos * dist, c.y + sin * dist, 0.05,
            (Math.random() - 0.5) * 0.7, (Math.random() - 0.5) * 0.7, 0.4 + Math.random() * 0.4,
            0.55, k % 2 === 0 ? 0 : 1, 1.2
          );
        }
      }
      if (c.t >= 1.55) c.active = false;
    }

    // Salt Press (1.1s warn, 0.12s blow, 1.2s end -> total 2.42s)
    for (var j = 0; j < MAX_PRESSES; j++) {
      var p = presses[j];
      if (!p.active) continue;
      p.t += st;
      if (p.t < 1.1) {
        p.saltAcc += st * 16;
        while (p.saltAcc >= 1) {
          p.saltAcc -= 1;
          var a = p.angle + (Math.random() - 0.5) * 1.7;
          var r = Math.random() * 0.9;
          spawnPart(p.x + Math.cos(a) * r, p.y + Math.sin(a) * r, 0.55, 0, 0, -0.9, 0.55, 2, 1);
        }
      }
      if (p.t >= 1.1 && !p.blowFired) {
        p.blowFired = true;
        // 8 to 12 flat salt slabs that jump up, tilt and land
        for (var sl = 0; sl < 11; sl++) {
          var sa = p.angle + (sl / 11 - 0.5) * 1.6;
          var sr = 0.2 + Math.random() * 0.65;
          spawnPart(
            p.x + Math.cos(sa) * sr, p.y + Math.sin(sa) * sr, 0.05,
            Math.cos(sa) * 0.45, Math.sin(sa) * 0.45, 0.55 + Math.random() * 0.35,
            1.2, 5, 0.9 + Math.random() * 0.35
          );
        }
        // Salt granules & spray
        for (var s = 0; s < 15; s++) {
          var sa = p.angle + (Math.random() - 0.5) * 1.7;
          var sr = 0.15 + Math.random() * 0.75;
          spawnPart(
            p.x + Math.cos(sa) * sr, p.y + Math.sin(sa) * sr, 0.04,
            Math.cos(sa) * 0.6, Math.sin(sa) * 0.6, 0.4 + Math.random() * 0.4,
            0.7, 2, 1.2
          );
        }
      }
      if (p.t >= 2.42) p.active = false;
    }

    // High Water (1.6s warn, 1.8s blow, 1.0s end -> total 4.4s)
    for (var w = 0; w < MAX_WATERS; w++) {
      var wt = waters[w];
      if (!wt.active) continue;
      wt.t += st;
      if (wt.t >= 4.4) wt.active = false;
    }

    // Update Particles
    var alive = 0;
    for (var k = 0; k < MAX_PARTICLES; k++) {
      var pt = parts[k];
      if (!pt.active) continue;
      pt.t += st;
      if (pt.t >= pt.dur) { pt.active = false; continue; }
      alive++;

      // Gate planks, bands, & salt slabs settle on the ground
      if ((pt.kind === 3 || pt.kind === 4 || pt.kind === 5 || pt.kind === 6) && pt.t >= 1.15) {
        pt.vx = 0; pt.vy = 0; pt.vz = 0; pt.z = 0; pt.vrot = 0;
        continue;
      }

      pt.x += pt.vx * st;
      pt.y += pt.vy * st;
      pt.z += pt.vz * st;
      pt.vz -= 2.4 * st;
      if (pt.z < 0) {
        pt.z = 0;
        pt.vz *= -0.22;
        pt.vx *= 0.55;
        pt.vy *= 0.55;
      }
      pt.rot += pt.vrot * st;
    }
    return alive;
  }

  /** part 1 lies on the floor, part 2 stands over it. U is how large a picture of his is on this screen. */
  function draw(g, toScreen, part, U) {
    bake();
    g.save();

    if (part === 1) {
    // 1. CHAIN DRAW
    for (var i = 0; i < MAX_CHAINS; i++) {
      var c = chains[i];
      if (!c.active) continue;
      var cos = Math.cos(c.angle), sin = Math.sin(c.angle);
      var perpX = -sin, perpY = cos;
      var ex = c.x + cos * c.length;
      var ey = c.y + sin * c.length;
      var p0 = toScreen(c.x, c.y);
      var p1 = toScreen(ex, ey);

      var isWarn = c.t < 0.9;
      var isBlow = c.t >= 0.9 && c.t < 1.05;
      var endU = c.t > 1.05 ? (c.t - 1.05) / 0.5 : 0;

      // Exact straight danger lane on floor during warning (red-orange band with light edge)
      if (false) {
        var wu = c.t / 0.9;
        var halfW = 0.11;
        var c0 = toScreen(c.x + perpX * halfW, c.y + perpY * halfW);
        var c1 = toScreen(ex + perpX * halfW, ey + perpY * halfW);
        var c2 = toScreen(ex - perpX * halfW, ey - perpY * halfW);
        var c3 = toScreen(c.x - perpX * halfW, c.y - perpY * halfW);

        // Core dangerous red-orange band
        g.fillStyle = "rgba(225,58,22," + (0.24 + wu * 0.32).toFixed(2) + ")";
        g.beginPath();
        g.moveTo(c0[0], c0[1]); g.lineTo(c1[0], c1[1]);
        g.lineTo(c2[0], c2[1]); g.lineTo(c3[0], c3[1]);
        g.closePath(); g.fill();

        // Light warning edges
        g.strokeStyle = "rgba(255,190,120," + (0.65 + wu * 0.35).toFixed(2) + ")";
        g.lineWidth = 2.4;
        g.beginPath(); g.moveTo(c0[0], c0[1]); g.lineTo(c1[0], c1[1]); g.stroke();
        g.beginPath(); g.moveTo(c3[0], c3[1]); g.lineTo(c2[0], c2[1]); g.stroke();
      }

      // Chains about twice as big, alternating flat and side links, light iron edge
      var reach = isWarn ? (c.t / 0.9) : (isBlow ? 1.0 : (1 - endU * 0.65));
      var links = Math.max(6, Math.round(c.length / 0.075));
      for (var l = 0; l <= links; l++) {
        var u = l / links;
        if (u > reach) continue;
        var slack = isBlow ? 0 : (isWarn ? Math.sin(u * Math.PI) * (1 - u) * 0.05 : Math.sin(u * Math.PI) * 0.08 * endU);
        var lx = c.x + cos * (c.length * u) + perpX * slack;
        var ly = c.y + sin * (c.length * u) + perpY * slack;
        var spXY = toScreen(lx, ly);

        g.save();
        g.translate(spXY[0], spXY[1]);
        g.rotate(Math.atan2(p1[1] - p0[1], p1[0] - p0[0]));
        var spr = (l % 2 === 0) ? sp.linkFlat : sp.linkSide;
        g.drawImage(spr, -16 * U, -9 * U, 32 * U, 18 * U);
        g.restore();

        // Fluttering strip of yellow cloth going taut
        if (l === links >> 1) {
          var clothU = isWarn ? Math.sin(c.t * 18 + u * 4) * (1 - u * 0.5) : 0;
          g.save();
          g.translate(spXY[0], spXY[1]);
          g.rotate(Math.atan2(p1[1] - p0[1], p1[0] - p0[0]) + (isBlow ? 0 : 0.6 + clothU * 0.4));
          g.scale(U, U); g.fillStyle = "#cca032";
          g.beginPath();
          g.moveTo(0, 0); g.lineTo(24, -3); g.lineTo(26, 3); g.lineTo(12, 5); g.lineTo(25, 8); g.lineTo(2, 6);
          g.closePath(); g.fill();
          g.strokeStyle = "#e8c258"; g.lineWidth = 1.2; g.stroke();
          g.restore();
        }
      }
    }

    // 2. SALT PRESS
    for (var j = 0; j < MAX_PRESSES; j++) {
      var p = presses[j];
      if (!p.active) continue;
      var rad = 0.9, halfA = 0.9;
      var pWarn = p.t < 1.1;
      var pBlow = p.t >= 1.1 && p.t < 1.22;
      var pEnd = p.t >= 1.22;
      var fillR = pWarn ? rad * (p.t / 1.1) : rad;
      var alpha = pEnd ? Math.max(0, 1 - (p.t - 1.22) / 1.2) : 1;

      // Floor warning: red-orange crescent with light edge
      if (false) {
        g.beginPath();
        var ctr = toScreen(p.x, p.y);
        g.moveTo(ctr[0], ctr[1]);
        for (var s = -12; s <= 12; s++) {
          var ang = p.angle + (s / 12) * halfA;
          var pt = toScreen(p.x + Math.cos(ang) * fillR, p.y + Math.sin(ang) * fillR);
          g.lineTo(pt[0], pt[1]);
        }
        g.closePath();
        g.fillStyle = "rgba(225,58,22," + (0.2 + (p.t / 1.1) * 0.28).toFixed(2) + ")";
        g.fill();
        g.strokeStyle = "rgba(255,190,110," + (0.55 + (p.t / 1.1) * 0.45).toFixed(2) + ")";
        g.lineWidth = 2.4;
        g.stroke();
      }

      // White flash (max 0.08 s)
      if (pBlow && p.t - 1.1 <= 0.08) {
        g.fillStyle = "rgba(255,255,255,0.72)";
        g.beginPath();
        var ctr = toScreen(p.x, p.y);
        g.moveTo(ctr[0], ctr[1]);
        for (var s = -12; s <= 12; s++) {
          var ang = p.angle + (s / 12) * halfA;
          var pt = toScreen(p.x + Math.cos(ang) * rad, p.y + Math.sin(ang) * rad);
          g.lineTo(pt[0], pt[1]);
        }
        g.closePath(); g.fill();
      }

      // Jagged branched cracks with dark center & white salt edges, stone visible between
      if (!pWarn && p.t - 1.1 > 0.08) {
        var ctr = toScreen(p.x, p.y);
        g.save();
        for (var cr = -3; cr <= 3; cr++) {
          var ca = p.angle + cr * 0.25;
          var segments = 4;
          var cx = p.x, cy = p.y;

          g.strokeStyle = "rgba(255,255,255," + (alpha * 0.88).toFixed(2) + ")";
          g.lineWidth = 3.6;
          g.beginPath();
          g.moveTo(ctr[0], ctr[1]);

          var segPts = [];
          segPts.push(ctr);

          for (var seg = 1; seg <= segments; seg++) {
            var sDist = (seg / segments) * rad * (0.8 + Math.abs(cr) * 0.07);
            var jitterA = ca + (Math.sin(cr * 2 + seg) * 0.14);
            var jx = p.x + Math.cos(jitterA) * sDist;
            var jy = p.y + Math.sin(jitterA) * sDist;
            var jpt = toScreen(jx, jy);
            g.lineTo(jpt[0], jpt[1]);
            segPts.push(jpt);

            // Small side branches
            if (seg === 2 || seg === 3) {
              var bra = jitterA + (seg === 2 ? 0.38 : -0.38);
              var brPt = toScreen(jx + Math.cos(bra) * 0.16, jy + Math.sin(bra) * 0.16);
              g.moveTo(jpt[0], jpt[1]); g.lineTo(brPt[0], brPt[1]);
              g.moveTo(jpt[0], jpt[1]);
            }
          }
          g.stroke();

          // Dark core fissure inside the salt edges
          g.strokeStyle = "rgba(20,16,12," + (alpha * 0.95).toFixed(2) + ")";
          g.lineWidth = 1.4;
          g.beginPath();
          g.moveTo(segPts[0][0], segPts[0][1]);
          for (var spIdx = 1; spIdx < segPts.length; spIdx++) {
            g.lineTo(segPts[spIdx][0], segPts[spIdx][1]);
          }
          g.stroke();
        }
        g.restore();
      }
    }

    }
    // 3. HIGH WATER
    for (var w = 0; w < MAX_WATERS; w++) {
      var wt = waters[w];
      if (!wt.active) continue;
      var wts = function (x, y) { return toScreen(wt.x + x * wt.s, wt.y + y * wt.s); };
      var wCos = Math.cos(wt.angle), wSin = Math.sin(wt.angle);
      var wPerpX = -wSin, wPerpY = wCos;
      var wWarn = wt.t < 1.6;
      var wBlow = wt.t >= 1.6 && wt.t < 3.4;
      var wEnd = wt.t >= 3.4;

      for (var lane = 0; lane < 3; lane++) {
        var gapC = wt.gaps[lane];
        var gapHalf = 0.175; // exact 0.35 wide gap

        if (wWarn && part === 1) {
          if (lane === 0) { // the way through the first wall
            var q = [[-1.05, gapC - gapHalf], [1.05, gapC - gapHalf], [1.05, gapC + gapHalf], [-1.05, gapC + gapHalf]].map(function (v) { return wts(wCos * v[0] + wPerpX * v[1], wSin * v[0] + wPerpY * v[1]); });
            g.fillStyle = "rgba(190,240,250,0.16)"; g.beginPath(); q.forEach(function (v, n) { g[n ? "lineTo" : "moveTo"](v[0], v[1]); }); g.closePath(); g.fill();
          }
          // Warning: red-orange band with light edge on floor, gap completely clear
          var wu = wt.t / 1.6;
          var baseD = -0.95 + lane * 0.14;
          var bandHalf = 0.055;

          var drawBand = function (pMin, pMax) {
            var c0 = wts(wCos * (baseD - bandHalf) + wPerpX * pMin, wSin * (baseD - bandHalf) + wPerpY * pMin);
            var c1 = wts(wCos * (baseD + bandHalf) + wPerpX * pMin, wSin * (baseD + bandHalf) + wPerpY * pMin);
            var c2 = wts(wCos * (baseD + bandHalf) + wPerpX * pMax, wSin * (baseD + bandHalf) + wPerpY * pMax);
            var c3 = wts(wCos * (baseD - bandHalf) + wPerpX * pMax, wSin * (baseD - bandHalf) + wPerpY * pMax);

            g.fillStyle = "rgba(225,58,22," + (0.18 + wu * 0.32).toFixed(2) + ")";
            g.beginPath();
            g.moveTo(c0[0], c0[1]); g.lineTo(c1[0], c1[1]);
            g.lineTo(c2[0], c2[1]); g.lineTo(c3[0], c3[1]);
            g.closePath(); g.fill();

            g.strokeStyle = "rgba(255,190,110," + (0.55 + wu * 0.4).toFixed(2) + ")";
            g.lineWidth = 1.8;
            g.beginPath(); g.moveTo(c0[0], c0[1]); g.lineTo(c3[0], c3[1]); g.stroke();
            g.beginPath(); g.moveTo(c1[0], c1[1]); g.lineTo(c2[0], c2[1]); g.stroke();
          };

          drawBand(-1.15, gapC - gapHalf);
          drawBand(gapC + gapHalf, 1.15);

          // Thin foam guide lines on top of warning bands
          g.strokeStyle = "rgba(220,248,252,0.65)";
          g.lineWidth = 1.6;
          var l0 = wts(wCos * baseD - wPerpX * 1.15, wSin * baseD - wPerpY * 1.15);
          var l1 = wts(wCos * baseD + wPerpX * (gapC - gapHalf), wSin * baseD + wPerpY * (gapC - gapHalf));
          var r0 = wts(wCos * baseD + wPerpX * (gapC + gapHalf), wSin * baseD + wPerpY * (gapC + gapHalf));
          var r1 = wts(wCos * baseD + wPerpX * 1.15, wSin * baseD + wPerpY * 1.15);
          g.beginPath(); g.moveTo(l0[0], l0[1]); g.lineTo(l1[0], l1[1]); g.stroke();
          g.beginPath(); g.moveTo(r0[0], r0[1]); g.lineTo(r1[0], r1[1]); g.stroke();

        } else if (wBlow && part === 2) {
          var bt = wt.t - 1.6 - lane * 0.42;
          if (bt < 0 || bt > 1.0) continue;
          var prog = -1.1 + bt * 2.2;

          // Rolling wave segments with sloped ends, spray, foam crest, trailing foam
          var drawRollingWave = function (pMin, pMax) {
            var stepDist = 0.05;
            var totalSteps = Math.ceil((pMax - pMin) / stepDist);
            if (totalSteps < 2) return;

            g.save();
            for (var s = 0; s <= totalSteps; s++) {
              var u = s / totalSteps;
              var curP = pMin + u * (pMax - pMin);
              var waveX = wCos * prog + wPerpX * curP;
              var waveY = wSin * prog + wPerpY * curP;
              var sc = wts(waveX, waveY);

              // Sloped edges on ends adjacent to the gap
              var slopeFactor = 1.0;
              if (s < 5) slopeFactor = s / 5;
              if (s > totalSteps - 5) slopeFactor = (totalSteps - s) / 5;

              var chunkIdx = (lane * 3 + s) % 8;
              var chunk = sp.waveChunks[chunkIdx];
              var chW = 48 * U * (0.8 + slopeFactor * 0.35);
              var chH = 52 * U * (0.8 + slopeFactor * 0.35);

              // Trailing foam behind on the floor
              if (s % 2 === 0) {
                var trailX = wCos * (prog - 0.12) + wPerpX * curP;
                var trailY = wSin * (prog - 0.12) + wPerpY * curP;
                var tSc = wts(trailX, trailY);
                g.globalAlpha = 0.55;
                g.drawImage(sp.foamPuff, tSc[0] - 16 * U, tSc[1] - 9 * U, 32 * U, 18 * U);
              }

              g.globalAlpha = 0.92;
              g.drawImage(chunk, sc[0] - chW * 0.5, sc[1] - chH + 5 * U, chW, chH);

              // Spray particles at the sloped gap ends
              if (s === 0 || s === totalSteps) {
                g.drawImage(sp.waterSpray, sc[0] - 8 * U, sc[1] - 12 * U, 16 * U, 16 * U);
              }
            }
            g.restore();
          };

          drawRollingWave(-1.15, gapC - gapHalf);
          drawRollingWave(gapC + gapHalf, 1.15);
        }
      }
    }

    // 4. POOLED PARTICLES
    for (var k = 0; k < MAX_PARTICLES; k++) {
      var pt = parts[k];
      if (!pt.active || ((pt.z < 0.01 && pt.kind > 2 && pt.kind < 7) ? 1 : 2) !== part) continue; // what has landed lies under his feet
      var sc = toScreen(pt.x, pt.y);
      var sy = sc[1] - pt.z * 190 * U;
      var fade = (pt.kind === 3 || pt.kind === 4 || pt.kind === 5 || pt.kind === 6)
        ? (pt.t > 3.2 ? 1 - (pt.t - 3.2) / 1.0 : 1)
        : (1 - pt.t / pt.dur);

      g.globalAlpha = Math.max(0, fade);

      // Soft shadow under airborne pieces
      if (pt.z > 0.02) {
        g.fillStyle = "rgba(0,0,0," + (fade * 0.35 * Math.max(0, 1 - pt.z * 2)).toFixed(2) + ")";
        g.beginPath();
        g.ellipse(sc[0], sc[1], 14 * U * pt.size, 14 * U * pt.size * SQUASH, 0, 0, Math.PI * 2);
        g.fill();
      }

      if (pt.kind === 0) g.drawImage(sp.waterSpray, sc[0] - 6 * U, sy - 6 * U, 12 * U, 12 * U);
      else if (pt.kind === 1) g.drawImage(sp.rustSpray, sc[0] - 5 * U, sy - 5 * U, 10 * U, 10 * U);
      else if (pt.kind === 2) g.drawImage(sp.saltGrain, sc[0] - 4 * pt.size, sy - 4 * pt.size, 8 * pt.size, 8 * pt.size);
      else if (pt.kind === 3) {
        g.save(); g.translate(sc[0], sy); g.rotate(pt.rot); g.scale(U, U);
        g.drawImage(sp.plankLong, -37 * pt.size, -8 * pt.size, 74 * pt.size, 16 * pt.size);
        g.restore();
      } else if (pt.kind === 4) {
        g.save(); g.translate(sc[0], sy); g.rotate(pt.rot); g.scale(U, U);
        g.drawImage(sp.plankMed, -24 * pt.size, -6 * pt.size, 48 * pt.size, 12 * pt.size);
        g.restore();
      } else if (pt.kind === 5) {
        g.save(); g.translate(sc[0], sy); g.rotate(pt.rot); g.scale(U, U);
        g.drawImage(sp.saltSlab, -13 * pt.size, -9 * pt.size, 26 * pt.size, 18 * pt.size);
        g.restore();
      } else if (pt.kind === 6) {
        g.save(); g.translate(sc[0], sy); g.rotate(pt.rot); g.scale(U, U);
        g.drawImage(sp.bandPiece, -18 * pt.size, -5 * pt.size, 36 * pt.size, 10 * pt.size);
        g.restore();
      } else if (pt.kind === 7) {
        g.drawImage(sp.dustPuff, sc[0] - 14 * U, sy - 14 * U, 28 * U, 28 * U);
      }
    }

    g.restore();
  }

    function clear() { [chains, presses, waters, parts].forEach(function (l) { l.forEach(function (q) { q.active = false; }); }); }
  return { chain: chain, press: press, water: water, gate: gate, step: step, draw: draw, clear: clear };
})();

const HINGE=(()=>{let key='',o=null,ch=null,pr=null,wa=null;const boss=()=>V&&V.zone==='EMPTY_SLUICE'?V.enemies.find(e=>e.type==='BOSS'):null,say=(...a)=>VOICES.say(...a),ts=(x,y)=>[sx(x,y),sy(x,y)];
function watch(){if(!V||V.zone!=='EMPTY_SLUICE'){if(key){key='';HINGE_FX.clear()}return}if(key!==V.zone+runNo){key=V.zone+runNo;o=ch=pr=wa=null;HINGE_FX.clear()}
const e=boss();if(e&&!e.sleep){const tel=e.tel>0,starts=tel&&!(o&&o.tel);if(starts&&e.move==='HOOK'){ch=HINGE_FX.chain(e.x,e.y,e.telA,e.telLen);say('hinge_chain',1,.3)}if(starts&&e.move==='PRESS')pr=HINGE_FX.press(e.x,e.y,e.telA);
if(tel&&ch&&e.move==='HOOK'){ch.x=e.x;ch.y=e.y;ch.angle=e.telA;ch.length=e.telLen}if(tel&&pr&&e.move==='PRESS'){pr.x=e.x;pr.y=e.y;pr.angle=e.telA}
// knocked down in the middle of it: nothing comes
if(!tel&&o&&o.tel&&e.stun>0){if(ch&&ch.t<.85)ch.active=false;if(pr&&pr.t<1.05)pr.active=false}
if(o&&o.shell&&!e.shell){HINGE_FX.gate(e.x,e.y,e.phase<2);say(e.phase<2?'boar_salt_break':'hinge_gate_break',1.1,.3)}if(o&&!o.shell&&e.shell)say('hinge_chain',.6,.3);
o={tel,shell:e.shell}}
const w=V.walls;if(w){if(!wa){wa=HINGE_FX.water(w.x,w.y,w.scale,w.a,w.gaps);say('hinge_flood',1.1,1)}wa.t=w.t}else if(wa){wa.active=false;wa=null}
HINGE_FX.step(DT);if(w&&wa)wa.t=w.t}
const draw=n=>{if(key)HINGE_FX.draw(g,ts,n,S/190)};
return{watch,boss,floor:()=>draw(1),above:()=>draw(2),card:{name:'Old Hinge',say:'His gate is his shell. An orange or white quench cracks it.'}}})();
