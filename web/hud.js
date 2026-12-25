/* The frame round the fight: portrait, life, plates and stick, in blackened iron and worn leather; cold light on the edges, embers only where something is ready. Written by Gemini (docs/from_gemini/hud_demo.html), fitted to the game.
   Everything that stands still is painted once. */
const HUD = (function(){
  "use strict";


  // Static offscreen caches (rebuilt only if DPR changes)
  var _cache = {
    dpr: 0,
    btns: new Map(),     // key: Math.round(r) -> offscreen iron/gold/rivet plate
    quenchBase: new Map(),
    hpBar: null,
    xpBar: null,
    bossBar: null,
    stickBase: null
  };

  function makeOff(w, h, dpr) {
    var cv = document.createElement("canvas");
    cv.width = Math.max(1, Math.ceil(w * dpr));
    cv.height = Math.max(1, Math.ceil(h * dpr));
    var cx = cv.getContext("2d");
    cx.setTransform(dpr, 0, 0, dpr, 0, 0);
    return { cv: cv, cx: cx, w: w, h: h };
  }

  function ensureDpr() {
    var dpr = Math.min(2, window.devicePixelRatio || 1);
    if (_cache.dpr !== dpr) {
      _cache.dpr = dpr;
      _cache.btns.clear();
      _cache.quenchBase.clear();
      _cache.hpBar = null;
      _cache.xpBar = null;
      _cache.bossBar = null;
      _cache.stickBase = null;
    }
    return dpr;
  }

  function getHpBarSprite(dpr) {
    if (_cache.hpBar) return _cache.hpBar;
    var o = makeOff(160, 20, dpr);
    var gr = o.cx.createLinearGradient(0, 0, 0, 20);
    gr.addColorStop(0.0, "#b3241c");
    gr.addColorStop(0.42, "#8c1512");
    gr.addColorStop(1.0, "#4a0a0a");
    o.cx.fillStyle = gr;
    o.cx.fillRect(0, 0, 160, 20);
    _cache.hpBar = o;
    return o;
  }

  function getBossBarSprite(dpr) {
    if (_cache.bossBar) return _cache.bossBar;
    var o = makeOff(200, 18, dpr);
    var gr = o.cx.createLinearGradient(0, 0, 0, 18);
    gr.addColorStop(0.0, "#ff6842");
    gr.addColorStop(0.45, "#b8231a");
    gr.addColorStop(1.0, "#4f0c0a");
    o.cx.fillStyle = gr;
    o.cx.fillRect(0, 0, 200, 18);
    _cache.bossBar = o;
    return o;
  }

  function getXpBarSprite(dpr) {
    if (_cache.xpBar) return _cache.xpBar;
    var o = makeOff(160, 6, dpr);
    var gr = o.cx.createLinearGradient(0, 0, 160, 0);
    gr.addColorStop(0.0, "#8f6a28");
    gr.addColorStop(0.6, "#d9a948");
    gr.addColorStop(1.0, "#ffe494");
    o.cx.fillStyle = gr;
    o.cx.fillRect(0, 0, 160, 6);
    _cache.xpBar = o;
    return o;
  }

  /** A ring of hammered black iron round worn leather. Light falls cold from the upper left. */
  function forge(cx, x, y, r, w) {
    var i, a, seed = Math.round(r * 13), rnd = function () { seed = (seed * 16807 + 11) % 2147483647; return (seed & 65535) / 65535; };
    var skin = cx.createRadialGradient(x, y - r * .25, r * .1, x, y, r - w); skin.addColorStop(0, "#2c221c"); skin.addColorStop(.7, "#18120f"); skin.addColorStop(1, "#070506");
    cx.fillStyle = skin; cx.beginPath(); cx.arc(x, y, r - w + 1, 0, Math.PI * 2); cx.fill();
    cx.save(); cx.beginPath(); cx.arc(x, y, r - w, 0, Math.PI * 2); cx.clip();
    for (i = 0; i < r * 5; i++) { cx.fillStyle = rnd() < .5 ? "rgba(0,0,0,.20)" : "rgba(150,118,92,.07)"; cx.fillRect(x + (rnd() * 2 - 1) * r, y + (rnd() * 2 - 1) * r, 1 + rnd() * 3, .8); }
    cx.restore();
    var iron = cx.createLinearGradient(x - r * .7, y - r * .7, x + r * .7, y + r * .7); iron.addColorStop(0, "#59626f"); iron.addColorStop(.3, "#2f343b"); iron.addColorStop(.62, "#1b1c20"); iron.addColorStop(1, "#2a231f");
    cx.strokeStyle = iron; cx.lineWidth = w; cx.beginPath(); cx.arc(x, y, r - w / 2, 0, Math.PI * 2); cx.stroke();
    for (i = 0; i < r * 1.1; i++) { a = rnd() * Math.PI * 2; cx.strokeStyle = rnd() < .5 ? "rgba(0,0,0,.34)" : "rgba(170,190,215,.13)"; cx.lineWidth = 1 + rnd() * (w * .4); cx.beginPath(); cx.arc(x, y, r - 1 - rnd() * (w - 2), a, a + .05 + rnd() * .16); cx.stroke(); }
    cx.lineWidth = 1.1; cx.strokeStyle = "rgba(178,202,232,.80)"; cx.beginPath(); cx.arc(x, y, r - .6, Math.PI * .92, Math.PI * 1.62); cx.stroke();
    cx.strokeStyle = "rgba(150,170,200,.22)"; cx.beginPath(); cx.arc(x, y, r - .6, Math.PI * 1.62, Math.PI * 2.92); cx.stroke();
    cx.strokeStyle = "rgba(0,0,0,.85)"; cx.lineWidth = 1.6; cx.beginPath(); cx.arc(x, y, r - w, 0, Math.PI * 2); cx.stroke();
    cx.strokeStyle = "rgba(160,182,212,.30)"; cx.lineWidth = .8; cx.beginPath(); cx.arc(x, y, r - w - 1, Math.PI * .05, Math.PI * .7); cx.stroke();
    if (r > 22) for (i = 0; i < 4; i++) { a = Math.PI * (.25 + i * .5); rivet(cx, x + Math.cos(a) * (r - w / 2), y + Math.sin(a) * (r - w / 2), Math.min(2.3, w * .36)); }
  }
  function rivet(cx, x, y, q) { cx.fillStyle = "#08080a"; cx.beginPath(); cx.arc(x, y + .5, q + .7, 0, Math.PI * 2); cx.fill(); cx.fillStyle = "#4a525d"; cx.beginPath(); cx.arc(x, y, q, 0, Math.PI * 2); cx.fill(); cx.fillStyle = "#aebfd4"; cx.fillRect(x - q * .5, y - q * .6, q * .7, q * .6); }
  /** The same iron round a long part: bars, small square buttons, the boss's life. */
  function ironBox(cx, x, y, w, h, t, round) {
    var iron = cx.createLinearGradient(x, y, x + w * .4, y + h * 1.6); iron.addColorStop(0, "#59626f"); iron.addColorStop(.35, "#2b3037"); iron.addColorStop(1, "#1b1a1d");
    cx.fillStyle = "rgba(0,0,0,.5)"; cx.beginPath(); cx.roundRect(x - 1, y, w + 2, h + 3, round + 1); cx.fill();
    cx.fillStyle = iron; cx.beginPath(); cx.roundRect(x, y, w, h, round); cx.fill();
    cx.strokeStyle = "rgba(178,202,232,.62)"; cx.lineWidth = 1; cx.beginPath(); cx.moveTo(x + .5, y + h - round); cx.lineTo(x + .5, y + round); cx.arcTo(x + .5, y + .5, x + round, y + .5, round); cx.lineTo(x + w - round, y + .5); cx.stroke();
    cx.fillStyle = "#0b0809"; cx.beginPath(); cx.roundRect(x + t, y + t, w - t * 2, h - t * 2, Math.max(1, round - t)); cx.fill();
  }
  var boxes = {};
  function box(x, y, w, h, t, round) {
    var dpr = ensureDpr(), key = [Math.round(w), h, t, round, dpr].join(), o = boxes[key]; if (!o) { o = boxes[key] = makeOff(Math.round(w) + 6, h + 8, dpr); ironBox(o.cx, 3, 3, Math.round(w), h, t, round); if (w > 60) { rivet(o.cx, 3 + t / 2 + .6, 3 + h / 2, 1.3); rivet(o.cx, 3 + Math.round(w) - t / 2 - .6, 3 + h / 2, 1.3); } }
    g.drawImage(o.cv, x - 3, y - 3, o.w, o.h);
  }

  function getButtonPlate(r, isQuench, dpr) {
    var map = isQuench ? _cache.quenchBase : _cache.btns;
    var key = Math.round(r);
    var cached = map.get(key);
    if (cached) return cached;

    var pad = 6;
    var size = (key + pad) * 2;
    var o = makeOff(size, size, dpr);
    var cx = o.cx;
    var mid = size * 0.5;

    cx.fillStyle = "rgba(0,0,0,0.58)"; cx.beginPath(); cx.arc(mid, mid + 2, key + 2, 0, Math.PI * 2); cx.fill();
    forge(cx, mid, mid, key, isQuench ? 7 : key > 40 ? 6.5 : 4.6);

    map.set(key, o);
    return o;
  }

  function getStickBase(dpr) {
    if (_cache.stickBase) return _cache.stickBase;
    var r = 52;
    var pad = 10;
    var size = (r + pad) * 2;
    var o = makeOff(size, size, dpr);
    var cx = o.cx;
    var mid = size * 0.5;

    cx.fillStyle = "rgba(10,12,16,0.24)";
    cx.beginPath();
    cx.arc(mid, mid, r, 0, Math.PI * 2);
    cx.fill();

    cx.strokeStyle = "rgba(160,182,212,0.55)";
    cx.lineWidth = 1.4;
    cx.beginPath();
    cx.arc(mid, mid, r - 1, 0, Math.PI * 2);
    cx.stroke();

    // Four small directional diamonds
    for (var i = 0; i < 4; i++) {
      var a = i * Math.PI * 0.5;
      var dx = mid + Math.cos(a) * (r - 9);
      var dy = mid + Math.sin(a) * (r - 9);
      cx.save();
      cx.translate(dx, dy);
      cx.rotate(Math.PI * 0.25);
      cx.fillStyle = "rgba(160,182,212,0.55)";
      cx.fillRect(-2.2, -2.2, 4.4, 4.4);
      cx.restore();
    }

    _cache.stickBase = o;
    return o;
  }

  var lag = 1;

  // 1. drawTop(place, count)
  function drawTop(place, calm) {
    var dpr = ensureDpr();
    var p = V.p;
    var hpFrac = p.maxHp > 0 ? Math.max(0, Math.min(1, p.hp / p.maxHp)) : 0;
    var padX = 10;
    var pr = 26; // portrait radius
    var px = padX + pr;
    var py = 12 + pr;

    g.save();

    // Portrait frame (cached dark iron button plate)
    var plate = getButtonPlate(pr, false, dpr);
    g.drawImage(plate.cv, px - plate.w * 0.5, py - plate.h * 0.5, plate.w, plate.h);

    // Portrait image (face_1..face_3), safely skipped if missing
    var faceKey = "face_" + Math.max(1, Math.min(3, p.body || 1));
    var faceImg = (typeof pics !== "undefined" && pics) ? pics[faceKey] : null;
    if (faceImg && faceImg.complete !== false && faceImg.width) {
      g.save();
      g.beginPath();
      g.arc(px, py, pr - 5, 0, Math.PI * 2);
      g.clip();
      g.drawImage(faceImg, px - pr + 5, py - pr + 5, (pr - 5) * 2, (pr - 5) * 2);
      g.restore();
    } else {
      g.fillStyle = "#5c4a3e";
      g.beginPath();
      g.arc(px, py - 3, 9, 0, Math.PI * 2);
      g.fill();
      g.beginPath();
      g.arc(px, py + 14, 13, Math.PI, 0);
      g.fill();
    }

    // Level plate on bottom of portrait
    var lvW = 28, lvH = 16;
    var lvX = px - lvW * 0.5, lvY = py + pr - 11;
    g.fillStyle = "#191311";
    g.strokeStyle = "#77869b";
    g.lineWidth = 1.2;
    g.fillRect(lvX, lvY, lvW, lvH);
    g.strokeRect(lvX, lvY, lvW, lvH);
    g.fillStyle = "#f4e6cc";
    g.font = "bold 12px Cinzel,Georgia,serif";
    g.textAlign = "center";
    g.textBaseline = "middle";
    g.fillText(String(p.level || 1), px, lvY + lvH * 0.5 + 0.5);

    // Slanted Life Bar
    var bx = px + pr + 8;
    var bw = Math.min(WD ? 170 : 190, sw - bx - 122);
    var by = 16, bh = 20, ix = bx + 5, iw = bw - 10;
    box(bx, by, bw, bh, 3.5, 4);
    lag = hpFrac < lag ? Math.max(hpFrac, lag - DT * 0.35) : hpFrac; // what was just lost stays pale for a moment
    g.fillStyle = "#c9a184"; g.fillRect(ix, by + 4, iw * lag, bh - 8);
    var hpSp = getHpBarSprite(dpr); if (hpFrac > 0) g.drawImage(hpSp.cv, ix, by + 4, iw * hpFrac, bh - 8);
    g.fillStyle = "rgba(255,190,170,.28)"; g.fillRect(ix, by + 5, iw * hpFrac, 1.4);
    if (!calm && hpFrac < .3) { g.globalAlpha = .35 + .3 * Math.sin(T * 7); g.strokeStyle = "#ff4a2c"; g.lineWidth = 2; g.strokeRect(bx + 2, by + 2, bw - 4, bh - 4); g.globalAlpha = 1; }

    // Life numbers (>= 12 px)
    g.fillStyle = "#fff4e6";
    g.font = "bold 12px Cinzel,Georgia,serif";
    g.textAlign = "center";
    g.textBaseline = "middle";
    g.fillText(Math.ceil(p.hp) + " / " + Math.ceil(p.maxHp), bx + bw * 0.5, by + bh * 0.5 + 0.5);

    // Place name centered near top (within top 110px budget)
    if (place) {
      var pyPlace = 50;
      g.textAlign = "left";
      g.textBaseline = "alphabetic";
      g.font = "700 14px Cinzel,Georgia,serif";
      g.lineWidth = 3;
      g.strokeStyle = "#05040a";
      // a narrow screen: two lines, or it runs in under the map
      var cut = !WD && g.measureText(place).width > bw + 6 ? place.indexOf(": ") : -1;
      var rows = cut > 0 ? [place.slice(0, cut), place.slice(cut + 2)] : [place];
      g.fillStyle = "#e9dcc4";
      rows.forEach(function (t, i) { g.strokeText(t, bx, pyPlace + 6 + i * 15, WD ? 400 : bw + 6); g.fillText(t, bx, pyPlace + 6 + i * 15, WD ? 400 : bw + 6); });
    }

    // Thin experience line at the very bottom of the screen
    var xp = Math.max(0, Math.min(1, p.xp || 0));
    var xpH = 4;
    var xpY = sh - xpH;
    g.fillStyle = "#0b090a";
    g.fillRect(0, xpY, sw, xpH);
    if (xp > 0) {
      var xpSp = getXpBarSprite(dpr);
      g.drawImage(xpSp.cv, 0, xpY, sw * xp, xpH);
    }

    g.restore();
  }

  /** The forged plate under a round button. */
  function plate(x, y, r, big) {
    var q = getButtonPlate(r, !!big, ensureDpr());
    g.drawImage(q.cv, x - q.w * 0.5, y - q.h * 0.5, q.w, q.h);
  }

  // 4. drawStick({x,y,dx,dy,on})
  function drawStick(opts) {
    var dpr = ensureDpr();
    var x = opts.x, y = opts.y;
    var dx = (opts.dx || 0) * 32, dy = (opts.dy || 0) * 32;
    var on = !!opts.on;

    g.save();
    g.globalAlpha = on ? 0.9 : 0.42;
    var base = getStickBase(dpr);
    g.drawImage(base.cv, x - base.w * 0.5, y - base.h * 0.5, base.w, base.h);

    // Thumb knob
    var knobR = 20;
    var maxMove = 32;
    var mag = Math.hypot(dx, dy);
    var kx = x + (mag > maxMove ? (dx / mag) * maxMove : dx);
    var ky = y + (mag > maxMove ? (dy / mag) * maxMove : dy);

    if (on) { var kn = getButtonPlate(knobR, false, dpr); g.globalAlpha = .92; g.drawImage(kn.cv, kx - kn.w / 2, ky - kn.h / 2, kn.w, kn.h); }

    g.restore();
  }

  // 5. drawBossBar(name, hp, rage)
  function drawBossBar(name, hp, rage) {
    var dpr = ensureDpr();
    var frac = Math.max(0, Math.min(1, hp || 0));
    // upright it stands under his own life, left of the map and the bag, so that it never lies over the fight
    var bw = WD ? Math.max(150, Math.min(280, sw - 470)) : Math.min(260, sw - 134);
    var bh = WD ? 16 : 13;
    var mid = WD ? (sw + 60) * 0.5 : 17 + bw * 0.5; // between his own life and the buttons
    var bx = mid - bw * 0.5;
    var by = WD ? 32 : 98;

    g.save();

    // Boss name (>= 12 px)
    g.font = "700 16px Cinzel,Georgia,serif";
    g.textAlign = "center";
    g.textBaseline = "bottom";
    g.fillStyle = "rgba(0,0,0,0.75)";
    g.fillText(name || "BOSS", mid + 1, by - 5);
    g.fillStyle = rage ? "#ff9d66" : "#f0dfc4";
    g.fillText(name || "BOSS", mid, by - 6);

    // Bar background
    box(bx - 5, by - 4, bw + 10, bh + 8, 4, 4);

    if (frac > 0) {
      var sp = getBossBarSprite(dpr);
      g.drawImage(sp.cv, bx, by, bw * frac, bh);
    }

    if (rage) { g.strokeStyle = "#ff5b2e"; g.lineWidth = 1.6; g.strokeRect(bx - 1, by - 1, bw + 2, bh + 2); }

    g.restore();
  }

  return { top: drawTop, plate: plate, box: box, stick: drawStick, boss: drawBossBar };
})();
