# EMBERFORGE WORKSHOP: full instructions

You are building one program: the **Emberforge Workshop**, a small game engine and test bench for one game only, called Emberforge. It must be simple to use on a phone.

Build it in the six steps at the end of this document. After each step you deliver the complete HTML file, never a part of it and never "the rest is unchanged".

---

## 1. What the owner needs

He makes Emberforge, a dark fantasy action RPG that runs in the browser. He plays and works on an **Android phone in portrait**. He cannot program. He works with several AI helpers: one writes the game's code (Claude), others make pictures and effects. In this program he wants to:

1. **Edit everything**: abilities, support gems, items, traits, enemies, zones, the passive tree, icons, effects and the screen layout.
2. **Try it at once** in a small fight arena.
3. **Stress test** the real game rules with bots: many runs, clear numbers.
4. **See all stats** of a hero, and compare two heroes.
5. **Create prompts** for the other AI helpers with one tap, filled in with the right facts.

The language of the program is **Swedish** in all menus and texts. Game names stay in English (Quench, Cleave, Bolt and so on). The prompts it creates are in English.

---

## 2. Hard rules

- One single HTML file with its styles and scripts inside. No libraries, no server, no network calls, no build step.
- It must work when the file is opened directly on a phone, and when it is shown inside an iframe. Wrap every use of localStorage in try/catch and keep working without it. Always offer "Spara till fil" and "Öppna fil" for the whole project as JSON.
- Portrait first, 360 to 430 px wide. Touch areas at least 44 px. No text under 13 px. No hover-only functions. It must also work on a wide screen.
- No `alert`, `confirm` or `prompt`. Draw your own dialogs.
- Bots run in a Web Worker, so that the screen never freezes. Show progress and a stop button.
- **Never invent a result.** Every number carries a label: `RIKTIG MOTOR` when it comes from the real engine, `SKISS` when it comes from the simple arena. The two are never mixed in one table.
- The same seed gives the same result.
- Undo and redo for every edit, at least 50 steps. Changed values are marked and can be put back one by one.
- Export only the changes, not everything.
- No picture or name from any existing game.

**Look:** blackened iron, worn dark leather, thin edges with cold blue-grey light. Orange ember light only on what is chosen or ready. Background `#0c0a0b`, panels `#17130f`, text `#eadfcb`, quiet text `#a89c88`, ember `#ff9a3c`, cold edge `#77869b`. Calm and easy to read.

---

## 3. The game in short

- Seen from above at an angle (isometric). A smith fights packs of enemies in connected rooms. Core play: fast fights, loot and builds.
- **White Heat is the identity.** Every blow that lands heats the blade from 0 to 100. The player chooses when to press **Quench**, which spends all the heat in one burst.

| Colour | From heat | Blow power | Blow reach | Burn | Quench power | Quench radius | What the quench does |
|---|---|---|---|---|---|---|---|
| COLD | 0 | 1.00 | 1.00 | 0 | 0 | 0 | cannot quench |
| RED | 25 | 1.05 | 1.00 | 10% | 0.8 | 0.46 | throws everyone back, readies the dash |
| ORANGE | 60 | 1.15 | 1.12 | 20% | 4.2 | 0.54 | breaks shells |
| WHITE | 90 | 1.35 | 1.25 | 35% | 9.0 | 0.72 | clears the room |

- A blow gives 8 heat, plus 1 for each extra target, at most 3 extra. The blade starts to cool after 2.2 s without a blow, 12 per second.
- White holds for 5 s. If it runs out by itself, the heat drops to 30 and all folds are lost.
- **Folds:** each blow at white adds one fold, at most 5. Each makes the next quench 20% stronger. A heavy hit on the hero shakes out all folds, other hits take one.
- Forms of Quench: **Burst**, and **Bladestorm** from Act 2: blades whirl for 1.2 / 1.8 / 2.6 s (red / orange / white), the hero takes 40% less damage but cannot strike or dash, and the blade then rests 1.5 times as long as it whirled.

**Screen:** life bar at the top left. Round map, pause and bag at the top right. The thumb stick appears under the left thumb. At the bottom right: Cleave (biggest, with the heat as a curve round it), Quench, Dash and up to three abilities. No new fight buttons may be added.

**Seven stats, never more:** Strength (Cleave +0.5% per point), Focus (spells +0.4% per point and shorter cooldown), Stamina (life +0.5% per point), Resistance (max 60%), Life leech (max 1.2% of life per second while blows land), Crit chance (base 15%, max 50%, a crit deals 80% more), Heat gain (max +60%). Strength and Focus count up to 160.

**Damage:** `hit = base x (1 + increased) x more x crit`.

**Item grades:** Common, Uncommon, Rare (one trait), Epic (stronger trait), Legendary (two traits), Unique (a rule of its own). In the save they are called PLAIN, FINE, MARKED, LIVING, LEGENDARY, UNIQUE. Act 1 never drops anything above Rare.

**Item places:** Weapon (damage), Gloves (attack speed), Cuirass (life), Amulet (quench power). Planned: boots, helmet, ring.

**Passive tree:** at most 35 points, five arms, one keystone at a time.

### Rules for new ideas
1. An ability, trait or gem must change what the thumb does or what the player decides. A bigger number alone is not an idea.
2. Every danger is drawn on the floor in the exact size and shape that will hit.
3. A trait that sets something off can never set itself off, and needs a cooldown.
4. Red on the floor always means danger.
5. No two enemy blows land closer together than 0.34 s.
6. A change of balance is only a proposal until the owner has said yes.

---

## 4. The real engine (this makes the tests real)

The owner has a file, `emberforge_engine.js` (about 1.4 MB). It holds the real rules of the game, without any graphics. You do not need to see it. The program lets him choose it with a file picker, reads it as text and hands it to a Web Worker. Remember it in IndexedDB if possible, so that he only does this once. Without the file everything except the real tests must still work, and the program says so plainly.

He also has `emberforge_test_hero.json`, a finished hero in the game's own save format.

### 4.1 The worker

This code is tested against the real engine. Put it in the HTML as a string and start it with a Blob URL. Do not rewrite it. You may add things after it.

```js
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
```

Messages: `{id, type:'load', text}` answers with the menu of a new hero. `{id, type:'menu', save}` answers with everything about that hero. `{id, type:'run', save, zone, seed, style}` plays one zone. Give `firing: 0`, `1` or `2` instead of `zone` to play a card of the great forge. Every answer has `id`, `ok`, and `value` or `error`.

One run takes 2 to 8 seconds on a computer and longer on a phone. Start with 3 runs per row, and let him choose 10 or 30.

Tested with the test hero, so that you can check your work: `OLD_MINE`, seed 5, `skilled` gives VICTORY after about 50 s with 180 kills, every time.

**The bots are not people.** Write this beside every result. The skilled bot dodges, waits for white and quenches with 3 folds or more. The plain bot never dodges. The spam bot quenches as soon as it can. Death tells more about the bot than about the game. Compare two heroes with the same bot and the same seeds instead.

