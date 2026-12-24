// Shockwave and Brinehook. The stone, the chain and the glow are made by Gemini (docs/from_gemini/shockwave_hook.html), here they follow the camera and the rules.
const ABILITIES=(function () {
  "use strict";

  var SQUASH = 0.56;

  // Floor (x, y) -> Screen (sx, sy)
  // Exact spec: sx = (x - y) * S, sy = (x + y) * S * 0.56
  function floorToScreenX(x, y) { return sx(x, y); }
  function floorToScreenY(x, y) { return sy(x, y); }

  // Heat palette: 0=cold steel, 1=red, 2=orange, 3=white (larger)
  var HEAT = [
    { name: "cold",   rgb: "150,165,180", core: "#d8e0e8", glowAlpha: 0.45, scale: 1.00 },
    { name: "red",    rgb: "225,62,48",   core: "#ff8575", glowAlpha: 0.65, scale: 1.00 },
    { name: "orange", rgb: "245,140,42",  core: "#ffd085", glowAlpha: 0.80, scale: 1.00 },
    { name: "white",  rgb: "255,244,200", core: "#ffffff", glowAlpha: 0.95, scale: 1.00 }
  ];

  // Offscreen sprite caches (baked once; zero gradients/shadowBlur/filters per frame)
  var sp = {
    glow: new Array(4),
    crack: new Array(4),
    slab: new Array(4),
    flash: new Array(4)
  };
  var baked = false;

  function makeCanvas(w, h) {
    var cv = document.createElement("canvas");
    cv.width = w;
    cv.height = h;
    return cv;
  }

  function bakeSprites() {
    if (baked) return;
    baked = true;

    var blob = function (rgb) { var c = makeCanvas(64, 64), x = c.getContext("2d"), q = x.createRadialGradient(32, 32, 0, 32, 32, 31); q.addColorStop(0, "rgba(" + rgb + ",1)"); q.addColorStop(1, "rgba(" + rgb + ",0)"); x.fillStyle = q; x.fillRect(0, 0, 64, 64); return c; };
    sp.shade = blob("0,0,0"); sp.dust = blob("150,138,126");
    for (var h = 0; h < 4; h++) {
      var ht = HEAT[h];

      // 1. Floor glow blob
      var gc = makeCanvas(64, 64), gx = gc.getContext("2d");
      var gr = gx.createRadialGradient(32, 32, 2, 32, 32, 30);
      gr.addColorStop(0.0, "rgba(" + ht.rgb + ",0.78)");
      gr.addColorStop(0.45, "rgba(" + ht.rgb + ",0.28)");
      gr.addColorStop(1.0, "rgba(" + ht.rgb + ",0)");
      gx.fillStyle = gr;
      gx.fillRect(0, 0, 64, 64);
      sp.glow[h] = gc;

      // 2. Jagged crack strip sprite (oriented along +X in floor space)
      var cc = makeCanvas(128, 48), cx = cc.getContext("2d");
      cx.lineCap = "round";
      cx.lineJoin = "round";
      // Outer molten bleed
      cx.strokeStyle = "rgba(" + ht.rgb + ",0.55)";
      cx.lineWidth = 6;
      cx.beginPath();
      cx.moveTo(4, 24); cx.lineTo(28, 17); cx.lineTo(54, 28);
      cx.lineTo(82, 18); cx.lineTo(106, 26); cx.lineTo(124, 23);
      cx.stroke();
      // Branch cracks
      cx.lineWidth = 2.6;
      cx.beginPath();
      cx.moveTo(28, 17); cx.lineTo(42, 7);
      cx.moveTo(54, 28); cx.lineTo(68, 39);
      cx.moveTo(82, 18); cx.lineTo(95, 8);
      cx.stroke();
      // Bright inner fissure core
      cx.strokeStyle = ht.core;
      cx.lineWidth = 1.6;
      cx.beginPath();
      cx.moveTo(6, 24); cx.lineTo(28, 17); cx.lineTo(54, 28);
      cx.lineTo(82, 18); cx.lineTo(106, 26); cx.lineTo(124, 23);
      cx.stroke();
      sp.crack[h] = cc;

      // 3. Three broken stones with a lit top, a thick dark side and heat that eats into the underside
      var sc = makeCanvas(192, 60), sq = sc.getContext("2d");
      var SHAPES = [[[6, 20], [20, 6], [44, 4], [58, 18], [50, 32], [22, 36]], [[8, 14], [30, 3], [56, 12], [54, 28], [34, 36], [10, 30]], [[14, 8], [40, 5], [54, 22], [40, 35], [16, 33], [5, 22]]];
      for (var v = 0; v < 3; v++) {
        var P = SHAPES[v], ox = v * 64, D = 17, i2;
        var face = function (dy) { sq.beginPath(); for (i2 = 0; i2 < P.length; i2++) sq[i2 ? "lineTo" : "moveTo"](ox + P[i2][0], P[i2][1] + dy); sq.closePath(); };
        // the side: the same outline pushed down, layer on layer, hotter towards the ground
        for (var d = D; d > 0; d--) { face(d); var q = h ? Math.max(0, (d - D * .45) / (D * .55)) : 0; sq.fillStyle = "#16110f"; sq.fill(); if (q > 0) { sq.globalAlpha = q * (.35 + h * .2); sq.fillStyle = "rgb(" + ht.rgb + ")"; sq.fill(); sq.globalAlpha = 1; } }
        var tg = sq.createLinearGradient(ox, 0, ox + 50, 38); tg.addColorStop(0, "#8b8078"); tg.addColorStop(.45, "#5b524c"); tg.addColorStop(1, "#332d2a");
        face(0); sq.fillStyle = tg; sq.fill(); sq.save(); sq.clip();
        for (i2 = 0; i2 < 90; i2++) { sq.fillStyle = Math.random() < .5 ? "rgba(0,0,0,.22)" : "rgba(214,200,186,.16)"; sq.fillRect(ox + Math.random() * 62, Math.random() * 38, 1 + Math.random() * 3, 1 + Math.random() * 2); }
        sq.strokeStyle = h ? "rgba(" + ht.rgb + ",.8)" : "rgba(10,8,8,.7)"; sq.lineWidth = 1.4; sq.beginPath(); sq.moveTo(ox + 12, 24); sq.lineTo(ox + 26, 17); sq.lineTo(ox + 34, 25); sq.lineTo(ox + 50, 15); sq.stroke();
        sq.restore(); sq.strokeStyle = "rgba(196,184,172,.5)"; sq.lineWidth = 1; sq.beginPath(); sq.moveTo(ox + P[0][0], P[0][1]); sq.lineTo(ox + P[1][0], P[1][1]); sq.lineTo(ox + P[2][0], P[2][1]); sq.stroke();
      }
      sp.slab[h] = sc;

      // 4. Bite flash star (for HOOK.catches)
      var fc = makeCanvas(64, 64), fx = fc.getContext("2d");
      fx.translate(32, 32);
      var fr = fx.createRadialGradient(0, 0, 1, 0, 0, 28);
      fr.addColorStop(0.0, "#ffffff");
      fr.addColorStop(0.35, "rgba(" + ht.rgb + ",0.85)");
      fr.addColorStop(1.0, "rgba(" + ht.rgb + ",0)");
      fx.fillStyle = fr;
      fx.fillRect(-32, -32, 64, 64);
      fx.strokeStyle = ht.core;
      fx.lineWidth = 2.4;
      fx.beginPath();
      fx.moveTo(-26, 0); fx.lineTo(26, 0);
      fx.moveTo(0, -26); fx.lineTo(0, 26);
      fx.stroke();
      sp.flash[h] = fc;
    }
  }

  // Helper: set transform so drawing occurs directly in floor space (x, y)
  // Screen transform: sx = ORIGIN_X + (x - y)*S, sy = ORIGIN_Y + (x + y)*S*0.56
  function setFloorTransform(ctx) {
    ctx.transform(S, S * SQUASH, -S, S * SQUASH, sx(0, 0), sy(0, 0));
  }

  // =========================================================================
  // 1. SHOCKWAVE
  // =========================================================================
  var MAX_SW = 16;
  var swPool = new Array(MAX_SW);
  var swSlabs = new Array(MAX_SW);
  for (var i = 0; i < MAX_SW; i++) {
    swPool[i] = {
      active: false, x: 0, y: 0, angle: 0,
      length: 0.9, width: 0.3, heat: 0,
      t: 0, cos: 1, sin: 0
    };
    var row = new Array(16);
    for (var s = 0; s < 16; s++) {
      row[s] = { u: 0, v: 0, size: 0.08, seed: 0 };
    }
    swSlabs[i] = row;
  }
  var swCursor = 0;

  function swStart(x, y, angle, length, width, heat) {
    bakeSprites();
    var h = heat < 0 ? 0 : (heat > 3 ? 3 : heat | 0);
    var scale = HEAT[h].scale;
    var sw = swPool[swCursor];
    var slabs = swSlabs[swCursor];
    swCursor = (swCursor + 1) % MAX_SW;

    sw.active = true;
    sw.x = x;
    sw.y = y;
    sw.angle = angle;
    sw.length = length * scale;
    sw.width = width * scale;
    sw.heat = h;
    sw.t = 0;
    sw.cos = Math.cos(angle);
    sw.sin = Math.sin(angle);

    for (var k = 0; k < 16; k++) {
      slabs[k].u = 0.1 + (k / 16) * 0.9 + (Math.random() - 0.5) * 0.06;
      slabs[k].v = (Math.random() - 0.5) * 0.82;
      slabs[k].size = 0.085 + Math.random() * 0.075;
      slabs[k].seed = Math.random() * 6.283;
    }
  }

  function swDraw(ctx, dt, time) {
    bakeSprites();
    var step = dt > 0.05 ? 0.05 : (dt < 0 ? 0 : dt);
    var active = 0;
    var totalLife = 0.45 + 0.8; // 0.45s wave roll + 0.8s cooling cracks

    ctx.save();
    for (var i = 0; i < MAX_SW; i++) {
      var sw = swPool[i];
      if (!sw.active) continue;

      sw.t += step;
      if (sw.t >= totalLife) { sw.active = false; continue; }
      active++;

      var waveT = sw.t < 0.45 ? sw.t / 0.45 : 1;
      var coolAlpha = sw.t <= 0.45 ? 1 : (1 - (sw.t - 0.45) / 0.8);
      var h = sw.heat;
      var ht = HEAT[h];
      var reach = sw.length * waveT;

      // Draw glowing cracks & floor wave flat in floor space
      ctx.save();
      setFloorTransform(ctx);
      ctx.translate(sw.x, sw.y);
      ctx.rotate(sw.angle);

      // Floor crack strip stretched to exact length and width
      ctx.globalCompositeOperation = "lighter";
      ctx.globalAlpha = coolAlpha * ht.glowAlpha;
      ctx.drawImage(sp.crack[h], 0, -sw.width * 0.65, reach, sw.width * 1.3);

      // Rolling wave front glow while t < 0.45
      if (sw.t < 0.45) {
        var frontAlpha = (1 - waveT * 0.35) * ht.glowAlpha;
        ctx.globalAlpha = frontAlpha;
        ctx.drawImage(sp.glow[h], reach - sw.width * 0.55, -sw.width * 0.72, sw.width * 1.1, sw.width * 1.44);
      }
      ctx.restore();

      // Draw tilting stone slabs above floor plane (mapped from floor coords)
      var slabs = swSlabs[i];
      ctx.globalCompositeOperation = "source-over";
      for (var k = 0; k < 16; k++) {
        var sl = slabs[k];
        var hitTime = sl.u * 0.45;
        var localT = sw.t - hitTime;
        if (localT < 0 || localT > 0.65) continue;

        var uLife = localT / 0.65;
        var lift = Math.sin(uLife * Math.PI) * (0.09 + h * 0.028) * S;
        var fx = sw.x + sw.cos * (sl.u * sw.length) - sw.sin * (sl.v * sw.width);
        var fy = sw.y + sw.sin * (sl.u * sw.length) + sw.cos * (sl.v * sw.width);
        var px = floorToScreenX(fx, fy);
        var py = floorToScreenY(fx, fy) - lift;
        var tilt = (uLife < 0.5 ? uLife : 1 - uLife) * (sl.v >= 0 ? 1.1 : -1.1);
        var sz = sl.size * S * (sw.t < 0.45 ? 1 : 0.92);

        // a shadow on the floor, and dust where the stone breaks loose
        ctx.globalAlpha = .4 * (1 - uLife);
        ctx.drawImage(sp.shade, px - sz * .7, py + lift - sz * .28, sz * 1.4, sz * .7);
        ctx.globalAlpha = .34 * (1 - uLife);
        var du = sz * (.8 + uLife * 1.6);
        ctx.drawImage(sp.dust, px - du, py + lift - du * (.6 + uLife * .5), du * 2, du * 1.3);
        ctx.save();
        ctx.translate(px, py);
        ctx.rotate(tilt * .7);
        ctx.globalAlpha = localT > 0.45 ? (1 - (localT - 0.45) / 0.2) : 1;
        var kind = (sl.seed * 7 | 0) % 3;
        ctx.scale(sl.seed > 3 ? 1 : -1, 1);
        ctx.drawImage(sp.slab[h], kind * 64, 0, 64, 60, -sz * 0.6, -sz * 0.6, sz * 1.2, sz * 1.12);
        ctx.restore();
      }
    }
    ctx.restore();
    return active;
  }

  var SHOCKWAVE = {
    start: swStart,
    draw: swDraw
  };

  // =========================================================================
  // 2. HOOK
  // =========================================================================
  var MAX_HK = 16;
  var hkPool = new Array(MAX_HK);
  for (var j = 0; j < MAX_HK; j++) {
    hkPool[j] = {
      active: false, x: 0, y: 0, angle: 0,
      length: 0.9, heat: 0, t: 0,
      cos: 1, sin: 0
    };
  }
  var hkCursor = 0;

  var MAX_CATCH = 12;
  var catchPool = new Array(MAX_CATCH);
  for (var c = 0; c < MAX_CATCH; c++) {
    catchPool[c] = { active: false, x: 0, y: 0, t: 0, heat: 2 };
  }
  var catchCursor = 0;
  var lastHookHeat = 2;

  function hkStart(x, y, angle, length, heat) {
    bakeSprites();
    var h = heat < 0 ? 0 : (heat > 3 ? 3 : heat | 0);
    lastHookHeat = h;
    var hk = hkPool[hkCursor];
    hkCursor = (hkCursor + 1) % MAX_HK;
    hk.active = true;
    hk.x = x;
    hk.y = y;
    hk.angle = angle;
    hk.length = length * HEAT[h].scale;
    hk.heat = h;
    hk.t = 0;
    hk.cos = Math.cos(angle);
    hk.sin = Math.sin(angle);
  }

  function hkCatches(x, y) {
    bakeSprites();
    var cf = catchPool[catchCursor];
    catchCursor = (catchCursor + 1) % MAX_CATCH;
    cf.active = true;
    cf.x = x;
    cf.y = y;
    cf.t = 0;
    cf.heat = lastHookHeat;
  }

  function hkDraw(ctx, dt, time) {
    bakeSprites();
    var step = dt > 0.05 ? 0.05 : (dt < 0 ? 0 : dt);
    var active = 0;
    var outDur = 0.16;
    var retDur = 0.30;
    var total = outDur + retDur;

    ctx.save();
    for (var i = 0; i < MAX_HK; i++) {
      var hk = hkPool[i];
      if (!hk.active) continue;

      hk.t += step;
      if (hk.t >= total) { hk.active = false; continue; }
      active++;

      var returning = hk.t > outDur;
      var frac = returning
        ? 1 - (hk.t - outDur) / retDur
        : hk.t / outDur;
      if (frac < 0) frac = 0;

      var curLen = hk.length * frac;
      var h = hk.heat;
      var ht = HEAT[h];
      var tipX = hk.x + hk.cos * curLen;
      var tipY = hk.y + hk.sin * curLen;

      // Chain with real links in floor space (slack wave outbound, tight on return)
      var links = Math.max(3, Math.round(curLen / .068));
      ctx.save();
      setFloorTransform(ctx);
      ctx.translate(hk.x, hk.y);
      ctx.rotate(hk.angle);

      for (var ps = 0; ps < 2; ps++) for (var l = 1; l <= links; l++) {
        var u = l / links, lx = curLen * u;
        var ly = returning ? 0 : Math.sin(u * Math.PI) * Math.sin(hk.t * 42) * 0.045;
        // a black rim first, then the iron; every other link stands on its edge
        ctx.strokeStyle = ps ? (l & 1 ? "#a3968a" : "#6d625a") : "#0b0908";
        ctx.lineWidth = ps ? 0.013 : 0.03;
        ctx.beginPath(); ctx.ellipse(lx, ly, 0.046, l & 1 ? 0.024 : 0.008, 0, 0, Math.PI * 2); ctx.stroke();
        if (ps && h) { ctx.globalCompositeOperation = "lighter"; ctx.globalAlpha = u * u * ht.glowAlpha; ctx.strokeStyle = "rgb(" + ht.rgb + ")"; ctx.stroke(); ctx.globalAlpha = 1; ctx.globalCompositeOperation = "source-over"; }
      }
      ctx.restore();
      // the painted hook, turned the way it flies
      var im = pics.brinehook, hsx = floorToScreenX(tipX, tipY), hsy = floorToScreenY(tipX, tipY), hw = S * (h === 3 ? .34 : .29);
      if (im && im.width) { ctx.save(); ctx.translate(hsx, hsy - 6); ctx.rotate(Math.atan2(hsy - floorToScreenY(hk.x, hk.y) || .001, hsx - floorToScreenX(hk.x, hk.y)) - Math.PI / 4); ctx.drawImage(im, im.width * .3, im.height * .38, im.width * .7, im.height * .62, -hw * .25, -hw * .25, hw, hw * .89); ctx.restore(); }

      // Tip glow
      var tsx = floorToScreenX(tipX, tipY);
      var tsy = floorToScreenY(tipX, tipY);
      var gr = 20 + h * 5;
      ctx.globalCompositeOperation = "lighter";
      ctx.globalAlpha = ht.glowAlpha;
      ctx.drawImage(sp.glow[h], tsx - gr, tsy - gr * SQUASH, gr * 2, gr * 2 * SQUASH);
    }

    // Bite flash effects (HOOK.catches)
    for (var c = 0; c < MAX_CATCH; c++) {
      var cf = catchPool[c];
      if (!cf.active) continue;
      cf.t += step;
      if (cf.t >= 0.22) { cf.active = false; continue; }
      var cu = cf.t / 0.22;
      var fsx = floorToScreenX(cf.x, cf.y);
      var fsy = floorToScreenY(cf.x, cf.y);
      var fr = (22 + cu * 24) * HEAT[cf.heat].scale;
      ctx.globalCompositeOperation = "lighter";
      ctx.globalAlpha = 1 - cu;
      ctx.drawImage(sp.flash[cf.heat], fsx - fr, fsy - fr, fr * 2, fr * 2);
    }

    ctx.restore();
    return active;
  }

  var HOOK = {
    start: hkStart,
    catches: hkCatches,
    draw: hkDraw
  };

  // --- what the game asks for: new waves and hooks are seen by their id, and the rules decide length and width ---
  var seen = {}, known = -1, news = 0;
  function watch() {
    var i, k, now = {};
    for (i = 0; i < V.shocks.length; i++) { k = V.shocks[i]; now['s' + k.id] = 1; if (!seen['s' + k.id]) { SHOCKWAVE.start(k.x, k.y, k.a, k.l, k.w, k.st); if (!i) VOICES.say('shockwave', 1, .08); } }
    for (i = 0; i < V.hooks.length; i++) {
      k = V.hooks[i]; now['h' + k.id] = k.st;
      if (!seen['h' + k.id] && seen['h' + k.id] !== 0) { HOOK.start(k.x, k.y, k.a, k.l, k.st); VOICES.say('brinehook_throw', .9, .05); if (k.n) { VOICES.say('brinehook_catch', 1, .1); for (var b = 0; b < k.bites.length; b++) HOOK.catches(k.bites[b].x, k.bites[b].y); } }
    }
    // a white hook is home: the pile at his feet bursts
    for (k in seen) if (k[0] === 'h' && seen[k] === 3 && now[k] === undefined && V.phase === 'PLAYING') { HOOK.catches(V.p.x, V.p.y); say3(); }
    seen = now;
    if (known >= 0 && V.known > known) { VOICES.say('ability_found', 1.3); news = 3.2; }
    known = V.known;
  }
  function say3() { VOICES.say('shockwave', .8, .1); }
  function words() {
    if (news <= 0) return; news -= DT;
    var a = Math.min(1, news * 2, (3.2 - news) * 4), s = V.skills[V.skills.length - 1];
    g.save(); g.globalAlpha = a; g.textAlign = 'center'; g.lineWidth = 5; g.strokeStyle = '#05040a';
    g.font = '700 15px Cinzel,Georgia,serif'; g.fillStyle = '#ffd9a0'; g.strokeText('NEW ABILITY', sw / 2, sh * .27); g.fillText('NEW ABILITY', sw / 2, sh * .27);
    g.font = '13px system-ui'; g.fillStyle = '#e8dcc8'; g.lineWidth = 4; var t = 'Tap your bag to choose where it sits'; g.strokeText(t, sw / 2, sh * .27 + 22); g.fillText(t, sw / 2, sh * .27 + 22); g.restore();
  }
  return { watch: watch, words: words, floor: function () { SHOCKWAVE.draw(g, DT, T); }, over: function () { HOOK.draw(g, DT, T); } };
})();
