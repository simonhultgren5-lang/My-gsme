// Light over what lies on the floor: six grades told apart by shape. Made by Gemini (docs/from_gemini/loot_drops.html), here it follows the camera.
const DROPS=(function () {

  var SQUASH = 0.56;
  var MAX_DROPS = 64;
  var MAX_EMBERS = 140;

  var GRADES = {
    common:    { hex: "#c4bcae", rgb: "196,188,174" },
    uncommon:  { hex: "#7fbf6a", rgb: "127,191,106" },
    rare:      { hex: "#6f9ccb", rgb: "111,156,203" },
    epic:      { hex: "#b07cff", rgb: "176,124,255" },
    legendary: { hex: "#ff9a3c", rgb: "255,154,60"  },
    unique:    { hex: "#ffe9a0", rgb: "255,233,160" }
  };

  // Offscreen sprite caches (baked once; zero gradients, shadowBlur, or filters per frame)
  var sp = {
    glow: {},
    beam: {},
    spark: {},
    ring: {},
    uniqueCrest: null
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

    var keys = ["common", "uncommon", "rare", "epic", "legendary", "unique"];
    for (var i = 0; i < keys.length; i++) {
      var k = keys[i];
      var g = GRADES[k];

      // 1. Translucent floor halo (keeps floor, enemies, and red warnings readable)
      var gc = makeCanvas(64, 64), gx = gc.getContext("2d");
      var gr = gx.createRadialGradient(32, 32, 2, 32, 32, 30);
      gr.addColorStop(0.0, "rgba(" + g.rgb + ",0.55)");
      gr.addColorStop(0.45, "rgba(" + g.rgb + ",0.20)");
      gr.addColorStop(1.0, "rgba(" + g.rgb + ",0)");
      gx.fillStyle = gr;
      gx.fillRect(0, 0, 64, 64);
      sp.glow[k] = gc;

      // 2. Vertical light pillar
      var bc = makeCanvas(40, 144), bx = bc.getContext("2d");
      var bg = bx.createLinearGradient(0, 144, 0, 0);
      bg.addColorStop(0.0, "rgba(" + g.rgb + ",0.62)");
      bg.addColorStop(0.28, "rgba(" + g.rgb + ",0.30)");
      bg.addColorStop(0.75, "rgba(" + g.rgb + ",0.08)");
      bg.addColorStop(1.0, "rgba(" + g.rgb + ",0)");
      bx.fillStyle = bg;
      bx.beginPath();
      bx.moveTo(8, 144);
      bx.lineTo(32, 144);
      bx.lineTo(24, 0);
      bx.lineTo(16, 0);
      bx.closePath();
      bx.fill();
      sp.beam[k] = bc;

      // 3. Soft spark / ember dot
      var sc = makeCanvas(16, 16), sx = sc.getContext("2d");
      var sr = sx.createRadialGradient(8, 8, 0.5, 8, 8, 7.5);
      sr.addColorStop(0.0, "rgba(255,255,255,0.95)");
      sr.addColorStop(0.4, "rgba(" + g.rgb + ",0.72)");
      sr.addColorStop(1.0, "rgba(" + g.rgb + ",0)");
      sx.fillStyle = sr;
      sx.fillRect(0, 0, 16, 16);
      sp.spark[k] = sc;

      // 4. Flat ring sprite (squashed by 0.56 at draw time)
      var rc = makeCanvas(64, 64), rx = rc.getContext("2d");
      rx.strokeStyle = "rgba(" + g.rgb + ",0.88)";
      rx.lineWidth = 2.6;
      rx.beginPath();
      rx.arc(32, 32, 26, 0, Math.PI * 2);
      rx.stroke();
      sp.ring[k] = rc;
    }

    // 5. Unique-only forged diamond star crest (exclusive silhouette)
    var uc = makeCanvas(64, 64), ux = uc.getContext("2d");
    ux.translate(32, 32);
    ux.strokeStyle = "#ffe9a0";
    ux.lineWidth = 2.2;
    ux.beginPath();
    ux.moveTo(0, -25);  ux.lineTo(10, -10); ux.lineTo(25, 0);
    ux.lineTo(10, 10);  ux.lineTo(0, 25);   ux.lineTo(-10, 10);
    ux.lineTo(-25, 0);  ux.lineTo(-10, -10);
    ux.closePath();
    ux.stroke();

    ux.strokeStyle = "rgba(255,233,160,0.45)";
    ux.lineWidth = 1.4;
    ux.beginPath();
    ux.arc(0, 0, 15, 0, Math.PI * 2);
    ux.stroke();

    ux.fillStyle = "#fff8dc";
    ux.beginPath();
    ux.moveTo(0, -9); ux.lineTo(7, 0); ux.lineTo(0, 9); ux.lineTo(-7, 0);
    ux.closePath();
    ux.fill();
    sp.uniqueCrest = uc;
  }

  // Fixed object pools (zero allocations per frame)
  var drops = new Array(MAX_DROPS);
  for (var di = 0; di < MAX_DROPS; di++) {
    drops[di] = {
      active: false, id: null, x: 0, y: 0, wx: 0, wy: 0,
      grade: "common", state: 0, // 0=land (0.6s), 1=idle, 2=taken (0.3s)
      t: 0, z: 0, phase: 0, emberAcc: 0
    };
  }
  var dropCursor = 0;

  var embers = new Array(MAX_EMBERS);
  for (var ei = 0; ei < MAX_EMBERS; ei++) {
    embers[ei] = {
      active: false, x: 0, y: 0, z: 0,
      vx: 0, vy: 0, vz: 0, t: 0, dur: 1, s: 6, grade: "legendary"
    };
  }
  var emberCursor = 0, cx0 = 0, cy0 = 0;

  function spawnEmber(x, y, z, vx, vy, vz, dur, s, grade) {
    var e = embers[emberCursor];
    emberCursor = (emberCursor + 1) % MAX_EMBERS;
    e.active = true;
    e.x = x; e.y = y; e.z = z;
    e.vx = vx; e.vy = vy; e.vz = vz;
    e.t = 0; e.dur = dur; e.s = s; e.grade = grade;
  }

  function land(id, x, y, grade) {
    bakeSprites();
    var gKey = GRADES[grade] ? grade : "common";
    var slot = null;
    for (var i = 0; i < MAX_DROPS; i++) {
      if (drops[i].active && drops[i].id === id) { slot = drops[i]; break; }
    }
    if (!slot) {
      slot = drops[dropCursor];
      dropCursor = (dropCursor + 1) % MAX_DROPS;
    }
    slot.active = true;
    slot.id = id;
    slot.wx = x; slot.wy = y;
    x = slot.x = sx(x, y); y = slot.y = sy(slot.wx, slot.wy);
    slot.grade = gKey;
    slot.state = 0; // landing 0.6 s
    slot.t = 0;
    slot.z = 0;
    slot.phase = Math.random() * 6.283;
    slot.emberAcc = 0;

    var burst = gKey === "unique" ? 8 : (gKey === "legendary" ? 6 : (gKey === "epic" ? 4 : 0));
    for (var b = 0; b < burst; b++) {
      var a = (b / burst) * Math.PI * 2 + Math.random() * 0.4;
      spawnEmber(x, y, 4, Math.cos(a) * 28, Math.sin(a) * 28 * SQUASH, 42 + Math.random() * 44, 0.55, 7, gKey);
    }
  }

  function taken(id) {
    for (var i = 0; i < MAX_DROPS; i++) {
      var d = drops[i];
      if (d.active && d.id === id && d.state !== 2) {
        d.state = 2; // pickup 0.3 s
        d.t = 0;
        break;
      }
    }
  }

  function draw(ctx, dt, time) {
    bakeSprites();
    var step = dt > 0.05 ? 0.05 : (dt < 0 ? 0 : dt);
    var tNow = time || 0;
    var activeCount = 0, mx = camX - cx0, my = camY - cy0; cx0 = camX; cy0 = camY;

    ctx.save();
    ctx.globalCompositeOperation = "lighter";

    // Pass 1: Floor halos & expanding rings (under upright shapes, keeping floor readable)
    for (var i = 0; i < MAX_DROPS; i++) {
      var d = drops[i];
      if (!d.active) continue;
      d.x = sx(d.wx, d.wy); d.y = sy(d.wx, d.wy);
      d.t += step;
      if (d.state === 0) {
        if (d.t >= 0.6) {
          d.state = 1;
          d.t = 0;
          d.z = 0;
        } else {
          var lu = d.t / 0.6;
          d.z = lu < 0.62
            ? Math.sin((lu / 0.62) * Math.PI) * 34
            : Math.sin(((lu - 0.62) / 0.38) * Math.PI) * 11;
        }
      } else if (d.state === 2) {
        if (d.t >= 0.3) {
          d.active = false;
          continue;
        }
      }
      activeCount++;

      var pu = d.state === 2 ? d.t / 0.3 : 0;
      var fade = d.state === 2 ? (1 - pu) : (d.state === 0 ? Math.min(1, d.t / 0.14) : 1);
      var pulse = 0.5 + 0.5 * Math.sin(tNow * 3.8 + d.phase);
      var gKey = d.grade;
      var x = d.x, y = d.y;

      // Halo radius grows cleanly with grade
      var haloR = gKey === "common" ? 11 :
                  gKey === "uncommon" ? 16 :
                  gKey === "rare" ? 20 :
                  gKey === "epic" ? 25 :
                  gKey === "legendary" ? 30 : 32;
      if (d.state === 2) haloR *= (1 - pu * 0.45);

      ctx.globalAlpha = fade * (gKey === "common" ? 0.5 + pulse * 0.22 : (gKey === "unique" ? 0.48 : 0.62));
      ctx.drawImage(sp.glow[gKey], x - haloR, y - haloR * SQUASH, haloR * 2, haloR * 2 * SQUASH);

      // Legendary: ring that rolls out over the floor
      if (gKey === "legendary") {
        var ru = (tNow * 0.65 + d.phase) % 1;
        var rRad = 12 + ru * 36;
        ctx.globalAlpha = fade * (1 - ru) * 0.72;
        ctx.drawImage(sp.ring[gKey], x - rRad, y - rRad * SQUASH, rRad * 2, rRad * 2 * SQUASH);
      }

      // Unique: calm pulsing inner halo ring
      if (gKey === "unique") {
        var ur = 18 + pulse * 9;
        ctx.globalAlpha = fade * 0.65;
        ctx.drawImage(sp.ring[gKey], x - ur, y - ur * SQUASH, ur * 2, ur * 2 * SQUASH);
      }

      // Slow rising embers for Legendary & Unique
      if (d.state === 1 && (gKey === "legendary" || gKey === "unique")) {
        d.emberAcc += step * (gKey === "unique" ? 4.8 : 3.4);
        while (d.emberAcc >= 1) {
          d.emberAcc -= 1;
          var ea = Math.random() * Math.PI * 2;
          spawnEmber(
            x + Math.cos(ea) * 10,
            y + Math.sin(ea) * 10 * SQUASH,
            4,
            (Math.random() - 0.5) * 10,
            (Math.random() - 0.5) * 6,
            24 + Math.random() * 20,
            0.95, 6, gKey
          );
        }
      }
    }

    // Pass 2: Distinct vertical beams & silhouettes (half-second recognition)
    for (var j = 0; j < MAX_DROPS; j++) {
      var dr = drops[j];
      if (!dr.active) continue;

      var gk = dr.grade;
      var dx = dr.x, dy = dr.y, pz = dr.z;
      var p2 = 0.5 + 0.5 * Math.sin(tNow * 4.2 + dr.phase);
      var f2 = dr.state === 2 ? (1 - dr.t / 0.3) : (dr.state === 0 ? Math.min(1, dr.t / 0.14) : 1);
      var lift = dr.state === 2 ? (dr.t / 0.3) * 28 : 0;

      if (gk === "common") {
        // Common: small glint on the floor
        var gs = 6 + p2 * 3;
        ctx.globalAlpha = f2 * (0.58 + p2 * 0.4);
        ctx.drawImage(sp.spark[gk], dx - gs, dy - pz - lift - gs, gs * 2, gs * 2);
      }
      else if (gk === "uncommon") {
        // Uncommon: short beam + base glint
        ctx.globalAlpha = f2 * 0.58;
        ctx.drawImage(sp.beam[gk], dx - 10, dy - 38 - pz - lift, 20, 38);
        ctx.globalAlpha = f2 * 0.85;
        ctx.drawImage(sp.spark[gk], dx - 8, dy - 6 - pz - lift, 16, 16);
      }
      else if (gk === "rare") {
        // Rare: medium beam + 1 orbiting spark
        ctx.globalAlpha = f2 * 0.72;
        ctx.drawImage(sp.beam[gk], dx - 14, dy - 68 - pz - lift, 28, 68);
        var ox = dx + Math.cos(tNow * 3 + dr.phase) * 10;
        var oy = dy - 16 - pz - lift + Math.sin(tNow * 3 + dr.phase) * 4;
        ctx.globalAlpha = f2 * 0.9;
        ctx.drawImage(sp.spark[gk], ox - 6, oy - 6, 12, 12);
      }
      else if (gk === "epic") {
        // Epic: tall violet beam + 2 orbiting sparks
        ctx.globalAlpha = f2 * 0.8;
        ctx.drawImage(sp.beam[gk], dx - 18, dy - 98 - pz - lift, 36, 98);
        for (var e = 0; e < 2; e++) {
          var ea2 = tNow * 3.6 + dr.phase + e * Math.PI;
          ctx.drawImage(sp.spark[gk], dx + Math.cos(ea2) * 14 - 7, dy - 24 - pz - lift + Math.sin(ea2) * 5 - 7, 14, 14);
        }
      }
      else if (gk === "legendary") {
        // Legendary: tall pillar of light reaching high
        var lh = 140 + p2 * 14;
        ctx.globalAlpha = f2 * 0.86;
        ctx.drawImage(sp.beam[gk], dx - 22, dy - lh - pz - lift, 44, lh);
        ctx.globalAlpha = f2 * 0.95;
        ctx.drawImage(sp.spark[gk], dx - 11, dy - 10 - pz - lift, 22, 22);
      }
      else if (gk === "unique") {
        // Unique: exclusive levitating rotating diamond star crest + slender bright pillar
        var uh = 132 + p2 * 10;
        ctx.globalAlpha = f2 * 0.72;
        ctx.drawImage(sp.beam[gk], dx - 16, dy - uh - pz - lift, 32, uh);
        ctx.save();
        ctx.translate(dx, dy - 28 - Math.sin(tNow * 2.8 + dr.phase) * 5 - pz - lift);
        ctx.rotate(tNow * 1.15 + dr.phase);
        var cs = 26 + p2 * 4;
        ctx.globalAlpha = f2 * 0.95;
        ctx.drawImage(sp.uniqueCrest, -cs, -cs, cs * 2, cs * 2);
        ctx.restore();
      }
    }

    // Pass 3: Pooled embers
    for (var ei = 0; ei < MAX_EMBERS; ei++) {
      var em = embers[ei];
      if (!em.active) continue;
      em.t += step;
      if (em.t >= em.dur) { em.active = false; continue; }
      em.x += em.vx * step - mx;
      em.y += em.vy * step - my;
      em.z += em.vz * step;
      var eu = em.t / em.dur;
      ctx.globalAlpha = (1 - eu) * 0.85;
      var es = em.s * (1 - eu * 0.4);
      ctx.drawImage(sp.spark[em.grade], em.x - es, em.y - em.z - es, es * 2, es * 2);
    }

    ctx.restore();
    return activeCount;
  }

  /** Looks at what lies on the floor: something new lands, something gone was taken. A great find is called out. */
  var KIND = { PLAIN: "common", FINE: "uncommon", MARKED: "rare", LIVING: "epic", LEGENDARY: "legendary", UNIQUE: "unique" }, seen = {}, zone = null, cheer = null;
  function watch() {
    var key = V.zone + "|" + runNo, now = {}, k;
    if (key !== zone) { zone = key; seen = {}; cheer = null; for (var i = 0; i < MAX_DROPS; i++) drops[i].active = false; }
    for (const l of V.loot) {
      if (!KIND[l.kind]) continue;
      now[l.id] = 1;
      if (!seen[l.id]) { land(l.id, l.x, l.y, KIND[l.kind]); if (l.kind === "LEGENDARY" || l.kind === "UNIQUE") cheer = { s: l.name, g: KIND[l.kind], t: 0 }; }
      else for (const d of drops) if (d.active && d.id === l.id) { d.wx = l.x; d.wy = l.y; }
    }
    for (k in seen) if (!now[k]) taken(k);
    seen = now; draw(g, DT, T);
  }
  function words() {
    if (!cheer) return; cheer.t += DT; var k = cheer.t / 2.8; if (k >= 1) { cheer = null; return; }
    g.globalAlpha = Math.min(1, cheer.t * 5, (1 - k) * 4); g.textAlign = "center"; g.lineWidth = 5; g.strokeStyle = "#05040a"; g.fillStyle = GRADES[cheer.g].hex;
    var y = TOP + 214; g.font = "700 14px Cinzel,Georgia,serif"; var t = cheer.g === "unique" ? "Unique" : "Legendary"; g.strokeText(t, sw / 2, y - 24); g.fillText(t, sw / 2, y - 24);
    var size = 24; do { g.font = "700 " + size-- + "px Cinzel,Georgia,serif"; } while (g.measureText(cheer.s).width > sw - 30 && size > 12); g.strokeText(cheer.s, sw / 2, y); g.fillText(cheer.s, sw / 2, y); g.globalAlpha = 1;
  }
  return { watch: watch, words: words, color: function (k) { return (GRADES[KIND[k]] || GRADES.common).hex; } };
})();
