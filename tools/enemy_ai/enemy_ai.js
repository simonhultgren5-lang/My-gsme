/*
 * ENEMY_AI - layered enemy AI for 30-40+ mobs. Plain JavaScript, no libraries, no drawing.
 *
 *   const world = new ENEMY_AI.World(40, 60);            // grid, 1 cell = 1 unit; world.set(cx, cy, 1) makes a wall
 *   const ai = ENEMY_AI.create({ world, isVisible: a => onScreen(a), onHit: a => hurtPlayer(a.kind.damage) });
 *   ai.spawn('light', 12, 9);
 *   ai.player.x = ...; ai.player.y = ...;                // every frame
 *   ai.update(rawDt);                                    // seconds since the last frame
 *   for (let i = 0; i < ai.count; i++) draw(ai.agents[i]);   // a.x a.y a.face a.state a.phase (0-1) a.tel
 *   ai.hurt(a, 10, 0.5);  ai.stun(a, 0.6);  ai.kill(a);  ai.noise(x, y, 8);
 *
 * One frame, in this order:
 *   1 perceive   5-10 Hz per agent, the only place that looks for the player
 *   2 director   lends attack tokens, hands out places on the ring
 *   3 decide     reads the blackboard, asks for a new state (never changes it on the spot)
 *   4 move       steering and paths
 *   5 telegraph  clocks of the attack phases, in seconds
 *   then every state change that was asked for is carried out, in one place.
 */