### 4.2 The most useful parts of the engine

`G.start(saveText)`, `G.save()`, `G.zone(id)`, `G.fire(card)`, `G.step(dt, moveX, moveY)`, `G.cast(abilityId)`, `G.dash(x, y)`, `G.quench()`, `G.take(itemId)`, `G.wear(itemId)`, `G.treeTake(nodeId)`, `G.treeClear()`, `G.support(abilityId, gemId)`, `G.form('PLAIN' or 'BLADESTORM')`, `G.level()`, `G.view()`, `G.menu()`.

`G.menu()` gives, among others:
- `level, shards, life, slots, sockets, bar`
- `stats[]`: `id, title, value, now, text, level, gear, tree, gems`
- `skills[]`: `id, title, text, hit, ready, heats[], tags[], supports[]` (each with `id, title, text, grade, owned, on`)
- `tree`: `points, used, max, w, h, arms[], nodes[]` (`id, title, text, x, y, size, opens, arm, on, can`), `links[]` (pairs of ids), `builds[]` (`name, play, skills, gear, ids`)
- `zones[]`: `id, title, goal, open, act`
- `traits[]`, `passives[]`, `worn[]`, `bag[]`, `firing`

So read the names and the texts from the engine whenever it is loaded, and show those. Section 5 is the reserve for when it is not.

`G.view()` gives the fight right now: `phase` (`PLAYING`, `VICTORY`, `DEFEAT`), `t, kills, room, cleared`, `p` (`x, y, hp, maxHp, heat, stage 0-3, white 1-0, folds, dashCd, rest`), `enemies[]` (`type, rank, x, y, hp 0-1, powers, tel, telX, telY, telR, telShape`), `shots[], pools[], hazards[]`.

### 4.3 The save format of a hero

Change these fields to make a test hero. Unknown or forbidden things are dropped by the engine, so always read the hero back with `menu` and show what really came out.

```json
{
 "v": 2, "characterLevel": 36, "shards": 1500,
 "equipped": {
  "WEAPON":  {"id":"t1","slot":"WEAPON","kind":"MARKED","trait":"SLEDGE_RHYTHM","quality":2,"look":3,"locked":false,
              "lines":[{"s":"STRENGTH","t":3,"v":15},{"s":"CRIT","t":3,"v":60}]},
  "GLOVES":  {}, "CUIRASS": {}, "AMULET": {}
 },
 "tree": ["b_s1","b_s2"],
 "gems": {"skills":["CLEAVE","BOLT","FLAME_WAVE"], "supports":{"CLEAVE":["WIDEN","SWIFT","KINDLE"]},
          "form":"PLAIN", "formGems":[], "passives":[], "placed":{}},
 "ownedSupports": ["KINDLE","SPLIT","WIDEN","CHILL"]
}
```

- `quality` 0 to 3. `look` 1 to 3 (a hammer is 3). `also` is the second trait of a legendary item.
- `lines`: `s` stat, `t` tier 1 to 3, `v` a whole number of steps. One step is 1 point for STRENGTH, FOCUS and STAMINA, 0.1% for RESISTANCE, CRIT and HEAT, and 0.01% for LEECH.
- Highest `v` for tier 1/2/3: STRENGTH, FOCUS, STAMINA 8/12/20. RESISTANCE 60/90/160. LEECH 20/30/50. CRIT 40/60/100. HEAT 30/40/60.
- Lines per item: Common 1, Uncommon and Rare 2, Epic and above 3.
- Stats per place: Weapon STRENGTH, FOCUS, CRIT, LEECH, HEAT. Gloves STRENGTH, FOCUS, CRIT, LEECH. Cuirass STAMINA, RESISTANCE, STRENGTH, FOCUS. Amulet FOCUS, HEAT, STAMINA, RESISTANCE.
- 35 tree points need `characterLevel` 36. Each node must hang together with `start`.
- **Never build a hero from nothing.** Start from the test hero and change the fields, because the save has more fields than are shown here (`act1`, `firing`, `xp` and others).

The engine's own numbers cannot be changed from the program. A changed ability or enemy is tried in the arena (section 6) and then sent to Claude as a proposal.

---

## 5. All content today

Put this in the program as the starting data (`BASE`). Edits are kept apart (`CHANGES`).

