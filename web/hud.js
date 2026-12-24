/* The frame round the fight: portrait, life, heat, plates and stick. Written by Gemini (docs/from_gemini/hud_demo.html), fitted to the game.
   Everything that stands still is painted once. */
const HUD = (function(){
  "use strict";

  var HEAT_COLORS = ["#6b625c", "#c9382b", "#f0851e", "#fff0c4"];
  var HEAT_NAMES  = ["COLD", "RED", "ORANGE", "WHITE"];
  var HEAT_GLOW   = ["rgba(110,100,92,0)", "rgba(210,55,40,0.42)", "rgba(245,135,30,0.52)", "rgba(255,220,145,0.68)"];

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
    gr.addColorStop(0.0, "#e04a3b");
    gr.addColorStop(0.42, "#b5261e");
    gr.addColorStop(1.0, "#5e110d");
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

    // Outer drop shadow ring (baked once)
    cx.fillStyle = "rgba(0,0,0,0.58)";
    cx.beginPath();
    cx.arc(mid, mid + 2, key + 2, 0, Math.PI * 2);
    cx.fill();

    // Dark forged iron body
    var iron = cx.createRadialGradient(mid, mid - key * 0.3, key * 0.1, mid, mid, key);
    iron.addColorStop(0.0, isQuench ? "#3d2c28" : "#342d2d");
    iron.addColorStop(0.75, "#1b1718");
    iron.addColorStop(1.0, "#100d0e");
    cx.fillStyle = iron;
    cx.beginPath();
    cx.arc(mid, mid, key, 0, Math.PI * 2);
    cx.fill();

    // Gold forged rim
    var rim = cx.createLinearGradient(mid - key, mid - key, mid + key, mid + key);
    rim.addColorStop(0.0, "#e6c37a");
    rim.addColorStop(0.45, "#9c7432");
    rim.addColorStop(1.0, "#593e18");
    cx.strokeStyle = rim;
    cx.lineWidth = isQuench ? 3.5 : 2.6;
    cx.beginPath();
    cx.arc(mid, mid, key - 1.5, 0, Math.PI * 2);
    cx.stroke();

    // Inner bevel line
    cx.strokeStyle = "rgba(0,0,0,0.65)";
    cx.lineWidth = 1.5;
    cx.beginPath();
    cx.arc(mid, mid, key - (isQuench ? 5.5 : 4.2), 0, Math.PI * 2);
    cx.stroke();

    // Four forged rivets
    var rivetR = isQuench ? 2.4 : 2.0;
    var dist = key - (isQuench ? 6 : 5);
    for (var i = 0; i < 4; i++) {
      var a = Math.PI * 0.25 + i * Math.PI * 0.5;
      var rx = mid + Math.cos(a) * dist;
      var ry = mid + Math.sin(a) * dist;
      cx.fillStyle = "#d9b468";
      cx.beginPath();
      cx.arc(rx, ry, rivetR, 0, Math.PI * 2);
      cx.fill();
      cx.fillStyle = "#3a2810";
      cx.beginPath();
      cx.arc(rx + 0.5, ry + 0.5, rivetR * 0.45, 0, Math.PI * 2);
      cx.fill();
    }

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

    cx.fillStyle = "rgba(12,10,12,0.52)";
    cx.beginPath();
    cx.arc(mid, mid, r, 0, Math.PI * 2);
    cx.fill();

    cx.strokeStyle = "rgba(196,158,92,0.52)";
    cx.lineWidth = 2;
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
      cx.fillStyle = "rgba(222,186,112,0.68)";
      cx.fillRect(-3.5, -3.5, 7, 7);
      cx.restore();
    }

    _cache.stickBase = o;
    return o;
  }

  var lag = 1;
  function drawDiamond(ctx, x, y, size, fill, stroke) {
    ctx.save();
    ctx.translate(x, y);
    ctx.rotate(Math.PI * 0.25);
    var half = size * 0.5;
    if (fill) { ctx.fillStyle = fill; ctx.fillRect(-half, -half, size, size); }
    if (stroke) { ctx.strokeStyle = stroke; ctx.lineWidth = 1.4; ctx.strokeRect(-half, -half, size, size); }
    ctx.restore();
  }

  function slantRect(ctx, x, y, w, h, slant) {
    ctx.beginPath();
    ctx.moveTo(x + slant, y);
    ctx.lineTo(x + w + slant, y);
    ctx.lineTo(x + w, y + h);
    ctx.lineTo(x, y + h);
    ctx.closePath();
  }

  // 1. drawTop(place, count)
  function drawTop(place, calm) {
    var dpr = ensureDpr();
    var p = V.p;
    var hpFrac = p.maxHp > 0 ? Math.max(0, Math.min(1, p.hp / p.maxHp)) : 0;
    var heat = Math.max(0, Math.min(100, p.heat || 0));
    var stage = p.stage | 0;
    var folds = Math.max(0, Math.min(5, p.folds | 0));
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
    g.strokeStyle = "#d9b468";
    g.lineWidth = 1.6;
    g.fillRect(lvX, lvY, lvW, lvH);
    g.strokeRect(lvX, lvY, lvW, lvH);
    g.fillStyle = "#f4e6cc";
    g.font = "bold 12px Cinzel,Georgia,serif";
    g.textAlign = "center";
    g.textBaseline = "middle";
    g.fillText(String(p.level || 1), px, lvY + lvH * 0.5 + 0.5);

    // Slanted Life Bar
    var bx = px + pr + 8;
    var bw = Math.min(190, sw - bx - 122);
    var by = 14;
    var bh = 20;
    var slant = 8;

    g.fillStyle = "#120e0f";
    slantRect(g, bx, by, bw, bh, slant);
    g.fill();

    lag = hpFrac < lag ? Math.max(hpFrac, lag - DT * 0.35) : hpFrac; // what was just lost stays pale for a moment
    if (lag > 0) {
      g.save();
      slantRect(g, bx + 1, by + 1, bw - 2, bh - 2, slant - 0.5);
      g.clip();
      g.fillStyle = "#e8b27a";
      g.fillRect(bx, by, (bw + slant) * lag, bh);
      var hpSp = getHpBarSprite(dpr);
      g.drawImage(hpSp.cv, bx, by, (bw + slant) * hpFrac, bh);
      g.restore();
    }

    g.strokeStyle = "#b58e46";
    g.lineWidth = 1.6;
    slantRect(g, bx, by, bw, bh, slant);
    g.stroke();

    // Life numbers (>= 12 px)
    g.fillStyle = "#fff4e6";
    g.font = "bold 12px Cinzel,Georgia,serif";
    g.textAlign = "center";
    g.textBaseline = "middle";
    g.fillText(Math.ceil(p.hp) + " / " + Math.ceil(p.maxHp), bx + bw * 0.5 + 4, by + bh * 0.5 + 0.5);

    if (!calm) {
    // Thin Heat Bar under life bar with marks at 25, 60, 90
    var hby = by + bh + 6;
    var hbh = 8;
    var hbw = bw - 6;
    g.fillStyle = "#141012";
    g.fillRect(bx, hby, hbw, hbh);
    g.fillStyle = HEAT_COLORS[Math.max(0, Math.min(3, stage))];
    if (stage === 3) g.globalAlpha = 0.75 + 0.25 * Math.sin(T * 9);
    g.fillRect(bx, hby, hbw * (stage === 3 ? Math.max(0, Math.min(1, p.white || 0)) : heat / 100), hbh); // at white: the time that is left
    g.globalAlpha = 1;

    g.strokeStyle = "#6e5633";
    g.lineWidth = 1.2;
    g.strokeRect(bx, hby, hbw, hbh);

    // Marks at 25, 60, 90
    var marks = stage === 3 ? [] : [25, 60, 90];
    g.fillStyle = "#e8d6b8";
    for (var mi = 0; mi < marks.length; mi++) {
      var mx = bx + hbw * (marks[mi] / 100);
      g.fillRect(mx - 1, hby - 1, 2, hbh + 2);
    }

    // Heat name + 5 fold diamonds on row beneath heat bar
    var rowY = hby + hbh + 13;
    g.fillStyle = HEAT_COLORS[Math.max(0, Math.min(3, stage))];
    g.font = "bold 12px Cinzel,Georgia,serif";
    g.textAlign = "left";
    g.textBaseline = "middle";
    g.fillText(HEAT_NAMES[Math.max(0, Math.min(3, stage))], bx, rowY);

    var dStartX = bx + 66;
    for (var fi = 0; fi < (V.maxFolds || 5); fi++) {
      var fx = dStartX + fi * 15;
      var on = fi < folds;
      drawDiamond(g, fx, rowY, 8.5, on ? "#ffe9b0" : "#1d1717", on ? "#ff9e2c" : "#6a543e");
    }

    }
    // Place name centered near top (within top 110px budget)
    if (place) {
      var pyPlace = calm ? 48 : 82;
      g.textAlign = "left";
      g.textBaseline = "alphabetic";
      g.font = "700 14px Cinzel,Georgia,serif";
      g.lineWidth = 3;
      g.strokeStyle = "#05040a";
      g.strokeText(place, bx, pyPlace + 6);
      g.fillStyle = "#e9dcc4";
      g.fillText(place, bx, pyPlace + 6);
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
    g.globalAlpha = on ? 1.0 : 0.72;
    var base = getStickBase(dpr);
    g.drawImage(base.cv, x - base.w * 0.5, y - base.h * 0.5, base.w, base.h);

    // Thumb knob
    var knobR = 20;
    var maxMove = 32;
    var mag = Math.hypot(dx, dy);
    var kx = x + (mag > maxMove ? (dx / mag) * maxMove : dx);
    var ky = y + (mag > maxMove ? (dy / mag) * maxMove : dy);

    g.fillStyle = "rgba(0,0,0,0.45)";
    g.beginPath();
    g.arc(kx, ky + 2, knobR, 0, Math.PI * 2);
    g.fill();

    g.fillStyle = on ? "#382c26" : "#252020";
    g.strokeStyle = on ? "#e6c37a" : "#8f7140";
    g.lineWidth = 2.2;
    g.beginPath();
    g.arc(kx, ky, knobR, 0, Math.PI * 2);
    g.fill();
    g.stroke();

    g.restore();
  }

  // 5. drawBossBar(name, hp, rage)
  function drawBossBar(name, hp, rage) {
    var dpr = ensureDpr();
    var frac = Math.max(0, Math.min(1, hp || 0));
    var bw = Math.min(280, sw - 48);
    var bh = 16;
    var bx = (sw - bw) * 0.5;
    var by = 226;

    g.save();

    // Boss name (>= 12 px)
    g.font = "700 16px Cinzel,Georgia,serif";
    g.textAlign = "center";
    g.textBaseline = "bottom";
    g.fillStyle = "rgba(0,0,0,0.75)";
    g.fillText(name || "BOSS", sw * 0.5 + 1, by - 5);
    g.fillStyle = rage ? "#ff9d66" : "#f0dfc4";
    g.fillText(name || "BOSS", sw * 0.5, by - 6);

    // Bar background
    g.fillStyle = "#120d0e";
    g.fillRect(bx - 2, by - 2, bw + 4, bh + 4);

    if (frac > 0) {
      var sp = getBossBarSprite(dpr);
      g.drawImage(sp.cv, bx, by, bw * frac, bh);
    }

    // Gold/crimson border
    g.strokeStyle = rage ? "#ff5b2e" : "#b88f42";
    g.lineWidth = 2;
    g.strokeRect(bx - 1, by - 1, bw + 2, bh + 2);

    g.restore();
  }

  return { top: drawTop, plate: plate, stick: drawStick, boss: drawBossBar };
})();
