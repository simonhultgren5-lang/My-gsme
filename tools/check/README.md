# Checks before anything goes live
1. `rules.sh <repo>`: all rule tests, with `WholeGameTest` (nothing stands alone) and `ItemAuditTest` (every item, gem and drop).
2. `page_audit.js <address>`: every picture and help text on the built page.
3. `touch_sideways.js`, `touch_upright.js`: the buttons.
4. `survive.sh`: strength. Needed when a number changes. Show the owner before it goes live.
5. `play.sh`: an agent plays the game with plain text commands. Read `docs/FOR_TESTER.md`.
6. `flames.js <address>`: every enemy and flame, also outside the picture. `forge_steps.js`: seven steps of the great forge through the real buttons, with memory. `frame_time.js`: compares two builds, always run it when loading or drawing has changed.
