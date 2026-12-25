2026-12-25 | Emberforge boots FX (Wet Soles, Coal Walker, Last Step) | docs/from_grok/boots_fx.html, NOTES.md | Delivered in chat (no GitHub write access)

## Summary
Built standalone `boots_fx.html` exposing a single global object `window.BOOTS_FX` using plain JavaScript and Canvas 2D (zero external libraries, zero network calls, zero `shadowBlur`, zero `ctx.filter`). All painted textures and sprites (soft mist puffs, water/mud splash droplets, charred boot-print stamps, warm gold/orange/red/white glow sprites, organic licking flame tongues, and directional spark needles) are pre-rendered once to offscreen canvases at startup and reused.

## Public API (`window.BOOTS_FX`)
- `BOOTS_FX.wetStep(x, y, dirX, dirY, mud)` — Quiet footsteps for water (`mud = false`) or mud (`mud = true`). `drawFloor` renders subtle expanding isometric rings (plus small dark mud specks when `mud = true`); `drawAir` spawns 3–4 directional droplets kicked backward along `(-dirX, -dirY)` plus 2 thin translucent warm-boot steam wisps.
- `BOOTS_FX.coalTrail(x1, y1, x2, y2, width, seconds)` — Hero fire dash trail in amber-orange (`#ff9a3c`), bright gold (`#ffd46b`), molten yellow-white (`#fff1b8`), and dark soot (`#1d1510`) with ragged organic edges and no clean outline or crimson danger fill. Renders staggered charred boot prints, tapered jagged molten stone fissures, low swaying flame tongues in `drawAir`, and sparse rising ember sparks that cool smoothly to zero over `seconds`.
- `BOOTS_FX.lastStep(fromX, fromY, heroX, heroY, heat)` — Short, sharp `0.44 s` (< 0.5 s) dodge-heat effect (`heat`: `1` red, `2` orange, `3` white). Fires a floor-impact scorch/flash and radial spark spray at `(fromX, fromY)`, a curved heat streak racing up to the hero's blade height at `(heroX, heroY)`, and a compact blade-aligned heat sheen/glint right at the blade tip without obscuring the hero.
- `BOOTS_FX.step(dt)`, `BOOTS_FX.drawFloor(g, toScreen)`, `BOOTS_FX.drawAir(g, toScreen)`, `BOOTS_FX.draw(g, toScreen)`, `BOOTS_FX.clear()`, `BOOTS_FX.count()`, `BOOTS_FX.particleCount()`.
- Scale is derived dynamically from `toScreen(x, y)` (tested with `sx = (x - y) * S`, `sy = (x + y) * S * 0.56`); no screen size is hardcoded inside `BOOTS_FX`.

## Verification (Headless Google Chrome 157, DPR 2)
- **Static checks:** `shadowBlur = false`, `ctx.filter = false`, external URLs = `false`, single global `window.BOOTS_FX`.
- **Console / page errors:** `0` console errors, `0` uncaught page errors across both viewports and all buttons.
- **Landscape `800×350`:** `scrollWidth = 800`, `scrollHeight = 350` (0 overflow); canvas `604×350`; all 4 buttons `179 × 78.3 px` (≥ 44 px).
- **Portrait `360×740`:** `scrollWidth = 360`, `scrollHeight = 740` (0 overflow); canvas `360×576`; all 4 buttons `166 × 48 px` (≥ 44 px).
- **Last Step duration check:** active at `0.20 s` (`count() === 1`), completely finished by `0.46 s` (`count() === 0`, `particleCount() === 0`) — strictly under `0.5 s`.
- **10-effect stress test (4 Wet Soles + 3 Coal Walker + 3 Last Step, 60 frames):**
  - Average `step + draw` frame time: **`2.682 ms/frame`** (under the `< 4 ms` budget).
  - Peak particle count: **`100 / 200`** (strictly capped at `<= 200`).
  - Clean expiry after effects finish: **`count() === 0`**, **`particleCount() === 0`**.

## Two-Pass Art-Director Critique & Fixes
### Pass 1 (3 weakest findings fixed)
1. **Coal Walker cracks looked like uniform thick round-cap glow-sticks** → Replaced with multi-segment tapered jagged molten fissure polygons embedded in dark charred stone.
2. **Last Step blade flare overlapped the hero's head/torso, and one enemy in `All + 30` spawned right in front of the hero** → Shifted blade-catch anchor cleanly onto the raised sword tip with tighter glow radius, and kept a clear sightline lane through the center of the 30 enemies so the hero's silhouette stays unobstructed.
3. **Floor water/mud patches had thin vector outlines and Wet Soles mist wisps were slightly too faint** → Removed hard vector outlines for softer painted wet-stone edges, and gently raised warm-boot mist opacity while keeping it quiet and translucent.

### Pass 2 (3 weakest remaining findings fixed)
1. **10-effect stress test briefly touched `4.11 ms` and fissure roots were slightly wide** → Slimmed fissure widths (`1.45×` vs `2.1×`), tuned crack count to `6–10` with 3 crisp segments, and cut per-fissure canvas calls in half, bringing the 10-effect stress test down to **`2.682 ms/frame`** while making the cracks look sharper and deeper-set.
2. **Last Step's expanding circular ring around the blade read slightly like a target bubble** → Replaced with an elongated blade-aligned heat-sheen slash and fine diagonal cross-glint.
3. **Last Step's floor-impact sparks at `(fromX, fromY)` were slightly faint** → Increased spark needle size/contrast and added a brief crisp stone-strike flash so the two-beat motion (floor sparks → heat streak to blade) reads immediately.

## Choices Made
- **One-tap Wet Soles water/mud testing:** Tapping `Wet Soles` alternates between walking across the water patch (`mud = false`) and the mud patch (`mud = true`), and tapping anywhere on the arena walks the hero there automatically using the local patch state.
- **One-tap Last Step heat cycling:** Tapping `Last Step` cycles cleanly through Heat 1 (Red) → Heat 2 (Orange) → Heat 3 (White) and updates the button subtitle.
- **Responsive landscape layout at `800×350`:** Switched to a right-hand control rail with a compact floating metrics badge over the canvas so the arena gets maximum width and height with zero scrolling.

## Not Tested
- Real touch feel and live GPU frame pacing on Simon's Samsung/Android phone browser.
- Live integration inside Emberforge's `web/` game loop and actual enemy/hero sprite layers.
- Direct push to GitHub `grok/work` (no GitHub write access from this environment; both files are delivered directly).

## Checked by Claude, 25 December
- No errors, no network calls. Last Step ends after 0.45 s, a 3 s coal trail after 3.02 s, at most 94 particles. Fits 800x350 and 360x740.
- Ten effects at once took 4.5 ms (median) on the slow test computer, not 2.7. In real play at most 8 were alive at once.
- To do when it goes into the game: end the coal trail a little behind the hero, because the last flames cover his legs. Shorten the cracks that stick out of the soot. Put the Last Step flash on the real weapon.
