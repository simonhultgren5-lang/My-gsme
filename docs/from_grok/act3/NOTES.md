2026-12-25 | Act 3 The Bell Foundry combat effects (`FOUNDRY_FX`) + 360 px portrait demo | `bell_foundry_fx.html`, `NOTES.md` | Not yet integrated into live Emberforge game loop or tested on physical mobile GPU

# Act 3: The Bell Foundry — Combat Effects Notes

## What Works & Verification Results
All checks were run against `/workspace/act3/bell_foundry_fx.html` using `node --check` and headless Google Chrome at `360 × 800` (DPR 2, mobile emulation):

- **Syntax & Static Checks:** `node --check` passed with zero errors. Static scan confirmed `0` occurrences of `shadowBlur`, `ctx.filter`, `g.filter`, `alert(`, `confirm(`, `prompt(`, external `<script src>`, `<link href>`, or `fetch(`.
- **Global Namespace:** Verified against a clean iframe `window` — `FOUNDRY_FX` is the **only** global added by the page. The demo page controller is wrapped in an IIFE.
- **Console & Runtime Errors:** `0` console errors and `0` uncaught page errors.
- **360 × 800 Portrait Layout:** `scrollWidth === 360`, `clientWidth === 360` (zero horizontal overflow). All 9 interactive buttons (`Toll`, `Pour`, `Mould`, `Steam`, `Crack`, `All at once`, `Slow-Mo`, `Hit Shape`, `Clear`) measure `46 px` high (`>= 44 px`).
- **Exact Warning-to-Hit-Shape Match:** Toggling **Hit Shape** draws `FOUNDRY_FX.drawHitShapes(g, toScreen)` using the exact same world-space geometry builders (`pathCircle`, `pathPourRect`, `pathSector`) used by the floor danger warnings. Visual inspection of warning and active-phase screenshots confirms pixel-for-pixel alignment for `toll`, `pour`, `mould`, and `steam`.
- **10 Simultaneous Effects Benchmark (2× "All at once", 90 frames @ 60 Hz):**
  - Average `FOUNDRY_FX.draw(g, toScreen)` time: **0.267 ms/frame** (budget: `< 4 ms`)
  - Peak single-frame draw time: **1.600 ms**
  - Peak active particles: **119 / 200**
- **10× "All at once" Stress Test (50 simultaneous effects launched, stepped 400 frames / 6.67 s):**
  - Launched effects: **50**
  - Peak particles: **200 / 200** (hard cap enforced cleanly)
  - Final state after completion: `FOUNDRY_FX.count() === 0` and `FOUNDRY_FX.particleCount() === 0` (nothing left behind).

## What Could Not Be Tested
- **Real physical phone GPU / touch feel:** Tested in headless Chrome mobile emulation (`360 × 800`, DPR 2), not on a physical Android/iOS browser or 120 Hz hardware display (though all motion is purely `dt`-based in seconds, so 60 Hz and 120 Hz produce identical trajectories).
- **Live Emberforge engine integration:** Tested standalone with the specified isometric `toScreen` projection (`S = 150`), not wired into the live `app/` or `web/` game loop.

## Design & Engineering Choices
- **`pour` lane width:** Chose half-width `0.13` world units (total lane width `0.26`, ~2.1× the `0.12`-wide hero) so the lane reads clearly as a dodgeable molten trough on a 360 px screen. Made the molten fill and cooling slag semi-translucent (`0.56–0.62` alpha) with crisp molten rims and cooling slag cracks so the hero and enemies remain readable even when standing directly inside the lane.
- **`mould` impact aftermath:** Chose `0.65 s` after the `1.2 s` shadow-drop warning for floor radial fracture lines, a fast expanding thin dust ring, and gravity-driven iron sparks (total `1.85 s`).
- **Distinct visual & motion language per effect:**
  - `toll`: harmonic perimeter ticks + vibrating overhead bell silhouette during warning -> thin rippling concentric sonic wave rolling outward.
  - `pour`: marching directional flow chevrons during warning -> advancing incandescent molten front -> crusting iron-bronze slag with cooling veins and rising embers.
  - `mould`: heavy industrial 4-notch crosshair + growing cast-iron shadow + descending iron chain and bell-mould silhouette -> radial floor fractures, dust ring, and arcing sparks.
  - `steam`: radiating pressure arcs + small nozzle pre-wisps during warning -> 7 thin wavy high-velocity cold-moonlit steam ribbons and directional streaks (zero opaque white blobs).
  - `crack`: instant 2.5D burst of tumbling angular bronze armor shards with floor bounce + sharp spark streaks and brief fracture arcs.
- **Danger red discipline:** Red (`#e02a22` / `#ec382e`) is used exclusively for floor danger telegraphs. All UI chrome, forge underglow, enemy eyes, and molten bronze use soot-black iron, bronze, warm amber/gold, and cold blue moonlight.
- **Zero-allocation particle pool & pre-rendered glows:** A fixed 200-entry pre-allocated particle pool enforces the `<= 200` particle cap without GC churn. Four `64 × 64` radial glow sprites (`amber`, `gold`, `steam`, `danger`) are rendered once onto hidden canvases and reused via `drawImage`, with zero `shadowBlur` or `ctx.filter` calls.
- **Screen-size independence:** `FOUNDRY_FX` never assumes a fixed canvas size or scale. All floor shapes project world-space vertices through `toScreen(x, y)`, and stroke/height scaling is derived dynamically from the local Jacobian of `toScreen`.
- **Optional helper methods on `FOUNDRY_FX`:** Added `drawHitShapes(g, toScreen)` and `particleCount()` inside `FOUNDRY_FX` so the demo's Hit Shape toggle and HUD work without adding any second global name.

---
## Checked by Claude, 25 December 2026
Holds: no errors, no network, right lengths at 30, 60 and 120 steps a second, warnings match the hit area (only the line width goes outside), 10 effects draw in 2.0 ms (median, no GPU), nothing left after ten "All at once".
To fix (asked Grok for version 2): everything is drawn over the hero, and the shadow of the mould hides him, so floor and air need their own draw calls. The bell and the mould are only outlines. The pour is flat.
Not in the game yet. Act 3 is not built.