```json
{
 "numbers": {"hero": {"life": "174 + 18 x (level - 1)", "blow": "17.5 + 4 x (level - 1), plus the weapon", "weapon": "20.5 x (1 + 0.068 x (level - 1)) x (1 + 0.06 x quality), spread 18% each way", "spell": "40 + 5.4 x (level - 1)", "moveSpeed": 1.144, "critBase": 0.15, "critMult": 1.8, "dashCooldown": 2.3}, "abilities": {"CLEAVE": {"cooldown": 0.46, "power": 1, "base": "blow"}, "BOLT": {"cooldown": 0.55, "power": 1.4, "base": "spell"}, "FLAME_WAVE": {"cooldown": 1.0, "power": 1.6, "base": "spell", "reach": 0.58, "halfAngle": 0.87, "burn": 0.3}, "SHOCKWAVE": {"cooldown": 1.2, "power": 1.9, "base": "blow", "length": 0.9, "halfWidth": 0.15, "seconds": 0.45}, "BRINEHOOK": {"cooldown": 1.1, "power": 2.1, "base": "blow", "length": 0.95, "halfWidth": 0.09, "seconds": 0.46}}, "distance": "1.0 is about half a small room. The hero is 0.07 wide.", "grades": {"odds per act (Common, Uncommon, Rare, Epic, Legendary, Unique)": [[46, 36, 18, 0, 0, 0], [28, 37, 27, 6.5, 0.9, 0.6], [16, 34, 34, 13, 1.8, 1.2], [8, 26, 39, 20, 4, 3]]}, "forge": {"steps": 12, "lifePerStep": 1.12, "crowdLifePerStep": 1.05, "damagePerStep": 1.055, "pressure": "0.15 + 0.025 per step off Resistance"}},
 "enemies": [
  {"id": "IMP", "name": "Cinder Imp", "life": 42, "damage": 8, "speed": 0.56, "radius": 0.065, "job": "crowd, runs at a hot blade"},
  {"id": "BRUTE", "name": "Obsidian Brute", "life": 105, "damage": 16, "speed": 0.34, "radius": 0.095, "job": "shell: blows do 45% until orange or white cracks it"},
  {"id": "WARLOCK", "name": "Rift Warlock", "life": 68, "damage": 14, "speed": 0.3, "radius": 0.075, "job": "shoots from afar"},
  {"id": "SHIELDBEARER", "name": "Shieldbearer", "life": 88, "damage": 13, "speed": 0.36, "radius": 0.085, "job": "blocks from the front"},
  {"id": "MENDER", "name": "Mender", "life": 58, "damage": 8, "speed": 0.36, "radius": 0.07, "job": "heals the others, any blow stops it"},
  {"id": "BOSS", "name": "Forge Warden", "life": 540, "damage": 26, "speed": 0.28, "radius": 0.145, "job": "boss of Act 1"},
  {"id": "TUGMUSSEL", "name": "Tugmussel", "life": 74, "damage": 10, "speed": 0.3, "radius": 0.08, "job": "reels the hero in with a rope"},
  {"id": "UNDERWING", "name": "Underwing", "life": 66, "damage": 9, "speed": 0.52, "radius": 0.085, "job": "under water, any quench throws it up"},
  {"id": "LEECH", "name": "Salt Leech", "life": 30, "damage": 6, "speed": 0.6, "radius": 0.055, "job": "clings on and drinks heat"}
 ],
 "ranks": {"NORMAL": {"life": 1, "damage": 1}, "EMPOWERED": {"life": 1.35, "damage": 1.1}, "ELITE": {"life": 7, "damage": 1.15, "speed": 0.88, "size": 1.4, "powers": "1 to 3"}},
 "attackersAtOnce": "2 below level 5, 3 below 10, 4 below 20, then 5",
 "abilities": [
  {"id": "CLEAVE", "name": "Cleave", "text": "Swing your weapon. Every blow that lands feeds the heat.", "tags": ["Attack", "Area"], "heats": ["An arc in front of you.", "Drags light enemies closer.", "The same cut opens again a moment later.", "Cuts all the way around you."]},
  {"id": "BOLT", "name": "Arcane Bolt", "text": "Fire a bolt at the nearest enemy. Each enemy it hits gives 8 heat.", "tags": ["Spell", "Projectile"], "heats": ["Stops at the first enemy.", "Bursts and hurts those beside it.", "Flies through everyone. Costs 4 heat.", "Splits into three that seek new enemies. Costs 20 heat, adds a fold."]},
  {"id": "FLAME_WAVE", "name": "Flame Wave", "text": "A wave of fire that leaves enemies burning. Each enemy it hits gives 8 heat.", "tags": ["Spell", "Area", "Fire"], "heats": ["A fan of fire.", "Throws light enemies back and stops their blows.", "A narrow tongue that reaches half as far again. Costs 4 heat.", "Enemies that already burn burst. Costs 20 heat, adds a fold."]},
  {"id": "SHOCKWAVE", "name": "Shockwave", "text": "Strike the ground. A wave of broken stone rolls out through everyone in its way.", "tags": ["Attack", "Area"], "heats": ["A straight wave of stone.", "Throws light enemies aside and stops their blows.", "The cracks set everyone on fire. Costs 4 heat.", "Three waves at once. Costs 20 heat, adds a fold."]},
  {"id": "BRINEHOOK", "name": "Brinehook", "text": "Throw a hook on a chain. It bites everyone in its way and drags light enemies to you.", "tags": ["Attack"], "heats": ["Drags light enemies to your feet.", "Stops the blows of those it drags.", "Reaches a third further and sets them on fire. Costs 4 heat.", "The pile at your feet bursts when the hook is home. Costs 20 heat, adds a fold."]}
 ],
 "dash": [
  "Carries you past danger.",
  "Shoves light enemies aside and stops their blows.",
  "Sets everyone you pass on fire.",
  "Cuts everyone you pass."
 ],
 "supports": [
  {"id": "KINDLE", "name": "Kindle", "text": "Hits set enemies on fire for 60% of the damage over 3 seconds."},
  {"id": "ECHO", "name": "Echo", "text": "The skill repeats once by itself for 45% of the damage."},
  {"id": "WIDEN", "name": "Widen", "text": "35% larger area."},
  {"id": "BACKDRAFT", "name": "Backdraft", "text": "Also strikes behind you for 60% of the damage."},
  {"id": "AFTERGLOW", "name": "Afterglow", "text": "Your quench repeats this skill for 45% of the damage, if you used it last."},
  {"id": "FORCE", "name": "Force", "text": "Its hits stop the blow of every enemy but the Warden. 30% longer cooldown."},
  {"id": "SWIFT", "name": "Swift", "text": "A kill makes the skill ready at once. Otherwise 25% longer cooldown."},
  {"id": "CHILL", "name": "Chill", "text": "Hits slow enemies for 2 seconds."},
  {"id": "SPLIT", "name": "Split", "text": "Fires 2 more projectiles. Each deals 25% less damage."},
  {"id": "CHAIN", "name": "Chain", "text": "Jumps to 2 more enemies. Each jump deals 40% less damage."},
  {"id": "HOMEWARD", "name": "Homeward", "text": "Flies back to you and hits again for 60% of the damage."},
  {"id": "COLD_CORE", "name": "Cold Core", "text": "Always acts as if your blade is cold. Gives 50% more heat, but never white."}
 ],
 "traits": [
  {"id": "COLD_BITE", "name": "Cold Bite", "slot": "Weapon", "text": "Your first blow after a quench always crits."},
  {"id": "SLEDGE_RHYTHM", "name": "Sledge Rhythm", "slot": "Weapon", "text": "You swing half as often. Each blow is huge and gives double heat."},
  {"id": "FLINT_STEP", "name": "Flint Step", "slot": "Gloves", "text": "Dash through an attack to gain 30 heat."},
  {"id": "LAST_COAL", "name": "Last Coal", "slot": "Gloves", "text": "Below half health, your blows give double heat."},
  {"id": "BOIL_OVER", "name": "Boil Over", "slot": "Cuirass", "text": "When white heat runs out, it bursts by itself at full power."},
  {"id": "HELD_BREATH", "name": "Held Breath", "slot": "Cuirass", "text": "White heat lasts until you are hit. Then it bursts at half power."},
  {"id": "FAR_QUENCH", "name": "Far Quench", "slot": "Amulet", "text": "Your quench lands where you aim, not around you."},
  {"id": "THREE_STRIKES", "name": "Three Strikes", "slot": "Amulet", "text": "After three red quenches, the next quench counts as white."},
  {"id": "SLAG_EDGE", "name": "Slag Edge", "slot": "Weapon", "text": "An orange or white quench leaves a pool of fire behind."},
  {"id": "TONGS_GRIP", "name": "Tongs Grip", "slot": "Gloves", "text": "Your dash drags light enemies along."},
  {"id": "BELLOWS_PLATE", "name": "Bellows Plate", "slot": "Cuirass", "text": "Folds you lose to a hit burst out as a wave."},
  {"id": "RUNNING_FIRE", "name": "Running Fire", "slot": "Amulet", "text": "Enemies killed at orange heat burst too, not only at white."}
 ],
 "zones": [
  {"id": "ASHFORD_FIELDS", "name": "Ashford Fields", "act": 1, "goal": "Drive the imps out of the fields.", "levels": [1, 3]},
  {"id": "OLD_MINE", "name": "Old Mine", "act": 1, "goal": "Break through and free the blacksmith.", "levels": [4, 6]},
  {"id": "BURNED_VILLAGE", "name": "Burned Village", "act": 1, "goal": "Silence the warlocks in the ruins.", "levels": [7, 8]},
  {"id": "FORGE_DEPTHS", "name": "Forge Depths", "act": 1, "goal": "Reach the great forge and slay the Forge Warden.", "levels": [9, 10]},
  {"id": "WHITE_FORD", "name": "The White Ford", "act": 2, "goal": "Follow the prints upstream.", "levels": [10, 13]},
  {"id": "MIRROR_PANS", "name": "The Mirror Pans", "act": 2, "goal": "Cross the pans. Watch the reflections.", "levels": [11, 14]},
  {"id": "ROPE_MILE", "name": "The Rope Mile", "act": 2, "goal": "Follow the yellow cloth. Not all of it.", "levels": [12, 16]}
 ],
 "tree": {"size": [1386, 1397], "arms": ["Blows", "Fire and Bolts", "Quench", "Endurance", "Speed and hordes"],
  "nodeFields": ["id","title","text","x","y","size","arm","opensAtLevel"],
  "nodes": [
   ["start", "Ember", "Where every road begins.", 656, 716, "BIG", "NONE", 1],
   ["b_s1", "Heavier Blows", "+10 Strength", 656, 653, "SMALL", "BLOWS", 1],
   ["b_s2", "Quick Hands", "5% faster attacks", 656, 598, "SMALL", "BLOWS", 1],
   ["b_s7", "Heavier Blows", "+10 Strength", 656, 378, "SMALL", "BLOWS", 1],
   ["b_s8", "Keen Eye", "3% crit chance", 656, 323, "SMALL", "BLOWS", 1],
   ["b_s3", "Heavier Blows", "+10 Strength", 620, 548, "SMALL", "BLOWS", 1],
   ["b_s4", "Keen Eye", "3% crit chance", 597, 497, "SMALL", "BLOWS", 1],
   ["bare_anvil", "Bare Anvil", "Cleave gives 6 more heat when it hits just 1 enemy.", 607, 436, "BIG", "BLOWS", 1],
   ["b_s5", "Quick Hands", "5% faster attacks", 692, 548, "SMALL", "BLOWS", 1],
   ["b_s6", "Warm Grip", "Hits give 7% more heat", 715, 497, "SMALL", "BLOWS", 1],
   ["hooked_heel", "Hooked Heel", "Cleave drags enemies closer when it hits 3 or more.", 705, 436, "BIG", "BLOWS", 1],
   ["b_s9", "Quick Hands", "5% faster attacks", 601, 269, "SMALL", "BLOWS", 1],
   ["b_s10", "Heavier Blows", "+10 Strength", 568, 217, "SMALL", "BLOWS", 1],
   ["twice_turned", "Twice Turned", "A white Cleave that hits just 1 enemy adds 2 folds.", 528, 163, "BIG", "BLOWS", 11],
   ["one_good_nail", "One Good Nail", "Your white quench deals 60% more to a lone enemy, but 75% less when it hits more.", 500, 39, "KEY", "BLOWS", 11],
   ["b_s11", "Heavier Blows", "+10 Strength", 711, 269, "SMALL", "BLOWS", 1],
   ["b_s12", "Quick Hands", "5% faster attacks", 744, 217, "SMALL", "BLOWS", 1],
   ["back_teeth", "Back Teeth", "At white heat, Cleave deals 50% more to enemies close to you.", 784, 163, "BIG", "BLOWS", 11],
   ["mill_of_blades", "Mill of Blades", "Cleave always goes all the way around and deals 35% more, but reaches 35% less.", 812, 39, "KEY", "BLOWS", 11],
   ["f_s1", "Spark Craft", "+10 Focus", 716, 697, "SMALL", "FIRE", 1],
   ["f_s2", "Warm Grip", "Hits give 7% more heat", 768, 680, "SMALL", "FIRE", 1],
   ["f_s7", "Spark Craft", "+10 Focus", 977, 612, "SMALL", "FIRE", 1],
   ["f_s8", "Warm Grip", "Hits give 7% more heat", 1030, 595, "SMALL", "FIRE", 1],
   ["f_s3", "Spark Craft", "+10 Focus", 805, 630, "SMALL", "FIRE", 1],
   ["f_s4", "Quick Hands", "5% faster attacks", 846, 592, "SMALL", "FIRE", 1],
   ["spark_toll", "Spark Toll", "The first enemy each Bolt hits gives 8 more heat.", 907, 583, "BIG", "FIRE", 1],
   ["f_s5", "Fed Flame", "Burning deals 14% more", 827, 698, "SMALL", "FIRE", 1],
   ["f_s6", "Spark Craft", "+10 Focus", 883, 704, "SMALL", "FIRE", 1],
   ["dry_kindling", "Dry Kindling", "Flame Wave gives 10 more heat if it hits a burning enemy.", 937, 676, "BIG", "FIRE", 1],
   ["f_s9", "Spark Craft", "+10 Focus", 1064, 526, "SMALL", "FIRE", 1],
   ["f_s10", "Keen Eye", "3% crit chance", 1104, 478, "SMALL", "FIRE", 1],
   ["copper_tips", "Copper Tips", "Orange and white Bolts deal 35% more to the first enemy they hit.", 1143, 423, "BIG", "FIRE", 11],
   ["scatter_rivets", "Scatter Rivets", "Bolt fires 2 more shots, but every shot stops at the first enemy.", 1251, 358, "KEY", "FIRE", 11],
   ["f_s11", "Fed Flame", "Burning deals 14% more", 1098, 630, "SMALL", "FIRE", 1],
   ["f_s12", "Spark Craft", "+10 Focus", 1158, 645, "SMALL", "FIRE", 1],
   ["wide_flue", "Wide Flue", "Orange and white Flame Waves cover half a circle.", 1222, 666, "BIG", "FIRE", 11],
   ["slow_roast", "Slow Roast", "Flame Wave burns three times as hard, but deals no damage when it hits.", 1348, 655, "KEY", "FIRE", 14],
   ["q_s1", "Cold Water", "Your quench deals 7% more", 693, 767, "SMALL", "QUENCH", 1],
   ["q_s2", "Warm Grip", "Hits give 7% more heat", 725, 811, "SMALL", "QUENCH", 1],
   ["q_s7", "Cold Water", "Your quench deals 7% more", 855, 989, "SMALL", "QUENCH", 1],
   ["q_s8", "Warm Grip", "Hits give 7% more heat", 887, 1034, "SMALL", "QUENCH", 1],
   ["q_s3", "Quick Hands", "5% faster attacks", 784, 831, "SMALL", "QUENCH", 1],
   ["q_s4", "Cold Water", "Your quench deals 7% more", 832, 859, "SMALL", "QUENCH", 1],
   ["quick_dip", "Quick Dip", "A red quench makes all your skills ready.", 860, 913, "BIG", "QUENCH", 1],
   ["q_s5", "Cold Water", "Your quench deals 7% more", 726, 873, "SMALL", "QUENCH", 1],
   ["q_s6", "Wide Splash", "Your quench reaches 5% further", 737, 928, "SMALL", "QUENCH", 1],
   ["heat_rebate", "Heat Rebate", "An orange quench leaves 15 heat if it breaks a shell.", 780, 971, "BIG", "QUENCH", 1],
   ["q_s9", "Wide Splash", "Your quench reaches 5% further", 963, 1045, "SMALL", "QUENCH", 1],
   ["q_s10", "Cold Water", "Your quench deals 7% more", 1021, 1068, "SMALL", "QUENCH", 1],
   ["empty_ladle", "Empty Ladle", "A white quench without folds reaches 35% further.", 1085, 1089, "BIG", "QUENCH", 11],
   ["shallow_bucket", "Shallow Bucket", "A red quench leaves 10 heat, but you can never hold folds.", 1180, 1171, "KEY", "QUENCH", 11],
   ["q_s11", "Cold Water", "Your quench deals 7% more", 874, 1110, "SMALL", "QUENCH", 1],
   ["q_s12", "Wide Splash", "Your quench reaches 5% further", 878, 1172, "SMALL", "QUENCH", 1],
   ["crack_line", "Crack Line", "An orange quench deals 60% more to enemies whose shell it breaks.", 878, 1239, "BIG", "QUENCH", 11],
   ["undertow_trough", "Undertow Trough", "An orange quench pulls enemies in and deals 25% more, but a white quench deals nothing.", 927, 1355, "KEY", "QUENCH", 14],
   ["e_s1", "Thick Skin", "+14 Stamina", 619, 767, "SMALL", "ENDURANCE", 1],
   ["e_s2", "Iron Ribs", "+3% Resistance", 587, 811, "SMALL", "ENDURANCE", 1],
   ["e_s7", "Thick Skin", "+14 Stamina", 457, 989, "SMALL", "ENDURANCE", 1],
   ["e_s8", "Iron Ribs", "+3% Resistance", 425, 1034, "SMALL", "ENDURANCE", 1],
   ["e_s3", "Thick Skin", "+14 Stamina", 586, 873, "SMALL", "ENDURANCE", 1],
   ["e_s4", "Iron Ribs", "+3% Resistance", 575, 928, "SMALL", "ENDURANCE", 1],
   ["braced_boots", "Braced Boots", "Take 15% less damage while your dash is not ready.", 532, 971, "BIG", "ENDURANCE", 1],
   ["e_s5", "Thick Skin", "+14 Stamina", 528, 831, "SMALL", "ENDURANCE", 1],
   ["e_s6", "Slow Coals", "Your blade cools 10% slower", 480, 859, "SMALL", "ENDURANCE", 1],
   ["low_apron", "Low Apron", "Below half life, nothing can steal your heat.", 452, 913, "BIG", "ENDURANCE", 1],
   ["e_s9", "Iron Ribs", "+3% Resistance", 438, 1110, "SMALL", "ENDURANCE", 1],
   ["e_s10", "Thick Skin", "+14 Stamina", 434, 1172, "SMALL", "ENDURANCE", 1],
   ["last_crease", "Last Crease", "A heavy blow leaves you 1 fold if you had 3 or more.", 434, 1239, "BIG", "ENDURANCE", 11],
   ["e_s11", "Thick Skin", "+14 Stamina", 349, 1045, "SMALL", "ENDURANCE", 1],
   ["e_s12", "Slow Coals", "Your blade cools 10% slower", 291, 1068, "SMALL", "ENDURANCE", 1],
   ["steam_jacket", "Steam Jacket", "When white heat runs out by itself, you heal 8% of your life.", 227, 1089, "BIG", "ENDURANCE", 11],
   ["shut_the_valve", "Shut the Valve", "Skills cost no heat, and white heat bursts by itself after 3 seconds. The burst is 20% weaker, and you cannot quench.", 132, 1171, "KEY", "ENDURANCE", 14],
   ["s_s1", "Light Feet", "Move 5% faster", 596, 697, "SMALL", "SPEED", 1],
   ["s_s2", "Quick Hands", "5% faster attacks", 544, 680, "SMALL", "SPEED", 1],
   ["s_s7", "Quick Hands", "5% faster attacks", 335, 612, "SMALL", "SPEED", 1],
   ["s_s8", "Light Feet", "Move 5% faster", 282, 595, "SMALL", "SPEED", 1],
   ["s_s3", "Light Feet", "Move 5% faster", 485, 698, "SMALL", "SPEED", 1],
   ["s_s4", "Quick Hands", "5% faster attacks", 429, 704, "SMALL", "SPEED", 1],
   ["market_feet", "Market Feet", "Move 20% faster with 10 or more kills in a row.", 375, 676, "BIG", "SPEED", 1],
   ["s_s5", "Warm Grip", "Hits give 7% more heat", 507, 630, "SMALL", "SPEED", 1],
   ["s_s6", "Light Feet", "Move 5% faster", 466, 592, "SMALL", "SPEED", 1],
   ["hot_crossing", "Hot Crossing", "Dash through an attack to gain 12 heat.", 405, 583, "BIG", "SPEED", 1],
   ["s_s9", "Light Feet", "Move 5% faster", 214, 630, "SMALL", "SPEED", 1],
   ["s_s10", "Quick Hands", "5% faster attacks", 154, 645, "SMALL", "SPEED", 1],
   ["open_road", "Open Road", "Every tenth kill in a row makes your dash ready.", 90, 666, "BIG", "SPEED", 11],
   ["s_s11", "Quick Hands", "5% faster attacks", 248, 526, "SMALL", "SPEED", 1],
   ["s_s12", "Heavier Blows", "+10 Strength", 208, 478, "SMALL", "SPEED", 1],
   ["bell_runner", "Bell Runner", "With 10 or more kills in a row, Cleave and Flame Wave reach 30% further.", 169, 423, "BIG", "SPEED", 11],
   ["running_the_kiln", "Running the Kiln", "With 10 or more kills in a row you deal 60% more. Otherwise 15% less.", 61, 358, "KEY", "SPEED", 17]
  ],
  "links": [["start","b_s1"],["b_s1","b_s2"],["b_s7","b_s8"],["b_s8","f_s8"],["b_s2","b_s3"],["b_s3","b_s4"],["b_s4","bare_anvil"],["bare_anvil","b_s7"],["b_s2","b_s5"],["b_s5","b_s6"],["b_s6","hooked_heel"],["hooked_heel","b_s7"],["b_s8","b_s9"],["b_s9","b_s10"],["b_s10","twice_turned"],["twice_turned","one_good_nail"],["b_s8","b_s11"],["b_s11","b_s12"],["b_s12","back_teeth"],["back_teeth","mill_of_blades"],["start","f_s1"],["f_s1","f_s2"],["f_s7","f_s8"],["f_s8","q_s8"],["f_s2","f_s3"],["f_s3","f_s4"],["f_s4","spark_toll"],["spark_toll","f_s7"],["f_s2","f_s5"],["f_s5","f_s6"],["f_s6","dry_kindling"],["dry_kindling","f_s7"],["f_s8","f_s9"],["f_s9","f_s10"],["f_s10","copper_tips"],["copper_tips","scatter_rivets"],["f_s8","f_s11"],["f_s11","f_s12"],["f_s12","wide_flue"],["wide_flue","slow_roast"],["start","q_s1"],["q_s1","q_s2"],["q_s7","q_s8"],["q_s8","e_s8"],["q_s2","q_s3"],["q_s3","q_s4"],["q_s4","quick_dip"],["quick_dip","q_s7"],["q_s2","q_s5"],["q_s5","q_s6"],["q_s6","heat_rebate"],["heat_rebate","q_s7"],["q_s8","q_s9"],["q_s9","q_s10"],["q_s10","empty_ladle"],["empty_ladle","shallow_bucket"],["q_s8","q_s11"],["q_s11","q_s12"],["q_s12","crack_line"],["crack_line","undertow_trough"],["start","e_s1"],["e_s1","e_s2"],["e_s7","e_s8"],["e_s8","s_s8"],["e_s2","e_s3"],["e_s3","e_s4"],["e_s4","braced_boots"],["braced_boots","e_s7"],["e_s2","e_s5"],["e_s5","e_s6"],["e_s6","low_apron"],["low_apron","e_s7"],["e_s8","e_s9"],["e_s9","e_s10"],["e_s10","last_crease"],["e_s8","e_s11"],["e_s11","e_s12"],["e_s12","steam_jacket"],["steam_jacket","shut_the_valve"],["start","s_s1"],["s_s1","s_s2"],["s_s7","s_s8"],["s_s8","b_s8"],["s_s2","s_s3"],["s_s3","s_s4"],["s_s4","market_feet"],["market_feet","s_s7"],["s_s2","s_s5"],["s_s5","s_s6"],["s_s6","hot_crossing"],["hot_crossing","s_s7"],["s_s8","s_s9"],["s_s9","s_s10"],["s_s10","open_road"],["s_s8","s_s11"],["s_s11","s_s12"],["s_s12","bell_runner"],["bell_runner","running_the_kiln"]],
  "builds": [
   {"name": "The Last Nail", "play": "Clear the small fry first. Stand off to one side so the white circle catches only the boss. Hold Cleave for 3 white swings, then tap Quench before the next heavy hit.", "abilities": "Cleave: Swift, Force, Chill. Bolt: Chain, Split, Homeward. Flame Wave: Kindle, Widen, Echo", "gear": "Cold Bite / Flint Step / Boil Over / Far Quench", "ids": ["b_s1", "b_s2", "b_s3", "b_s4", "bare_anvil", "b_s7", "b_s8", "b_s9", "b_s10", "twice_turned", "one_good_nail", "b_s5", "b_s6", "hooked_heel", "e_s1", "e_s2", "e_s3", "e_s4", "braced_boots", "e_s5", "e_s6", "low_apron", "e_s7", "e_s8", "e_s9", "e_s10", "last_crease", "s_s8", "s_s7", "market_feet", "s_s4", "s_s3", "hot_crossing", "s_s6", "s_s5"]},
   {"name": "Inside the Wheel", "play": "Dash through a warning into the middle. Hold Cleave without turning. Stay close for Back Teeth and tap white Quench before a big hit.", "abilities": "Cleave: Widen, Swift, Kindle. Bolt: Chain, Split, Homeward. Flame Wave: Echo, Backdraft, Chill", "gear": "Sledge Rhythm / Flint Step / Boil Over / Three Strikes", "ids": ["b_s1", "b_s2", "b_s3", "b_s4", "bare_anvil", "b_s7", "b_s8", "b_s11", "b_s12", "back_teeth", "mill_of_blades", "b_s5", "b_s6", "hooked_heel", "s_s1", "s_s2", "s_s3", "s_s4", "market_feet", "s_s5", "s_s6", "hot_crossing", "s_s7", "s_s8", "s_s11", "s_s12", "bell_runner", "e_s8", "e_s7", "braced_boots", "e_s4", "e_s3", "e_s11", "e_s12", "steam_jacket"]},
   {"name": "Five Hot Nails", "play": "Walk sideways to spread the five shots. Use Flame Wave to slow the front rank. Step close to a large enemy at orange so several shots land, then dash back and fire a white Quench over the front row.", "abilities": "Bolt: Split, Force, Swift. Flame Wave: Chill, Widen, Backdraft. Cleave: Echo, Kindle", "gear": "Flint Step / Boil Over / Far Quench", "ids": ["f_s1", "f_s2", "f_s3", "f_s4", "spark_toll", "f_s7", "f_s8", "f_s9", "f_s10", "copper_tips", "scatter_rivets", "f_s5", "f_s6", "dry_kindling", "s_s1", "s_s2", "s_s3", "s_s4", "market_feet", "s_s5", "s_s6", "hot_crossing", "s_s7", "s_s8", "s_s9", "s_s10", "open_road", "q_s8", "q_s7", "quick_dip", "q_s4", "q_s3", "q_s9", "q_s10", "empty_ladle"]},
   {"name": "The Long Bake", "play": "Run a half circle, slow the leaders with Bolt, then sweep the pack with Flame Wave. Leave them burning while you circle. Refresh with a hotter wave or let white expire in the next pack.", "abilities": "Flame Wave: Kindle, Widen, Force. Bolt: Swift, Chill, Chain. Cleave: Echo, Backdraft", "gear": "Flint Step / Boil Over / Far Quench", "ids": ["f_s1", "f_s2", "f_s3", "f_s4", "spark_toll", "f_s7", "f_s8", "f_s11", "f_s12", "wide_flue", "slow_roast", "f_s5", "f_s6", "dry_kindling", "e_s1", "e_s2", "e_s3", "e_s4", "braced_boots", "e_s5", "e_s6", "low_apron", "e_s7", "e_s8", "e_s11", "e_s12", "steam_jacket", "s_s8", "s_s7", "market_feet", "s_s4", "s_s3", "hot_crossing", "s_s6", "s_s5"]},
   {"name": "Three Quick Dips", "play": "Hold Cleave to red. Tap Quench, strike once, then tap again when ready. Dash between packs. After 3 red releases, step into the biggest group for the promoted white one.", "abilities": "Cleave: Swift, Force, Widen. Bolt: Chill, Chain, Split. Flame Wave: Kindle, Echo, Backdraft", "gear": "Cold Bite / Last Coal / Boil Over / Three Strikes", "ids": ["q_s1", "q_s2", "q_s3", "q_s4", "quick_dip", "q_s7", "q_s8", "q_s9", "q_s10", "empty_ladle", "shallow_bucket", "q_s5", "q_s6", "heat_rebate", "s_s1", "s_s2", "s_s3", "s_s4", "market_feet", "s_s5", "s_s6", "hot_crossing", "s_s7", "s_s8", "s_s9", "s_s10", "open_road", "b_s8", "b_s7", "bare_anvil", "b_s4", "b_s3", "hooked_heel", "b_s6", "b_s5"]},
   {"name": "The Shell Yard", "play": "Use Bolt to line up the pack and a slow Cleave to reach orange. Stop swinging. Face the shell, tap Quench to pull the group together, then send Flame Wave through the pile.", "abilities": "Cleave: Force, Widen, Backdraft. Bolt: Swift, Chill, Chain. Flame Wave: Kindle, Echo", "gear": "Sledge Rhythm / Last Coal / Bellows Plate / Far Quench", "ids": ["q_s1", "q_s2", "q_s3", "q_s4", "quick_dip", "q_s7", "q_s8", "q_s11", "q_s12", "crack_line", "undertow_trough", "q_s5", "q_s6", "heat_rebate", "f_s1", "f_s2", "f_s3", "f_s4", "spark_toll", "f_s5", "f_s6", "dry_kindling", "f_s7", "f_s8", "f_s11", "f_s12", "wide_flue", "b_s8", "b_s7", "bare_anvil", "b_s4", "b_s3", "hooked_heel", "b_s6", "b_s5"]},
   {"name": "The Walking Kiln", "play": "Build white on the front line. Keep swinging for folds, then steer toward the next group and face its centre as white expires. Save your right thumb for dash.", "abilities": "Cleave: Swift, Widen, Force. Bolt: Chain, Split, Homeward. Flame Wave: Kindle, Echo, Backdraft", "gear": "Sledge Rhythm / Flint Step / Bellows Plate / Far Quench", "ids": ["e_s1", "e_s2", "e_s3", "e_s4", "braced_boots", "e_s7", "e_s8", "e_s11", "e_s12", "steam_jacket", "shut_the_valve", "e_s9", "e_s10", "last_crease", "b_s1", "b_s2", "b_s3", "b_s4", "bare_anvil", "b_s7", "b_s8", "b_s9", "b_s10", "twice_turned", "b_s11", "b_s12", "back_teeth", "s_s8", "s_s7", "market_feet", "s_s4", "s_s3", "hot_crossing", "s_s6", "s_s5"]},
   {"name": "The Fifth Body", "play": "Circle the weakest enemies and open with Flame Wave. From the tenth kill in a row you deal far more, so never let the row break: dash to the next group before you are done with this one. Save a white Quench for the leader.", "abilities": "Flame Wave: Widen, Kindle, Chill. Cleave: Swift, Force, Echo. Bolt: Chain, Split, Homeward", "gear": "Cold Bite / Flint Step / Held Breath / Three Strikes", "ids": ["s_s1", "s_s2", "s_s3", "s_s4", "market_feet", "s_s7", "s_s8", "s_s11", "s_s12", "bell_runner", "running_the_kiln", "s_s9", "s_s10", "open_road", "b_s1", "b_s2", "b_s3", "b_s4", "bare_anvil", "b_s5", "b_s6", "hooked_heel", "b_s7", "b_s8", "b_s11", "b_s12", "back_teeth", "f_s8", "f_s7", "dry_kindling", "f_s6", "f_s5", "f_s11", "f_s12", "wide_flue"]}
  ]},
 "enemyPowers": [
  {"name": "Cinder Steps", "text": "Leaves burning ground behind it."},
  {"name": "Last Ember", "text": "Bursts a moment after it dies."},
  {"name": "Blood Rush", "text": "Gets faster as it bleeds."},
  {"name": "Heat Thief", "text": "Its blows steal your heat."},
  {"name": "Slag Skin", "text": "Hard shell. Quench at orange or white to break it."},
  {"name": "Oath", "text": "Its guards take less damage while it lives."},
  {"name": "Cinder Call", "text": "Calls imps when it is hurt."},
  {"name": "Cold Iron", "text": "Cools your blade when you stand near."},
  {"name": "White Hunger", "text": "Feeds on white heat. Any quench cracks it open."},
  {"name": "Ash Step", "text": "Marks the ground behind you, then appears there."},
  {"name": "Twice Cast", "text": "Splits in two when it dies."},
  {"name": "Chain Gang", "text": "Burning chains bind it to its guards."}
 ],
 "uniques": [
  {"name": "Rimehook", "slot": "Weapon", "text": "A red quench drags enemies to you instead of pushing them away."},
  {"name": "The Last Ration", "slot": "Weapon", "text": "Cleave bites twice when it hits only one enemy. The second bite deals 60%."},
  {"name": "Kilnfist", "slot": "Gloves", "text": "Your first Cleave after a quench gives triple heat."},
  {"name": "Kite Talons", "slot": "Gloves", "text": "A white Cleave that hits 4 or more enemies gives one extra fold."},
  {"name": "Gatekeeper", "slot": "Cuirass", "text": "Being hit no longer costs you folds. Your dash is a quarter shorter."},
  {"name": "Lamplighter", "slot": "Cuirass", "text": "Every pile of shards you pick up heals 2% of your life."},
  {"name": "Banked Coal", "slot": "Amulet", "text": "A white quench leaves your blade red instead of cold."},
  {"name": "Night Ledger", "slot": "Amulet", "text": "A white quench that hits only one enemy strikes it again for 35%."}
 ]
}
```