const ENEMY_AI = (() => {
  'use strict';
  const TAU = Math.PI * 2;

  const CFG = {
    maxDt: 0.04,
    // Perceive
    perceiveMin: 0.10, perceiveMax: 0.20, reactMin: 0.2, reactMax: 0.5,
    aggroR: 10, leashR: 14, homeLeash: 30, loseSight: 3, shoutR: 6,
    // Director
    maxTokens: 2, globalStaggerMs: 340, waitWeight: 0.65, attackR: 8,
    distBonus: 400, distFade: 40, recentPenalty: 900, recentMs: 3000,
    rings: [[3.4, 12], [4.8, 18], [6.2, 24]], slotEvery: 0.4, ringDrift: 0.05,
    // Decide: the shortest time in each state. Two of these in a row are a whole second, so nobody changes his mind three times in one
    minTime: { IDLE: 0.5, PATROL: 0.5, INVESTIGATE: 0.5, COMBAT_ORBIT: 0.5, COMBAT_APPROACH: 0.5 },
    approachMax: 5,
    // Move
    hashCell: 1.5, neighbourR: 1.4, separation: 3.0, accel: 30,
    repathMin: 0.25, repathMax: 0.5, repathCells: 1.5, pathsPerFrame: 4,
    stuckMove: 0.5, stuckTime: 2.0, stuckTries: 2
  };

  /** windup, strike and recovery are seconds. shape: CONE (len, half angle) or CIRCLE (len = radius, lies where the player stood). */
  const KINDS = {
    light:  { cost: 1, hp: 30,  speed: 3.6, radius: 0.36, reach: 1.5, windup: 0.38, strike: 0.10, recovery: 0.40, shape: 'CONE', len: 1.7, half: 0.55, damage: 8 },
    heavy:  { cost: 2, hp: 110, speed: 2.5, radius: 0.56, reach: 1.9, windup: 0.55, strike: 0.15, recovery: 0.65, shape: 'CONE', len: 2.4, half: 0.80, damage: 22 },
    caster: { cost: 1, hp: 24,  speed: 3.0, radius: 0.36, reach: 6.0, windup: 0.55, strike: 0.12, recovery: 0.50, shape: 'CIRCLE', len: 1.1, half: 0, damage: 12 }
  };

  // ------------------------------------------------------------------ world, sight and paths

  class World {
    constructor(w, h) {
      this.w = w; this.h = h; const n = w * h;
      this.solid = new Uint8Array(n);
      // One set of arrays for every search, so a search leaves nothing for the garbage collector
      this.g = new Float32Array(n); this.f = new Float32Array(n); this.from = new Int32Array(n);
      this.mark = new Uint32Array(n); this.heap = new Int32Array(n * 8); this.search = 0; this.size = 0;
      for (let x = 0; x < w; x++) this.solid[x] = this.solid[x + (h - 1) * w] = 1;
      for (let y = 0; y < h; y++) this.solid[y * w] = this.solid[w - 1 + y * w] = 1;
    }
    set(cx, cy, v) { if (cx > 0 && cy > 0 && cx < this.w - 1 && cy < this.h - 1) this.solid[cx + cy * this.w] = v; }
    at(x, y) { const cx = Math.floor(x), cy = Math.floor(y); return cx < 0 || cy < 0 || cx >= this.w || cy >= this.h ? 1 : this.solid[cx + cy * this.w]; }

    /** Walks from cell to cell along the line. */
    clear(x0, y0, x1, y1) {
      let cx = Math.floor(x0), cy = Math.floor(y0); const ex = Math.floor(x1), ey = Math.floor(y1);
      const dx = x1 - x0, dy = y1 - y0, sx = dx > 0 ? 1 : -1, sy = dy > 0 ? 1 : -1;
      const tx = dx ? Math.abs(1 / dx) : Infinity, ty = dy ? Math.abs(1 / dy) : Infinity;
      let nx = dx ? (sx > 0 ? cx + 1 - x0 : x0 - cx) * tx : Infinity, ny = dy ? (sy > 0 ? cy + 1 - y0 : y0 - cy) * ty : Infinity;
      for (let i = this.w + this.h; i > 0; i--) {
        if (this.at(cx, cy)) return false;
        if (cx === ex && cy === ey || Math.min(nx, ny) > 0.999999) return true; // the second half: an end that lies right on the edge of a cell
        if (nx < ny) { nx += tx; cx += sx; } else { ny += ty; cy += sy; }
      }
      return false;
    }
    /** The same for a body: both its edges must get through. */
    clearFor(x0, y0, x1, y1, r) {
      const d = Math.hypot(x1 - x0, y1 - y0); if (d < 0.01) return true;
      const ox = -(y1 - y0) / d * r, oy = (x1 - x0) / d * r;
      return this.clear(x0 + ox, y0 + oy, x1 + ox, y1 + oy) && this.clear(x0 - ox, y0 - oy, x1 - ox, y1 - oy);
    }
    /** Pushes a body out of the walls around it. */
    keepOut(b, r) {
      for (let turn = 0; turn < 2; turn++) {
        const cx = Math.floor(b.x), cy = Math.floor(b.y);
        for (let y = cy - 1; y <= cy + 1; y++) for (let x = cx - 1; x <= cx + 1; x++) {
          if (!this.at(x, y)) continue;
          const px = Math.max(x, Math.min(b.x, x + 1)), py = Math.max(y, Math.min(b.y, y + 1));
          const dx = b.x - px, dy = b.y - py, d = Math.hypot(dx, dy);
          if (d >= r) continue;
          if (d > 0.0001) { b.x = px + dx / d * r; b.y = py + dy / d * r; }
          else { // the centre is inside the wall: out through the nearest open side
            const L = b.x - x, R = x + 1 - b.x, U = b.y - y, D = y + 1 - b.y;
            const l = this.at(x - 1, y) ? 9 : L, q = this.at(x + 1, y) ? 9 : R, u = this.at(x, y - 1) ? 9 : U, w = this.at(x, y + 1) ? 9 : D, m = Math.min(l, q, u, w);
            if (m === l) b.x = x - r; else if (m === q) b.x = x + 1 + r; else if (m === u) b.y = y - r; else b.y = y + 1 + r;
          }
        }
      }
    }
    push(n) { const H = this.heap, F = this.f; let i = this.size++; while (i > 0) { const p = (i - 1) >> 1; if (F[H[p]] <= F[n]) break; H[i] = H[p]; i = p; } H[i] = n; }
    pop() {
      const H = this.heap, F = this.f, top = H[0], n = H[--this.size]; let i = 0;
      for (;;) { let c = i * 2 + 1; if (c >= this.size) break; if (c + 1 < this.size && F[H[c + 1]] < F[H[c]]) c++; if (F[H[c]] >= F[n]) break; H[i] = H[c]; i = c; }
      H[i] = n; return top;
    }
    /** A*. Writes the first waypoints into [out] as x, y, x, y and returns how many, or 0 when there is no way. */
    path(x0, y0, x1, y1, out) {
      const W = this.w, S = this.solid; let goal = this.freeCell(x1, y1); const start = this.freeCell(x0, y0);
      if (goal < 0 || start < 0) return 0;
      const open = this.search += 2, closed = open + 1, gx = goal % W, gy = (goal / W) | 0;
      const guess = n => { const dx = Math.abs(n % W - gx), dy = Math.abs(((n / W) | 0) - gy); return Math.max(dx, dy) + 0.414 * Math.min(dx, dy); };
      this.size = 0; this.g[start] = 0; this.f[start] = guess(start); this.from[start] = -1; this.mark[start] = open; this.push(start);
      let found = false;
      while (this.size) {
        const n = this.pop();
        if (n === goal) { found = true; break; }
        if (this.mark[n] === closed) continue; this.mark[n] = closed;
        for (let dy = -1; dy <= 1; dy++) for (let dx = -1; dx <= 1; dx++) {
          if (!dx && !dy) continue; const m = n + dx + dy * W;
          if (S[m] || this.mark[m] === closed || (dx && dy && (S[n + dx] || S[n + dy * W]))) continue; // no cutting of corners
          const g = this.g[n] + (dx && dy ? 1.414 : 1);
          if (this.mark[m] === open && g >= this.g[m]) continue;
          if (this.size >= this.heap.length - 1) return 0;
          this.mark[m] = open; this.g[m] = g; this.f[m] = g + guess(m); this.from[m] = n; this.push(m);
        }
      }
      if (!found) return 0;
      let len = 0; for (let n = goal; n !== start && n >= 0; n = this.from[n]) len++;
      const keep = Math.min(len, out.length >> 1); let i = len;
      for (let n = goal; n !== start && n >= 0; n = this.from[n]) { i--; if (i < keep) { out[i * 2] = n % W + 0.5; out[i * 2 + 1] = ((n / W) | 0) + 0.5; } }
      return keep;
    }
    freeCell(x, y) {
      const cx = Math.floor(x), cy = Math.floor(y); let best = -1, bd = 1e9;
      for (let r = 0; r <= 2 && best < 0; r++) for (let j = -r; j <= r; j++) for (let i = -r; i <= r; i++) {
        const X = cx + i, Y = cy + j; if (X < 0 || Y < 0 || X >= this.w || Y >= this.h || this.solid[X + Y * this.w]) continue;
        const d = (X + 0.5 - x) ** 2 + (Y + 0.5 - y) ** 2; if (d < bd) { bd = d; best = X + Y * this.w; }
      }
      return best;
    }
  }

  /** Neighbours without comparing everybody with everybody. Built anew each frame in two passes over fixed arrays. */
  class SpatialHash {
    constructor(w, h, cell, max) {
      this.cell = cell; this.cols = Math.ceil(w / cell) + 1; this.rows = Math.ceil(h / cell) + 1;
      this.start = new Int32Array(this.cols * this.rows + 1); this.items = new Int32Array(max); this.cellOf = new Int32Array(max);
    }
    key(x, y) { const c = Math.max(0, Math.min(this.cols - 1, (x / this.cell) | 0)), r = Math.max(0, Math.min(this.rows - 1, (y / this.cell) | 0)); return c + r * this.cols; }
    build(list, n) {
      const S = this.start; S.fill(0);
      for (let i = 0; i < n; i++) S[(this.cellOf[i] = this.key(list[i].x, list[i].y)) + 1]++;
      for (let i = 1; i < S.length; i++) S[i] += S[i - 1];
      for (let i = n - 1; i >= 0; i--) { const k = this.cellOf[i]; this.items[--S[k + 1]] = i; }
      this.total = n; // the pass above left every start one step to the right, so cell k begins at start[k + 1]
    }
    /** Writes the indexes of everybody in the cells that touch the square around the point. */
    query(x, y, r, out) {
      const c0 = Math.max(0, ((x - r) / this.cell) | 0), c1 = Math.min(this.cols - 1, ((x + r) / this.cell) | 0), r0 = Math.max(0, ((y - r) / this.cell) | 0), r1 = Math.min(this.rows - 1, ((y + r) / this.cell) | 0);
      let n = 0;
      for (let j = r0; j <= r1; j++) for (let i = c0; i <= c1; i++) {
        const k = i + j * this.cols, from = this.start[k + 1], to = k + 2 < this.start.length ? this.start[k + 2] : this.total;
        for (let q = from; q < to && n < out.length; q++) out[n++] = this.items[q];
      }
      return n;
    }
  }

  // ------------------------------------------------------------------ the director

  /** The only one who can let an enemy attack. */
  class CombatDirector {
    constructor(cfg, ai) {
      this.cfg = cfg; this.ai = ai; this.active = 0; this.lastGrant = -1e9; this.slotT = 0; this.drift = 0;
      this.order = []; this.lastLanding = -1e9;
    }
    update(dt) {
      const { cfg, ai } = this, now = ai.now, p = ai.player;
      this.drift += cfg.ringDrift * dt;
      if ((this.slotT -= dt) <= 0) { this.slotT = cfg.slotEvery; this.deal(); }
      if (now - this.lastGrant < cfg.globalStaggerMs) return;
      let best = null, top = -Infinity;
      for (let i = 0; i < ai.count; i++) {
        const a = ai.agents[i];
        if (!this.mayAsk(a)) { a.waitFrom = now; continue; }
        const d = Math.sqrt(a.bb.distSq), since = now - a.lastAttack;
        const score = Math.max(0, cfg.distBonus - d * cfg.distFade) + (now - a.waitFrom) * cfg.waitWeight - (since < cfg.recentMs ? cfg.recentPenalty * (1 - since / cfg.recentMs) : 0);
        if (score > top) { top = score; best = a; }
      }
      // When the first in line is heavy and there is only one token left, nobody slips past. Otherwise light ones would keep heavy ones out for ever
      if (!best || best.kind.cost > cfg.maxTokens - this.active) return;
      best.token = best.kind.cost; this.active += best.token; this.lastGrant = now;
      ai.stats.grants++; ai.stats.maxWait = Math.max(ai.stats.maxWait, now - best.waitFrom);
      ai.changeState(best, 'COMBAT_APPROACH');
    }
    mayAsk(a) {
      return a.state === 'COMBAT_ORBIT' && !a.next && !a.token && a.stateT >= this.cfg.minTime.COMBAT_ORBIT && a.bb.canSee && a.bb.distSq < this.cfg.attackR ** 2 && a.visible;
    }
    /**
     * Tokens are lent 340 ms apart, but one enemy walks further and another swings slower, so that alone does not keep two blows apart.
     * So the moment of the blow is booked before the windup begins. Two frames of the slowest kind are added, because a blow lands on a whole frame.
     */
    book(a, landsAt) {
      const gap = this.cfg.globalStaggerMs + this.cfg.maxDt * 2000, ai = this.ai;
      if (landsAt - this.lastLanding < gap) return false;
      for (let i = 0; i < ai.count; i++) { const b = ai.agents[i]; if (b !== a && b.landsAt >= 0 && Math.abs(b.landsAt - landsAt) < gap) return false; }
      a.landsAt = landsAt; return true;
    }
    /** The one place where a token comes back. Called whenever a state change leads out of the attack, whatever the reason was. */
    giveBack(a) {
      a.landsAt = -1; if (!a.token) return;
      this.active -= a.token; a.token = 0; a.waitFrom = this.ai.now;
    }
    /** Even angles. Everybody keeps his order around the player, so nobody has to cross the ring. */
    deal() {
      const { cfg, ai, order } = this, p = ai.player; order.length = 0;
      for (let i = 0; i < ai.count; i++) { const a = ai.agents[i]; if (a.state === 'COMBAT_ORBIT' || a.token) order.push(a); }
      order.sort((a, b) => (a.kind.shape === 'CIRCLE') - (b.kind.shape === 'CIRCLE') || a.ring - b.ring || a.bb.distSq - b.bb.distSq);
      let at = 0;
      for (let r = 0; r < cfg.rings.length && at < order.length; r++) {
        const room = r === cfg.rings.length - 1 ? order.length - at : cfg.rings[r][1], part = order.slice(at, at + room); at += part.length;
        for (const a of part) { a.ring = r; a.ang = Math.atan2(a.y - p.y, a.x - p.x); }
        part.sort((a, b) => a.ang - b.ang);
        const step = TAU / part.length; let c = 0, s = 0;
        part.forEach((a, i) => { c += Math.cos(a.ang - i * step); s += Math.sin(a.ang - i * step); });
        const turn = Math.atan2(s, c); part.forEach((a, i) => { a.slotA = turn + i * step - this.drift; });
      }
    }
    /** Where his place is now. Behind a wall he stands nearer. */
    place(a, out) {
      const p = this.ai.player, ang = a.slotA + this.drift, c = Math.cos(ang), s = Math.sin(ang), R = this.cfg.rings[a.ring][0];
      let r = 0.8; while (r + 0.4 <= R && !this.ai.world.at(p.x + c * (r + 0.4 + a.kind.radius), p.y + s * (r + 0.4 + a.kind.radius))) r += 0.4;
      r = Math.min(R, Math.max(r, 1.2)); out.x = p.x + c * r; out.y = p.y + s * r;
    }
  }

  // ------------------------------------------------------------------ decisions

  /** Groups are the upper level: what a group says goes before what the state says. */
  const GROUP = { IDLE: 'CALM', PATROL: 'CALM', INVESTIGATE: 'CALM', COMBAT_ORBIT: 'COMBAT', COMBAT_APPROACH: 'COMBAT', WINDUP: 'ATTACK', STRIKE: 'ATTACK', RECOVERY: 'ATTACK', STAGGERED: 'OUT', DEAD: 'OUT' };
  /** Only in these may somebody hold a token. */
  const HOLDS = { COMBAT_APPROACH: 1, WINDUP: 1, STRIKE: 1, RECOVERY: 1 };

  const GROUPS = {
    CALM(ai, a) {
      const c = ai.cfg, b = a.bb;
      if (b.noticed && !(a.goingHome > 0)) { ai.shout(a); return 'COMBAT_ORBIT'; }
      if (b.heardAt > 0 && a.state !== 'INVESTIGATE' && !(a.goingHome > 0)) return 'INVESTIGATE';
      return null;
    },
    COMBAT(ai, a) {
      const c = ai.cfg, b = a.bb;
      if (b.distSq > c.leashR ** 2 || (a.x - a.homeX) ** 2 + (a.y - a.homeY) ** 2 > c.homeLeash ** 2) { a.goingHome = 2.5; b.noticed = false; b.heardAt = 0; return 'PATROL'; }
      if (!b.canSee && ai.now - b.seenAt > c.loseSight * 1000) { b.noticed = false; b.heardAt = ai.now; return 'INVESTIGATE'; }
      return null;
    }
  };

  const STATES = {
    IDLE: { enter(ai, a) { a.go = false; a.pause = 1 + ai.rnd() * 2.5; }, update(ai, a) { return a.stateT > a.pause ? 'PATROL' : null; } },
    PATROL: {
      enter(ai, a) {
        const far = Math.hypot(a.x - a.homeX, a.y - a.homeY) > 4, r = far ? 0 : 1 + ai.rnd() * 2.2, q = ai.rnd() * TAU;
        a.gx = a.homeX + Math.cos(q) * r; a.gy = a.homeY + Math.sin(q) * r; if (ai.world.at(a.gx, a.gy)) { a.gx = a.homeX; a.gy = a.homeY; } a.go = true; a.pace = far ? 1 : 0.45;
      },
      update(ai, a) { return Math.hypot(a.gx - a.x, a.gy - a.y) < 0.6 || a.stateT > 14 ? 'IDLE' : null; }
    },
    INVESTIGATE: {
      enter(ai, a) { a.gx = a.bb.lastKnownPos.x; a.gy = a.bb.lastKnownPos.y; a.go = true; a.pace = 0.8; a.look = 0; },
      update(ai, a, dt) {
        if (Math.hypot(a.gx - a.x, a.gy - a.y) < 0.9 || a.stateT > 8) { a.go = false; a.look += dt; a.face += Math.sin(a.look * 5) * dt * 2; }
        if (a.look > 1.2) { a.bb.heardAt = 0; return 'PATROL'; } return null;
      }
    },
    COMBAT_ORBIT: {
      enter(ai, a) { a.go = true; a.pace = 1; },
      update(ai, a) { ai.director.place(a, SPOT); a.gx = SPOT.x; a.gy = SPOT.y; return null; } // the director lets him in
    },
    COMBAT_APPROACH: {
      enter(ai, a) { a.go = true; a.pace = 1.1; },
      update(ai, a) {
        const p = ai.player, k = a.kind, d = Math.hypot(p.x - a.x, p.y - a.y);
        a.gx = p.x; a.gy = p.y; a.go = d > k.reach * 0.8;
        if (a.stateT > ai.cfg.approachMax || !a.visible && a.stateT > 1) return 'COMBAT_ORBIT';
        // The place is locked now and not one frame later
        if (d <= k.reach && a.bb.canSee && a.visible && a.stateT >= ai.cfg.minTime.COMBAT_APPROACH && ai.director.book(a, ai.now + k.windup * 1000)) return 'WINDUP';
        return null;
      }
    },
    WINDUP: {
      enter(ai, a) {
        const p = ai.player, k = a.kind, t = a.tel; a.go = false; a.face = Math.atan2(p.y - a.y, p.x - a.x);
        t.on = true; t.shape = k.shape; t.ang = a.face; t.len = k.len; t.half = k.half; t.x = k.shape === 'CIRCLE' ? p.x : a.x; t.y = k.shape === 'CIRCLE' ? p.y : a.y;
        ai.event('windup', a);
      },
      update(ai, a) { return a.phaseT < a.kind.windup ? null : a.visible ? 'STRIKE' : 'RECOVERY'; } // nothing strikes from outside the picture
    },
    STRIKE: {
      enter(ai, a) {
        const D = ai.director, S = ai.stats; if (D.lastLanding > 0) S.minGap = Math.min(S.minGap, ai.now - D.lastLanding);
        D.lastLanding = ai.now; a.landsAt = -1; a.lastAttack = ai.now; a.hasHit = false; S.landings++; ai.event('strike', a);
      },
      update(ai, a) { if (!a.hasHit && inside(a.tel, ai.player)) { a.hasHit = true; ai.onHit(a, ai.player); } return a.phaseT >= a.kind.strike ? 'RECOVERY' : null; }
    },
    RECOVERY: { enter(ai, a) { a.tel.on = false; a.go = false; }, update(ai, a) { return a.phaseT >= a.kind.recovery ? 'COMBAT_ORBIT' : null; } },
    STAGGERED: { enter(ai, a) { a.go = false; }, update(ai, a) { return a.stateT >= a.stunFor ? (a.bb.noticed ? 'COMBAT_ORBIT' : 'INVESTIGATE') : null; } },
    DEAD: { enter(ai, a) { a.go = false; a.vx = a.vy = 0; ai.event('dead', a); }, update() { return null; } }
  };
  const SPOT = { x: 0, y: 0 };

  function inside(t, p) {
    const dx = p.x - t.x, dy = p.y - t.y, d = Math.hypot(dx, dy); if (d > t.len + p.r) return false;
    if (t.shape === 'CIRCLE' || d < 0.3) return true;
    let o = Math.atan2(dy, dx) - t.ang; o -= Math.round(o / TAU) * TAU; return Math.abs(o) <= t.half + Math.asin(Math.min(1, p.r / d));
  }

  // ------------------------------------------------------------------ the whole

  class AI {
    constructor(o) {
      this.cfg = Object.assign({}, CFG, o.cfg); this.world = o.world; const max = this.max = o.maxAgents || 64;
      this.isVisible = o.isVisible || (() => true); this.onHit = o.onHit || (() => {}); this.event = o.onEvent || (() => {});
      this.player = { x: 0, y: 0, r: 0.35 }; this.now = 0; this.count = 0; this.seed = o.seed || 1; this.ids = 0;
      this.agents = Array.from({ length: max }, () => this.blank());
      this.hash = new SpatialHash(o.world.w, o.world.h, this.cfg.hashCell, max); this.near = new Int32Array(64);
      this.director = new CombatDirector(this.cfg, this); this.fx = this.fy = 0; this.pathsLeft = 0; this.turn = 0;
      this.stats = { grants: 0, landings: 0, minGap: Infinity, maxWait: 0, peakTokens: 0, peakAttackers: 0, repaths: 0, stuck: 0, gaveUp: 0, paths: 0, maxPerSec: 0 };
    }
    blank() {
      return { bb: { target: null, lastKnownPos: { x: 0, y: 0 }, distSq: 1e9, canSee: false, heardAt: 0, seenAt: -1e9, noticed: false, reactT: 0 }, tel: { on: false, shape: '', x: 0, y: 0, ang: 0, len: 0, half: 0 }, path: new Float32Array(64), swaps: new Float64Array(8) };
    }
    rnd() { let t = this.seed = this.seed + 0x6D2B79F5 | 0; t = Math.imul(t ^ t >>> 15, 1 | t); t = t + Math.imul(t ^ t >>> 7, 61 | t) ^ t; return ((t ^ t >>> 14) >>> 0) / 4294967296; }

    spawn(kind, x, y) {
      if (this.count >= this.max) return null; const c = this.cfg, a = this.agents[this.count++], b = a.bb;
      a.id = ++this.ids; a.kindId = kind; a.kind = KINDS[kind]; a.hp = a.kind.hp; a.x = a.homeX = a.gx = x; a.y = a.homeY = a.gy = y; a.vx = a.vy = 0; a.face = this.rnd() * TAU;
      a.state = null; a.next = null; a.rank = 0; a.stateT = a.phaseT = 0; a.phase = 0; a.token = 0; a.landsAt = -1; a.lastAttack = -1e9; a.waitFrom = this.now; a.ring = 0; a.ang = 0; a.slotA = a.face; a.pace = 1;
      a.go = false; a.goingHome = 0; a.visible = false; a.stunFor = 0; a.look = 0; a.pause = 1; a.hasHit = false; a.tel.on = false;
      a.pathN = a.pathI = 0; a.direct = false; a.repathT = this.rnd() * c.repathMax; a.repathNow = true; a.goalX = a.goalY = -1e9; a.ax = x; a.ay = y; a.stuckT = 0; a.stuckN = 0; a.pinned = false;
      b.target = null; b.distSq = 1e9; b.canSee = b.noticed = false; b.heardAt = 0; b.seenAt = -1e9; b.reactT = c.reactMin + this.rnd() * (c.reactMax - c.reactMin); b.lastKnownPos.x = x; b.lastKnownPos.y = y;
      a.senseT = this.rnd() * c.perceiveMax; a.senseGap = c.perceiveMax; a.changes = 0; a.swapN = 0; a.swaps.fill(-1e9);
      this.changeState(a, 'IDLE'); this.commit(a); return a;
    }

    // --- what the game may do to them
    hurt(a, amount, stun = 0) { if (a.state === 'DEAD') return; a.hp -= amount; a.bb.noticed = true; a.bb.seenAt = this.now; if (a.hp <= 0) this.kill(a); else if (stun) this.stun(a, stun); }
    stun(a, seconds) { a.stunFor = seconds; if (a.state === 'STAGGERED') a.stateT = 0; else this.changeState(a, 'STAGGERED'); }
    kill(a) { this.changeState(a, 'DEAD'); }
    noise(x, y, r) { for (let i = 0; i < this.count; i++) { const a = this.agents[i]; if (!a.bb.noticed && (a.x - x) ** 2 + (a.y - y) ** 2 < r * r) { a.bb.heardAt = this.now; a.bb.lastKnownPos.x = x; a.bb.lastKnownPos.y = y; } } }
    shout(a) { this.noise(a.x, a.y, this.cfg.shoutR); for (let i = 0; i < this.count; i++) { const o = this.agents[i]; if (o.bb.heardAt === this.now) { o.bb.lastKnownPos.x = a.bb.lastKnownPos.x; o.bb.lastKnownPos.y = a.bb.lastKnownPos.y; } } }

    /** Asks for a state. It happens when the frame is over. Death goes before a stun, and a stun before anything he wanted himself. */
    changeState(a, name) {
      const rank = name === 'DEAD' ? 3 : name === 'STAGGERED' ? 2 : 1;
      if (a.state === 'DEAD' || a.next && a.rank >= rank) return; a.next = name; a.rank = rank;
    }
    commit(a) {
      const to = a.next, from = a.state; if (!to) return; a.next = null; a.rank = 0; if (to === from) return;
      if (a.token && !HOLDS[to] || a.landsAt >= 0 && to !== 'STRIKE' && to !== 'WINDUP') { if (HOLDS[to]) a.landsAt = -1; else this.director.giveBack(a); }
      if (!HOLDS[to] || to === 'RECOVERY') a.tel.on = false;
      // An attack counts as one change of mind: windup, strike and recovery always follow each other. A stun is not his own wish
      const own = from && GROUP[to] !== 'OUT' && from !== 'STAGGERED' && !(GROUP[to] === 'ATTACK' && GROUP[from] === 'ATTACK');
      if (from) a.changes++;
      if (own) { a.swaps[a.swapN++ & 7] = this.now; let n = 0; for (let i = 0; i < 8; i++) if (this.now - a.swaps[i] < 999) n++; if (n > this.stats.maxPerSec) this.stats.maxPerSec = n; }
      a.state = to; a.stateT = a.phaseT = a.phase = 0; a.repathNow = true; a.ax = a.x; a.ay = a.y; a.stuckT = 0; a.stuckN = 0;
      STATES[to].enter(this, a);
    }

    update(rawDt) {
      const dt = Math.min(this.cfg.maxDt, rawDt); if (!(dt > 0)) return; this.now += dt * 1000;
      this.hash.build(this.agents, this.count);
      this.perceive(dt); this.director.update(dt); this.decide(dt); this.move(dt); this.telegraph(dt);
      let held = 0, att = 0;
      for (let i = 0; i < this.count; i++) this.commit(this.agents[i]);
      for (let i = this.count - 1; i >= 0; i--) {
        const a = this.agents[i]; if (a.token) { held += a.token; att++; }
        if (a.state === 'DEAD' && a.stateT > 0.6) { this.agents[i] = this.agents[--this.count]; this.agents[this.count] = a; }
      }
      this.held = held; if (held > this.stats.peakTokens) this.stats.peakTokens = held; if (att > this.stats.peakAttackers) this.stats.peakAttackers = att;
    }

    // 1
    perceive(dt) {
      const c = this.cfg, p = this.player;
      for (let i = 0; i < this.count; i++) {
        const a = this.agents[i]; a.visible = this.isVisible(a); if ((a.senseT -= dt) > 0 || a.state === 'DEAD') continue;
        const b = a.bb, gap = c.perceiveMin + this.rnd() * (c.perceiveMax - c.perceiveMin); a.senseT += gap;
        const dx = p.x - a.x, dy = p.y - a.y; b.distSq = dx * dx + dy * dy;
        b.canSee = b.distSq < c.leashR ** 2 && this.world.clear(a.x, a.y, p.x, p.y);
        if (b.canSee && (b.noticed || b.distSq < c.aggroR ** 2)) {
          b.target = p; b.seenAt = this.now; b.lastKnownPos.x = p.x; b.lastKnownPos.y = p.y;
          if (!b.noticed && (b.reactT -= a.senseGap) <= 0) b.noticed = true;
        } else if (!b.noticed) { b.target = null; b.reactT = c.reactMin + this.rnd() * (c.reactMax - c.reactMin); }
        a.senseGap = gap;
      }
    }
    // 3
    decide(dt) {
      for (let i = 0; i < this.count; i++) {
        const a = this.agents[i]; if (a.goingHome > 0) a.goingHome -= dt; if (a.next) continue;
        const min = this.cfg.minTime[a.state] || 0, g = GROUPS[GROUP[a.state]];
        const want = a.stateT >= min && g && g(this, a) || STATES[a.state].update(this, a, dt);
        if (want && a.stateT >= min) this.changeState(a, want);
      }
    }
    // 4
    move(dt) {
      this.pathsLeft = this.cfg.pathsPerFrame; const n = this.count; this.turn = n ? (this.turn + 1) % n : 0;
      for (let k = 0; k < n; k++) { const a = this.agents[(k + this.turn) % n]; if (a.state !== 'DEAD') { this.steer(a, dt); } }
    }
    /** Adds a push, but only as much as there is room for. What was added first can never be drowned by what comes later. */
    add(x, y, max) {
      const room = max - Math.hypot(this.fx, this.fy); if (room <= 0) return; const l = Math.hypot(x, y); if (l < 1e-6) return;
      const s = l > room ? room / l : 1; this.fx += x * s; this.fy += y * s;
    }
    steer(a, dt) {
      const c = this.cfg, W = this.world, k = a.kind, max = c.accel; this.fx = this.fy = 0;
      if (a.go) {
        // Walls
        const cx = Math.floor(a.x), cy = Math.floor(a.y), feel = k.radius + 0.3; let wx = 0, wy = 0;
        for (let y = cy - 1; y <= cy + 1; y++) for (let x = cx - 1; x <= cx + 1; x++) if (W.at(x, y)) {
          const px = Math.max(x, Math.min(a.x, x + 1)), py = Math.max(y, Math.min(a.y, y + 1)), dx = a.x - px, dy = a.y - py, d = Math.hypot(dx, dy);
          if (d < feel && d > 0.001) { const s = (feel - d) / feel * max * 0.7; wx += dx / d * s; wy += dy / d * s; }
        }
        this.add(wx, wy, max);
      }
      // One another
      const m = this.hash.query(a.x, a.y, c.neighbourR, this.near), me = a.token ? 0.4 : 1; let sx = 0, sy = 0;
      for (let i = 0; i < m; i++) {
        const o = this.agents[this.near[i]]; if (o === a || o.state === 'DEAD') continue; let dx = a.x - o.x, dy = a.y - o.y, d = Math.hypot(dx, dy); if (d > c.neighbourR) continue;
        if (d < 0.01) { dx = Math.cos(a.id); dy = Math.sin(a.id); d = 1; } sx += dx / d * c.separation / d; sy += dy / d * c.separation / d;
        const need = k.radius + o.kind.radius, over = need - d; if (over > 0 && !a.pinned) { a.x += dx / d * over * 0.3; a.y += dy / d * over * 0.3; }
      }
      if (a.go) this.add(sx * me, sy * me, max);
      // Where he wants to go
      const p = this.player; let speed = 0;
      if (a.go) {
        this.route(a, dt); let tx = a.gx, ty = a.gy, last = true;
        if (!a.direct && a.pathI < a.pathN) {
          const hit = Math.max(k.radius, k.speed * dt);
          while (a.pathI < a.pathN - 1 && Math.hypot(a.path[a.pathI * 2] - a.x, a.path[a.pathI * 2 + 1] - a.y) < hit) a.pathI++;
          tx = a.path[a.pathI * 2]; ty = a.path[a.pathI * 2 + 1]; last = false;
        }
        const dx = tx - a.x, dy = ty - a.y, d = Math.hypot(dx, dy); speed = k.speed * a.pace * (a.state === 'COMBAT_ORBIT' && d < 2 && a.bb.distSq < 49 ? 0.7 : 1);
        const v = d < 0.08 ? 0 : last ? Math.min(speed, d * 3.5) : speed; this.add((dx / (d || 1) * v - a.vx) * 9, (dy / (d || 1) * v - a.vy) * 9, max);
      }
      a.vx += this.fx * dt; a.vy += this.fy * dt;
      if (!a.go) { const s = Math.exp(-10 * dt); a.vx *= s; a.vy *= s; }
      const v = Math.hypot(a.vx, a.vy), top = k.speed * 1.15; if (v > top) { a.vx *= top / v; a.vy *= top / v; }
      if (!a.pinned) { a.x += a.vx * dt; a.y += a.vy * dt; }
      // Never on top of the player
      const px = a.x - p.x, py = a.y - p.y, pd = Math.hypot(px, py), pn = k.radius + p.r; if (pd < pn && pd > 0.001 && !a.pinned) { a.x = p.x + px / pd * pn; a.y = p.y + py / pd * pn; }
      W.keepOut(a, k.radius * 0.9);
      if (GROUP[a.state] === 'COMBAT') this.turnTo(a, Math.atan2(p.y - a.y, p.x - a.x), dt); else if (GROUP[a.state] === 'CALM' && v > 0.3) this.turnTo(a, Math.atan2(a.vy, a.vx), dt);
      this.watchStuck(a, dt);
    }
    turnTo(a, to, dt) { let d = to - a.face; d -= Math.round(d / TAU) * TAU; a.face += d * (1 - Math.exp(-12 * dt)); }

    /** A new way only when the state changed, the goal moved, or the clock says so, and only a few searches each frame. */
    route(a, dt) {
      const c = this.cfg; a.repathT -= dt;
      const moved = (a.gx - a.goalX) ** 2 + (a.gy - a.goalY) ** 2 > c.repathCells ** 2;
      if (!a.repathNow && a.repathT > 0 && !(moved && !a.direct)) return;
      if (this.world.clearFor(a.x, a.y, a.gx, a.gy, a.kind.radius * 0.85)) { a.direct = true; a.pathN = a.pathI = 0; }
      else {
        if (this.pathsLeft <= 0) return; // his turn comes in a later frame
        this.pathsLeft--; this.stats.paths++; a.direct = false; a.pathN = this.world.path(a.x, a.y, a.gx, a.gy, a.path); a.pathI = 0; if (!a.pathN) a.direct = true;
      }
      a.repathNow = false; a.goalX = a.gx; a.goalY = a.gy; a.repathT = c.repathMin + this.rnd() * (c.repathMax - c.repathMin);
    }
    watchStuck(a, dt) {
      const c = this.cfg; if (!a.go || Math.hypot(a.gx - a.x, a.gy - a.y) < 1) { a.stuckT = 0; a.ax = a.x; a.ay = a.y; return; }
      if (Math.hypot(a.x - a.ax, a.y - a.ay) >= c.stuckMove) { a.ax = a.x; a.ay = a.y; a.stuckT = 0; a.stuckN = 0; return; }
      if ((a.stuckT += dt) < c.stuckTime) return;
      a.stuckT = 0; a.ax = a.x; a.ay = a.y; a.stuckN++; this.stats.stuck++; this.stats.repaths++; a.repathNow = true; this.event('stuck', a);
      if (a.stuckN < c.stuckTries) return;
      a.stuckN = 0; this.stats.gaveUp++;
      if (a.token) this.changeState(a, 'COMBAT_ORBIT'); // and with that the token goes back
      else if (GROUP[a.state] === 'CALM') this.changeState(a, 'IDLE'); else a.slotA += 0.6;
    }
    // 5
    telegraph(dt) {
      for (let i = 0; i < this.count; i++) {
        const a = this.agents[i], k = a.kind; a.stateT += dt; if (GROUP[a.state] !== 'ATTACK') continue; a.phaseT += dt;
        a.phase = Math.min(1, a.phaseT / (a.state === 'WINDUP' ? k.windup : a.state === 'STRIKE' ? k.strike : k.recovery));
      }
    }
  }

  // ------------------------------------------------------------------ the five tests

  const TESTS = (() => {
    /** 60 Hz, 120 Hz and a phone that stutters. */
    const CLOCKS = { '60 Hz': () => 1 / 60, '120 Hz': () => 1 / 120, 'ryckigt': (i) => [0.012, 0.031, 0.017, 0.055, 0.008][i % 5] };
    function arena(o = {}) {
      const w = new World(40, 40); for (const [x, y, W, H] of o.walls || []) for (let j = 0; j < H; j++) for (let i = 0; i < W; i++) w.set(x + i, y + j, 1);
      const ai = new AI({ world: w, seed: o.seed || 1, maxAgents: 64, cfg: o.cfg, onHit: o.onHit }); ai.player.x = 20; ai.player.y = 20;
      const kinds = o.kinds || ['light', 'light', 'heavy', 'light', 'caster'];
      for (let i = 0; i < (o.n || 0); i++) { const q = i / o.n * TAU, r = 6 + (i % 3) * 1.2; ai.spawn(kinds[i % kinds.length], 20 + Math.cos(q) * r, 20 + Math.sin(q) * r); } return ai;
    }
    function run(ai, seconds, clock, each, walk) { let t = 0, i = 0; while (t < seconds - 1e-6) { const raw = clock(i++), dt = Math.min(ai.cfg.maxDt, raw); if (walk) walk(ai.player, t); ai.update(raw); t += dt; if (each && each(t, i) === false) break; } return i; }
    const stroll = (p, t) => { p.x = 20 + Math.sin(t * 0.7) * 3; p.y = 20 + Math.cos(t * 0.5) * 3; };
    const f = (n, d = 0) => n.toFixed(d).replace('.', ',');

    return {
      tokens: { name: 'Token-takt', text: '10 fiender i 10 s: aldrig fler anfallare än tokens', run(cfg) {
        let frames = 0, bad = 0, peak = 0, peakN = 0, blows = 0;
        for (const c of Object.values(CLOCKS)) for (let seed = 1; seed <= 4; seed++) {
          const ai = arena({ n: 10, seed, cfg }), max = CFG.maxTokens;
          frames += run(ai, 10, c, () => { let cost = 0, n = 0; for (let i = 0; i < ai.count; i++) { const a = ai.agents[i]; if (a.token || GROUP[a.state] === 'ATTACK') { n++; cost += a.kind.cost; if (GROUP[a.state] === 'ATTACK' && !a.token) bad++; } } peak = Math.max(peak, cost); peakN = Math.max(peakN, n); if (cost > max || cost !== ai.director.active) bad++; }, stroll);
          blows += ai.stats.landings;
        }
        return { ok: !bad && peak <= CFG.maxTokens && blows > 60, line: `${frames} rutor, ${bad} fel. Högst ${peak} tokens och ${peakN} anfallare. ${blows} slag.` };
      } },
      overlap: { name: 'Överlapp', text: 'Två slag landar aldrig tätare än 340 ms', run(cfg) {
        let min = Infinity, grant = Infinity, blows = 0;
        for (const c of Object.values(CLOCKS)) for (let seed = 1; seed <= 4; seed++) for (const kinds of [['light'], ['light', 'caster'], undefined]) {
          const ai = arena({ n: 14, seed, cfg, kinds }); let last = -1, lg = -1, was = 0; const on = ai.event; ai.event = (e, a) => { if (e === 'strike') { if (last >= 0) min = Math.min(min, ai.now - last); last = ai.now; blows++; } on(e, a); };
          run(ai, 12, c, () => { if (ai.stats.grants > was) { if (lg >= 0) grant = Math.min(grant, ai.now - lg); lg = ai.now; was = ai.stats.grants; } }, stroll);
        }
        return { ok: min >= 339.9 && grant >= 339.9 && blows > 200, line: `${blows} slag. Tätast mellan slag ${f(min)} ms, mellan tokens ${f(grant)} ms.` };
      } },
      leak: { name: 'Token-läckage', text: 'Döda och stunna mitt i attacken: allt lämnas tillbaka', run(cfg) {
        let cut = 0, bad = 0, end = 0; const by = {};
        for (const c of Object.values(CLOCKS)) for (let seed = 1; seed <= 6; seed++) {
          const ai = arena({ n: 24, seed, cfg }); let hit = null, k = 0;
          run(ai, 14, c, () => {
            if (hit) { if (hit.token || hit.landsAt >= 0 || hit.tel.on) bad++; hit = null; }
            let sum = 0; for (let i = 0; i < ai.count; i++) sum += ai.agents[i].token; if (sum !== ai.director.active) bad++;
            const st = ['WINDUP', 'STRIKE', 'WINDUP', 'COMBAT_APPROACH', 'RECOVERY'][k % 5];
            for (let i = 0; i < ai.count; i++) { const a = ai.agents[i]; if (a.token && a.state === st && a.stateT > 0.04) { if (k % 2) ai.stun(a, 0.4); else ai.kill(a); by[st] = (by[st] || 0) + 1; hit = a; k++; cut++; break; } }
          }, stroll);
          for (let i = 0; i < ai.count; i++) ai.kill(ai.agents[i]); ai.update(1 / 60); end += Math.abs(ai.director.active);
        }
        return { ok: !bad && !end && cut > 100 && by.WINDUP > 30, line: `${cut} avbrutna attacker, ${by.WINDUP || 0} mitt i windup. ${bad} läckor, ${end} tokens kvar på slutet.` };
      } },
      flicker: { name: 'Flimmer', text: '40 fiender i 15 s vid gränsen för leash: högst 2 byten/s', run(cfg) {
        let perSec = 0, mean = 0, total = 0; const seen = {};
        for (const c of Object.values(CLOCKS)) for (let seed = 1; seed <= 2; seed++) {
          const ai = arena({ n: 40, seed, cfg }); const all = ai.agents.slice(0, ai.count);
          // The player runs out and back across the edge the whole time, which is the worst there is
          run(ai, 15, c, () => { for (const a of all) seen[a.state] = 1; }, (p, t) => { p.x = 20 + Math.sin(t * 0.9) * 15; p.y = 20 + Math.sin(t * 0.37) * 6; });
          perSec = Math.max(perSec, ai.stats.maxPerSec); for (const a of all) { mean = Math.max(mean, a.changes / 15); total += a.changes; }
        }
        return { ok: perSec <= 2 && mean <= 2 && total > 500, line: `Värsta fienden: ${perSec} egna beslut på en sekund, ${f(mean, 2)} byten/s i snitt. ${total} byten totalt.` };
      } },
      stuck: { name: 'Fastning', text: 'Väggar i vägen, och en fiende som sitter fast', run(cfg) {
        // A pocket that opens away from the player: straight ahead is a dead end
        const walls = [[14, 9, 12, 1], [14, 5, 1, 5], [25, 5, 1, 5]]; let home = 0, of = 0, slow = 0, frames = 0;
        for (const c of Object.values(CLOCKS)) {
          const ai = arena({ walls, cfg: Object.assign({ aggroR: 30, leashR: 34, homeLeash: 60 }, cfg) }); for (let i = 0; i < 12; i++) ai.spawn(i % 4 ? 'light' : 'heavy', 16 + (i % 6) * 1.5, 6 + (i > 5) * 1.6);
          for (let i = 0; i < ai.count; i++) ai.agents[i].bb.heardAt = 1, ai.agents[i].bb.lastKnownPos.x = 20, ai.agents[i].bb.lastKnownPos.y = 20;
          const done = new Set(); run(ai, 14, c, t => { for (let i = 0; i < ai.count; i++) { const a = ai.agents[i]; if (a.y > 10.5 && !done.has(a.id)) { done.add(a.id); slow = Math.max(slow, t); } } return done.size < 12; }); home += done.size; of += 12;
        }
        // Glued to the floor while he holds a token
        let first = 0, freed = 0, tries = 0, fine = true;
        for (const c of Object.values(CLOCKS)) {
          const ai = arena({ n: 1, kinds: ['light'], cfg }); const a = ai.agents[0]; let t0 = -1, r = -1, g = -1; const n0 = ai.stats.repaths;
          run(ai, 9, c, () => { if (t0 < 0 && a.token) { a.pinned = true; t0 = ai.now; } if (t0 >= 0 && r < 0 && ai.stats.repaths > n0) r = ai.now - t0; if (t0 >= 0 && g < 0 && !a.token) { g = ai.now - t0; tries = ai.stats.repaths - n0; return false; } });
          first = Math.max(first, r); freed = Math.max(freed, g); if (r < 1900 || r > 2200 || g < 3900 || g > 4300 || tries !== 2) fine = false;
        }
        return { ok: home === of && fine, line: `${home} av ${of} hittade runt väggen, den sista på ${f(slow, 1)} s. Fastlimmad: ny väg efter ${f(first / 1000, 2)} s, token tillbaka efter ${f(freed / 1000, 2)} s.` };
      } }
    };
  })();

  return { create: o => new AI(o), CFG, KINDS, World, SpatialHash, CombatDirector, STATES, GROUP, TESTS, runTests: cfg => Object.entries(TESTS).map(([id, t]) => Object.assign({ id, name: t.name }, t.run(cfg))) };
})();
if (typeof module !== 'undefined') module.exports = ENEMY_AI;
