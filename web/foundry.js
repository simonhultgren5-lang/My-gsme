// The effects of the Bell Foundry, by Grok. They only draw.
const FOUNDRY_FX = (function () {
  "use strict";

  var TAU = Math.PI * 2;
  var MAX_PARTICLES = 200;
  var POUR_HALF_W = 0.13;     // world units (total lane width = 0.26, exact v1 match)
  var MOULD_AFTER_DUR = 0.65; // seconds after impact (exact v1 match)

  // Pre-rendered offscreen sprites (created lazily once, reused via drawImage)
  var sprites = null;

  function makeGlowSprite(stops) {
    var c = document.createElement("canvas");
    c.width = 64;
    c.height = 64;
    var ctx = c.getContext("2d");
    var grad = ctx.createRadialGradient(32, 32, 0, 32, 32, 32);
    for (var i = 0; i < stops.length; i++) {
      grad.addColorStop(stops[i][0], stops[i][1]);
    }
    ctx.fillStyle = grad;
    ctx.fillRect(0, 0, 64, 64);
    return c;
  }

  // Painted dark-fantasy cast-bronze foundry bell (128x144, pivot at (64, 18))
  function makeBellSprite() {
    var c = document.createElement("canvas");
    c.width = 128;
    c.height = 144;
    var ctx = c.getContext("2d");

    // Heavy iron headstock beam / yoke at pivot
    var yokeG = ctx.createLinearGradient(34, 6, 94, 24);
    yokeG.addColorStop(0, "#4c627a");
    yokeG.addColorStop(0.35, "#232a36");
    yokeG.addColorStop(1, "#0d1016");
    ctx.fillStyle = yokeG;
    ctx.beginPath();
    ctx.roundRect ? ctx.roundRect(36, 10, 56, 16, 4) : ctx.rect(36, 10, 56, 16);
    ctx.fill();
    ctx.strokeStyle = "#7aa4ce";
    ctx.lineWidth = 1.4;
    ctx.beginPath();
    ctx.moveTo(38, 11);
    ctx.lineTo(88, 11);
    ctx.stroke();

    // Crown cannon loops holding bell to yoke
    ctx.fillStyle = "#3a2b1c";
    ctx.strokeStyle = "#a3855a";
    ctx.lineWidth = 2;
    ctx.beginPath();
    ctx.arc(54, 29, 8, Math.PI, 0);
    ctx.arc(74, 29, 8, Math.PI, 0);
    ctx.fill();
    ctx.stroke();

    // Main cast-bronze bell body path
    ctx.save();
    ctx.beginPath();
    ctx.moveTo(46, 30);
    ctx.bezierCurveTo(39, 54, 34, 82, 16, 109);
    ctx.quadraticCurveTo(13, 115, 22, 118);
    ctx.quadraticCurveTo(64, 128, 106, 118);
    ctx.quadraticCurveTo(115, 115, 112, 109);
    ctx.bezierCurveTo(94, 82, 89, 54, 82, 30);
    ctx.quadraticCurveTo(64, 25, 46, 30);
    ctx.closePath();

    // Horizontal bronze metallic gradient (moonlight left -> bronze mid -> dark patina right)
    var bodyG = ctx.createLinearGradient(16, 40, 112, 95);
    bodyG.addColorStop(0.0, "#7ea3c7");   // cold moonlight edge catch
    bodyG.addColorStop(0.16, "#b88d56");  // bright weathered bronze
    bodyG.addColorStop(0.40, "#876135");  // rich cast bronze
    bodyG.addColorStop(0.66, "#473522");  // dark patina
    bodyG.addColorStop(0.86, "#25211d");  // deep soot-bronze shadow
    bodyG.addColorStop(1.0, "#3a2b1d");   // subtle rim bounce
    ctx.fillStyle = bodyG;
    ctx.fill();

    // Clip interior details to bell body
    ctx.clip();

    // Subtle dark verdigris / soot patina patches
    var patG = ctx.createRadialGradient(84, 66, 4, 82, 68, 36);
    patG.addColorStop(0, "rgba(28, 42, 40, 0.45)");
    patG.addColorStop(1, "rgba(20, 26, 26, 0)");
    ctx.fillStyle = patG;
    ctx.fillRect(10, 24, 108, 104);

    // Cold blue moonlight specular sweep on upper-left shoulder
    var moonG = ctx.createLinearGradient(22, 30, 58, 84);
    moonG.addColorStop(0, "rgba(186, 222, 255, 0.52)");
    moonG.addColorStop(0.45, "rgba(128, 174, 220, 0.18)");
    moonG.addColorStop(1, "rgba(90, 130, 180, 0)");
    ctx.fillStyle = moonG;
    ctx.beginPath();
    ctx.moveTo(45, 29);
    ctx.bezierCurveTo(38, 56, 33, 82, 18, 108);
    ctx.lineTo(36, 110);
    ctx.bezierCurveTo(46, 82, 50, 56, 56, 30);
    ctx.closePath();
    ctx.fill();

    // Warm forge firelight bounce glowing up onto the flared lower skirt
    var fireG = ctx.createLinearGradient(64, 126, 64, 84);
    fireG.addColorStop(0, "rgba(255, 152, 48, 0.65)");
    fireG.addColorStop(0.55, "rgba(218, 108, 24, 0.22)");
    fireG.addColorStop(1, "rgba(180, 70, 12, 0)");
    ctx.fillStyle = fireG;
    ctx.fillRect(10, 82, 108, 48);

    // Cast raised ornamental inscription bands
    ctx.strokeStyle = "rgba(28, 20, 12, 0.55)";
    ctx.lineWidth = 3;
    ctx.beginPath();
    ctx.moveTo(39, 50);
    ctx.quadraticCurveTo(64, 55, 89, 50);
    ctx.moveTo(31, 86);
    ctx.quadraticCurveTo(64, 94, 97, 86);
    ctx.stroke();

    ctx.strokeStyle = "rgba(226, 190, 130, 0.48)";
    ctx.lineWidth = 1.4;
    ctx.beginPath();
    ctx.moveTo(39, 48);
    ctx.quadraticCurveTo(64, 53, 89, 48);
    ctx.moveTo(31, 84);
    ctx.quadraticCurveTo(64, 92, 97, 84);
    ctx.stroke();

    // Worn bright golden-bronze bottom rim (sound-bow lip)
    var rimG = ctx.createLinearGradient(16, 108, 112, 116);
    rimG.addColorStop(0, "#cde4fa");
    rimG.addColorStop(0.18, "#f7dfa4");
    rimG.addColorStop(0.5, "#d8a454");
    rimG.addColorStop(0.82, "#8f622c");
    rimG.addColorStop(1, "#c98b44");
    ctx.strokeStyle = rimG;
    ctx.lineWidth = 4.2;
    ctx.beginPath();
    ctx.moveTo(16, 112);
    ctx.quadraticCurveTo(64, 124, 112, 112);
    ctx.stroke();

    ctx.restore();

    // Dark hollow underside opening + iron clapper ball
    ctx.beginPath();
    ctx.ellipse(64, 118, 43, 8.5, 0, 0, TAU);
    var mouthG = ctx.createRadialGradient(64, 119, 3, 64, 118, 44);
    mouthG.addColorStop(0, "#0b0806");
    mouthG.addColorStop(0.65, "#23170d");
    mouthG.addColorStop(1, "#5c391a");
    ctx.fillStyle = mouthG;
    ctx.fill();

    // Warm fire reflection inside the bell lip
    ctx.strokeStyle = "rgba(255, 198, 106, 0.72)";
    ctx.lineWidth = 1.6;
    ctx.beginPath();
    ctx.ellipse(64, 118, 43, 8.5, 0, 0.15, Math.PI - 0.15);
    ctx.stroke();

    // Heavy iron clapper ball
    var clapG = ctx.createRadialGradient(61, 123, 1, 64, 125, 8);
    clapG.addColorStop(0, "#ffd992");
    clapG.addColorStop(0.45, "#7b5c38");
    clapG.addColorStop(1, "#181412");
    ctx.fillStyle = clapG;
    ctx.beginPath();
    ctx.arc(64, 125, 7, 0, TAU);
    ctx.fill();

    // Crisp outer silhouette edge
    ctx.strokeStyle = "rgba(12, 10, 8, 0.75)";
    ctx.lineWidth = 1.4;
    ctx.beginPath();
    ctx.moveTo(46, 30);
    ctx.bezierCurveTo(39, 54, 34, 82, 16, 109);
    ctx.quadraticCurveTo(13, 115, 22, 118);
    ctx.quadraticCurveTo(64, 128, 106, 118);
    ctx.quadraticCurveTo(115, 115, 112, 109);
    ctx.bezierCurveTo(94, 82, 89, 54, 82, 30);
    ctx.stroke();

    return c;
  }

  // Painted soot-black cast-iron bell casting mould (144x136, base center at (72, 122))
  function makeMouldSprite() {
    var c = document.createElement("canvas");
    c.width = 144;
    c.height = 136;
    var ctx = c.getContext("2d");

    // Heavy top lifting shackle & iron lug
    ctx.strokeStyle = "#181e28";
    ctx.lineWidth = 7;
    ctx.beginPath();
    ctx.arc(72, 19, 11, Math.PI, 0);
    ctx.stroke();
    ctx.strokeStyle = "#7da6cf";
    ctx.lineWidth = 2;
    ctx.beginPath();
    ctx.arc(72, 19, 11, Math.PI * 1.05, Math.PI * 1.6);
    ctx.stroke();

    // Thick cast-iron mould body with slightly rough/chipped beveled corners
    ctx.save();
    ctx.beginPath();
    ctx.moveTo(39, 28);
    ctx.lineTo(105, 28);
    ctx.lineTo(112, 36);
    ctx.lineTo(123, 76);
    ctx.lineTo(121, 80);
    ctx.lineTo(130, 114);
    ctx.lineTo(122, 122);
    ctx.lineTo(22, 122);
    ctx.lineTo(14, 114);
    ctx.lineTo(23, 79);
    ctx.lineTo(21, 74);
    ctx.lineTo(32, 35);
    ctx.closePath();

    // Soot-black cast-iron metallic gradient
    var ironG = ctx.createLinearGradient(16, 30, 128, 112);
    ironG.addColorStop(0.0, "#495d75");   // cold blue moonlight left edge
    ironG.addColorStop(0.18, "#2a3340");  // gunmetal highlight
    ironG.addColorStop(0.45, "#1b2029");  // soot-black iron
    ironG.addColorStop(0.78, "#101319");  // deep shadow
    ironG.addColorStop(1.0, "#1c2028");   // subtle edge bounce
    ctx.fillStyle = ironG;
    ctx.fill();
    ctx.clip();

    // Cold blue moonlight top bevel wash
    var topLight = ctx.createLinearGradient(32, 26, 72, 62);
    topLight.addColorStop(0, "rgba(164, 206, 248, 0.45)");
    topLight.addColorStop(0.6, "rgba(104, 148, 196, 0.12)");
    topLight.addColorStop(1, "rgba(60, 90, 130, 0)");
    ctx.fillStyle = topLight;
    ctx.fillRect(14, 26, 95, 42);

    // Warm forge under-bounce on bottom skirt
    var underG = ctx.createLinearGradient(72, 124, 72, 92);
    underG.addColorStop(0, "rgba(225, 118, 34, 0.42)");
    underG.addColorStop(0.6, "rgba(155, 72, 18, 0.12)");
    underG.addColorStop(1, "rgba(90, 40, 10, 0)");
    ctx.fillStyle = underG;
    ctx.fillRect(12, 90, 120, 36);

    // Recessed vertical mold-halves parting seam
    ctx.strokeStyle = "rgba(6, 8, 11, 0.85)";
    ctx.lineWidth = 3;
    ctx.beginPath();
    ctx.moveTo(72, 28);
    ctx.lineTo(72, 122);
    ctx.stroke();
    ctx.strokeStyle = "rgba(130, 165, 200, 0.22)";
    ctx.lineWidth = 1.2;
    ctx.beginPath();
    ctx.moveTo(70, 28);
    ctx.lineTo(70, 122);
    ctx.stroke();

    // Two heavy riveted iron clamping bands
    var bands = [
      { y: 53, h: 12 },
      { y: 92, h: 13 }
    ];
    for (var b = 0; b < bands.length; b++) {
      var by = bands[b].y;
      var bh = bands[b].h;
      var bg = ctx.createLinearGradient(16, by, 128, by + bh);
      bg.addColorStop(0, "#5c6d80");
      bg.addColorStop(0.25, "#313a47");
      bg.addColorStop(0.7, "#181d25");
      bg.addColorStop(1, "#2a2724");
      ctx.fillStyle = bg;
      ctx.fillRect(12, by, 120, bh);

      // Band top moonlight edge & bottom dark cast shadow
      ctx.fillStyle = "rgba(168, 206, 242, 0.35)";
      ctx.fillRect(12, by, 120, 1.5);
      ctx.fillStyle = "rgba(4, 6, 9, 0.75)";
      ctx.fillRect(12, by + bh, 120, 2.5);

      // Raised rivets along band
      var rivetXs = [32, 48, 63, 81, 96, 112];
      for (var r = 0; r < rivetXs.length; r++) {
        var rx = rivetXs[r];
        var ry = by + bh * 0.5;
        ctx.fillStyle = "#0b0e13";
        ctx.beginPath();
        ctx.arc(rx + 1, ry + 1.2, 3.1, 0, TAU);
        ctx.fill();
        ctx.fillStyle = rx < 72 ? "#6f86a0" : "#3a4350";
        ctx.beginPath();
        ctx.arc(rx, ry, 2.6, 0, TAU);
        ctx.fill();
        ctx.fillStyle = rx < 72 ? "#c4dff8" : "#7b8c9e";
        ctx.beginPath();
        ctx.arc(rx - 0.8, ry - 0.8, 0.9, 0, TAU);
        ctx.fill();
      }
    }

    // Subtle bronze-rust patina around lower flange
    ctx.strokeStyle = "rgba(166, 112, 54, 0.38)";
    ctx.lineWidth = 2;
    ctx.beginPath();
    ctx.moveTo(18, 116);
    ctx.lineTo(126, 116);
    ctx.stroke();

    ctx.restore();

    // Crisp dark silhouette + upper-left cold moonlight rim edge
    ctx.strokeStyle = "rgba(8, 10, 14, 0.9)";
    ctx.lineWidth = 2;
    ctx.beginPath();
    ctx.moveTo(39, 28);
    ctx.lineTo(105, 28);
    ctx.lineTo(112, 36);
    ctx.lineTo(123, 76);
    ctx.lineTo(121, 80);
    ctx.lineTo(130, 114);
    ctx.lineTo(122, 122);
    ctx.lineTo(22, 122);
    ctx.lineTo(14, 114);
    ctx.lineTo(23, 79);
    ctx.lineTo(21, 74);
    ctx.lineTo(32, 35);
    ctx.closePath();
    ctx.stroke();

    ctx.strokeStyle = "rgba(165, 210, 250, 0.65)";
    ctx.lineWidth = 1.6;
    ctx.beginPath();
    ctx.moveTo(16, 113);
    ctx.lineTo(23, 79);
    ctx.lineTo(32, 35);
    ctx.lineTo(39, 28);
    ctx.lineTo(96, 28);
    ctx.stroke();

    return c;
  }

  // Painted heavy forged-iron chain link pair (32x48, tile height = 34)
  function makeChainLinkSprite() {
    var c = document.createElement("canvas");
    c.width = 32;
    c.height = 48;
    var ctx = c.getContext("2d");

    // Back side-on link
    var barG = ctx.createLinearGradient(11, 20, 21, 46);
    barG.addColorStop(0, "#6d88a6");
    barG.addColorStop(0.45, "#28313d");
    barG.addColorStop(1, "#0d1117");
    ctx.fillStyle = barG;
    ctx.beginPath();
    ctx.roundRect ? ctx.roundRect(12, 22, 8, 24, 4) : ctx.rect(12, 22, 8, 24);
    ctx.fill();
    ctx.strokeStyle = "#080a0e";
    ctx.lineWidth = 1.2;
    ctx.stroke();

    // Front thick oval forged link
    ctx.lineWidth = 6.5;
    ctx.strokeStyle = "#161b23";
    ctx.beginPath();
    ctx.ellipse(16, 16, 7.5, 12.5, 0, 0, TAU);
    ctx.stroke();

    var linkG = ctx.createLinearGradient(7, 4, 25, 28);
    linkG.addColorStop(0.0, "#9bc2e8");
    linkG.addColorStop(0.32, "#4a5a6e");
    linkG.addColorStop(0.7, "#1e242e");
    linkG.addColorStop(1.0, "#4c3824");
    ctx.lineWidth = 4.2;
    ctx.strokeStyle = linkG;
    ctx.beginPath();
    ctx.ellipse(16, 16, 7.5, 12.5, 0, 0, TAU);
    ctx.stroke();

    // Tiny upper-left moonlight glint
    ctx.lineWidth = 1.3;
    ctx.strokeStyle = "rgba(196, 228, 255, 0.72)";
    ctx.beginPath();
    ctx.ellipse(16, 16, 7.5, 12.5, 0, Math.PI * 0.9, Math.PI * 1.48);
    ctx.stroke();

    return c;
  }

  // Painted thick curved cast-bronze shards with dark patina + bright broken fracture edge
  function makeShardSprites() {
    var shapes = [
      // 4 distinct asymmetric curved bronze shell fragments
      [[-14, -7], [5, -13], [16, -2], [9, 11], [-8, 12], [-15, 3]],
      [[-15, -4], [-2, -13], [14, -8], [13, 6], [1, 13], [-12, 8]],
      [[-12, -10], [8, -11], [15, 1], [6, 12], [-10, 9], [-14, -1]],
      [[-16, -2], [-4, -12], [13, -7], [15, 4], [2, 11], [-11, 7]]
    ];
    var list = [];
    for (var s = 0; s < shapes.length; s++) {
      var c = document.createElement("canvas");
      c.width = 48;
      c.height = 48;
      var ctx = c.getContext("2d");
      var pts = shapes[s];

      ctx.save();
      ctx.translate(24, 24);

      // Thick dark underside bevel (gives chunk thickness)
      ctx.beginPath();
      for (var i = 0; i < pts.length; i++) {
        var bx = pts[i][0] + 2.2;
        var by = pts[i][1] + 2.6;
        if (i === 0) ctx.moveTo(bx, by);
        else ctx.lineTo(bx, by);
      }
      ctx.closePath();
      ctx.fillStyle = "#1c130b";
      ctx.fill();

      // Main curved patina outer face
      ctx.beginPath();
      for (var j = 0; j < pts.length; j++) {
        if (j === 0) ctx.moveTo(pts[j][0], pts[j][1]);
        else ctx.lineTo(pts[j][0], pts[j][1]);
      }
      ctx.closePath();
      var gPat = ctx.createLinearGradient(-15, -12, 15, 12);
      gPat.addColorStop(0.0, "#859cb3"); // subtle cold moonlight sheen on curved lip
      gPat.addColorStop(0.22, "#9a7140");
      gPat.addColorStop(0.58, "#583d20");
      gPat.addColorStop(1.0, "#2d2013");
      ctx.fillStyle = gPat;
      ctx.fill();

      // Inner dark verdigris/cast pit texture
      ctx.fillStyle = "rgba(24, 34, 32, 0.35)";
      ctx.beginPath();
      ctx.ellipse(-2, 1, 7, 4, 0.4, 0, TAU);
      ctx.fill();

      // Bright freshly-broken golden-bronze fracture edge along 2 jagged segments
      ctx.lineCap = "round";
      ctx.lineJoin = "round";
      ctx.beginPath();
      ctx.moveTo(pts[0][0], pts[0][1]);
      ctx.lineTo(pts[1][0], pts[1][1]);
      ctx.lineTo(pts[2][0], pts[2][1]);
      ctx.strokeStyle = "#f9e0a2";
      ctx.lineWidth = 2.8;
      ctx.stroke();

      ctx.beginPath();
      ctx.moveTo(pts[0][0], pts[0][1]);
      ctx.lineTo(pts[1][0], pts[1][1]);
      ctx.strokeStyle = "#fff5d6";
      ctx.lineWidth = 1.2;
      ctx.stroke();

      // Dark outline on opposite patina edge
      ctx.beginPath();
      ctx.moveTo(pts[2][0], pts[2][1]);
      for (var k = 3; k < pts.length; k++) ctx.lineTo(pts[k][0], pts[k][1]);
      ctx.lineTo(pts[0][0], pts[0][1]);
      ctx.strokeStyle = "rgba(14, 10, 7, 0.85)";
      ctx.lineWidth = 1.4;
      ctx.stroke();

      ctx.restore();
      list.push(c);
    }
    return list;
  }

  // Pre-rendered soft multi-lobe vapour puff sprites (3 organic variants, 96x96)
  // Translucent cold moonlight blue-grey + subtle warm under-tint, NEVER opaque white blobs
  function makeSteamPuffSprites() {
    var configs = [
      [
        [44, 42, 34, "rgba(182, 214, 244, 0.24)", "rgba(116, 158, 202, 0.08)"],
        [58, 48, 28, "rgba(160, 196, 232, 0.20)", "rgba(96, 138, 184, 0.06)"],
        [36, 54, 24, "rgba(212, 190, 166, 0.13)", "rgba(155, 136, 118, 0.04)"],
        [52, 34, 22, "rgba(205, 230, 252, 0.18)", "rgba(130, 172, 214, 0.05)"]
      ],
      [
        [48, 48, 36, "rgba(170, 206, 238, 0.22)", "rgba(104, 148, 194, 0.07)"],
        [34, 42, 25, "rgba(196, 224, 250, 0.19)", "rgba(124, 166, 208, 0.05)"],
        [60, 56, 24, "rgba(206, 182, 156, 0.12)", "rgba(148, 128, 110, 0.03)"]
      ],
      [
        [46, 44, 30, "rgba(188, 220, 248, 0.23)", "rgba(118, 162, 206, 0.07)"],
        [60, 42, 24, "rgba(154, 192, 228, 0.18)", "rgba(94, 136, 180, 0.05)"],
        [40, 58, 26, "rgba(200, 180, 158, 0.12)", "rgba(135, 120, 108, 0.03)"],
        [32, 46, 20, "rgba(208, 232, 254, 0.16)", "rgba(128, 170, 212, 0.04)"]
      ]
    ];
    var list = [];
    for (var i = 0; i < configs.length; i++) {
      var c = document.createElement("canvas");
      c.width = 96;
      c.height = 96;
      var ctx = c.getContext("2d");
      var lobes = configs[i];
      for (var j = 0; j < lobes.length; j++) {
        var lb = lobes[j];
        var rg = ctx.createRadialGradient(lb[0], lb[1], 0, lb[0], lb[1], lb[2]);
        rg.addColorStop(0.0, lb[3]);
        rg.addColorStop(0.55, lb[4]);
        rg.addColorStop(1.0, "rgba(100, 140, 180, 0)");
        ctx.fillStyle = rg;
        ctx.fillRect(0, 0, 96, 96);
      }
      list.push(c);
    }
    return list;
  }

  function ensureSprites() {
    if (sprites) return sprites;
    sprites = {
      amber: makeGlowSprite([
        [0.0, "rgba(255, 198, 92, 0.85)"],
        [0.35, "rgba(235, 118, 28, 0.42)"],
        [0.72, "rgba(170, 62, 12, 0.12)"],
        [1.0, "rgba(120, 36, 8, 0)"]
      ]),
      gold: makeGlowSprite([
        [0.0, "rgba(255, 245, 200, 0.92)"],
        [0.3, "rgba(255, 196, 88, 0.45)"],
        [0.7, "rgba(218, 122, 32, 0.1)"],
        [1.0, "rgba(180, 80, 15, 0)"]
      ]),
      steam: makeGlowSprite([
        [0.0, "rgba(195, 226, 252, 0.34)"],
        [0.45, "rgba(122, 170, 218, 0.13)"],
        [1.0, "rgba(80, 125, 175, 0)"]
      ]),
      danger: makeGlowSprite([
        [0.0, "rgba(232, 46, 38, 0.42)"],
        [0.5, "rgba(196, 26, 22, 0.14)"],
        [1.0, "rgba(160, 18, 16, 0)"]
      ]),
      bell: makeBellSprite(),
      mould: makeMouldSprite(),
      chainLink: makeChainLinkSprite(),
      shards: makeShardSprites(),
      steamPuffs: makeSteamPuffSprites()
    };
    return sprites;
  }

  // Deterministic fast PRNG per effect seed (keeps drawFloor/drawAir 100% deterministic)
  var seedCounter = 1337;
  function nextSeed() {
    seedCounter = (seedCounter * 1664525 + 1013904223) >>> 0;
    return seedCounter;
  }
  function hash01(n) {
    var x = Math.sin(n * 127.1 + 311.7) * 43758.5453123;
    return x - Math.floor(x);
  }

  // Pre-allocated particle pool (strictly <= 200 particles)
  var particles = new Array(MAX_PARTICLES);
  for (var pi = 0; pi < MAX_PARTICLES; pi++) {
    particles[pi] = {
      active: false,
      kind: 0, // 0=spark, 1=dust, 2=steam wisp, 3=painted bronze shard, 4=ember
      x: 0, y: 0, z: 0,
      vx: 0, vy: 0, vz: 0,
      age: 0, life: 0.4,
      size: 1, rot: 0, vrot: 0,
      variant: 0,
      c1: "", c2: "",
      bounced: false
    };
  }
  var activeParticleCount = 0;
  var particleScanIdx = 0;

  function spawnParticle(kind, x, y, z, vx, vy, vz, life, size, rot, vrot, c1, c2, variant) {
    if (activeParticleCount >= MAX_PARTICLES || life <= 0.001) return;
    for (var tries = 0; tries < MAX_PARTICLES; tries++) {
      var idx = (particleScanIdx + tries) % MAX_PARTICLES;
      var p = particles[idx];
      if (!p.active) {
        p.active = true;
        p.kind = kind;
        p.x = x; p.y = y; p.z = z;
        p.vx = vx; p.vy = vy; p.vz = vz;
        p.age = 0;
        p.life = life;
        p.size = size;
        p.rot = rot;
        p.vrot = vrot;
        p.variant = variant || 0;
        p.c1 = c1;
        p.c2 = c2;
        p.bounced = false;
        activeParticleCount++;
        particleScanIdx = (idx + 1) % MAX_PARTICLES;
        return;
      }
    }
  }

  var effects = [];

  function measureScale(toScreen, x, y) {
    var p0 = toScreen(x, y);
    var px = toScreen(x + 1, y);
    var py = toScreen(x, y + 1);
    var sx = Math.hypot(px[0] - p0[0], px[1] - p0[1]);
    var sy = Math.hypot(py[0] - p0[0], py[1] - p0[1]);
    var s = 0.5 * (sx + sy);
    return s > 1 ? s : 100;
  }

  // Exact world-space geometry path builders (shared by warnings & drawHitShapes)
  function pathCircle(g, toScreen, cx, cy, r, segs) {
    var n = segs || 36;
    g.beginPath();
    for (var i = 0; i <= n; i++) {
      var a = (i / n) * TAU;
      var pt = toScreen(cx + Math.cos(a) * r, cy + Math.sin(a) * r);
      if (i === 0) g.moveTo(pt[0], pt[1]);
      else g.lineTo(pt[0], pt[1]);
    }
    g.closePath();
  }

  function pathPourRect(g, toScreen, x, y, angle, len, halfW, startFrac, endFrac) {
    var dx = Math.cos(angle);
    var dy = Math.sin(angle);
    var px = -dy * halfW;
    var py = dx * halfW;
    var s0 = len * (startFrac || 0);
    var s1 = len * (endFrac === undefined ? 1 : endFrac);
    var p0 = toScreen(x + dx * s0 + px, y + dy * s0 + py);
    var p1 = toScreen(x + dx * s1 + px, y + dy * s1 + py);
    var p2 = toScreen(x + dx * s1 - px, y + dy * s1 - py);
    var p3 = toScreen(x + dx * s0 - px, y + dy * s0 - py);
    g.beginPath();
    g.moveTo(p0[0], p0[1]);
    g.lineTo(p1[0], p1[1]);
    g.lineTo(p2[0], p2[1]);
    g.lineTo(p3[0], p3[1]);
    g.closePath();
  }

  function pathSector(g, toScreen, x, y, angle, half, len, segs) {
    var n = segs || 24;
    var origin = toScreen(x, y);
    g.beginPath();
    g.moveTo(origin[0], origin[1]);
    for (var i = 0; i <= n; i++) {
      var a = angle - half + (i / n) * (half * 2);
      var pt = toScreen(x + Math.cos(a) * len, y + Math.sin(a) * len);
      g.lineTo(pt[0], pt[1]);
    }
    g.closePath();
  }

  // Uneven organic molten path strictly inside the exact pour rectangle (never > halfW)
  function pathMoltenOrganic(g, toScreen, x, y, angle, len, halfW, reachFrac, seed, insetScale) {
    var dx = Math.cos(angle);
    var dy = Math.sin(angle);
    var px = -dy;
    var py = dx;
    var maxDist = len * clamp01(reachFrac);
    if (maxDist <= 0.005) return false;

    var steps = 12;
    var scale = insetScale === undefined ? 1.0 : insetScale;
    g.beginPath();

    // Left uneven edge (0 -> maxDist)
    for (var i = 0; i <= steps; i++) {
      var f = i / steps;
      var dist = maxDist * f;
      var taper = (i === steps && reachFrac < 0.99) ? 0.72 : 1.0;
      var edgeNoise = 0.80 + 0.20 * hash01(seed + i * 17.3);
      var w = halfW * scale * edgeNoise * taper;
      var pt = toScreen(x + dx * dist + px * w, y + dy * dist + py * w);
      if (i === 0) g.moveTo(pt[0], pt[1]);
      else g.lineTo(pt[0], pt[1]);
    }

    // Rounded organic molten nose at front
    var tipW = halfW * scale * 0.42;
    var noseDist = maxDist;
    var n1 = toScreen(x + dx * noseDist + px * tipW, y + dy * noseDist + py * tipW);
    var n2 = toScreen(x + dx * noseDist - px * tipW, y + dy * noseDist - py * tipW);
    g.lineTo(n1[0], n1[1]);
    g.lineTo(n2[0], n2[1]);

    // Right uneven edge (maxDist -> 0)
    for (var j = steps; j >= 0; j--) {
      var f2 = j / steps;
      var dist2 = maxDist * f2;
      var taper2 = (j === steps && reachFrac < 0.99) ? 0.72 : 1.0;
      var edgeNoise2 = 0.80 + 0.20 * hash01(seed + 200 + j * 19.7);
      var w2 = halfW * scale * edgeNoise2 * taper2;
      var pt2 = toScreen(x + dx * dist2 - px * w2, y + dy * dist2 - py * w2);
      g.lineTo(pt2[0], pt2[1]);
    }
    g.closePath();
    return true;
  }

  function clamp01(v) {
    return v < 0 ? 0 : (v > 1 ? 1 : v);
  }

  function easeOutCubic(t) {
    var u = 1 - t;
    return 1 - u * u * u;
  }

  function easeInQuad(t) {
    return t * t;
  }

  // ---- Effect constructors (exact v1 signatures, timings & sizes) ----------

  function toll(x, y, r) {
    effects.push({
      type: "toll",
      x: x, y: y, r: r,
      age: 0,
      warnDur: 1.0,
      actDur: 0.7,
      totalDur: 1.7,
      seed: nextSeed(),
      burstDone: false,
      emitAcc: 0
    });
  }

  function pour(x, y, angle, len) {
    var made;
    effects.push(made = {
      type: "pour",
      x: x, y: y,
      angle: angle,
      len: len,
      halfW: POUR_HALF_W,
      age: 0,
      warnDur: 1.1,
      pourDur: 0.5,
      coolDur: 4.0,
      totalDur: 5.6,
      seed: nextSeed(),
      emitAcc: 0
    });
    return made;
  }

  function mould(x, y, r) {
    var made;
    effects.push(made = {
      type: "mould",
      x: x, y: y, r: r,
      age: 0,
      warnDur: 1.2,
      actDur: MOULD_AFTER_DUR,
      totalDur: 1.2 + MOULD_AFTER_DUR,
      seed: nextSeed(),
      impactDone: false
    });
    return made;
  }

  function steam(x, y, angle, half, len) {
    effects.push({
      type: "steam",
      x: x, y: y,
      angle: angle,
      half: half,
      len: len,
      age: 0,
      warnDur: 0.8,
      actDur: 0.9,
      totalDur: 1.7,
      seed: nextSeed(),
      emitAcc: 0
    });
  }

  function crack(x, y) {
    var s = nextSeed();
    effects.push({
      type: "crack",
      x: x, y: y,
      age: 0,
      totalDur: 0.6,
      seed: s
    });

    // Spawn tumbling painted curved bronze shards + crisp fracture sparks
    var shardCount = activeParticleCount > 150 ? 6 : 11;
    for (var i = 0; i < shardCount; i++) {
      var a = (i / shardCount) * TAU + (hash01(s + i * 3) - 0.5) * 0.45;
      var spd = 0.36 + hash01(s + i * 7) * 0.44;
      var vz = 0.48 + hash01(s + i * 11) * 0.45;
      var life = 0.40 + hash01(s + i * 13) * 0.19;
      spawnParticle(
        3,
        x + Math.cos(a) * 0.03,
        y + Math.sin(a) * 0.03,
        0.07 + hash01(s + i * 17) * 0.05,
        Math.cos(a) * spd,
        Math.sin(a) * spd,
        vz,
        life,
        0.042 + hash01(s + i * 19) * 0.026,
        hash01(s + i * 23) * TAU,
        (hash01(s + i * 29) - 0.5) * 16,
        "", "",
        i & 3
      );
    }
    var sparkCount = activeParticleCount > 160 ? 5 : 10;
    for (var j = 0; j < sparkCount; j++) {
      var sa = hash01(s + 100 + j * 5) * TAU;
      var sspd = 0.55 + hash01(s + 100 + j * 9) * 0.65;
      spawnParticle(
        0,
        x, y, 0.08,
        Math.cos(sa) * sspd,
        Math.sin(sa) * sspd,
        0.3 + hash01(s + 100 + j * 13) * 0.55,
        0.22 + hash01(s + 100 + j * 17) * 0.22,
        1.0,
        0, 0,
        "#fff0b8", "#ff9d3b",
        0
      );
    }
  }

  // ---- Step simulation (100% dt-driven) ------------------------------------

  function step(dt) {
    if (!dt || dt <= 0) return;

    for (var i = effects.length - 1; i >= 0; i--) {
      var e = effects[i];
      e.age += dt;
      var rem = e.totalDur - e.age;

      if (e.age >= e.totalDur) {
        effects.splice(i, 1);
        continue;
      }

      if (e.type === "toll") {
        if (e.age >= e.warnDur) {
          var tAct = (e.age - e.warnDur) / e.actDur;
          if (!e.burstDone) {
            e.burstDone = true;
            var sc = activeParticleCount > 155 ? 6 : 12;
            for (var k = 0; k < sc; k++) {
              var ang = (k / sc) * TAU + hash01(e.seed + k * 7) * 0.25;
              var spd = (e.r / e.actDur) * (0.75 + hash01(e.seed + k * 11) * 0.35);
              var pLife = Math.min(rem, 0.28 + hash01(e.seed + k * 13) * 0.22);
              spawnParticle(
                0,
                e.x + Math.cos(ang) * 0.04,
                e.y + Math.sin(ang) * 0.04,
                0.03,
                Math.cos(ang) * spd,
                Math.sin(ang) * spd,
                0.15 + hash01(e.seed + k * 17) * 0.2,
                pLife,
                0.9, 0, 0,
                "#ffefb8", "#d98f38", 0
              );
            }
          }
          e.emitAcc += dt * 16;
          while (e.emitAcc >= 1) {
            e.emitAcc -= 1;
            var curR = e.r * easeOutCubic(clamp01(tAct));
            var ra = hash01(e.seed + e.age * 97 + e.emitAcc * 13) * TAU;
            var pL = Math.min(rem, 0.22);
            spawnParticle(
              1,
              e.x + Math.cos(ra) * curR,
              e.y + Math.sin(ra) * curR,
              0.01,
              Math.cos(ra) * 0.16,
              Math.sin(ra) * 0.16,
              0.12,
              pL,
              0.85, ra, 0,
              "#c79f68", "#6d5840", 0
            );
          }
        }
      } else if (e.type === "pour") {
        var dx = Math.cos(e.angle);
        var dy = Math.sin(e.angle);
        var px = -dy;
        var py = dx;
        if (e.age >= e.warnDur && e.age < e.warnDur + e.pourDur) {
          var pFrac = (e.age - e.warnDur) / e.pourDur;
          var frontDist = e.len * easeOutCubic(clamp01(pFrac));
          e.emitAcc += dt * 32;
          while (e.emitAcc >= 1) {
            e.emitAcc -= 1;
            var lat = (hash01(e.seed + e.age * 131 + e.emitAcc * 7) - 0.5) * 2 * e.halfW * 0.8;
            var side = (hash01(e.seed + e.age * 71 + e.emitAcc * 19) - 0.5) * 0.5;
            var lifeP = Math.min(rem, 0.24 + hash01(e.seed + e.age * 43) * 0.16);
            spawnParticle(
              0,
              e.x + dx * frontDist + px * lat,
              e.y + dy * frontDist + py * lat,
              0.02,
              dx * 0.42 + px * side,
              dy * 0.42 + py * side,
              0.38 + hash01(e.seed + e.age * 59) * 0.35,
              lifeP,
              1.0, 0, 0,
              "#fff2c2", "#ff8d24", 0
            );
          }
        } else if (e.age >= e.warnDur + e.pourDur) {
          var cFrac = (e.age - e.warnDur - e.pourDur) / e.coolDur;
          if (cFrac < 0.82) {
            e.emitAcc += dt * (6 * (1 - cFrac));
            while (e.emitAcc >= 1) {
              e.emitAcc -= 1;
              var along = hash01(e.seed + e.age * 61 + e.emitAcc * 11) * e.len;
              var across = (hash01(e.seed + e.age * 89 + e.emitAcc * 17) - 0.5) * 2 * e.halfW * 0.78;
              var eLife = Math.min(rem, 0.45 + hash01(e.seed + e.age * 37) * 0.35);
              spawnParticle(
                4,
                e.x + dx * along + px * across,
                e.y + dy * along + py * across,
                0.01,
                (hash01(e.seed + e.age * 29) - 0.5) * 0.08,
                (hash01(e.seed + e.age * 53) - 0.5) * 0.08,
                0.28 + hash01(e.seed + e.age * 67) * 0.22,
                eLife,
                1.0, 0, 0,
                "#ffd980", "#ff7a18", 0
              );
            }
          }
        }
      } else if (e.type === "mould") {
        if (e.age >= e.warnDur && !e.impactDone) {
          e.impactDone = true;
          var spCount = activeParticleCount > 150 ? 8 : 16;
          for (var m = 0; m < spCount; m++) {
            var ma = (m / spCount) * TAU + (hash01(e.seed + m * 5) - 0.5) * 0.3;
            var mspd = (0.45 + hash01(e.seed + m * 9) * 0.65) * (e.r / 0.3);
            var ml = Math.min(rem, 0.3 + hash01(e.seed + m * 13) * 0.3);
            spawnParticle(
              0,
              e.x + Math.cos(ma) * e.r * 0.4,
              e.y + Math.sin(ma) * e.r * 0.4,
              0.03,
              Math.cos(ma) * mspd,
              Math.sin(ma) * mspd,
              0.42 + hash01(e.seed + m * 17) * 0.52,
              ml,
              1.05, 0, 0,
              "#ffefc2", "#ff9630", 0
            );
          }
          var dCount = activeParticleCount > 165 ? 5 : 12;
          for (var d = 0; d < dCount; d++) {
            var da = (d / dCount) * TAU + hash01(e.seed + 50 + d * 7) * 0.35;
            var dspd = 0.28 + hash01(e.seed + 50 + d * 11) * 0.32;
            var dl = Math.min(rem, 0.38 + hash01(e.seed + 50 + d * 13) * 0.24);
            spawnParticle(
              1,
              e.x + Math.cos(da) * e.r * 0.52,
              e.y + Math.sin(da) * e.r * 0.52,
              0.02,
              Math.cos(da) * dspd,
              Math.sin(da) * dspd,
              0.18 + hash01(e.seed + 50 + d * 17) * 0.14,
              dl,
              1.15, da, 0,
              "#8b96a6", "#444c59", 0
            );
          }
        }
      } else if (e.type === "steam") {
        if (e.age < e.warnDur) {
          // Tiny hissing nozzle wisps strictly within the cone
          e.emitAcc += dt * 8;
          while (e.emitAcc >= 1) {
            e.emitAcc -= 1;
            var wa = e.angle + (hash01(e.seed + e.age * 73 + e.emitAcc * 5) - 0.5) * e.half * 0.7;
            var wSpd = Math.min(0.45, e.len * 1.1);
            var wl = Math.min(e.warnDur - e.age + 0.05, (e.len * 0.25) / wSpd, 0.18);
            spawnParticle(
              2,
              e.x, e.y, 0.03,
              Math.cos(wa) * wSpd,
              Math.sin(wa) * wSpd,
              0.04,
              wl,
              0.65, wa, 0,
              "#b8daf5", "#6e9ec9", 0
            );
          }
        } else {
          // Fast fine steam streaks strictly constrained inside cone length & angle
          var bFrac = (e.age - e.warnDur) / e.actDur;
          var rate = bFrac < 0.78 ? 22 : 8;
          e.emitAcc += dt * rate;
          while (e.emitAcc >= 1) {
            e.emitAcc -= 1;
            var u = hash01(e.seed + e.age * 113 + e.emitAcc * 9) * 2 - 1;
            var sa2 = e.angle + u * e.half * 0.82;
            var speed = (e.len / 0.36) * (0.85 + hash01(e.seed + e.age * 47 + e.emitAcc * 3) * 0.28);
            var maxTravelTime = (e.len * 0.86) / speed;
            var sLife = Math.min(rem, maxTravelTime);
            spawnParticle(
              2,
              e.x + Math.cos(sa2) * 0.03,
              e.y + Math.sin(sa2) * 0.03,
              0.03 + hash01(e.seed + e.age * 31) * 0.04,
              Math.cos(sa2) * speed,
              Math.sin(sa2) * speed,
              0.03,
              sLife,
              0.9 + hash01(e.seed + e.age * 83) * 0.4,
              sa2, 0,
              "#cce6fc", "#76aad8", 0
            );
          }
        }
      }
    }

    // Advance particles
    for (var pIdx = 0; pIdx < MAX_PARTICLES; pIdx++) {
      var p = particles[pIdx];
      if (!p.active) continue;
      p.age += dt;
      if (p.age >= p.life) {
        p.active = false;
        activeParticleCount--;
        continue;
      }

      if (p.kind === 0) {
        p.vz -= 2.1 * dt;
        var drag0 = Math.max(0, 1 - 1.4 * dt);
        p.vx *= drag0;
        p.vy *= drag0;
        p.x += p.vx * dt;
        p.y += p.vy * dt;
        p.z += p.vz * dt;
        if (p.z < 0) {
          p.z = 0;
          p.vz = -p.vz * 0.35;
          p.vx *= 0.7;
          p.vy *= 0.7;
        }
      } else if (p.kind === 1) {
        var drag1 = Math.max(0, 1 - 2.6 * dt);
        p.vx *= drag1;
        p.vy *= drag1;
        p.x += p.vx * dt;
        p.y += p.vy * dt;
        p.z += p.vz * dt;
        p.vz *= drag1;
      } else if (p.kind === 2) {
        p.x += p.vx * dt;
        p.y += p.vy * dt;
        p.z += p.vz * dt;
      } else if (p.kind === 3) {
        p.vz -= 2.8 * dt;
        p.x += p.vx * dt;
        p.y += p.vy * dt;
        p.z += p.vz * dt;
        p.rot += p.vrot * dt;
        if (p.z < 0) {
          p.z = 0;
          if (!p.bounced) {
            p.bounced = true;
            p.vz = Math.abs(p.vz) * 0.38;
            p.vx *= 0.55;
            p.vy *= 0.55;
            p.vrot *= 0.5;
          } else {
            p.vz = 0;
            p.vx *= Math.max(0, 1 - 6 * dt);
            p.vy *= Math.max(0, 1 - 6 * dt);
            p.vrot *= Math.max(0, 1 - 6 * dt);
          }
        }
      } else if (p.kind === 4) {
        p.x += p.vx * dt;
        p.y += p.vy * dt;
        p.z += p.vz * dt;
      }
    }
  }

  // ---- Shared Draw Helpers -------------------------------------------------

  function drawGlow(g, sprite, sx, sy, radiusPx, alpha) {
    if (alpha <= 0.01 || radiusPx <= 0.5) return;
    g.globalAlpha = alpha;
    g.drawImage(sprite, sx - radiusPx, sy - radiusPx, radiusPx * 2, radiusPx * 2);
  }

  // ==========================================================================
  // FLOOR LAYER: warnings, mould shadow, molten/cooling lane, sonic rings, floor cracks
  // ==========================================================================

  function drawTollFloor(g, toScreen, e, spr) {
    var scale = measureScale(toScreen, e.x, e.y);
    var lw = Math.max(1.2, scale * 0.012);
    var center = toScreen(e.x, e.y);

    if (e.age < e.warnDur) {
      var u = clamp01(e.age / e.warnDur);
      var pulse = 0.5 + 0.5 * Math.sin(u * TAU * 3);

      // Exact red danger footprint
      pathCircle(g, toScreen, e.x, e.y, e.r, 40);
      g.fillStyle = "rgba(224, 42, 34, " + (0.08 + u * 0.14 + pulse * 0.03).toFixed(3) + ")";
      g.fill();
      g.lineWidth = lw * 1.4;
      g.strokeStyle = "rgba(236, 56, 46, " + (0.65 + u * 0.35).toFixed(3) + ")";
      g.stroke();

      // Expanding timing ring inside exact circle
      var innerR = e.r * easeInQuad(u);
      if (innerR > 0.01) {
        pathCircle(g, toScreen, e.x, e.y, innerR, 32);
        g.lineWidth = lw;
        g.strokeStyle = "rgba(248, 92, 74, " + (0.35 + u * 0.5).toFixed(3) + ")";
        g.stroke();
      }

      // Harmonic radial tick marks around the perimeter
      g.beginPath();
      for (var t = 0; t < 12; t++) {
        var ang = (t / 12) * TAU + u * 0.25;
        var pOut = toScreen(e.x + Math.cos(ang) * e.r, e.y + Math.sin(ang) * e.r);
        var pIn = toScreen(e.x + Math.cos(ang) * (e.r * 0.88), e.y + Math.sin(ang) * (e.r * 0.88));
        g.moveTo(pOut[0], pOut[1]);
        g.lineTo(pIn[0], pIn[1]);
      }
      g.lineWidth = lw * 0.9;
      g.strokeStyle = "rgba(236, 66, 54, " + (0.45 + u * 0.4).toFixed(3) + ")";
      g.stroke();
    } else {
      var v = clamp01((e.age - e.warnDur) / e.actDur);
      var fade = 1 - v;
      var waveR = e.r * easeOutCubic(v);
      var trailR = e.r * easeOutCubic(Math.max(0, v - 0.16));

      g.save();
      g.globalCompositeOperation = "lighter";
      drawGlow(g, spr.gold, center[0], center[1], scale * 0.22 * (1 - v * 0.6), 0.52 * fade);
      g.restore();

      // Primary rippling sonic ring (strictly <= e.r)
      g.beginPath();
      var segs = 48;
      var amp = e.r * 0.025 * Math.sin(v * Math.PI);
      for (var i = 0; i <= segs; i++) {
        var a = (i / segs) * TAU;
        var ripple = Math.sin(a * 8 - v * 16) * amp;
        var rr = Math.min(e.r, Math.max(0.01, waveR + ripple));
        var pt = toScreen(e.x + Math.cos(a) * rr, e.y + Math.sin(a) * rr);
        if (i === 0) g.moveTo(pt[0], pt[1]);
        else g.lineTo(pt[0], pt[1]);
      }
      g.closePath();
      g.lineWidth = lw * (2.6 - v * 1.4);
      g.strokeStyle = "rgba(255, 224, 152, " + (0.95 * fade).toFixed(3) + ")";
      g.stroke();

      // Secondary harmonic inner ring
      if (trailR > 0.02) {
        pathCircle(g, toScreen, e.x, e.y, trailR, 36);
        g.lineWidth = lw * 1.3;
        g.strokeStyle = "rgba(210, 146, 68, " + (0.68 * fade).toFixed(3) + ")";
        g.stroke();
      }

      // Faint outer boundary echo
      pathCircle(g, toScreen, e.x, e.y, e.r, 36);
      g.lineWidth = lw * 0.8;
      g.strokeStyle = "rgba(220, 170, 96, " + (0.28 * fade).toFixed(3) + ")";
      g.stroke();
    }
  }

  function drawPourFloor(g, toScreen, e, spr) {
    var scale = measureScale(toScreen, e.x, e.y);
    var lw = Math.max(1.2, scale * 0.012);
    var dx = Math.cos(e.angle);
    var dy = Math.sin(e.angle);
    var px = -dy;
    var py = dx;

    if (e.age < e.warnDur) {
      var u = clamp01(e.age / e.warnDur);

      // Exact red danger lane rectangle
      pathPourRect(g, toScreen, e.x, e.y, e.angle, e.len, e.halfW, 0, 1);
      g.fillStyle = "rgba(224, 42, 34, " + (0.1 + u * 0.14).toFixed(3) + ")";
      g.fill();
      g.lineWidth = lw * 1.4;
      g.strokeStyle = "rgba(238, 56, 46, " + (0.7 + u * 0.3).toFixed(3) + ")";
      g.stroke();

      // Marching directional flow chevrons
      g.beginPath();
      var chevCount = Math.max(3, Math.floor(e.len / 0.22));
      for (var c = 0; c < chevCount; c++) {
        var frac = ((c / chevCount) + u * 1.6) % 1;
        var tip = frac * e.len;
        var back = Math.max(0, tip - 0.09);
        var pTip = toScreen(e.x + dx * tip, e.y + dy * tip);
        var pL = toScreen(e.x + dx * back + px * e.halfW * 0.65, e.y + dy * back + py * e.halfW * 0.65);
        var pR = toScreen(e.x + dx * back - px * e.halfW * 0.65, e.y + dy * back - py * e.halfW * 0.65);
        g.moveTo(pL[0], pL[1]);
        g.lineTo(pTip[0], pTip[1]);
        g.lineTo(pR[0], pR[1]);
      }
      g.lineWidth = lw * 1.25;
      g.strokeStyle = "rgba(255, 106, 86, " + (0.5 + u * 0.4).toFixed(3) + ")";
      g.stroke();

      var orig = toScreen(e.x, e.y);
      g.save();
      g.globalCompositeOperation = "lighter";
      drawGlow(g, spr.amber, orig[0], orig[1], scale * (0.1 + u * 0.08), 0.35 + u * 0.45);
      g.restore();
    } else if (e.age < e.warnDur + e.pourDur) {
      var p = clamp01((e.age - e.warnDur) / e.pourDur);
      var reach = easeOutCubic(p);

      // Remaining danger outline ahead of the molten torrent
      if (reach < 0.99) {
        pathPourRect(g, toScreen, e.x, e.y, e.angle, e.len, e.halfW, reach, 1);
        g.fillStyle = "rgba(224, 42, 34, 0.12)";
        g.fill();
        g.lineWidth = lw * 1.1;
        g.strokeStyle = "rgba(235, 58, 46, 0.65)";
        g.stroke();
      }

      // Uneven organic molten bronze body strictly inside exact rectangle
      if (pathMoltenOrganic(g, toScreen, e.x, e.y, e.angle, e.len, e.halfW, reach, e.seed, 1.0)) {
        g.fillStyle = "rgba(214, 92, 18, 0.88)";
        g.fill();
        g.lineWidth = lw * 1.4;
        g.strokeStyle = "rgba(255, 188, 76, 0.92)";
        g.stroke();
      }

      // Mid glowing molten amber stream
      if (pathMoltenOrganic(g, toScreen, e.x, e.y, e.angle, e.len, e.halfW, reach, e.seed + 77, 0.66)) {
        g.fillStyle = "rgba(255, 168, 48, 0.9)";
        g.fill();
      }

      // Bright flowing white-gold core rib streaming forward
      g.beginPath();
      var coreSteps = 10;
      for (var cs = 0; cs <= coreSteps; cs++) {
        var cf = (cs / coreSteps) * reach;
        var dist = e.len * cf;
        var sway = Math.sin(cf * 14 - p * 18 + e.seed) * e.halfW * 0.18;
        var cp = toScreen(e.x + dx * dist + px * sway, e.y + dy * dist + py * sway);
        if (cs === 0) g.moveTo(cp[0], cp[1]);
        else g.lineTo(cp[0], cp[1]);
      }
      g.lineWidth = Math.max(2.2, scale * e.halfW * 0.42);
      g.strokeStyle = "rgba(255, 240, 178, 0.92)";
      g.stroke();

      // Leading molten front glow
      var frontPt = toScreen(e.x + dx * e.len * reach, e.y + dy * e.len * reach);
      g.save();
      g.globalCompositeOperation = "lighter";
      drawGlow(g, spr.gold, frontPt[0], frontPt[1], scale * 0.18, 0.72);
      g.restore();
    } else {
      // Cooling phase (4.0 s): glowing molten under-bed + irregular dark crust plates + pulsing orange cracks
      var c = clamp01((e.age - e.warnDur - e.pourDur) / e.coolDur);
      var fadeOut = c > 0.8 ? clamp01((1 - c) / 0.2) : 1;
      var heat = Math.pow(1 - c, 1.25);
      var pulse = 0.86 + 0.14 * Math.sin(e.age * 5.2 + e.seed);
      var glowHeat = heat * pulse;

      // 1. Glowing molten-orange under-bed (exact uneven organic outline inside rectangle)
      if (pathMoltenOrganic(g, toScreen, e.x, e.y, e.angle, e.len, e.halfW, 1.0, e.seed, 1.0)) {
        var rBed = Math.round(48 + glowHeat * 207);
        var gBed = Math.round(32 + glowHeat * 112);
        var bBed = Math.round(24 + glowHeat * 18);
        g.fillStyle = "rgba(" + rBed + "," + gBed + "," + bBed + "," + (0.9 * fadeOut).toFixed(3) + ")";
        g.fill();

        // Dark cooling slag rim
        g.lineWidth = lw * 1.4;
        g.strokeStyle = "rgba(" + Math.round(38 + glowHeat * 120) + "," + Math.round(32 + glowHeat * 55) + "," + Math.round(28 + glowHeat * 10) + "," + (0.88 * fadeOut).toFixed(3) + ")";
        g.stroke();
      }

      // 2. Irregular dark cooling crust plates forming over the molten bed (leaving glowing cracks between them!)
      var plateGrowth = clamp01(0.28 + c * 0.78);
      var plateCount = Math.max(5, Math.floor(e.len / 0.13));
      var segLen = e.len / plateCount;

      for (var k = 0; k < plateCount; k++) {
        // Two staggered irregular crust plates per segment (left & right of winding central crack)
        var sStart = k * segLen + segLen * 0.06;
        var sEnd = (k + 1) * segLen - segLen * 0.06;
        var midCrack = (hash01(e.seed + k * 23.1) - 0.5) * e.halfW * 0.34;
        var crackHalf = e.halfW * (0.13 - 0.06 * plateGrowth); // glowing crack narrows as it cools

        for (var side = -1; side <= 1; side += 2) {
          var outerScale = (0.72 + 0.18 * hash01(e.seed + k * 31 + side * 7)) * plateGrowth;
          var innerEdge = midCrack + side * crackHalf;
          var outerEdge = side * e.halfW * Math.min(0.86, 0.32 + outerScale * 0.58);
          if ((outerEdge - innerEdge) * side <= 0.01) continue;

          var j0 = (hash01(e.seed + k * 13 + side * 3) - 0.5) * segLen * 0.16;
          var j1 = (hash01(e.seed + k * 17 + side * 5) - 0.5) * segLen * 0.16;
          var sA = Math.max(0.01, sStart + j0);
          var sB = Math.min(e.len - 0.01, sEnd + j1);
          var sMid = (sA + sB) * 0.5;
          var midBump = (hash01(e.seed + k * 41 + side * 11) - 0.5) * e.halfW * 0.12;

          var q0 = toScreen(e.x + dx * sA + px * innerEdge, e.y + dy * sA + py * innerEdge);
          var q1 = toScreen(e.x + dx * sMid + px * (innerEdge + midBump), e.y + dy * sMid + py * (innerEdge + midBump));
          var q2 = toScreen(e.x + dx * sB + px * innerEdge, e.y + dy * sB + py * innerEdge);
          var q3 = toScreen(e.x + dx * sB + px * outerEdge, e.y + dy * sB + py * outerEdge);
          var q4 = toScreen(e.x + dx * sA + px * outerEdge, e.y + dy * sA + py * outerEdge);

          g.beginPath();
          g.moveTo(q0[0], q0[1]);
          g.lineTo(q1[0], q1[1]);
          g.lineTo(q2[0], q2[1]);
          g.lineTo(q3[0], q3[1]);
          g.lineTo(q4[0], q4[1]);
          g.closePath();

          // Dark soot-iron / cooled bronze crust tone
          var crR = Math.round(28 + (1 - c) * 26);
          var crG = Math.round(25 + (1 - c) * 18);
          var crB = Math.round(24 + (1 - c) * 14);
          g.fillStyle = "rgba(" + crR + "," + crG + "," + crB + "," + (0.86 * fadeOut).toFixed(3) + ")";
          g.fill();
        }
      }

      // 3. Pulsing glowing molten-orange cracks winding down the center & between plates
      if (glowHeat > 0.04) {
        g.beginPath();
        for (var m = 0; m <= plateCount; m++) {
          var sm = (m / plateCount) * e.len;
          var mc = (hash01(e.seed + m * 23.1) - 0.5) * e.halfW * 0.34;
          var mp = toScreen(e.x + dx * sm + px * mc, e.y + dy * sm + py * mc);
          if (m === 0) g.moveTo(mp[0], mp[1]);
          else g.lineTo(mp[0], mp[1]);
        }
        g.lineWidth = lw * (1.1 + glowHeat * 1.3);
        g.strokeStyle = "rgba(255, " + Math.round(138 + glowHeat * 96) + ", " + Math.round(28 + glowHeat * 80) + ", " + (0.9 * glowHeat * fadeOut).toFixed(3) + ")";
        g.stroke();

        // Cross-cracks between crust plates
        g.beginPath();
        for (var cc = 1; cc < plateCount; cc++) {
          var sc2 = cc * segLen;
          var wL = e.halfW * (0.55 + 0.25 * hash01(e.seed + cc * 29));
          var wR = e.halfW * (0.55 + 0.25 * hash01(e.seed + cc * 37));
          var pL2 = toScreen(e.x + dx * sc2 + px * wL, e.y + dy * sc2 + py * wL);
          var pR2 = toScreen(e.x + dx * sc2 - px * wR, e.y + dy * sc2 - py * wR);
          g.moveTo(pL2[0], pL2[1]);
          g.lineTo(pR2[0], pR2[1]);
        }
        g.lineWidth = lw * (0.85 + glowHeat * 0.65);
        g.strokeStyle = "rgba(255, 166, 52, " + (0.72 * glowHeat * fadeOut).toFixed(3) + ")";
        g.stroke();

        // Soft warm molten glow sprites along cooling lane
        g.save();
        g.globalCompositeOperation = "lighter";
        for (var gs = 0; gs < 3; gs++) {
          var gf = (gs + 0.5) / 3;
          var gp = toScreen(e.x + dx * e.len * gf, e.y + dy * e.len * gf);
          drawGlow(g, spr.amber, gp[0], gp[1], scale * 0.15, 0.3 * glowHeat * fadeOut);
        }
        g.restore();
      }
    }
  }

  function drawMouldFloor(g, toScreen, e, spr) {
    var scale = measureScale(toScreen, e.x, e.y);
    var lw = Math.max(1.2, scale * 0.012);
    var center = toScreen(e.x, e.y);

    if (e.age < e.warnDur) {
      var u = clamp01(e.age / e.warnDur);

      // Exact red danger impact circle
      pathCircle(g, toScreen, e.x, e.y, e.r, 36);
      g.fillStyle = "rgba(224, 42, 34, " + (0.08 + u * 0.14).toFixed(3) + ")";
      g.fill();
      g.lineWidth = lw * 1.45;
      g.strokeStyle = "rgba(236, 56, 46, " + (0.68 + u * 0.32).toFixed(3) + ")";
      g.stroke();

      // Heavy industrial 4-notch crosshair
      g.beginPath();
      for (var q = 0; q < 4; q++) {
        var qa = q * (Math.PI * 0.5) + Math.PI * 0.25;
        var p1 = toScreen(e.x + Math.cos(qa) * e.r, e.y + Math.sin(qa) * e.r);
        var p2 = toScreen(e.x + Math.cos(qa) * (e.r * 0.8), e.y + Math.sin(qa) * (e.r * 0.8));
        g.moveTo(p1[0], p1[1]);
        g.lineTo(p2[0], p2[1]);
      }
      g.lineWidth = lw * 1.4;
      g.strokeStyle = "rgba(240, 72, 58, " + (0.55 + u * 0.35).toFixed(3) + ")";
      g.stroke();

      // Growing heavy iron shadow strictly inside e.r (drawn on floor, BELOW hero!)
      var shadowR = e.r * (0.18 + 0.82 * easeInQuad(u));
      pathCircle(g, toScreen, e.x, e.y, shadowR, 32);
      g.fillStyle = "rgba(6, 8, 12, " + (0.28 + u * 0.52).toFixed(3) + ")";
      g.fill();
    } else {
      // Impact floor fractures & shock ring on stone
      var v = clamp01((e.age - e.warnDur) / e.actDur);
      var fade = 1 - v;

      // Dark impact depression shadow on stone
      pathCircle(g, toScreen, e.x, e.y, e.r * 0.92, 32);
      g.fillStyle = "rgba(5, 7, 10, " + (0.48 * fade).toFixed(3) + ")";
      g.fill();

      // Deep radial stone fracture cracks strictly inside e.r
      g.beginPath();
      var crackCount = 8;
      for (var k = 0; k < crackCount; k++) {
        var ca = (k / crackCount) * TAU + hash01(e.seed + k * 11) * 0.35;
        var midR = e.r * (0.42 + hash01(e.seed + k * 17) * 0.18);
        var endR = e.r * (0.86 + hash01(e.seed + k * 23) * 0.13);
        var pMid = toScreen(e.x + Math.cos(ca + 0.12) * midR, e.y + Math.sin(ca + 0.12) * midR);
        var pEnd = toScreen(e.x + Math.cos(ca) * endR, e.y + Math.sin(ca) * endR);
        g.moveTo(center[0], center[1]);
        g.lineTo(pMid[0], pMid[1]);
        g.lineTo(pEnd[0], pEnd[1]);
      }
      g.lineWidth = lw * 2.1;
      g.strokeStyle = "rgba(10, 12, 16, " + (0.85 * fade).toFixed(3) + ")";
      g.stroke();
      g.lineWidth = lw * 1.1;
      g.strokeStyle = "rgba(224, 152, 72, " + (0.72 * fade).toFixed(3) + ")";
      g.stroke();

      // Thin fast floor shock ring expanding to exact e.r
      var dustR = e.r * (0.38 + 0.62 * easeOutCubic(Math.min(1, v * 1.6)));
      pathCircle(g, toScreen, e.x, e.y, dustR, 32);
      g.lineWidth = lw * (2.2 * fade);
      g.strokeStyle = "rgba(162, 178, 198, " + (0.62 * fade).toFixed(3) + ")";
      g.stroke();

      if (v < 0.45) {
        g.save();
        g.globalCompositeOperation = "lighter";
        drawGlow(g, spr.amber, center[0], center[1], scale * e.r * 0.6, 0.55 * (1 - v / 0.45));
        g.restore();
      }
    }
  }

  function drawSteamFloor(g, toScreen, e) {
    var scale = measureScale(toScreen, e.x, e.y);
    var lw = Math.max(1.2, scale * 0.012);

    if (e.age < e.warnDur) {
      var u = clamp01(e.age / e.warnDur);

      // Exact red danger sector
      pathSector(g, toScreen, e.x, e.y, e.angle, e.half, e.len, 24);
      g.fillStyle = "rgba(224, 42, 34, " + (0.08 + u * 0.14).toFixed(3) + ")";
      g.fill();
      g.lineWidth = lw * 1.4;
      g.strokeStyle = "rgba(236, 56, 46, " + (0.68 + u * 0.32).toFixed(3) + ")";
      g.stroke();

      // Pressure wave arcs radiating from the cracked pipe apex
      g.strokeStyle = "rgba(248, 98, 82, " + (0.45 + u * 0.4).toFixed(3) + ")";
      g.lineWidth = lw;
      for (var k = 0; k < 3; k++) {
        var frac = ((k / 3) + u * 1.4) % 1;
        var ar = e.len * (0.12 + frac * 0.86);
        g.beginPath();
        for (var s = 0; s <= 12; s++) {
          var a = e.angle - e.half + (s / 12) * (e.half * 2);
          var pt = toScreen(e.x + Math.cos(a) * ar, e.y + Math.sin(a) * ar);
          if (s === 0) g.moveTo(pt[0], pt[1]);
          else g.lineTo(pt[0], pt[1]);
        }
        g.stroke();
      }
    } else {
      // Subtle floor condensation tint strictly inside the exact cone
      var v = clamp01((e.age - e.warnDur) / e.actDur);
      var env = v < 0.12 ? v / 0.12 : (v > 0.72 ? (1 - v) / 0.28 : 1);
      pathSector(g, toScreen, e.x, e.y, e.angle, e.half, e.len, 24);
      g.fillStyle = "rgba(138, 186, 228, " + (0.09 * env).toFixed(3) + ")";
      g.fill();
      g.lineWidth = lw * 0.8;
      g.strokeStyle = "rgba(168, 212, 246, " + (0.28 * env).toFixed(3) + ")";
      g.stroke();
    }
  }

  function drawCrackFloor(g, toScreen, e) {
    var scale = measureScale(toScreen, e.x, e.y);
    var lw = Math.max(1.2, scale * 0.012);
    var u = clamp01(e.age / e.totalDur);
    var fade = 1 - u;
    if (fade > 0.1) {
      pathCircle(g, toScreen, e.x, e.y, 0.05 + u * 0.14, 20);
      g.lineWidth = lw * 0.9;
      g.strokeStyle = "rgba(202, 152, 86, " + (0.35 * fade).toFixed(3) + ")";
      g.stroke();
    }
  }

  // ==========================================================================
  // AIR LAYER: painted bell, falling mould & heavy chain, soft clipped steam,
  //            painted bronze shards, sparks, dust, embers
  // ==========================================================================

  function drawTollAir(g, toScreen, e, spr) {
    var scale = measureScale(toScreen, e.x, e.y);
    var center = toScreen(e.x, e.y);

    // Painted bronze bell hanging above center, visibly swinging on its yoke pivot
    var bellH = scale * 0.56;
    var bellW = bellH * (128 / 144);
    var pivotX = center[0];
    var pivotY = center[1] - scale * 0.84;

    var swingAngle = 0;
    var alpha = 1;

    if (e.age < e.warnDur) {
      var u = clamp01(e.age / e.warnDur);
      // Pulls back with rising tremor as the toll builds
      var pullBack = -0.34 * easeInQuad(u);
      var tremor = Math.sin(u * 38) * 0.025 * u;
      swingAngle = pullBack + tremor;
      alpha = u < 0.18 ? u / 0.18 : 0.94;
    } else {
      var v = clamp01((e.age - e.warnDur) / e.actDur);
      // Strikes hard through center and swings with damped pendulum resonance
      swingAngle = 0.44 * Math.cos(v * Math.PI * 2.5 - 0.35) * Math.exp(-v * 2.1);
      alpha = v > 0.65 ? clamp01((1 - v) / 0.35) * 0.94 : 0.94;
    }

    g.save();
    g.globalAlpha = alpha;
    g.translate(pivotX, pivotY);
    g.rotate(swingAngle);
    // Sprite pivot is at (64, 18) inside 128x144
    g.drawImage(spr.bell, -bellW * 0.5, -bellH * (18 / 144), bellW, bellH);

    // Brief warm chime glint at bell mouth on strike
    if (e.age >= e.warnDur && e.age < e.warnDur + 0.35) {
      var strikeFade = 1 - (e.age - e.warnDur) / 0.35;
      g.globalCompositeOperation = "lighter";
      drawGlow(g, spr.gold, 0, bellH * 0.72, bellW * 0.34, 0.58 * strikeFade);
    }
    g.restore();
  }

  function drawMouldAir(g, toScreen, e, spr) {
    // once it has landed the page draws it among everything else that stands on the floor
    if (e.age >= e.warnDur && e.stands) return;
    var scale = measureScale(toScreen, e.x, e.y);
    var center = toScreen(e.x, e.y);

    var mouldW = scale * e.r * 1.85;
    var mouldH = mouldW * (136 / 144);
    var alpha = 1;
    var liftPx = 0;

    if (e.age < e.warnDur) {
      var u = clamp01(e.age / e.warnDur);
      // Hangs high with heavy tension, then plunges rapidly in final 0.34 s
      var dropFrac = u < 0.70 ? u * 0.14 : 0.098 + easeInQuad((u - 0.70) / 0.30) * 0.902;
      liftPx = scale * 1.55 * (1 - dropFrac);
      alpha = u < 0.12 ? u / 0.12 : 1.0;
    } else {
      // Heavy impact settle with tiny damped iron recoil, then fades cleanly
      var v = clamp01((e.age - e.warnDur) / e.actDur);
      var bounce = v < 0.14 ? Math.sin((v / 0.14) * Math.PI) * scale * 0.025 : 0;
      liftPx = bounce;
      alpha = v > 0.58 ? clamp01((1 - v) / 0.42) : 1.0;
    }

    // Sprite base center is at (72, 122) inside 144x136
    var baseY = center[1] - liftPx;
    var drawX = center[0] - mouldW * 0.5;
    var drawY = baseY - mouldH * (122 / 136);

    g.save();
    g.globalAlpha = alpha;

    // Tile painted heavy iron chain links from ceiling down to mould shackle
    var linkW = Math.max(10, mouldW * 0.19);
    var linkH = linkW * (48 / 32);
    var tileStep = linkH * (34 / 48);
    var shackleY = drawY + mouldH * (18 / 136);
    var topLimit = drawY - scale * 2.2;
    for (var cy = shackleY - linkH * 0.72; cy > topLimit; cy -= tileStep) {
      g.drawImage(spr.chainLink, center[0] - linkW * 0.5, cy, linkW, linkH);
    }

    // Draw painted soot-black cast-iron mould
    g.drawImage(spr.mould, drawX, drawY, mouldW, mouldH);
    g.restore();
  }

  function drawSteamAir(g, toScreen, e, spr) {
    if (e.age < e.warnDur) return;

    var scale = measureScale(toScreen, e.x, e.y);
    var v = clamp01((e.age - e.warnDur) / e.actDur);
    var env = v < 0.14 ? v / 0.14 : (v > 0.70 ? (1 - v) / 0.30 : 1);
    var orig = toScreen(e.x, e.y);

    g.save();
    // Clip strictly to the exact world-space cone sector — zero vapour spills outside!
    pathSector(g, toScreen, e.x, e.y, e.angle, e.half, e.len, 24);
    g.clip();

    // Layered soft multi-lobe vapour puffs streaming from apex to far arc
    var puffCount = 15;
    for (var i = 0; i < puffCount; i++) {
      var phase = ((i / puffCount) + (e.age - e.warnDur) * 1.85) % 1;
      var dist = e.len * (0.06 + easeOutCubic(phase) * 0.90);
      var laneU = (hash01(e.seed + i * 17.3) * 2 - 1) * 0.78;
      var ang = e.angle + laneU * e.half;
      var pt = toScreen(e.x + Math.cos(ang) * dist, e.y + Math.sin(ang) * dist);
      var lift = scale * (0.02 + phase * 0.05);

      var puffSize = scale * (0.14 + phase * 0.28) * (0.85 + 0.3 * hash01(e.seed + i * 29));
      var puffAlpha = Math.sin(phase * Math.PI) * env * 0.62;
      if (puffAlpha <= 0.01) continue;

      var sprite = spr.steamPuffs[i % spr.steamPuffs.length];
      g.globalAlpha = puffAlpha;
      g.drawImage(sprite, pt[0] - puffSize * 0.5, pt[1] - lift - puffSize * 0.5, puffSize, puffSize);
    }

    // 5 thin translucent velocity vapour ribbons for crisp directional read
    var lw = Math.max(1.1, scale * 0.011);
    for (var r = 0; r < 5; r++) {
      var norm = (r / 4) * 2 - 1;
      var baseAng = e.angle + norm * e.half * 0.80;
      var rPhase = e.seed * 0.01 + r * 1.9;
      var headFrac = clamp01(v * 3.8 - r * 0.04);
      g.beginPath();
      for (var st = 0; st <= 8; st++) {
        var f = (st / 8) * headFrac;
        var d2 = e.len * f;
        var wobble = Math.sin(f * 8 - v * 20 + rPhase) * (e.half * 0.1 * f);
        var aa = Math.max(e.angle - e.half * 0.92, Math.min(e.angle + e.half * 0.92, baseAng + wobble));
        var pt2 = toScreen(e.x + Math.cos(aa) * d2, e.y + Math.sin(aa) * d2);
        var lift2 = scale * (0.02 + f * 0.04);
        if (st === 0) g.moveTo(pt2[0], pt2[1] - lift2);
        else g.lineTo(pt2[0], pt2[1] - lift2);
      }
      g.globalAlpha = 0.32 * env;
      g.lineWidth = lw * (r % 2 === 0 ? 1.6 : 1.0);
      g.strokeStyle = r % 2 === 0 ? "#d2ebff" : "#89bce6";
      g.stroke();
    }

    // Soft nozzle glow at cracked pipe apex (clipped inside cone)
    g.globalCompositeOperation = "lighter";
    drawGlow(g, spr.steam, orig[0], orig[1] - scale * 0.02, scale * 0.13, 0.48 * env);

    g.restore();
  }

  function drawCrackAir(g, toScreen, e, spr) {
    var scale = measureScale(toScreen, e.x, e.y);
    var lw = Math.max(1.2, scale * 0.012);
    var u = clamp01(e.age / e.totalDur);
    var cPt = toScreen(e.x, e.y);
    var cy = cPt[1] - scale * 0.08;

    if (u < 0.45) {
      var arcFade = 1 - u / 0.45;
      var rad = scale * (0.06 + easeOutCubic(u / 0.45) * 0.18);
      g.lineWidth = lw * 1.5;
      g.strokeStyle = "rgba(246, 212, 144, " + (0.85 * arcFade).toFixed(3) + ")";
      for (var k = 0; k < 3; k++) {
        var a0 = (k / 3) * TAU + hash01(e.seed + k * 7) * 0.8;
        g.beginPath();
        g.arc(cPt[0], cy, rad, a0, a0 + 0.65);
        g.stroke();
      }
      g.save();
      g.globalCompositeOperation = "lighter";
      drawGlow(g, spr.gold, cPt[0], cy, scale * 0.11, 0.48 * arcFade);
      g.restore();
    }
  }

  function drawParticlesAir(g, toScreen, spr) {
    if (activeParticleCount === 0) return;
    var scale = measureScale(toScreen, 0, 0);
    var zScale = scale * 0.85;
    var lw = Math.max(1.1, scale * 0.011);

    for (var i = 0; i < MAX_PARTICLES; i++) {
      var p = particles[i];
      if (!p.active) continue;
      var u = p.age / p.life;
      var fade = 1 - u;
      var pt = toScreen(p.x, p.y);
      var sx = pt[0];
      var sy = pt[1] - p.z * zScale;

      if (p.kind === 0) {
        // Sharp molten/iron spark streak
        var tailPt = toScreen(p.x - p.vx * 0.032, p.y - p.vy * 0.032);
        var tx = tailPt[0];
        var ty = tailPt[1] - (p.z - p.vz * 0.032) * zScale;
        g.beginPath();
        g.moveTo(tx, ty);
        g.lineTo(sx, sy);
        g.lineWidth = lw * (1.3 * p.size * fade + 0.4);
        g.strokeStyle = p.c2;
        g.globalAlpha = fade * 0.92;
        g.stroke();

        g.beginPath();
        g.moveTo((tx + sx) * 0.5, (ty + sy) * 0.5);
        g.lineTo(sx, sy);
        g.lineWidth = lw * 0.85;
        g.strokeStyle = p.c1;
        g.stroke();
      } else if (p.kind === 1) {
        // Soft dust wisp/streak
        var dTail = toScreen(p.x - p.vx * 0.06, p.y - p.vy * 0.06);
        g.beginPath();
        g.moveTo(dTail[0], dTail[1] - p.z * zScale);
        g.lineTo(sx, sy);
        g.lineWidth = lw * (1.6 * p.size);
        g.strokeStyle = p.c1;
        g.globalAlpha = fade * 0.46;
        g.stroke();
      } else if (p.kind === 2) {
        // Fine steam streak inside cone
        var sTail = toScreen(p.x - p.vx * 0.04, p.y - p.vy * 0.04);
        g.beginPath();
        g.moveTo(sTail[0], sTail[1] - p.z * zScale);
        g.lineTo(sx, sy);
        g.lineWidth = lw * (1.25 * p.size);
        g.strokeStyle = p.c1;
        g.globalAlpha = Math.sin(u * Math.PI) * 0.44;
        g.stroke();
      } else if (p.kind === 3) {
        // Pre-rendered painted curved cast-bronze shard tumbling in flight
        var shSize = p.size * scale * 2.2;
        var shSprite = spr.shards[p.variant & 3];
        g.save();
        g.globalAlpha = fade > 0.25 ? 0.96 : (fade / 0.25) * 0.96;
        g.translate(sx, sy);
        g.rotate(p.rot);
        g.drawImage(shSprite, -shSize * 0.5, -shSize * 0.5, shSize, shSize);
        g.restore();
      } else if (p.kind === 4) {
        // Tiny rising ember speck
        var rE = Math.max(1.2, scale * 0.011 * fade);
        g.globalAlpha = fade * 0.88;
        g.fillStyle = p.c1;
        g.fillRect(sx - rE * 0.5, sy - rE * 0.5, rE, rE);
        drawGlow(g, spr.amber, sx, sy, rE * 3.0, fade * 0.34);
      }
    }
    g.globalAlpha = 1;
  }

  // ---- Public draw API: drawFloor, drawAir, draw ---------------------------

  function drawFloor(g, toScreen) {
    if (effects.length === 0) return;
    var spr = ensureSprites();
    g.save();
    g.lineCap = "round";
    g.lineJoin = "round";

    for (var i = 0; i < effects.length; i++) {
      var e = effects[i];
      if (e.type === "toll") drawTollFloor(g, toScreen, e, spr);
      else if (e.type === "pour") drawPourFloor(g, toScreen, e, spr);
      else if (e.type === "mould") drawMouldFloor(g, toScreen, e, spr);
      else if (e.type === "steam") drawSteamFloor(g, toScreen, e);
      else if (e.type === "crack") drawCrackFloor(g, toScreen, e);
    }
    g.restore();
  }

  function drawAir(g, toScreen) {
    if (effects.length === 0 && activeParticleCount === 0) return;
    var spr = ensureSprites();
    g.save();
    g.lineCap = "round";
    g.lineJoin = "round";

    for (var i = 0; i < effects.length; i++) {
      var e = effects[i];
      if (e.type === "steam") drawSteamAir(g, toScreen, e, spr);
      else if (e.type === "crack") drawCrackAir(g, toScreen, e, spr);
    }

    drawParticlesAir(g, toScreen, spr);

    // Draw large overhead heavy iron/bronze objects cleanly on top of small sparks
    for (var j = 0; j < effects.length; j++) {
      var e2 = effects[j];
      if (e2.type === "toll") drawTollAir(g, toScreen, e2, spr);
      else if (e2.type === "mould") drawMouldAir(g, toScreen, e2, spr);
    }
    g.restore();
  }

  function draw(g, toScreen) {
    drawFloor(g, toScreen);
    drawAir(g, toScreen);
  }

  function drawHitShapes(g, toScreen) {
    if (effects.length === 0) return;
    g.save();
    g.lineWidth = 2;
    g.setLineDash([6, 4]);
    g.strokeStyle = "#38f2c4";

    for (var i = 0; i < effects.length; i++) {
      var e = effects[i];
      if (e.type === "toll") {
        pathCircle(g, toScreen, e.x, e.y, e.r, 40);
        g.stroke();
      } else if (e.type === "pour") {
        pathPourRect(g, toScreen, e.x, e.y, e.angle, e.len, e.halfW, 0, 1);
        g.stroke();
      } else if (e.type === "mould") {
        pathCircle(g, toScreen, e.x, e.y, e.r, 36);
        g.stroke();
      } else if (e.type === "steam") {
        pathSector(g, toScreen, e.x, e.y, e.angle, e.half, e.len, 24);
        g.stroke();
      }
    }
    g.restore();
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

  /** Paints the pictures before they are needed, and takes one away that ended early. */
  function drop(e) { var n = effects.indexOf(e); if (n >= 0) effects.splice(n, 1); }
  return {
    ready: ensureSprites, drop: drop,
    toll: toll,
    pour: pour,
    mould: mould,
    steam: steam,
    crack: crack,
    step: step,
    drawFloor: drawFloor,
    drawAir: drawAir,
    draw: draw,
    drawHitShapes: drawHitShapes,
    clear: clear,
    count: count,
    particleCount: particleCount
  };
})();
/* The Bell Foundry: channels that bronze runs through, crucibles at their heads, bells that call it, and clay moulds (those are drawn by SALT).
   The bronze and the shards are Grok's (docs/from_grok/act3/bell_foundry_fx.html). Everything only draws and listens; the rules are in FoundryRules.kt. */
const FOUNDRY=(()=>{let key='',lane={},arm={},cast={},rings=[],bursts=[];const here=()=>V&&(V.zone==='BELL_FOUNDRY'||V.zone==='CHAIN_WALK'||V.zone==='BLACK_BELFRY'),say=(...a)=>VOICES.say(...a),ts=(x,y)=>[sx(x,y),sy(x,y)],learn=()=>SALT.learn;
const P=(m,d,q)=>[m.x+Math.cos(m.a)*d-Math.sin(m.a)*q,m.y+Math.sin(m.a)*d+Math.cos(m.a)*q],pt=(m,d,q)=>ts(...P(m,d,q)),strip=(m,q,a=0,b=m.len)=>{g.beginPath();[pt(m,a,-q),pt(m,b,-q),pt(m,b,q),pt(m,a,q)].forEach((c,i)=>g[i?'lineTo':'moveTo'](...c));g.closePath()};
const beside=(m,p,w)=>{const dx=p.x-m.x,dy=p.y-m.y,u=dx*Math.cos(m.a)+dy*Math.sin(m.a);return u>-.05&&u<m.len+.05&&Math.abs(-dx*Math.sin(m.a)+dy*Math.cos(m.a))<w};
const inRoom=m=>onScreen(LV.rooms[m.room]);
/** The quench would reach this bronze now, and the whole channel goes up. */
const ripe=m=>m.glow>0&&V.p.stage>0&&V.p.quenchX!==undefined&&beside(m,{x:V.p.quenchX,y:V.p.quenchY},V.p.quenchR);
function watch(){if(!here()){if(key){key='';FOUNDRY_FX.clear();rings.length=bursts.length=0}return}if(key!==V.zone+runNo){key=V.zone+runNo;lane={};arm={};cast={};rings.length=bursts.length=0;FOUNDRY_FX.clear();FOUNDRY_FX.ready()}
// moulds: the crane lets go, it lands, and it goes cold or he bursts it
const live={};for(const m of V.moulds||[]){live[m.id]=1;let o=cast[m.id];if(!o){o=cast[m.id]={fx:FOUNDRY_FX.mould(m.x,m.y,m.r),x:m.x,y:m.y,t:m.t};o.fx.stands=1;say('mould_fall',.8,.12)}o.fx.age=Math.min(m.t,o.fx.totalDur-.02);if(m.landed&&!o.landed){o.at=T;say('mould_land',1.1,.06)}o.landed=m.landed;o.t=m.t}
for(const id in cast)if(!live[id]){const o=cast[id];FOUNDRY_FX.drop(o.fx);if(o.landed&&o.t<5.9){FOUNDRY_FX.crack(o.x,o.y);FOUNDRY_FX.crack(o.x+.05,o.y-.04);rings.push({x:o.x,y:o.y,t:0,r:.42,c:'#ff9a3c'});say('mould_break',1,.06);say('bronze_burst',.6,.2);learn().did('cast')}delete cast[id]}
for(const m of V.pours||[]){const o=lane[m.id]=lane[m.id]||{age:0,fx:null};
if(m.age>0&&!(o.age>0)&&inRoom(m)){o.fx=FOUNDRY_FX.pour(m.x,m.y,m.a,m.len);if(m.room===V.room)say('pour_warn',.8,.3)}
if(o.fx)o.fx.age=m.age>0?Math.min(m.age,5.58):9;
if(o.age>0&&!(m.age>0)){if(o.fx)FOUNDRY_FX.drop(o.fx);o.fx=null;if(o.glow>.12){// it did not grow cold: he burst it
bursts.push({m,t:0});for(let i=.12;i<m.len;i+=.34)FOUNDRY_FX.crack(...P(m,i,R(-.05,.05)));say('bronze_burst',1.15,.2);learn().did('bronze')}}
if(m.age>=1.1&&o.age<1.1&&m.room===V.room)say('pour',1,.2);o.age=m.age;o.glow=m.glow}
for(const e of V.enemies){if(e.type!=='BELL_RINGER')continue;const was=arm[e.id],up=e.move==='TOLL'&&e.tel>0;if(up&&!was)say('bell_lift',.8,.3);if(was&&!up&&!(e.stun>0)&&e.move==='TOLL'){rings.push({x:e.x,y:e.y,t:0});say('bell_toll',1.1,.2)}if(was&&!up&&e.stun>0)learn().did('bell');arm[e.id]=up}
FOUNDRY_FX.step(DT)}
/** The groove is always there to be seen. Cold bronze from the last pour lies in it. */
function floor(){if(!here()||!LV)return;for(const m of V.pours||[]){if(!inRoom(m))continue;strip(m,m.half);g.globalAlpha=.62;g.fillStyle='#0d0a0a';g.fill();g.globalAlpha=1;strip(m,m.half*.72);g.fillStyle='#2a1d13';g.fill();
g.lineCap='butt';for(const s of[-1,1]){g.beginPath();g.moveTo(...pt(m,0,m.half*s));g.lineTo(...pt(m,m.len,m.half*s));g.strokeStyle='#07060a';g.lineWidth=3.2*Z;g.stroke();g.beginPath();g.moveTo(...pt(m,0,m.half*1.12*s));g.lineTo(...pt(m,m.len,m.half*1.12*s));g.strokeStyle=s<0?'#7d7a80':'#4b474c';g.lineWidth=1.6*Z;g.stroke()}
g.strokeStyle='#8a6132';g.globalAlpha=.5;g.lineWidth=2*Z;for(let i=0;i<m.len*5;i++){const d=(i*.618%1)*m.len,q=Math.sin(i*7.1)*m.half*.45;g.beginPath();g.moveTo(...pt(m,d,q));g.lineTo(...pt(m,Math.min(m.len,d+.07+.06*Math.abs(Math.sin(i*3.3))),q*1.06));g.stroke()}g.globalAlpha=1}
FOUNDRY_FX.drawFloor(g,ts);
for(const m of V.pours||[]){if(!(m.glow>0)||m.room!==V.room||!ripe(m))continue;// how far it would burst
g.globalAlpha=.42+.2*Math.sin(T*8);strip(m,.30+m.half*.4);g.strokeStyle='#fff2c8';g.lineWidth=2.2;g.setLineDash([9,7]);g.lineDashOffset=-T*18;g.stroke();g.setLineDash([]);g.globalAlpha=1}
for(let i=bursts.length;i--;){const b=bursts[i];b.t+=DT;const k=b.t/.55;if(k>=1){bursts.splice(i,1);continue}g.globalCompositeOperation='lighter';for(const[q,c,a]of[[.36,'#ff6a18',.5],[.24,'#ffb648',.6],[.1,'#fff4d0',.85]]){strip(b.m,q*(.35+.65*Math.sqrt(k)));g.globalAlpha=a*(1-k);g.fillStyle=c;g.fill()}g.globalCompositeOperation='source-over';g.globalAlpha=1}
// a bell that is being lifted: the ring draws in, and when it closes it rings
for(const e of V.enemies)if(e.type==='BELL_RINGER'&&e.move==='TOLL'&&e.tel>0){const k=1-e.tel/e.telMax,r=S*Q*(.62-.47*k),X=sx(e.x,e.y),Y=sy(e.x,e.y);g.globalAlpha=.35+.6*k;g.strokeStyle='#ffd27a';g.lineWidth=2+2*k;g.beginPath();g.ellipse(X,Y,r,r*K,0,0,TAU);g.stroke();g.globalAlpha=1}
for(let i=rings.length;i--;){const q=rings[i];q.t+=DT;const k=q.t/.95;if(k>=1){rings.splice(i,1);continue}for(const d of[0,.14,.28]){const u=k-d;if(u<=0)continue;const r=S*Q*(q.r||1)*Math.sqrt(u);g.globalAlpha=.75*(1-k)*(1-d*2);g.strokeStyle=q.c||'#ffcf7c';g.lineWidth=3.4*(1-u*.6);g.beginPath();g.ellipse(sx(q.x,q.y),sy(q.x,q.y),r,r*K,0,0,TAU);g.stroke()}g.globalAlpha=1}}
function pot(m){WORLD.shot('cruc',...P(m,.045,0),.92);if(m.age>0&&m.age<1.7){const[X,Y]=pt(m,.045,0);g.globalCompositeOperation='lighter';g.globalAlpha=.5+.3*Math.sin(T*18);g.drawImage(glowOf('#ffa030'),X-40*Z,Y-86*Z,80*Z,62*Z);g.globalAlpha=1;g.globalCompositeOperation='source-over'}}
/** A mould that has landed. The casting glows through its seams until it is cold. */
function stand(m){const o=cast[m.id]||{at:-9},k=Math.min(1,(T-o.at)/.12),end=Math.min(1,(6.2-m.t)/.5),X=sx(m.x,m.y),Y=sy(m.x,m.y),hot=Math.max(0,Math.min(1,(6.2-m.t)/5));g.globalAlpha=Math.max(0,end);WORLD.shot('s0',m.x,m.y,1.02*(1+.06*(1-k)));g.globalCompositeOperation='lighter';g.globalAlpha=(.35+.45*hot+.12*Math.sin(T*7+m.id))*Math.max(0,end);g.drawImage(glowOf('#ff8a28'),X-34*Z,Y-62*Z,68*Z,66*Z);g.globalAlpha=1;g.globalCompositeOperation='source-over'}
const items=()=>here()&&WORLD.ready()?(V.pours||[]).filter(inRoom).map(m=>{const[x,y]=P(m,.045,0);return[x+y,()=>pot(m)]}).concat((V.moulds||[]).filter(m=>m.landed).map(m=>[m.x+m.y,()=>stand(m)])):[];
const above=()=>{if(here())FOUNDRY_FX.drawAir(g,ts)};
function lights(L){if(!here())return;for(const m of V.pours||[]){if(!inRoom(m))continue;const h=P(m,.05,0);L('#ff9a3c',sx(...h),sy(...h)-30*Z,S*.5,.7);const k=m.age>=1.1?Math.max(.25,m.glow||1):0;if(k)for(let d=.15;d<m.len*(m.age<1.6?(m.age-1.1)*2:1);d+=.32)L('#ff8a30',...pt(m,d,0),S*.55,.62*k)}for(const m of V.moulds||[])if(m.landed)L('#ff9a3c',sx(m.x,m.y),sy(m.x,m.y)-20*Z,S*.5,.7);for(const b of bursts)L('#ffd08a',...pt(b.m,b.m.len/2,0),S*1.5,1-b.t/.55)}
function tip(){if(!here()||V.phase!=='PLAYING')return null;const p=V.p,n=learn().n,near=(q,d)=>Math.hypot(q.x-p.x,q.y-p.y)<d;if((V.pours||[]).some(m=>m.age>0&&m.age<1.1&&beside(m,p,.2)))return'Bronze is coming. Step out of the channel';
{const M=V.moulds||[],foe=q=>V.enemies.some(e=>!e.sleep&&Math.hypot(e.x-q.x,e.y-q.y)<.5);if(M.some(m=>!m.landed&&m.t>.15&&near(m,m.r)))return n('cast')<4&&M.some(m=>!m.landed&&foe(m))?'Step aside. Let it fall on them':'Step out of the shadow';if(n('cast')<3&&M.some(m=>m.landed&&near(m,.6)&&foe(m)))return'Strike the mould while it glows: it bursts over them'}
if(n('bell')<3&&V.enemies.some(e=>e.type==='BELL_RINGER'&&e.move==='TOLL'&&e.tel>0&&near(e,1.1)))return'He is about to ring. Hit him!';if(n('bronze')<3&&(V.pours||[]).some(ripe)&&V.enemies.some(e=>!e.sleep&&near(e,1)))return'Quench now: the whole channel bursts';
if(n('warm')<2&&p.stage<2&&(V.pours||[]).some(m=>m.glow>.3&&beside(m,p,.24)&&!beside(m,p,.13)))return'Beside hot bronze your blade grows warm';return null}
return{watch,floor,items,above,lights,tip,here}})();