### 5.1 How enemies grow

Life = life x life factor x type factor x rank. Damage = damage x damage factor x type factor x rank. Type factor for life: imp 1.3 (weak imps in swarms 0.585), boss 11, all others 2.2. Type factor for damage: boss 1.25, all others 2.4 (weak imps 1.68).

| Level | 1 | 5 | 10 | 13 | 20 | 30 | 36 |
|---|---|---|---|---|---|---|---|
| Life factor | 2.80 | 3.84 | 4.78 | 5.69 | 8.56 | 15.33 | 21.75 |
| Damage factor | 1.00 | 1.39 | 1.87 | 2.16 | 2.83 | 3.80 | 4.37 |

---

## 6. The arena (mini engine, label `SKISS`)

A small fight on a canvas where he tries his own changes with his thumbs. It is a sketch and does not have to copy the real game exactly, but it uses the numbers from section 5 and the heat rules from section 3.

- Isometric floor: `screenX = (x - y) * S`, `screenY = (x + y) * S * 0.56`. Simple shapes for hero and enemies, or pictures he has loaded.
- Stick under the left thumb. Buttons at the bottom right, drawn from **his own edited layout**.
- He chooses: abilities, support gems, enemy type, number, rank and powers, level, and whether the hero can die.
- Every ability is run from data, never from code he has to write:

