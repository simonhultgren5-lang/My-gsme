// ===== EMBERFORGE ENGINE HOST (tested, use it as it is) =====
self.localStorage = { getItem() { return null }, setItem() {}, removeItem() {} };
let G = null, ENGINE = '';
const ALL_ZONES = ['ASHFORD_FIELDS', 'OLD_MINE', 'BURNED_VILLAGE', 'FORGE_DEPTHS', 'WHITE_FORD', 'MIRROR_PANS', 'ROPE_MILE', 'EMPTY_SLUICE'];
function seeded(n) { let a = n >>> 0; return () => { a = (a + 0x6D2B79F5) | 0; let t = Math.imul(a ^ (a >>> 15), 1 | a); t = (t + Math.imul(t ^ (t >>> 7), 61 | t)) ^ t; return ((t ^ (t >>> 14)) >>> 0) / 4294967296 } }
function boot(seed) {              // a fresh engine for every seed makes a run repeatable
  Math.random = seeded(seed); self.game = undefined;
  (0, eval)(ENGINE);
  const R = self.game.com.example.web.Game; G = R.getInstance ? R.getInstance() : R;
}
// Way through the map: rooms and halls are rectangles that touch
function wayTo(L, p, goal) {
  const c = [...L.rooms, ...L.halls], inside = (r, x, y) => x >= r.x0 - .02 && x <= r.x1 + .02 && y >= r.y0 - .02 && y <= r.y1 + .02;
  const touch = (a, b) => Math.min(a.x1, b.x1) - Math.max(a.x0, b.x0) > -.02 && Math.min(a.y1, b.y1) - Math.max(a.y0, b.y0) > -.02;
  const s = c.findIndex(r => inside(r, p.x, p.y)), e = c.findIndex(r => inside(r, goal.x, goal.y)); if (s < 0 || e < 0 || s === e) return goal;
  const from = { [s]: -1 }, todo = [s];
  while (todo.length) { const a = todo.shift(); if (a === e) break; c.forEach((r, i) => { if (!(i in from) && touch(c[a], r)) { from[i] = a; todo.push(i) } }) }
  if (!(e in from)) return goal; let n = e; while (from[n] !== s) n = from[n];
  const a = c[s], b = c[n], x = (Math.max(a.x0, b.x0) + Math.min(a.x1, b.x1)) / 2, y = (Math.max(a.y0, b.y0) + Math.min(a.y1, b.y1)) / 2;
  return Math.hypot(x - p.x, y - p.y) < .12 ? { x: (b.x0 + b.x1) / 2, y: (b.y0 + b.y1) / 2 } : { x, y };
}
// One visit to one zone. style: 'skilled' | 'plain' (never dodges) | 'spam' (quenches as soon as it can) | 'none' (never quenches)
function run({ save, zone, firing = null, seed = 1, style = 'skilled', maxSeconds = 600 }) {
  const hero = typeof save === 'string' ? JSON.parse(save) : JSON.parse(JSON.stringify(save || {}));
  hero.act1 = Object.assign({}, hero.act1, { zones: ALL_ZONES });   // a test may visit every zone, also those the hero has not opened yet
  boot(seed); G.start(JSON.stringify(hero));
  if (firing === null) G.zone(zone); else G.fire(firing);
  if (!G.level()) throw new Error('Could not enter ' + (firing === null ? zone : 'Great Forge ' + firing));
  const L = G.level(), dt = 1 / 60, react = style === 'skilled' ? .35 : 0;
  const o = { zone, seed, style, taken: 0, hits: 0, biggestHit: 0, casts: {}, quenches: { red: 0, orange: 0, white: 0 }, heat: [0, 0, 0, 0], lowestLife: 1, curve: [] };
  let v = G.view(), mv = [0, 0], hp = v.p.hp, stuck = 0, lx = 0, ly = 0, side = 1;
  for (let i = 0; i < maxSeconds * 60; i++) {
    if (i % 6 === 0) {
      v = G.view(); const p = v.p; if (v.phase !== 'PLAYING') break;
      if (p.hp < hp - .01) { const d = hp - p.hp; o.taken += d; o.hits++; o.biggestHit = Math.max(o.biggestHit, d / p.maxHp) } hp = p.hp;
      o.lowestLife = Math.min(o.lowestLife, p.hp / p.maxHp); o.heat[p.stage] += .1;
      if (i % 60 === 0) o.curve.push([+v.t.toFixed(1), v.kills, Math.round(p.hp / p.maxHp * 100), Math.round(p.heat)]);
      const foes = v.enemies.filter(e => !e.sleep && !e.under && e.hp > 0).map(e => ({ e, d: Math.hypot(e.x - p.x, e.y - p.y) })).sort((a, b) => a.d - b.d), f = foes[0];
      let tx = 0, ty = 0;
      if (f && f.d < .9) {
        if (f.d > .2) { tx = f.e.x - p.x; ty = f.e.y - p.y }
        for (const s of v.skills) if (s.cd <= 0 && (s.id !== 'CLEAVE' || f.d < .32)) { G.cast(s.id); o.casts[s.id] = (o.casts[s.id] || 0) + 1 }
        const bad = react && foes.find(q => q.e.tel > 0 && q.e.tel < react && Math.hypot(q.e.telX - p.x, q.e.telY - p.y) < (q.e.telR || .2) + .08);
        if (bad) { tx = p.x - bad.e.telX; ty = p.y - bad.e.telY; if (p.dashCd <= 0) G.dash(tx, ty) }
        const go = style === 'spam' ? p.stage > 0 : style === 'none' ? false : p.stage === 3 && (p.folds >= 3 || p.white > .8) || p.stage === 1 && p.hp < p.maxHp * .35;
        if (go && !(p.rest > 0)) { o.quenches[['', 'red', 'orange', 'white'][p.stage]]++; G.quench() }
      } else if (v.target) { const w = wayTo(L, p, v.target); tx = w.x - p.x; ty = w.y - p.y }
      if (v.near) G.take(v.near);
      stuck = Math.hypot(p.x - lx, p.y - ly) < .01 && (!f || f.d > .9) ? stuck + 1 : 0; lx = p.x; ly = p.y; if (stuck > 8) { side = -side; [tx, ty] = [-ty * side, tx * side] }
      const l = Math.hypot(tx, ty); mv = l > .01 ? [tx / l, ty / l] : [0, 0];
    }
    G.step(dt, mv[0], mv[1]);
  }
  v = G.view(); const m = G.menu();
  return Object.assign(o, { result: v.phase === 'PLAYING' ? 'TIMEOUT' : v.phase, seconds: v.t, kills: v.kills, rooms: v.cleared.length, life: m.life, drops: m.drops.map(d => ({ name: d.name, grade: d.grade })) });
}
self.onmessage = q => {
  const { id, type, ...a } = q.data;
  try {
    if (type === 'load') { ENGINE = a.text; boot(1); G.start(null); self.postMessage({ id, ok: true, value: G.menu() }) }
    if (type === 'menu') { boot(a.seed || 1); G.start(JSON.stringify(a.save)); self.postMessage({ id, ok: true, value: G.menu(), save: G.save() }) }
    if (type === 'run') self.postMessage({ id, ok: true, value: run(a) });
  } catch (e) { self.postMessage({ id, ok: false, error: String(e && e.stack || e) }) }
};
