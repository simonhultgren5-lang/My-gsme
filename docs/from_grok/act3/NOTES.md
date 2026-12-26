2026-12-25 | Act 3 The Bell Foundry combat effects v2 (`FOUNDRY_FX` with `drawFloor`/`drawAir` split, painted offscreen bell/mould/chain/shard/steam sprites, organic crusting molten bronze, clipped soft steam) | `bell_foundry_fx.html`, `NOTES.md` | Not yet integrated into live Emberforge game loop or tested on physical mobile GPU

# Act 3: The Bell Foundry — Combat Effects Notes (v2)

## What Changed in v2
All v1 timings, sizes, function signatures, and exact world-space hit shapes remain unchanged, with five major visual & architectural upgrades:
1. **Split Draw Pipeline (`drawFloor` + `drawAir`):**
   - `FOUNDRY_FX.drawFloor(g, toScreen)` renders floor warnings, mould shadow, molten & cooling bronze lane, sonic rings, floor stone fractures, and clipped floor condensation.
   - `FOUNDRY_FX.drawAir(g, toScreen)` renders the swinging painted bell, falling cast-iron mould & heavy iron chain, soft clipped steam vapour, sparks, painted bronze shards, dust, and rising embers.
   - `FOUNDRY_FX.draw(g, toScreen)` calls `drawFloor` then `drawAir` for backward compatibility.
   - The demo renders in the exact order: **stone floor → `drawFloor` → hero & enemies → `drawAir`** (and `drawHitShapes` on top when toggled ON), displaying the combined `drawFloor + drawAir` time in ms.
2. **Hero Always Clear:**
   - Because the mould's growing shadow and molten bronze lane live in `drawFloor`, the hero is drawn on top of both and is never obscured by the shadow or lane.
   - Overhead steam, sparks, shards, and dust in `drawAir` use light layered opacity so the hero stays clearly readable through active steam blasts and debris.
3. **Real Painted Offscreen Sprites (pre-rendered once, reused via `drawImage`):**
   - **Cast-Bronze Bell (`128 × 144`):** dark weathered patina, raised cast bands, iron headstock yoke & crown loops, worn bright golden-bronze bottom rim, clapper, cold blue moonlight on the upper-left shoulder, and warm forge firelight bounce from below. Rotates around its upper yoke pivot to visibly swing when `toll()` rings.
   - **Cast-Iron Mould (`144 × 136`) & Heavy Iron Chain (`32 × 48` tileable link pair):** thick soot-black iron body with rough beveled edges, parting seam, two riveted clamping bands, cold-blue top-left moonlight rim, warm amber under-bounce, and tiled forged-iron chain links descending from above with a heavy damped impact settle and stone fractures.
   - **Curved Bronze Shards (4 variants, `48 × 48`):** thick asymmetric cast-bronze fragments with dark patina outer faces, dark thickness bevels, and bright freshly-broken golden-bronze fracture edges that tumble realistically in 2.5D flight.
4. **Upgraded Molten Bronze (`pour`):**
   - Exact world-space hit rectangle (`halfW = 0.13`, total width `0.26`) unchanged; warning and Hit Shape overlay match it pixel-for-pixel.
   - Inside that exact rectangle: uneven organic molten edges along the sides (never exceeding `halfW`), a bright undulating white-gold core streaming forward during the `0.5 s` pour, and irregular dark soot-iron crust plates forming over a pulsing molten-orange under-bed with glowing cracks during the `4.0 s` cooling phase.
5. **Upgraded Steam (`steam`):**
   - Three pre-rendered `96 × 96` soft multi-lobe vapour puff sprites (cold moonlight blue-grey + subtle warm under-tint) layered with thin directional wisps—no opaque white blobs, hero stays clearly readable through the blast.
   - Clipped strictly to the exact world-space cone sector (`pathSector` + `g.clip()`) so zero vapour spills outside the cone.

## What Works & Verification Results (v2)
Verified against `/workspace/act3/bell_foundry_fx.html` with `node --check` and headless Google Chrome at `360 × 800` (DPR 2, mobile emulation):

- **Syntax & Static Checks:** `node --check` passed. Static scan confirmed `0` occurrences of `shadowBlur`, `ctx.filter`, `g.filter`, `alert(`, `confirm(`, `prompt(`, external `<script src>`, `<link href>`, or `fetch(`.
- **Global Namespace & API:** Confirmed `FOUNDRY_FX` is the **only** global added to `window`, exposing `toll`, `pour`, `mould`, `steam`, `crack`, `step`, `drawFloor`, `drawAir`, `draw`, `drawHitShapes`, `clear`, `count`, and `particleCount`.
- **Console & Runtime Errors:** `0` console errors and `0` uncaught page errors.
- **360 × 800 Portrait Layout:** `scrollWidth === 360`, `clientWidth === 360` (zero horizontal overflow). All 9 buttons measure `46 px` high (`>= 44 px`).
- **Visual Inspection (4 screenshots with Hit Shape ON):**
  - Warning phase: pixel-for-pixel alignment between red warnings and dashed green hit shapes on `toll`, `pour`, `mould`, and `steam`; hero clearly visible on top of mould shadow; painted swinging bell, riveted cast-iron mould + forged chain, and tumbling bronze shards verified.
  - Active phase: heavy mould impact with stone fractures, swinging bell strike, active molten pour, and clipped steam verified.
  - Cooling phase: uneven molten edges strictly inside the exact rectangle, irregular dark crust plates with glowing molten-orange cracks, and hero clearly visible on top.
  - Steam solo check: soft layered vapour strictly inside the cone with zero bleed outside and hero clearly readable in the middle of the blast.
- **10 Simultaneous Effects Benchmark (2× "All at once", 90 frames @ 60 Hz, measuring `drawFloor + drawAir`):**
  - Average combined draw time: **3.110 ms/frame** (budget: `< 4 ms`, measured in headless software Chrome without GPU; live single-frame HUD reads `0.23–0.44 ms`)
  - Peak active particles: **111 / 200**
- **10× "All at once" Stress Test (50 simultaneous effects launched, stepped 400 frames / 6.67 s):**
  - Peak particles: **200 / 200** (hard cap enforced by fixed 200-slot pool)
  - Completion state: `FOUNDRY_FX.count() === 0` and `FOUNDRY_FX.particleCount() === 0`.

## What Could Not Be Tested
- **Real physical phone GPU / touch feel:** Tested in headless Chrome mobile emulation (`360 × 800`, DPR 2, software rendering), not on a physical Android/iOS GPU or 120 Hz hardware screen (all simulation is purely `dt`-driven in seconds).
- **Live Emberforge engine integration:** Tested standalone with the specified isometric `toScreen` projection (`S = 150`), not wired into the live `app/` or `web/` game loop.

---
## Checked by Claude, 25 December 2026 (version 2)
Approved. No errors, same lengths and hit shapes as version 1, floor and air are drawn apart, the hero stays clear, the bell, the mould and the shards are painted. Ten effects draw in 3.1 ms (median, no GPU, 10 ms at worst the first time the pictures are painted).
When it is built in: paint the pictures during loading, and let the landed mould fade faster if the hero stands inside it. Act 3 is not built yet.