```json
{
 "id": "MY_ABILITY", "name": "Name", "text": "One short sentence in English.",
 "icon": "icon-id", "tags": ["ATTACK","AREA"], "base": "blow",
 "cooldown": 1.0, "castTime": 0.0,
 "steps": [
  {"at": 0.0, "shape": "arc|circle|line|cone|ring|projectile|zone|hook",
   "where": "hero|target|aim", "reach": 0.5, "width": 0.15, "angle": 0.9,
   "power": 1.0, "targets": 99, "count": 1, "spread": 0.3, "speed": 1.8, "lasts": 0,
   "push": 0, "pull": 0, "stun": 0, "slow": 0, "burn": 0, "heat": 8}
 ],
 "heat": {
  "RED":    {"text": "What it does at red",    "cost": 0,  "change": {"0.push": 1.5}},
  "ORANGE": {"text": "What it does at orange", "cost": 4,  "change": {"0.reach": 0.8}},
  "WHITE":  {"text": "What it does at white",  "cost": 20, "fold": true, "change": {"0.count": 3}}
 },
 "look": {"colour": "#ff7a2c", "effect": "effect-id", "sound": null}
}
```

- Build the five abilities of today in this format and check that they work, before he makes new ones.
- Beside the fight, live: damage per second, hits, heat over time, kills, time in each colour. A button for slow motion and one for pause and step.

