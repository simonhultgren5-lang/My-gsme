# Item icons from Grok, 25 December
Two sheets of 24 on grey, cut out in `cut/` (160x160). Order and names: weapons, gloves, boots; chests, amulets, helmets, rings. Not in the game yet. Helmets and rings have no place on the body yet.

## Grok's own notes
2026-12-25 | Emberforge 48 item icons (2 sheets) | docs/from_grok/item_icons_1.png, item_icons_2.png, NOTES.md | Delivered in chat (no GitHub write access)

## Summary
- **Files delivered:**
  - `item_icons_1.png` — `1536 × 1024` RGB PNG, 6 columns × 4 rows (24 icons, exact `256 × 256` cells)
  - `item_icons_2.png` — `1536 × 1024` RGB PNG, 6 columns × 4 rows (24 icons, exact `256 × 256` cells)
  - `NOTES.md` — this file
- **Style:** Matched Simon's attached style reference image directly — hand-painted dark-fantasy RPG icons with crisp dark painterly ink outlines, worn cool-toned steel with subtle rust and scratches, stitched dark brown leather, relief-carved aged bronze, upper-left lighting, and glowing molten orange-gold cracks **only** on the top-tier glowing/ember items.
- **Background & slicing:** Mathematically flat `#808080` (`RGB(128, 128, 128)`) across all 48 cells. No grid lines, no frames, no text, no background drop shadows, and zero orange light spill onto `#808080`.

## Exact Grid Layout (Cell `(col, row)` = `x: col*256..(col+1)*256`, `y: row*256..(row+1)*256`)

### `item_icons_1.png`
- **Row 1 (Weapons — blunt & chopping):** cleaver, short hammer, heavy hammer, small axe, broad axe, double axe
- **Row 2 (Weapons — blades):** plain sword, glowing sword, curved blade, hooked blade, serrated blade, chipped cleaver
- **Row 3 (Gloves):** leather glove, studded glove, chain glove, plate gauntlet, wrapped hands, gauntlet with glowing cracks
- **Row 4 (Boots):** low leather boots, tall leather boots, strapped boots, chain boots, plate boots, plate boots with glowing cracks

### `item_icons_2.png`
- **Row 1 (Chest):** leather vest, smith's apron, chain shirt, padded coat, steel plate, steel plate with glowing cracks
- **Row 2 (Amulets):** bronze ring on a cord, square bronze charm, gear pendant, glass locket, rune stone, sun pendant with an ember in the middle
- **Row 3 (Helmets):** leather hood, iron cap, chain hood, smith's mask, plate helmet, plate helmet with glowing cracks
- **Row 4 (Rings):** iron ring, bronze ring, twisted steel ring, ring with a pale stone, ring with a blue stone, ring with an ember

## What Was Checked
- **Dimensions & grid purity (automated Python/PIL check):**
  - `item_icons_1.png`: `1536 × 1024`, `0/24` bad 20 px cell borders (minimum pure `#808080` margin `23 px` on every side of every cell), icon fill range `69.9%..82.0%`.
  - `item_icons_2.png`: `1536 × 1024`, `0/24` bad 20 px cell borders (minimum pure `#808080` margin `25 px` on every side of every cell), icon fill range `75.0%..80.1%`.
  - Interior holes preserved cleanly (ring centers, bronze ring amulet center, gear spokes, smith's mask eye slits) while stripping any exterior orange glow halo around glowing armor/weapons back to pure `#808080`.
- **48 px readability check:** Rendered `48 × 48` downscaled previews of all 48 icons (and 2× nearest-neighbor zoomed copies) and verified every row's 6 icons read as clearly distinct silhouettes and materials at 48 px.
- **Art-director Critique Pass 1 fixes:**
  1. Added connected-component filtering in `compose.py` to eliminate stray edge-clipped slivers from neighboring sub-sheet items (which had previously appeared under the leather glove, beside plate boots, beside steel plate, under top-row amulets, and under iron cap/chain hood, slightly shrinking those cells).
  2. Replaced `wrapped hands` (Sheet 1, Row 3 Col 5) so it depicts empty wrapped off-white cloth hand-wrap bandages with leather wrist strap instead of a severed flesh wrist/fingers.
  3. Replaced `smith's mask` (Sheet 2, Row 3 Col 4) with a true open-top forged iron foundry face mask with eye slits and leather buckle straps so its 48 px silhouette is unmistakable next to the domed iron cap and crested plate helmet.
- **Art-director Critique Pass 2 fixes:**
  1. Tuned relative weapon scale hierarchy (`short hammer` 70% vs `heavy hammer` 82%; `small axe` 72% vs `broad axe` 82%) so compact vs heavy weapons read instantly at 48 px.
  2. Accentuated `low leather boots` (74%) vs `tall leather boots` (82%) height contrast at 48 px.
  3. Harmonized `iron cap` head width (75%) with neighboring hoods/helmets and balanced macro ring visual weight across Sheet 2 Row 4 (75% fill, ~192 px).

## What Was Not Tested
- Live sprite slicing, alpha cutout, and inventory UI display at 48 px inside Emberforge's `web/` build on Simon's Samsung phone.
- Direct GitHub push to `grok/work` under `docs/from_grok/` (no GitHub write access configured, so both PNGs and `NOTES.md` are delivered in chat).
