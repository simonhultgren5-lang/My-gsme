# Emberforge — Handoff & Technical Specification

This document summarizes all standalone HTML/JS modules, design rules, and balance data created for **Emberforge** (a portrait-mode mobile dark fantasy action RPG built on HTML5 Canvas 2D and vanilla HTML/CSS/JS).

All HTML files are **100% self-contained** (no external libraries, CDN links, or build steps).

---

## 1. Visual Effect Libraries (Canvas 2D)

Every VFX library follows the same core performance and rendering rules:
* **Offscreen Sprite Caching:** Radial glows, rings, flames, pillars, and sparks are baked once to offscreen `<canvas>` elements at startup and composited via `drawImage` with `globalCompositeOperation = 'lighter'`. No gradients, `shadowBlur`, or filters run per frame.
* **Perspective:** Top-down angled camera; floor-bound shapes and circles are squashed to **56% height (`0.56`)**.
* **Time-based Physics:** All motion and drag use `dt` in seconds (`Math.pow(drag, dt)` for friction) so behavior is identical at 60 Hz and 120 Hz.
* **State Safety:** Every `g.save()` is paired with `g.restore()`.
* **Readability:** The hero and red danger circles on the floor must stay clearly visible (no filled red floor areas for player effects, no solid white blobs).
* **Scale Convention:** `z = 1.0` represents a hero ~90 px tall. `(x, y)` are screen pixels at the unit's feet.
* **Heat Stages:** `0 = cold`, `1 = red`, `2 = orange`, `3 = white`.

### A. `demo.html` — Core Glow & Atmosphere (`<script id="glow">` → `window.GLOW`)
* `GLOW.quality = 0 | 1 | 2` — Quality toggle for slow Android devices.
* `GLOW.blade(g, x, y, z, stage, folds, t)` — Floor heat glow around the hero (folds `0–5`, trembles at stage `3`).
* `GLOW.fire(g, x, y, z, t, seed)` — Flickering fire, rising sparks, and floor light.
* `GLOW.cracks(g, x, y, z, k, t)` — Inner telegraph glow inside an enemy preparing to strike (`k: 0 → 1`).
* `GLOW.die(x, y, z, hot)` — Spawns death flare/ash burst (capped at 60 bodies).
* `GLOW.step(g, dt)` — Updates and draws active death effects.
* `GLOW.air(g, w, h, camX, camY, t, zone)` — Parallax atmosphere for `'fields' | 'mine' | 'village' | 'depths' | 'ashford'`.

### B. `powers.html` — Active Skills & Loot (`<script id="powers">` → `window.POWERS`)
No thin UI-like rings around the hero; uses soft light, sparks, streaks, cracks, and steam.
* `POWERS.mill(x, y, z, r, stage)` — 360° blade sweep in `0.22s`.
* `POWERS.undertow(x, y, z, r)` — `0.45s` inward suction followed by an orange flash.
* `POWERS.valve(x, y, z, r, folds)` — 8-direction steam jets + white-gold shockwave.
* `POWERS.nail(x, y, z, big)` — Heavy vertical white strike (`big = true` leaves a cooling crack for `1.0s`).
* `POWERS.shell(x, y, z)` — 10–14 slag chips fly out, bounce once, and fade.
* `POWERS.chain(x1, y1, x2, y2, z)` — Fire arc jumping between bursting enemies (`0.12s`, max 30).
* `POWERS.kiln(g, x, y, z, k, t)` — Per-frame heat haze and embers behind a running hero (`k: 0–1`).
* `POWERS.level(x, y, z)` — Level-up anvil sparks and floor glow (`0.9s`).
* `POWERS.drop(g, x, y, z, kind, t)` — Per-frame loot beam (`'marked'` cold steel, `'living'` breathing molten).
* `POWERS.step(g, dt)` — Updates and draws all triggered power effects.

### C. `legends.html` — Unique Weapons (`<script id="legends">` → `window.LEGENDS`)
Each weapon has its own silhouette geometry, ambient particle pool (max 90 particles/weapon), and swing/drop behavior.
* `LEGENDS.aura(g, name, x1, y1, x2, y2, z, stage, t, dt)` — Draws the weapon from grip `(x1, y1)` to tip `(x2, y2)` with its breathing aura and particle pool.
* `LEGENDS.swing(name, x, y, r, a, stage, z)` — Starts the weapon's custom swing trail in direction `a` (radians).
* `LEGENDS.found(name, x, y, z)` — `2.5s` drop pillar, rays, and sparks in the weapon's signature color.
* `LEGENDS.step(g, dt)` — Updates and draws swings and drop pillars.
* **Weapon IDs:** `'weatherwheel'`, `'last_hoop'`, `'fifth_coffin'`, `'brass_orchard'`, `'ditch_saint'`, `'fork_of_the_unfed'`.