---

## 7. The parts of the program

A bar at the bottom with five places: **Hem, Bygg, Prova, Testa, Prompter**.

### Hem
What he changed last, the state of the engine file, open and save the project, short help. Three big buttons: "Ny ability", "Testa en hjälte", "Skapa prompt".

### Bygg (editors)
Each editor shows a list with search, and one card at a time. Every field has a plain Swedish name, a slider or a choice, today's value, and a button that puts it back. A preview is always seen.

1. **Abilities**: the format above. Copy an existing one and change it. A tab for each colour of heat.
2. **Support gems and traits**: name, text, what they change, which tags they fit.
3. **Items**: place, grade, look, trait, stat lines within the allowed ranges. Shows the finished item card. Can be put on the test hero.
4. **Enemies**: life, damage, speed, size, rank, powers, blows with their warning (shape, size, seconds). Shows life and damage at a chosen level.
5. **Zones**: rooms in order, packs in each room, total number of enemies and estimated time. Simple map picture.
6. **Tree**: the real tree with drag and pinch zoom. Take points, move nodes, change text, add nodes and links. Load any of the eight builds. Warn when a node does not hang together with the start.
7. **Icons**: canvas 256 x 256. Load a picture, remove its flat background with a slider, crop, turn, light, colour tint, add glow, rim and frame. Draw with brush, line, circle, fill and eraser, with layers. Preview at 32, 48 and 64 px, on dark and light ground. Export PNG and WebP.
8. **Screen layout**: a phone frame of 360 x 780 with every part of the fight screen. Drag, resize, change frame, colour and icon. Shows 44 px touch areas and warns when parts overlap or touch areas are too small. Load his own pictures as frames, with nine-slice borders. Also a page for menus: panel, button, tab, item slot, item card, text sizes.
9. **Effects**: particles and light. Number, speed, spread, life, size, colour over time, glow, ring, beam. Plays in a loop. At most 150 particles. A meter shows how heavy it is.

