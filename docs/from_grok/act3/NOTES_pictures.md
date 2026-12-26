2026-12-25 | Act 3 Bell Foundry art pack (big props, small props, seamless floor tile) | docs/from_grok/act3/bell_foundry_big_props.png, bell_foundry_small_props.png, bell_foundry_floor_tile.png, NOTES.md | Delivered in chat (no GitHub write access)

# Act 3: The Bell Foundry — Art Pack Notes

## Delivered Files
- `bell_foundry_big_props.png` — **1536 × 1024 px** PNG (756.1 KB). 6 separate isometric props in a 2×3 grid on flat `#808080` mid-grey with zero background shadows:
  - Row 1: Finished cast-bronze bell in dark timber wooden frame; cracked bronze bell on its side; iron crucible filled with glowing molten bronze on iron legs.
  - Row 2: Bolted soot-black cast-iron bell casting mould stack; riveted foundry crane arm with iron chain and forged hook; large worn leather foundry bellows with iron nozzle.
- `bell_foundry_small_props.png` — **1536 × 1024 px** PNG (866.5 KB). 8 separate isometric props in a 2×4 grid on flat `#808080` mid-grey with zero background shadows:
  - Row 1: Heavy forged iron bell clapper; pile of broken cast-bronze scrap pieces; small iron foundry cart loaded with black coal; iron rack holding blacksmith tongs and pouring ladles.
  - Row 2: Dark wood/iron water quenching trough with faint wispy steam; broken cast-iron foundry pipe; low soot-black iron brazier with glowing embers; heavy coil of forged iron chain.
- `bell_foundry_floor_tile.png` — **1024 × 1024 px** PNG (1,881.2 KB). True seamless top-down stone floor tile: worn dark charcoal stone slabs, soot, scattered pale ash, and thin metallic bronze veins in the mortar cracks.

## What Works & Was Verified
- **Dimensions & format:** Verified via Python/PIL: `bell_foundry_big_props.png` is `1536 × 1024`, `bell_foundry_small_props.png` is `1536 × 1024`, and `bell_foundry_floor_tile.png` is `1024 × 1024` (all RGB PNG).
- **Pure `#808080` background & isolation:** Verified every corner and full 10 px outer border on both prop sheets is exact `(128, 128, 128)` (`#808080`) with zero cast shadows, zero vignette, zero halos, and generous spacing between all objects and image edges.
- **Seamless floor wrap:** Verified visually on a rendered 2×2 tiled preview (`floor_2x2_check.png`) with zero visible horizontal or vertical seams, and verified numerically: left-to-right mean pixel delta is `10.65` (vs `9.18` interior stone grain) and top-to-bottom delta is `10.19` (vs `9.30` interior).
- **Visual inspection & critique passes:** Every image was visually inspected twice after generation and again after final composition. Fixes made across passes:
  1. **Big props:** Reshaped the v1 bellows from a 3-handle diamond shape into a classic teardrop leather foundry bellows; boosted cold pale-blue upper-left moonlight and subtle warm firelight under-bounce; segmented all 6 props by connected components before composing onto `1536 × 1024` at uniform 1:1 scale so no prop clipped into a neighboring cell or stretched its 35°/45° isometric angle.
  2. **Small props:** Reshaped the v1 bell clapper from a squat weight into an authentic long-shaft forged cathedral bell clapper with eye ring, striking ball, and flight tip; upgraded the bronze scrap pile from blocky rock-like chunks into metallic sheared bronze bell fragments; matched Act 3 moonlight/firelight bounce to the big props while preserving the delicate wispy steam above the water trough.
  3. **Floor tile:** Raw v1 had visible straight wrap seams (`LR=15.71, TB=16.70`). Applied 2D minimum-error boundary cut (image quilting along natural mortar cracks) plus gentle low-frequency luminance leveling so the 2×2 tiled floor has no seam lines and no macro brightness banding.

## What Could Not Be Tested
- In-game sprite cutout, scale against the Emberforge hero/enemies, and live portrait rendering inside `web/` on Simon's Samsung Android phone.
- Direct push to `simonhultgren5-lang/My-gsme` (`grok/work` branch) — no GitHub write access is connected in this session, so all files are delivered directly here.

## Choices Made
- **Floor tile resolution (`1024 × 1024`):** Kept the floor tile as a true `1024 × 1024` square rather than stretching it to `1536 × 1024`, because a seamless square tile stretched to 3:2 would distort the stone slabs and break 1:1 UV tiling.
- **1:1 uniform prop scaling on `1536 × 1024`:** Composed the 4:3 generated prop sheets onto `1536 × 1024` using connected-component isolation and uniform 1:1 scaling rather than stretching the sheet, preserving exact ~35°/45° isometric geometry across all 14 props.
- **Quenching trough steam:** Kept the steam faint and low directly above the dark water so it reads clearly in-game without turning into a white blob or complicating background cutout.

## Walls, standing pieces and loading picture (25 December)
- `wall.webp` repeats sideways without a visible seam. It is dark (mean 38 of 255), so it needs light in the zone.
- `standing.webp` is the sheet; `cut/` holds pillar, gate, window, lamp, furnace and bell_rack without the grey.
- `scene_bell_foundry_wide.webp` is the loading picture for the phone held sideways. It also works upright.