### D. `storms.html` — Spin, Shock, Dash & Burst (`<script id="storms">` → `window.STORMS`)
Uses a pre-allocated **250-particle ring buffer** (zero per-frame allocations).
* `STORMS.spin(g, x, y, r, stage, k, power, t, dt)` — Per-frame whirlwind keeping the center open/dark for readability. `k: 0–1` spin-up, `power: 0–4` additive visual layers (0 steel whirl → 1 heat trail → 2 edge sparks → 3 circling slag → 4 outer fire storm pulling dust in).
* `STORMS.shock(x, y, r, stage, z)` — Ground cracks + dust wave. At stage `3` (white), cracks burst a second time after `0.3s`.
* `STORMS.dash(x1, y1, x2, y2, stage, z)` — Burning track, 3 fading hero afterimages, and stop burst.
* `STORMS.burst(x, y, r, stage, z)` — Enemy explosion (up to 25 chained) with per-instance scale, angle, and random delay.
* `STORMS.step(g, dt)` — Updates and draws shocks, dashes, bursts, and the shared particle buffer.

### E. `bladestorm_wings.html` — Blade Storm Lava Wings (`<script id="storms_wings">` → `window.STORMS`)
* `STORMS.drawLavaWings(g, hx, hy, z, stage, t, spinK, active, dt)` — Glowing volcanic lava wings behind the hero's shoulders that breathe, drip molten drops when idle, and expand/flap wildly while flinging embers during Blade Storm.
* `STORMS.lavaBurst(x, y, z, stage)` — Violent outward wing flash and molten droplet burst.

---

## 2. Mobile UI Screens (Portrait)

Shared palette: background `#0c0d10`, panels `#14161b`, bronze lines `#8c6a43`, ember orange `#e87b2d`, text `#eae6df`. Touch targets are at least `44px` high.

### A. `stats.html` — Character Stats (`412x892`)
* Shows hero level, 2x2 primary stat grid (`Strength`, `Focus`, `Stamina`, `Resilience`), and 7 secondary stats (`Life leech`, `Critical chance`, `Critical damage`, `Heat per hit`, `Attack speed`, `Cooldowns`, `Movement`).
* Tapping any stat opens a bottom sheet with description and source breakdown (`From Level`, `From Items`, `From Tree`).
* Includes an item comparison card (worn vs. found) with directional arrows + numeric deltas.
* **Integration Point:** Replace the `HERO_DATA` object at the top of the `<script>` block with live game state.

### B. `bag_vault.html` — Bag & Vault (`390x780`)
* **Bag View:** Pinned 4 worn slots (`weapon`, `gloves`, `cuirass`, `amulet`) + 40-slot scrollable 5-column bag.
* **Vault Split View:** 4 tabs × 50 slots, search bar (name, stat, slot, rarity), slot/rarity filter buttons, simultaneous Bag + Vault display.
* **Interactions:** One-tap move in Vault mode; long-press (`360ms`) to multi-select and bulk-move (`Move N`); tap in Bag mode to open item sheet (`Wear`, `Lock`, `Melt`); sort by `Newest`, `Slot`, `Rarity`; `Melt common` with confirmation modal (skips locked items).
* **Color-Blind Accessibility:** Each of the 6 rarities (`common`, `uncommon`, `rare`, `epic`, `legendary`, `unique`) has both a distinct color and a distinct CSS border/frame shape.
* **Performance:** Event delegation on `#app`, transform-only animations under `200ms`, pre-filled with 60 sample items.

---

## 3. Balance Plan & Audio

* **`emberforge_balance_plan.md`:** Complete progression math from **Lv 1–30 + Endgame E1–E12**, Resistance cap/penalty rules (`75%` cap, `-60%` floor), stat diminishing returns, item affix lines per Act, top 3 OP prevention rules, and a machine-readable JSON constants block.
* **Audio:** Looping 2-minute dark fantasy instrumental track (*Cinders of the Ruined Gate*, 80 BPM, low strings, lonely fiddle, slow heavy drums, no vocals, no fade-out) generated directly in chat.

---

## 4. Recommended Integration Order for the Agent
1. Load `GLOW`, `POWERS`, `LEGENDS`, and `STORMS` by copying each `<script id="...">` block into the game engine (they have zero cross-dependencies and only require a 2D canvas context `g`).
2. Render in order per frame: `Floor` → `GLOW.fire` / `GLOW.blade` / `POWERS.drop` / `POWERS.kiln` → `STORMS.drawLavaWings` → `Entities + GLOW.cracks` → `LEGENDS.aura` → `STORMS.spin` → `GLOW.step` / `POWERS.step` / `LEGENDS.step` / `STORMS.step` → `GLOW.air`.
3. Wire live hero stats and inventory arrays into `HERO_DATA` (`stats.html`) and `state` (`bag_vault.html`).
4. Import the JSON constants from `emberforge_balance_plan.md` into the combat and loot formulas.