### Prova
The arena in section 6.

### Testa (label `RIKTIG MOTOR`)
1. **Hero builder**: level, tree (one of the builds or his own), abilities, gems, four items with stat lines, passive gems. Starts from the test hero. Shows all stats as the engine gives them, each with where it comes from: level, gear, tree, gems.
2. **Compare**: two heroes side by side, the difference for each stat, each ability's hit and cooldown.
3. **Stress test**: choose heroes, zones, forge cards, bot style, number of runs. A table with wins, time (middle, slowest), kills per second, damage taken as part of life, biggest hit, lowest life, share of time in each colour, quenches of each colour. Click a row for its curve over time.
4. **Matrix**: all eight builds against all zones, coloured by result. Can run for a long time, with pause.
5. **Loot test**: many visits to one zone, counts drops by grade.
6. **Danger list**: finds by itself what looks wrong, with the numbers behind it: a build that differs more than 15% from the middle, a hit above 35% of life, a zone where the skilled bot loses more than half, a colour of heat used less than 10% of the time, runs that end in TIMEOUT or an error.
7. Save results with date, engine file size and seeds, and compare with an older test. Export as CSV and JSON.

### Prompter
Creates finished prompts in English, with a copy button, a share button and a list of saved ones. He chooses the receiver and the kind. The program fills in everything it knows from his edits and tests.

- **To Claude (code)**: a change. Must contain: what changes and why, old and new value for each field, the JSON of the change, test results with label, "do not change balance beyond this list", and "old saves must keep working".
- **To a picture maker**: icon, item, enemy, villager, zone picture, screen part. Always contains: size, view, light from the upper left, realistic painted dark fantasy style, muted colours, flat even mid-grey background (#808080) for things that will be cut out, no shadow on the background, no text, no logo, original design. Turnaround sheet for figures: front, side and back at the same height, arms a little away from the body, the side view faces left.
- **To an effect maker**: one HTML file with a canvas, object `XXX_FX` with `step(dt)` and `draw(ctx, toScreen)`, time based, at most 150 particles, no allocation in each frame, must not crash when it is called twice.
- **To a sound maker**: length, mood, material, no music, volume, a loop or not.
- **To a designer**: a question about abilities, items or builds, with the rules in section 3 and today's list, so that nothing is made twice.
- **Balance question**: the numbers from a test, the danger list and the question.
- Own templates with fields in `{curly brackets}`.

Before copying, show a check list: is a size missing, is a receiver missing, does the prompt mention something that does not exist in the data?

---

## 8. Export

The project file:
```json
{"app":"emberforge-workshop","v":1,"date":"","changes":{"abilities":{},"supports":{},"traits":{},"items":{},"enemies":{},"zones":{},"tree":{},"layout":{},"effects":{},"icons":{}},"heroes":[],"tests":[],"prompts":[]}
```
Pictures are kept as data URLs in the project file. The button **"Skicka till Claude"** makes one text with a short summary at the top, and only the changes, old and new value side by side.

---

## 9. The six steps

Do one step at a time. Stop after each and wait. In every step: deliver the complete file, keep everything from before, and end with a short list in Swedish of what he should tap to try it, and what is not finished. Check these before you answer: no error when the page starts, it works without the engine file, it works at 360 px width, nothing opens a system dialog.

1. **The base**: start page, bottom bar, `BASE` data, changes with undo, save and open the project, the worker, choosing the engine file, and "Testa": the hero's stats and a stress test for one hero in one zone.
2. **Tests**: hero builder with tree and items, compare, stress table, matrix, danger list, loot test, saved results, export.
3. **Prompts**: all kinds, templates, check list, "Skicka till Claude".
4. **Arena and abilities**: the arena, the ability format, today's five abilities, the ability editor, gems and traits.
5. **Icons, screen layout, effects.**
6. **Items, enemies, zones, tree editor**, then go through the whole program on a phone width and fix what is hard to use.

If the file becomes too long for one answer, stop at a clean place, write `FORTSÄTTER` and go on in the next answer exactly where you stopped.

**Start now with step 1. Do not ask questions first. If something is unclear, choose the simplest way and tell him what you chose.**
